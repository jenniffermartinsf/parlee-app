package com.parlee.app.data.week

import com.parlee.app.data.model.ChoreEntity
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

    private fun chore(id: String, completed: Boolean) =
        ChoreEntity(id = id, title = id, effortPoints = 10, isOutdoor = false, assignedResidentId = null, isCompleted = completed)
}
