package com.parlee.app.data.week

import com.parlee.app.data.model.ResidentEntity
import com.parlee.app.data.model.WeekOutcome
import com.parlee.app.data.local.ResidentEntity as LocalResidentEntity

/** Resultado calculado ao fechar a semana. */
data class WeekResult(
    val outcome: WeekOutcome,
    val winners: List<String>,
    val payers: List<String>,
    val leaderPoints: Int,
    val gapPoints: Int,
)

/**
 * Regras do "Acordo da Semana":
 * 1. Se ninguém bateu a [goal], não há prêmio.
 * 2. Se a diferença entre quem fez mais e quem fez menos for até [balancedGap], a casa toda ganha junto.
 * 3. Senão, quem ficou atrás paga o prêmio a quem ficou na frente (empates contam para os dois lados).
 */
object WeekReferee {

    const val GOAL = 150
    const val BALANCED_GAP = 30

    fun judge(residents: List<ResidentEntity>, goal: Int = GOAL, balancedGap: Int = BALANCED_GAP): WeekResult {
        if (residents.isEmpty()) return WeekResult(WeekOutcome.NO_PRIZE, emptyList(), emptyList(), 0, 0)
        val max = residents.maxOf { it.weeklyPoints }
        val min = residents.minOf { it.weeklyPoints }
        val gap = max - min
        val leaders = residents.filter { it.weeklyPoints == max }.map { it.name }
        val trailing = residents.filter { it.weeklyPoints == min }.map { it.name }
        return when {
            max < goal -> WeekResult(WeekOutcome.NO_PRIZE, emptyList(), emptyList(), max, gap)
            residents.size < 2 || gap <= balancedGap ->
                WeekResult(WeekOutcome.COLLECTIVE, residents.map { it.name }, emptyList(), max, gap)
            else -> WeekResult(WeekOutcome.WINNER, leaders, trailing, max, gap)
        }
    }

    /** Ponte temporária para o Room (ParleeRepository e WeekAgreement); sai na Task 5. */
    @JvmName("judgeLocal")
    fun judge(residents: List<LocalResidentEntity>, goal: Int = GOAL, balancedGap: Int = BALANCED_GAP): WeekResult =
        judge(
            residents.map { ResidentEntity(it.id.toString(), it.name, it.avatarColorHex, it.weeklyPoints) },
            goal,
            balancedGap,
        )

    /** "Jenniffer", "Jenniffer e Paloma", "Ana, Bia e Caio". */
    fun joinNames(names: List<String>): String = when (names.size) {
        0 -> ""
        1 -> names[0]
        else -> names.dropLast(1).joinToString(", ") + " e " + names.last()
    }

    /** Frase padrão (sem Gemini) para a tela de resultado. */
    fun defaultMessage(result: WeekResult, prize: String): String {
        val p = prize.ifBlank { "o prêmio" }
        return when (result.outcome) {
            WeekOutcome.WINNER ->
                "${joinNames(result.winners)} carregou a casa com ${result.leaderPoints} pts e ganhou $p. " +
                    "${joinNames(result.payers)}, a conta é sua! 🍫"
            WeekOutcome.COLLECTIVE ->
                "Semana equilibrada (só ${result.gapPoints} pts de diferença): $p é da casa toda! 🤝"
            WeekOutcome.NO_PRIZE ->
                "Ninguém chegou aos $GOAL pts. $p fica guardado para a próxima semana. 😅"
        }
    }
}
