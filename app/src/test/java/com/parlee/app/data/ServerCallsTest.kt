package com.parlee.app.data

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ServerCallsTest {

    @Test fun writeThatNeverAnswers_failsWithNoInternet() = runTest {
        // Offline, commit().await() de conta/casa nunca termina: a tela ficava presa sem mensagem.
        val never = CompletableDeferred<Unit>()
        var error: OfflineException? = null
        try {
            ServerCalls.withServer { never.await() }
        } catch (e: OfflineException) {
            error = e
        }
        assertEquals(AuthErrors.NETWORK, error?.message)
        assertEquals(ServerCalls.TIMEOUT_MILLIS, currentTime)
    }

    @Test fun answerInTime_returnsIt() = runTest {
        assertEquals("ok", ServerCalls.withServer { "ok" })
    }

    @Test fun otherErrors_passThrough() {
        assertThrows(IllegalStateException::class.java) {
            kotlinx.coroutines.runBlocking { ServerCalls.withServer { error("regra") } }
        }
    }
}
