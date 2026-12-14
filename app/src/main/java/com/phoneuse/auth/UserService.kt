package com.phoneuse.auth

import android.content.Context
import androidx.annotation.Keep
import java.util.concurrent.TimeUnit

/**
 * The shell-side of one-tap setup (see [ShizukuGrant]): Shizuku instantiates this class in a process running as
 * shell, so [exec] is a normal shell command. It is not a Service and has no manifest entry.
 */
class UserService : IUserService.Stub {

    constructor() : super()

    /** Shizuku API 13 passes a Context; kept so the shrinker cannot drop the constructor it looks for. */
    @Keep
    constructor(@Suppress("UNUSED_PARAMETER") context: Context) : super()

    override fun destroy() {
        System.exit(0)
    }

    override fun exec(command: String): String = try {
        val process = ProcessBuilder("sh", "-c", command).redirectErrorStream(true).start()
        val output = process.inputStream.bufferedReader().use { it.readText() }
        val finished = process.waitFor(COMMAND_TIMEOUT_S, TimeUnit.SECONDS)
        if (!finished) {
            process.destroyForcibly()
            "-1\ncommand timed out"
        } else {
            "${process.exitValue()}\n$output"
        }
    } catch (e: Exception) {
        "-1\n${e.javaClass.simpleName}: ${e.message}"
    }

    private companion object {
        const val COMMAND_TIMEOUT_S = 20L
    }
}
