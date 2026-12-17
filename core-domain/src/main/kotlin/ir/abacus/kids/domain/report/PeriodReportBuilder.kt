package ir.abacus.kids.domain.report

import ir.abacus.kids.domain.model.AttemptRecord
import ir.abacus.kids.domain.model.MasteryStatus
import ir.abacus.kids.domain.model.SkillId
import ir.abacus.kids.domain.model.SkillMasteryState

/**
 * G27 — گزارش هفتگی و ماهانهٔ والد (۲۰۲۶-۱۲). همهٔ اعداد از AttemptRecordهای واقعی Room ساخته می‌شوند؛
 * هیچ عدد تزئینی یا پیش‌فرضی نمایش داده نمی‌شود و نبود داده صادقانه اعلام می‌شود.
 *
 * روزها بر اساس ساعت محلی دستگاه دسته‌بندی می‌شوند (zoneOffsetMs از TimeZone گرفته می‌شود).
 * زمان یادگیری = مجموع زمان پاسخ هر تلاش، با سقف ۳ دقیقه برای هر تلاش (تا رها کردن گوشی زمان ساختگی نسازد).
 */
enum class ReportPeriod(val days: Int, val titleFa: String) {
    WEEKLY(7, "گزارش هفتگی (۷ روز اخیر)"),
    MONTHLY(30, "گزارش ماهانه (۳۰ روز اخیر)"),
}

data class SkillPeriodRow(
    val skillId: String,
    val titleFa: String,
    val attempts: Int,
    val accuracyPercent: Int,
    val masteryLabelFa: String,
)

data class PeriodReport(
    val period: ReportPeriod,
    val hasData: Boolean,
    val learningMinutes: Int,
    val sessions: Int,
    val activeDays: Int,
    val currentStreakDays: Int,
    val attempts: Int,
    val accuracyPercent: Int,
    val independentPercent: Int,
    /** تغییر دقت نسبت به دورهٔ قبلی هم‌طول؛ اگر دورهٔ قبل داده نداشته باشد null. */
    val accuracyDeltaVsPrevious: Int?,
    val skills: List<SkillPeriodRow>,
    val strengthsFa: List<String>,
    val needsPracticeFa: List<String>,
)

object PeriodReportBuilder {

    const val DAY_MS = 24L * 60L * 60L * 1000L
    const val MAX_COUNTED_RESPONSE_MS = 3L * 60L * 1000L

    fun build(
        period: ReportPeriod,
        attempts: List<AttemptRecord>,
        masteries: List<SkillMasteryState>,
        nowEpochMs: Long,
        zoneOffsetMs: Long = 0L,
    ): PeriodReport {
        val today = localDay(nowEpochMs, zoneOffsetMs)
        val firstDay = today - period.days + 1
        val inPeriod = attempts.filter { localDay(it.occurredAtEpochMs, zoneOffsetMs) in firstDay..today }
        val previous = attempts.filter { localDay(it.occurredAtEpochMs, zoneOffsetMs) in (firstDay - period.days) until firstDay }
        val allDays = attempts.map { localDay(it.occurredAtEpochMs, zoneOffsetMs) }.toSet()

        val minutes = (inPeriod.sumOf { it.responseTimeMs.coerceIn(0L, MAX_COUNTED_RESPONSE_MS) } / 60_000L).toInt()
        val accuracy = percent(inPeriod.count { it.isCorrect }, inPeriod.size)
        val independent = percent(inPeriod.count { it.isCorrect && it.hintsUsedCount == 0 }, inPeriod.size)
        val delta = if (previous.isEmpty() || inPeriod.isEmpty()) null else accuracy - percent(previous.count { it.isCorrect }, previous.size)

        val titles = SkillId.entries.associate { it.code to it.titleFa }
        val masteryBySkill = masteries.associateBy { it.skillId }
        val skills = inPeriod.filter { it.skillId.isNotBlank() }.groupBy { it.skillId }.map { (skill, list) ->
            SkillPeriodRow(
                skillId = skill,
                titleFa = titles[skill] ?: skill,
                attempts = list.size,
                accuracyPercent = percent(list.count { it.isCorrect }, list.size),
                masteryLabelFa = masteryBySkill[skill]?.status?.labelFa ?: MasteryStatus.NEW.labelFa,
            )
        }.sortedBy { it.skillId }

        val strengths = skills.filter { it.attempts >= 5 && it.accuracyPercent >= 80 }.map { it.titleFa }
        val dueReview = masteries.filter {
            it.status == MasteryStatus.REVIEW_DUE || (it.nextReviewDueAtEpochMs != null && it.nextReviewDueAtEpochMs <= nowEpochMs)
        }.mapNotNull { titles[it.skillId] }
        val weak = skills.filter { it.attempts >= 3 && it.accuracyPercent < 60 }.map { it.titleFa }
        val needs = (weak + dueReview).distinct()

        return PeriodReport(
            period = period,
            hasData = inPeriod.isNotEmpty(),
            learningMinutes = minutes,
            sessions = inPeriod.map { it.sessionId }.distinct().size,
            activeDays = inPeriod.map { localDay(it.occurredAtEpochMs, zoneOffsetMs) }.distinct().size,
            currentStreakDays = streak(allDays, today),
            attempts = inPeriod.size,
            accuracyPercent = accuracy,
            independentPercent = independent,
            accuracyDeltaVsPrevious = delta,
            skills = skills,
            strengthsFa = strengths,
            needsPracticeFa = needs,
        )
    }

