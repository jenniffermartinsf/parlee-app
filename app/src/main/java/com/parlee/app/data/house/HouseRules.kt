package com.parlee.app.data.house

/** Regras puras da casa (sem Firebase), usadas pelo [HouseRepository] e pela UI. */
object HouseRules {

    /** Cores de avatar das moradoras, na ordem em que são oferecidas. */
    val PALETTE: List<String> = listOf(
        "#C2410C", "#006A63", "#0051AF", "#B45309", "#7C3AED", "#BE185D", "#15803D", "#4338CA",
    )

    /** Primeira cor da paleta que ninguém da casa usa; com todas usadas, volta à primeira. */
    fun firstFreeColor(used: Set<String>): String {
        val taken = used.map { it.uppercase() }.toSet()
        return PALETTE.firstOrNull { it.uppercase() !in taken } ?: PALETTE.first()
    }

    /** Sem nenhum membro depois da saída, a casa (e o código de convite) é apagada. */
    fun shouldDeleteHouse(remainingMembers: Int): Boolean = remainingMembers <= 0
}
