package ir.abacus.kids.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class AgeBand(val labelFa: String, val defaultSessionMinutes: Int, val fontScaleMultiplier: Float) {
    AGE_4_6("۴ تا ۶ سال", 8, 1.25f),
    AGE_7_9("۷ تا ۹ سال", 12, 1.10f),
    AGE_10_12("۱۰ تا ۱۲ سال", 15, 1.0f),
}

@Serializable
enum class SkillId(val code: String, val titleFa: String, val prerequisites: List<String>) {
    L0_ABACUS_CONTROL("L0", "آشنایی و کنترل مهره‌های چرتکه", emptyList()),
    L1_COUNT_MATCH("L1", "شمارش و تطبیق مقدار با نمایش مهره‌ها", listOf("L0")),
    L2_PLACE_VALUE_BUILD("L2", "ساخت و خواندن عدد دو و سه‌رقمی", listOf("L1")),
    L3_FIVE_COMPLEMENTS("L3", "دوستان کوچک (مکمل‌های عدد ۵)", listOf("L2")),
    L4_STEP_ADDITION("L4", "جمع مرحله‌ای روی چرتکه", listOf("L2", "L3")),
    L5_STEP_SUBTRACTION("L5", "تفریق مرحله‌ای روی چرتکه", listOf("L2", "L3")),
    L6_MIXED_REVIEW("L6", "مرور ترکیبی و تثبیت", listOf("L4", "L5")),
    L7_MENTAL_INTRO("L7", "آغاز تصویرسازی ذهنی کنترل‌شده", listOf("L4", "L5")),
}

/**
 * کدهای خطای استاندارد مطابق بخش ۶ سند 03-Learning-Specification.
 */
@Serializable
enum class ErrorType(val code: String, val descriptionFa: String, val pedagogicalFeedbackFa: String) {
    NONE("NONE", "پاسخ صحیح", "آفرین! مهره‌ها دقیقاً عدد درست را نشان می‌دهند."),
    E_REP(
        "E-REP",
        "نمایش مهره‌ها با مقدار درخواستی سازگار نیست",
        "بیا به مهره بالایی (۵) و مهره‌های پایینی (۱) در همین ستون دوباره نگاه کنیم.",
    ),
    E_PLACE(
        "E-PLACE",
        "اشتباه در ارزش مکانی (ستون یکان/دهگان)",
        "مقدار مهره‌ها نزدیک است، اما به ستون یکان و دهگان دقت کن؛ آیا ستون درستی را حرکت دادی؟",
    ),
    E_TRANS(
        "E-TRANS",
        "خطا در تبدیل مکمل ۵ یا انتقال ده‌دهی",
        "در این مرحله باید از دوست کوچک ۵ (یا انتقال به ستون بعد) استفاده کنیم. بیا تبدیل را یک گام جدا ببینیم.",
    ),
    E_OP(
        "E-OP",
        "اشتباه در انتخاب عمل جمع یا تفریق",
        "علامت سؤال را دوباره ببین؛ آیا باید مهره اضافه می‌کردیم یا کم می‌کردیم؟",
    ),
    E_COUNT(
        "E-COUNT",
        "خطای شمارش یک‌واحدی مهره‌ها",
        "خیلی نزدیک شدی! فقط یک مهره پایینی را دوباره بشمار.",
    ),
    E_CARELESS(
        "E-CARELESS",
        "پاسخ اشتباه بدون الگوی تکرارشونده مشخص",
        "اشکالی ندارد! بیا یک بار دیگر با آرامش مهره‌ها را تنظیم کنیم.",
    ),
    E_HELP(
        "E-HELP",
        "حل صحیح با استفاده زیاد از راهنما",
        "خوب انجام دادی! حالا در سؤال بعدی سعی کن بدون راهنما خودت مهره‌ها را حرکت بدهی.",
    ),
}

