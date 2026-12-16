package ir.abacus.kids.ui.video

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.Lifecycle
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import ir.abacus.kids.R
import ir.abacus.kids.UcmasApplication
import ir.abacus.kids.media.VideoResolution
import ir.abacus.kids.ui.theme.UcmasTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * G38 (۲۰۲۶-۱۲-۱۵) — چرخهٔ عمر ویدئوی درس روی شبیه‌ساز با ExoPlayer واقعی و فایل‌های واقعی assets.
 * چرخش صفحه با StateRestorationTester شبیه‌سازی می‌شود (ذخیره و بازسازی کامل Composition).
 * سرعت پخش تصمیم مالک (D8) است و آزمون نمی‌شود. نتیجهٔ گوشی واقعی جداگانه در REAL-DEVICE-VALIDATION.
 */
@RunWith(AndroidJUnit4::class)
class VideoLifecycleInstrumentedTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val ctx get() = InstrumentationRegistry.getInstrumentation().targetContext
    private val app get() = ctx.applicationContext as UcmasApplication
    private fun s(id: Int) = ctx.getString(id)
    private val lessonId = "lesson_l0_v1"

    private fun main(block: () -> Unit) = InstrumentationRegistry.getInstrumentation().runOnMainSync(block)
    private fun position(): Long { var p = -1L; main { p = LessonPlayerRegistry.current?.currentPosition ?: -1L }; return p }
    private fun playing(): Boolean { var p = false; main { p = LessonPlayerRegistry.current?.isPlaying == true }; return p }

    private fun clickCd(cd: String) = rule.onNode(hasContentDescription(cd)).performClick()
    private fun waitPlaying(want: Boolean, ms: Long = 15_000) = rule.waitUntil(ms) { playing() == want }

    @Test
    fun v01_playPause_rotationKeepsPosition_singlePlayer() {
        val restore = StateRestorationTester(rule)
        restore.setContent {
            UcmasTheme { LessonVideoScreen(lessonId, "آشنایی با چرتکه", resolve = { app.container.lessonMediaRepository.resolve(it) }, onClose = {}) }
        }
        rule.waitUntil(15_000) { LessonPlayerRegistry.current != null }
        LessonPlayerRegistry.resetForTest()
        clickCd(s(R.string.lesson_video_play_cd))
        waitPlaying(true)
        rule.waitUntil(15_000) { position() >= 2_000 }
        clickCd(s(R.string.lesson_video_pause_cd))
        waitPlaying(false)
        Thread.sleep(600) // یک دور نمونه‌برداری موقعیت (۴۰۰ms)
        val before = position()
        assertTrue("موقعیت پیش از چرخش باید > ۰ باشد", before > 1_500)

        restore.emulateSavedInstanceStateRestore() // ≈ چرخش صفحه
        rule.waitUntil(15_000) { LessonPlayerRegistry.current != null && position() > 0 }
        val after = position()
        assertTrue("موقعیت پس از چرخش حفظ نشد: $before → $after", after >= before - 1_000)
        assertFalse("پس از چرخش نباید خودکار پخش شود", playing())
        assertEquals("فقط یک پخش‌کننده زنده", 1, LessonPlayerRegistry.liveCount)
        assertTrue("دو پخش‌کنندهٔ هم‌زمان دیده شد", LessonPlayerRegistry.maxConcurrent <= 1)
    }

    @Test
    fun v02_background_pauses_returnDoesNotAutoplay() {
        rule.setContent {
            UcmasTheme { LessonVideoScreen(lessonId, "آشنایی با چرتکه", resolve = { app.container.lessonMediaRepository.resolve(it) }, onClose = {}) }
        }
        rule.waitUntil(15_000) { LessonPlayerRegistry.current != null }
        clickCd(s(R.string.lesson_video_play_cd))
        waitPlaying(true)
        rule.activityRule.scenario.moveToState(Lifecycle.State.STARTED) // ON_PAUSE ≈ رفتن به پس‌زمینه
        waitPlaying(false)
        rule.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        Thread.sleep(800)
        assertFalse("بازگشت از پس‌زمینه نباید خودکار پخش کند", playing())
    }

    @Test
    fun v03_leavingScreen_releasesPlayer_returnCreatesExactlyOne() {
        var show by mutableStateOf(true)
        rule.setContent {
            UcmasTheme {
                if (show) LessonVideoScreen(lessonId, "آشنایی با چرتکه", resolve = { app.container.lessonMediaRepository.resolve(it) }, onClose = { show = false })
            }
        }
        rule.waitUntil(15_000) { LessonPlayerRegistry.liveCount == 1 }
        clickCd(s(R.string.lesson_video_close_cd)) // بازگشت به درس
        rule.waitUntil(10_000) { LessonPlayerRegistry.liveCount == 0 }
        show = true // ورود دوباره به ویدئوی درس
        rule.waitUntil(15_000) { LessonPlayerRegistry.liveCount == 1 }
        assertEquals(1, LessonPlayerRegistry.liveCount)
    }

    @Test
    fun v04_persianSubtitles_selected_andToggle() {
        rule.setContent {
            UcmasTheme { LessonVideoScreen(lessonId, "آشنایی با چرتکه", resolve = { app.container.lessonMediaRepository.resolve(it) }, onClose = {}) }
        }
        rule.waitUntil(15_000) { LessonPlayerRegistry.current != null }
        var lang: String? = null
        var textDisabled = true
        main {
            val p = LessonPlayerRegistry.current!!
            lang = p.trackSelectionParameters.preferredTextLanguages.firstOrNull()
            textDisabled = p.trackSelectionParameters.disabledTrackTypes.contains(androidx.media3.common.C.TRACK_TYPE_TEXT)
        }
        assertEquals("fa", lang)
        assertFalse(textDisabled)
        clickCd(s(R.string.lesson_video_subtitles_on_cd))
        rule.waitUntil(5_000) { rule.onAllNodes(hasContentDescription(s(R.string.lesson_video_subtitles_off_cd))).fetchSemanticsNodes().isNotEmpty() }
        main { textDisabled = LessonPlayerRegistry.current!!.trackSelectionParameters.disabledTrackTypes.contains(androidx.media3.common.C.TRACK_TYPE_TEXT) }
        assertTrue("خاموش‌کردن زیرنویس اعمال نشد", textDisabled)
    }

    @Test
    fun v05_errors_arePersianAndClosable_noPlayerCreated() {
        val before = LessonPlayerRegistry.liveCount
        rule.setContent {
            UcmasTheme { LessonVideoScreen(lessonId, "آشنایی با چرتکه", resolve = { VideoResolution.ManifestInvalid("injected") }, onClose = {}) }
        }
        rule.waitUntil(10_000) { rule.onAllNodesWithText(s(R.string.lesson_video_error_manifest)).fetchSemanticsNodes().isNotEmpty() }
        rule.onAllNodesWithText(s(R.string.lesson_video_back_to_lesson)).fetchSemanticsNodes().let { assertTrue(it.isNotEmpty()) }
        assertEquals("در حالت خطا پخش‌کننده ساخته نمی‌شود", before, LessonPlayerRegistry.liveCount)
    }
}
