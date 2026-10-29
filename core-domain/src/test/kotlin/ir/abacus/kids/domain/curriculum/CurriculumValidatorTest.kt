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
        assertEquals(1, curriculum.schemaVersion)
        assertEquals("fa", curriculum.locale)
        assertEquals("1.0.0-mvp", curriculum.curriculumVersion)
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
}
