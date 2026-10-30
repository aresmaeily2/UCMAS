package ir.abacus.kids.audio

import android.content.Context
import android.speech.tts.TextToSpeech
import java.util.Locale

/**
 * پیاده‌سازی واقعی FR-13 روی گوینده سیستم (Android TextToSpeech) با زبان فارسی.
 *
 * صداقت طراحی:
 * - اگر گوینده فارسی روی دستگاه نبود، موتور صادقانه «غیرآماده» می‌شود و هیچ صدایی
 *   پخش نمی‌شود (کاهش شایسته؛ بدون صوت ساختگی). محدودیت کیفیت/دسترس‌پذیری گوینده
 *   سیستم در KNOWN_LIMITATIONS (L-2) ثبت است.
 * - هیچ متن یا داده کودک به هیچ سرویس شبکه‌ای فرستاده نمی‌شود؛ TTS سیستم کاملاً
 *   روی خود دستگاه اجرا می‌شود.
 */
class AndroidSpeechEngine(context: Context) : SpeechEngine, TextToSpeech.OnInitListener {

    private val tts = TextToSpeech(context.applicationContext, this)

    @Volatile
    override var isReady: Boolean = false
        private set

    /** فراخوانی از رشته داخلی گوینده؛ ممکن است پیش از هر speak برسد یا نرسد. */
    override fun onInit(status: Int) {
        if (status != TextToSpeech.SUCCESS) {
            isReady = false
            return
        }
        isReady = trySetPersian()
    }

    private fun trySetPersian(): Boolean {
        val candidates = listOf(Locale("fa", "IR"), Locale("fa"))
        for (loc in candidates) {
            val res = tts.setLanguage(loc)
            if (res != TextToSpeech.LANG_MISSING_DATA && res != TextToSpeech.LANG_NOT_SUPPORTED) {
                return true
            }
        }
        return false
    }

    override fun speak(text: String) {
        if (!isReady || text.isBlank()) return
        tts.setSpeechRate(SPEECH_RATE)
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, UTTERANCE_PREFIX + System.nanoTime())
    }

    override fun shutdown() {
        tts.stop()
        tts.shutdown()
        isReady = false
    }

    private companion object {
        /** گفتار کمی آهسته‌تر از عادی برای شنیدن بهتر کودک. */
        const val SPEECH_RATE = 0.95f
        const val UTTERANCE_PREFIX = "ucmas-"
    }
}
