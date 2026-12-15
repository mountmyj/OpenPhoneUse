package com.phoneuse.agent

import com.phoneuse.risk.RiskCategory
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LiveFullControlGateTest {

    private class BlockingGate(val answer: Boolean) : UserGate {
        var asked = 0
        var cancelled = false
        val release = CompletableDeferred<Unit>()

        override suspend fun confirm(category: RiskCategory, summary: String): Boolean {
            asked++
            try {
                release.await()
                return answer
            } catch (e: kotlinx.coroutines.CancellationException) {
                cancelled = true
                throw e
            }
        }

        override suspend fun ask(question: String, options: List<String>): String = "answer"

        override suspend fun handToUser(reason: String) = Unit
    }

    @Test fun armedPassesWithoutAsking() = runTest {
        val inner = BlockingGate(answer = false)
        val armed = MutableStateFlow(true)
        assertTrue(LiveFullControlGate(inner, armed).confirm(RiskCategory.MONEY, "pay"))
        assertEquals(0, inner.asked)
    }

    @Test fun armingWhileTheCardWaitsPassesAndDropsTheCard() = runTest {
        val inner = BlockingGate(answer = false)
        val armed = MutableStateFlow(false)
        val gate = LiveFullControlGate(inner, armed)
        val call = launch { assertTrue(gate.confirm(RiskCategory.MONEY, "pay")) }
        testScheduler.advanceUntilIdle()
        assertEquals(1, inner.asked)
        assertFalse(call.isCompleted)
        armed.value = true
        testScheduler.advanceUntilIdle()
        assertTrue(call.isCompleted)
        assertTrue(inner.cancelled)
    }

    @Test fun offForwardsTheAnswer() = runTest {
        val inner = BlockingGate(answer = false)
        val gate = LiveFullControlGate(inner, MutableStateFlow(false))
        val call = launch { assertFalse(gate.confirm(RiskCategory.DELETE, "delete")) }
        testScheduler.advanceUntilIdle()
        inner.release.complete(Unit)
        testScheduler.advanceUntilIdle()
        assertTrue(call.isCompleted)
    }

    @Test fun questionsAndHandOffsStillReachTheUser() = runTest {
        val gate = LiveFullControlGate(FakeUserGate().apply { askResult = "answer" }, MutableStateFlow(true))
        assertEquals("answer", gate.ask("Which one?", listOf("a", "b")))
        gate.handToUser("password")
    }
}
