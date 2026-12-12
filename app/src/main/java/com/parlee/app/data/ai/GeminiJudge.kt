package com.parlee.app.data.ai

import com.google.firebase.ai.type.Schema
import com.parlee.app.data.model.BalancePlan
import com.parlee.app.data.model.ChoreEntity
import com.parlee.app.data.model.ResidentEntity
import com.parlee.app.data.model.SwapProposal
import com.parlee.app.data.model.WeekOutcome
import com.parlee.app.data.week.WeekReferee
import com.parlee.app.data.week.WeekResult

/**
 * Juiz com Gemini (pelo Firebase AI Logic, via [JsonModel]): manda o placar, as tarefas
 * pendentes e o clima, e recebe um JSON estruturado. [GeminiParsing] valida a resposta
 * contra os IDs reais da casa; o que vier inválido cai para o [RuleBasedJudge] (via [FallbackJudge]).
 */
class GeminiJudge(private val model: JsonModel) : FairJudge {

    override suspend fun balance(ctx: JudgeContext): BalancePlan {
        require(ctx.residents.isNotEmpty() && ctx.pendingChores.isNotEmpty())
        val text = model.generate(
            system = BALANCE_SYSTEM,
            prompt = "Contexto da casa:\n" + contextText(ctx),
            schema = balanceSchema,
        )
        return GeminiParsing.parseBalance(text, ctx)
    }

    override suspend fun swap(ctx: JudgeContext, chore: ChoreEntity, requester: ResidentEntity): SwapProposal {
        val text = model.generate(
            system = SWAP_SYSTEM,
            prompt = "Contexto da casa:\n" + contextText(ctx) +
                "\n\nPEDIDO: ${requester.name} (id ${requester.id}) diz: \"Não consigo fazer '${chore.title}' " +
                "(id ${chore.id}, ${chore.effortPoints} pts) hoje, o que posso trocar?\"",
            schema = swapSchema,
        )
        return GeminiParsing.parseSwap(text, ctx, chore, requester)
    }

    override suspend fun weekRecap(result: WeekResult, prize: String, residents: List<ResidentEntity>): String {
        val outcome = when (result.outcome) {
            WeekOutcome.WINNER -> "VENCEU: ${WeekReferee.joinNames(result.winners)} (${result.leaderPoints} pts). " +
                "PAGA O PRÊMIO: ${WeekReferee.joinNames(result.payers)} (ficou ${result.gapPoints} pts atrás)."
            WeekOutcome.COLLECTIVE -> "EMPATE TÉCNICO: diferença de só ${result.gapPoints} pts, a casa toda ganha o prêmio junto."
            WeekOutcome.NO_PRIZE -> "SEM PRÊMIO: ninguém chegou à meta de ${WeekReferee.GOAL} pts; o prêmio fica para a próxima semana."
        }
        val text = model.generate(
            system = RECAP_SYSTEM,
            prompt = "Prêmio combinado: \"${prize.ifBlank { "um doce" }}\"\n" +
                "Placar final: " + residents.joinToString { "${it.name} ${it.weeklyPoints} pts" } + "\n" +
                "Resultado: $outcome",
            schema = recapSchema,
        )
        return GeminiParsing.parseRecap(text)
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

        val recapSchema: Schema = Schema.obj(mapOf("message" to Schema.string()))

        val balanceSchema: Schema = Schema.obj(
            mapOf(
                "diagnosis" to Schema.string(),
                "summary" to Schema.string(),
                "assignments" to Schema.array(
                    Schema.obj(
                        mapOf(
                            "choreId" to Schema.string(),
                            "residentId" to Schema.string(),
                            "justification" to Schema.string(),
                        ),
                    ),
                ),
            ),
        )

        val swapSchema: Schema = Schema.obj(
            mapOf(
                "message" to Schema.string(),
                "options" to Schema.array(
                    Schema.obj(
                        mapOf(
                            "withResidentId" to Schema.string(),
                            "receivedChoreId" to Schema.string(),
                            "justification" to Schema.string(),
                        ),
                        optionalProperties = listOf("receivedChoreId"),
                    ),
                ),
            ),
        )
    }
}
