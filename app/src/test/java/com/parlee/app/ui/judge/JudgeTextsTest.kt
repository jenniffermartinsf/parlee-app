package com.parlee.app.ui.judge

import com.parlee.app.data.model.JudgeSource
import com.parlee.app.data.model.ResidentEntity
import com.parlee.app.data.week.WeekReferee
import org.junit.Assert.assertEquals
import org.junit.Test

class JudgeTextsTest {

    @Test fun geminiAnswered() {
        assertEquals("Sugestão do Gemini.", JudgeTexts.sourceNote(JudgeSource.AI, geminiConfigured = true))
    }

    @Test fun geminiRefused_saysTheSuggestionCameFromTheRules() {
        // App Check recusou, sem rede ou cota: o FallbackJudge usa as regras e a tela precisa dizer.
        assertEquals(
            "O Gemini não respondeu agora; esta sugestão veio das regras locais do Parlee.",
            JudgeTexts.sourceNote(JudgeSource.OFFLINE, geminiConfigured = true),
        )
    }

    @Test fun withoutAiLogic_onlyTheRules() {
        assertEquals("Sugestão das regras locais do Parlee.", JudgeTexts.sourceNote(JudgeSource.OFFLINE, geminiConfigured = false))
    }

    private fun week(vararg points: Int) = points.mapIndexed { i, p -> ResidentEntity("$i", "R$i", "#C2410C", p) }

    @Test fun balanceStatus_followsTheReferee() {
        val goal = WeekReferee.GOAL
        val gap = WeekReferee.BALANCED_GAP
        assertEquals("Prêmio coletivo!", JudgeTexts.balanceStatus(week(goal, goal - gap)))
        assertEquals("Desequilibrado", JudgeTexts.balanceStatus(week(goal, goal - gap - 1)))
        // Equilibrado, mas ninguém chegou à meta: ainda não há prêmio.
        assertEquals("Equilibrado", JudgeTexts.balanceStatus(week(goal - 1, goal - 1)))
        assertEquals("Equilibrado", JudgeTexts.balanceStatus(emptyList()))
    }

    @Test fun adjustments_usesSingularAndPlural() {
        assertEquals("0 ajustes", JudgeTexts.adjustments(0))
        assertEquals("1 ajuste", JudgeTexts.adjustments(1))
        assertEquals("2 ajustes", JudgeTexts.adjustments(2))
    }

    @Test fun balanceLimit_usesTheRefereeNumber() {
        assertEquals("Equilíbrio ≤ ${WeekReferee.BALANCED_GAP}", JudgeTexts.balanceLimit().replace('\u00A0', ' '))
    }
}
