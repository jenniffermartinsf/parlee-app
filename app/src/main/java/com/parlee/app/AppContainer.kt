package com.parlee.app

import android.content.Context
import com.parlee.app.data.AccountRepository
import com.parlee.app.data.ParleeRepository
import com.parlee.app.data.SettingsRepository
import com.parlee.app.data.ai.FallbackJudge
import com.parlee.app.data.ai.GEMINI_MODEL
import com.parlee.app.data.ai.GeminiJudge
import com.parlee.app.data.ai.RuleBasedJudge
import com.parlee.app.data.local.ParleeDatabase
import com.parlee.app.data.remote.GeminiApi
import com.parlee.app.data.remote.OpenMeteoApi
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit

/** Injeção de dependência manual: pequena o bastante para não precisar de framework. */
class AppContainer(context: Context) {

    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
        coerceInputValues = true
    }

    private val okHttp = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .apply {
            if (BuildConfig.DEBUG) {
                // BASIC: só método, URL e status. A chave do Gemini vai no header, que não é logado.
                addInterceptor(HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BASIC })
            }
        }
        .build()

    private fun retrofit(baseUrl: String) = Retrofit.Builder()
        .baseUrl(baseUrl)
        .client(okHttp)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()

    private val database = ParleeDatabase.create(context)

    // Temporário até a Task 6 (Firebase AI Logic): sem chave no BuildConfig, o juiz
    // Gemini fica desligado e o FallbackJudge usa as regras locais.
    private val geminiApiKey = ""

    private val geminiJudge = geminiApiKey.takeIf { it.isNotBlank() }?.let { key ->
        GeminiJudge(
            api = retrofit(GeminiApi.BASE_URL).create(GeminiApi::class.java),
            json = json,
            apiKey = key,
            model = GEMINI_MODEL,
        )
    }

    val repository = ParleeRepository(
        db = database,
        weatherApi = retrofit(OpenMeteoApi.BASE_URL).create(OpenMeteoApi::class.java),
        judge = FallbackJudge(primary = geminiJudge, fallback = RuleBasedJudge()),
        weatherCity = BuildConfig.WEATHER_CITY,
        latitude = BuildConfig.WEATHER_LATITUDE.toDouble(),
        longitude = BuildConfig.WEATHER_LONGITUDE.toDouble(),
    )

    val isGeminiConfigured: Boolean = geminiJudge != null

    val accounts = AccountRepository(context)

    val settings = SettingsRepository(context)
}
