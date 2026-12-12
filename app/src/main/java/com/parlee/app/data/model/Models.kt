package com.parlee.app.data.model

/** Uma hora da previsão. [epochSeconds] em UTC; [hour] já no fuso do aparelho. */
data class HourForecast(
    val epochSeconds: Long,
    val hour: Int,
    val temperatureC: Int,
    val precipitationProbability: Int,
    val condition: WeatherInfo.Condition,
    val isDay: Boolean,
)

/** Clima atual + próximas horas, já traduzido para o que importa na casa. */
data class WeatherInfo(
    val city: String,
    val description: String,
    val temperatureC: Int,
    val condition: Condition,
    val isDay: Boolean,
    /** Ex.: "Sol aberto até 17h", "Chuva deve parar por volta das 15h". */
    val outlook: String,
    /** Hora local da próxima chuva prevista (≥ 50%) nas próximas 12h, se houver. */
    val rainAtHour: Int?,
    /** Horas até a próxima chuva prevista; null se não houver nas próximas 12h. */
    val hoursUntilRain: Int?,
    val next12h: List<HourForecast>,
) {
    enum class Condition { SUNNY, CLOUDY, RAINY }

    /** Bom para varal/quintal: sem chuva agora e nenhuma prevista nas próximas 3 horas. */
    val isGoodForOutdoor: Boolean
        get() = condition != Condition.RAINY && (hoursUntilRain == null || hoursUntilRain >= 3)
}

sealed interface WeatherState {
    data object Loading : WeatherState
    data class Available(val info: WeatherInfo) : WeatherState
    data class Unavailable(val reason: String) : WeatherState
}

/** Quem gerou a resposta do Juiz: o Gemini ou o motor offline por regras. */
enum class JudgeSource { AI, OFFLINE }

data class Assignment(
    val choreId: String,
    val residentId: String,
    val justification: String,
)

data class BalancePlan(
    val diagnosis: String,
    val summary: String,
    val assignments: List<Assignment>,
    val source: JudgeSource,
)

/**
 * Troca justa: quem pediu passa [givenChoreId] para [withResidentId] e, se houver,
 * assume [receivedChoreId] no lugar.
 */
data class SwapOption(
    val givenChoreId: String,
    val withResidentId: String,
    val receivedChoreId: String?,
    val justification: String,
)

data class SwapProposal(
    val message: String,
    val options: List<SwapOption>,
    val source: JudgeSource,
)
