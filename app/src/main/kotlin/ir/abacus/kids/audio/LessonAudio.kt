package ir.abacus.kids.audio

import android.content.Context

/**
 * کنترل‌کننده راهنمای صوتی درس (FR-13): پخش خودکار سؤال و بازخورد با گوینده سیستم
 * فقط وقتی که والد در تنظیمات «راهنمای صوتی» را روشن کرده باشد (audioEnabled).
 *
 * - ساخت موتور گفتار تنبل است: فقط با نخستین درخواست گفتار در حالت روشن ساخته می‌شود.
 * - اگر صدا خاموش باشد یا گوینده فارسی در دسترس نباشد، هیچ صدایی پخش نمی‌شود
 *   (کاهش شایسته؛ ثبت در KNOWN_LIMITATIONS L-2).
 * - عبارت بازخورد به صورت «تیتر. توضیح» گفته می‌شود تا هم تأیید و هم راهنمای
 *   آموزشی شنیده شود.
 */
class LessonAudio internal constructor(
    private val engineProvider: () -> SpeechEngine,
    private val enabled: () -> Boolean,
) {
    constructor(context: Context, enabled: () -> Boolean) : this(
        engineProvider = { AndroidSpeechEngine(context) },
        enabled = enabled,
    )

    /** فقط برای ادعاهای آزمون (internal در همان ماژول)؛ همه فراخوانی‌ها از رشته UI می‌آیند. */
    @Volatile
    internal var engine: SpeechEngine? = null
        private set

    private fun engineIfAllowed(): SpeechEngine? {
        if (!enabled()) return null
        if (engine == null) engine = engineProvider()
        return engine
    }

    /** گفتن دستور سؤال تازه (فقط متن محتوای درس — بدون هیچ داده هویتی کودک). */
    fun speakQuestion(promptFa: String) {
        if (promptFa.isBlank()) return
        engineIfAllowed()?.speak(promptFa)
    }

    /** گفتن بازخورد آموزشی پس از بررسی پاسخ. */
    fun speakFeedback(isCorrect: Boolean, headlineFa: String, detailFa: String) {
        if (headlineFa.isBlank()) return
        // پارامتر isCorrect بخشی از گفتار نیست (لحن گوینده سیستم قابل کنترل نیست)؛
        // نگه داشته شده تا قرارداد صوتی در آینده (فایل‌های صوتی ضبط‌شده) قابل گسترش باشد.
        engineIfAllowed()?.speak("$headlineFa. $detailFa")
    }

    /** آزادسازی گوینده (موقع خروج از صفحه درس). */
    fun release() {
        engine?.shutdown()
        engine = null
    }
}
