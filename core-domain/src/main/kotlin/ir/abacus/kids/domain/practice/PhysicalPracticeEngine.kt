package ir.abacus.kids.domain.practice

import ir.abacus.kids.domain.abacus.AbacusState
import ir.abacus.kids.domain.adaptive.ErrorClassifier
import ir.abacus.kids.domain.exercises.ExerciseBankGenerator
import ir.abacus.kids.domain.exercises.ExerciseFormat
import ir.abacus.kids.domain.exercises.GeneratedExercise
import ir.abacus.kids.domain.model.ErrorType
import kotlin.random.Random

/**
 * موتور «تمرین با چرتکه واقعی» (Physical Abacus Practice — مأموریت P0-R2 بخش B).
 *
 * کودک روی چرتکه فیزیکی خودش حساب می‌کند و پاسخ را در اپ ثبت می‌کند:
 * سؤال بزرگ و واضح + فضای کافی کارگاه + ورودی عددی + بازخورد آموزشی + ثبت سابقه.
 *
 * معماری برای آینده (الزام مأموریت): تشخیص تصویری مهره‌ها با دوربین امروز وجود
 * ندارد اما [AnswerCaptureChannel] نقطه اتصال آینده است — هر منبع پاسخ (کی‌پد امروز،
 * دوربین فردا) فقط باید مقدار عددی را به [PhysicalPracticeEngine.checkTypedAnswer]
 * بدهد؛ هیچ منطق checkی به کانال ورودی گره نخورده است.
 */

/** چهار شیوه تمرین الزامی مأموریت */
enum class PracticeMode(val code: String, val titleFa: String, val descriptionFa: String) {
    GUIDED("GUIDED", "تمرین هدایت‌شده", "با راهنمای گام‌به‌گام؛ برای شروع و تثبیت"),
    FREE("FREE", "تمرین آزاد", "هر نوع تمرین از درس انتخاب‌شده؛ بدون فشار زمان"),
    CHAINED("CHAINED", "تمرین زنجیره‌ای", "زنجیره عملیات پیاپی؛ هر گام پایه گام بعد"),
    TIMED("TIMED", "تمرین زمان‌دار", "تعداد سؤال در زمان محدود؛ برای روانی"),
}

/** کانال ثبت پاسخ کودک — امروز: کی‌پد؛ آینده: دوربین (نقطه اتصال معماری) */
enum class AnswerCaptureChannel(val code: String, val labelFa: String) {
    KEYPAD("KEYPAD", "ورودی عددی"),
    // FUTURE_CAMERA("CAMERA", "تشخیص تصویری مهره‌ها") — آگاهانه غیرفعال؛ اتصال آینده
}

/** سؤال جلسه تمرین فیزیکی — از بانک تمرین یا تمرین‌های تألیف‌شده curriculum */
data class PracticeQuestion(
    val id: String,
    val skillId: String,
    val format: ExerciseFormat,
    val promptFa: String,
    val instructionFa: String,
    val startNumber: Long,
    val operand: Long,
    val operationSymbol: String,
    val requiresComplement: Boolean,
    val chainSteps: List<ir.abacus.kids.domain.exercises.ChainStep>,
    val expectedNumber: Long,
    val difficulty: Int,
    val visualizeDisplayMs: Long,
    val voiceFa: String?,
    val explanationFa: String,
    val isReviewInterleave: Boolean = false, // از مهارت مرورشدهٔ قبلی آمده است
    val sourceLabel: String, // "بانک تمرین" | "تمرین تألیف‌شده" | "مرور فاصله‌دار"
)

/** نتیجه بررسی پاسخ عددی کودک */
data class PracticeCheckResult(
    val isCorrect: Boolean,
    val errorType: ErrorType,
    val feedbackHeadlineFa: String,
    val feedbackDetailFa: String,
    val explanationFa: String,
)

/** پیکربندی جلسه تمرین */
data class PracticeSessionConfig(
    val mode: PracticeMode,
    val skillId: String,
    val plannedQuestions: Int,
    val timedBudgetMs: Long? = null, // فقط TIMED
)

/** گزارش وضعیت جلسه در حال اجرا */
data class PracticeSessionState(
    val config: PracticeSessionConfig,
    val questionIndex: Int,
    val answeredCount: Int,
    val correctCount: Int,
    val elapsedMs: Long,
    val remainingMs: Long?,
    val isFinished: Boolean,
    val finishReasonFa: String? = null,
)

object PhysicalPracticeEngine {

    /** فرمت‌های سازگار با هر شیوه تمرین — تمرین فیزیکی روی عملیات و شنیداری/ذهنی تمرکز دارد */
    fun formatsForMode(mode: PracticeMode): List<ExerciseFormat> = when (mode) {
        PracticeMode.GUIDED -> listOf(
            ExerciseFormat.BEAD_MOVE, ExerciseFormat.DIRECT_OP, ExerciseFormat.CHAIN_OP, ExerciseFormat.LISTENING,
        )
        PracticeMode.FREE -> ExerciseFormat.entries.filter {
            it != ExerciseFormat.SPEED && it != ExerciseFormat.BEAD_RECOGNITION && it != ExerciseFormat.NUMBER_BUILD
        }
        PracticeMode.CHAINED -> listOf(ExerciseFormat.CHAIN_OP)
        PracticeMode.TIMED -> listOf(ExerciseFormat.SPEED, ExerciseFormat.DIRECT_OP, ExerciseFormat.MENTAL)
    }

