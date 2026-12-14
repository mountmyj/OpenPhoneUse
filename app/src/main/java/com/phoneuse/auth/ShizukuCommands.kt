package com.phoneuse.auth

/**
 * The shell commands one-tap setup runs, as plain strings so they can be tested on the JVM.
 * Secure settings hold a colon-separated list; a component that is already there is never added twice.
 */
internal object ShizukuCommands {
    const val ACCESSIBILITY_SERVICES = "enabled_accessibility_services"
    const val ACCESSIBILITY_ENABLED = "accessibility_enabled"
    const val NOTIFICATION_LISTENERS = "enabled_notification_listeners"

    /** [current] with [component] appended (or unchanged when it is already listed). */
    fun append(current: String?, component: String): String {
        val listed = current?.trim().orEmpty().takeUnless { it.isEmpty() || it == "null" }.orEmpty()
        if (listed.isEmpty()) return component
        if (listed.split(':').any { it.trim() == component }) return listed.trimEnd(':')
        return "$listed:$component"
    }

    /** [current] without [component]; the other services keep their order. Removing and re-adding forces a rebind. */
    fun without(current: String?, component: String): String =
        current?.split(':')?.map { it.trim() }?.filter { it.isNotEmpty() && it != component }?.joinToString(":").orEmpty()

    /** The settings value is single-quoted for sh; settings values never contain a single quote, but escape it. */
    fun quote(value: String): String = "'" + value.replace("'", "'\\''") + "'"

    fun putSecure(key: String, value: String): String = "settings put secure $key ${quote(value)}"

    fun accessibilityEnabled(): String = "settings put secure $ACCESSIBILITY_ENABLED 1"

    fun grant(pkg: String, permission: String): String = "pm grant $pkg $permission"

    fun battery(pkg: String): String = "cmd deviceidle whitelist +$pkg"
}
