package com.phoneuse.files

import android.content.Context
import java.io.File

/**
 * The app's own documents: one Markdown file per doc under [dir] (filesDir/docs). They are the user's text, not
 * files on the phone, so no storage permission is needed. A name is a name, never a path.
 */
class DocsStore(private val dir: File) {

    data class Doc(val name: String, val chars: Int, val updatedAt: Long)

    /** Every doc, newest first. */
    fun list(): List<Doc> = (dir.listFiles() ?: emptyArray())
        .filter { it.isFile && it.extension == "md" }
        .mapNotNull { file ->
            val text = runCatching { file.readText() }.getOrNull() ?: return@mapNotNull null
            Doc(file.nameWithoutExtension, text.length, file.lastModified())
        }
        .sortedByDescending { it.updatedAt }

    fun read(name: String): String? = file(name).takeIf { it.isFile }?.readText()

    /** Writes [name]; when an existing doc is renamed ([from] is its old name), the old file is removed. */
    fun write(name: String, text: String, from: String? = null): Doc {
        val file = file(name)
        val old = from?.let { file(it) }
        if (old != null && old != file) {
            require(old.isFile) { "no doc named '$from'" }
            require(!file.exists()) { "a doc named '$name' already exists" }
        }
        file.parentFile?.mkdirs()
        file.writeText(text)
        if (old != null && old != file) old.delete()
        return Doc(file.nameWithoutExtension, text.length, file.lastModified())
    }

    /** Removes the doc; false when it was not there. */
    fun delete(name: String): Boolean = file(name).delete()

    /** [write] with [text] after what the doc holds now (a new doc starts with it). */
    fun append(name: String, text: String): Doc {
        val file = file(name)
        val current = if (file.isFile) file.readText() else ""
        return write(name, current + text)
    }

    /** The file for [name]; a separator or a name that is only dots could leave [dir], so both are refused. */
    private fun file(name: String): File {
        val n = name.trim().removeSuffix(".md")
        require(n.isNotEmpty()) { "name is empty" }
        require(n.length <= MAX_NAME) { "name is longer than $MAX_NAME characters" }
        require(n != "." && n != ".." && n.none { it in "/\\:*?\"<>|" }) { "name must not contain / \\ : * ? \" < > |" }
        val file = File(dir, "$n.md")
        require(file.canonicalFile.parentFile == dir.canonicalFile) { "name must not contain a path" }
        return file
    }

    companion object {
        const val MAX_NAME = 80

        /** One doc's size: long enough for a file of text, small enough to keep the app's storage and prompts sane. */
        const val MAX_CHARS = 200_000

        /** The app's docs folder. */
        fun app(context: Context) = DocsStore(File(context.filesDir, "docs"))
    }
}
