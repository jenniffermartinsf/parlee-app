package com.parlee.app.data

import com.parlee.app.data.house.InviteCode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class InviteCodeTest {

    private val format = Regex("^PRL-[ABCDEFGHJKLMNPQRSTUVWXYZ23456789]{4}$")

    @Test fun generate_hasPrefixAndUnambiguousChars() {
        val code = InviteCode.generate(Random(42))
        assertTrue(code, format.matches(code))
    }

    @Test fun generate_alwaysMatchesFormat() {
        val random = Random(7)
        repeat(500) {
            val code = InviteCode.generate(random)
            assertTrue(code, format.matches(code))
        }
    }

    @Test fun generate_isNormalizedAlready() {
        val code = InviteCode.generate(Random(1))
        assertEquals(code, InviteCode.normalize(code))
    }

    @Test fun normalize_acceptsLowercaseSpacesAndMissingPrefix() {
        assertEquals("PRL-4K7Q", InviteCode.normalize(" prl-4k7q "))
        assertEquals("PRL-4K7Q", InviteCode.normalize("4k7q"))
        assertEquals("PRL-4K7Q", InviteCode.normalize("PRL 4K7Q"))
        assertEquals("PRL-4K7Q", InviteCode.normalize("prl4k7q"))
        assertEquals("PRL-4K7Q", InviteCode.normalize("4K 7Q"))
        // Corpo que começa com "PRL" não pode perder as letras.
        assertEquals("PRL-PRLA", InviteCode.normalize("prla"))
        assertEquals("PRL-PRLA", InviteCode.normalize("PRL-PRLA"))
    }

    @Test fun normalize_rejectsInvalid() {
        assertNull(InviteCode.normalize("PRL-4K7"))
        assertNull(InviteCode.normalize("PRL-0O1I"))
        assertNull(InviteCode.normalize(""))
        assertNull(InviteCode.normalize("   "))
        assertNull(InviteCode.normalize("PRL-4K7QX"))
        assertNull(InviteCode.normalize("ABC-4K7Q"))
    }
}
