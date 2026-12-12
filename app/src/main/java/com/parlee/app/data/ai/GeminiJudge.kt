package com.parlee.app.data.ai

import com.parlee.app.data.model.ChoreEntity
import com.parlee.app.data.model.ResidentEntity
import com.parlee.app.data.model.Assignment
import com.parlee.app.data.model.BalancePlan
import com.parlee.app.data.model.JudgeSource
import com.parlee.app.data.model.SwapOption
import com.parlee.app.data.model.SwapProposal
import com.parlee.app.data.remote.GeminiApi
import com.parlee.app.data.remote.GeminiContent
import com.parlee.app.data.remote.GeminiGenerationConfig
import com.parlee.app.data.remote.GeminiPart
import com.parlee.app.data.remote.GeminiRequest
import com.parlee.app.data.model.WeekOutcome
import com.parlee.app.data.week.WeekReferee
import com.parlee.app.data.week.WeekResult
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject

/** Modelo do Gemini usado pelo juiz (antes vinha do `BuildConfig`). */
const val GEMINI_MODEL = "gemini-3.5-flash"

/**
 * Juiz com Gemini: manda o placar, as tarefas pendentes e o clima, e recebe um JSON
 * estruturado. Toda resposta é validada contra os IDs reais do banco; o que vier
 * inválido cai para o [RuleBasedJudge] (via [FallbackJudge]).
 */
