package com.parlee.app.ui.auth

/** Balança de tarefas da splash: quanto o travessão pende para o lado com mais pontos. */
object BalanceScale {

    /** Inclinação com um dos lados vazio. Pequena de propósito: a balança só sugere o desequilíbrio. */
    const val MAX_TILT_DEGREES = 6f

    /**
     * Ângulo do travessão em graus, no sentido de `rotationZ` do Compose: positivo pende para a
     * direita (horário), negativo para a esquerda. Proporcional à diferença sobre o total;
     * pontos negativos contam como zero.
     */
    fun tiltDegrees(left: Int, right: Int): Float {
        val l = left.coerceAtLeast(0)
        val r = right.coerceAtLeast(0)
        val total = l + r
        if (total == 0) return 0f
        return (r - l).toFloat() / total * MAX_TILT_DEGREES
    }
}
