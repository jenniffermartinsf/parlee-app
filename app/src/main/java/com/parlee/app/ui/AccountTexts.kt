package com.parlee.app.ui

import com.google.firebase.FirebaseException
import com.parlee.app.data.AuthErrors
import com.parlee.app.data.OfflineException
import com.parlee.app.data.ResidentHasAccountException
import com.parlee.app.data.house.InviteCode
import com.parlee.app.data.house.NoFreeInviteCodeException
import com.parlee.app.data.house.ResidentAlreadyClaimedException

/** Textos e validações das telas de conta, casa e convite. */
object AccountTexts {

    const val CODE_NOT_FOUND = "Código não encontrado."

    /** Texto do compartilhamento do convite. */
    fun inviteMessage(code: String): String = "Entre na nossa casa no Parlee com o código $code"

    fun resetSent(email: String): String = "Enviamos um link para ${email.trim()}"

    fun houseNameError(raw: String): String? = if (raw.isBlank()) "Dê um nome para a sua casa." else null

    /** "1 moradora", "3 moradoras". */
    fun residentCount(count: Int): String = if (count == 1) "1 moradora" else "$count moradoras"

    /** Código no formato `PRL-XXXXXXXX` (ou o antigo `PRL-XXXX`), ou `null` (a tela mostra [CODE_NOT_FOUND] sem ir à rede). */
    fun normalizedCode(raw: String): String? = InviteCode.normalize(raw)
}

/** Mensagem curta para a pessoa a partir de uma falha de conta, casa ou placar. */
object UiErrors {
    fun message(error: Throwable): String = when (error) {
        is OfflineException,
        is ResidentAlreadyClaimedException,
        is ResidentHasAccountException,
        is NoFreeInviteCodeException,
        is IllegalArgumentException,
        -> error.message ?: AuthErrors.GENERIC
        is FirebaseException -> AuthErrors.from(error)
        else -> AuthErrors.GENERIC
    }
}
