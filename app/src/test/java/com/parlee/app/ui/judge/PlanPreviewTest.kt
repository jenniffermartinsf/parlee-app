package com.parlee.app.ui.judge

import com.parlee.app.data.model.Assignment
import com.parlee.app.data.model.BalancePlan
import com.parlee.app.data.model.ChoreEntity
import com.parlee.app.data.model.JudgeSource
import com.parlee.app.data.model.ResidentEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PlanPreviewTest {

    private val ana = ResidentEntity("a", "Ana", "#C2410C", weeklyPoints = 100)
    private val bia = ResidentEntity("b", "Bia", "#006A63", weeklyPoints = 40)
    private val residents = listOf(bia, ana)

    private fun plan(vararg assignments: Pair<String, String>) =
        BalancePlan("", "", assignments.map { (chore, resident) -> Assignment(chore, resident, "porque sim") }, JudgeSource.OFFLINE)

    @Test fun projectsTheScoreWithTheProposedOwners() {
        val chores = listOf(ChoreEntity("1", "Banheiro", 40, assignedResidentId = "a"), ChoreEntity("2", "Lixo", 10, assignedResidentId = "a"))
        val preview = PlanPreview.of(plan("1" to "b", "2" to "a"), chores, residents)
        assertEquals(listOf(110, 80), preview.projected.map { it.weeklyPoints })
        assertEquals(mapOf("a" to 10, "b" to 40), preview.effort)
    }

    @Test fun listsOnlyWhatChangesHands() {
        val chores = listOf(ChoreEntity("1", "Banheiro", 40, assignedResidentId = "a"), ChoreEntity("2", "Lixo", 10))
        val preview = PlanPreview.of(plan("1" to "a", "2" to "b"), chores, residents)
        val change = preview.changes.single()
        assertEquals("Lixo", change.chore.title)
        assertNull(change.from)
        assertEquals("Bia", change.to.name)
        assertEquals("porque sim", change.reason)
        assertEquals(1, preview.unchanged)
    }

    @Test fun ignoresDoneChoresAndUnknownIds() {
        val chores = listOf(ChoreEntity("1", "Banheiro", 40, assignedResidentId = "a", isCompleted = true), ChoreEntity("2", "Lixo", 10))
        val preview = PlanPreview.of(plan("1" to "b", "2" to "sumiu", "x" to "b"), chores, residents)
        assertEquals(emptyList<PlanChange>(), preview.changes)
        assertEquals(listOf(100, 40), preview.projected.map { it.weeklyPoints })
    }
}
