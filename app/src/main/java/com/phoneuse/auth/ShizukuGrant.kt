package com.phoneuse.auth

import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.provider.Settings
import com.phoneuse.BuildConfig
import com.phoneuse.phone.PhoneUseNotificationListener
import com.phoneuse.service.PhoneUseAccessibilityService
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import rikka.shizuku.Shizuku

/**
 * One-tap setup through Shizuku: writes the accessibility and notification-listener lists, the battery exemption
 * and the runtime permissions from a shell process Shizuku starts for us ([UserService]).
 *
 * Nothing runs without the user's tap: [grantAll] is only called from the permissions screen, and Shizuku itself
 * asks for its permission the first time. Without Shizuku the screen keeps the per-permission settings links.
 */
object ShizukuGrant {
    const val REQUEST_CODE = 4201
    private const val MANAGER_PACKAGE = "moe.shizuku.manager"
    private const val SETUP_URL = "https://shizuku.rikka.app/guide/setup/"
    private const val BIND_TIMEOUT_MS = 8_000L
    private const val REPAIR_WAIT_MS = 2_000L
    private const val REBIND_DELAY_MS = 300L
    private const val PERMISSION_TIMEOUT_MS = 60_000L

    /** What one line of the setup screen reports. */
    enum class Step { ACCESSIBILITY, NOTIFICATION_ACCESS, BATTERY, RUNTIME }

    data class Outcome(val step: Step, val ok: Boolean, val detail: String = "")

    private val mutex = Mutex()
    private var connection: ServiceConnection? = null
    private var userService: IUserService? = null

    /** Shizuku installed and running (its binder answers). */
    fun available(): Boolean = runCatching { Shizuku.pingBinder() }.getOrDefault(false)

    /** Shizuku running and this app allowed to use it. */
    fun permitted(): Boolean = runCatching {
        available() && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
    }.getOrDefault(false)

    /** Asks Shizuku for this app's permission; the result comes to [Shizuku.OnRequestPermissionResultListener]. */
    fun requestPermission() {
        runCatching { Shizuku.requestPermission(REQUEST_CODE) }
    }

    @Volatile
    private var permissionWaiter: CompletableDeferred<Boolean>? = null

    @Volatile
    private var listeningForPermission = false

    /**
     * [grantAll] when nobody is looking at the app's settings (the running dock's button): asks Shizuku for its
     * permission first when needed and waits up to a minute for the answer.
     */
    suspend fun grantAllInteractive(context: Context): List<Outcome> = withContext(Dispatchers.IO) {
        if (!available()) return@withContext listOf(Outcome(Step.ACCESSIBILITY, false, "Shizuku is not running"))
        if (!permitted() && !awaitPermission()) {
            return@withContext listOf(Outcome(Step.ACCESSIBILITY, false, "Shizuku permission was not granted"))
        }
        grantAll(context)
    }

    private suspend fun awaitPermission(): Boolean {
        val pending = CompletableDeferred<Boolean>()
        permissionWaiter = pending
        withContext(Dispatchers.Main) {
            ensurePermissionListener()
            requestPermission()
        }
        val granted = withTimeoutOrNull(PERMISSION_TIMEOUT_MS) { pending.await() } ?: false
        if (permissionWaiter === pending) permissionWaiter = null
        return granted || permitted()
    }

    /** One listener for the process; the panel has its own, both may be registered. */
    private fun ensurePermissionListener() {
        if (listeningForPermission) return
        listeningForPermission = true
        Shizuku.addRequestPermissionResultListener { code, result ->
            if (code == REQUEST_CODE) permissionWaiter?.complete(result == PackageManager.PERMISSION_GRANTED)
        }
    }

