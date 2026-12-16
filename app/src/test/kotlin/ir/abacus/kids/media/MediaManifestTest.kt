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
 * WS4 (G36): قرارداد مانیفست رسانه (docs/MEDIA-MANIFEST.md — همان قالب video-factory/media-manifest.json)
 * و راستی‌آزمایی SHA-256. آزمون JVM خالص — بدون Android.
 */
class MediaManifestTest {

    private val validSha = "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855"
    private val otherSha = "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad"

    private fun variant(file: String, sha: String = validSha, duration: Long = 120533) =
        "{\"file\":\"$file\",\"sha256\":\"$sha\",\"durationMs\":$duration,\"codec\":\"h264\"}"

    private fun lessonJson(
        lessonId: String = "lesson_l0_v1",
        variants: String = "\"master\":${variant("out/L0/a_1080p.mp4", otherSha, 120524)}," +
            "\"mobile\":${variant("out/L0/a_720p.mp4")}",
        subtitles: String = "{\"file\":\"out/L0/a.fa.srt\",\"format\":\"srt\",\"lang\":\"fa\"}," +
            "{\"file\":\"out/L0/a.fa.vtt\",\"format\":\"webvtt\",\"lang\":\"fa\",\"sha256\":\"$otherSha\"}",
        extra: String = ",\"thumbnail\":{\"file\":\"out/L0/a_thumb.webp\"}",
        version: Int = 1,
    ): String = "{\"lessonId\":\"$lessonId\",\"lessonVersion\":$version,\"assetVersion\":\"1.0.0\"," +
        "\"variants\":{$variants},\"subtitles\":[$subtitles]$extra}"

    private fun manifest(vararg lessons: String, schema: Int = 1) =
        "{\"schemaVersion\":$schema,\"assetVersion\":\"t\",\"lessons\":[${lessons.joinToString(",")}]}"

    private fun assertRejected(text: String, why: String) {
        try {
            MediaManifestParser.parse(text)
            fail("باید رد می‌شد: $why")
        } catch (e: MediaManifestException) {
            // انتظار
        }
    }

    @Test
    fun validManifestSelectsMobileVariantAndPersianVtt() {
        val m = MediaManifestParser.parse(manifest(lessonJson()))
        val e = m.entryFor("lesson_l0_v1")
        assertNotNull(e)
        assertEquals("نسخهٔ mobile (۷۲۰p) باید برای گوشی برگزیده شود", "out/L0/a_720p.mp4", e!!.file)
        assertEquals(validSha, e.sha256)
        assertEquals(120533L, e.durationMs)
        assertEquals("out/L0/a.fa.vtt", e.subtitles)
        assertEquals(otherSha, e.subtitleSha256)
        assertEquals("fa", e.subtitleLanguage)
        assertEquals("out/L0/a_thumb.webp", e.thumbnail)
        assertEquals(1, e.version)
        assertNull("درسی که در مانیفست نیست باید null بدهد (حالت «به‌زودی»)", m.entryFor("lesson_l1_v1"))
    }

    @Test
    fun masterIsUsedWhenNoMobileVariant() {
        val m = MediaManifestParser.parse(manifest(lessonJson(variants = "\"master\":${variant("out/L0/m.mp4")}")))
        assertEquals("out/L0/m.mp4", m.entryFor("lesson_l0_v1")!!.file)
    }

    @Test
    fun emptyManifestMeansNoVideoForAnyLesson() {
        val m = MediaManifestParser.parse(manifest())
        assertTrue(m.lessons.isEmpty())
        assertNull(m.entryFor("lesson_l0_v1"))
    }

