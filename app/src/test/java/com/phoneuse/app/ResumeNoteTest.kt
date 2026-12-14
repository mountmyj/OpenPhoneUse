package com.phoneuse.app

import com.phoneuse.chat.CheckpointStatus
import com.phoneuse.chat.RunCheckpoint
import com.phoneuse.chat.StepLog
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ResumeNoteTest {
    private fun checkpoint(
        steps: List<StepLog> = listOf(StepLog("Opened Settings"), StepLog("Turned on dark mode")),
        plan: String? = "In progress · Alarm\nPending · Do Not Disturb",
        draft: String = "",
    ) = RunCheckpoint(
        conversationId = 7,
        request = "Get my phone ready for bed",
        steps = steps,
        plan = plan,
        lastAction = "Tap [3] Dark theme",
        sawCard = false,
        draft = draft,
        status = CheckpointStatus.STOPPED,
        startedAt = 1,
        updatedAt = 2,
    )

    @Test
    fun namesTheRequestTheStepsAndThePlan() {
        val note = ResumeNote.build(checkpoint())
        assertTrue(note, note.contains("Get my phone ready for bed"))
        assertTrue(note, note.contains("Opened Settings"))
        assertTrue(note, note.contains("Turned on dark mode"))
        assertTrue(note, note.contains("In progress · Alarm"))
        assertTrue(note, note.contains("Tap [3] Dark theme"))
    }

    @Test
    fun keepsTheLastTwentyStepsOnly() {
        val steps = (1..25).map { StepLog("step $it") }
        val note = ResumeNote.build(checkpoint(steps = steps))
        assertFalse(note, note.contains("step 1\n"))
        assertTrue(note, note.contains("step 25"))
    }

    @Test
    fun includesAPartialAnswerAndSaysNotToRepeatIt() {
        val note = ResumeNote.build(checkpoint(draft = "Here is the plan so far"))
        assertTrue(note, note.contains("Here is the plan so far"))
        assertTrue(note, note.contains("Do not repeat", ignoreCase = true) || note.contains("다시 쓰지"))
    }
}
