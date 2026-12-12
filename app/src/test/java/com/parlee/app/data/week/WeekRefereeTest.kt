package com.parlee.app.data.week

import com.parlee.app.data.model.ResidentEntity
import com.parlee.app.data.model.WeekOutcome
import org.junit.Assert.assertEquals
import org.junit.Test

class WeekRefereeTest {

    private fun r(name: String, pts: Int) = ResidentEntity(id = name, name = name, avatarColorHex = "#000000", weeklyPoints = pts)

    @Test fun `quem ficou atras paga a quem ficou na frente`() {
        val result = WeekReferee.judge(listOf(r("Jenniffer", 165), r("Paloma", 75)))
        assertEquals(WeekOutcome.WINNER, result.outcome)
        assertEquals(listOf("Jenniffer"), result.winners)
        assertEquals(listOf("Paloma"), result.payers)
        assertEquals(90, result.gapPoints)
    }

    @Test fun `diferenca pequena vira premio coletivo`() {
        val result = WeekReferee.judge(listOf(r("Jenniffer", 165), r("Paloma", 140)))
        assertEquals(WeekOutcome.COLLECTIVE, result.outcome)
        assertEquals(listOf("Jenniffer", "Paloma"), result.winners)
        assertEquals(emptyList<String>(), result.payers)
    }

    @Test fun `diferenca exatamente no limite ainda e coletivo`() {
        assertEquals(WeekOutcome.COLLECTIVE, WeekReferee.judge(listOf(r("A", 180), r("B", 150))).outcome)
        assertEquals(WeekOutcome.WINNER, WeekReferee.judge(listOf(r("A", 181), r("B", 150))).outcome)
    }

    @Test fun `sem bater a meta nao ha premio, mesmo equilibrado`() {
        assertEquals(WeekOutcome.NO_PRIZE, WeekReferee.judge(listOf(r("A", 0), r("B", 0))).outcome)
        assertEquals(WeekOutcome.NO_PRIZE, WeekReferee.judge(listOf(r("A", 149), r("B", 20))).outcome)
    }

    @Test fun `empates entram nos dois lados`() {
        val result = WeekReferee.judge(listOf(r("A", 200), r("B", 200), r("C", 50), r("D", 50)))
        assertEquals(listOf("A", "B"), result.winners)
        assertEquals(listOf("C", "D"), result.payers)
    }

    @Test fun `junta nomes em portugues`() {
        assertEquals("Ana, Bia e Caio", WeekReferee.joinNames(listOf("Ana", "Bia", "Caio")))
        assertEquals("Ana e Bia", WeekReferee.joinNames(listOf("Ana", "Bia")))
    }
}
