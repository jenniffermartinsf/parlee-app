package com.parlee.app.data

import com.parlee.app.data.house.HouseRules
import com.parlee.app.data.house.HouseRules.PALETTE
import com.parlee.app.data.house.StarterChores
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HouseRulesTest {

    @Test fun firstFreeColor_skipsUsed() {
        assertEquals(PALETTE[1], HouseRules.firstFreeColor(setOf(PALETTE[0])))
        assertEquals(PALETTE[0], HouseRules.firstFreeColor(PALETTE.toSet()))  // todas usadas: volta ao início
    }

    @Test fun firstFreeColor_ignoresCase() {
        assertEquals(PALETTE[1], HouseRules.firstFreeColor(setOf(PALETTE[0].lowercase())))
    }

    @Test fun lastMemberLeaving_deletesHouse() {
        assertTrue(HouseRules.shouldDeleteHouse(remainingMembers = 0))
        assertFalse(HouseRules.shouldDeleteHouse(remainingMembers = 1))
    }

    @Test fun palette_hasTheAvatarColors() {
        assertEquals(8, PALETTE.size)
        assertEquals("#C2410C", PALETTE[0])
        assertEquals(PALETTE.size, PALETTE.toSet().size)
    }

    @Test fun starterChores_areTheEightOpenTasks() {
        assertEquals(8, StarterChores.all.size)
        assertTrue(StarterChores.all.none { it.isCompleted || it.assignedResidentId != null })
        assertEquals(setOf(10, 25, 40), StarterChores.all.map { it.effortPoints }.toSet())
    }

    @Test fun authErrors_areTranslated() {
        assertEquals("Esse e-mail já tem uma conta. Toque em Entrar.", AuthErrors.message("ERROR_EMAIL_ALREADY_IN_USE"))
        assertEquals("A senha precisa ter no mínimo 8 caracteres.", AuthErrors.message("ERROR_WEAK_PASSWORD"))
        assertEquals("E-mail ou senha não conferem.", AuthErrors.message("ERROR_INVALID_CREDENTIAL"))
        assertEquals("E-mail ou senha não conferem.", AuthErrors.message("ERROR_WRONG_PASSWORD"))
        assertEquals("Esse e-mail não parece válido.", AuthErrors.message("ERROR_INVALID_EMAIL"))
        assertEquals("Entre de novo para excluir a conta.", AuthErrors.message("ERROR_REQUIRES_RECENT_LOGIN"))
        assertEquals(AuthErrors.NETWORK, AuthErrors.message("ERROR_NETWORK_REQUEST_FAILED"))
        assertEquals(AuthErrors.GENERIC, AuthErrors.message("ALGO_NOVO"))
        assertEquals(AuthErrors.GENERIC, AuthErrors.message(null))
    }
}
