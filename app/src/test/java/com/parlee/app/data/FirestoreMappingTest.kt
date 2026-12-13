package com.parlee.app.data

import com.parlee.app.data.model.ChoreEntity
import com.parlee.app.data.model.HistoryEntity
import com.parlee.app.data.model.House
import com.parlee.app.data.model.ResidentEntity
import com.parlee.app.data.model.UserProfile
import com.parlee.app.data.model.WeekEntity
import com.parlee.app.data.model.WeekOutcome
import com.parlee.app.data.remote.choreFromMap
import com.parlee.app.data.remote.historyFromMap
import com.parlee.app.data.remote.houseFromMap
import com.parlee.app.data.remote.residentFromMap
import com.parlee.app.data.remote.toMap
import com.parlee.app.data.remote.userProfileFromMap
import com.parlee.app.data.remote.weekFromMap
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class FirestoreMappingTest {

    @Test fun chore_roundTripsThroughMap() {
        val chore = ChoreEntity("c1", "Lavar quintal", 40, isOutdoor = true, assignedResidentId = "r2")
        assertEquals(chore, choreFromMap("c1", chore.toMap()))
    }

    @Test fun chore_roundTripsWithNullsAndJustification() {
        val unassigned = ChoreEntity("c2", "Louça", 10)
        assertEquals(unassigned, choreFromMap("c2", unassigned.toMap()))
        val judged = ChoreEntity("c3", "Banheiro", 25, isCompleted = true, assignedResidentId = "r1", aiJustification = "Equilibra a semana")
        assertEquals(judged, choreFromMap("c3", judged.toMap()))
    }

    @Test fun chore_roundTripsWhoEarnedThePoints() {
        val done = ChoreEntity("c4", "Faxina", 40, assignedResidentId = "r2", isCompleted = true, completedBy = "r1")
        assertEquals(done, choreFromMap("c4", done.toMap()))
        assertEquals("r1", done.toMap()["completedBy"])
    }

    @Test fun resident_roundTripsWithAndWithoutUid() {
        val noAccount = ResidentEntity("r1", "Paloma", "#FF8A65", weeklyPoints = 75)
        assertEquals(noAccount, residentFromMap("r1", noAccount.toMap()))
        val withAccount = ResidentEntity("r2", "Jenniffer", "#4DB6AC", weeklyPoints = 165, uid = "uid-123")
        assertEquals(withAccount, residentFromMap("r2", withAccount.toMap()))
    }

    @Test fun resident_usesFirestoreFieldNames() {
        val map = ResidentEntity("r1", "Paloma", "#FF8A65").toMap()
        assertEquals("#FF8A65", map["colorHex"])
        assertFalse(map.containsKey("id"))
    }

    @Test fun week_roundTripsOpenAndClosed() {
        val open = WeekEntity("w1", prize = "Chocolate", startedAt = 1_765_000_000_000L)
        assertEquals(open, weekFromMap("w1", open.toMap()))
        val closed = WeekEntity(
            id = "w2",
            prize = "Pizza",
            startedAt = 1_765_000_000_000L,
            closedAt = 1_765_600_000_000L,
            outcome = WeekOutcome.WINNER.name,
            winnerNames = "Jenniffer",
            payerNames = "Paloma",
            leaderPoints = 165,
            gapPoints = 90,
            message = "A conta é sua!",
            isPaid = true,
        )
        assertEquals(closed, weekFromMap("w2", closed.toMap()))
        assertEquals(WeekOutcome.WINNER, weekFromMap("w2", closed.toMap())?.outcomeType)
    }

    @Test fun history_roundTripsThroughMap() {
        val item = HistoryEntity("h1", "Lavar quintal", "Jenniffer", 40, completedAt = 1_765_100_000_000L)
        assertEquals(item, historyFromMap("h1", item.toMap()))
    }

    @Test fun house_roundTripsWithAndWithoutCurrentWeek() {
        val fresh = House("h1", "Casa da Vila", "PRL-4K7Q", ownerUid = "uid-1", currentWeekId = null)
        assertEquals(fresh, houseFromMap("h1", fresh.toMap()))
        val running = fresh.copy(currentWeekId = "w9")
        assertEquals(running, houseFromMap("h1", running.toMap()))
    }

    @Test fun userProfile_roundTripsWithAndWithoutHouse() {
        val noHouse = UserProfile("uid-1", "Jenniffer", "jen@example.com", houseId = null)
        assertEquals(noHouse, userProfileFromMap("uid-1", noHouse.toMap()))
        val inHouse = noHouse.copy(houseId = "h1")
        assertEquals(inHouse, userProfileFromMap("uid-1", inHouse.toMap()))
    }

    @Test fun idComesFromDocumentNotFromMap() {
        val map = ChoreEntity("c1", "Louça", 10).toMap() + ("id" to "outro")
        assertEquals("c1", choreFromMap("c1", map)?.id)
    }

    @Test fun numbersComeBackAsLongFromFirestore() {
        // O Firestore devolve inteiros como Long; o mapeamento precisa aceitar qualquer Number.
        val map = mapOf<String, Any?>("name" to "Paloma", "colorHex" to "#FF8A65", "weeklyPoints" to 75L)
        assertEquals(75, residentFromMap("r1", map)?.weeklyPoints)
    }

    @Test fun missingRequiredFieldReturnsNull() {
        assertNull(choreFromMap("c1", mapOf("effortPoints" to 10L)))
        assertNull(residentFromMap("r1", emptyMap()))
        assertNull(houseFromMap("h1", mapOf("name" to "Casa")))
    }
}
