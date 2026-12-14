package com.phoneuse.auth

import org.junit.Assert.assertEquals
import org.junit.Test

class ShizukuCommandsTest {

    private val service = "com.phoneuse/com.phoneuse.service.PhoneUseAccessibilityService"

    @Test
    fun `append to an unset list is just the component`() {
        assertEquals(service, ShizukuCommands.append(null, service))
        assertEquals(service, ShizukuCommands.append("", service))
        assertEquals(service, ShizukuCommands.append("null", service))
        assertEquals(service, ShizukuCommands.append(" null ", service))
    }

    @Test
    fun `append keeps the services already enabled`() {
        assertEquals("a/a.S:a/a.T:$service", ShizukuCommands.append("a/a.S:a/a.T", service))
    }

    @Test
    fun `append never lists the component twice`() {
        assertEquals("a/a.S:$service", ShizukuCommands.append("a/a.S:$service", service))
        assertEquals("a/a.S:$service", ShizukuCommands.append("a/a.S:$service:", service))
    }

    @Test
    fun `without removes only our component and keeps the others`() {
        assertEquals("a/a.S:b/b.T", ShizukuCommands.without("a/a.S:$service:b/b.T", service))
        assertEquals("a/a.S", ShizukuCommands.without(" a/a.S : $service ", service))
        assertEquals("", ShizukuCommands.without(service, service))
        assertEquals("", ShizukuCommands.without(null, service))
    }

    @Test
    fun `secure settings are single quoted and escaped`() {
        assertEquals("settings put secure enabled_accessibility_services 'a:b'", ShizukuCommands.putSecure(ShizukuCommands.ACCESSIBILITY_SERVICES, "a:b"))
        assertEquals("'it'\\''s'", ShizukuCommands.quote("it's"))
    }

    @Test
    fun `the commands name the package and permission`() {
        assertEquals("pm grant com.phoneuse android.permission.RECORD_AUDIO", ShizukuCommands.grant("com.phoneuse", "android.permission.RECORD_AUDIO"))
        assertEquals("cmd deviceidle whitelist +com.phoneuse", ShizukuCommands.battery("com.phoneuse"))
        assertEquals("settings put secure accessibility_enabled 1", ShizukuCommands.accessibilityEnabled())
    }
}
