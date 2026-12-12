package ir.abacus.kids.audio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

/**
 * WS4 (G15): وضعیت گوینده برای جایگزین نوشتاری — «سکوت نامرئی ممنوع» (بند ۴D).
 */
class LessonAudioVoiceStatusTest {

    /** موتور ساختگی که وضعیتش را بعداً (مثل init ناهمگام TTS) اعلام می‌کند. */
    private class DeferredEngine : SpeechEngine {
        override var isReady: Boolean = false
        override var isUnavailable: Boolean = false
        private var listener: (() -> Unit)? = null
        var resolved = false

        override fun speak(text: String) {}
        override fun shutdown() {
            isReady = false
        }

        override fun setOnAvailabilityResolved(listener: (() -> Unit)?) {
            this.listener = listener
            if (resolved) listener?.invoke()
        }

        fun resolve(ready: Boolean) {
            isReady = ready
            isUnavailable = !ready
            resolved = true
            listener?.invoke()
        }
    }

    /** موتوری که از پیاده‌سازی پیش‌فرض قرارداد استفاده می‌کند (بدون اعلام وضعیت). */
    private class LegacyEngine : SpeechEngine {
        override val isReady: Boolean = true
        override fun speak(text: String) {}
        override fun shutdown() {}
    }

    @Test
    fun disabledAudioReportsDisabledAndCreatesNoEngine() {
        var created = 0
        val audio = LessonAudio(engineProvider = { created++; DeferredEngine() }, enabled = { false })
        audio.prepare()
        assertEquals(VoiceStatus.DISABLED, audio.voiceStatus.value)
        assertEquals("با صدای خاموش نباید موتوری ساخته شود", 0, created)
    }

    @Test
    fun missingPersianVoiceBecomesUnavailableAfterInit() {
        val engine = DeferredEngine()
        val audio = LessonAudio(engineProvider = { engine }, enabled = { true })
        audio.prepare()
        assertEquals("پیش از پایان init وضعیت نامعلوم است", VoiceStatus.UNKNOWN, audio.voiceStatus.value)
        engine.resolve(ready = false)
        assertEquals(VoiceStatus.UNAVAILABLE, audio.voiceStatus.value)
    }

    @Test
    fun availablePersianVoiceBecomesReady() {
        val engine = DeferredEngine()
        val audio = LessonAudio(engineProvider = { engine }, enabled = { true })
        audio.prepare()
        engine.resolve(ready = true)
        assertEquals(VoiceStatus.READY, audio.voiceStatus.value)
    }

    @Test
    fun alreadyResolvedEngineReportsImmediately() {
        val engine = DeferredEngine().apply { resolve(ready = false) }
        val audio = LessonAudio(engineProvider = { engine }, enabled = { true })
        audio.speakQuestion("عدد ۵ را بساز")
        assertEquals(VoiceStatus.UNAVAILABLE, audio.voiceStatus.value)
    }

    @Test
    fun legacyEngineDefaultsAreNeverUnavailable() {
        val engine = LegacyEngine()
        assertFalse(engine.isUnavailable)
        val audio = LessonAudio(engineProvider = { engine }, enabled = { true })
        audio.prepare()
        assertEquals(VoiceStatus.READY, audio.voiceStatus.value)
    }

    @Test
    fun releaseDetachesListener() {
        val engine = DeferredEngine()
        val audio = LessonAudio(engineProvider = { engine }, enabled = { true })
        audio.prepare()
        audio.release()
        engine.resolve(ready = false)
        assertEquals("پس از release شنونده باید جدا شده باشد", VoiceStatus.UNKNOWN, audio.voiceStatus.value)
    }
}
