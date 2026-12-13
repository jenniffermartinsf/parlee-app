package com.parlee.app.data

import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout

/** Ações de conta e casa que precisam da resposta do servidor. */
object ServerCalls {

    /** Uma escrita com rede volta em menos de 1 s; sem rede o `await()` do SDK nunca volta. */
    const val TIMEOUT_MILLIS = 15_000L

    /**
     * Roda [block] (leituras com `Source.SERVER` e escritas aguardadas) com limite de tempo.
     * Sem resposta, lança [OfflineException] com "Sem internet" para a tela mostrar.
     * Uma escrita que já entrou na fila do SDK continua lá e vai quando a rede voltar.
     */
    suspend fun <T> withServer(block: suspend () -> T): T = try {
        withTimeout(TIMEOUT_MILLIS) { block() }
    } catch (e: TimeoutCancellationException) {
        throw OfflineException(AuthErrors.NETWORK)
    }
}
