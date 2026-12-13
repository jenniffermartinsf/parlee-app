package com.parlee.app.data.week

import com.parlee.app.data.model.ChoreEntity

/** Decisões puras da transação de fechar a semana (ver `ParleeRepository.closeWeek`). */
internal object WeekClosing {

    /**
     * Semana que outro celular já fechou, para devolver sem gravar; `null` = pode fechar.
     * Se `currentWeekId` não é mais a semana da prévia, outro celular fechou a prévia e abriu
     * a próxima: fechar de novo fecharia a semana nova vazia.
     */
    fun alreadyClosedWeekId(currentWeekId: String?, currentIsClosed: Boolean, previewWeekId: String?): String? = when {
        previewWeekId != null && currentWeekId != previewWeekId -> previewWeekId
        currentWeekId != null && currentIsClosed -> currentWeekId
        else -> null
    }

    /** Tarefas concluídas lidas dentro da transação: todas voltam abertas na semana nova. */
    fun choresToReopen(chores: List<ChoreEntity>): List<String> = chores.filter { it.isCompleted }.map { it.id }
}
