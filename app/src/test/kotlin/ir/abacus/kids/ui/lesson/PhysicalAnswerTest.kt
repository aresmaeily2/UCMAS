package ir.abacus.kids.ui.lesson

import org.junit.Assert.assertEquals
import org.junit.Test

class PhysicalAnswerTest {
    @Test
    fun appendBuildsNumberAndDropsLeadingZero() {
        var t = ""
        t = PhysicalAnswer.append(t, 0)
        t = PhysicalAnswer.append(t, 2)
        t = PhysicalAnswer.append(t, 1)
        assertEquals("21", t)
        assertEquals(21L, PhysicalAnswer.toState(t).toNumber())
    }

    @Test
    fun appendStopsAtRodCapacity() {
        var t = ""
        repeat(15) { t = PhysicalAnswer.append(t, 9) }
        assertEquals(PhysicalAnswer.MAX_DIGITS, t.length)
        assertEquals(999_999_999L, PhysicalAnswer.toState(t).toNumber())
    }

    @Test
    fun backspaceAndEmptyMeanZero() {
        assertEquals("1", PhysicalAnswer.backspace("12"))
        assertEquals("", PhysicalAnswer.backspace(""))
        assertEquals(0L, PhysicalAnswer.toState("").toNumber())
    }
}
