package ir.abacus.kids.domain.adaptive

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** G26 (۲۰۲۶-۱۲-۱۵) — تعیین سطح اولیهٔ کم‌اضطراب. */
class PlacementPolicyTest {

    private val anxiousWords = listOf("غلط", "اشتباه", "شکست", "رد شدی", "ضعیف", "نمره")

    @Test
    fun allCorrect_startsAtL3_neverHigher() {
        val r = PlacementPolicy.decide(listOf(true, true, true, true), 4)
        assertEquals("L3", r.startSkill)
        assertTrue(r.certain)
        assertFalse(r.grantsMastery)
    }

    @Test
    fun anyWrong_startsAtL0_withoutMastery() {
        for (wrongAt in 0 until 4) {
            val answers = List(4) { it != wrongAt }
            val r = PlacementPolicy.decide(answers, 4)
            assertEquals("L0", r.startSkill)
            assertFalse(r.grantsMastery)
        }
    }

    @Test
    fun incomplete_isUncertain_andConservative() {
        val r = PlacementPolicy.decide(listOf(true, true), 4)
        assertEquals("L0", r.startSkill)
        assertFalse(r.certain)
        assertEquals("L0", PlacementPolicy.decide(emptyList(), 0).startSkill)
    }

    @Test
    fun childMessage_isNeutral_inEveryOutcome() {
        val outcomes = listOf(
            PlacementPolicy.decide(listOf(true, true, true, true), 4),
            PlacementPolicy.decide(listOf(false, false, false, false), 4),
            PlacementPolicy.decide(listOf(true), 4),
        )
        for (o in outcomes) {
            assertEquals(outcomes[0].childMessageFa, o.childMessageFa)
            anxiousWords.forEach { assertFalse("«$it» در پیام کودک", o.childMessageFa.contains(it)) }
        }
    }
}
