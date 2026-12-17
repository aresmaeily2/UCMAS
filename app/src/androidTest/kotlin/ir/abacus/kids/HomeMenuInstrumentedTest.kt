package ir.abacus.kids

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import ir.abacus.kids.ui.films.filmCardTestTag
import ir.abacus.kids.ui.home.AbacusMode
import ir.abacus.kids.ui.home.AbacusModePrefs
import ir.abacus.kids.ui.home.HOME_MODE_PHYSICAL_TAG
import ir.abacus.kids.ui.home.HOME_MODE_VIRTUAL_TAG
import org.junit.Assert.assertEquals
import org.junit.FixMethodOrder
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.MethodSorters

/**
 * دستور مالک b4826a3d بند ۱، ۲ و ۶ — منوی اصلی بازطراحی‌شده روی اپ واقعی (MainActivity + Room + assets):
 *  m01 — هر شش کاشی «همهٔ بخش‌ها» صفحهٔ درست خودش را باز می‌کند و «بازگشت» سیستم به خانه برمی‌گردد
 *  m02 — بخش «فیلم‌های آموزشی» فیلم هر هشت درس را فهرست می‌کند؛ فیلم درس ۱ آفلاین آمادهٔ پخش می‌شود
 *        (کنترل پخش دیده می‌شود، نه خطا)، «بازگشت» به فهرست و سپس به خانه
 *  m03 — انتخاب چرتکهٔ فیزیکی/مجازی: انتخاب ذخیره می‌شود، پس از recreate اکتیویتی همان می‌ماند و
 *        به TalkBack «انتخاب‌شده» اعلام می‌شود
 * محیط: شبیه‌ساز CI (نه گوشی واقعی).
 */
