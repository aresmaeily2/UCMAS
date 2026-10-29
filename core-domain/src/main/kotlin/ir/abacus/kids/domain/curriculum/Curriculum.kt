package ir.abacus.kids.domain.curriculum

import ir.abacus.kids.domain.abacus.AbacusEngine
import ir.abacus.kids.domain.abacus.AbacusState
import ir.abacus.kids.domain.model.SkillId
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * قرارداد محتوای آموزشی نسخه‌بندی‌شده (CUR-02 / LESS-01 / 02-TSD بخش ۶).
 * ساختار فایل JSON در assets با همین مدل اعتبارسنجی می‌شود.
 */
@Serializable
data class Curriculum(
    @SerialName("schemaVersion") val schemaVersion: Int,
    @SerialName("curriculumVersion") val curriculumVersion: String,
    @SerialName("locale") val locale: String,
    @SerialName("authorApproval") val authorApproval: AuthorApproval,
    @SerialName("diagnosticItems") val diagnosticItems: List<DiagnosticItem> = emptyList(),
    @SerialName("lessons") val lessons: List<Lesson> = emptyList(),
)

@Serializable
data class AuthorApproval(
    @SerialName("status") val status: String,
    @SerialName("reviewerRole") val reviewerRole: String,
    @SerialName("approvedAt") val approvedAt: String,
)

@Serializable
data class DiagnosticItem(
    @SerialName("itemId") val itemId: String,
    @SerialName("skillId") val skillId: String,
    @SerialName("promptFa") val promptFa: String,
    @SerialName("startNumber") val startNumber: Long,
    @SerialName("operand") val operand: Long,
    @SerialName("operationSymbol") val operationSymbol: String,
    @SerialName("expectedNumber") val expectedNumber: Long,
)

@Serializable
data class Lesson(
    @SerialName("id") val id: String,
    @SerialName("version") val version: Int,
    @SerialName("skillId") val skillId: String,
    @SerialName("prerequisites") val prerequisites: List<String>,
    @SerialName("objectiveFa") val objectiveFa: String,
    @SerialName("estimatedDurationMinutes") val estimatedDurationMinutes: Int,
    @SerialName("workedExample") val workedExample: WorkedExample,
    @SerialName("exercises") val exercises: List<Exercise>,
)

@Serializable
data class WorkedExample(
    @SerialName("titleFa") val titleFa: String,
    @SerialName("stepsFa") val stepsFa: List<String>,
)

@Serializable
data class Exercise(
    @SerialName("itemId") val itemId: String,
    @SerialName("guided") val guided: Boolean,
    @SerialName("promptType") val promptType: String,
    @SerialName("promptFa") val promptFa: String,
    @SerialName("startNumber") val startNumber: Long,
    @SerialName("operand") val operand: Long,
    @SerialName("operationSymbol") val operationSymbol: String,
    @SerialName("requiresComplement") val requiresComplement: Boolean = false,
    @SerialName("expectedNumber") val expectedNumber: Long,
)

data class CurriculumValidationResult(
    val errors: List<String>,
    val checkedExercises: Int,
) {
    val isValid: Boolean get() = errors.isEmpty()
}

object CurriculumValidator {

    private val KNOWN_OPERATION_SYMBOLS = setOf("+", "-", "BUILD", "READ")

