package ir.abacus.kids

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import ir.abacus.kids.domain.studio.AbacusStudioScript
import ir.abacus.kids.ui.studio.AbacusStudioScreen
import ir.abacus.kids.ui.studio.StudioPresets
import ir.abacus.kids.ui.theme.UcmasTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * G55 (۲۰۲۶-۱۲-۱۴) — استودیوی چرتکه روی شبیه‌ساز:
 * عدد نمایش‌داده‌شده در هر گام همان قاب موتور است؛ بعدی/قبلی/از اول/پخش تا انتها؛
 * بیشینهٔ بزرگ‌نمایی و چرخش بدون بیرون‌زدن از قاب؛ نمای ساده (دوبعدی)؛ ۴ عرض نمایشگر با تصویر.
 */
@RunWith(AndroidJUnit4::class)
class AbacusStudioInstrumentedTest {

    @get:Rule
    val rule = createComposeRule()

    private var width by mutableStateOf(392)

    private fun setStudio(reduceMotion: Boolean = false) {
        rule.setContent {
            UcmasTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Surface {
                        Box(modifier = Modifier.width(width.dp).testTag("studio_frame")) {
                            AbacusStudioScreen(reduceMotion = reduceMotion, onBack = {})
                        }
                    }
                }
            }
        }
    }

    private fun text(tag: String): String =
        rule.onNodeWithTag(tag, useUnmergedTree = true).fetchSemanticsNode()
            .config.getOrNull(SemanticsProperties.Text)?.joinToString("") ?: ""

    private fun click(tag: String) {
        rule.onNodeWithTag(tag).performScrollTo().performClick()
        rule.waitForIdle()
    }

    @Test
    fun s01_valueMatchesEngineAtEveryStep_nextPrevReset() {
        setStudio()
        val (s, o, add) = StudioPresets[1]
        val script = AbacusStudioScript.build(s, o, add)
        assertTrue(text("studio_value").contains(AbacusStudioScript.fa(script.frames[0].value)))
        for (i in 1..script.lastIndex) {
            click("studio_next")
            val v = text("studio_value")
            assertTrue("گام $i: $v", v.contains(AbacusStudioScript.fa(script.frames[i].value)))
            assertTrue(v.contains(AbacusStudioScript.fa(script.frames[i - 1].value)))
        }
        // در انتها «بعدی» از آخرین قاب جلوتر نمی‌رود
        click("studio_next")
        assertTrue(text("studio_value").contains(AbacusStudioScript.fa(script.expected)))
        click("studio_prev")
        assertTrue(text("studio_value").contains(AbacusStudioScript.fa(script.frames[script.lastIndex - 1].value)))
        click("studio_reset")
        assertTrue(text("studio_value").contains(AbacusStudioScript.fa(s)))
        // توضیح TalkBack ناحیهٔ چرتکه عدد جاری را می‌گوید
        val cd = rule.onNodeWithTag("studio_stage").fetchSemanticsNode().config.getOrNull(SemanticsProperties.ContentDescription)?.joinToString() ?: ""
        assertTrue(cd, cd.contains(AbacusStudioScript.fa(s)))
    }

    @Test
    fun s02_playRunsToTheEndAndStops_subtractionPreset() {
        setStudio(reduceMotion = false)
        click("studio_preset_4") // ۱۱ − ۴
        val (s, o, add) = StudioPresets[4]
        val script = AbacusStudioScript.build(s, o, add)
        click("studio_play")
        rule.mainClock.autoAdvance = true
        rule.waitUntil(timeoutMillis = 20_000) { text("studio_step").contains(AbacusStudioScript.fa(script.lastIndex.toLong()) + " از") }
        assertTrue(text("studio_value").contains(AbacusStudioScript.fa(script.expected)))
        // پس از پایان، دکمه دوباره «پخش» است (توقف خودکار؛ بدون حلقهٔ بی‌پایان)
        val playLabel = text("studio_play").ifEmpty {
            rule.onNodeWithTag("studio_play", useUnmergedTree = false).fetchSemanticsNode().config
                .getOrNull(SemanticsProperties.Text)?.joinToString("") ?: ""
        }
        assertEquals("پخش", playLabel)
    }

    @Test
    fun s03_maxZoomAndTilt_noClipping_simpleView_fourWidths() {
        setStudio()
        val dir = File(InstrumentationRegistry.getInstrumentation().targetContext.filesDir, "screenshots").apply { mkdirs() }
        val problems = mutableListOf<String>()
        for (w in listOf(320, 340, 360, 392)) {
            rule.runOnIdle { width = w }
            rule.waitForIdle()
            click("studio_view_reset")
            repeat(6) { click("studio_zoom_in") }
            repeat(3) { click("studio_rotate") }
            val stage = rule.onNodeWithTag("studio_frame").fetchSemanticsNode().boundsInRoot
            val abacus = rule.onNodeWithTag("studio_abacus", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
            if (abacus.left < stage.left - 1f || abacus.right > stage.right + 1f) problems += "w$w: abacus $abacus outside $stage"
            rule.onNodeWithTag("studio_stage").performScrollTo()
            val bmp = rule.onNodeWithTag("studio_stage").captureToImage().asAndroidBitmap()
            File(dir, "studio-w$w.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
        // نمای ساده: دکمهٔ چرخش پنهان می‌شود
        click("studio_simple_view")
        assertTrue(
            "در نمای ساده دکمهٔ چرخاندن نباید باشد",
            rule.onAllNodesWithTagCount("studio_rotate") == 0,
        )
        assertTrue("بیرون‌زدگی:\n" + problems.joinToString("\n"), problems.isEmpty())
    }

    private fun androidx.compose.ui.test.junit4.ComposeContentTestRule.onAllNodesWithTagCount(tag: String): Int =
        onAllNodes(androidx.compose.ui.test.hasTestTag(tag)).fetchSemanticsNodes().size
}
