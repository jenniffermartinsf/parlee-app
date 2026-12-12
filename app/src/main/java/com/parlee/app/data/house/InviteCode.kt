package com.parlee.app.data.house

import kotlin.random.Random

/**
 * Código de convite da casa: `PRL-` + 4 caracteres sem ambiguidade (sem 0/O, 1/I).
 * O app gera o código e tenta de novo se ele já existir em `inviteCodes/{code}`.
 */
object InviteCode {

    const val PREFIX = "PRL-"
    const val ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    const val LENGTH = 4

    fun generate(random: Random = Random.Default): String =
        PREFIX + (1..LENGTH).map { ALPHABET[random.nextInt(ALPHABET.length)] }.joinToString("")

    /**
     * Aceita o que a pessoa digitou: minúsculas, espaços, hífen e com ou sem o `PRL`.
     * Devolve o código no formato canônico (`PRL-4K7Q`) ou `null` se não for válido.
     */
    fun normalize(input: String): String? {
        val compact = input.uppercase().filterNot { it.isWhitespace() || it == '-' }
        val prefix = PREFIX.dropLast(1)
        val body = if (compact.length == prefix.length + LENGTH) compact.removePrefix(prefix) else compact
        if (body.length != LENGTH || body.any { it !in ALPHABET }) return null
        return PREFIX + body
    }
}
