package com.parlee.app.ui

import com.parlee.app.data.SessionState
import com.parlee.app.data.model.House
import com.parlee.app.data.model.ResidentEntity
import com.parlee.app.data.model.UserProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ParleeUiStateTest {

    private val profile = UserProfile(uid = "u1", name = "  Ana Paula Souza ", email = "ana@exemplo.com", houseId = "h1")
    private val residents = listOf(
        ResidentEntity(id = "r1", name = "Ana Paula Souza", avatarColorHex = "#000000"),
        ResidentEntity(id = "r2", name = "Outra", avatarColorHex = "#000000", uid = "u1"),
    )

    @Test fun accountResident_isTheOneWithTheUid_notTheSameName() {
        val state = ParleeUiState(session = SessionState.Ready(profile, "h1"), residents = residents)
        assertEquals("r2", state.accountResidentId)
    }

    @Test fun accountResident_nullWithoutUidMatch() {
        val state = ParleeUiState(session = SessionState.Ready(profile, "h1"), residents = residents.take(1))
        assertNull(state.accountResidentId)
        assertNull(ParleeUiState(residents = residents).accountResidentId)
    }

    @Test fun firstName_comesFromProfile() {
        assertEquals("Ana", ParleeUiState(session = SessionState.Ready(profile, "h1")).userFirstName)
        assertEquals("Ana", ParleeUiState(session = SessionState.NeedsHouse(profile)).userFirstName)
        assertEquals("Parlee", ParleeUiState(session = SessionState.SignedOut).userFirstName)
    }

    @Test fun houseName_andCode_comeFromHouse() {
        val house = House(id = "h1", name = "Apto 42", inviteCode = "PRL-4K7Q", ownerUid = "u1")
        assertEquals("Apto 42", ParleeUiState(house = house).houseName)
        assertEquals("PRL-4K7Q", ParleeUiState(house = house).inviteCode)
        assertEquals("Minha casa", ParleeUiState().houseName)
        assertNull(ParleeUiState().inviteCode)
    }
}
