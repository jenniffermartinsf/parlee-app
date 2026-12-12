package com.parlee.app.data.ai

import com.parlee.app.data.model.Assignment
import com.parlee.app.data.model.BalancePlan
import com.parlee.app.data.model.ChoreEntity
import com.parlee.app.data.model.JudgeSource
import com.parlee.app.data.model.ResidentEntity
import com.parlee.app.data.model.SwapOption
import com.parlee.app.data.model.SwapProposal
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Converte o JSON do Gemini nos modelos do app. Toda resposta é validada contra os IDs
 * reais da casa: o que vier desconhecido é descartado, e uma resposta que não serve
 * lança exceção (o [FallbackJudge] então usa o [RuleBasedJudge]).
 */
internal object GeminiParsing {

    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
        coerceInputValues = true
    }

    fun parseBalance(text: String, ctx: JudgeContext): BalancePlan {
        val payload = json.decodeFromString<BalancePayload>(text)
        val residentIds = ctx.residents.map { it.id }.toSet()
        val choreIds = ctx.pendingChores.map { it.id }.toSet()
        val assignments = payload.assignments
            .filter { it.choreId in choreIds && it.residentId in residentIds }
            .distinctBy { it.choreId }
            .map { Assignment(it.choreId, it.residentId, it.justification.trim().take(140)) }
        check(assignments.size == choreIds.size) { "Gemini não atribuiu todas as tarefas" }
        return BalancePlan(payload.diagnosis.trim(), payload.summary.trim(), assignments, JudgeSource.AI)
    }

    fun parseSwap(text: String, ctx: JudgeContext, chore: ChoreEntity, requester: ResidentEntity): SwapProposal {
        val payload = json.decodeFromString<SwapPayload>(text)
        val others = ctx.residents.filter { it.id != requester.id }.associateBy { it.id }
        val pending = ctx.pendingChores.associateBy { it.id }
        val options = payload.options.mapNotNull { o ->
            if (o.withResidentId !in others) return@mapNotNull null
            val received = o.receivedChoreId?.takeIf { it.isNotBlank() }
            if (received != null) {
                val other = pending[received] ?: return@mapNotNull null
                if (other.id == chore.id || other.assignedResidentId != o.withResidentId) return@mapNotNull null
            }
            SwapOption(chore.id, o.withResidentId, received, o.justification.trim().take(160))
        }.distinctBy { it.withResidentId to it.receivedChoreId }.take(3)
        check(options.isNotEmpty()) { "Gemini não sugeriu trocas válidas" }
        return SwapProposal(payload.message.trim(), options, JudgeSource.AI)
    }

    fun parseRecap(text: String): String =
        json.decodeFromString<RecapPayload>(text).message.trim().take(220).ifBlank { error("Frase vazia") }

    @Serializable
    private data class BalancePayload(
        val diagnosis: String,
        val summary: String,
        val assignments: List<AssignmentPayload>,
    )

    @Serializable
    private data class AssignmentPayload(val choreId: String, val residentId: String, val justification: String)

    @Serializable
    private data class RecapPayload(val message: String)

    @Serializable
    private data class SwapPayload(val message: String, val options: List<SwapOptionPayload>)

    @Serializable
    private data class SwapOptionPayload(
        val withResidentId: String,
        val receivedChoreId: String? = null,
        val justification: String,
    )
}
