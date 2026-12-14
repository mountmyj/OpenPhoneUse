package com.phoneuse.files

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class DocsStoreTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private fun store() = DocsStore(tmp.newFolder("docs"))

    @Test
    fun `write, read and list keep the text`() {
        val s = store()
        s.write("notes", "hello")
        s.append("notes", " world")
        assertEquals("hello world", s.read("notes"))
        s.write("code.md", "fun main() {}")
        assertEquals("fun main() {}", s.read("code"))
        val docs = s.list()
        assertEquals(setOf("notes", "code"), docs.map { it.name }.toSet())
        assertEquals(11, docs.first { it.name == "notes" }.chars)
        assertNull(s.read("missing"))
    }

    @Test
    fun `write replaces the old text`() {
        val s = store()
        s.write("a", "one")
        s.write("a", "two")
        assertEquals("two", s.read("a"))
    }

    @Test
    fun `a name cannot leave the docs folder`() {
        val s = store()
        for (bad in listOf("", "  ", ".", "..", "a/b", "..\\x", "a:b")) {
            val failed = runCatching { s.write(bad, "x") }.isFailure
            assertTrue(bad, failed)
        }
    }

    @Test
    fun `names may be unicode`() {
        val s = store()
        s.write("周报 2026", "内容")
        assertEquals("内容", s.read("周报 2026"))
    }
}
