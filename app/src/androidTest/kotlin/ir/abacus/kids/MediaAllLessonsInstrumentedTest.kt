package ir.abacus.kids

import android.content.Context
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
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import ir.abacus.kids.media.LessonMediaRepository
import ir.abacus.kids.media.VideoResolution
import ir.abacus.kids.ui.video.applyLessonTrackPreferences
import ir.abacus.kids.ui.video.lessonMediaItem
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.atomic.AtomicReference

/**
 * MEDIA-QA (مأموریت نهایی ۲۰۲۶-۱۲، فاز سوم): هر شش ویدئوی همراه بسته (L0..L5) از assets و بدون شبکه
 * با checksum درست Ready می‌شوند، در Media3 واقعاً decode و پخش می‌شوند و زیرنویس فارسی‌شان cue می‌دهد.
 * (Ws4FeatureInstrumentedTest.t06 فقط L0 را پوشش می‌داد.)
 */
@RunWith(AndroidJUnit4::class)
class MediaAllLessonsInstrumentedTest {
    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun m01_allSixBundledLessons_resolveReady_andPlayOfflineWithPersianCues() {
        File(context.filesDir, "media/${LessonMediaRepository.MANIFEST_NAME}").delete()
        val lessons = (0..7).map { "lesson_l${it}_v1" }
        val report = StringBuilder()
        for (lessonId in lessons) {
            val ready = runBlocking { LessonMediaRepository(context).resolve(lessonId) }
            assertTrue("$lessonId باید Ready (checksum درست) باشد: $ready", ready is VideoResolution.Ready)
            ready as VideoResolution.Ready
            assertEquals("asset", ready.videoUri.scheme)
            assertEquals("fa", ready.entry.subtitleLanguage)
            val r = playFirstSeconds(ready)
            report.append("$lessonId pos=${r.positionMs} frames=${r.frames} cues=${r.cues} | ")
        }
        android.util.Log.i("UcmasMedia", "MEDIA-ALL-REPORT $report")
    }

    private data class PlayResult(val positionMs: Long, val frames: Int, val cues: Int)

    private fun playFirstSeconds(ready: VideoResolution.Ready): PlayResult {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val frameThread = HandlerThread("media-all-frames").apply { start() }
        val format = if (Build.VERSION.SDK_INT >= 29) ImageFormat.PRIVATE else ImageFormat.YUV_420_888
        val reader = ImageReader.newInstance(1280, 720, format, 4)
        val frames = AtomicInteger(0)
        reader.setOnImageAvailableListener({ rd ->
            rd.acquireLatestImage()?.let { frames.incrementAndGet(); it.close() }
        }, Handler(frameThread.looper))
        val playerRef = AtomicReference<ExoPlayer>()
        val firstFrame = AtomicBoolean(false)
        val error = AtomicReference<PlaybackException?>(null)
        val cues = CopyOnWriteArrayList<String>()
        val hasAudio = AtomicBoolean(false)
        val position = AtomicLong(0L)
        try {
            instrumentation.runOnMainSync {
                val player = ExoPlayer.Builder(context).build()
                playerRef.set(player)
                player.addListener(object : Player.Listener {
                    override fun onRenderedFirstFrame() { firstFrame.set(true) }
                    override fun onPlayerError(e: PlaybackException) { error.set(e) }
                    override fun onCues(cueGroup: CueGroup) {
                        cueGroup.cues.mapNotNull { it.text?.toString() }.filter { it.isNotBlank() }.forEach { cues += it }
                    }
                    override fun onTracksChanged(tracks: androidx.media3.common.Tracks) {
                        tracks.groups.forEach { g -> if (g.type == C.TRACK_TYPE_AUDIO && g.isSupported) hasAudio.set(true) }
                    }
                })
                player.volume = 0f
                player.setVideoSurface(reader.surface)
                player.applyLessonTrackPreferences(ready.entry.subtitleLanguage)
                player.setMediaItem(lessonMediaItem(ready))
                player.prepare()
                player.play()
            }
            val deadline = System.currentTimeMillis() + 30_000
            while (System.currentTimeMillis() < deadline && error.get() == null) {
                instrumentation.runOnMainSync { position.set(playerRef.get().currentPosition) }
                if (position.get() >= 3_500 && cues.isNotEmpty() && firstFrame.get()) break
                Thread.sleep(200)
            }
            val id = ready.entry.file
            val err = error.get()
            assertTrue("$id خطای پخش: ${err?.errorCodeName} ${err?.message}", err == null)
            assertTrue("$id: هیچ فریمی رندر نشد", firstFrame.get() && frames.get() > 0)
            assertTrue("$id: مسیر صوتی AAC شناسایی نشد", hasAudio.get())
            assertTrue("$id: پخش کمتر از ۲ ثانیه پیش رفت (${position.get()}ms)", position.get() >= 2_000)
            assertTrue("$id: cue فارسی دریافت نشد: $cues", cues.any { t -> t.any { it in '\u0600'..'\u06FF' } })
            return PlayResult(position.get(), frames.get(), cues.size)
        } finally {
            instrumentation.runOnMainSync { playerRef.get()?.release() }
            reader.close()
            frameThread.quitSafely()
        }
    }
}
