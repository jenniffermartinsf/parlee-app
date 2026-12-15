package com.parlee.app.ui.judge

import com.parlee.app.data.model.JudgeSource
import com.parlee.app.data.model.ResidentEntity
import com.parlee.app.data.model.WeekOutcome
import com.parlee.app.data.week.WeekReferee

/** Textos puros da aba Acordo. */
object JudgeTexts {

    /**
     * De onde veio a sugestão (divisão ou troca). Com o AI Logic configurado, `OFFLINE` quer dizer
     * que o Gemini falhou (sem rede, App Check recusou, cota) e o `FallbackJudge` usou as regras.
     */
    fun sourceNote(source: JudgeSource, geminiConfigured: Boolean): String = when {
        source == JudgeSource.AI -> "Sugestão do Gemini."
        geminiConfigured -> "O Gemini não respondeu agora; esta sugestão veio das regras locais do Parlee."
        else -> "Sugestão das regras locais do Parlee."
    }

    /** "Equilíbrio ≤ 30": o limite do [WeekReferee] para o prêmio coletivo. */
    fun balanceLimit(): String = "Equilíbrio ≤\u00A0${WeekReferee.BALANCED_GAP}"

    fun adjustments(count: Int): String = "$count ${if (count == 1) "ajuste" else "ajustes"}"

    /** Como está um placar (o atual ou o projetado), pelas regras do fechamento. */
    fun balanceStatus(residents: List<ResidentEntity>): String {
        val result = WeekReferee.judge(residents)
        return when {
            result.outcome == WeekOutcome.COLLECTIVE -> "Prêmio coletivo!"
            result.gapPoints <= WeekReferee.BALANCED_GAP -> "Equilibrado"
            else -> "Desequilibrado"
        }
    }
}
