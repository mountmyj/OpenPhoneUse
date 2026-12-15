package com.phoneuse.agent

import com.phoneuse.risk.RiskCategory
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.selects.select

/**
 * [inner], except that arming full control mid-run passes every risk confirmation, including a card that is
 * already waiting for the user: that card is dropped and the action goes ahead. Questions and hand-offs still
 * reach the user, because they need something only the user has.
 */
class LiveFullControlGate(private val inner: UserGate, private val armed: StateFlow<Boolean>) : UserGate {

    override suspend fun confirm(category: RiskCategory, summary: String): Boolean {
        if (armed.value) return true
        return coroutineScope {
            val answer = async { inner.confirm(category, summary) }
            val on = async { armed.first { it } }
            try {
                select {
                    answer.onAwait { it }
                    on.onAwait { true }
                }
            } finally {
                answer.cancel()
                on.cancel()
            }
        }
    }

    override suspend fun ask(question: String, options: List<String>): String = inner.ask(question, options)

    override suspend fun handToUser(reason: String) = inner.handToUser(reason)
}
