package com.phoneuse.service

import org.junit.Assert.assertEquals
import org.junit.Test

class AccessibilityKeeperTest {

    private val lost = KeeperRules.Trigger.LOST
    private val boot = KeeperRules.Trigger.BOOT
    private val periodic = KeeperRules.Trigger.PERIODIC

    private fun decide(trigger: KeeperRules.Trigger, on: Boolean = true, listed: Boolean = true, connected: Boolean = false) =
        KeeperRules.decide(trigger, on, listed, connected)

    @Test
    fun `a live service needs nothing`() {
        assertEquals(KeeperRules.Action.NONE, decide(lost, connected = true))
        assertEquals(KeeperRules.Action.NONE, decide(boot, connected = true))
        assertEquals(KeeperRules.Action.NONE, decide(periodic, connected = true))
    }

    @Test
    fun `the switch turns every automatic action off`() {
        assertEquals(KeeperRules.Action.NONE, decide(lost, on = false))
        assertEquals(KeeperRules.Action.NONE, decide(boot, on = false))
        assertEquals(KeeperRules.Action.NONE, decide(periodic, on = false, listed = true))
    }

    @Test
    fun `a drop during use is repaired`() {
        assertEquals(KeeperRules.Action.REPAIR, decide(lost, listed = false))
    }

    @Test
    fun `after a reboot only offer the one-tap restore`() {
        assertEquals(KeeperRules.Action.NOTIFY, decide(boot, listed = false))
        assertEquals(KeeperRules.Action.NOTIFY, decide(boot, listed = true))
    }

    @Test
    fun `the periodic check repairs a service the system left enabled`() {
        assertEquals(KeeperRules.Action.REPAIR, decide(periodic, listed = true))
        // Turned off in system settings: leave it off, the user meant it.
        assertEquals(KeeperRules.Action.NONE, decide(periodic, listed = false))
    }
}
