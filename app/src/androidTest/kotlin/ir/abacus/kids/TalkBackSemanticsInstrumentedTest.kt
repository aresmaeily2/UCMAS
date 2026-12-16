package ir.abacus.kids

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import ir.abacus.kids.domain.abacus.AbacusState
import ir.abacus.kids.domain.curriculum.CpaRules
import ir.abacus.kids.ui.abacus.InteractiveAbacusComposable
import ir.abacus.kids.ui.lesson.CpaLessonCard
import ir.abacus.kids.ui.parent.HighContrastSection
import ir.abacus.kids.ui.studio.AbacusStudioScreen
import ir.abacus.kids.ui.theme.UcmasTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * G10 (۲۰۲۶-۱۲-۱۵) — آزمون خودکار Semantics برای TalkBack روی شبیه‌ساز.
 * TalkBack همان متن/توضیح/وضعیت درخت Semantics ادغام‌شده را به ترتیب پیمایش می‌خواند؛ این آزمون
 * آن درخت را می‌سنجد. شنیدن واقعی TalkBack روی گوشی واقعی در G50 ثبت می‌شود و این‌جا ادعا نمی‌شود.
 */
@RunWith(AndroidJUnit4::class)
class TalkBackSemanticsInstrumentedTest {

    @get:Rule
    val rule = createComposeRule()

    private val app get() = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as UcmasApplication

    /** آنچه TalkBack برای هر گره ادغام‌شده می‌خواند، به ترتیب پیمایش درخت. */
    private fun spoken(): List<String> =
        rule.onAllNodes(SemanticsMatcher("any") { true }).fetchSemanticsNodes().map { it.spokenText() }.filter { it.isNotBlank() }

    /** گرهٔ قابل فعال‌سازی (همان چیزی که TalkBack فوکوس می‌کند): خود گره یا نخستین فرزند دارای OnClick. */
    private fun SemanticsNode.actionTarget(): SemanticsNode {
        if (config.contains(androidx.compose.ui.semantics.SemanticsActions.OnClick)) return this
        for (ch in children) {
            val t = ch.actionTarget()
            if (t.config.contains(androidx.compose.ui.semantics.SemanticsActions.OnClick)) return t
        }
        return this
    }

    private fun SemanticsNode.spokenText(): String {
        val c = config
        val parts = mutableListOf<String>()
        c.getOrNull(SemanticsProperties.ContentDescription)?.let { parts += it }
        c.getOrNull(SemanticsProperties.Text)?.let { parts += it.map { t -> t.text } }
        c.getOrNull(SemanticsProperties.StateDescription)?.let { parts += it }
        return parts.joinToString(" ")
    }

    private fun indexOfFirst(list: List<String>, needle: String): Int = list.indexOfFirst { it.contains(needle) }

