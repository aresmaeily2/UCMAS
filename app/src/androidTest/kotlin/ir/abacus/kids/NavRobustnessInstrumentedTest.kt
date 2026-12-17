package ir.abacus.kids

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasScrollAction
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
import org.junit.FixMethodOrder
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.MethodSorters

/**
 * B2a (GAP G38 / P2-10) — ناوبری مقاوم روی اپ واقعی (MainActivity + Room واقعی):
 *  n01 — «بازگشت» سیستم در تنظیمات ← خانه (پیش‌تر اپ بسته می‌شد)
 *  n02 — «بازگشت» سیستم در مسیر ماجراجویی و دروازهٔ والد ← خانه
 *  n03 — recreate اکتیویتی (همان مسیر چرخش/تغییر پیکربندی) روی تنظیمات ← همان تنظیمات می‌ماند، نه خانه
 *  n04 — تمرین فیزیکی: «بازگشت» در آماده‌سازی ← خانه؛ در جلسهٔ فعال ← دیالوگ تأیید؛ «ادامه تمرین»
 *        جلسه را نگه می‌دارد؛ «بله، خروج» ← جمع‌بندی؛ «بازگشت» در جمع‌بندی ← خانه
 * ماندگاری پس از مرگ فرایند و قفل والد در AppNavViewModelTest (JVM) پوشش داده می‌شود.
 */