    @Test
    fun invalidManifestsAreRejected() {
        assertRejected("{not json", "JSON خراب")
        assertRejected(manifest(lessonJson(), schema = 2), "schemaVersion ناشناخته")
        assertRejected(manifest(lessonJson(variants = "\"mobile\":${variant("out/a.mp4", sha = "abc")}")), "sha256 کوتاه")
        assertRejected(manifest(lessonJson(variants = "\"mobile\":${variant("out/a.mp4", sha = "z".repeat(64))}")), "sha256 غیرهگز")
        assertRejected(
            manifest(lessonJson(subtitles = "{\"file\":\"out/a.fa.srt\",\"format\":\"srt\",\"lang\":\"fa\"}")),
            "بدون زیرنویس فارسی WebVTT",
        )
        assertRejected(
            manifest(lessonJson(subtitles = "{\"file\":\"out/a.en.vtt\",\"format\":\"webvtt\",\"lang\":\"en\"}")),
            "زیرنویس غیرفارسی",
        )
        assertRejected(manifest(lessonJson(variants = "\"mobile\":${variant("../secret.mp4")}")), "پیمایش مسیر")
        assertRejected(manifest(lessonJson(variants = "\"mobile\":${variant("/sdcard/x.mp4")}")), "مسیر مطلق")
        assertRejected(manifest(lessonJson(variants = "\"mobile\":${variant("https://example.com/x.mp4")}")), "URL شبکه")
        assertRejected(manifest(lessonJson(variants = "\"mobile\":${variant("out/x.avi")}")), "پسوند پشتیبانی‌نشده")
        assertRejected(manifest(lessonJson(variants = "\"mobile\":${variant("out/x.mp4", duration = 0)}")), "مدت صفر")
        assertRejected(manifest(lessonJson(variants = "\"hd\":${variant("out/x.mp4")}")), "بدون نسخهٔ mobile/master")
        assertRejected(manifest(lessonJson(lessonId = "")), "lessonId خالی")
        assertRejected(manifest(lessonJson(version = 0)), "lessonVersion صفر")
        assertRejected(manifest(lessonJson(), lessonJson()), "lessonId تکراری")
    }

    @Test
    fun safeRelativePathRules() {
        assertTrue(MediaManifestParser.isSafeRelativePath("out/L0/a.mp4"))
        assertFalse(MediaManifestParser.isSafeRelativePath("out/../a.mp4"))
        assertFalse(MediaManifestParser.isSafeRelativePath("out//a.mp4"))
        assertFalse(MediaManifestParser.isSafeRelativePath("out\\a.mp4"))
        assertFalse(MediaManifestParser.isSafeRelativePath(""))
    }

    @Test
    fun sha256KnownVectorsAndMismatch() {
        assertEquals(validSha, Sha256.hex(ByteArrayInputStream(ByteArray(0))))
        assertEquals(otherSha, Sha256.hex(ByteArrayInputStream("abc".toByteArray(Charsets.US_ASCII))))
        assertTrue(
            "مقایسه باید به بزرگی/کوچکی حروف حساس نباشد",
            Sha256.matches(ByteArrayInputStream("abc".toByteArray()), otherSha.uppercase()),
        )
        assertFalse(
            "فایل تغییرکرده نباید با checksum قبلی بخواند (پخش ممنوع)",
            Sha256.matches(ByteArrayInputStream("abd".toByteArray()), otherSha),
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
     * سازگاری با خروجی واقعی کارخانهٔ ویدئو (WS3): نسخهٔ عکس‌برداری‌شده از
     * video-factory/media-manifest.json باید بی‌خطا تجزیه شود و برای هر ۸ درس curriculum
     * نسخهٔ mobile + زیرنویس فارسی VTT برگزیند.
     */
    @Test
    fun videoFactoryManifestSnapshotParsesForAllCurriculumLessons() {
        val text = javaClass.classLoader!!.getResource("media/video-factory-media-manifest.json")!!.readText()
        val m = MediaManifestParser.parse(text)
        val curriculum = File("src/main/assets/curriculum/mvp_curriculum_v1.json").readText()
        val lessonIds = Regex("\"id\"\\s*:\\s*\"(lesson_[a-z0-9_]+)\"").findAll(curriculum).map { it.groupValues[1] }.toList()
        assertEquals(8, lessonIds.size)
        lessonIds.forEach { id ->
            val e = m.entryFor(id)
            assertNotNull("کارخانهٔ ویدئو برای $id ورودی قابل پخش ندارد", e)
            assertTrue("نسخهٔ mobile باید برگزیده شود: ${e!!.file}", e.file.endsWith("_720p.mp4"))
            assertTrue(e.subtitles.endsWith(".fa.vtt"))
            assertNotNull("checksum زیرنویس VTT باید موجود باشد", e.subtitleSha256)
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

        val declared = mutableSetOf<String>()
        m.lessons.forEach { l ->
            assertTrue("lessonId ناشناخته در مانیفست: ${l.lessonId}", l.lessonId in lessonIds)
            l.variants.values.forEach { v ->
                val f = File(mediaDir, v.file)
                declared += f.canonicalPath
                if (f.exists()) {
                    assertTrue("checksum ویدئوی همراه بسته نمی‌خواند: ${v.file}", Sha256.matches(f.inputStream(), v.sha256))
                }
            }
        }
        val videoFiles = mediaDir.walkTopDown()
            .filter { it.isFile && it.extension.lowercase() in setOf("mp4", "webm", "mkv", "mov") }
            .toList()
        videoFiles.forEach { vf ->
            assertTrue("ویدئوی بدون ورودی مانیفست (جانشین ممنوع): ${vf.path}", vf.canonicalPath in declared)
        }
    }
}
