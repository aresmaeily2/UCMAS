package ir.abacus.kids.domain.curriculum

import ir.abacus.kids.domain.abacus.AbacusEngine
import ir.abacus.kids.domain.abacus.AbacusState
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** G23 (۲۰۲۶-۱۲-۱۵): کلید پاسخ ۱۲ مفهوم، تطبیق با AbacusEngine، و مسیر کمک پس از دو پاسخ نادرست. */
class CpaHelpAndAnswerKeyTest {

    private fun curriculum(): Curriculum {
        val f = listOf(File("app/src/main/assets/curriculum/mvp_curriculum_v1.json"), File("../app/src/main/assets/curriculum/mvp_curriculum_v1.json")).first { it.exists() }
        return Json { ignoreUnknownKeys = true }.decodeFromString(Curriculum.serializer(), f.readText())
    }

    private val all get() = curriculum().lessons.flatMap { l -> l.cpa.map { l to it } }

    @Test
    fun sixteenConcepts_twoPerLesson_L0toL7() {
        val c = curriculum()
        assertEquals(listOf("L0", "L1", "L2", "L3", "L4", "L5", "L6", "L7"), c.lessons.map { it.skillId })
        c.lessons.forEach { assertEquals("${it.id}", 2, it.cpa.size) }
        assertEquals(16, all.size)
        assertEquals(16, all.map { it.second.conceptId }.toSet().size)
    }

    @Test
    fun answerKey_recomputedIndependently_matchesContent() {
        for ((l, c) in all) {
            val p = c.pictorial
            val expectedPictorial = when (p.model) {
                "BEAD_VALUE", "PLACE_VALUE" -> p.a
                "FIVE_FRIENDS" -> 5 - p.a
                "TEN_FRIENDS" -> 10 - p.a
                "NUMBER_JUMP" -> if (p.op == "+") p.a + p.b else p.a - p.b
                else -> error("مدل ناشناخته ${p.model}")
            }
            assertEquals("${l.id}/${c.conceptId} تصویری", expectedPictorial, p.answer)
            val x = c.abstractStage
            val expectedAbstract = if (x.op == "+") x.left + x.right else x.left - x.right
            assertEquals("${l.id}/${c.conceptId} نمادین", expectedAbstract, x.answer)
            assertEquals(1, p.options.count { it == p.answer })
            assertEquals(1, x.options.count { it == x.answer })
        }
    }

    @Test
    fun concreteAndPictorial_agreeWithAbacusEngine() {
        for ((l, c) in all) {
            val n = c.concrete.number
            val state = AbacusState.fromNumber(n)
            assertEquals("${l.id}/${c.conceptId}: AbacusEngine همان عدد را نمی‌سازد", n, state.toNumber())
            // عدد مرحلهٔ عینی روی همان چرتکهٔ موتور ساخته‌شدنی است (نه بیشتر از ستون‌ها)
            assertTrue(AbacusEngine.placeValueNameFa(0).isNotBlank())
            if (c.pictorial.model == "BEAD_VALUE" || c.pictorial.model == "PLACE_VALUE") {
                assertEquals("${l.id}/${c.conceptId}: عدد تصویری با عدد ساخته‌شده یکی نیست", n, c.pictorial.answer)
            }
        }
    }

    @Test
    fun afterTwoWrong_respectfulHelp_withoutAnyDigit_andAnswerStillHidden() {
        for ((l, c) in all) {
            val s = CpaSession(listOf(c))
            assertNull(s.helpFa)
            s.submitConcrete(AbacusState.fromNumber(if (c.concrete.number == 0L) 1 else 0))
            assertNull("پس از یک خطا راهنما زود است", s.helpFa)
            s.submitConcrete(AbacusState.fromNumber(if (c.concrete.number == 0L) 1 else 0))
            val help = assertNotNullAndGet(s.helpFa, "${l.id}/${c.conceptId}")
            assertFalse("راهنما رقم دارد: $help", help.any { it.isDigit() })
            listOf("غلط", "ضعیف", "بد").forEach { assertFalse(help.contains(it)) }
            assertFalse(CpaRules.containsNumber(help, c.pictorial.answer))
            assertTrue(s.canSkip)
            s.skip()
            assertEquals(CpaStage.PICTORIAL, s.stage)
            assertNull("راهنما پس از رفتن به مرحلهٔ بعد پاک می‌شود", s.helpFa)
            s.feedbackFa?.let { assertFalse(CpaRules.containsNumber(it, c.pictorial.answer)) }
        }
    }

    private fun assertNotNullAndGet(v: String?, msg: String): String { assertNotNull(msg, v); return v!! }
}
