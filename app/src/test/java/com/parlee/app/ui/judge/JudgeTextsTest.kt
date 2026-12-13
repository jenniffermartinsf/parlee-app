package com.parlee.app.ui.judge

import com.parlee.app.data.model.JudgeSource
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
}