    /** روزهای پیاپی تمرین تا امروز؛ اگر امروز هنوز تمرین نشده، از دیروز شمرده می‌شود. */
    fun streak(days: Set<Long>, today: Long): Int {
        var d = if (today in days) today else today - 1
        var n = 0
        while (d in days) { n++; d-- }
        return n
    }

    fun localDay(epochMs: Long, zoneOffsetMs: Long): Long = Math.floorDiv(epochMs + zoneOffsetMs, DAY_MS)

    private fun percent(part: Int, total: Int): Int = if (total == 0) 0 else Math.round(part * 100.0 / total).toInt()

    /** متن قابل اشتراک (فقط نام مستعار کودک؛ بدون شناسه، سن یا هیچ دادهٔ دیگری). */
    fun shareTextFa(nickname: String, r: PeriodReport): String = buildString {
        appendLine("${r.period.titleFa} — چرتکه با هانا")
        appendLine("هانا: $nickname")
        if (!r.hasData) {
            appendLine("در این دوره تمرینی ثبت نشده است.")
            return@buildString
        }
        appendLine("زمان یادگیری: ${fa(r.learningMinutes)} دقیقه")
        appendLine("تعداد جلسه‌ها: ${fa(r.sessions)} — روزهای فعال: ${fa(r.activeDays)} — استمرار فعلی: ${fa(r.currentStreakDays)} روز")
        appendLine("تمرین‌ها: ${fa(r.attempts)} — دقت: ${fa(r.accuracyPercent)}٪ — حل مستقل: ${fa(r.independentPercent)}٪")
        r.accuracyDeltaVsPrevious?.let { appendLine("تغییر دقت نسبت به دورهٔ قبل: ${if (it >= 0) "+" else "−"}${fa(kotlin.math.abs(it))}٪") }
        if (r.skills.isNotEmpty()) {
            appendLine("مهارت‌ها:")
            r.skills.forEach { appendLine("• ${it.titleFa}: ${fa(it.attempts)} تمرین، دقت ${fa(it.accuracyPercent)}٪ (${it.masteryLabelFa})") }
        }
        if (r.strengthsFa.isNotEmpty()) appendLine("نقاط قوت: ${r.strengthsFa.joinToString("، ")}")
        if (r.needsPracticeFa.isNotEmpty()) appendLine("نیازمند تمرین: ${r.needsPracticeFa.joinToString("، ")}")
        append("همهٔ داده‌ها فقط روی همین گوشی نگهداری می‌شوند.")
    }

    private const val PERSIAN = "۰۱۲۳۴۵۶۷۸۹"
    private fun fa(n: Int): String = n.toString().map { if (it.isDigit()) PERSIAN[it - '0'] else it }.joinToString("")
}
