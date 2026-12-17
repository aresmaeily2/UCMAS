package ir.abacus.kids.domain.studio

import ir.abacus.kids.domain.abacus.AbacusEngine
import ir.abacus.kids.domain.abacus.AbacusState
import ir.abacus.kids.domain.abacus.StrategyType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AbacusStudioTest {

    @Test
    fun `every frame is a canonical valid state and the last frame equals the engine answer`() {
        var scripts = 0
        for (s in 0L..99L) for (o in 1L..99L) for (add in listOf(true, false)) {
            val expected = if (add) s + o else s - o
            if (expected < 0) continue
            val script = AbacusStudioScript.build(s, o, add)
            scripts++
            assertEquals(s, script.frames.first().value)
            assertEquals(expected, script.frames.last().value)
            for (f in script.frames) {
                // نمایش همان وضعیت موتور است: عدد قاب ↔ وضعیت مهره‌ها
                assertEquals(AbacusState.fromNumber(f.value), f.state)
                assertTrue(f.state.rods.all { it.activeEarthCount in 0..4 })
            }
        }
        assertTrue(scripts > 14_000)
    }

    @Test
    fun `frames follow AbacusEngine steps one to one`() {
        val script = AbacusStudioScript.build(8, 5, true)
        val steps = AbacusEngine.explainOperationSteps(AbacusState.fromNumber(8), 5, true)
        assertEquals(steps.size + 1, script.frames.size)
        steps.forEachIndexed { i, st ->
            val f = script.frames[i + 1]
            assertEquals(st.rodIndex, f.changedRod)
            assertEquals(st.strategyType, f.strategy)
            assertEquals(st.explanationFa, f.explanationFa)
        }
        assertTrue(script.frames.any { it.strategy == StrategyType.COMPLEMENT_OF_TEN })
        assertEquals(13L, script.frames.last().value)
    }

    @Test
    fun `subtraction with borrow and five complement`() {
        assertEquals(7L, AbacusStudioScript.build(11, 4, false).frames.last().value)
        val five = AbacusStudioScript.build(7, 3, false)
        assertEquals(4L, five.frames.last().value)
        assertTrue(five.frames.any { it.strategy == StrategyType.COMPLEMENT_OF_FIVE })
    }

    @Test
    fun `out of range operations are rejected, never shown`() {
        assertTrue(runCatching { AbacusStudioScript.build(3, 5, false) }.isFailure)
        assertTrue(runCatching { AbacusStudioScript.build(999_999_999, 1, true) }.isFailure)
        assertTrue(runCatching { AbacusStudioScript.build(3, 0, true) }.isFailure)
    }

    @Test
    fun `player next previous play pause replay reset`() {
        val p = AbacusStudioPlayer(AbacusStudioScript.build(12, 9, true))
        assertEquals(0, p.position)
        assertNull(p.previous)
        assertFalse(p.previousStep())
        p.play()
        assertTrue(p.playing)
        while (p.next()) { /* پخش تا انتها */ }
        assertTrue(p.isAtEnd)
        assertFalse("در انتها پخش خودکار متوقف می‌شود", p.playing)
        assertEquals(21L, p.current.value)
        assertEquals(p.script.frames[p.position - 1], p.previous)
        assertTrue(p.previousStep())
        assertFalse(p.isAtEnd)
        p.pause()
        assertFalse(p.playing)
        p.replay()
        assertEquals(0, p.position)
        assertTrue(p.playing)
        p.next()
        p.reset()
        assertEquals(0, p.position)
        assertFalse(p.playing)
        // play در انتها از اول شروع می‌کند
        while (p.next()) { }
        p.play()
        assertEquals(0, p.position)
    }

    @Test
    fun `accessibility description states value and step`() {
        val p = AbacusStudioPlayer(AbacusStudioScript.build(3, 4, true))
        assertTrue(p.accessibilityDescriptionFa().contains("۳"))
        assertTrue(p.accessibilityDescriptionFa().contains("وضعیت شروع"))
        p.next()
        assertTrue(p.accessibilityDescriptionFa().contains("گام ۱"))
    }
}
