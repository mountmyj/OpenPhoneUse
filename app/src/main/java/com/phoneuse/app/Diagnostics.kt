package com.phoneuse.app

import android.content.Context
import android.os.Build
import com.phoneuse.BuildConfig
import com.phoneuse.i18n.Lang
import java.io.File
import java.time.LocalTime
import java.time.format.DateTimeFormatter

/**
 * The app's small crash/event log for the Settings "diagnostics" report. It holds no screen text, no message text
 * and no API key: callers log counts, codes and class names, [redact] removes key-shaped strings as a backstop, and
 * only the last [MAX_LINES] lines are kept, in memory and in a capped file so a crash survives the process.
 */
internal object Diagnostics {
    private const val MAX_LINES = 500
    private const val MAX_FILE_BYTES = 200_000L
    private const val FILE_NAME = "diagnostics.log"

    private val lock = Any()
    private val lines = ArrayDeque<String>()
    private val clock = DateTimeFormatter.ofPattern("HH:mm:ss.SSS")

    @Volatile
    private var appContext: Context? = null

    /** Call once from Application.onCreate: loads the previous session's tail and records uncaught crashes. */
    fun init(context: Context) {
        appContext = context.applicationContext
        synchronized(lock) {
            if (lines.isEmpty()) {
                try {
                    val file = File(context.filesDir, FILE_NAME)
                    if (file.exists()) file.readLines().takeLast(MAX_LINES).forEach { lines.addLast(it) }
                } catch (_: Exception) {
                    // A missing or unreadable log just means this session starts empty.
                }
            }
        }
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            crash(error)
            previous?.uncaughtException(thread, error)
        }
        log("app start ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}) sdk=${Build.VERSION.SDK_INT}")
    }

    /** Records one line; never throws. Split multi-line input: a report reads one event per line. */
    fun log(event: String) {
        val entry = LocalTime.now().format(clock) + " " + redact(event).lineSequence().joinToString(" ").take(1_000)
        synchronized(lock) {
            lines.addLast(entry)
            while (lines.size > MAX_LINES) lines.removeFirst()
            append(entry)
        }
    }

    private fun crash(error: Throwable) {
        log("CRASH ${error.javaClass.simpleName}: ${error.message}")
        log(error.stackTraceToString().take(4_000))
    }

    /** The text the copy button puts on the clipboard: app/device facts, [extra] lines, then the recent events. */
    fun snapshot(extra: List<String> = emptyList()): String = synchronized(lock) {
        buildString {
            appendLine("OpenPhoneUse ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
            appendLine("Android ${Build.VERSION.RELEASE} SDK ${Build.VERSION.SDK_INT} · ${Build.MANUFACTURER} ${Build.MODEL}")
            appendLine("Language ${Lang.name}")
            extra.forEach { appendLine(redact(it)) }
            appendLine("--- recent events ---")
            lines.reversed().forEach { appendLine(it) }
        }
    }

    /** Removes key-shaped strings from [text]; shared with the card's copy button. */
    fun redact(text: String): String = text
        .replace(Regex("""sk-[A-Za-z0-9_\-]{8,}"""), "sk-***")
        .replace(Regex("""(?i)bearer\s+[A-Za-z0-9._\-]+"""), "Bearer ***")
        .replace(Regex("""(?i)(api[_-]?key)\s*[=:]\s*[^\s&,"]+"""), "$1=***")
        .replace(Regex("""(?i)((?:access|refresh)?_?token)\s*=\s*[^\s&,"]+"""), "$1=***")

    private fun append(entry: String) {
        val context = appContext ?: return
        try {
            val file = File(context.filesDir, FILE_NAME)
            if (file.length() > MAX_FILE_BYTES) {
                val tail = file.readLines().takeLast(MAX_LINES * 2)
                file.writeText(tail.joinToString("\n", postfix = "\n"))
            }
            file.appendText(entry + "\n")
        } catch (_: Exception) {
            // Logging must never break the run or the crash handler.
        }
    }
}
