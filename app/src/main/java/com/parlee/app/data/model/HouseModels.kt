package com.parlee.app.data.model

/**
 * Modelos da casa no Firestore. O `id` de cada um é o ID do documento
 * (nunca é gravado como campo). Os nomes `*Entity` ficam para reduzir a mudança na UI.
 */

/** Moradora da casa. [uid] nulo = moradora sem conta (ainda não entrou pelo convite). */
data class ResidentEntity(
    val id: String,
    val name: String,
    val avatarColorHex: String,
    val weeklyPoints: Int = 0,
    val uid: String? = null,
)

data class ChoreEntity(
    val id: String,
    val title: String,
    val effortPoints: Int,
    val isOutdoor: Boolean = false,
    val assignedResidentId: String? = null,
    val isCompleted: Boolean = false,
    val aiJustification: String? = null,
    /** Moradora que ganhou os pontos ao concluir; reabrir desconta dela, mesmo se a tarefa foi reatribuída. */
    val completedBy: String? = null,
)

data class HistoryEntity(
    val id: String,
    val choreTitle: String,
    val residentName: String,
    val pointsEarned: Int,
    val completedAt: Long,
)

/**
 * Uma semana do "Acordo da Semana". A semana aberta tem [closedAt] nulo.
 * Ao fechar, guarda o resultado para o histórico de quem deve o quê.
 */
data class WeekEntity(
    val id: String,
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

/** Casa compartilhada. Quem sabe o [inviteCode] (`PRL-XXXXXXXX`) pode entrar. */
data class House(
    val id: String,
    val name: String,
    val inviteCode: String,
    val ownerUid: String,
    val currentWeekId: String? = null,
)

/** Perfil da conta (`users/{uid}`). [houseId] nulo = ainda não criou nem entrou numa casa. */
data class UserProfile(
    val uid: String,
    val name: String,
    val email: String,
    val houseId: String? = null,
)

/** Pesos do Método 3S: Leve, Média e Pesada. */
enum class Effort(val points: Int, val label: String) {
    LIGHT(10, "Leve"),
    MEDIUM(25, "Média"),
    HEAVY(40, "Pesada");

    companion object {
        fun fromPoints(points: Int): Effort = entries.minBy { kotlin.math.abs(it.points - points) }
    }
}

enum class WeekOutcome {
    /** Quem ficou atrás paga o prêmio a quem ficou na frente. */
    WINNER,
    /** Diferença pequena: a casa toda ganha o prêmio junto. */
    COLLECTIVE,
    /** Ninguém bateu a meta: o prêmio fica para a próxima. */
    NO_PRIZE,
}
