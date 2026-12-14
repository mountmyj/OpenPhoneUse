package com.phoneuse.service

import android.content.Context
import android.util.Log
import com.phoneuse.app.AppGraph
import com.phoneuse.app.Diagnostics
import com.phoneuse.auth.ShizukuGrant
import com.phoneuse.notify.Notifier
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Keeps the accessibility service on while the app runs. When the system drops it (vivo does this when another
 * app comes to the front), Shizuku writes the setting back and the service reconnects in place, so a task is not
 * interrupted. Without Shizuku a notification offers one tap to restore, and the chat shows a banner.
 * Settings "Keep accessibility on" turns the automatic part off for good.
 */
internal object AccessibilityKeeper {
    private const val TAG = "PhoneUse"

    /** A service switched off and on by the user reconnects within about a second: do not fight that. */
    private const val LOST_DEBOUNCE_MS = 2_000L

    /** After a reboot the service takes a while to bind, and Shizuku is not running yet. */
    private const val BOOT_DELAY_MS = 10_000L

    /** A service that is still connecting gets this long before it counts as off (a worker can start the process). */
    private const val SETTLE_MS = 3_000L

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var watcher: Job? = null

    private val _needsUser = MutableStateFlow(false)

    /** True when the service is off and nothing could turn it back on: the chat shows a banner then. */
    val needsUser: StateFlow<Boolean> = _needsUser.asStateFlow()

    /** Posted since the service was last up, so a repeated background check does not buzz again. */
    @Volatile private var alerted = false

    /** Starts watching the connection, once per process (from AppGraph.init). */
    fun start(context: Context) {
        if (watcher != null) return
        val app = context.applicationContext
        watcher = scope.launch {
            // Only a drop counts: opening the app with the service off must not switch accessibility on by itself.
            var seenConnected = false
            PhoneUseAccessibilityService.connected.collect { connected ->
                if (connected) {
                    seenConnected = true
                    recovered(app)
                } else if (seenConnected) {
                    delay(LOST_DEBOUNCE_MS)
                    if (!PhoneUseAccessibilityService.connected.value) lost(app)
                }
            }
        }
    }

    /** After a reboot or an update: offer one tap to restore, since Shizuku is not up yet. */
    fun onBoot(context: Context) {
        val app = context.applicationContext
        scope.launch {
            delay(BOOT_DELAY_MS)
            check(app, KeeperRules.Trigger.BOOT)
        }
    }

    /** The 15-minute background check (AccessibilityKeeperWorker). */
    suspend fun check(context: Context) = check(context.applicationContext, KeeperRules.Trigger.PERIODIC)

    private suspend fun lost(app: Context) {
        if (!keepAlive(app)) return
        repairOrAlert(app)
    }

    private suspend fun check(app: Context, trigger: KeeperRules.Trigger) {
        val service = PhoneUseAccessibilityService.instance
        // The flow can still say connected while this instance's connection is gone (the overlay's BadToken case).
        if (service != null && !service.isConnectionLive()) service.reportConnectionLost()
        if (PhoneUseAccessibilityService.connected.value) {
            recovered(app)
            return
        }
        delay(SETTLE_MS)
        if (PhoneUseAccessibilityService.connected.value) {
            recovered(app)
            return
        }
        val action = KeeperRules.decide(
            trigger,
            keepAlive(app),
            ShizukuGrant.accessibilityListed(app),
            PhoneUseAccessibilityService.connected.value,
        )
        when (action) {
            KeeperRules.Action.NONE -> Unit
            KeeperRules.Action.REPAIR -> repairOrAlert(app)
            KeeperRules.Action.NOTIFY -> alert(app)
        }
    }

    private suspend fun keepAlive(app: Context): Boolean = try {
        AppGraph.settings.autoKeepAlive.first()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.w(TAG, "reading the keeper setting failed", e)
        true
    }

    private suspend fun repairOrAlert(app: Context) {
        Diagnostics.log("accessibility lost; repairing")
        if (ShizukuGrant.repairAccessibility(app)) {
            Diagnostics.log("accessibility repaired")
            recovered(app)
            return
        }
        Diagnostics.log("accessibility repair failed")
        alert(app)
    }

    private fun recovered(app: Context) {
        alerted = false
        _needsUser.value = false
        Notifier.cancelAccessibilityOff(app)
    }

    private fun alert(app: Context) {
        _needsUser.value = true
        if (alerted) return
        alerted = true
        if (Notifier.accessibilityOff(app)) Diagnostics.log("accessibility off notification posted")
    }
}

/**
 * What one check should do, from the setting, the system's enabled list and the live connection. Pure, so the
 * rules run in JVM tests.
 */
internal object KeeperRules {
    enum class Trigger { LOST, BOOT, PERIODIC }
    enum class Action { NONE, REPAIR, NOTIFY }

    fun decide(trigger: Trigger, autoKeepAlive: Boolean, listed: Boolean, connected: Boolean): Action = when {
        connected -> Action.NONE
        !autoKeepAlive -> Action.NONE
        trigger == Trigger.BOOT -> Action.NOTIFY
        trigger == Trigger.LOST -> Action.REPAIR
        // PERIODIC: a service the user switched off in system settings stays off; one the system dropped
        // but left listed is repaired.
        listed -> Action.REPAIR
        else -> Action.NONE
    }
}
