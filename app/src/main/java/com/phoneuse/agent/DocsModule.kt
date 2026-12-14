package com.phoneuse.agent

import android.content.Context
import com.phoneuse.files.DocsStore
import com.phoneuse.model.ToolSpec
import kotlinx.serialization.json.JsonObject

/**
 * Documents kept in the app (filesDir/docs, one Markdown file each): long text or code the user wants to write
 * once, keep, and reuse. They are the user's own text, so reading them never marks a run as having read
 * third-party content. The app's Docs screen edits the same files.
 */
internal class DocsModule(private val app: Context?) : ToolModule {
    override val specs: List<ToolSpec> get() = SPECS

    override val userText: Set<String> = setOf("read_doc", "list_docs")

    override suspend fun run(name: String, args: JsonObject, context: ToolContext): ToolResult {
        val store = app?.let { DocsStore.app(it) }
            ?: return fail("documents are not available here")
        return try {
            when (name) {
                "write_doc" -> {
                    val text = args.requireStr("text")
                    require(text.length <= DocsStore.MAX_CHARS) { "text is longer than ${DocsStore.MAX_CHARS} characters" }
                    val doc = store.write(args.requireStr("name"), text)
                    ok("Saved doc '${doc.name}' (${doc.chars} characters).")
                }
                "append_doc" -> {
                    val text = args.requireStr("text")
                    val doc = store.append(args.requireStr("name"), text)
                    ok("Added ${text.length} characters to doc '${doc.name}' (now ${doc.chars}).")
                }
                "read_doc" -> {
                    val docName = args.requireStr("name")
                    val text = store.read(docName) ?: return fail("no doc named '$docName'")
                    val shown = if (text.length > READ_CHARS) text.take(READ_CHARS) + "\n… (cut at $READ_CHARS characters; open the doc in the app to see the rest)" else text
                    ok("Doc '$docName' (${text.length} characters):\n\n$shown")
                }
                "list_docs" -> {
                    val docs = store.list()
                    if (docs.isEmpty()) {
                        ok("No docs yet. Write one with write_doc.")
                    } else {
                        ok("Docs, newest first:\n" + docs.joinToString("\n") { "- ${it.name} (${it.chars} characters)" })
                    }
                }
                else -> fail("unknown tool $name")
            }
        } catch (e: IllegalArgumentException) {
            fail("invalid arguments: ${e.message}")
        } catch (e: Exception) {
            fail(e.message ?: "document error")
        }
    }

    private fun ok(output: String) = ToolResult(output, null, null, null, fact = ActionFact.Returned)

    private fun fail(reason: String) = ToolResult("ERROR: $reason", null, null, null, fact = ActionFact.Failed)

    companion object {
        /** What read_doc shows at most: enough for a script or a long note, not a whole book in the prompt. */
        const val READ_CHARS = 12_000

        private val docName = prop("string", "Document name (a name, not a path; the .md ending is optional).")

        val SPECS: List<ToolSpec> = listOf(
            ToolSpec(
                "write_doc",
                "Save a document in the app, replacing it if it exists. Use it for text or code the user wants to keep " +
                    "or reuse (a letter, a script, a long message). The user can open and edit it in the app's Docs screen.",
                schema(
                    required = listOf("name", "text"),
                    props = mapOf(
                        "name" to docName,
                        "text" to prop("string", "The whole document."),
                    ),
                ),
            ),
            ToolSpec(
                "append_doc",
                "Add text to the end of a document (a new one starts with it).",
                schema(
                    required = listOf("name", "text"),
                    props = mapOf(
                        "name" to docName,
                        "text" to prop("string", "Text to add."),
                    ),
                ),
            ),
            ToolSpec(
                "read_doc",
                "Read a document saved in the app. Shows at most $READ_CHARS characters.",
                schema(required = listOf("name"), props = mapOf("name" to docName)),
            ),
            ToolSpec(
                "list_docs",
                "List the documents saved in the app.",
                schema(),
            ),
        )
    }
}