@Serializable
enum class MasteryStatus(val labelFa: String) {
    NEW("جدید"),
    LEARNING("در حال یادگیری"),
    REVIEW_DUE("نیازمند مرور"),
    LIKELY_MASTERED("احتمالاً مسلط"),
}

@Serializable
enum class AdaptiveReasonCode(val explanationFa: String) {
    PREREQUISITE_UNCERTAIN("پیش‌نیاز این مهارت هنوز کامل تثبیت نشده است؛ ابتدا یک تمرین کوتاه از پیش‌نیاز انجام می‌دهیم."),
    REPEATED_PLACE_VALUE_ERROR("به دلیل تکرار اشتباه در ستون ارزش مکانی، تمرین هدفمند تشخیص یکان و دهگان انتخاب شد."),
    REPEATED_COMPLEMENT_ERROR("به دلیل تکرار خطا در تبدیل مهره ۵ یا ۱۰، آموزش گام‌به‌گام مکمل‌ها فعال شد."),
    REPEATED_REPRESENTATION_ERROR("برای تقویت ارتباط مهره‌ها با عدد، نمایش هدایت‌شده انتخاب شد."),
    NEEDS_INDEPENDENT_EVIDENCE("پاسخ‌ها با کمک راهنما درست بوده‌اند؛ اکنون تمرین مستقل بدون راهنما ارائه می‌شود."),
    REVIEW_DUE("زمان مرور فاصله‌دار این مهارت فرا رسیده است تا در حافظه بماند."),
    DELAYED_REVIEW_WEAK("در مرور تأخیری نیاز به یادآوری دیده شد؛ یک تمرین کوتاه تقویتی بدون پاک‌کردن پیشرفت قبلی ارائه می‌شود."),
    STABLE_MASTERY_ADVANCE("با توجه به دقت پایدار و مستقل در چند تمرین متنوع، آماده رفتن به مرحله بعد هستی."),
    INSUFFICIENT_DATA_HOLD("هنوز تعداد تمرین‌ها برای تصمیم‌گیری قطعی کافی نیست؛ در همین سطح تمرین متنوع ادامه می‌یابد."),
    FLUENCY_BUILDING_HOLD("دقت خوبی داری اما هنوز با سرعت آرام پاسخ می‌دهی؛ تمرین بیشتر باعث می‌شود پاسخ‌ها روان‌تر شود."),
}

@Serializable
enum class NextActionType {
    RETEACH_SUBSKILL,
    CHECK_PREREQUISITE,
    GUIDED_PRACTICE,
    INDEPENDENT_PRACTICE,
    SPACED_REVIEW,
    ADVANCE_NEXT_SKILL,
}

@Serializable
data class AttemptRecord(
    val id: String,
    val profileId: String,
    val skillId: String,
    val itemId: String,
    val sessionId: String,
    val promptType: String,
    val expectedNumber: Long,
    val submittedNumber: Long,
    val startNumber: Long = 0L,
    val operand: Long = 0L,
    val operationSymbol: String = "+", // "+", "-", "BUILD", "READ"
    val isCorrect: Boolean,
    val errorType: ErrorType,
    val hintsUsedCount: Int,
    val responseTimeMs: Long,
    val isDelayedReview: Boolean,
    val occurredAtEpochMs: Long,
)

@Serializable
data class SkillMasteryState(
    val profileId: String,
    val skillId: String,
    val status: MasteryStatus,
    val independentSuccessCount: Int,
    val totalAttemptCount: Int,
    val distinctSessionsCount: Int,
    val reviewStageIndex: Int, // 0 -> 1d, 1 -> 3d, 2 -> 7d, 3 -> 14d
    val lastEvidenceAtEpochMs: Long?,
    val nextReviewDueAtEpochMs: Long?,
)

@Serializable
data class AdaptiveDecision(
    val targetSkillId: String,
    val actionType: NextActionType,
    val reasonCode: AdaptiveReasonCode,
    val updatedMastery: SkillMasteryState,
    val allowMentalMode: Boolean = false,
)
