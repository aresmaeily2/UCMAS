package ir.abacus.kids.media

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.File

/**
 * WS4 (G36): قرارداد مانیفست رسانه (docs/MEDIA-MANIFEST.md) و راستی‌آزمایی SHA-256.
 * آزمون JVM خالص — بدون Android.
 */
class MediaManifestTest {

    private val validSha = "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855"

    private fun entryJson(
        lessonId: String = "lesson_l0_v1",
        file: String = "lessons/L0/lesson_l0_v1.mp4",
        sha: String = validSha,
        duration: Long = 184000,
        subtitles: String? = "lessons/L0/lesson_l0_v1.fa.vtt",
        extra: String = "",
    ): String {
        val subs = if (subtitles == null) "" else ",\"subtitles\":\"$subtitles\""
        return "{\"lessonId\":\"$lessonId\",\"version\":1,\"file\":\"$file\",\"sha256\":\"$sha\"," +
            "\"durationMs\":$duration$subs$extra}"
    }

    private fun manifest(vararg entries: String, schema: Int = 1) =
        "{\"schemaVersion\":$schema,\"manifestVersion\":\"t\",\"videos\":[${entries.joinToString(",")}]}"

    private fun assertRejected(text: String, why: String) {
        try {
            MediaManifestParser.parse(text)
            fail("باید رد می‌شد: $why")
        } catch (e: MediaManifestException) {
            // انتظار
        }
    }

    @Test
    fun validManifestParsesAndFindsLesson() {
        val m = MediaManifestParser.parse(
            manifest(entryJson(extra = ",\"thumbnail\":\"lessons/L0/t.webp\",\"codec\":\"h264\"")),
        )
        assertEquals(1, m.schemaVersion)
        val e = m.entryFor("lesson_l0_v1")
        assertNotNull(e)
        assertEquals("lessons/L0/lesson_l0_v1.mp4", e!!.file)
        assertEquals(184000L, e.durationMs)
        assertEquals("fa", e.subtitleLanguage)
        assertEquals("lessons/L0/t.webp", e.thumbnail)
        assertNull("درسی که در مانیفست نیست باید null بدهد (حالت «به‌زودی»)", m.entryFor("lesson_l1_v1"))
    }

    @Test
    fun emptyManifestMeansNoVideoForAnyLesson() {
        val m = MediaManifestParser.parse(manifest())
        assertTrue(m.videos.isEmpty())
        assertNull(m.entryFor("lesson_l0_v1"))
    }

    @Test
    fun invalidManifestsAreRejected() {
        assertRejected("{not json", "JSON خراب")
        assertRejected(manifest(entryJson(), schema = 2), "schemaVersion ناشناخته")
        assertRejected(manifest(entryJson(sha = "abc")), "sha256 کوتاه")
        assertRejected(manifest(entryJson(sha = "z".repeat(64))), "sha256 غیرهگز")
        assertRejected(manifest(entryJson(subtitles = null)), "بدون زیرنویس فارسی")
        assertRejected(manifest(entryJson(subtitles = "lessons/L0/a.srt")), "زیرنویس غیر VTT")
        assertRejected(manifest(entryJson(file = "../secret.mp4")), "پیمایش مسیر")
        assertRejected(manifest(entryJson(file = "/sdcard/x.mp4")), "مسیر مطلق")
        assertRejected(manifest(entryJson(file = "https://example.com/x.mp4")), "URL شبکه")
        assertRejected(manifest(entryJson(file = "lessons/L0/x.avi")), "پسوند پشتیبانی‌نشده")
        assertRejected(manifest(entryJson(duration = 0)), "مدت صفر")
        assertRejected(manifest(entryJson(lessonId = "")), "lessonId خالی")
        assertRejected(manifest(entryJson(), entryJson()), "lessonId تکراری")
    }

