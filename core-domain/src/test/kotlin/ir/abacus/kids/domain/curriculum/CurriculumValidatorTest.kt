package ir.abacus.kids.domain.curriculum

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * اعتبارسنجی خودکار محتوای آموزشی واقعی اپ (QA-01 / بخش ۴ دستور کارفرما):
 * ساختار JSON، شناسه‌های معتبر و صحت کلید پاسخ همه تمرین‌ها با موتور چرتکه راستی‌آزمایی می‌شود.
 * فایل واحد منبع: app/src/main/assets/curriculum/mvp_curriculum_v1.json
 */
class CurriculumValidatorTest {

    private val json = Json { ignoreUnknownKeys = false }

    private fun loadCurriculum(): Curriculum {
        val file = File("app/src/main/assets/curriculum/mvp_curriculum_v1.json")
        assertTrue("فایل محتوای آموزشی یافت نشد: ${file.absolutePath}", file.exists())
        return json.decodeFromString(Curriculum.serializer(), file.readText())
    }

    @Test
    fun `bundled curriculum parses and passes full validation`() {
        val curriculum = loadCurriculum()
        val result = CurriculumValidator.validate(curriculum)
        assertTrue(
            "اعتبارسنجی محتوا شکست خورد:\n" + result.errors.joinToString("\n") { "- $it" },
            result.isValid,
        )
        assertEquals(2, curriculum.schemaVersion)
        assertEquals("fa", curriculum.locale)
        assertEquals("1.0.1-mvp", curriculum.curriculumVersion)
    }

    @Test
    fun `bundled curriculum covers base path L0 to L5 with diagnostics`() {
        val curriculum = loadCurriculum()
        val coveredSkills = curriculum.lessons.map { it.skillId }.toSet()
        for (skill in listOf("L0", "L1", "L2", "L3", "L4", "L5")) {
            assertTrue("درسی برای مهارت $skill وجود ندارد", skill in coveredSkills)
        }
        assertEquals(3, curriculum.diagnosticItems.size)
        assertTrue(curriculum.lessons.sumOf { it.exercises.size } >= 25)
    }

    @Test
    fun `every lesson id matches its version and skill prerequisites exist`() {
        val curriculum = loadCurriculum()
        val skillCodes = curriculum.lessons.map { it.skillId }.toSet()
        for (lesson in curriculum.lessons) {
            assertEquals("شناسه درس باید با نسخه هم‌خوان باشد", "lesson_${lesson.skillId.lowercase()}_v${lesson.version}", lesson.id)
            for (prereq in lesson.prerequisites) {
                assertTrue("پیش‌نیاز $prereq در مسیر تعریف نشده", prereq in skillCodes || prereq == "L0")
            }
        }
    }

    @Test
    fun `validator rejects tampered answer key`() {
        val curriculum = loadCurriculum()
        val tampered = curriculum.copy(
            lessons = curriculum.lessons.map { lesson ->
                if (lesson.id == "lesson_l3_v1") {
                    lesson.copy(
                        exercises = lesson.exercises.map { ex ->
                            if (ex.itemId == "ex_l3_1") ex.copy(expectedNumber = 99) else ex
                        },
                    )
                } else {
                    lesson
                }
            },
        )
        val result = CurriculumValidator.validate(tampered)
        assertTrue(result.errors.any { it.contains("ex_l3_1") && it.contains("کلید پاسخ نامعتبر") })
    }

    @Test
    fun `validator rejects unknown skill and duplicate lesson`() {
        val curriculum = loadCurriculum()
        val broken = curriculum.copy(
            lessons = curriculum.lessons + curriculum.lessons.first().copy(
                id = "lesson_l0_v1",
                skillId = "L99",
            ),
        )
        val result = CurriculumValidator.validate(broken)
        assertTrue(result.errors.any { it.contains("مهارت ناشناخته") })
        assertTrue(result.errors.any { it.contains("درس تکراری") })
    }

