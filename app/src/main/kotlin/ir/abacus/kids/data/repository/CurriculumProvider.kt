package ir.abacus.kids.data.repository

import android.content.Context
import ir.abacus.kids.domain.curriculum.Curriculum
import ir.abacus.kids.domain.curriculum.CurriculumValidator
import ir.abacus.kids.domain.curriculum.Lesson
import kotlinx.serialization.json.Json

/**
 * بارگذارنده محتوای آموزشی نسخه‌بندی‌شده از assets (CUR-02 / OFF-01).
 * فایل واحد منبع: app/src/main/assets/curriculum/mvp_curriculum_v1.json
 * (در تست JVM از همان مسیر پروژه اعتبارسنجی می‌شود.)
 */
class CurriculumProvider(
    private val context: Context,
    private val json: Json,
) {

    @Volatile
    private var cached: Curriculum? = null

    fun load(): Curriculum {
        cached?.let { return it }
        val text = context.assets.open(ASSET_PATH).bufferedReader().use { it.readText() }
        val curriculum = json.decodeFromString(Curriculum.serializer(), text)
        val result = CurriculumValidator.validate(curriculum)
        check(result.isValid) {
            "محتوای آموزشی نامعتبر است:\n" + result.errors.joinToString("\n") { "- $it" }
        }
        cached = curriculum
        return curriculum
    }

    fun lessonForSkill(skillId: String): Lesson? = load().lessons.firstOrNull { it.skillId == skillId }

    companion object {
        const val ASSET_PATH = "curriculum/mvp_curriculum_v1.json"
    }
}
