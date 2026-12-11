package com.parlee.app.data.ai

import com.parlee.app.data.local.ChoreEntity
import com.parlee.app.data.local.ResidentEntity
import com.parlee.app.data.model.Assignment
import com.parlee.app.data.model.BalancePlan
import com.parlee.app.data.model.JudgeSource
import com.parlee.app.data.model.SwapOption
import com.parlee.app.data.model.SwapProposal
import com.parlee.app.data.week.WeekReferee
import com.parlee.app.data.week.WeekResult
import kotlin.math.abs

/**
 * Juiz offline: algoritmo guloso que sempre entrega a próxima tarefa mais pesada
 * a quem tem o menor placar projetado. Garante que o app funcione sem internet.
 */
class RuleBasedJudge : FairJudge {

    override suspend fun balance(ctx: JudgeContext): BalancePlan {
        val residents = ctx.residents
        if (residents.isEmpty() || ctx.pendingChores.isEmpty()) {
            return BalancePlan(
                diagnosis = if (residents.isEmpty()) "Cadastre os moradores na aba Casa." else "Nenhuma tarefa pendente.",
                summary = "Casa em paz. Por enquanto. 😌",
                assignments = emptyList(),
                source = JudgeSource.OFFLINE,
            )
        }
        val weather = ctx.weather
        val rainy = weather?.isGoodForOutdoor == false
        val sunny = weather?.condition == com.parlee.app.data.model.WeatherInfo.Condition.SUNNY && weather.isDay
        val rainLater = weather?.rainAtHour

        val projected = residents.associate { it.id to it.weeklyPoints }.toMutableMap()
        val ordered = ctx.pendingChores.sortedWith(
            compareByDescending<ChoreEntity> { sunny && it.isOutdoor }.thenByDescending { it.effortPoints },
        )
        val assignments = ordered.map { chore ->
            val target = residents.minWith(compareBy<ResidentEntity> { projected.getValue(it.id) }.thenBy { it.name })
            val before = projected.getValue(target.id)
            projected[target.id] = before + chore.effortPoints
            val reason = when {
                chore.isOutdoor && rainy -> rainLater
                    ?.let { "Chuva prevista às ${it}h: ${target.name} faz quando o tempo abrir." }
                    ?: "Tempo chuvoso: ${target.name} faz quando o tempo abrir."
                chore.isOutdoor && rainLater != null -> "${target.name} faz antes da chuva das ${rainLater}h."
                chore.isOutdoor && sunny -> "Dia de sol! ${target.name} aproveita (placar previsto: $before pts)."
                else -> "${target.name} tinha o menor placar previsto ($before pts)."
            }
            Assignment(chore.id, target.id, reason)
        }

        val heaviest = residents.maxBy { it.weeklyPoints }
        val lightest = residents.minBy { it.weeklyPoints }
        val gap = heaviest.weeklyPoints - lightest.weeklyPoints
        val diagnosis = if (gap <= 15) {
            "Placar equilibrado: diferença de só $gap pts entre ${heaviest.name} e ${lightest.name}."
        } else {
            "${heaviest.name} está sobrecarregado(a) com ${heaviest.weeklyPoints} pts. " +
                "${lightest.name} precisa compensar (${lightest.weeklyPoints} pts)."
        }
        val finalGap = projected.values.max() - projected.values.min()
        val summary = if (gap > 15) {
            "${lightest.name}, a vassoura está te chamando. 🧹 Diferença final prevista: $finalGap pts."
        } else {
            "Semana de paz na casa! Diferença final prevista: $finalGap pts. 🤝"
        }
        return BalancePlan(diagnosis, summary, assignments, JudgeSource.OFFLINE)
    }

    override suspend fun weekRecap(result: WeekResult, prize: String, residents: List<ResidentEntity>): String =
        WeekReferee.defaultMessage(result, prize)

    override suspend fun swap(ctx: JudgeContext, chore: ChoreEntity, requester: ResidentEntity): SwapProposal {
        val others = ctx.residents.filter { it.id != requester.id }
        if (others.isEmpty()) {
            return SwapProposal("Não há com quem trocar: cadastre mais moradores.", emptyList(), JudgeSource.OFFLINE)
        }
        val byId = others.associateBy { it.id }
        val equivalents = ctx.pendingChores
            .filter { it.id != chore.id && it.assignedResidentId in byId }
            .filter { abs(it.effortPoints - chore.effortPoints) <= 15 }
            .sortedWith(compareBy<ChoreEntity> { abs(it.effortPoints - chore.effortPoints) }.thenBy { it.title })
            .take(3)
            .map { other ->
                val partner = byId.getValue(other.assignedResidentId!!)
                val diff = other.effortPoints - chore.effortPoints
                val balance = when {
                    diff == 0 -> "${chore.effortPoints} ↔ ${other.effortPoints} pts: ninguém sai perdendo."
                    diff > 0 -> "Você assume $diff pts a mais: crédito com ${partner.name}."
                    else -> "${partner.name} assume ${-diff} pts a mais: fica te devendo uma."
                }
                SwapOption(chore.id, partner.id, other.id, "Troque com ${partner.name} (${other.title}). $balance")
            }
        if (equivalents.isNotEmpty()) {
            return SwapProposal(
                "Achei ${equivalents.size} troca(s) equivalente(s) para \"${chore.title}\".",
                equivalents,
                JudgeSource.OFFLINE,
            )
        }
        val helper = others.minBy { it.weeklyPoints }
        return SwapProposal(
            "Nenhuma tarefa equivalente para trocar. Que tal passar para quem está com menos pontos?",
            listOf(
                SwapOption(
                    chore.id, helper.id, null,
                    "${helper.name} está com ${helper.weeklyPoints} pts e assume \"${chore.title}\" (+${chore.effortPoints} pts).",
                ),
            ),
            JudgeSource.OFFLINE,
        )
    }
}