    /**
     * انتخاب سؤال بعدی: قطعی روی اندیس جلسه (rng با seed ترکیبی)؛
     * هر پنجمین سؤال کاندیدای مرور فاصله‌دار از مهارت‌های سررسیدشده (بند E).
     */
    fun nextQuestion(
        config: PracticeSessionConfig,
        questionIndexInSession: Int,
        reviewSkillId: String?,
    ): PracticeQuestion {
        val bank = ExerciseBankGenerator.generateForSkill(config.skillId)
        val modeFormats = formatsForMode(config.mode)
        val pool = bank.filter { it.format in modeFormats }.ifEmpty { bank }

        val rng = Random(config.skillId.hashCode() * 31L + questionIndexInSession * 1013L + config.mode.ordinal)

        // درهم‌تنیدگی مرور: سؤال از مهارت سررسیدشده
        if (reviewSkillId != null && reviewSkillId != config.skillId) {
            val reviewBank = ExerciseBankGenerator.generateForSkill(reviewSkillId)
            val reviewPool = reviewBank.filter { it.format in modeFormats }.ifEmpty { reviewBank }
            if (reviewPool.isNotEmpty()) {
                val picked = reviewPool[rng.nextInt(reviewPool.size)]
                return picked.toPracticeQuestion(isReview = true, sourceLabel = "مرور فاصله‌دار")
            }
        }
        val picked = pool[rng.nextInt(pool.size)]
        return picked.toPracticeQuestion(isReview = false, sourceLabel = "بانک تمرین")
    }

    /**
     * بررسی پاسخ عددی کودک: بازتولید AbacusState از عدد تایپ‌شده و طبقه‌بندی خطا
     * با همان [ErrorClassifier] درس مجازی — بازخورد آموزشی یکدست در هر دو حالت.
     */
    fun checkTypedAnswer(
        question: PracticeQuestion,
        typedNumber: Long,
    ): PracticeCheckResult {
        val isCorrect = typedNumber == question.expectedNumber
        val errorType = if (isCorrect) {
            ErrorType.NONE
        } else {
            // ساخت وضعیت چرتکه از عدد تایپ‌شده با تعداد ستون کافی برای هر دو عدد
            val rods = rodsNeeded(question.expectedNumber, typedNumber)
            val submittedState = runCatching { AbacusState.fromNumber(typedNumber, rods) }.getOrNull()
            if (submittedState != null) {
                ErrorClassifier.classifyAttempt(
                    expectedNumber = question.expectedNumber,
                    submittedState = submittedState,
                    startNumber = question.startNumber,
                    operand = question.operand,
                    operationSymbol = question.operationSymbol,
                    requiresComplement = question.requiresComplement,
                    hintsUsedCount = 0,
                )
            } else {
                ErrorType.E_CARELESS
            }
        }
        return PracticeCheckResult(
            isCorrect = isCorrect,
            errorType = errorType,
            feedbackHeadlineFa = if (isCorrect) "آفرین! درست بود" else "اشکالی ندارد، بیا با هم نگاه کنیم",
            feedbackDetailFa = errorType.pedagogicalFeedbackFa,
            explanationFa = question.explanationFa,
        )
    }

    private fun rodsNeeded(vararg numbers: Long): Int {
        val maxAbs = numbers.maxOf { if (it < 0) -it else it } + 10L
        return when {
            maxAbs <= 99_999L -> AbacusState.DEFAULT_ROD_COUNT
            else -> AbacusState.MAX_ROD_COUNT
        }
    }

    /** طول پیشنهادی جلسه بر پایه سن کودک [تصمیم طراحی پیشنهادی] */
    fun suggestedLengths(mode: PracticeMode): List<Int> = when (mode) {
        PracticeMode.TIMED -> listOf(6, 10, 15) // تعداد سؤال هدف در بودجه زمان
        else -> listOf(5, 10, 15)
    }

    fun suggestedBudgetsMs(): List<Long> = listOf(120_000L, 180_000L, 300_000L)

    fun evaluateTimedFinished(elapsedMs: Long, budgetMs: Long): Boolean = elapsedMs >= budgetMs
}

private fun GeneratedExercise.toPracticeQuestion(isReview: Boolean, sourceLabel: String): PracticeQuestion =
    PracticeQuestion(
        id = id,
        skillId = skillId,
        format = format,
        promptFa = promptFa,
        instructionFa = instructionFa,
        startNumber = startNumber,
        operand = operand,
        operationSymbol = operationSymbol,
        requiresComplement = requiresComplement,
        chainSteps = chainSteps,
        expectedNumber = expectedNumber,
        difficulty = difficulty,
        visualizeDisplayMs = visualizeDisplayMs,
        voiceFa = voiceFa,
        explanationFa = explanationFa,
        isReviewInterleave = isReview,
        sourceLabel = sourceLabel,
    )
