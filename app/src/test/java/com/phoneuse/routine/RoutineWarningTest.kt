package com.phoneuse.routine

import com.phoneuse.i18n.Lang
import org.junit.After
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** The routine row's reason line, especially "enabled but not connected yet" vs "off". */
class RoutineWarningTest {
    private var saved = true

    @Before
    fun english() {
        saved = Lang.korean
        Lang.korean = false
    }

    @After
    fun restore() {
        Lang.korean = saved
    }

    private fun deviceRoutine() = Routine(
        title = "Charging",
        trigger = Trigger.Device(DeviceKind.CHARGER_CONNECTED),
        action = RoutineAction.Ask("Tell me tomorrow's schedule", needsDevice = true),
    )

    @Test
    fun connectedServiceHasNoWarning() {
        assertNull(RoutinePermissions.warning(deviceRoutine(), accessibilityOn = true, accessibilityEnabled = true, placesPaused = false))
    }

    @Test
    fun enabledButNotConnectedIsNotReportedAsOff() {
        val w = RoutinePermissions.warning(deviceRoutine(), accessibilityOn = false, accessibilityEnabled = true, placesPaused = false)
        assertTrue(w, "Accessibility is turned on, but the service is not connected yet" in w!!)
        assertTrue(w, "Turn on OpenPhoneUse" !in w)
    }

    @Test
    fun offSaysToTurnItOn() {
        val w = RoutinePermissions.warning(deviceRoutine(), accessibilityOn = false, accessibilityEnabled = false, placesPaused = false)
        assertTrue(w, "Turn on OpenPhoneUse in Settings" in w!!)
    }

    @Test
    fun aRoutineThatNeedsNoAccessibilityHasNoWarning() {
        val notify = Routine(title = "Reminder", trigger = Trigger.Time(9, 0), action = RoutineAction.Notify("Ping"))
        assertNull(RoutinePermissions.warning(notify, accessibilityOn = false, accessibilityEnabled = false, placesPaused = false))
    }

    @Test
    fun pausedPlacesWin() {
        val place = Routine(
            title = "Work",
            trigger = Trigger.Place("Work", 1.0, 2.0),
            action = RoutineAction.Notify("Arrived"),
        )
        val w = RoutinePermissions.warning(place, accessibilityOn = true, accessibilityEnabled = true, placesPaused = true)
        assertTrue(w, "location is off" in w!!)
    }
}