@RunWith(AndroidJUnit4::class)
@FixMethodOrder(MethodSorters.NAME_ASCENDING)
class HomeMenuInstrumentedTest {

    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    private val device: UiDevice = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())
    private val context get() = rule.activity.applicationContext

    private fun s(id: Int): String = rule.activity.getString(id)

    private fun nodeExists(text: String): Boolean =
        rule.onAllNodesWithText(text, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()

    private fun cdExists(cd: String): Boolean =
        rule.onAllNodes(SemanticsMatcher("cd:$cd") { node ->
            node.config.getOrNull(SemanticsProperties.ContentDescription)?.any { it == cd } == true
        }, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()

    private fun tagExists(tag: String): Boolean =
        rule.onAllNodes(hasTestTag(tag), useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()

    private fun failWithTreeDump(reason: String): Nothing {
        val tree = SessionTestSupport.dumpAllRoots(rule)
        throw AssertionError("$reason\n--- درخت UI (۴۰۰۰ نویسه اول) ---\n${tree.take(4000)}")
    }

    private fun waitUntil(label: String, timeoutMs: Long = 30_000, cond: () -> Boolean) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            if (cond()) return
            Thread.sleep(300)
        }
        if (!cond()) failWithTreeDump("شرط برقرار نشد: $label")
    }

    private val home get() = SessionTestSupport.HOME_START

    private fun systemBack() {
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
    }

    private fun dismissSystemAnrDialog() {
        repeat(3) {
            device.findObject(By.textContains("isn't responding")) ?: return
            device.findObject(By.text("Wait"))?.click() ?: return
            device.waitForIdle(1_000)
        }
    }

    private fun ensureOnboarded() {
        dismissSystemAnrDialog()
        waitUntil("آنبوردینگ یا خانه", 45_000) { nodeExists("به چرتکه من خوش آمدی!") || nodeExists(home) }
        if (nodeExists("به چرتکه من خوش آمدی!")) {
            rule.onNodeWithText("نام مستعار هانا (اختیاری)").performTextInput("آزیتا")
            device.executeShellCommand("input keyevent 111")
            device.waitForIdle(1_000)
            rule.onAllNodes(hasScrollAction())[0].performScrollToNode(hasText("۷ تا ۹ سال"))
            rule.onNodeWithText("۷ تا ۹ سال").performClick()
            rule.onAllNodes(hasScrollAction())[0].performScrollToNode(hasText("ساخت پروفایل و شروع"))
            rule.onNodeWithText("ساخت پروفایل و شروع").performClick()
        }
        waitUntil("خانه", 45_000) { nodeExists(home) }
    }

    /** همان الگوی اثبات‌شدهٔ NavRobustness: اسکرول، لمس واقعی روی گرهٔ قابل‌کلیک، سپس کلیک semantics. */
    private fun clickHomeUntil(text: String, label: String, verify: () -> Boolean) {
        repeat(5) { i ->
            dismissSystemAnrDialog()
            rule.onAllNodes(hasScrollAction())[0].performScrollToNode(hasText(text))
            rule.waitForIdle()
            device.waitForIdle(600)
            val nodes = rule.onAllNodesWithText(text).fetchSemanticsNodes()
            val idx = nodes.indexOfFirst { it.config.getOrNull(SemanticsActions.OnClick) != null }
            if (idx >= 0) {
                val c = nodes[idx].boundsInWindow.center
                device.executeShellCommand("input tap ${c.x.toInt()} ${c.y.toInt()}")
                val d1 = System.currentTimeMillis() + 4_000
                while (System.currentTimeMillis() < d1) { if (verify()) return; Thread.sleep(300) }
                rule.onAllNodesWithText(text)[idx].performClick()
                val d2 = System.currentTimeMillis() + 4_000
                while (System.currentTimeMillis() < d2) { if (verify()) return; Thread.sleep(300) }
            }
            println("HOME-MENU-TEST: «$text» attempt ${i + 1}/5 had no effect")
        }
        failWithTreeDump("کلیک «$text» پس از ۵ تلاش «$label» را باز نکرد")
    }

    private fun openAndBack(tileText: String, marker: String) {
        clickHomeUntil(tileText, marker) { nodeExists(marker) && !nodeExists(home) }
        systemBack()
        waitUntil("خانه پس از بازگشت از «$marker»") { nodeExists(home) && !nodeExists(marker) }
        if (rule.activity.isFinishing) failWithTreeDump("«بازگشت» از «$tileText» اکتیویتی را بست")
    }

    @Test
    fun m01_everyMenuTile_opensItsScreen_andBackReturnsHome() {
        ensureOnboarded()
        openAndBack(s(R.string.journey_open_button), s(R.string.journey_title))
        openAndBack(s(R.string.films_title), s(R.string.films_subtitle))
        openAndBack(s(R.string.studio_open_button), s(R.string.studio_subtitle))
        openAndBack(s(R.string.progress_title), s(R.string.home_progress_title))
        openAndBack(s(R.string.settings_title), s(R.string.settings_section_accessibility))
        // دروازهٔ والد: عنوان دروازه با متن کاشی یکی است؛ نشانه زیرعنوان پین است
        val setup = s(R.string.parent_gate_setup_subtitle)
        val enter = s(R.string.parent_gate_enter_subtitle)
        clickHomeUntil(s(R.string.parent_gate_title), "دروازهٔ والد") { (nodeExists(setup) || nodeExists(enter)) && !nodeExists(home) }
        systemBack()
        waitUntil("خانه پس از دروازهٔ والد") { nodeExists(home) && !nodeExists(setup) && !nodeExists(enter) }
    }

    @Test
    fun m02_filmsSection_listsAllEightLessons_andPlaysOffline() {
        ensureOnboarded()
        clickHomeUntil(s(R.string.films_title), "فیلم‌های آموزشی") { nodeExists(s(R.string.films_subtitle)) && !nodeExists(home) }
        val lessons = (0..7).map { "lesson_l${it}_v1" }
        waitUntil("کارت فیلم هر هشت درس") { lessons.all { tagExists(filmCardTestTag(it)) } }
        rule.onNode(hasTestTag(filmCardTestTag("lesson_l0_v1"))).performClick()
        val play = s(R.string.lesson_video_play_cd)
        val pause = s(R.string.lesson_video_pause_cd)
        waitUntil("پخش‌کنندهٔ آمادهٔ فیلم درس ۱", 45_000) { cdExists(play) || cdExists(pause) }
        listOf(
            R.string.lesson_video_error_manifest,
            R.string.lesson_video_error_missing,
            R.string.lesson_video_error_corrupt,
        ).forEach { if (nodeExists(s(it))) failWithTreeDump("خطای پخش فیلم: ${s(it)}") }
        systemBack()
        waitUntil("بازگشت به فهرست فیلم‌ها") { tagExists(filmCardTestTag("lesson_l7_v1")) && !cdExists(play) && !cdExists(pause) }
        systemBack()
        waitUntil("خانه پس از فیلم‌ها") { nodeExists(home) && !nodeExists(s(R.string.films_subtitle)) }
    }

    private fun selectedState(tag: String): String? =
        rule.onAllNodes(hasTestTag(tag), useUnmergedTree = true).fetchSemanticsNodes().firstOrNull()?.let { card ->
            // کارت → ردیف قابل‌انتخاب (فرزندِ ستون) — stateDescription روی ردیف merge شده است
            rule.onAllNodes(SemanticsMatcher("selectable") { n ->
                n.config.getOrNull(SemanticsProperties.Selected) != null
            }).fetchSemanticsNodes()
                .firstOrNull { n -> card.boundsInWindow.contains(n.boundsInWindow.center) }
                ?.config?.getOrNull(SemanticsProperties.StateDescription)
        }

    @Test
    fun m03_abacusModeChoice_isClear_persistsAcrossRecreate() {
        ensureOnboarded()
        val selected = s(R.string.home_mode_selected)
        try {
            clickHomeUntil(s(R.string.home_mode_physical_title), "انتخاب چرتکهٔ فیزیکی") {
                AbacusModePrefs.get(context) == AbacusMode.PHYSICAL
            }
            waitUntil("اعلام انتخاب فیزیکی") { selectedState(HOME_MODE_PHYSICAL_TAG) == selected }
            if (selectedState(HOME_MODE_VIRTUAL_TAG) == selected) failWithTreeDump("هر دو چرتکه انتخاب‌شده اعلام شدند")
            rule.activityRule.scenario.recreate()
            waitUntil("خانه پس از recreate", 45_000) { nodeExists(home) }
            waitUntil("انتخاب فیزیکی پس از recreate") { selectedState(HOME_MODE_PHYSICAL_TAG) == selected }
            assertEquals(AbacusMode.PHYSICAL, AbacusModePrefs.get(context))

            clickHomeUntil(s(R.string.home_mode_virtual_title), "انتخاب چرتکهٔ مجازی") {
                AbacusModePrefs.get(context) == AbacusMode.VIRTUAL
            }
            waitUntil("اعلام انتخاب مجازی") { selectedState(HOME_MODE_VIRTUAL_TAG) == selected }
        } finally {
            AbacusModePrefs.set(context, AbacusMode.VIRTUAL)
        }
    }
}
