package ir.abacus.kids.domain.exercises

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * آزمون‌های بانک تمرین (P0-R2 بخش D): حجم، تنوع، قطعیت تولید و صحت کلید پاسخ‌ها
 * با موتور چرتکه — هیچ ادعایی بدون آزمون ماشین‌پذیر نیست.
 */
class ExerciseBankGeneratorTest {

    @Test
    fun `every skill has a bank of at least 50 and at most 100 exercises`() {
        for (spec in ExerciseBankGenerator.SPECS) {
            val bank = ExerciseBankGenerator.generateForSkill(spec.skillId)
            assertTrue(
                "بانک ${spec.skillId} کمتر از ۵۰ تمرین دارد: ${bank.size}",
                bank.size >= 50,
            )
            assertTrue(
                "بانک ${spec.skillId} بیش از ۱۰۰ تمرین دارد: ${bank.size}",
                bank.size <= 100,
            )
            assertEquals(bank.size, spec.total)
        }
    }

    @Test
    fun `generation is deterministic across runs`() {
        for (skill in listOf("L0", "L1", "L2", "L3", "L4", "L5", "L6", "L7")) {
            val first = ExerciseBankGenerator.generateForSkill(skill)
            val second = ExerciseBankGenerator.generateForSkill(skill)
            assertEquals("بانک $skill باید قطعی باشد", first, second)
        }
    }

    @Test
    fun `every generated exercise passes engine validation`() {
        val full = ExerciseBankGenerator.fullBank()
        val total = full.values.sumOf { it.size }
        val invalid = full.values.flatten().filterNot { ExerciseBankGenerator.isValidForEngine(it) }
        assertTrue(
            "${invalid.size} تمرین از $total کلید پاسخ نامعتبر دارد: ${invalid.take(3).map { it.id }}",
            invalid.isEmpty(),
        )
    }

    @Test
    fun `format coverage matches spec exactly`() {
        for (spec in ExerciseBankGenerator.SPECS) {
            val bank = ExerciseBankGenerator.generateForSkill(spec.skillId)
            for ((format, count) in spec.targets) {
                val actual = bank.count { it.format == format }
                assertEquals("مهارت ${spec.skillId} فرمت $format", count, actual)
            }
        }
    }

    @Test
    fun `prompts are not one repeated template - variety within each format`() {
        val full = ExerciseBankGenerator.fullBank()
        for ((skill, bank) in full) {
            val byFormat = bank.groupBy { it.format }
            for ((format, items) in byFormat) {
                val distinctPrompts = items.map { it.promptFa }.distinct().size
                if (items.size >= 10) {
                    assertTrue(
                        "$skill/$format فقط $distinctPrompts پرامپت یکتا از ${items.size} دارد — تنوع کافی نیست",
                        distinctPrompts >= 2,
                    )
                }
            }
        }
    }

    @Test
    fun `difficulty is bounded 1 to 5 and guided flag exists`() {
        val full = ExerciseBankGenerator.fullBank().values.flatten()
        assertTrue(full.all { it.difficulty in 1..5 })
        assertTrue(full.any { it.guided })
        assertTrue(full.any { !it.guided })
    }

    @Test
    fun `L3 bank only contains complement-of-five or contrast direct additions`() {
        val bank = ExerciseBankGenerator.generateForSkill("L3")
        for (e in bank) {
            when (e.format) {
                ExerciseFormat.BEAD_MOVE -> {
                    assertTrue(e.requiresComplement)
                    assertTrue("L3 حرکت مکمل باید یکانی باشد: ${e.id}", e.startNumber < 10 && e.expectedNumber <= 9)
                }
                ExerciseFormat.DIRECT_OP -> assertTrue(
                    "تمرین مقایسه‌ای L3 نباید مکمل داشته باشد: ${e.id}",
                    !e.requiresComplement,
                )
                else -> Unit
            }
        }
    }

    @Test
    fun `L4 carry additions never produce negative or out of range results`() {
        val bank = ExerciseBankGenerator.generateForSkill("L4")
        for (e in bank) {
            assertTrue(e.expectedNumber in 0..999L)
            assertTrue(e.startNumber >= 0)
        }
    }

    @Test
    fun `L5 subtraction never goes negative`() {
        val bank = ExerciseBankGenerator.generateForSkill("L5")
        for (e in bank) {
            assertTrue("نتیجه منفی در ${e.id}", e.expectedNumber >= 0)
            if (e.operationSymbol == "-" && e.format != ExerciseFormat.CHAIN_OP) {
                // قرارداد تفریق مستقیم: کلید = شروع منهای عملوند
                // (زنجیره‌ها کلیدشان نتیجهٔ آخر است؛ واریانت‌های معکوس شنیداری با «+»اند)
                assertEquals(
                    "کلید تفریق ${e.id}",
                    e.expectedNumber,
                    e.startNumber - e.operand,
                )
            }
        }
    }

    @Test
    fun `chain exercises have consistent steps and final result`() {
        val full = ExerciseBankGenerator.fullBank().values.flatten()
        val chains = full.filter { it.format == ExerciseFormat.CHAIN_OP }
        assertTrue("زنجیره‌ها باید وجود داشته باشند", chains.isNotEmpty())
        for (e in chains) {
            assertTrue(e.chainSteps.size >= 2)
            assertEquals("گام اول از start شروع می‌شود", e.startNumber, e.chainSteps.first().startNumber)
            assertEquals("نتیجه نهایی زنجیره = پاسخ کلید", e.chainSteps.last().resultNumber, e.expectedNumber)
            // پیوستگی زنجیره: نتیجه هر گام شروع گام بعد
            for (i in 1 until e.chainSteps.size) {
                assertEquals(
                    "پیوستگی گام ${i} در ${e.id}",
                    e.chainSteps[i - 1].resultNumber,
                    e.chainSteps[i].startNumber,
                )
            }
        }
    }

    @Test
    fun `detect exercises encode boolean answer as expected 0 or 1 with explanation`() {
        val full = ExerciseBankGenerator.fullBank().values.flatten()
        val detects = full.filter { it.format == ExerciseFormat.ERROR_DETECT }
        assertTrue(detects.isNotEmpty())
        for (e in detects) {
            assertTrue("پاسخ DETECT باید 0/1 باشد: ${e.id} = ${e.expectedNumber}", e.expectedNumber in 0..1L)
            assertTrue("توضیح آموزشی خالی است: ${e.id}", e.explanationFa.isNotBlank())
        }
        // هر دو حالت درست/نادرست باید در کل بانک دیده شود
        assertTrue(detects.any { it.expectedNumber == 1L })
        assertTrue(detects.any { it.expectedNumber == 0L })
    }

    @Test
    fun `listening exercises carry a spoken form`() {
        val full = ExerciseBankGenerator.fullBank().values.flatten()
        val listenings = full.filter { it.format == ExerciseFormat.LISTENING }
        assertTrue(listenings.isNotEmpty())
        assertTrue(listenings.all { !it.voiceFa.isNullOrBlank() })
    }

    @Test
    fun `visualize exercises carry a display window`() {
        val full = ExerciseBankGenerator.fullBank().values.flatten()
        val visualizes = full.filter { it.format == ExerciseFormat.VISUALIZE }
        assertTrue(visualizes.isNotEmpty())
        assertTrue(visualizes.all { it.visualizeDisplayMs in 1000..6000 })
    }
}
