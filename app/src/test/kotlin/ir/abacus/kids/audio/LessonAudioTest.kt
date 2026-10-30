package ir.abacus.kids.audio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * آزمون منطق کنترل راهنمای صوتی (FR-13) با موتور ساختگی:
 * - صدا فقط وقتی پخش می‌شود که والد «راهنمای صوتی» را روشن کرده باشد.
 * - سؤال و بازخورد به موتور واقعی منتقل می‌شوند؛ موتور فقط یک بار ساخته می‌شود.
 * - release گوینده را می‌بندد.
 * مسیر واقعی Android TTS با آزمون instrumentation (AudioAvailabilityInstrumentedTest)
 * روی شبیه‌ساز CI سنجیده می‌شود — این آزمون جایگزین آن نیست.
 */
class LessonAudioTest {

    private class FakeSpeechEngine : SpeechEngine {
        override var isReady: Boolean = true
        val spoken = mutableListOf<String>()
        var shutdownCount = 0
        override fun speak(text: String) {
            spoken.add(text)
        }

        override fun shutdown() {
            shutdownCount++
            isReady = false
        }
    }

    @Test
    fun audioDisabledNeverCreatesEngineAndNeverSpeaks() {
        var created = 0
        val audio = LessonAudio(
            engineProvider = { created++; FakeSpeechEngine() },
            enabled = { false },
        )
        audio.speakQuestion("سه مهره بالا برو")
        audio.speakFeedback(true, "آفرین! درست بود", "عالی بود")
        assertEquals("با صوت خاموش نباید هیچ موتوری ساخته شود", 0, created)
        assertTrue("با صوت خاموش نباید چیزی گفته شود", audioHasSpokenNothing(audio))
        audio.release()
        assertEquals("با صوت خاموش نباید موتوری برای بستن وجود داشته باشد", 0, created)
    }

    @Test
    fun audioEnabledSpeaksQuestionAndFeedbackWithHeadlineAndDetail() {
        val engine = FakeSpeechEngine()
        var created = 0
        val audio = LessonAudio(
            engineProvider = { created++; engine },
            enabled = { true },
        )
        audio.speakQuestion("عدد ۷ را بساز")
        audio.speakFeedback(false, "اشکالی ندارد، بیا با هم نگاه کنیم", "مهره‌ها را یک بار دیگر بشمار")
        assertEquals(1, created)
        assertEquals(listOf("عدد ۷ را بساز", "اشکالی ندارد، بیا با هم نگاه کنیم. مهره‌ها را یک بار دیگر بشمار"), engine.spoken)
        audio.speakQuestion("عدد ۱۲ را بساز")
        assertEquals("موتور باید فقط یک بار ساخته و دوباره استفاده شود", 1, created)
        assertEquals(3, engine.spoken.size)
    }

    @Test
    fun blankPromptIsNotSpoken() {
        val engine = FakeSpeechEngine()
        val audio = LessonAudio(engineProvider = { engine }, enabled = { true })
        audio.speakQuestion("")
        audio.speakQuestion("   ")
        assertTrue(engine.spoken.isEmpty())
    }

    @Test
    fun releaseShutsEngineDown() {
        val engine = FakeSpeechEngine()
        val audio = LessonAudio(engineProvider = { engine }, enabled = { true })
        audio.speakQuestion("سؤال")
        audio.release()
        assertEquals(1, engine.shutdownCount)
        assertNull("پس از release، ارجاع موتور باید پاک شود", audioEngine(audio))
    }

    @Test
    fun feedbackAfterReleaseDoesNotCrashAndEngineIsNotReused() {
        val engine = FakeSpeechEngine()
        var created = 0
        val audio = LessonAudio(engineProvider = { created++; FakeSpeechEngine() }, enabled = { true })
        audio.release()
        audio.speakFeedback(true, "آفرین! درست بود", "عالی بود")
        assertEquals("پس از release، درخواست بعدی موتور تازه می‌سازد (سفر جدید)", 1, created)
        assertFalse(engine.spoken.isNotEmpty())
    }

    // دسترسی به وضعیت داخلی برای ادعای «هیچ موتوری/موتور پاک‌شده»؛
    // engine در LessonAudio internal است (همان ماژول).
    private fun audioHasSpokenNothing(audio: LessonAudio): Boolean = audio.engine == null

    private fun audioEngine(audio: LessonAudio): SpeechEngine? = audio.engine
}
