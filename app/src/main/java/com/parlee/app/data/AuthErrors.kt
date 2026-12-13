package com.parlee.app.data

import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.firestore.FirebaseFirestoreException

/** Mensagens de erro do Firebase em português, para mostrar direto na tela. */
object AuthErrors {

    const val GENERIC = "Não deu certo agora. Tente de novo."
    const val NETWORK = "Sem internet. Confira a conexão e tente de novo."
    const val RECENT_LOGIN = "Entre de novo para excluir a conta."

    /** [code] = `FirebaseAuthException.errorCode` (ex.: `ERROR_EMAIL_ALREADY_IN_USE`). */
    fun message(code: String?): String = when (code) {
        "ERROR_EMAIL_ALREADY_IN_USE" -> "Esse e-mail já tem uma conta. Toque em Entrar."
        "ERROR_WEAK_PASSWORD" -> "A senha precisa ter no mínimo ${AuthRepository.MIN_PASSWORD} caracteres."
        "ERROR_INVALID_CREDENTIAL", "ERROR_WRONG_PASSWORD", "ERROR_USER_NOT_FOUND" -> "E-mail ou senha não conferem."
        "ERROR_INVALID_EMAIL" -> "Esse e-mail não parece válido."
        "ERROR_USER_DISABLED" -> "Essa conta foi desativada."
        "ERROR_TOO_MANY_REQUESTS" -> "Muitas tentativas seguidas. Espere um pouco e tente de novo."
        "ERROR_REQUIRES_RECENT_LOGIN" -> RECENT_LOGIN
        "ERROR_ACCOUNT_EXISTS_WITH_DIFFERENT_CREDENTIAL" -> "Esse e-mail já entra de outro jeito. Use e-mail e senha."
        "ERROR_NETWORK_REQUEST_FAILED" -> NETWORK
        else -> GENERIC
    }

    fun from(error: Throwable): String = when (error) {
        is OfflineException -> error.message ?: NETWORK
        is FirebaseNetworkException -> NETWORK
        is FirebaseAuthException -> message(error.errorCode)
        is FirebaseFirestoreException ->
            if (error.code == FirebaseFirestoreException.Code.UNAVAILABLE) NETWORK else GENERIC
        else -> GENERIC
    }
}
