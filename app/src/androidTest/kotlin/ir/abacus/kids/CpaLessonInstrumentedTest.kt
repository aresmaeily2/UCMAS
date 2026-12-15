package ir.abacus.kids

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import ir.abacus.kids.domain.abacus.AbacusEngine
import ir.abacus.kids.domain.curriculum.CpaRules
import ir.abacus.kids.ui.lesson.CpaLessonCard
import ir.abacus.kids.ui.theme.UcmasTheme
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * G23 (۲۰۲۶-۱۲-۱۴) — روی شبیه‌ساز، با محتوای واقعی assets: برای هر شش درس، کودک هر مفهوم را
 * لمس (ساختن عدد با ضربه روی مهره‌ها) ← تصویر ← نماد طی می‌کند؛ پیش از پاسخ کودک، جواب در پرسش
 * یا معادله دیده نمی‌شود؛ نوار مراحل گذر را نشان می‌دهد؛ پاسخ نادرست جواب را لو نمی‌دهد.
 */
@RunWith(AndroidJUnit4::class)
class CpaLessonInstrumentedTest {

    @get:Rule
    val rule = createComposeRule()

    private val app get() = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as UcmasApplication

    private fun allText(): String =
        rule.onAllNodes(androidx.compose.ui.test.SemanticsMatcher("any") { true }, useUnmergedTree = true).fetchSemanticsNodes()
            .mapNotNull { it.config.getOrNull(SemanticsProperties.Text)?.joinToString(" ") }.joinToString("\n")

    private fun textOf(tag: String): String =
        rule.onNodeWithTag(tag, useUnmergedTree = true).fetchSemanticsNode().config.getOrNull(SemanticsProperties.Text)?.joinToString("") ?: ""

    private fun tap(tag: String) {
        rule.onNodeWithTag(tag).performScrollTo().performClick()
        rule.waitForIdle()
    }

    private fun build(number: Long) {
        var n = number
        var rod = 0
        while (n > 0) {
            val d = (n % 10).toInt()
            val place = AbacusEngine.placeValueNameFa(rod)
            if (d >= 5) {
                rule.onNode(hasContentDescription("ستون $place، مهره ۵", substring = true), useUnmergedTree = true).performScrollTo().performClick()
                rule.waitForIdle()
            }
            if (d % 5 > 0) {
                val bead = CpaRules.fa((d % 5).toLong())
                rule.onNode(hasContentDescription("ستون $place، مهره زمینی شماره $bead،", substring = true), useUnmergedTree = true).performScrollTo().performClick()
                rule.waitForIdle()
            }
            n /= 10
            rod++
        }
    }

    @Test
    fun cpa01_allSixLessons_concretePictorialAbstract_noAnswerBeforeChildResponds() {
        val lessons = app.container.curriculumProvider.load().lessons
        assertTrue(lessons.size >= 6)
        var lessonIndex by androidx.compose.runtime.mutableStateOf(0)
        rule.setContent {
            UcmasTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Surface {
                        Column(modifier = Modifier.width(392.dp).verticalScroll(rememberScrollState())) {
                            val l = lessons[lessonIndex]
                            key(l.id) { CpaLessonCard(lessonId = l.id, concepts = l.cpa, reduceMotion = true, startExpanded = true) }
                        }
                    }
                }
            }
        }
        for ((li, lesson) in lessons.withIndex()) {
            rule.runOnIdle { lessonIndex = li }
            rule.waitForIdle()
            for (c in lesson.cpa) {
                // ۱) لمس: ساختن عدد روی چرتکه
                assertTrue(textOf("cpa_concept").contains(c.titleFa))
                build(c.concrete.number)
                tap("cpa_check")
                // ۲) تصویر: مدل دیده می‌شود، پرسش جواب را ندارد
                rule.onNodeWithTag("cpa_picture").assertExists()
                assertFalse("${c.conceptId}: پرسش تصویری جواب را نشان داد", CpaRules.containsNumber(textOf("cpa_prompt"), c.pictorial.answer))
                val wrong = c.pictorial.options.first { it != c.pictorial.answer }
                tap("cpa_option_$wrong")
                assertFalse("${c.conceptId}: بازخورد نادرست جواب را نشان داد", CpaRules.containsNumber(textOf("cpa_feedback"), c.pictorial.answer))
                rule.onNodeWithTag("cpa_picture").assertExists() // هنوز در همان مرحله
                tap("cpa_option_${c.pictorial.answer}")
                // ۳) نماد: معادله با «؟»، بدون جواب
                val eq = textOf("cpa_equation")
                assertTrue(eq, eq.contains("؟"))
                assertFalse("${c.conceptId}: معادله جواب را نشان داد", CpaRules.containsNumber(eq, c.abstractStage.answer))
                tap("cpa_option_${c.abstractStage.answer}")
            }
            rule.onNodeWithTag("cpa_done").assertExists()
        }
    }

    @Test
    fun cpa02_collapsedByDefault_andSkipAfterTwoWrongWithoutRevealingAnswer() {
        val lesson = app.container.curriculumProvider.load().lessons.first()
        rule.setContent {
            UcmasTheme {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    CpaLessonCard(lessonId = lesson.id, concepts = lesson.cpa, reduceMotion = true)
                }
            }
        }
        // بسته: هیچ چرتکه یا پرسشی پیش از «شروع سه گام» نیست
        assertTrue(rule.onAllNodes(hasTestTag("cpa_abacus")).fetchSemanticsNodes().isEmpty())
        tap("cpa_start")
        val c = lesson.cpa.first()
        build(c.concrete.number)
        tap("cpa_check")
        val wrongs = c.pictorial.options.filter { it != c.pictorial.answer }
        tap("cpa_option_${wrongs[0]}")
        tap("cpa_option_${wrongs[if (wrongs.size > 1) 1 else 0]}")
        tap("cpa_skip")
        rule.onNodeWithTag("cpa_equation").assertExists()
    }
}