@RunWith(AndroidJUnit4::class)
@FixMethodOrder(MethodSorters.NAME_ASCENDING)
class NavRobustnessInstrumentedTest {

    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    private val device: UiDevice = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())

    private companion object {
        const val HOME = SessionTestSupport.HOME_START // «شروع تمرین»
        const val SETTINGS_SECTION = "دسترس‌پذیری" // R.string.settings_section_accessibility
        const val SETTINGS_BUTTON = "تنظیمات" // R.string.settings_title (دکمهٔ Ghost پایین خانه)
        const val PARENT_GATE_TITLE = "بخش والدین" // R.string.parent_gate_title (دکمهٔ خانه هم همین متن را دارد)
        // نشانهٔ فقط-دروازه: زیرعنوان تعیین پین یا ورود پین (R.string.parent_gate_setup/enter_subtitle)
        const val GATE_SETUP_SUB = "برای نخستین بار یک پین ۴ تا ۸ رقمی تعیین کنید."
        const val GATE_ENTER_SUB = "برای ورود، پین را وارد کنید."
        const val JOURNEY_OPEN = "مسیر ماجراجویی" // R.string.journey_open_button
        const val JOURNEY_TITLE = "مسیر ماجراجویی تو" // R.string.journey_title
        const val PHYSICAL_SETUP = "آماده‌سازی تمرین فیزیکی"
        const val PHYSICAL_START = "شروع تمرین فیزیکی"
        const val EXIT_CONFIRM_BODY = "خروج از تمرین؟ نتیجه تا همین‌جا ذخیره می‌شود."
        const val EXIT_NO = "ادامه تمرین"
        const val EXIT_YES = "بله، خروج"
        const val SUMMARY_TITLE = "جمع‌بندی تمرین فیزیکی"
    }

    private fun nodeExists(text: String): Boolean =
        rule.onAllNodesWithText(text, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()

    private fun cdPrefixExists(prefix: String): Boolean =
        rule.onAllNodes(SemanticsMatcher("cd:$prefix") { node ->
            node.config.getOrNull(SemanticsProperties.ContentDescription)?.any { it.startsWith(prefix) } == true
        }).fetchSemanticsNodes().isNotEmpty()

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

    private fun waitText(text: String, timeoutMs: Long = 30_000) = waitUntil("متن «$text»", timeoutMs) { nodeExists(text) }

    /** خانه نمایش داده شده و گذر صفحه تمام شده (نشانهٔ صفحهٔ قبلی دیگر نیست). */
    private fun waitHomeOnly(previousMarker: String) =
        waitUntil("خانه بدون «$previousMarker»") { nodeExists(HOME) && !nodeExists(previousMarker) }

    private fun systemBack() {
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
    }

    /**
     * محیط CI (run #321): دیالوگ سیستمی «Pixel Launcher isn't responding» روی اپ می‌نشیند و
     * لمس‌ها را می‌گیرد (ANR لانچر شبیه‌ساز، نه اپ). اگر دیده شد، «Wait» زده می‌شود تا آزمون
     * رفتار اپ را بسنجد، نه دیالوگ سیستم. ادعای آزمون تغییری نمی‌کند.
     */
    private fun dismissSystemAnrDialog() {
        repeat(3) {
            val anr = device.findObject(By.textContains("isn't responding")) ?: return
            device.findObject(By.text("Wait"))?.click() ?: return
            println("NAV-TEST: dismissed system ANR dialog: ${anr.text}")
            device.waitForIdle(1_000)
        }
    }

    private fun ensureOnboarded() {
        dismissSystemAnrDialog()
        waitUntil("آنبوردینگ یا خانه", 45_000) { nodeExists("به چرتکه من خوش آمدی!") || nodeExists(HOME) }
        if (nodeExists("به چرتکه من خوش آمدی!")) {
            rule.onNodeWithText("نام مستعار هانا (اختیاری)").performTextInput("آزیتا")
            device.executeShellCommand("input keyevent 111")
            device.waitForIdle(1_000)
            rule.onAllNodes(hasScrollAction())[0].performScrollToNode(hasText("۷ تا ۹ سال"))
            rule.onNodeWithText("۷ تا ۹ سال").performClick()
            rule.onAllNodes(hasScrollAction())[0].performScrollToNode(hasText("ساخت پروفایل و شروع"))
            rule.onNodeWithText("ساخت پروفایل و شروع").performClick()
        }
        waitText(HOME, timeoutMs = 45_000)
    }

    /**
     * کلیک تا اثر روی دکمهٔ متنی خانه — همان الگوی اثبات‌شدهٔ P0R2 (clickTextUntil) و Journey:
     * اسکرول قطعی تا دکمه، لمس واقعی سیستم روی مرکز گرهٔ قابل‌کلیک، سپس fallback کلیک semantics.
     * (run #325: کلیک semantics منفرد روی دکمه‌های خانه بی‌اثر ماند — همان درس runs #179..#187.)
     */
    private fun clickHomeButtonUntil(text: String, label: String, verify: () -> Boolean) {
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
            println("NAV-TEST: «$text» attempt ${i + 1}/5 had no effect (clickable nodes=${if (idx >= 0) 1 else 0})")
        }
        failWithTreeDump("کلیک «$text» پس از ۵ تلاش «$label» را باز نکرد")
    }

    private fun openSettings() {
        clickHomeButtonUntil(SETTINGS_BUTTON, "تنظیمات") { nodeExists(SETTINGS_SECTION) && !nodeExists(HOME) }
    }

    @Test
    fun n01_systemBackOnSettings_returnsHome() {
        ensureOnboarded()
        openSettings()
        systemBack()
        waitHomeOnly(SETTINGS_SECTION)
        if (rule.activity.isFinishing) failWithTreeDump("«بازگشت» در تنظیمات اکتیویتی را بست")
    }

    @Test
    fun n02_systemBackOnJourneyAndParentGate_returnsHome() {
        ensureOnboarded()
        clickHomeButtonUntil(JOURNEY_OPEN, "مسیر ماجراجویی") { nodeExists(JOURNEY_TITLE) }
        systemBack()
        waitHomeOnly(JOURNEY_TITLE)

        clickHomeButtonUntil(PARENT_GATE_TITLE, "دروازهٔ والد") { nodeExists(PARENT_GATE_TITLE) && !nodeExists(HOME) }
        systemBack()
        // run #326: «بخش والدین» روی دکمهٔ خانه هم هست؛ نشانهٔ خروج از دروازه، نبودِ زیرعنوان‌های پین است
        waitUntil("خانه پس از بازگشت از دروازهٔ والد") {
            nodeExists(HOME) && !nodeExists(GATE_SETUP_SUB) && !nodeExists(GATE_ENTER_SUB)
        }
        if (rule.activity.isFinishing) failWithTreeDump("«بازگشت» اکتیویتی را بست")
    }

    @Test
    fun n03_activityRecreate_keepsCurrentScreen() {
        ensureOnboarded()
        openSettings()
        rule.activityRule.scenario.recreate()
        // پس از recreate: اسپلش ← بارگذاری پروفایل ← همان تنظیمات (نه خانه)
        waitUntil("تنظیمات پس از recreate", 45_000) { nodeExists(SETTINGS_SECTION) }
        Thread.sleep(1_500)
        if (nodeExists(HOME)) failWithTreeDump("پس از recreate به خانه برگشت (وضعیت ناوبری گم شد)")
        systemBack()
        waitHomeOnly(SETTINGS_SECTION)
    }

    @Test
    fun n04_physicalPractice_systemBackInEveryPhase() {
        ensureOnboarded()
        // آماده‌سازی ← بازگشت ← خانه
        rule.onNodeWithText(PHYSICAL_START).performClick()
        waitText(PHYSICAL_SETUP)
        systemBack()
        waitHomeOnly(PHYSICAL_SETUP)

        // جلسهٔ فعال ← بازگشت ← دیالوگ تأیید
        rule.onNodeWithText(PHYSICAL_START).performClick()
        waitText(PHYSICAL_SETUP)
        rule.onNodeWithText("تمرین هدایت‌شده").performClick()
        rule.onNodeWithText("مرحله ۰", substring = true).performClick()
        rule.onAllNodes(hasScrollAction())[0].performScrollToNode(hasText(PHYSICAL_START))
        rule.onNodeWithText(PHYSICAL_START).performClick()
        waitUntil("سؤال تمرین فیزیکی") { cdPrefixExists("سؤال تمرین فیزیکی") }
        systemBack()
        waitText(EXIT_CONFIRM_BODY)
        // «ادامه تمرین» ← دیالوگ بسته و جلسه همچنان فعال
        rule.onNodeWithText(EXIT_NO).performClick()
        waitUntil("بسته‌شدن دیالوگ") { !nodeExists(EXIT_CONFIRM_BODY) }
        if (!cdPrefixExists("سؤال تمرین فیزیکی")) failWithTreeDump("«ادامه تمرین» جلسه را نگه نداشت")
        // دوباره بازگشت ← «بله، خروج» ← جمع‌بندی (نتیجه ذخیره می‌شود)
        systemBack()
        waitText(EXIT_CONFIRM_BODY)
        rule.onNodeWithText(EXIT_YES).performClick()
        waitText(SUMMARY_TITLE)
        // جمع‌بندی ← بازگشت ← خانه
        systemBack()
        waitHomeOnly(SUMMARY_TITLE)
    }
}
