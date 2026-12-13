package com.parlee.app.data

import com.parlee.app.data.model.ChoreEntity
import com.parlee.app.data.house.PointsMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PointsMathTest {

    @Test fun completingCreditsTheAssignedResident() {
        val chore = ChoreEntity("c1", "Faxina", 40, assignedResidentId = "r1")
        assertEquals(PointsMath.PointsChange("r1", 40), PointsMath.pointsChange(chore, completed = true))
    }

    @Test fun reopeningAfterReassignment_debitsWhoEarned() {
        // Ana (r1) concluiu e ganhou 40; depois a tarefa foi reatribuída para a Bia (r2).
        val chore = ChoreEntity("c1", "Faxina", 40, assignedResidentId = "r2", isCompleted = true, completedBy = "r1")
        assertEquals(PointsMath.PointsChange("r1", -40), PointsMath.pointsChange(chore, completed = false))
    }

    @Test fun reopeningOldChoreWithoutCompletedBy_fallsBackToAssigned() {
        val chore = ChoreEntity("c1", "Faxina", 40, assignedResidentId = "r2", isCompleted = true)
        assertEquals(PointsMath.PointsChange("r2", -40), PointsMath.pointsChange(chore, completed = false))
    }

    @Test fun noChange_whenStateIsTheSameOrNobodyScored() {
        assertNull(PointsMath.pointsChange(ChoreEntity("c1", "Faxina", 40, assignedResidentId = "r1"), completed = false))
        assertNull(PointsMath.pointsChange(ChoreEntity("c1", "Faxina", 40), completed = true))
        // Concluída sem responsável e sem completedBy: ninguém ganhou, ninguém perde.
        assertNull(PointsMath.pointsChange(ChoreEntity("c1", "Faxina", 40, isCompleted = true), completed = false))
    }
}
