package com.phoneuse.app

import com.phoneuse.agent.FailureReason
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The error card's rules, with no Android: what the user is told and which button is offered. */
class RunFailureTest {
    @Test fun serviceKindFollowsTheLiveConnection() {
        assertEquals(FailureKind.SERVICE_MISSING, FailureRules.kind(FailureReason.SERVICE, false))
        assertEquals(FailureKind.SERVICE_LOST, FailureRules.kind(FailureReason.SERVICE, true))
    }

    @Test fun aLiveServiceIsNeverAskedToBeTurnedOn() {
        for (kind in listOf(FailureKind.SERVICE_MISSING, FailureKind.SERVICE_LOST)) {
            val live = FailureRules.actions(kind, accessibilityConnected = true)
            assertFalse("$kind offered accessibility while connected", FailureAction.OPEN_ACCESSIBILITY in live)
            val off = FailureRules.actions(kind, accessibilityConnected = false)
            assertTrue("$kind did not offer accessibility while off", FailureAction.OPEN_ACCESSIBILITY in off)
            assertFalse("$kind offered retry while off", FailureAction.RETRY in off)
        }
    }

    @Test fun overlayFailureOffersRetryNotAccessibility() {
        assertEquals(
            listOf(FailureAction.RETRY),
            FailureRules.actions(FailureKind.OVERLAY_FAILED, accessibilityConnected = false),
        )
    }

    @Test fun authAndQuotaOpenSettings() {
        for (kind in listOf(FailureKind.NOT_SIGNED_IN, FailureKind.AUTH, FailureKind.QUOTA)) {
            assertEquals(listOf(FailureAction.OPEN_SETTINGS), FailureRules.actions(kind, accessibilityConnected = true))
        }
    }

    @Test fun contextOverflowHasNoRetry() {
        assertTrue(FailureRules.actions(FailureKind.CONTEXT_OVERFLOW, accessibilityConnected = true).isEmpty())
    }

    @Test fun everyKindHasATitle() {
        for (kind in FailureKind.entries) assertTrue("$kind has no title", FailureRules.title(kind).isNotBlank())
    }

    @Test fun aReconnectedServiceDoesNotStillSayItIsOff() {
        assertNotEquals(
            FailureRules.title(FailureKind.SERVICE_MISSING),
            FailureRules.title(FailureKind.SERVICE_MISSING, accessibilityConnected = true),
        )
    }

    @Test fun detailsCarryTechnicalFactsOnly() {
        val details = FailureRules.details(
            FailureKind.NETWORK,
            provider = "dashscope.aliyuncs.com",
            model = "qwen-plus",
            httpStatus = null,
            steps = 4,
            exception = "ModelException",
        )
        assertTrue(details.any { it.second == FailureKind.NETWORK.name })
        assertTrue(details.any { it.second == "dashscope.aliyuncs.com · qwen-plus" })
        assertTrue(details.any { it.second == "4" })
        assertTrue(details.any { it.second == "ModelException" })
        assertFalse("a null HTTP status must not be shown", details.any { it.first == "HTTP" })
    }

    @Test fun httpStatusAppearsWhenKnown() {
        val details = FailureRules.details(FailureKind.AUTH, null, null, httpStatus = 401, steps = 0, exception = null)
        assertTrue(details.any { it.first == "HTTP" && it.second == "401" })
        assertFalse("zero steps is not a fact worth a row", details.any { it.second == "0" })
    }
}
