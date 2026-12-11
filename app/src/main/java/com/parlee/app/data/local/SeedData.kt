package com.parlee.app.data.local

import java.util.concurrent.TimeUnit

/**
 * Casa de demonstração: Jenniffer e Paloma, 8 tarefas e parte da semana já feita,
 * para o app abrir "vivo" na apresentação.
 */
object SeedData {

    val residents = listOf(
        ResidentEntity(name = "Jenniffer", avatarColorHex = "#C2410C", weeklyPoints = 165),
        ResidentEntity(name = "Paloma", avatarColorHex = "#006A63", weeklyPoints = 75),
    )

    /** [residentIds] na mesma ordem de [residents]. */
    fun chores(residentIds: List<Int>): List<ChoreEntity> {
        val (jen, paloma) = residentIds
        return listOf(
            ChoreEntity(title = "Estender roupa no varal", effortPoints = 25, isOutdoor = true, assignedResidentId = jen),
            ChoreEntity(title = "Limpar banheiro social", effortPoints = 40, assignedResidentId = paloma),
            ChoreEntity(title = "Lavar quintal", effortPoints = 40, isOutdoor = true, assignedResidentId = paloma),
            ChoreEntity(title = "Tirar o lixo reciclável", effortPoints = 10, assignedResidentId = jen),
            ChoreEntity(title = "Lavar louça do café", effortPoints = 10, assignedResidentId = jen, isCompleted = true),
            ChoreEntity(title = "Passar aspirador na sala", effortPoints = 25),
            ChoreEntity(title = "Limpar janelas da varanda", effortPoints = 25, isOutdoor = true),
            ChoreEntity(title = "Cozinhar jantar", effortPoints = 25),
        )
    }

    /** Histórico coerente com os pontos: Jenniffer 165, Paloma 75. */
    fun history(now: Long): List<HistoryEntity> {
        fun at(daysAgo: Long, hours: Long = 0) = now - TimeUnit.DAYS.toMillis(daysAgo) - TimeUnit.HOURS.toMillis(hours)
        fun h(title: String, who: String, pts: Int, t: Long) = HistoryEntity(choreTitle = title, residentName = who, pointsEarned = pts, completedAt = t)
        return listOf(
            h("Limpar banheiro social", "Jenniffer", 40, at(5)),
            h("Lavar quintal", "Jenniffer", 40, at(4)),
            h("Cozinhar jantar", "Jenniffer", 25, at(3)),
            h("Passar aspirador na sala", "Jenniffer", 25, at(2)),
            h("Limpar janelas da varanda", "Jenniffer", 25, at(1)),
            h("Lavar louça do café", "Jenniffer", 10, at(0, 1)),
            h("Passar aspirador na sala", "Paloma", 25, at(6, 1)),
            h("Limpar janelas da varanda", "Paloma", 25, at(3, 6)),
            h("Cozinhar jantar", "Paloma", 25, at(1, 8)),
        )
    }
}
