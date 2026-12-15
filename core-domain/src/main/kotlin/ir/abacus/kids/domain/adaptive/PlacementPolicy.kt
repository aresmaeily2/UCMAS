package ir.abacus.kids.domain.adaptive

/**
 * G26 — تعیین سطح اولیهٔ کم‌اضطراب (۲۰۲۶-۱۲-۱۵).
 *
 * همان قاعدهٔ اپ (پیش از این در LessonViewModel) به دامنه منتقل شد تا آزمون‌پذیر باشد:
 * - همهٔ پرسش‌های تعیین سطح درست → شروع از L3 (بیشترین جهش مجاز؛ L4 به بعد هرگز با تعیین سطح باز نمی‌شود).
 * - هر پاسخ نادرست یا ناتمام → شروع از L0 (محافظه‌کارانه).
 * - پاسخ نادرست در تعیین سطح «شکست» نیست: پیام کودک خنثی و تشویقی است و نتیجه هرگز
 *   تسلط مهارتی ثبت نمی‌کند (فقط نقطهٔ شروع را تعیین می‌کند).
 */
object PlacementPolicy {

    const val HIGHEST_PLACEMENT_SKILL = "L3"
    const val DEFAULT_SKILL = "L0"

    data class Result(
        val startSkill: String,
        /** false وقتی همهٔ پرسش‌ها پاسخ داده نشده‌اند؛ موتور تطبیقی باید از ابتدا شواهد جمع کند. */
        val certain: Boolean,
        val childMessageFa: String,
        val reasonFa: String,
        /** تعیین سطح هرگز تسلط نمی‌سازد. */
        val grantsMastery: Boolean = false,
    )

    fun decide(answeredCorrectness: List<Boolean>, totalItems: Int): Result {
        val complete = totalItems > 0 && answeredCorrectness.size == totalItems
        val allCorrect = complete && answeredCorrectness.all { it }
        val child = "ممنون که بازی آشنایی را انجام دادی! حالا از جای مناسب خودت شروع می‌کنیم."
        return when {
            allCorrect -> Result(
                startSkill = HIGHEST_PLACEMENT_SKILL,
                certain = true,
                childMessageFa = child,
                reasonFa = "همهٔ ${totalItems} پرسش تعیین سطح درست بود؛ شروع از L3 و ادامهٔ جمع‌آوری شواهد در همان درس.",
            )
            !complete -> Result(
                startSkill = DEFAULT_SKILL,
                certain = false,
                childMessageFa = child,
                reasonFa = "تعیین سطح کامل نشد (${answeredCorrectness.size} از ${totalItems})؛ شروع محافظه‌کارانه از L0.",
            )
            else -> Result(
                startSkill = DEFAULT_SKILL,
                certain = true,
                childMessageFa = child,
                reasonFa = "${answeredCorrectness.count { !it }} پرسش از ${totalItems} نیاز به تمرین داشت؛ شروع از L0.",
            )
        }
    }
}
