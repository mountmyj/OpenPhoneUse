package com.phoneuse.app

import com.phoneuse.chat.ChatRepository
import com.phoneuse.chat.CheckpointStatus
import com.phoneuse.chat.RunCheckpoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch

/**
 * Writes a run's checkpoint off the run's own thread. Only the newest snapshot is kept while a write is in
 * flight ([Channel.CONFLATED]): a checkpoint is progress, not a journal, so dropping an older one is fine.
 */
internal class CheckpointSink(private val chats: ChatRepository, scope: CoroutineScope) {
    private val channel = Channel<RunCheckpoint>(Channel.CONFLATED)
    private val job = scope.launch(Dispatchers.IO) {
        for (checkpoint in channel) {
            runCatching { chats.saveCheckpoint(checkpoint) }
        }
    }

    fun save(checkpoint: RunCheckpoint) {
        channel.trySend(checkpoint)
    }

    /**
     * Stops the writer and records how the run ended: a finished run (or one with no steps) leaves no row,
     * anything else stays resumable. Waits for the writes, so a Stop does not return before the row is there.
     */
    suspend fun finish(final: RunCheckpoint?) {
        channel.close()
        job.join()
        val checkpoint = final ?: return
        runCatching {
            if (checkpoint.status == CheckpointStatus.DONE || checkpoint.steps.isEmpty()) {
                chats.deleteCheckpoint(checkpoint.conversationId)
            } else {
                chats.saveCheckpoint(checkpoint)
            }
        }
    }
}
