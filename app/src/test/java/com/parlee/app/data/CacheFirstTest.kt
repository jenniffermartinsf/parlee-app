package com.parlee.app.data

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class CacheFirstTest {

    @Test fun cachedValue_doesNotGoToTheNetwork() = runTest {
        // Logo depois de a rede cair, o get() padrão espera o SDK perceber; o cache responde na hora.
        var askedNetwork = false
        val value = CacheFirst.read(cache = { "do cache" }, fallback = { askedNetwork = true; "da rede" })
        assertEquals("do cache", value)
        assertFalse(askedNetwork)
    }

    @Test fun notInCache_fallsBack() = runTest {
        // Source.CACHE sem o documento lança UNAVAILABLE; documento ausente no cache vira null.
        assertEquals("da rede", CacheFirst.read<String>(cache = { throw IllegalStateException("sem cache") }, fallback = { "da rede" }))
        assertEquals("da rede", CacheFirst.read<String>(cache = { null }, fallback = { "da rede" }))
    }
}
