package com.phoneuse.agent

import com.phoneuse.risk.RiskCategory

/**
 * A run the user armed with full control: every risk confirmation passes. Questions and hand-offs still go
 * through, because they need something only the user has (a choice, a password) rather than permission.
 *
 * Only a message the user typed in the chat can arm this (see AgentRunner); routines, widgets, card buttons and
 * side-button suggestions never do.
 */
class AllowAllGate(private val inner: UserGate) : UserGate {
    override suspend fun confirm(category: RiskCategory, summary: String): Boolean = true

    override suspend fun ask(question: String, options: List<String>): String = inner.ask(question, options)

    override suspend fun handToUser(reason: String) = inner.handToUser(reason)
}
