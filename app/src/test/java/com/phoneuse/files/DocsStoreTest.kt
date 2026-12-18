package com.phoneuse.files

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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

    @Test
    fun `delete removes the doc`() {
        val s = store()
        s.write("a", "one")
        assertTrue(s.delete("a"))
        assertNull(s.read("a"))
        assertTrue(s.list().isEmpty())
        assertFalse(s.delete("a"))
    }

    @Test
    fun `renaming keeps the text and drops the old name`() {
        val s = store()
        s.write("a", "one")
        s.write("b", "two", from = "a")
        assertNull(s.read("a"))
        assertEquals("two", s.read("b"))
        assertEquals(listOf("b"), s.list().map { it.name })
        s.write("c", "three", from = "b")
        assertEquals(listOf("c"), s.list().map { it.name })
    }

    @Test
    fun `renaming onto another doc is refused`() {
        val s = store()
        s.write("a", "one")
        s.write("b", "two")
        assertTrue(runCatching { s.write("b", "three", from = "a") }.isFailure)
        assertEquals("one", s.read("a"))
        assertEquals("two", s.read("b"))
    }

    @Test
    fun `delete and rename cannot leave the docs folder`() {
        val s = store()
        s.write("a", "one")
        for (bad in listOf("", "  ", ".", "..", "a/b", "..\\x", "a:b")) {
            assertTrue(bad, runCatching { s.delete(bad) }.isFailure)
            assertTrue(bad, runCatching { s.write(bad, "x", from = "a") }.isFailure)
            assertTrue(bad, runCatching { s.write("x", "x", from = bad) }.isFailure)
        }
        assertEquals("one", s.read("a"))
    }
}
