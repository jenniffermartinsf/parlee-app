package com.parlee.app.data.house

import com.parlee.app.data.model.ChoreEntity

/** Conta de pontos pura; o repositório aplica o resultado com `FieldValue.increment`. */
object PointsMath {

    /** Quem ganha ou perde pontos e quanto. */
    data class PointsChange(val residentId: String, val delta: Int)

    /**
     * Concluir credita a responsável atual; reabrir debita quem ganhou ([ChoreEntity.completedBy]),
     * e não quem está com a tarefa agora. Tarefa concluída antes de existir `completedBy` usa a
     * responsável atual. Sem mudança de estado ou sem ninguém: `null`.
     */
    fun pointsChange(chore: ChoreEntity, completed: Boolean): PointsChange? {
        if (chore.isCompleted == completed) return null
        return if (completed) {
            chore.assignedResidentId?.let { PointsChange(it, chore.effortPoints) }
        } else {
            (chore.completedBy ?: chore.assignedResidentId)?.let { PointsChange(it, -chore.effortPoints) }
        }
    }
}