    @Test
    fun `phase 5 - every lesson and exercise passes structural review individually`() {
        // بند ۵ فاز ۵: بازبینی «هر درس و هر تمرین» به‌صورت شماره‌گذاری‌شده با پیام مشخص
        val curriculum = loadCurriculum()
        val itemIds = mutableSetOf<String>()
        // نمادهای عملیات معتبر مطابق قرارداد اعتبارسنج (CurriculumValidator.KNOWN_OPERATION_SYMBOLS)
        val knownOperationSymbols = setOf("+", "-", "BUILD", "READ")
        assertEquals("۸ درس L0..L7 (L6/L7 از ۲۰۲۶-۱۲-۱۶)", 8, curriculum.lessons.size)
        for (lesson in curriculum.lessons) {
            assertTrue("«${lesson.id}»: هدف درس فارسی خالی است", lesson.objectiveFa.isNotBlank())
            assertTrue("«${lesson.id}»: مثال حل‌شده باید حداقل یک گام داشته باشد", lesson.workedExample.stepsFa.isNotEmpty())
            assertEquals("«${lesson.id}»: MVP دقیقاً ۵ تمرین تعریف کرده", 5, lesson.exercises.size)
            assertTrue(
                "«${lesson.id}»: حداقل یک تمرین هدایت‌شده لازم است",
                lesson.exercises.any { it.guided },
            )
            assertTrue(
                "«${lesson.id}»: حداقل یک تمرین مستقل لازم است",
                lesson.exercises.any { !it.guided },
            )
            for (exercise in lesson.exercises) {
                assertTrue(
                    "شناسه تمرین تکراری: ${exercise.itemId}",
                    itemIds.add(exercise.itemId),
                )
                assertTrue(
                    "${exercise.itemId}: promptType (برچسب آموزشی) خالی است",
                    exercise.promptType.isNotBlank(),
                )
                assertTrue(
                    "${exercise.itemId}: operationSymbol ناشناخته (${exercise.operationSymbol})",
                    exercise.operationSymbol in knownOperationSymbols,
                )
                assertTrue(
                    "${exercise.itemId}: prompt فارسی خالی است",
                    exercise.promptFa.isNotBlank(),
                )
                assertTrue(
                    "${exercise.itemId}: expectedNumber=${exercise.expectedNumber} خارج از ظرفیت سوروبان ۵ستونه (۰ تا ۹۹٬۹۹۹)",
                    exercise.expectedNumber in 0L..99_999L,
                )
                assertTrue(
                    "${exercise.itemId}: startNumber خارج از ظرفیت",
                    exercise.startNumber in 0L..99_999L,
                )
            }
        }
        // کلید پاسخِ هر تمرینِ هر درس هم یک‌بار دیگر از مسیر اعتبارسنج رسمی چک می‌شود
        val result = CurriculumValidator.validate(curriculum)
        assertTrue(
            "کلید پاسخ نامعتبر:\n" + result.errors.joinToString("\n") { "- $it" },
            result.isValid,
        )
    }

    // ───────────── CONTENT-AUDIT 2026-12: تطبیق متن، مهره و موتور ─────────────

    private fun withExercise(c: Curriculum, id: String, f: (Exercise) -> Exercise) = c.copy(
        lessons = c.lessons.map { l -> l.copy(exercises = l.exercises.map { if (it.itemId == id) f(it) else it }) },
    )

    private fun withWorked(c: Curriculum, lessonId: String, f: (WorkedExample) -> WorkedExample) = c.copy(
        lessons = c.lessons.map { l -> if (l.id == lessonId) l.copy(workedExample = f(l.workedExample)) else l },
    )

    @Test
    fun `content audit - every exercise and diagnostic executes its bead state on AbacusEngine to the answer`() {
        val c = loadCurriculum()
        val all = c.lessons.flatMap { it.exercises }.map { Triple(it.itemId, it.expectedBeads, it.expectedNumber) } +
            c.diagnosticItems.map { Triple(it.itemId, it.expectedBeads, it.expectedNumber) }
        assertEquals(33, all.size)
        for ((id, beads, expected) in all) {
            assertTrue("$id: expectedBeads خالی است", beads.isNotEmpty() || expected == 0L)
            val end = CurriculumValidator.executeBeads(0L, beads)
            assertTrue("$id: اجرای مهره‌ها روی موتور ناموفق بود", end != null)
            assertEquals("$id: مقدار نهایی موتور", expected, end!!.toNumber())
        }
        for (lesson in c.lessons) {
            val w = lesson.workedExample
            val end = CurriculumValidator.executeBeads(0L, w.finalBeads)
            assertEquals("${lesson.id}: نتیجهٔ نهایی مثال حل‌شده روی موتور", w.finalNumber, end?.toNumber())
        }
    }

