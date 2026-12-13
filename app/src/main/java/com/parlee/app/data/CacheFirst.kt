package com.parlee.app.data

import kotlinx.coroutines.CancellationException

/** Leitura que o snapshot listener já mantém no cache local. */
object CacheFirst {

    /**
     * Lê do [cache] (`Source.CACHE`, responde na hora mesmo logo depois de a rede cair) e só
     * usa o [fallback] (`get()` padrão) quando o cache não tem o dado: `null` ou exceção
     * (`Source.CACHE` lança `UNAVAILABLE` para documento que nunca foi baixado).
     */
    suspend fun <T : Any> read(cache: suspend () -> T?, fallback: suspend () -> T?): T? {
        val cached = try {
            cache()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        }
        return cached ?: fallback()
    }
}
