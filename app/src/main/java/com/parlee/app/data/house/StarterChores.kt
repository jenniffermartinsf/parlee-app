package com.parlee.app.data.house

import com.parlee.app.data.model.ChoreEntity

/**
 * Tarefas sugeridas de uma casa nova: as 8 da casa de demonstração, sem responsável
 * e em aberto. Dá para apagar ou editar depois. O `id` é trocado pelo do documento novo.
 */
object StarterChores {

    val all: List<ChoreEntity> = listOf(
        ChoreEntity(id = "", title = "Estender roupa no varal", effortPoints = 25, isOutdoor = true),
        ChoreEntity(id = "", title = "Limpar banheiro social", effortPoints = 40),
        ChoreEntity(id = "", title = "Lavar quintal", effortPoints = 40, isOutdoor = true),
        ChoreEntity(id = "", title = "Tirar o lixo reciclável", effortPoints = 10),
        ChoreEntity(id = "", title = "Lavar louça do café", effortPoints = 10),
        ChoreEntity(id = "", title = "Passar aspirador na sala", effortPoints = 25),
        ChoreEntity(id = "", title = "Limpar janelas da varanda", effortPoints = 25, isOutdoor = true),
        ChoreEntity(id = "", title = "Cozinhar jantar", effortPoints = 25),
    )
}
