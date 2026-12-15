package ir.abacus.kids.domain.curriculum

import ir.abacus.kids.domain.abacus.AbacusState

/** G23 — سه مرحلهٔ هر مفهوم. */
enum class CpaStage(val titleFa: String, val badgeFa: String) {
    CONCRETE("با دست روی چرتکه", "۱. لمس"),
    PICTORIAL("با تصویر", "۲. تصویر"),
    ABSTRACT("با عدد و نماد", "۳. نماد"),
    DONE("تمام شد", "✓"),
}

/**
 * ماشین حالت خالص گذر Concrete → Pictorial → Abstract برای فهرست مفاهیم یک درس.
 * - مرحلهٔ عینی با «ساختن عدد» روی چرتکه (وضعیت واقعی AbacusState) پذیرفته می‌شود.
 * - مرحلهٔ تصویری و نمادین با انتخاب گزینه؛ جواب نادرست جواب درست را نشان نمی‌دهد.
 * - پس از ۲ تلاش نادرست کودک می‌تواند بدون دیدن جواب به مرحلهٔ بعد برود (گیر نکند).
 */
class CpaSession(val concepts: List<CpaConcept>) {
    var conceptIndex: Int = 0
        private set
    var stage: CpaStage = if (concepts.isEmpty()) CpaStage.DONE else CpaStage.CONCRETE
        private set
    var wrongAttempts: Int = 0
        private set
    /** آخرین بازخورد کوتاه برای کودک (هرگز شامل جواب نیست). */
    var feedbackFa: String? = null
        private set

    val current: CpaConcept? get() = concepts.getOrNull(conceptIndex)
    val isDone: Boolean get() = stage == CpaStage.DONE
    val canSkip: Boolean get() = wrongAttempts >= MAX_WRONG_BEFORE_SKIP && stage != CpaStage.DONE

    /**
     * G23 (۲۰۲۶-۱۲-۱۵): پس از ۲ تلاش نادرست یک راهنمای محترمانهٔ «چطور فکر کنم» نشان داده می‌شود.
     * عمداً هیچ رقمی ندارد تا هرگز جواب را لو ندهد؛ کودک می‌تواند دوباره امتحان کند یا بدون دیدن جواب جلو برود.
     */
    val helpFa: String?
        get() = if (wrongAttempts < MAX_WRONG_BEFORE_SKIP) null else when (stage) {
            CpaStage.CONCRETE -> "آرام و یکی‌یکی: اول تصمیم بگیر مهرهٔ بالایی لازم است یا نه، بعد مهره‌های پایینی را یکی‌یکی بشمار."
            CpaStage.PICTORIAL -> "اول گروه‌های بزرگ تصویر را بشمار، بعد تکه‌های کوچک را؛ می‌توانی با انگشت روی تصویر بشماری."
            CpaStage.ABSTRACT -> "به چرتکه‌ای که خودت ساختی فکر کن؛ همین رابطه را روی مهره‌ها انجام بده و نتیجه را بخوان."
            CpaStage.DONE -> null
        }

    /** مرحلهٔ عینی: آیا چرتکه همان عدد خواسته‌شده را نشان می‌دهد؟ */
    fun submitConcrete(abacus: AbacusState): Boolean {
        val c = current ?: return false
        if (stage != CpaStage.CONCRETE) return false
        return if (abacus.toNumber() == c.concrete.number) {
            advance("آفرین! خودت روی چرتکه ساختی.")
            true
        } else {
            wrong("هنوز نه؛ مهره‌ها را دوباره نگاه کن.")
            false
        }
    }

    fun submitOption(value: Long): Boolean {
        val c = current ?: return false
        val answer = when (stage) {
            CpaStage.PICTORIAL -> c.pictorial.answer
            CpaStage.ABSTRACT -> c.abstractStage.answer
            else -> return false
        }
        return if (value == answer) {
            advance(if (stage == CpaStage.PICTORIAL) "درست! حالا همین را با عدد بنویسیم." else "عالی! همان چیزی که روی چرتکه ساختی.")
            true
        } else {
            wrong("نزدیک بود! یک بار دیگر به تصویر نگاه کن.")
            false
        }
    }

    /** رفتن به مرحلهٔ بعد بدون نمایش جواب (فقط پس از ۲ تلاش نادرست). */
    fun skip(): Boolean {
        if (!canSkip) return false
        advance("اشکالی ندارد؛ بعداً دوباره این را تمرین می‌کنیم.")
        return true
    }

    private fun wrong(msg: String) { wrongAttempts++; feedbackFa = msg }

    private fun advance(msg: String) {
        feedbackFa = msg
        wrongAttempts = 0
        stage = when (stage) {
            CpaStage.CONCRETE -> CpaStage.PICTORIAL
            CpaStage.PICTORIAL -> CpaStage.ABSTRACT
            CpaStage.ABSTRACT -> if (conceptIndex + 1 < concepts.size) { conceptIndex++; CpaStage.CONCRETE } else CpaStage.DONE
            CpaStage.DONE -> CpaStage.DONE
        }
    }

    companion object { const val MAX_WRONG_BEFORE_SKIP = 2 }
}
