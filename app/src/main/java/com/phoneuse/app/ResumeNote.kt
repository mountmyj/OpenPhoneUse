package com.phoneuse.app

import com.phoneuse.chat.RunCheckpoint
import com.phoneuse.i18n.tr

/**
 * The developer note that tells the model where an interrupted run stopped. The original request is already the
 * last user message in the history; this note only says what has been done, so nothing is repeated.
 */
object ResumeNote {
    private const val MAX_STEPS = 20
    private const val MAX_LINE = 200

    fun build(checkpoint: RunCheckpoint): String = buildString {
        appendLine("# Resuming an interrupted task")
        appendLine(tr("The task: ", "작업: ") + checkpoint.request.lineSequence().joinToString(" ").take(300))
        if (checkpoint.steps.isNotEmpty()) {
            appendLine(tr("Steps completed before the interruption:", "중단 전까지 진행한 단계:"))
            for (step in checkpoint.steps.takeLast(MAX_STEPS)) {
                appendLine("- " + step.text.lineSequence().joinToString(" ").take(MAX_LINE))
            }
        }
        checkpoint.lastAction?.takeIf { it.isNotBlank() }?.let {
            appendLine(tr("The last action announced: ", "마지막으로 알린 동작: ") + it.take(MAX_LINE))
        }
        checkpoint.plan?.takeIf { it.isNotBlank() }?.let {
            appendLine(tr("The plan:", "계획:"))
            appendLine(it)
        }
        if (checkpoint.draft.isNotBlank()) {
            appendLine(tr("Text already written before the interruption (do not repeat it):", "중단 전에 쓰던 답(다시 쓰지 마세요):"))
            appendLine(checkpoint.draft.take(MAX_LINE))
        }
        appendLine(
            tr(
                "Continue from the current screen. Do not repeat steps that are already done; if the screen differs, adapt to it.",
                "지금 화면에서 이어서 하세요. 이미 끝난 단계는 반복하지 말고, 화면이 다르면 그에 맞게 진행하세요.",
            ),
        )
    }
}
