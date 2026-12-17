package ir.abacus.kids.domain.curriculum

import ir.abacus.kids.domain.abacus.AbacusState
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class CpaTest {
    private val json = Json { ignoreUnknownKeys = true }
    private fun curriculum(): Curriculum {
        val f = listOf(File("app/src/main/assets/curriculum/mvp_curriculum_v1.json"), File("../app/src/main/assets/curriculum/mvp_curriculum_v1.json")).first { it.exists() }
        return json.decodeFromString(Curriculum.serializer(), f.readText())
    }

    private fun concept(pictorialAnswer: Long = 7, abstractAnswer: Long = 7, pq: String = "چند است؟", xq: String = "چند است؟") = CpaConcept(
        conceptId = "t", titleFa = "آزمون",
        concrete = CpaConcrete("عدد ۷ را بساز.", 7),
        pictorial = CpaPictorial("BEAD_VALUE", 7, questionFa = pq, options = listOf(2, 7, 6), answer = pictorialAnswer),
        abstractStage = CpaAbstract(5, "+", 2, xq, listOf(3, 7, 8), abstractAnswer),
    )

    @Test
    fun `every lesson L0 to L5 has CPA concepts that validate`() {
        val c = curriculum()
        assertEquals(2, c.schemaVersion)
        for (l in c.lessons) {
            assertTrue("درس ${l.id} مفهوم سه‌مرحله‌ای ندارد", l.cpa.isNotEmpty())
            val errors = mutableListOf<String>()
            l.cpa.forEach { CpaRules.validate(l.id, it, errors) }
            assertTrue(errors.joinToString("\n"), errors.isEmpty())
        }
        assertEquals(setOf("BEAD_VALUE", "PLACE_VALUE", "FIVE_FRIENDS", "TEN_FRIENDS", "NUMBER_JUMP"),
            c.lessons.flatMap { l -> l.cpa.map { it.pictorial.model } }.toSet())
    }

    @Test
    fun `validator rejects wrong keys and answer leaks`() {
        fun errs(c: CpaConcept) = mutableListOf<String>().also { CpaRules.validate("x", c, it) }
        assertTrue(errs(concept()).isEmpty())
        assertFalse(errs(concept(pictorialAnswer = 6)).isEmpty())
        assertFalse(errs(concept(abstractAnswer = 8)).isEmpty())
        assertFalse("پرسش تصویری نباید جواب را بگوید", errs(concept(pq = "این ۷ است؟")).isEmpty())
        assertFalse("پرسش نمادین نباید جواب را بگوید", errs(concept(xq = "جواب 7 است")).isEmpty())
        assertFalse(errs(concept().copy(pictorial = concept().pictorial.copy(model = "PIE"))).isEmpty())
        assertFalse(errs(concept().copy(pictorial = concept().pictorial.copy(options = listOf(7, 7)))).isEmpty())
        assertFalse(errs(concept().copy(concrete = CpaConcrete("x", 1_000_000_000))).isEmpty())
    }

    @Test
    fun `models compute their own answers`() {
        assertEquals(4L, CpaRules.pictorialAnswer(CpaPictorial("FIVE_FRIENDS", 1, questionFa = "", options = listOf(), answer = 0)))
        assertEquals(2L, CpaRules.pictorialAnswer(CpaPictorial("TEN_FRIENDS", 8, questionFa = "", options = listOf(), answer = 0)))
        assertEquals(7L, CpaRules.pictorialAnswer(CpaPictorial("NUMBER_JUMP", 11, 4, "-", "", listOf(), 0)))
        assertEquals(null, CpaRules.pictorialAnswer(CpaPictorial("FIVE_FRIENDS", 5, questionFa = "", options = listOf(), answer = 0)))
        assertEquals("۵ + ۲ = ؟", CpaRules.equationFa(CpaAbstract(5, "+", 2, "", listOf(), 7)))
        assertFalse(CpaRules.equationFa(CpaAbstract(11, "-", 4, "", listOf(), 7)).contains("۷"))
    }

    @Test
    fun `session walks concrete then pictorial then abstract for every concept`() {
        for (l in curriculum().lessons) {
            val s = CpaSession(l.cpa)
            for ((i, c) in l.cpa.withIndex()) {
                assertEquals(i, s.conceptIndex)
                assertEquals(CpaStage.CONCRETE, s.stage)
                assertFalse(s.submitConcrete(AbacusState.fromNumber((c.concrete.number + 1) % 10)))
                assertEquals(CpaStage.CONCRETE, s.stage)
                assertTrue(s.submitConcrete(AbacusState.fromNumber(c.concrete.number)))
                assertEquals(CpaStage.PICTORIAL, s.stage)
                val wrong = c.pictorial.options.first { it != c.pictorial.answer }
                assertFalse(s.submitOption(wrong))
                assertFalse("بازخورد نادرست جواب را نمی‌گوید", CpaRules.containsNumber(s.feedbackFa!!, c.pictorial.answer))
                assertTrue(s.submitOption(c.pictorial.answer))
                assertEquals(CpaStage.ABSTRACT, s.stage)
                assertTrue(s.submitOption(c.abstractStage.answer))
            }
            assertTrue(s.isDone)
        }
    }

    @Test
    fun `child can move on after two wrong tries without seeing the answer`() {
        val s = CpaSession(listOf(concept()))
        s.submitConcrete(AbacusState.fromNumber(7))
        assertFalse(s.canSkip)
        assertFalse(s.skip())
        s.submitOption(2); s.submitOption(6)
        assertTrue(s.canSkip)
        assertFalse(CpaRules.containsNumber(s.feedbackFa!!, 7))
        assertTrue(s.skip())
        assertEquals(CpaStage.ABSTRACT, s.stage)
        assertFalse(s.canSkip)
    }

    @Test
    fun `empty concept list is immediately done`() {
        assertTrue(CpaSession(emptyList()).isDone)
    }
}
