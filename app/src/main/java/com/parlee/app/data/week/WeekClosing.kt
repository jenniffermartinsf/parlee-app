package com.parlee.app.data.week

import com.parlee.app.data.model.ChoreEntity
import com.parlee.app.data.model.ResidentEntity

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

    /**
     * Moradoras que a transação não zerou (criadas depois da leitura da lista) e têm pontos.
     * Transação do SDK não faz consulta, então a lista vem de antes dela; o fechamento relê a
     * lista do servidor logo depois e zera estas.
     */
    fun residentsLeftOut(zeroedIds: Set<String>, current: List<ResidentEntity>): List<String> =
        current.filter { it.id !in zeroedIds && it.weeklyPoints != 0 }.map { it.id }

    /** Tarefas concluídas que a transação não leu (criadas depois da leitura da lista): reabrir. */
    fun choresLeftOut(readIds: Set<String>, current: List<ChoreEntity>): List<String> =
        current.filter { it.id !in readIds && it.isCompleted }.map { it.id }
}
