package com.parlee.app.data

import com.parlee.app.data.model.HourForecast
import com.parlee.app.data.model.WeatherInfo
import com.parlee.app.data.model.WeatherInfo.Condition
import com.parlee.app.data.remote.ForecastResponse
import java.time.Instant
import java.time.ZoneId
import kotlin.math.roundToInt

/** Converte a resposta do Open-Meteo em [WeatherInfo], com a leitura das próximas horas. */
object WeatherMapper {

    private const val RAIN_PROBABILITY = 50
    private const val DRY_PROBABILITY = 30
    private const val WINDOW_HOURS = 12

    fun map(response: ForecastResponse, city: String, zone: ZoneId = ZoneId.systemDefault()): WeatherInfo {
        val current = response.current
        val condition = condition(current.weatherCode)
        val isDay = current.isDay == 1

        val h = response.hourly
        val hours = h.time.indices.map { i ->
            HourForecast(
                epochSeconds = h.time[i],
                hour = Instant.ofEpochSecond(h.time[i]).atZone(zone).hour,
                temperatureC = (h.temperature.getOrNull(i) ?: current.temperature).roundToInt(),
                precipitationProbability = h.precipitationProbability.getOrNull(i) ?: 0,
                condition = condition(h.weatherCode.getOrNull(i) ?: current.weatherCode),
                isDay = (h.isDay.getOrNull(i) ?: 1) == 1,
            )
        }
        // Próximas 12 horas a partir da hora cheia atual.
        val startIndex = hours.indexOfLast { it.epochSeconds <= current.time }.coerceAtLeast(0)
        val next = hours.drop(startIndex + 1).take(WINDOW_HOURS)

        val rainIndex = next.indexOfFirst { it.isRainy() }
        val rain = next.getOrNull(rainIndex)
        val hoursUntilRain = if (rainIndex >= 0) rainIndex + 1 else null

        val outlook = when (condition) {
            Condition.RAINY -> next.firstOrNull { it.isDry() }
                ?.let { "Chuva deve parar por volta das ${it.hour}h" }
                ?: "Chuva segue pelas próximas horas"
            Condition.SUNNY -> {
                val head = if (!isDay) {
                    "Noite de céu limpo"
                } else {
                    next.firstOrNull { it.condition != Condition.SUNNY || !it.isDay }
                        ?.let { "Sol aberto até ${it.hour}h" } ?: "Sol aberto pelas próximas horas"
                }
                head + rainSuffix(rain)
            }
            Condition.CLOUDY -> (if (rain == null) "Sem chuva prevista nas próximas horas" else "Tempo firme por enquanto") + rainSuffix(rain)
        }

        return WeatherInfo(
            city = city,
            description = description(current.weatherCode, isDay),
            temperatureC = current.temperature.roundToInt(),
            condition = condition,
            isDay = isDay,
            outlook = outlook,
            rainAtHour = rain?.hour,
            hoursUntilRain = hoursUntilRain,
            next12h = next,
        )
    }

    private fun rainSuffix(rain: HourForecast?) =
        rain?.let { " · chuva prevista às ${it.hour}h (${it.precipitationProbability}%)" }.orEmpty()

    private fun HourForecast.isRainy() = condition == Condition.RAINY || precipitationProbability >= RAIN_PROBABILITY

    private fun HourForecast.isDry() = condition != Condition.RAINY && precipitationProbability < DRY_PROBABILITY

    /** Códigos WMO usados pelo Open-Meteo. */
    fun condition(code: Int): Condition = when (code) {
        0, 1 -> Condition.SUNNY
        2, 3, 45, 48 -> Condition.CLOUDY
        else -> Condition.RAINY // garoa, chuva, neve, pancadas e trovoadas (51–99)
    }

    fun description(code: Int, isDay: Boolean): String = when (code) {
        0 -> if (isDay) "Céu limpo" else "Noite limpa"
        1 -> "Predominantemente limpo"
        2 -> "Parcialmente nublado"
        3 -> "Nublado"
        45, 48 -> "Neblina"
        51, 53, 55 -> "Garoa"
        56, 57 -> "Garoa congelante"
        61 -> "Chuva fraca"
        63 -> "Chuva moderada"
        65 -> "Chuva forte"
        66, 67 -> "Chuva congelante"
        71, 73, 75, 77 -> "Neve"
        80, 81 -> "Pancadas de chuva"
        82 -> "Pancadas fortes"
        85, 86 -> "Pancadas de neve"
        95 -> "Trovoada"
        96, 99 -> "Trovoada com granizo"
        else -> "Tempo instável"
    }
}
