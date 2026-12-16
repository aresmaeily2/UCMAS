package ir.abacus.kids.audio

import ir.abacus.kids.domain.audio.SpeechClipKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BundledClipEngineTest {
    private class FakeTts : SpeechEngine {
        val spoken = mutableListOf<String>()
        override val isReady = true
        override fun speak(text: String) { spoken += text }
        override fun shutdown() {}
    }

    private val clipText = "آفرین! درست بود"
    private val played = mutableListOf<String>()
    private val tts = FakeTts()
    private var allowFallback = true
    private var ttsCreated = 0

    private fun engine() = BundledClipEngine(
        hasClip = { it == SpeechClipKey.of(clipText) },
        playClip = { played += it },
        stopClip = {},
        fallbackAllowed = { allowFallback },
        fallbackProvider = { ttsCreated++; tts },
    )

    @Test
    fun knownTextPlaysBundledClipNotTts() {
        val e = engine()
        e.speak(clipText)
        assertEquals(listOf(SpeechClipKey.of(clipText)), played)
        assertEquals("CLIP", e.lastRoute)
        assertTrue(tts.spoken.isEmpty())
        assertEquals(0, ttsCreated)
    }

    @Test
    fun unknownTextUsesTtsOnlyWhenFallbackAllowed() {
        val e = engine()
        e.speak("متن بدون فایل")
        assertEquals("TTS", e.lastRoute)
        assertEquals(listOf("متن بدون فایل"), tts.spoken)
        allowFallback = false
        e.speak("متن دیگر")
        assertEquals("NONE", e.lastRoute)
        assertEquals(1, tts.spoken.size)
    }
}
