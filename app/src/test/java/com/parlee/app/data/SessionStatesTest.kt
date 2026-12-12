package com.parlee.app.data

import com.parlee.app.data.model.UserProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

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
}
