package com.parlee.app

import android.content.Context
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.firestore
import com.parlee.app.data.AccountRepository
import com.parlee.app.data.AuthRepository
import com.parlee.app.data.ParleeRepository
import com.parlee.app.data.SettingsRepository
import com.parlee.app.data.ai.FallbackJudge
import com.parlee.app.data.ai.GEMINI_MODEL
import com.parlee.app.data.ai.GeminiJudge
import com.parlee.app.data.ai.RuleBasedJudge
import com.parlee.app.data.house.HouseRepository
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

    val auth: FirebaseAuth = Firebase.auth

    /** Cache offline vem ligado por padrão no Android: o app abre com os últimos dados sem internet. */
    val firestore: FirebaseFirestore = Firebase.firestore

    val houses = HouseRepository(firestore)

    val authRepository = AuthRepository(auth, firestore, houses)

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

    private val weatherApi = retrofit(OpenMeteoApi.BASE_URL).create(OpenMeteoApi::class.java)

    private val judge = FallbackJudge(primary = geminiJudge, fallback = RuleBasedJudge())

    /** Repositório da casa [houseId]; o ViewModel cria um novo quando a casa muda. */
    fun parleeRepository(houseId: String): ParleeRepository = ParleeRepository(
        firestore = firestore,
        houseId = houseId,
        judge = judge,
        weatherApi = weatherApi,
        weatherCity = BuildConfig.WEATHER_CITY,
        latitude = BuildConfig.WEATHER_LATITUDE.toDouble(),
        longitude = BuildConfig.WEATHER_LONGITUDE.toDouble(),
    )

    val isGeminiConfigured: Boolean = geminiJudge != null

    // Login local antigo: sai na Task 7, junto com as telas novas.
    val accounts = AccountRepository(context)

    val settings = SettingsRepository(context)
}
