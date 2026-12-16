package ir.abacus.kids.domain.audio

import org.junit.Assert.assertEquals
import org.junit.Test

class SpeechClipKeyTest {
    @Test
    fun keyMatchesBuildScript() {
        // مقدار مرجع با python3 hashlib.sha1 روی همین متن ساخته شده است
        assertEquals(REF, SpeechClipKey.of("آفرین! درست بود"))
        assertEquals(REF, SpeechClipKey.of("  آفرین!   درست\nبود "))
    }

    private companion object {
        const val REF = "dd651eac0e91dfd4"
    }
}