    @Test
    fun safeRelativePathRules() {
        assertTrue(MediaManifestParser.isSafeRelativePath("lessons/L0/a.mp4"))
        assertFalse(MediaManifestParser.isSafeRelativePath("lessons/../a.mp4"))
        assertFalse(MediaManifestParser.isSafeRelativePath("lessons//a.mp4"))
        assertFalse(MediaManifestParser.isSafeRelativePath("lessons\\a.mp4"))
        assertFalse(MediaManifestParser.isSafeRelativePath(""))
    }

    @Test
    fun sha256KnownVectorsAndMismatch() {
        assertEquals(validSha, Sha256.hex(ByteArrayInputStream(ByteArray(0))))
        assertEquals(
            "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
            Sha256.hex(ByteArrayInputStream("abc".toByteArray(Charsets.US_ASCII))),
        )
        assertTrue(
            "مقایسه باید به بزرگی/کوچکی حروف حساس نباشد",
            Sha256.matches(ByteArrayInputStream("abc".toByteArray()), "BA7816BF8F01CFEA414140DE5DAE2223B00361A396177A9CB410FF61F20015AD"),
        )
        assertFalse(
            "فایل تغییرکرده نباید با checksum قبلی بخواند (پخش ممنوع)",
            Sha256.matches(ByteArrayInputStream("abd".toByteArray()), "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad"),
        )
    }

    @Test
    fun sha256StreamsLargeInputAcrossBufferBoundary() {
        val tmp = File.createTempFile("ws4-media", ".mp4")
        try {
            val bytes = ByteArray(200_003) { (it % 251).toByte() }
            tmp.writeBytes(bytes)
            val expected = java.security.MessageDigest.getInstance("SHA-256").digest(bytes)
                .joinToString("") { "%02x".format(it.toInt() and 0xFF) }
            assertEquals(expected, Sha256.hex(tmp.inputStream()))
        } finally {
            tmp.delete()
        }
    }

    /**
     * مانیفست همراه بسته باید معتبر باشد و هیچ ویدئوی «جانشین»/بی‌صاحب در assets/media نباشد:
     * هر فایل ویدئو باید ورودی مانیفست با checksum درست داشته باشد، و هر lessonId باید در curriculum باشد.
     */
    @Test
    fun bundledManifestIsValidAndHasNoPlaceholderVideos() {
        val mediaDir = File("src/main/assets/media")
        val manifestFile = File(mediaDir, "media-manifest.json")
        assertTrue("مانیفست رسانهٔ همراه بسته وجود ندارد", manifestFile.exists())
        val m = MediaManifestParser.parse(manifestFile.readText())

        val curriculum = File("src/main/assets/curriculum/mvp_curriculum_v1.json").readText()
        val lessonIds = Regex("\"id\"\\s*:\\s*\"(lesson_[a-z0-9_]+)\"").findAll(curriculum).map { it.groupValues[1] }.toSet()
        assertTrue("شناسه درس‌ها از curriculum خوانده نشد", lessonIds.isNotEmpty())

        m.videos.forEach { v ->
            assertTrue("lessonId ناشناخته در مانیفست: ${v.lessonId}", v.lessonId in lessonIds)
            val f = File(mediaDir, v.file)
            if (f.exists()) {
                assertTrue("checksum ویدئوی همراه بسته نمی‌خواند: ${v.file}", Sha256.matches(f.inputStream(), v.sha256))
                assertTrue("زیرنویس ویدئوی همراه بسته نیست: ${v.subtitles}", File(mediaDir, v.subtitles!!).exists())
            }
        }
        val declared = m.videos.map { File(mediaDir, it.file).canonicalPath }.toSet()
        val videoFiles = mediaDir.walkTopDown()
            .filter { it.isFile && it.extension.lowercase() in setOf("mp4", "webm", "mkv", "mov") }
            .toList()
        videoFiles.forEach { vf ->
            assertTrue("ویدئوی بدون ورودی مانیفست (جانشین ممنوع): ${vf.path}", vf.canonicalPath in declared)
        }
    }
}
