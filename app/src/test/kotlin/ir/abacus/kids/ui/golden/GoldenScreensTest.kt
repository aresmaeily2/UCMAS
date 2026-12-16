package ir.abacus.kids.ui.golden

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureRoboImage
import ir.abacus.kids.UcmasApplication
import ir.abacus.kids.domain.abacus.AbacusState
import ir.abacus.kids.domain.curriculum.CpaPictorial
import ir.abacus.kids.ui.abacus.InteractiveAbacusComposable
import ir.abacus.kids.ui.design.SoftCard
import ir.abacus.kids.ui.design.UcmasGhostButton
import ir.abacus.kids.ui.design.UcmasGradientButton
import ir.abacus.kids.ui.lesson.CpaLessonCard
import ir.abacus.kids.ui.lesson.CpaPictorialModel
import ir.abacus.kids.ui.studio.AbacusStudioScreen
import ir.abacus.kids.ui.theme.DefaultUcmasTheme
import ir.abacus.kids.ui.theme.HighContrastDarkTheme
import ir.abacus.kids.ui.theme.HighContrastTheme
import ir.abacus.kids.ui.theme.LocalUcmasSpec
import ir.abacus.kids.ui.theme.UcmasTheme
import ir.abacus.kids.ui.theme.UcmasThemeSpec
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * G11 (۲۰۲۶-۱۲-۱۵) — Golden / pixel-diff با Roborazzi (ADR-18).
 * - ضبط baseline فقط در CI (workflow «Golden record») و ثبت در app/src/test/golden/ با بازبینی PR.
 * - در Android CI مرحلهٔ verifyRoborazziDebug هر تفاوت پیکسلی را شکست‌دهنده می‌کند.
 * - رندرهای شبیه‌ساز PR #14 و #16 (device-capture) دست نخورده‌اند؛ این‌ها مکمل‌اند.
 * محیط: Robolectric با گرافیک بومی، عرض ۳۹۲dp (مانند pixel_5)، چگالی xhdpi.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w392dp-h851dp-xhdpi")
class GoldenScreensTest {

    @get:Rule
    val rule = createComposeRule()

    private val options = RoborazziOptions(compareOptions = RoborazziOptions.CompareOptions(changeThreshold = 0f))

    private fun golden(name: String, theme: UcmasThemeSpec = DefaultUcmasTheme, content: @Composable () -> Unit) {
        rule.mainClock.autoAdvance = true
        rule.setContent {
            UcmasTheme(themeSpec = theme) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Box(Modifier.width(392.dp).background(LocalUcmasSpec.current.bgTop)) { content() }
                }
            }
        }
        rule.waitForIdle()
        rule.onRoot().captureRoboImage("src/test/golden/$name.png", roborazziOptions = options)
    }

    @Composable
    private fun RtlTextSamples() {
        val spec = LocalUcmasSpec.current
        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("هانا با هم چرتکه را یاد می‌گیریم.", style = MaterialTheme.typography.titleMedium, color = spec.textPrimary)
            Text("برنامهٔ UCMAS چرتکه برای کودکان", style = MaterialTheme.typography.bodyLarge, color = spec.textPrimary)
            Text("۱۲ + ۹ = ؟", style = MaterialTheme.typography.headlineSmall, color = spec.textPrimary)
            Text("عدد 24 همان ۲۴ است.", style = MaterialTheme.typography.bodyLarge, color = spec.textPrimary)
        }
    }

    @Composable
    private fun LessonLikePanel() {
        val spec = LocalUcmasSpec.current
        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("۱۲ + ۹ را روی چرتکه حساب کن.", style = MaterialTheme.typography.titleLarge, color = spec.textPrimary)
            InteractiveAbacusComposable(state = AbacusState.fromNumber(12), interactive = false, reduceMotion = true)
            SoftCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    "راهنمای هانا — گام ۱ از ۴: اول ستون یکان را نگاه کن؛ آیا جا برای ۹ مهره داریم؟",
                    style = MaterialTheme.typography.bodyMedium, color = spec.textPrimary, modifier = Modifier.padding(12.dp),
                )
            }
            androidx.compose.foundation.layout.Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                UcmasGhostButton(text = "راهنما", onClick = {}, modifier = Modifier.weight(1f))
                UcmasGradientButton(text = "بررسی پاسخ", onClick = {}, modifier = Modifier.weight(1.8f))
            }
        }
    }

    @Test fun g01_rtlText() = golden("g01_rtl_text") { RtlTextSamples() }

    @Test fun g02_abacus() = golden("g02_abacus_27") {
        InteractiveAbacusComposable(state = AbacusState.fromNumber(27), interactive = true, reduceMotion = true)
    }

    @Test fun g03_lessonPanelWithHanaHint() = golden("g03_lesson_hint") { LessonLikePanel() }

    @Test fun g04_cpaCollapsed() {
        val lesson = (ApplicationProvider.getApplicationContext<UcmasApplication>()).container.curriculumProvider.load().lessons.first()
        golden("g04_cpa_collapsed") { CpaLessonCard(lessonId = lesson.id, concepts = lesson.cpa, reduceMotion = true) }
    }

    @Test fun g05_cpaPictorialModels() = golden("g05_cpa_models") {
        Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(
                CpaPictorial(model = "BEAD_VALUE", a = 7, b = 0, op = "+", questionFa = "", options = listOf(7), answer = 7),
                CpaPictorial(model = "PLACE_VALUE", a = 23, b = 0, op = "+", questionFa = "", options = listOf(23), answer = 23),
                CpaPictorial(model = "FIVE_FRIENDS", a = 3, b = 0, op = "+", questionFa = "", options = listOf(2), answer = 2),
                CpaPictorial(model = "TEN_FRIENDS", a = 6, b = 0, op = "+", questionFa = "", options = listOf(4), answer = 4),
                CpaPictorial(model = "NUMBER_JUMP", a = 8, b = 5, op = "+", questionFa = "", options = listOf(13), answer = 13),
            ).forEach { CpaPictorialModel(it) }
        }
    }

    @Test fun g06_studio() = golden("g06_studio") { AbacusStudioScreen(reduceMotion = true, onBack = {}) }

    @Test fun g07_highContrastLight() = golden("g07_high_contrast_light", HighContrastTheme) { LessonLikePanel() }

    @Test fun g08_highContrastDark() = golden("g08_high_contrast_dark", HighContrastDarkTheme) { LessonLikePanel() }
}
