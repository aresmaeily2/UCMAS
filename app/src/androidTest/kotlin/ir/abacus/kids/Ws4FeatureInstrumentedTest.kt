package ir.abacus.kids

import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import ir.abacus.kids.media.LessonMediaRepository
import ir.abacus.kids.media.Sha256
import ir.abacus.kids.media.VideoResolution
import ir.abacus.kids.ui.design.HANA_TEST_TAG
import ir.abacus.kids.ui.design.HanaAvatar
import ir.abacus.kids.ui.design.HanaExpression
import ir.abacus.kids.ui.design.HanaPortrait
import ir.abacus.kids.ui.design.VOICE_FALLBACK_TEST_TAG
import ir.abacus.kids.ui.design.VoiceFallbackNotice
import ir.abacus.kids.ui.theme.UcmasTheme
import ir.abacus.kids.ui.video.LessonVideoScreen
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * WS4 — آزمون‌های روی دستگاه برای ویدئوی درس، هانا و جایگزین نوشتاری گوینده.
 *  t01 — درس بدون ویدئو: حالت صادقانهٔ «ویدئوی این درس به‌زودی» + هانا + بدون کنترل پخش
 *  t02 — مانیفست واقعی همراه بسته: هیچ درسی خطای مانیفست/فایل/checksum ندارد
 *  t03 — checksum نادرست ⇒ ChecksumMismatch و صفحهٔ خطا بدون پخش؛ checksum درست ⇒ Ready
 *  t04 — هانا با هر حالت چهره و CD فارسی دقیق رندر می‌شود
 *  t05 — نبود صدای فارسی: متن جایگزین موجود + پیام ملایم + صورت نوشتاری دیده می‌شود
 */
@RunWith(AndroidJUnit4::class)
class Ws4FeatureInstrumentedTest {

    @get:Rule
    val rule = createComposeRule()

    private val context: Context get() = InstrumentationRegistry.getInstrumentation().targetContext

