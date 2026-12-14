package com.phoneuse.agent

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import com.phoneuse.model.ToolSpec
import kotlinx.serialization.json.JsonObject

/**
 * The system clipboard. copy_text puts text there for any app's Paste (or for paste_text); the text is the user's
 * own, so it never marks a run third-party. Reading the clipboard in the background is restricted by Android, so
 * paste_text pastes through the target app instead of reading it here.
 */
internal class ClipboardModule(private val app: Context?) : ToolModule {
    override val specs: List<ToolSpec> get() = SPECS

    override val userText: Set<String> = setOf("copy_text")

    override suspend fun run(name: String, args: JsonObject, context: ToolContext): ToolResult = when (name) {
        "copy_text" -> {
            val text = args.requireStr("text")
            if (text.isEmpty()) return fail("text is empty")
            val ctx = app ?: return fail("the clipboard is not available here")
            val clipboard = ctx.getSystemService(ClipboardManager::class.java) ?: return fail("the clipboard is not available")
            clipboard.setPrimaryClip(ClipData.newPlainText(CLIP_LABEL, text))
            ok("Copied ${text.length} characters to the clipboard. Paste it in the app with its Paste, or into a field with paste_text.")
        }
        else -> fail("unknown tool $name")
    }

    private fun ok(output: String) = ToolResult(output, null, null, null, fact = ActionFact.Returned)

    private fun fail(reason: String) = ToolResult("ERROR: $reason", null, null, null, fact = ActionFact.Failed)

    companion object {
        /** Shown by some keyboards as the clip's label; it names the app, not the text. */
        private const val CLIP_LABEL = "OpenPhoneUse"

        val SPECS: List<ToolSpec> = listOf(
            ToolSpec(
                "copy_text",
                "Copy text to the phone's clipboard, so the user can paste it in any app (or paste_text can put it in a " +
                    "field). Use it for a long answer, code or address instead of retyping.",
                schema(required = listOf("text"), props = mapOf("text" to prop("string", "Text to copy."))),
            ),
        )
    }
}
