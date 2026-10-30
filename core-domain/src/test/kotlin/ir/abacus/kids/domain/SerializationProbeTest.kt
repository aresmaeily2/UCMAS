package ir.abacus.kids.domain

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertTrue
import org.junit.Test

class SerializationProbeTest {
    // کلاس عمداً بدون @Serializable — رفتار واقعی کامپایل/runtime را می‌سنجد
    data class Unannotated(val id: String, val n: Int)

    @Test
    fun probeUnannotatedEncoding() {
        val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
        val s = json.encodeToString(Unannotated("x", 1))
        assertTrue(s.contains("x"))
    }
}
