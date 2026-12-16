package ir.abacus.kids.audio

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** WS4 (G15): وضعیت گوینده برای UI — نمایش جایگزین نوشتاری وقتی صدا ممکن نیست. */
enum class VoiceStatus {
    /** هنوز مشخص نیست (گوینده در حال راه‌اندازی است یا هنوز ساخته نشده). */
    UNKNOWN,

    /** گوینده فارسی آماده است. */
    READY,

    /** صدای فارسی روی دستگاه در دسترس نیست — متن نوشتاری باید دیده شود. */
    UNAVAILABLE,

    /** والد «راهنمای صوتی» را خاموش کرده است. */
    DISABLED,
}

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
        engineProvider = { BundledClipEngine(context) { AudioPrefs.ttsFallbackEnabled(context) } },
        enabled = enabled,
    )

    /** فقط برای ادعاهای آزمون (internal در همان ماژول)؛ همه فراخوانی‌ها از رشته UI می‌آیند. */
    @Volatile
    internal var engine: SpeechEngine? = null
        private set

    private val _voiceStatus = MutableStateFlow(VoiceStatus.UNKNOWN)

    /** WS4 (G15): وضعیت گوینده برای نمایش پیام ملایم و متن جایگزین در UI. */
    val voiceStatus: StateFlow<VoiceStatus> = _voiceStatus.asStateFlow()

    private fun engineIfAllowed(): SpeechEngine? {
        if (!enabled()) {
            _voiceStatus.value = VoiceStatus.DISABLED
            return null
        }
        val existing = engine
        if (existing != null) return existing
        val created = engineProvider()
        engine = created
        created.setOnAvailabilityResolved { refreshVoiceStatus() }
        refreshVoiceStatus()
        return created
    }

    /**
     * WS4 (G15): راه‌اندازی زودهنگام گوینده (در صورت روشن بودن صدا) تا وضعیت در دسترس بودن
     * صدای فارسی پیش از نیاز کودک مشخص شود؛ با صدای خاموش هیچ موتوری ساخته نمی‌شود.
     */
    fun prepare() {
        engineIfAllowed()
        refreshVoiceStatus()
    }

    /** محاسبهٔ دوبارهٔ وضعیت از روی تنظیم والد و موتور (thread-safe؛ StateFlow). */
    internal fun refreshVoiceStatus() {
        val current = engine
        _voiceStatus.value = when {
            !enabled() -> VoiceStatus.DISABLED
            current == null -> VoiceStatus.UNKNOWN
            current.isUnavailable -> VoiceStatus.UNAVAILABLE
            current.isReady -> VoiceStatus.READY
            else -> VoiceStatus.UNKNOWN
        }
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
        engine?.setOnAvailabilityResolved(null)
        engine?.shutdown()
        engine = null
    }
}
