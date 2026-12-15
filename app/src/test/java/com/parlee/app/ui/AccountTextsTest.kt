package com.parlee.app.ui

import com.parlee.app.data.AuthErrors
import com.parlee.app.data.OfflineException
import com.parlee.app.data.ResidentHasAccountException
import com.parlee.app.data.house.NoFreeInviteCodeException
import com.parlee.app.data.house.ResidentAlreadyClaimedException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AccountTextsTest {

    @Test fun inviteMessage_hasTheCode() {
        assertEquals("Entre na nossa casa no Parlee com o código PRL-4K7Q", AccountTexts.inviteMessage("PRL-4K7Q"))
    }

    @Test fun resetSent_trimsEmail() {
        assertEquals("Enviamos um link para ana@exemplo.com", AccountTexts.resetSent("  ana@exemplo.com "))
    }

    @Test fun houseName_blankIsError() {
        assertEquals("Dê um nome para a sua casa.", AccountTexts.houseNameError("   "))
        assertNull(AccountTexts.houseNameError("Apartamento 42"))
    }

    @Test fun inviteCode_malformedIsNotFound_validIsNormalized() {
        assertNull(AccountTexts.normalizedCode("PRL-0O1I"))
        assertNull(AccountTexts.normalizedCode(""))
        assertEquals("PRL-4K7Q", AccountTexts.normalizedCode(" prl 4k7q "))
        assertEquals("Código não encontrado.", AccountTexts.CODE_NOT_FOUND)
    }

    @Test fun residentCount_singularAndPlural() {
        assertEquals("1 moradora", AccountTexts.residentCount(1))
        assertEquals("3 moradoras", AccountTexts.residentCount(3))
    }

    @Test fun errors_appExceptionsKeepTheirMessage() {
        assertEquals("Conecte-se para fechar a semana.", UiErrors.message(OfflineException()))
        assertEquals("Essa moradora já entrou com outra conta.", UiErrors.message(ResidentAlreadyClaimedException()))
        assertEquals(ResidentHasAccountException().message, UiErrors.message(ResidentHasAccountException()))
        assertEquals(NoFreeInviteCodeException().message, UiErrors.message(NoFreeInviteCodeException()))
        assertEquals("Dê um nome para a sua casa.", UiErrors.message(IllegalArgumentException("Dê um nome para a sua casa.")))
    }

    @Test fun errors_offlineAccountActionSaysNoInternet() {
        // Excluir conta passa pelo AuthErrors.from (runAuth), sair/entrar na casa pelo UiErrors.
        assertEquals(AuthErrors.NETWORK, AuthErrors.from(OfflineException(AuthErrors.NETWORK)))
        assertEquals(AuthErrors.NETWORK, UiErrors.message(OfflineException(AuthErrors.NETWORK)))
    }

    @Test fun errors_unknownIsGeneric() {
        assertEquals(AuthErrors.GENERIC, UiErrors.message(RuntimeException("boom")))
    }
}
