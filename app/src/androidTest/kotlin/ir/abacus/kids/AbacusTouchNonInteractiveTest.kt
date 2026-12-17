package ir.abacus.kids

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.createComposeRule
import ir.abacus.kids.domain.abacus.AbacusState
import ir.abacus.kids.ui.abacus.InteractiveAbacusComposable
import ir.abacus.kids.ui.theme.UcmasTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import androidx.test.ext.junit.runners.AndroidJUnit4

/**
 * قرارداد «غیرتعاملی‌بودن نمایش» — P1-BLOCK-01 (A-8 مأموریت PART 4).
 *
 * نمایش VISUALIZE تمرین فیزیکی با interactive=false رندر می‌شود (PhysicalPracticeScreens).
 * این آزمون مستقیماً همان کامپوزابل را با هر دو حالت رندر می‌کند و قرارداد را اثبات می‌کند:
 *  t04a — interactive=false: هیچ مهره‌ای action کلیک ندارد (هیچ «هدف لمسی مرده» ثبت نمی‌شود)
 *  t04b — interactive=false: CD مقدار و CD مهره‌ها دست‌نخورده می‌مانند (TalkBack همان می‌خواند)
 *  t05  — interactive=true: هر ۲۵ مهره (۵ ستون × (۴ زمینی + ۱ بهشتی)) action کلیک دارد
 */
@RunWith(AndroidJUnit4::class)
class AbacusTouchNonInteractiveTest {

    @get:Rule
    val rule = createComposeRule()

    private fun beadMatcher(): SemanticsMatcher = SemanticsMatcher("مهرهٔ چرتکه") { node ->
        val cds = node.config.getOrNull(SemanticsProperties.ContentDescription)
        cds != null && cds.any { it.contains("مهره زمینی شماره") || it.contains("مهره ۵") }
    }

    private fun valueCdExists(expected: String): Boolean =
        rule.onAllNodes(SemanticsMatcher("cd==$expected") { node ->
            node.config.getOrNull(SemanticsProperties.ContentDescription)?.any { it == expected } == true
        }).fetchSemanticsNodes().isNotEmpty()

    @Test
    fun t04a_nonInteractive_beadsHaveNoClickAction_noDeadTargets() {
        rule.setContent {
            UcmasTheme {
                InteractiveAbacusComposable(state = AbacusState.fromNumber(0L), interactive = false)
            }
        }
        rule.waitForIdle()
        val beads = rule.onAllNodes(beadMatcher(), useUnmergedTree = true).fetchSemanticsNodes()
        assertEquals("تعداد مهره‌ها در نمایش غیرتعاملی", ir.abacus.kids.domain.abacus.AbacusState.DEFAULT_ROD_COUNT * 5, beads.size)
        val withClick = beads.filter { it.config.getOrNull(SemanticsActions.OnClick) != null }
        assertEquals(
            "نمایش غیرتعاملی نباید هیچ هدف لمسی (کلیک‌پذیر) داشته باشد — هدف‌های مرده: ${withClick.size}",
            0,
            withClick.size,
        )
    }

    @Test
    fun t04b_nonInteractive_semanticsValueAndBeadCdsPreserved() {
        rule.setContent {
            UcmasTheme {
                InteractiveAbacusComposable(state = AbacusState.fromNumber(0L), interactive = false)
            }
        }
        rule.waitForIdle()
        // A-9: CD مقدار چرتکه حفظ شده (صفر)
        assertTrue(
            "CD مقدار چرتکه در نمایش غیرتعاملی یافت نشد",
            valueCdExists("مقدار فعلی چرتکه ۰ است"),
        )
        // CD یک مهره نمونه (زمینی ۲ یکان) حفظ شده
        val sample = rule.onAllNodes(SemanticsMatcher("مهره زمینی ۲") { node ->
            node.config.getOrNull(SemanticsProperties.ContentDescription)?.any {
                it.contains("ستون یکان، مهره زمینی شماره ۲")
            } == true
        }).fetchSemanticsNodes()
        assertEquals("CD مهره زمینی ۲ یکان در نمایش غیرتعاملی", 1, sample.size)
    }

    @Test
    fun t05_interactive_all25BeadsClickable() {
        rule.setContent {
            UcmasTheme {
                InteractiveAbacusComposable(state = AbacusState.fromNumber(0L), interactive = true)
            }
        }
        rule.waitForIdle()
        val beads = rule.onAllNodes(beadMatcher(), useUnmergedTree = true).fetchSemanticsNodes()
        assertEquals("تعداد مهره‌ها در نمایش تعاملی", ir.abacus.kids.domain.abacus.AbacusState.DEFAULT_ROD_COUNT * 5, beads.size)
        val dead = beads.filter { it.config.getOrNull(SemanticsActions.OnClick) == null }
        assertTrue(
            "مهره‌های بدون action کلیک در حالت تعاملی: ${dead.size}",
            dead.isEmpty(),
        )
        assertTrue(
            "CD مقدار چرتکه در حالت تعاملی یافت نشد",
            valueCdExists("مقدار فعلی چرتکه ۰ است"),
        )
    }
}