class GeminiJudge(
    private val api: GeminiApi,
    private val json: Json,
    private val apiKey: String,
    private val model: String = GEMINI_MODEL,
) : FairJudge {

    override suspend fun balance(ctx: JudgeContext): BalancePlan {
        require(ctx.residents.isNotEmpty() && ctx.pendingChores.isNotEmpty())
        val payload: BalancePayload = ask(
            system = BALANCE_SYSTEM,
            user = "Contexto da casa:\n" + contextText(ctx),
            schema = balanceSchema,
        )
        val residentIds = ctx.residents.map { it.id }.toSet()
        val choreIds = ctx.pendingChores.map { it.id }.toSet()
        val assignments = payload.assignments
            .filter { it.choreId in choreIds && it.residentId in residentIds }
            .distinctBy { it.choreId }
            .map { Assignment(it.choreId, it.residentId, it.justification.trim().take(140)) }
        check(assignments.size == choreIds.size) { "Gemini não atribuiu todas as tarefas" }
        return BalancePlan(payload.diagnosis.trim(), payload.summary.trim(), assignments, JudgeSource.AI)
    }

    override suspend fun swap(ctx: JudgeContext, chore: ChoreEntity, requester: ResidentEntity): SwapProposal {
        val payload: SwapPayload = ask(
            system = SWAP_SYSTEM,
            user = "Contexto da casa:\n" + contextText(ctx) +
                "\n\nPEDIDO: ${requester.name} (id ${requester.id}) diz: \"Não consigo fazer '${chore.title}' " +
                "(id ${chore.id}, ${chore.effortPoints} pts) hoje, o que posso trocar?\"",
            schema = swapSchema,
        )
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

    override suspend fun weekRecap(result: WeekResult, prize: String, residents: List<ResidentEntity>): String {
        val outcome = when (result.outcome) {
            WeekOutcome.WINNER -> "VENCEU: ${WeekReferee.joinNames(result.winners)} (${result.leaderPoints} pts). " +
                "PAGA O PRÊMIO: ${WeekReferee.joinNames(result.payers)} (ficou ${result.gapPoints} pts atrás)."
            WeekOutcome.COLLECTIVE -> "EMPATE TÉCNICO: diferença de só ${result.gapPoints} pts, a casa toda ganha o prêmio junto."
            WeekOutcome.NO_PRIZE -> "SEM PRÊMIO: ninguém chegou à meta de ${WeekReferee.GOAL} pts; o prêmio fica para a próxima semana."
        }
        val payload: RecapPayload = ask(
            system = RECAP_SYSTEM,
            user = "Prêmio combinado: \"${prize.ifBlank { "um doce" }}\"\n" +
                "Placar final: " + residents.joinToString { "${it.name} ${it.weeklyPoints} pts" } + "\n" +
                "Resultado: $outcome",
            schema = recapSchema,
        )
        return payload.message.trim().take(220).ifBlank { error("Frase vazia") }
    }

    private suspend inline fun <reified T> ask(system: String, user: String, schema: JsonObject): T {
        val response = api.generateContent(
            model = model,
            apiKey = apiKey,
            request = GeminiRequest(
                systemInstruction = GeminiContent(parts = listOf(GeminiPart(system))),
                contents = listOf(GeminiContent(role = "user", parts = listOf(GeminiPart(user)))),
                generationConfig = GeminiGenerationConfig(responseSchema = schema),
            ),
        )
        val text = response.text().ifBlank { error("Resposta vazia do Gemini") }
        return json.decodeFromString<T>(text)
    }

    private fun contextText(ctx: JudgeContext): String = buildString {
        appendLine("MORADORES (pontos acumulados na semana):")
        ctx.residents.forEach { appendLine("- id ${it.id}: ${it.name}, ${it.weeklyPoints} pts") }
        appendLine("TAREFAS PENDENTES:")
        val names = ctx.residents.associate { it.id to it.name }
        ctx.pendingChores.forEach {
            val who = it.assignedResidentId?.let(names::get) ?: "ninguém"
            appendLine("- id ${it.id}: ${it.title}, ${it.effortPoints} pts, ${if (it.isOutdoor) "EXTERNA" else "interna"}, hoje com $who")
        }
        appendLine("HISTÓRICO RECENTE:")
        if (ctx.recentHistory.isEmpty()) appendLine("- (vazio)")
        ctx.recentHistory.take(20).forEach { appendLine("- ${it.residentName} fez ${it.choreTitle} (+${it.pointsEarned})") }
        append("CLIMA AGORA: ")
        val w = ctx.weather
        if (w == null) {
            append("desconhecido (offline)")
        } else {
            appendLine("${w.description}, ${w.temperatureC}°C em ${w.city}. ${w.outlook}.")
            append("PREVISÃO PRÓXIMAS HORAS (hora: chance de chuva): ")
            append(w.next12h.joinToString(" · ") { "${it.hour}h ${it.precipitationProbability}%" })
        }
    }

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

    private companion object {
        val BALANCE_SYSTEM = """
            Você é o "Juiz Justo" do Parlee, um app brasileiro que divide tarefas domésticas.
            Regras:
            1. Atribua TODAS as tarefas pendentes, cada uma a exatamente um morador (use os ids).
            2. Objetivo: ao final, os pontos (acumulados + atribuídos) devem ficar o mais iguais possível.
               Quem fez mais na semana recebe menos agora.
            3. Clima: use a previsão por hora. Com tempo firme, priorize tarefas EXTERNAS hoje e,
               se houver chuva prevista mais tarde, diga para fazê-las antes daquele horário;
               com chuva agora ou em menos de 3 horas, avise que a tarefa externa deve esperar o tempo abrir.
            4. "justification": no máximo 15 palavras, em português, citando o motivo.
            5. "diagnosis": 1 a 2 frases neutras com a diferença de pontos da semana
               (ex.: "90 pts de diferença na semana"), sem culpar nem rotular ninguém.
            6. "summary": uma frase curta e gentil sobre como a divisão aproxima os pontos.
            7. Linguagem neutra e respeitosa em todos os textos: nada de "sobrecarregado",
               "folgado" ou cobranças; descreva fatos (pontos, esforço, clima).
        """.trimIndent()

        val SWAP_SYSTEM = """
            Você é o "Juiz Justo" do Parlee. Um morador não pode fazer uma tarefa e pede uma troca.
            Sugira de 1 a 3 opções justas:
            - Trocar com uma tarefa pendente de OUTRO morador com pontos iguais ou próximos
              ("receivedChoreId" = id dessa tarefa, "withResidentId" = dono dela);
            - Ou, se não houver equivalente, passar a tarefa para quem tem menos pontos
              (sem "receivedChoreId").
            Considere o clima para tarefas externas. Justificativas curtas (máx. 20 palavras), em português.
            "message": uma frase amigável resumindo.
        """.trimIndent()

        val RECAP_SYSTEM = """
            Você é o "Juiz Justo" do Parlee anunciando o resultado do "Acordo da Semana" de uma casa brasileira.
            Escreva UMA ou DUAS frases curtas (máx. 35 palavras), em português, bem-humoradas e carinhosas,
            citando o prêmio e os nomes. Nunca humilhe quem perdeu: é uma brincadeira entre amigos.
            Pode usar 1 ou 2 emojis. Não invente pontos nem nomes.
        """.trimIndent()

        val recapSchema: JsonObject = obj("message" to "STRING")

        fun obj(vararg props: Pair<String, String>, required: List<String> = props.map { it.first }) =
            buildJsonObject {
                put("type", "OBJECT")
                putJsonObject("properties") { props.forEach { (k, t) -> putJsonObject(k) { put("type", t) } } }
                put("required", buildJsonArray { required.forEach { add(it) } })
            }

        val balanceSchema: JsonObject = buildJsonObject {
            put("type", "OBJECT")
            putJsonObject("properties") {
                putJsonObject("diagnosis") { put("type", "STRING") }
                putJsonObject("summary") { put("type", "STRING") }
                putJsonObject("assignments") {
                    put("type", "ARRAY")
                    put("items", obj("choreId" to "STRING", "residentId" to "STRING", "justification" to "STRING"))
                }
            }
            putJsonArray("required") { add("diagnosis"); add("summary"); add("assignments") }
        }

        val swapSchema: JsonObject = buildJsonObject {
            put("type", "OBJECT")
            putJsonObject("properties") {
                putJsonObject("message") { put("type", "STRING") }
                putJsonObject("options") {
                    put("type", "ARRAY")
                    put(
                        "items",
                        obj(
                            "withResidentId" to "STRING",
                            "receivedChoreId" to "STRING",
                            "justification" to "STRING",
                            required = listOf("withResidentId", "justification"),
                        ),
                    )
                }
            }
            putJsonArray("required") { add("message"); add("options") }
        }
    }
}
