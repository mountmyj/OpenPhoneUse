package com.phoneuse.chat

/**
 * Where an interrupted run stopped, so the next launch can offer to continue it instead of starting over.
 * Saved at step boundaries and while the answer streams; [status] tells whether it can be resumed.
 */
data class RunCheckpoint(
    val conversationId: Long,
    /** The user's request; it is also the last user message of the conversation. */
    val request: String,
    val steps: List<StepLog>,
    /** The model's last checklist (plain text), or null when it never wrote one. */
    val plan: String?,
    /** The last action the run announced (for the resume note). */
    val lastAction: String?,
    /** A confirmation card was shown before the interruption: ask again before resuming. */
    val sawCard: Boolean,
    /** The answer text streamed so far, if any. */
    val draft: String,
    val status: CheckpointStatus,
    val startedAt: Long,
    val updatedAt: Long,
) {
    val stepCount: Int get() = steps.size

    companion object {
        /** How long an interrupted task stays resumable. */
        const val KEEP_MS = 7L * 24 * 60 * 60 * 1000
    }
}

enum class CheckpointStatus(val resumable: Boolean) {
    /** Saved while the run was going: the process died or is still working. */
    RUNNING(true),

    /** The user stopped it, or the accessibility service went away. */
    STOPPED(true),

    /** The run finished; the checkpoint is removed. */
    DONE(false),

    /** A model or tool error ended it; starting over is the only way. */
    FAILED(false),
}