    @Test
    fun `content audit - L1 regression, 7 built as 5 plus 4 is rejected`() {
        val broken = withExercise(loadCurriculum(), "ex_l1_1") {
            it.copy(promptFa = "عدد ۷ را روی چرتکه بساز: مهرهٔ بالایی (۵) و ۴ مهرهٔ پایینی را فعال کن — ۵+۴=۷.")
        }
        val errors = CurriculumValidator.validate(broken).errors
        assertTrue(errors.joinToString(), errors.any { it.startsWith("ex_l1_1") && it.contains("برابری نادرست") })
        assertTrue(errors.joinToString(), errors.any { it.startsWith("ex_l1_1") && it.contains("4 مهرهٔ پایینی") })
    }

    @Test
    fun `content audit - fixed L1 prompt states 5 plus 2 and matches the engine`() {
        val ex = loadCurriculum().lessons.flatMap { it.exercises }.single { it.itemId == "ex_l1_1" }
        assertTrue(ex.promptFa.contains("۵ + ۲ = ۷"))
        assertEquals(listOf(RodSpec(0, heaven = true, earth = 2)), ex.expectedBeads)
    }

    @Test
    fun `content audit - L5 regression, final state described with one lower bead is rejected`() {
        val broken = withWorked(loadCurriculum(), "lesson_l5_v1") { w ->
            w.copy(stepsFa = w.stepsFa.dropLast(1) + "مهرهٔ بالایی را فعال کن (۵) و یک مهرهٔ پایینی دیگر (۱) — حالا یکان ۵+۲=۷ است.")
        }
        val errors = CurriculumValidator.validate(broken).errors
        assertTrue(errors.joinToString(), errors.any { it.contains("lesson_l5_v1/workedExample/lastStep") && it.contains("1 مهرهٔ پایینی") })
    }

    @Test
    fun `content audit - fixed L5 worked example explains borrow to 11 and final 5 plus 2`() {
        val w = loadCurriculum().lessons.single { it.id == "lesson_l5_v1" }.workedExample
        val text = w.stepsFa.joinToString(" ")
        assertTrue(text.contains("۱۰ + ۱ = ۱۱"))
        assertTrue(text.contains("۱۱ − ۴ = ۷"))
        assertTrue(w.stepsFa.last().contains("دو مهرهٔ پایینی فعال"))
        assertEquals(7L, w.finalNumber)
        assertEquals(listOf(RodSpec(0, heaven = true, earth = 2)), w.finalBeads)
    }

    @Test
    fun `content audit - wrong bead state, missing beads and mismatched expression are rejected`() {
        var c = withExercise(loadCurriculum(), "ex_l0_3") { it.copy(expectedBeads = listOf(RodSpec(0, heaven = true, earth = 2))) }
        assertTrue(CurriculumValidator.validate(c).errors.any { it.startsWith("ex_l0_3") && it.contains("expectedBeads") })
        c = withExercise(loadCurriculum(), "ex_l0_3") { it.copy(expectedBeads = emptyList()) }
        assertTrue(CurriculumValidator.validate(c).errors.any { it.startsWith("ex_l0_3") && it.contains("تعریف نشده") })
        c = withExercise(loadCurriculum(), "ex_l4_2") { it.copy(promptFa = "۵ + ۷ را حساب کن.") }
        assertTrue(CurriculumValidator.validate(c).errors.any { it.startsWith("ex_l4_2") && it.contains("یکی نیست") })
        c = withExercise(loadCurriculum(), "ex_l2_3") { it.copy(promptFa = "عدد ۴۲ را بساز.") }
        assertTrue(CurriculumValidator.validate(c).errors.any { it.startsWith("ex_l2_3") && it.contains("عدد هدف") })
    }

    @Test
    fun `content audit - worked example title must agree with its final number`() {
        val c = withWorked(loadCurriculum(), "lesson_l4_v1") { it.copy(titleFa = "مثال حل‌شده: جمع ۸ + ۶ با دوست بزرگ ۱۰") }
        assertTrue(CurriculumValidator.validate(c).errors.any { it.contains("lesson_l4_v1/workedExample") && it.contains("عنوان") })
    }
}
