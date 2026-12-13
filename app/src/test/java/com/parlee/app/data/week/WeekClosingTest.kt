package com.parlee.app.data.week

import com.parlee.app.data.model.ChoreEntity
import com.parlee.app.data.model.ResidentEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** O que a transação de fechar a semana decide com o que leu dentro dela. */
class WeekClosingTest {

    @Test fun otherPhoneAlreadyClosedAndOpenedTheNextWeek_returnsThePreviewWeek() {
        // No retry da transação currentWeekId já aponta para a semana nova (aberta):
        // fechar de novo fecharia a semana nova vazia.
        assertEquals(
            "w1",
            WeekClosing.alreadyClosedWeekId(currentWeekId = "w2", currentIsClosed = false, previewWeekId = "w1"),
        )
    }

    @Test fun currentWeekAlreadyClosed_returnsIt() {
        assertEquals(
            "w1",
            WeekClosing.alreadyClosedWeekId(currentWeekId = "w1", currentIsClosed = true, previewWeekId = "w1"),
        )
    }

    @Test fun samesWeekStillOpen_closesIt() {
        assertNull(WeekClosing.alreadyClosedWeekId(currentWeekId = "w1", currentIsClosed = false, previewWeekId = "w1"))
        assertNull(WeekClosing.alreadyClosedWeekId(currentWeekId = null, currentIsClosed = false, previewWeekId = null))
    }

    @Test fun choresToReopen_usesWhatTheTransactionRead() {
        // A c2 foi concluída depois da leitura prévia: também volta aberta para a semana nova.
        val chores = listOf(chore("c1", completed = true), chore("c2", completed = true), chore("c3", completed = false))
        assertEquals(listOf("c1", "c2"), WeekClosing.choresToReopen(chores))
    }

    @Test fun residentsLeftOut_areTheOnesCreatedAfterTheTransactionListWithPoints() {
        // A transação zerou r1 e r2; r3 foi criada depois da leitura e chegou a pontuar.
        val after = listOf(resident("r1", 0), resident("r2", 0), resident("r3", 15), resident("r4", 0))
        assertEquals(listOf("r3"), WeekClosing.residentsLeftOut(zeroedIds = setOf("r1", "r2"), current = after))
    }

    @Test fun choresLeftOut_areCompletedOnesTheTransactionDidNotRead() {
        val after = listOf(chore("c1", completed = false), chore("c9", completed = true), chore("c8", completed = false))
        assertEquals(listOf("c9"), WeekClosing.choresLeftOut(readIds = setOf("c1"), current = after))
    }

    @Test fun nothingLeftOut_whenListsDidNotChange() {
        assertEquals(emptyList<String>(), WeekClosing.residentsLeftOut(setOf("r1"), listOf(resident("r1", 30))))
        assertEquals(emptyList<String>(), WeekClosing.choresLeftOut(setOf("c1"), listOf(chore("c1", completed = true))))
    }

    private fun resident(id: String, points: Int) = ResidentEntity(id = id, name = id, avatarColorHex = "#FFFFFF", weeklyPoints = points)

    private fun chore(id: String, completed: Boolean) =
        ChoreEntity(id = id, title = id, effortPoints = 10, isOutdoor = false, assignedResidentId = null, isCompleted = completed)
}
