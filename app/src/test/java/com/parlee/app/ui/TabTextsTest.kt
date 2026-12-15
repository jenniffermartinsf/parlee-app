package com.parlee.app.ui

import com.parlee.app.data.model.ChoreEntity
import com.parlee.app.data.model.ResidentEntity
import com.parlee.app.data.model.WeatherInfo
import com.parlee.app.data.week.WeekReferee
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TabTextsTest {

    private fun resident(id: String, points: Int = 0) = ResidentEntity(id, id, "#C2410C", points)

    private fun weather(
        outlook: String = "Sol aberto até 17h",
        condition: WeatherInfo.Condition = WeatherInfo.Condition.SUNNY,
        isDay: Boolean = true,
        rainAtHour: Int? = null,
        hoursUntilRain: Int? = null,
    ) = WeatherInfo("São Paulo", "", 28, condition, isDay, outlook, rainAtHour, hoursUntilRain, emptyList())

    @Test fun houseSummary_usesSingularAndPlural() {
        assertEquals("3 moradoras · 8 tarefas combinadas", TabTexts.houseSummary(3, 8))
        assertEquals("1 moradora · 1 tarefa combinada", TabTexts.houseSummary(1, 1))
        assertEquals("1 moradora · 0 tarefas combinadas", TabTexts.houseSummary(1, 0))
    }

    @Test fun pending_usesSingularAndPlural() {
        assertEquals("0 pendentes", TabTexts.pending(0))
        assertEquals("1 pendente", TabTexts.pending(1))
        assertEquals("4 pendentes", TabTexts.pending(4))
    }

    @Test fun balanceRule_usesTheRefereeNumbers() {
        val rule = TabTexts.balanceRule().replace('\u00A0', ' ')
        assertTrue(rule.contains("${WeekReferee.BALANCED_GAP} pts"))
        assertTrue(rule.contains("${WeekReferee.GOAL} pts"))
    }

    @Test fun weather_saysItIsGoodForOutdoorOnlyByDayAndWithoutRainSoon() {
        assertEquals("Sol aberto até 17h. Bom para varal e quintal agora.", TabTexts.weatherWindow(weather()))
        assertEquals("Noite de céu limpo", TabTexts.weatherWindow(weather("Noite de céu limpo", isDay = false)))
        assertEquals(
            "Chuva prevista às 15h",
            TabTexts.weatherWindow(weather(rainAtHour = 15, hoursUntilRain = 1)),
        )
        assertEquals(
            "Chuva prevista às 18h. Bom para varal e quintal agora.",
            TabTexts.weatherWindow(weather(rainAtHour = 18, hoursUntilRain = 4)),
        )
        assertEquals(
            "Chuva segue pelas próximas horas",
            TabTexts.weatherWindow(weather("Chuva segue pelas próximas horas", WeatherInfo.Condition.RAINY)),
        )
    }

    @Test fun choreAction_saysWhatTheTapDoes() {
        val chore = ChoreEntity("c", "Lavar quintal", 40, isOutdoor = true)
        assertEquals("Concluir Lavar quintal, Rafael, Pesada, externa, 40 pontos", TabTexts.choreAction(chore, "Rafael"))
        assertEquals(
            "Reabrir Lavar louça, sem responsável, Leve, 10 pontos",
            TabTexts.choreAction(ChoreEntity("d", "Lavar louça", 10, isCompleted = true), null),
        )
    }

    @Test fun residentsInOrder_putsTheAccountFirst() {
        val residents = listOf(resident("c"), resident("a"), resident("b"))
        assertEquals(listOf("b", "a", "c"), TabTexts.inOrder(residents, "b").map { it.id })
        assertEquals(listOf("a", "b", "c"), TabTexts.inOrder(residents, null).map { it.id })
    }

    @Test fun balanceTilt_leansToTheHeavierEndAndStaysSubtle() {
        assertEquals(0f, TabTexts.balanceTilt(emptyList()), 0f)
        assertEquals(0f, TabTexts.balanceTilt(listOf(80, 80)), 0f)
        assertTrue(TabTexts.balanceTilt(listOf(165, 120, 75)) < 0f)
        assertTrue(TabTexts.balanceTilt(listOf(75, 165)) > 0f)
        assertEquals(TabTexts.MAX_TILT, TabTexts.balanceTilt(listOf(0, 900)), 0f)
    }
}
