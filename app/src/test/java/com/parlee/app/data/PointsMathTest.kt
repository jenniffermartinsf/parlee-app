package com.parlee.app.data

import com.parlee.app.data.house.PointsMath.pointsDelta
import com.parlee.app.data.model.ChoreEntity
import org.junit.Assert.assertEquals
import org.junit.Test

class PointsMathTest {

    @Test fun completingAddsAndReopeningRemovesPoints() {
        val chore = ChoreEntity("c1", "Faxina", 40, assignedResidentId = "r1")
        assertEquals(40, pointsDelta(chore, completed = true))
        assertEquals(-40, pointsDelta(chore.copy(isCompleted = true), completed = false))
        assertEquals(0, pointsDelta(chore.copy(isCompleted = true), completed = true))   // já concluída: nada muda
        assertEquals(0, pointsDelta(chore.copy(assignedResidentId = null), completed = true))
    }

    @Test fun reopeningAnOpenChoreChangesNothing() {
        val chore = ChoreEntity("c1", "Faxina", 40, assignedResidentId = "r1")
        assertEquals(0, pointsDelta(chore, completed = false))
    }
}
