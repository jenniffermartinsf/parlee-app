package com.parlee.app.ui

import com.parlee.app.data.model.ChoreEntity
import com.parlee.app.data.model.Effort
import com.parlee.app.data.model.ResidentEntity
import com.parlee.app.data.model.WeatherInfo
import com.parlee.app.data.week.WeekReferee

/** Textos e contas puras das abas (Hoje, Acordo e Casa). */
object TabTexts {

    /** Inclinação máxima da barra de equilíbrio, em graus. */
    const val MAX_TILT = 2.5f

    /** Linha de apoio da aba Casa. */
    fun houseSummary(residents: Int, chores: Int): String =
        "$residents ${if (residents == 1) "moradora" else "moradoras"} · " +
            "$chores ${if (chores == 1) "tarefa combinada" else "tarefas combinadas"}"

    fun pending(count: Int): String = "$count ${if (count == 1) "pendente" else "pendentes"}"

    /** A regra do prêmio, com os números do [WeekReferee]. Os espaços fixos evitam uma linha só com "pts.". */
    fun balanceRule(): String =
        "Diferença ≤\u00A0${WeekReferee.BALANCED_GAP}\u00A0pts garante prêmio coletivo. Meta:\u00A0${WeekReferee.GOAL}\u00A0pts."

    /** A próxima janela do tempo (quando a chuva chega ou passa) e se agora é bom para as externas. */
    fun weatherWindow(info: WeatherInfo): String {
        val window = when {
            info.condition == WeatherInfo.Condition.RAINY -> info.outlook
            info.rainAtHour != null -> "Chuva prevista às ${info.rainAtHour}h"
            else -> info.outlook
        }
        return if (info.isDay && info.isGoodForOutdoor) "$window. Bom para varal e quintal agora." else window
    }

    /** O que o toque no cartão da tarefa faz, para o TalkBack. */
    fun choreAction(chore: ChoreEntity, owner: String?): String = listOfNotNull(
        "${if (chore.isCompleted) "Reabrir" else "Concluir"} ${chore.title}",
        owner ?: "sem responsável",
        Effort.fromPoints(chore.effortPoints).label,
        if (chore.isOutdoor) "externa" else null,
        "${chore.effortPoints} pontos",
    ).joinToString(", ")

    /** Moradoras em ordem estável, com a da conta ([accountResidentId]) primeiro. */
    fun inOrder(residents: List<ResidentEntity>, accountResidentId: String?): List<ResidentEntity> =
        residents.sortedWith(compareBy({ it.id != accountResidentId }, { it.id }))

    /**
     * Inclinação da barra de equilíbrio no sentido de `rotationZ`: pende para a ponta com mais pontos
     * (negativo = esquerda), proporcional à diferença e limitada a [MAX_TILT].
     */
    fun balanceTilt(points: List<Int>): Float {
        if (points.size < 2) return 0f
        return ((points.last() - points.first()) / 40f).coerceIn(-MAX_TILT, MAX_TILT)
    }
}
