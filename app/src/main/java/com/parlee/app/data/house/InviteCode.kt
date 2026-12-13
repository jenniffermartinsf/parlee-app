package com.parlee.app.data.house

import kotlin.random.Random

/**
 * Código de convite da casa: `PRL-` + 8 caracteres sem ambiguidade (sem 0/O, 1/I).
 * O app gera o código e tenta de novo se ele já existir em `inviteCodes/{code}`.
 * Códigos antigos de 4 caracteres ([LEGACY_LENGTH]) continuam valendo até a dona trocar o código.
 */
object InviteCode {

    const val PREFIX = "PRL-"
    const val ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    const val LENGTH = 8
    const val LEGACY_LENGTH = 4

    fun generate(random: Random = Random.Default): String =
        PREFIX + (1..LENGTH).map { ALPHABET[random.nextInt(ALPHABET.length)] }.joinToString("")

    /**
     * Aceita o que a pessoa digitou: minúsculas, espaços, hífen e com ou sem o `PRL`.
     * Devolve o código no formato canônico (`PRL-4K7QAB23`, ou o antigo `PRL-4K7Q`) ou `null`.
     */
    fun normalize(input: String): String? {
        val typed = input.trim().uppercase()
        val compact = typed.filterNot { it.isWhitespace() || it == '-' }
        val prefix = PREFIX.dropLast(1)
        val lengths = setOf(LENGTH, LEGACY_LENGTH)
        // "PRL-…"/"PRL …" separado é sempre o prefixo; colado, só quando o resto tem o tamanho certo
        // (um corpo como PRLAB234 não perde as letras).
        val separated = typed.startsWith(prefix) && typed.getOrNull(prefix.length)?.let { it == '-' || it.isWhitespace() } == true
        val withPrefix = separated || (compact.startsWith(prefix) && compact.length - prefix.length in lengths)
        val body = if (withPrefix) compact.removePrefix(prefix) else compact
        if (body.length !in lengths || body.any { it !in ALPHABET }) return null
        return PREFIX + body
    }
}
