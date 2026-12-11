package com.parlee.app.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import retrofit2.http.GET
import retrofit2.http.Query

/**
 * Open-Meteo — `GET /v1/forecast`. Sem chave de API (uso não comercial, atribuição CC BY 4.0).
 * Horários em Unix time (UTC), comparáveis direto com o relógio do aparelho.
 */
interface OpenMeteoApi {
    @GET("v1/forecast")
    suspend fun forecast(
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
        @Query("current") current: String = "temperature_2m,weather_code,is_day",
        @Query("hourly") hourly: String = "temperature_2m,precipitation_probability,weather_code,is_day",
        @Query("forecast_hours") forecastHours: Int = 30,
        @Query("timezone") timezone: String = "auto",
        @Query("timeformat") timeformat: String = "unixtime",
    ): ForecastResponse

    companion object {
        const val BASE_URL = "https://api.open-meteo.com/"
    }
}

@Serializable
data class ForecastResponse(
    val current: CurrentBlock,
    val hourly: HourlyBlock,
)

@Serializable
data class CurrentBlock(
    val time: Long,
    @SerialName("temperature_2m") val temperature: Double,
    @SerialName("weather_code") val weatherCode: Int,
    @SerialName("is_day") val isDay: Int = 1,
)

@Serializable
data class HourlyBlock(
    val time: List<Long>,
    @SerialName("temperature_2m") val temperature: List<Double?> = emptyList(),
    @SerialName("precipitation_probability") val precipitationProbability: List<Int?> = emptyList(),
    @SerialName("weather_code") val weatherCode: List<Int?> = emptyList(),
    @SerialName("is_day") val isDay: List<Int?> = emptyList(),
)