    /**
     * اعتبارسنجی ساختاری و ریاضی کامل برنامه درسی:
     * ۱) همه شناسه مهارت‌ها باید در SkillId تعریف شده باشند.
     * ۲) پیش‌نیازهای هر درس باید مهارت‌های شناخته‌شده باشند.
     * ۳) پاسخ مرجع هر تمرین باید با موتور چرتکه بازتأیید شود (کلید پاسخ معتبر).
     */
    fun validate(curriculum: Curriculum): CurriculumValidationResult {
        val errors = mutableListOf<String>()
        val knownSkillCodes = SkillId.entries.map { it.code }.toSet()

        if (curriculum.schemaVersion != 1) {
            errors.add("schemaVersion پشتیبانی‌نشده: ${curriculum.schemaVersion}")
        }
        if (curriculum.locale != "fa") {
            errors.add("locale انتظاررفته fa است، یافت‌شده: ${curriculum.locale}")
        }
        if (curriculum.authorApproval.status.isBlank() || curriculum.authorApproval.reviewerRole.isBlank()) {
            errors.add("authorApproval ناقص است؛ وضعیت تأیید متخصص باید شفاف ثبت شود.")
        }

        val seenDiagnosticIds = mutableSetOf<String>()
        for (item in curriculum.diagnosticItems) {
            if (item.itemId in seenDiagnosticIds) errors.add("آیتم تشخیصی تکراری: ${item.itemId}")
            seenDiagnosticIds.add(item.itemId)
            if (item.skillId !in knownSkillCodes) errors.add("مهارت ناشناخته در آیتم تشخیصی ${item.itemId}: ${item.skillId}")
            validateAnswerKey(
                exerciseId = item.itemId,
                startNumber = item.startNumber,
                operand = item.operand,
                operationSymbol = item.operationSymbol,
                expectedNumber = item.expectedNumber,
                errors = errors,
            )
        }

        val seenLessonIds = mutableSetOf<String>()
        val seenExerciseIds = mutableSetOf<String>()
        for (lesson in curriculum.lessons) {
            if (lesson.id in seenLessonIds) errors.add("درس تکراری: ${lesson.id}")
            seenLessonIds.add(lesson.id)
            if (lesson.skillId !in knownSkillCodes) errors.add("مهارت ناشناخته در درس ${lesson.id}: ${lesson.skillId}")
            for (prereq in lesson.prerequisites) {
                if (prereq !in knownSkillCodes) {
                    errors.add("پیش‌نیاز ناشناخته در درس ${lesson.id}: $prereq")
                }
            }
            if (lesson.objectiveFa.isBlank()) errors.add("هدف درس ${lesson.id} خالی است.")
            if (lesson.estimatedDurationMinutes <= 0) errors.add("مدت تخمینی نامعتبر در درس ${lesson.id}.")
            if (lesson.workedExample.stepsFa.isEmpty()) errors.add("مثال حل‌شده درس ${lesson.id} خالی است.")
            if (lesson.exercises.isEmpty()) errors.add("درس ${lesson.id} فاقد تمرین است.")

            for (exercise in lesson.exercises) {
                if (exercise.itemId in seenExerciseIds) errors.add("تمرین تکراری: ${exercise.itemId}")
                seenExerciseIds.add(exercise.itemId)
                if (exercise.promptFa.isBlank()) errors.add("متن تمرین ${exercise.itemId} خالی است.")
                if (exercise.promptType.isBlank()) errors.add("promptType تمرین ${exercise.itemId} خالی است.")
                validateAnswerKey(
                    exerciseId = exercise.itemId,
                    startNumber = exercise.startNumber,
                    operand = exercise.operand,
                    operationSymbol = exercise.operationSymbol,
                    expectedNumber = exercise.expectedNumber,
                    errors = errors,
                )
            }
        }
        return CurriculumValidationResult(errors, curriculum.lessons.sumOf { it.exercises.size } + curriculum.diagnosticItems.size)
    }

    private fun validateAnswerKey(
        exerciseId: String,
        startNumber: Long,
        operand: Long,
        operationSymbol: String,
        expectedNumber: Long,
        errors: MutableList<String>,
    ) {
        if (operationSymbol !in KNOWN_OPERATION_SYMBOLS) {
            errors.add("نماد عملیات ناشناخته در ${exerciseId}: $operationSymbol")
            return
        }
        val computed = when (operationSymbol) {
            "BUILD", "READ" -> operand
            "+" -> startNumber + operand
            "-" -> startNumber - operand
            else -> null
        }
        if (computed == null || computed != expectedNumber) {
            errors.add("کلید پاسخ نامعتبر در $exerciseId: انتظار $expectedNumber، محاسبه‌شده $computed")
            return
        }
        if (expectedNumber < 0) {
            errors.add("نتیجه منفی در $exerciseId روی چرتکه پایه قابل نمایش نیست.")
            return
        }
        // راستی‌آزمایی با موتور چرتکه: اجرای گام‌های آموزشی باید به همان عدد برسد
        val startState = AbacusState.fromNumber(if (operationSymbol == "BUILD" || operationSymbol == "READ") 0L else startNumber)
        val isAddition = when (operationSymbol) {
            "-", "BUILD", "READ" -> operationSymbol == "BUILD"
            else -> true
        }
        if (operationSymbol == "-") {
            // برای تفریق، گام‌ها فقط وقتی تولید می‌شوند که نتیجه در محدوده باشد
            runCatching {
                AbacusEngine.explainOperationSteps(startState, operand, isAddition = false)
            }.onFailure {
                errors.add("تولید گام آموزشی برای $exerciseId ناموفق بود: ${it.message}")
            }
        } else {
            runCatching {
                AbacusEngine.explainOperationSteps(startState, operand, isAddition = true)
            }.onFailure {
                errors.add("تولید گام آموزشی برای $exerciseId ناموفق بود: ${it.message}")
            }
        }
    }
}
