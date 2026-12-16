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
import android.graphics.ImageFormat
import android.media.ImageReader
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import androidx.media3.common.C
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.text.CueGroup
import androidx.media3.exoplayer.ExoPlayer
import ir.abacus.kids.ui.video.applyLessonTrackPreferences
import ir.abacus.kids.ui.video.lessonMediaItem
import java.io.File
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.atomic.AtomicReference

/**
 * WS4 — آزمون‌های روی دستگاه برای ویدئوی درس، هانا و جایگزین نوشتاری گوینده.
 *  t01 — درس بدون ویدئو: حالت صادقانهٔ «ویدئوی این درس به‌زودی» + هانا + بدون کنترل پخش
 *  t02 — مانیفست واقعی همراه بسته: هیچ درسی خطای مانیفست/فایل/checksum ندارد
 *  t03 — checksum نادرست ⇒ ChecksumMismatch و صفحهٔ خطا بدون پخش؛ checksum درست ⇒ Ready
 *  t04 — هانا با هر حالت چهره و CD فارسی دقیق رندر می‌شود
 *  t05 — نبود صدای فارسی: متن جایگزین موجود + پیام ملایم + صورت نوشتاری دیده می‌شود
 *  t06 — ویدئوی واقعی L0 از assets (آفلاین) با همان MediaItem صفحهٔ ویدئو پخش می‌شود:
 *        STATE_READY + isPlaying + نخستین فریم واقعاً decode و روی Surface رندر می‌شود +
 *        موقعیت ≥ ۲ ثانیه پیش می‌رود + زیرنویس فارسی WebVTT انتخاب و cue فارسی دریافت می‌شود؛
 *        هیچ PlaybackException ای مجاز نیست.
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
        val lessonIds = (0..7).map { "lesson_l${it}_v1" }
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

    @Test
    fun t06_bundledL0Video_playsOfflineFromAssets_withPersianSubtitles() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        // مانیفست داخلی آزمون t03 نباید جای مانیفست همراه بسته را بگیرد
        File(context.filesDir, "media/${LessonMediaRepository.MANIFEST_NAME}").delete()
        val ready = runBlocking { LessonMediaRepository(context).resolve("lesson_l0_v1") }
        assertTrue("ویدئوی L0 همراه بسته باید Ready (checksum درست) باشد: $ready", ready is VideoResolution.Ready)
        ready as VideoResolution.Ready
        assertEquals("asset", ready.videoUri.scheme)
        assertTrue("نسخهٔ ۴۸۰p همراه بسته باید پخش شود: ${ready.entry.file}", ready.entry.file.endsWith("_480p.mp4"))
        assertEquals("fa", ready.entry.subtitleLanguage)
        val vttText = context.assets.open("media/${ready.entry.subtitles}").bufferedReader().use { it.readText() }
        assertTrue("فایل زیرنویس WebVTT نیست", vttText.startsWith("WEBVTT"))
        assertTrue("زیرنویس فارسی نیست", vttText.contains("هانا"))

        // Surface واقعی برای خروجی decoder (بدون Surface، رندرر ویدئو اصلاً decode نمی‌کند)
        val frameThread = HandlerThread("ws4-frames").apply { start() }
        val format = if (Build.VERSION.SDK_INT >= 29) ImageFormat.PRIVATE else ImageFormat.YUV_420_888
        val reader = ImageReader.newInstance(854, 480, format, 4)
        val decodedFrames = AtomicInteger(0)
        reader.setOnImageAvailableListener({ r ->
            r.acquireLatestImage()?.let { decodedFrames.incrementAndGet(); it.close() }
        }, Handler(frameThread.looper))

        val playerRef = AtomicReference<ExoPlayer>()
        val reachedReady = AtomicBoolean(false)
        val wasPlaying = AtomicBoolean(false)
        val firstFrameRendered = AtomicBoolean(false)
        val error = AtomicReference<PlaybackException?>(null)
        val cueTexts = CopyOnWriteArrayList<String>()
        val positionMs = AtomicLong(0L)
        val textSelectedFa = AtomicBoolean(false)
        val hasAudioTrack = AtomicBoolean(false)
        val hasVideoTrack = AtomicBoolean(false)

        try {
            instrumentation.runOnMainSync {
                val player = ExoPlayer.Builder(context).build()
                playerRef.set(player)
                player.addListener(object : Player.Listener {
                    override fun onPlaybackStateChanged(playbackState: Int) {
                        if (playbackState == Player.STATE_READY) reachedReady.set(true)
                    }

                    override fun onIsPlayingChanged(isPlaying: Boolean) {
                        if (isPlaying) wasPlaying.set(true)
                    }

                    override fun onRenderedFirstFrame() {
                        firstFrameRendered.set(true)
                    }

                    override fun onPlayerError(e: PlaybackException) {
                        error.set(e)
                    }

                    override fun onCues(cueGroup: CueGroup) {
                        cueGroup.cues.mapNotNull { it.text?.toString() }.filter { it.isNotBlank() }.forEach { cueTexts += it }
                    }

                    override fun onTracksChanged(tracks: androidx.media3.common.Tracks) {
                        tracks.groups.forEach { g ->
                            when (g.type) {
                                C.TRACK_TYPE_TEXT -> if (g.isSelected && (0 until g.length).any {
                                        g.getTrackFormat(it).language?.startsWith("fa") == true
                                    }
                                ) textSelectedFa.set(true)
                                C.TRACK_TYPE_AUDIO -> if (g.isSupported) hasAudioTrack.set(true)
                                C.TRACK_TYPE_VIDEO -> if (g.isSupported && g.isSelected) hasVideoTrack.set(true)
                            }
                        }
                    }
                })
                player.volume = 0f // بی‌صدا روی شبیه‌ساز؛ مسیر صوتی همچنان فعال و پخش می‌شود
                player.setVideoSurface(reader.surface)
                player.applyLessonTrackPreferences(ready.entry.subtitleLanguage)
                player.setMediaItem(lessonMediaItem(ready))
                player.prepare()
                player.play()
            }

            // تا ۳۰ ثانیه: باید ≥ ۲ ثانیه پخش واقعی + نخستین cue فارسی (۰۰:۰۲٫۶) دیده شود
            val deadline = System.currentTimeMillis() + 30_000
            while (System.currentTimeMillis() < deadline && error.get() == null) {
                instrumentation.runOnMainSync { positionMs.set(playerRef.get().currentPosition) }
                if (positionMs.get() >= 3_200 && cueTexts.isNotEmpty() && firstFrameRendered.get()) break
                Thread.sleep(200)
            }
            val err = error.get()
            assertTrue("خطای پخش: ${err?.errorCodeName} ${err?.message} ${err?.cause}", err == null)
            assertTrue("بازیکن به STATE_READY نرسید", reachedReady.get())
            assertTrue("بازیکن هرگز isPlaying نشد", wasPlaying.get())
            assertTrue("مسیر ویدئو انتخاب/پشتیبانی نشد", hasVideoTrack.get())
            assertTrue("مسیر صوتی AAC در فایل شناسایی نشد", hasAudioTrack.get())
            assertTrue("هیچ فریم ویدئویی روی Surface رندر نشد", firstFrameRendered.get())
            assertTrue("decoder هیچ فریمی به Surface تحویل نداد", decodedFrames.get() > 0)
            assertTrue("پخش کمتر از ۲ ثانیه پیش رفت: ${positionMs.get()}ms", positionMs.get() >= 2_000)
            assertTrue("مسیر زیرنویس فارسی انتخاب نشد", textSelectedFa.get())
            assertTrue("هیچ cue زیرنویسی دریافت نشد", cueTexts.isNotEmpty())
            assertTrue(
                "cue دریافتی فارسی نیست: $cueTexts",
                cueTexts.any { t -> t.any { it in '\u0600'..'\u06FF' } },
            )
            android.util.Log.i(
                "UcmasMedia",
                "WS4-PLAYBACK-REPORT position=${positionMs.get()}ms frames=${decodedFrames.get()} cues=${cueTexts.take(2)}",
            )
        } finally {
            instrumentation.runOnMainSync { playerRef.get()?.release() }
            reader.close()
            frameThread.quitSafely()
        }
    }
}
