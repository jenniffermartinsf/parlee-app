package com.parlee.app.data.house

import com.parlee.app.data.model.ChoreEntity

/** Conta de pontos pura; o repositório aplica o resultado com `FieldValue.increment`. */
object PointsMath {

    /**
     * Quanto os pontos da responsável mudam ao marcar [chore] como [completed].
     * Sem responsável ou sem mudança de estado: 0.
     */
    fun pointsDelta(chore: ChoreEntity, completed: Boolean): Int = when {
        chore.assignedResidentId == null -> 0
        chore.isCompleted == completed -> 0
        completed -> chore.effortPoints
        else -> -chore.effortPoints
    }
}