    private fun rtl(content: @androidx.compose.runtime.Composable () -> Unit) {
        rule.setContent {
            UcmasTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Surface { content() }
                }
            }
        }
    }

    @Test
    fun tb01_persianMixedMathAndDigits_keepLogicalOrderInSemantics() {
        val samples = listOf(
            "pure" to "هانا با هم چرتکه را یاد می‌گیریم.",
            "mixed" to "برنامهٔ UCMAS چرتکه برای کودکان",
            "math" to "۱۲ + ۹ = ؟",
            "digits" to "عدد 24 همان ۲۴ است.",
        )
        rtl {
            Column {
                samples.forEach { (tag, s) -> Text(s, modifier = Modifier.testTag("tb_$tag")) }
            }
        }
        samples.forEach { (tag, s) ->
            val n = rule.onNodeWithTag("tb_$tag").fetchSemanticsNode()
            // متن منطقی (همان ترتیبی که TalkBack می‌خواند) دست‌نخورده است؛ هیچ ContentDescription جایگزین معکوسی ندارد
            assertEquals(s, n.config.getOrNull(SemanticsProperties.Text)?.joinToString("") { it.text })
            assertEquals(null, n.config.getOrNull(SemanticsProperties.ContentDescription))
        }
        // ترتیب پیمایش = ترتیب منطقی خواندن (بالا به پایین)
        val order = spoken()
        val idx = samples.map { (_, s) -> order.indexOf(s) }
        assertEquals(idx.sorted(), idx)
    }

    @Test
    fun tb02_abacusBeads_everyBeadHasPlaceStateAndCount() {
        rtl { InteractiveAbacusComposable(state = AbacusState.fromNumber(27), interactive = true, onToggleHeavenBead = { _, _ -> }, onSetEarthBeads = { _, _ -> }) }
        val beads = spoken().filter { it.startsWith("ستون") }
        val rods = AbacusState.fromNumber(27).rodCount
        assertEquals("هر ستون ۱ مهرهٔ بالا + ۴ مهرهٔ پایین", rods * 5, beads.size)
        assertTrue(beads.any { it.contains("ستون یکان") && it.contains("مهره ۵") })
        assertTrue(beads.any { it.contains("ستون دهگان") && it.contains("مهره زمینی شماره ۲") })
        beads.forEach { assertTrue("وضعیت مهره خوانده نمی‌شود: $it", it.contains("فعال")) }
    }

    @Test
    fun tb03_studioControls_haveNamesRolesAndPlayState() {
        rtl { AbacusStudioScreen(reduceMotion = true, onBack = {}) }
        val tags = listOf("studio_back", "studio_prev", "studio_play", "studio_next", "studio_replay", "studio_reset",
            "studio_zoom_in", "studio_zoom_out", "studio_rotate", "studio_view_reset", "studio_simple_view")
        for (t in tags) {
            // reduceMotion=true → نمای ساده؛ «چرخاندن» عمداً پنهان است (AbacusStudioScreen: if (!simpleView))
            if (t == "studio_rotate" && rule.onAllNodesWithTag(t).fetchSemanticsNodes().isEmpty()) continue
            val n = rule.onNodeWithTag(t).fetchSemanticsNode().actionTarget()
            assertTrue("$t نام قابل‌خواندن ندارد", n.spokenText().isNotBlank() || n.children.any { it.spokenText().isNotBlank() })
            assertTrue("$t قابل فعال‌سازی با TalkBack نیست", n.config.contains(androidx.compose.ui.semantics.SemanticsActions.OnClick))
        }
        val play = rule.onNodeWithTag("studio_play").fetchSemanticsNode().actionTarget()
        assertEquals("متوقف", play.config.getOrNull(SemanticsProperties.StateDescription))
        // مقدار چرتکه پیش از مرحله گفته می‌شود؟ — ترتیب: مرحله/مقدار پیش از دکمه‌های کنترل
        val order = spoken()
        val stepIdx = order.indexOf(rule.onNodeWithTag("studio_step").fetchSemanticsNode().spokenText())
        val nextIdx = order.indexOf(rule.onNodeWithTag("studio_next").fetchSemanticsNode().spokenText().ifBlank { "—" })
        assertTrue(stepIdx >= 0)
        if (nextIdx >= 0) assertTrue("شمارهٔ گام باید پیش از کنترل‌ها خوانده شود", stepIdx < nextIdx)
    }

    @Test
    fun tb04_cpa_stageBarConceptPromptOptionsInOrder_noAnswerBeforeResponse() {
        val lesson = app.container.curriculumProvider.load().lessons.first()
        rtl {
            Column(modifier = Modifier.width(392.dp).verticalScroll(rememberScrollState())) {
                CpaLessonCard(lessonId = lesson.id, concepts = lesson.cpa, reduceMotion = true, startExpanded = true)
            }
        }
        val c = lesson.cpa.first()
        val order = spoken()
        val iStage = indexOfFirst(order, "لمس")
        val iConcept = indexOfFirst(order, c.titleFa)
        val iPrompt = indexOfFirst(order, c.concrete.promptFa)
        assertTrue("ترتیب: نوار مراحل < مفهوم < دستور ($iStage, $iConcept, $iPrompt)", iStage in 0 until iConcept && iConcept < iPrompt)
        // ساختن عدد → مرحلهٔ تصویری؛ هیچ گره‌ای جواب تصویری را پیش از پاسخ نمی‌خواند (جز دکمهٔ گزینه)
        var n = c.concrete.number
        var rod = 0
        while (n > 0) {
            val d = (n % 10).toInt()
            val place = ir.abacus.kids.domain.abacus.AbacusEngine.placeValueNameFa(rod)
            if (d >= 5) rule.onNode(androidx.compose.ui.test.hasContentDescription("ستون $place، مهره ۵", substring = true), useUnmergedTree = true).performScrollTo().performClick()
            if (d % 5 > 0) rule.onNode(androidx.compose.ui.test.hasContentDescription("ستون $place، مهره زمینی شماره ${CpaRules.fa((d % 5).toLong())}،", substring = true), useUnmergedTree = true).performScrollTo().performClick()
            n /= 10; rod++
        }
        rule.onNodeWithTag("cpa_check").performScrollTo().performClick()
        rule.waitForIdle()
        val after = rule.onAllNodes(SemanticsMatcher("any") { true }).fetchSemanticsNodes()
            .filter { node -> node.config.getOrNull(SemanticsProperties.TestTag)?.startsWith("cpa_option_") != true }
            .map { it.spokenText() }
        after.forEach { assertFalse("جواب پیش از پاسخ خوانده شد: $it", CpaRules.containsNumber(it, c.pictorial.answer) && !it.contains(c.titleFa)) }
    }

    @Test
    fun tb05_highContrastSwitch_isOneSwitchWithTitleAndState() {
        rtl { HighContrastSection() }
        val n = rule.onNodeWithTag("high_contrast_switch").fetchSemanticsNode().actionTarget()
        assertEquals(Role.Switch, n.config.getOrNull(SemanticsProperties.Role))
        assertTrue(n.config.contains(SemanticsProperties.ToggleableState))
        assertTrue("عنوان کلید خوانده نمی‌شود", n.spokenText().contains("کنتراست"))
    }
}
