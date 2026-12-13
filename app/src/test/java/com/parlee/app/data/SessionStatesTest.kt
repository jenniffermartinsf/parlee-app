package com.parlee.app.data

import com.parlee.app.data.model.UserProfile
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.consumeAsFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SessionStatesTest {

    private val fallback = UserProfile(uid = "u1", name = "Ana", email = "ana@example.com")
    private val withHouse = fallback.copy(houseId = "h1")

    @Test
    fun `perfil com casa confirmado pelo servidor fica pronto`() {
        val state = SessionStates.from(exists = true, isFromCache = false, hasPendingWrites = false, profile = withHouse, fallback = fallback)
        assertEquals(SessionState.Ready(withHouse, "h1"), state)
    }

    @Test
    fun `perfil com casa ainda nao confirmado espera o servidor`() {
        // Acabou de criar a casa: os listeners da casa seriam recusados pelo servidor antes do lote chegar.
        val state = SessionStates.from(exists = true, isFromCache = true, hasPendingWrites = true, profile = withHouse, fallback = fallback)
        assertNull(state)
    }

    @Test
    fun `perfil do cache sem escrita pendente abre offline`() {
        val state = SessionStates.from(exists = true, isFromCache = true, hasPendingWrites = false, profile = withHouse, fallback = fallback)
        assertEquals(SessionState.Ready(withHouse, "h1"), state)
    }

    @Test
    fun `perfil sem casa pede uma casa`() {
        val state = SessionStates.from(exists = true, isFromCache = false, hasPendingWrites = false, profile = fallback, fallback = fallback)
        assertEquals(SessionState.NeedsHouse(fallback), state)
    }

    @Test
    fun `sem documento e sem servidor continua carregando`() {
        assertNull(SessionStates.from(exists = false, isFromCache = true, hasPendingWrites = false, profile = null, fallback = fallback))
    }

    @Test
    fun `sem documento confirmado pelo servidor usa o perfil da conta`() {
        val state = SessionStates.from(exists = false, isFromCache = false, hasPendingWrites = false, profile = null, fallback = fallback)
        assertEquals(SessionState.NeedsHouse(fallback), state)
    }

    @Test
    fun `sem nada confirmado depois do prazo mostra sem internet`() = runTest {
        // Primeiro login sem rede (sem cache) ou escrita pendente na abertura offline:
        // antes ficava em Loading para sempre.
        val decisions = Channel<SessionState?>(Channel.UNLIMITED)
        val seen = mutableListOf<SessionState>()
        val job = launch { SessionStates.awaitServer(decisions.consumeAsFlow(), timeoutMillis = 10_000).collect { seen += it } }
        decisions.send(null)
        advanceTimeBy(9_999)
        runCurrent()
        assertEquals(emptyList<SessionState>(), seen)
        advanceTimeBy(2)
        runCurrent()
        assertEquals(listOf<SessionState>(SessionState.Offline), seen)

        // A rede voltou e o servidor confirmou: abre a casa sozinho, sem ter aberto antes.
        decisions.send(SessionState.Ready(withHouse, "h1"))
        runCurrent()
        assertEquals(listOf(SessionState.Offline, SessionState.Ready(withHouse, "h1")), seen)
        job.cancel()
    }

    @Test
    fun `resposta dentro do prazo nao mostra sem internet`() = runTest {
        val states = SessionStates.awaitServer(flowOf(null, SessionState.NeedsHouse(fallback)), timeoutMillis = 10_000).toList()
        assertEquals(listOf<SessionState>(SessionState.NeedsHouse(fallback)), states)
    }

    @Test
    fun `espera depois de ja ter estado nao vira sem internet`() = runTest {
        // Online, criar a casa gera um snapshot pendente (null): a tela segue no estado anterior.
        val decisions = Channel<SessionState?>(Channel.UNLIMITED)
        val seen = mutableListOf<SessionState>()
        val job = launch { SessionStates.awaitServer(decisions.consumeAsFlow(), timeoutMillis = 10_000).collect { seen += it } }
        decisions.send(SessionState.NeedsHouse(fallback))
        decisions.send(null)
        advanceTimeBy(60_000)
        runCurrent()
        assertEquals(listOf<SessionState>(SessionState.NeedsHouse(fallback)), seen)
        job.cancel()
    }
}