    /** Opens the Shizuku app (or its setup guide when it is not installed). */
    fun openManager(context: Context) {
        val intent = context.packageManager.getLaunchIntentForPackage(MANAGER_PACKAGE)
            ?: Intent(Intent.ACTION_VIEW, Uri.parse(SETUP_URL))
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            context.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            // No browser either: the button does nothing, the hint above it still explains the setup.
        }
    }

    /** All four steps, in the order the screen lists them. Never throws: a failed step is reported in its outcome. */
    suspend fun grantAll(context: Context): List<Outcome> = withContext(Dispatchers.IO) {
        listOf(
            grantAccessibility(context),
            grantNotificationAccess(context),
            grantBattery(context),
            grantRuntime(context),
        )
    }

    /** Whether the accessibility service is in the system's enabled list (the service may still be connecting). */
    fun accessibilityListed(context: Context): Boolean = hasComponent(
        context,
        ShizukuCommands.ACCESSIBILITY_SERVICES,
        ComponentName(context, PhoneUseAccessibilityService::class.java).flattenToString(),
    )

    private suspend fun grantAccessibility(context: Context): Outcome {
        val component = ComponentName(context, PhoneUseAccessibilityService::class.java).flattenToString()
        val current = run("settings get secure ${ShizukuCommands.ACCESSIBILITY_SERVICES}").output
        val next = ShizukuCommands.append(current, component)
        val written = if (next == current.trim()) ShellResult(true, "") else run(ShizukuCommands.putSecure(ShizukuCommands.ACCESSIBILITY_SERVICES, next))
        if (written.ok) run(ShizukuCommands.accessibilityEnabled())
        val ok = awaitComponent(context, ShizukuCommands.ACCESSIBILITY_SERVICES, component)
        return Outcome(Step.ACCESSIBILITY, ok, if (ok) "" else written.output.ifBlank { "not enabled" })
    }

    /**
     * Turns the accessibility service back on from the shell after the system dropped it, and waits for it to
     * connect (AccessibilityKeeper). A service that is still listed but unbound is taken out of the list and put
     * back, because writing the same value changes nothing. False when Shizuku is unavailable or it did not connect.
     */
    suspend fun repairAccessibility(context: Context): Boolean = withContext(Dispatchers.IO) {
        if (!permitted()) return@withContext false
        val component = ComponentName(context, PhoneUseAccessibilityService::class.java).flattenToString()
        val read = run("settings get secure ${ShizukuCommands.ACCESSIBILITY_SERVICES}")
        if (!read.ok) return@withContext false
        if (hasComponent(context, ShizukuCommands.ACCESSIBILITY_SERVICES, component)) {
            run(ShizukuCommands.putSecure(ShizukuCommands.ACCESSIBILITY_SERVICES, ShizukuCommands.without(read.output, component)))
            delay(REBIND_DELAY_MS)
        }
        run(ShizukuCommands.putSecure(ShizukuCommands.ACCESSIBILITY_SERVICES, ShizukuCommands.append(read.output, component)))
        run(ShizukuCommands.accessibilityEnabled())
        withTimeoutOrNull(REPAIR_WAIT_MS) { PhoneUseAccessibilityService.connected.first { it } } != null
    }

    private suspend fun grantNotificationAccess(context: Context): Outcome {
        val component = ComponentName(context, PhoneUseNotificationListener::class.java).flattenToString()
        val current = run("settings get secure ${ShizukuCommands.NOTIFICATION_LISTENERS}").output
        val next = ShizukuCommands.append(current, component)
        val written = if (next == current.trim()) ShellResult(true, "") else run(ShizukuCommands.putSecure(ShizukuCommands.NOTIFICATION_LISTENERS, next))
        val ok = awaitComponent(context, ShizukuCommands.NOTIFICATION_LISTENERS, component)
        return Outcome(Step.NOTIFICATION_ACCESS, ok, if (ok) "" else written.output.ifBlank { "not enabled" })
    }

    private suspend fun grantBattery(context: Context): Outcome {
        val pm = context.getSystemService(PowerManager::class.java)
        if (pm?.isIgnoringBatteryOptimizations(context.packageName) == true) return Outcome(Step.BATTERY, true)
        val result = run(ShizukuCommands.battery(context.packageName))
        val ok = pm?.isIgnoringBatteryOptimizations(context.packageName) == true
        return Outcome(Step.BATTERY, ok, if (ok) "" else result.output.ifBlank { "not exempt" })
    }

    private suspend fun grantRuntime(context: Context): Outcome {
        val permissions = runtimePermissions(Build.VERSION.SDK_INT)
        val failed = ArrayList<String>()
        for (permission in permissions) {
            if (context.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED) continue
            run(ShizukuCommands.grant(context.packageName, permission))
            if (context.checkSelfPermission(permission) != PackageManager.PERMISSION_GRANTED) {
                failed += permission.substringAfterLast('.')
            }
        }
        val granted = permissions.count { context.checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED }
        val detail = buildString {
            append("$granted/${permissions.size}")
            if (failed.isNotEmpty()) append(" · ").append(failed.joinToString(", "))
        }
        return Outcome(Step.RUNTIME, failed.isEmpty(), detail)
    }

    private fun runtimePermissions(sdk: Int): List<String> = buildList {
        add(android.Manifest.permission.ACCESS_FINE_LOCATION)
        add(android.Manifest.permission.ACCESS_COARSE_LOCATION)
        add(android.Manifest.permission.RECORD_AUDIO)
        add(android.Manifest.permission.READ_CALENDAR)
        add(android.Manifest.permission.WRITE_CALENDAR)
        if (sdk >= 33) add(android.Manifest.permission.READ_MEDIA_IMAGES) else add(android.Manifest.permission.READ_EXTERNAL_STORAGE)
        if (sdk >= 33) add(android.Manifest.permission.POST_NOTIFICATIONS)
    }

    private fun hasComponent(context: Context, key: String, component: String): Boolean {
        val value = Settings.Secure.getString(context.contentResolver, key) ?: return false
        return value.split(':').any { it.trim() == component }
    }

    /** Settings writes are visible at once on most builds; a slow provider gets a few short retries. */
    private suspend fun awaitComponent(context: Context, key: String, component: String): Boolean {
        repeat(5) {
            if (hasComponent(context, key, component)) return true
            delay(120)
        }
        return hasComponent(context, key, component)
    }

    private data class ShellResult(val ok: Boolean, val output: String)

    private suspend fun run(command: String): ShellResult {
        val service = boundService() ?: return ShellResult(false, "Shizuku is not running")
        return try {
            val raw = service.exec(command)
            val split = raw.indexOf('\n')
            val code = if (split >= 0) raw.substring(0, split).trim().toIntOrNull() else raw.trim().toIntOrNull()
            val output = if (split >= 0) raw.substring(split + 1).trim() else ""
            ShellResult(code == 0, output)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            userService = null
            ShellResult(false, e.message ?: e.javaClass.simpleName)
        }
    }

    /** The bound shell service, binding it once per process; null when Shizuku is off or binding failed. */
    private suspend fun boundService(): IUserService? = mutex.withLock {
        userService?.let { if (it.asBinder().pingBinder()) return@withLock it else userService = null }
        if (!permitted()) return@withLock null
        val args = Shizuku.UserServiceArgs(ComponentName(BuildConfig.APPLICATION_ID, UserService::class.java.name))
            .daemon(false)
            .processNameSuffix("shizuku")
            .debuggable(BuildConfig.DEBUG)
            .version(BuildConfig.VERSION_CODE)
        connection?.let { runCatching { Shizuku.unbindUserService(args, it, false) } }
        connection = null
        val bound = CompletableDeferred<IUserService?>()
        val conn = object : ServiceConnection {
            override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
                val service = binder?.let { IUserService.Stub.asInterface(it) }
                userService = service
                bound.complete(service)
            }

            override fun onServiceDisconnected(name: ComponentName?) {
                userService = null
            }
        }
        try {
            withContext(Dispatchers.Main) { Shizuku.bindUserService(args, conn) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            return@withLock null
        }
        connection = conn
        withTimeoutOrNull(BIND_TIMEOUT_MS) { bound.await() }
    }
}

typealias GrantOutcome = ShizukuGrant.Outcome
typealias GrantStep = ShizukuGrant.Step

