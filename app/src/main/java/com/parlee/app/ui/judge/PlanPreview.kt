package com.parlee.app.ui.judge

import com.parlee.app.data.model.BalancePlan
import com.parlee.app.data.model.ChoreEntity
import com.parlee.app.data.model.ResidentEntity

/** Uma tarefa que muda de mãos na sugestão. [from] nulo = estava sem responsável. */
data class PlanChange(val chore: ChoreEntity, val from: ResidentEntity?, val to: ResidentEntity, val reason: String)

/** O que a sugestão muda na escala, antes de aplicar. */
data class PlanPreview(
    val changes: List<PlanChange>,
    /** Tarefas da sugestão que ficam com quem já estava. */
    val unchanged: Int,
    /** Moradoras com o placar projetado, se todas as tarefas atribuídas forem concluídas. */
    val projected: List<ResidentEntity>,
    /** Pontos pendentes que cada moradora assume (residentId → pontos). */
    val effort: Map<String, Int>,
) {
    companion object {
        fun of(plan: BalancePlan, chores: List<ChoreEntity>, residents: List<ResidentEntity>): PlanPreview {
            val ordered = residents.sortedBy { it.id }
            val residentsById = residents.associateBy { it.id }
            val choresById = chores.associateBy { it.id }
            val changes = plan.assignments.mapNotNull { a ->
                val chore = choresById[a.choreId]?.takeIf { !it.isCompleted && it.assignedResidentId != a.residentId }
                val to = residentsById[a.residentId]
                if (chore == null || to == null) null
                else PlanChange(chore, chore.assignedResidentId?.let(residentsById::get), to, a.justification)
            }
            val proposed = plan.assignments.associate { it.choreId to it.residentId }
            val effort = pendingEffort(chores, ordered) { proposed[it.id] ?: it.assignedResidentId }
            return PlanPreview(
                changes = changes,
                unchanged = plan.assignments.size - changes.size,
                projected = ordered.map { it.copy(weeklyPoints = it.weeklyPoints + (effort[it.id] ?: 0)) },
                effort = effort,
            )
        }
    }
}

/** Pontos pendentes que cada pessoa assume, dada uma escala (choreId → residentId). */
internal fun pendingEffort(
    chores: List<ChoreEntity>,
    residents: List<ResidentEntity>,
    owner: (ChoreEntity) -> String?,
): Map<String, Int> = residents.associate { r ->
    r.id to chores.filter { !it.isCompleted && owner(it) == r.id }.sumOf { it.effortPoints }
}
