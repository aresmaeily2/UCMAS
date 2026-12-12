package ir.abacus.kids.audio

import android.content.Context
import android.speech.tts.TextToSpeech
import java.util.Locale
import java.util.concurrent.Executors

/**
 * پیاده‌سازی واقعی FR-13 روی گوینده سیستم (Android TextToSpeech) با زبان فارسی.
 *
 * صداقت طراحی:
 * - اگر گوینده فارسی روی دستگاه نبود یا init گوینده برنگشت، موتور صادقانه
 *   «غیرآماده» می‌ماند و هیچ صدایی پخش نمی‌شود (کاهش شایسته؛ بدون صوت ساختگی).
 *   محدودیت کیفیت/دسترس‌پذیری گوینده سیستم در KNOWN_LIMITATIONS (L-2) ثبت است.
 * - ساخت گوینده روی رشته پس‌زمینه است (رویه استاندارد TTS) تا حتی اگر سرویس
 *   گوینده دستگاه کند/معیوب باشد، رشته UI هیچ‌گاه مسدود نشود — درس بدون صوت
 *   همچنان کامل کار می‌کند.
 * - هیچ متن یا داده کودک به هیچ سرویس شبکه‌ای فرستاده نمی‌شود؛ TTS سیستم کاملاً
 *   روی خود دستگاه اجرا می‌شود.
 */
class AndroidSpeechEngine(context: Context) : SpeechEngine {

    private val appContext = context.applicationContext

    @Volatile
    private var tts: TextToSpeech? = null

    @Volatile
    override var isReady: Boolean = false
        private set

    /** WS4 (G15): وضعیت «گوینده فارسی در دسترس نیست» برای نمایش جایگزین نوشتاری در UI. */
    @Volatile
    override var isUnavailable: Boolean = false
        private set

    @Volatile
    private var resolved: Boolean = false

    @Volatile
    private var availabilityListener: (() -> Unit)? = null

    private val mainHandler = android.os.Handler(android.os.Looper.getMainLooper())

    private val executor = Executors.newSingleThreadExecutor { r -> Thread(r, "ucmas-tts-init") }

    init {
        executor.execute {
            // holder برای سازگاری callback همگام/غیرهمگام: ممکن است onInit حتی
            // پیش از بازگشت constructor فراخوانی شود؛ در آن حالت holder هنوز خالی
            // است و پس از تخصیص، دوباره ارزیابی می‌شود (بدون ازدست‌رفتن init).
            val holder = arrayOfNulls<TextToSpeech>(1)
            val syncInitStatus = intArrayOf(Int.MIN_VALUE)
            try {
                val engine = TextToSpeech(
                    appContext,
                    TextToSpeech.OnInitListener { status ->
                        syncInitStatus[0] = status
                        if (status == TextToSpeech.SUCCESS) {
                            markResolved(trySetPersianOn(holder[0]))
                        } else {
                            markResolved(false)
                        }
                    },
                )
                holder[0] = engine
                tts = engine
                // پوشش حالت init همگام: اگر callback پیش از تخصیص holder آمده بود
                if (syncInitStatus[0] == TextToSpeech.SUCCESS) {
                    markResolved(trySetPersianOn(holder[0]))
                }
            } catch (t: Throwable) {
                // گوینده در دسترس نیست؛ کاهش شایسته — بدون صدا، بدون کرش
                android.util.Log.w("UcmasAudio", "TextToSpeech init failed", t)
                markResolved(false)
            }
        }
        // WS4 (G15): اگر init گوینده در مهلت برنگردد (سرویس TTS معیوب/کند)، کودک نباید در
        // سکوتِ نامرئی بماند — وضعیت «در دسترس نیست» اعلام می‌شود؛ اگر بعداً موفق شود، اصلاح می‌شود.
        mainHandler.postDelayed({
            if (!resolved) markResolved(false)
        }, INIT_TIMEOUT_MS)
    }

    private fun markResolved(ready: Boolean) {
        isReady = ready
        isUnavailable = !ready
        resolved = true
        availabilityListener?.invoke()
    }

    override fun setOnAvailabilityResolved(listener: (() -> Unit)?) {
        availabilityListener = listener
        if (resolved) listener?.invoke()
    }

    private fun trySetPersianOn(engine: TextToSpeech?): Boolean {
        if (engine == null) return false
        val candidates = listOf(Locale("fa", "IR"), Locale("fa"))
        for (loc in candidates) {
            val res = engine.setLanguage(loc)
            if (res != TextToSpeech.LANG_MISSING_DATA && res != TextToSpeech.LANG_NOT_SUPPORTED) {
                return true
            }
        }
        return false
    }

    override fun speak(text: String) {
        if (!isReady || text.isBlank()) return
        val engine = tts ?: return
        engine.setSpeechRate(SPEECH_RATE)
        engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, UTTERANCE_PREFIX + System.nanoTime())
    }

    override fun shutdown() {
        availabilityListener = null
        mainHandler.removeCallbacksAndMessages(null)
        isReady = false
        val engine = tts
        tts = null
        executor.execute {
            try {
                engine?.stop()
                engine?.shutdown()
            } catch (t: Throwable) {
                android.util.Log.w("UcmasAudio", "TextToSpeech shutdown failed", t)
            }
        }
    }

    private companion object {
        /** گفتار کمی آهسته‌تر از عادی برای شنیدن بهتر کودک. */
        const val SPEECH_RATE = 0.95f
        const val UTTERANCE_PREFIX = "ucmas-"

        /** مهلت راه‌اندازی گوینده پیش از اعلام «در دسترس نیست». */
        const val INIT_TIMEOUT_MS = 10_000L
    }
}
