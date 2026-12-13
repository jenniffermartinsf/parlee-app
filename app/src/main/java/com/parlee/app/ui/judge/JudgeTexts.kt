package com.parlee.app.ui.judge

import com.parlee.app.data.model.JudgeSource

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
}