    private fun cdExists(expected: String): Boolean =
        rule.onAllNodes(SemanticsMatcher("cd==$expected") { node ->
            node.config.getOrNull(SemanticsProperties.ContentDescription)?.any { it == expected } == true
        }, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()

    private fun textExists(text: String): Boolean =
        rule.onAllNodesWithText(text, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()

    private fun waitText(text: String, timeoutMs: Long = 10_000) {
        rule.waitUntil(timeoutMs) { textExists(text) }
    }

    @Test
    fun t01_lessonWithoutVideo_showsHonestComingSoonState_withHana() {
        var closed = false
        rule.setContent {
            UcmasTheme {
                LessonVideoScreen(
                    lessonId = "lesson_l3_v1",
                    lessonTitleFa = "متمم ۵",
                    resolve = { VideoResolution.NoVideo },
                    onClose = { closed = true },
                    emptyStateIllustration = { HanaPortrait(HanaExpression.THINKING, 120.dp) },
                )
            }
        }
        val comingSoon = context.getString(R.string.lesson_video_coming_soon)
        assertEquals("ویدئوی این درس به‌زودی", comingSoon)
        waitText(comingSoon)
        assertTrue("هانا در حالت «به‌زودی» نیست", cdExists(context.getString(R.string.hana_cd_thinking)))
        assertTrue(
            "در نبود ویدئو نباید هیچ کنترل پخشی (ویدئوی جانشین) وجود داشته باشد",
            !cdExists(context.getString(R.string.lesson_video_play_cd)) &&
                !cdExists(context.getString(R.string.lesson_video_pause_cd)),
        )
        assertTrue("دکمهٔ بستن با CD فارسی نیست", cdExists(context.getString(R.string.lesson_video_close_cd)))
        rule.onNodeWithText(context.getString(R.string.lesson_video_back_to_lesson)).performClick()
        rule.waitForIdle()
        assertTrue("بازگشت به درس کار نکرد", closed)
    }

    @Test
    fun t02_bundledManifest_everyCurriculumLessonResolvesHonestly() {
        // مانیفست داخلی آزمون t03 نباید باقی مانده باشد
        File(context.filesDir, "media/${LessonMediaRepository.MANIFEST_NAME}").delete()
        val repo = LessonMediaRepository(context)
        val lessonIds = (0..5).map { "lesson_l${it}_v1" }
        runBlocking {
            lessonIds.forEach { id ->
                val r = repo.resolve(id)
                assertTrue(
                    "درس $id باید «بدون ویدئو» یا «آماده و راستی‌آزمایی‌شده» باشد، نه $r",
                    r is VideoResolution.NoVideo || r is VideoResolution.Ready,
                )
            }
        }
    }

    @Test
    fun t03_checksumMismatch_refusesPlayback_validChecksumIsReady() {
        val mediaDir = File(context.filesDir, LessonMediaRepository.MEDIA_DIR)
        val testDir = File(mediaDir, "ws4test")
        val manifestFile = File(mediaDir, LessonMediaRepository.MANIFEST_NAME)
        try {
            testDir.mkdirs()
            val video = File(testDir, "clip.mp4").apply { writeBytes(ByteArray(4096) { (it % 7).toByte() }) }
            File(testDir, "clip.fa.vtt").writeText("WEBVTT\n\n00:00.000 --> 00:01.000\nسلام\n")
            val goodSha = Sha256.hex(video.inputStream())
            val badSha = "0".repeat(64)

            fun writeManifest(sha: String) = manifestFile.writeText(
                "{\"schemaVersion\":1,\"assetVersion\":\"ws4-test\",\"lessons\":[{" +
                    "\"lessonId\":\"lesson_l0_v1\",\"lessonVersion\":1," +
                    "\"variants\":{\"mobile\":{\"file\":\"ws4test/clip.mp4\",\"sha256\":\"$sha\",\"durationMs\":1000}}," +
                    "\"subtitles\":[{\"file\":\"ws4test/clip.fa.vtt\",\"format\":\"webvtt\",\"lang\":\"fa\"}]}]}",
            )

            val repo = LessonMediaRepository(context)
            writeManifest(badSha)
            val bad = runBlocking { repo.resolve("lesson_l0_v1") }
            assertTrue("checksum نادرست باید ChecksumMismatch بدهد: $bad", bad is VideoResolution.ChecksumMismatch)
            assertTrue(
                "درس دیگر بدون ورودی باید NoVideo بدهد",
                runBlocking { repo.resolve("lesson_l1_v1") } is VideoResolution.NoVideo,
            )

            writeManifest(goodSha)
            val good = runBlocking { repo.resolve("lesson_l0_v1") }
            assertTrue("checksum درست باید Ready بدهد: $good", good is VideoResolution.Ready)

            // صفحهٔ ویدئو با نتیجهٔ ناهمخوان: پیام خطای فارسی و هیچ کنترل پخش
            rule.setContent {
                UcmasTheme {
                    LessonVideoScreen(
                        lessonId = "lesson_l0_v1",
                        lessonTitleFa = "آشنایی با چرتکه",
                        resolve = { bad },
                        onClose = {},
                    )
                }
            }
            waitText(context.getString(R.string.lesson_video_error_corrupt))
            assertTrue(
                "با checksum نادرست نباید کنترل پخش ظاهر شود",
                !cdExists(context.getString(R.string.lesson_video_play_cd)),
            )
        } finally {
            manifestFile.delete()
            testDir.deleteRecursively()
        }
    }

    @Test
    fun t04_hanaRendersEveryExpression_withPersianContentDescription() {
        rule.setContent {
            UcmasTheme {
                Column {
                    HanaExpression.entries.forEach { HanaAvatar(expression = it, size = 56.dp) }
                }
            }
        }
        rule.waitForIdle()
        val hanaNodes = rule.onAllNodes(hasTestTag(HANA_TEST_TAG), useUnmergedTree = true).fetchSemanticsNodes()
        assertEquals("هر حالت هانا باید یک تصویر رندرشده داشته باشد", HanaExpression.entries.size, hanaNodes.size)
        HanaExpression.entries.forEach { e ->
            val cd = context.getString(e.contentDescriptionRes)
            assertTrue("CD فارسی هانا برای $e باید با «هانا» شروع شود: $cd", cd.startsWith("هانا"))
            assertTrue("هانا با CD «$cd» رندر نشد", cdExists(cd))
        }
        hanaNodes.forEach { n ->
            assertTrue("تصویر هانا اندازهٔ صفر دارد", n.size.width > 0 && n.size.height > 0)
        }
    }

    @Test
    fun t05_voiceUnavailable_showsExistingFallbackTextAndWrittenForm() {
        rule.setContent {
            UcmasTheme {
                VoiceFallbackNotice(writtenText = "پنج")
            }
        }
        rule.waitForIdle()
        assertTrue(
            "کارت جایگزین صوتی نمایش داده نشد",
            rule.onAllNodes(hasTestTag(VOICE_FALLBACK_TEST_TAG), useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty(),
        )
        val existingFallback = context.getString(R.string.physical_voice_unavailable)
        assertEquals("گوینده در دسترس نیست؛ صورت نوشتاری سؤال را استفاده کن.", existingFallback)
        assertTrue("متن جایگزین موجود دیده نمی‌شود", textExists(existingFallback))
        assertTrue("پیام ملایم دیده نمی‌شود", textExists(context.getString(R.string.voice_fallback_gentle)))
        assertTrue("صورت نوشتاری دیده نمی‌شود", textExists(context.getString(R.string.voice_fallback_written, "پنج")))
    }
}
