package com.parlee.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

// Room temporário: some na Task 5. Os modelos novos (IDs String) estão em data/model/HouseModels.kt.
// Effort e WeekOutcome agora moram lá; os aliases mantêm os imports antigos da UI compilando.
typealias Effort = com.parlee.app.data.model.Effort
typealias WeekOutcome = com.parlee.app.data.model.WeekOutcome

@Entity(tableName = "residents")
data class ResidentEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val avatarColorHex: String,
    val weeklyPoints: Int = 0,
)

@Entity(tableName = "chores")
data class ChoreEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val effortPoints: Int,
    val isOutdoor: Boolean = false,
    val assignedResidentId: Int? = null,
    val isCompleted: Boolean = false,
    val aiJustification: String? = null,
)

@Entity(tableName = "history")
data class HistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val choreTitle: String,
    val residentName: String,
    val pointsEarned: Int,
    val completedAt: Long,
)

/**
 * Uma semana do "Acordo da Semana". A semana aberta tem [closedAt] nulo.
 * Ao fechar, guarda o resultado para o histórico de quem deve o quê.
 */
@Entity(tableName = "weeks")
data class WeekEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val prize: String = "",
    val startedAt: Long,
    val closedAt: Long? = null,
    /** Nome de [WeekOutcome]. */
    val outcome: String? = null,
    /** Quem ganhou (separados por " e "). No prêmio coletivo, a casa toda. */
    val winnerNames: String? = null,
    /** Quem paga o prêmio (separados por " e "). Nulo no prêmio coletivo ou sem prêmio. */
    val payerNames: String? = null,
    val leaderPoints: Int? = null,
    val gapPoints: Int? = null,
    val message: String? = null,
    val isPaid: Boolean = false,
) {
    val outcomeType: WeekOutcome? get() = outcome?.let { runCatching { WeekOutcome.valueOf(it) }.getOrNull() }
}
