package com.phoneuse.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

/** The diagnostics report must never carry an API key or token. */
class DiagnosticsTest {
    @Test fun redactsKeysAndTokens() {
        val raw = "key=sk-abcdefgh12345678 Authorization: Bearer abc.def api_key=secret123 token=xyz"
        val out = Diagnostics.redact(raw)
        assertFalse(out, out.contains("abcdefgh12345678"))
        assertFalse(out, out.contains("abc.def"))
        assertFalse(out, out.contains("secret123"))
        assertFalse(out, out.contains("xyz"))
    }

    @Test fun leavesOrdinaryTextAlone() {
        val text = "run failed kind=NETWORK http=null steps=3"
        assertEquals(text, Diagnostics.redact(text))
    }
}
