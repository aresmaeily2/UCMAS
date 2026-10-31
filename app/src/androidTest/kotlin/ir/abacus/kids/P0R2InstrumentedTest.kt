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
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.printToString
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.UiDevice
import ir.abacus.kids.ui.abacus.toPersianDigits
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.FixMethodOrder
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.MethodSorters
import java.io.File

/**
 * آزمون‌های instrumentation مأموریت P0-R2 (بخش‌های A/B/C/F):
 *
 * a01 — جریان کامل تمرین فیزیکی (بخش B): ورود از خانه، آماده‌سازی، سؤال بزرگ،
 *       میز کار چرتکه، پاسخ درست (جشن + فریم‌های انیمیشن)، پاسخ نادرست
 *       (بازخورد آرام‌بخش)، خلاصه جلسه و تأیید ثبت واقعی در Room.
 * b01 — هم‌زمانی سؤال و چرتکه در درس مجازی (بخش C) در دو اندازه نمایشگر واقعی
 *       (تغییر wm size/density روی همان شبیه‌ساز) با ادعای برنامه‌پذیر مرزها.
 * c01 — شواهد فریمی انیمیشن حرکت مهره (بخش F.3): رشته فریم واقعی شبیه‌ساز.
 *
 * همه اسکرین‌شات‌ها واقعی (UiDevice.takeScreenshot) و همه داده‌ها واقعی Room است.
 * سؤال نخست تمرین هدایت‌شده L0 قطعی است (seed صریح بانک): bank_L0_BM_030 =
 * «۶ را نشان می‌دهد؛ ۲ کم کن» ⇒ پاسخ درست ۴ (با ابزار BankProbe بازتأیید شده).
 */
@RunWith(AndroidJUnit4::class)
@FixMethodOrder(MethodSorters.NAME_ASCENDING)
class P0R2InstrumentedTest {

    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    private val device: UiDevice = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())

    private var lastScreenshot: File? = null

    private fun screenshotDir(): File = File(
        InstrumentationRegistry.getInstrumentation().targetContext.filesDir,
        "screenshots",
    ).also { it.mkdirs() }

    /** اسکرین‌شات پایدارشده (همان قرارداد Journey: تفاوت با مرجع + ثبات دو فریم) */
    private fun screenshot(name: String) {
        val file = File(screenshotDir(), "$name.png")
        val reference = lastScreenshot
        var prev: ByteArray? = null
        for (attempt in 1..20) {
            assertTrue("اسکرین‌شات $name گرفته نشد", device.takeScreenshot(file))
            val bytes = file.readBytes()
            val differs = reference?.let { !bytes.contentEquals(it.readBytes()) } ?: true
            if (differs && prev != null && bytes.contentEquals(prev)) break
            prev = bytes
            Thread.sleep(700)
        }
        lastScreenshot = file
    }

    /**
     * فریم‌های رشته انیمیشن — با گارد تکرار: اگر فریم با فریم قبلی (یا مرجع) یکسان بود،
     * چند بار دیگر با فاصله ثبت می‌شود (swiftshader گاهی فریم کهنه برمی‌گرداند).
     */
    private fun frameBurst(baseName: String, count: Int, intervalMs: Long) {
        var prev: File? = lastScreenshot
        for (i in 1..count) {
            val file = File(screenshotDir(), "$baseName-$i.png")
            var tries = 0
            do {
                assertTrue("فریم $i گرفته نشد", device.takeScreenshot(file))
                tries++
                val sameAsPrev = prev?.let { it.exists() && it.readBytes().contentEquals(file.readBytes()) } == true
                if (sameAsPrev && tries < 5) Thread.sleep(700)
                if (!sameAsPrev) break
            } while (tries < 5)
            prev = file
            if (i < count) Thread.sleep(intervalMs)
        }
        lastScreenshot = prev
    }

    private fun nodeExists(text: String): Boolean =
        rule.onAllNodesWithText(text, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()

    private fun nodeExistsCd(prefix: String): Boolean =
        rule.onAllNodes(SemanticsMatcher("cd:$prefix") { node ->
            node.config.getOrNull(SemanticsProperties.ContentDescription)?.any { it.startsWith(prefix) } == true
        }).fetchSemanticsNodes().isNotEmpty()

    private fun waitText(text: String, timeoutMs: Long = 30_000) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            if (nodeExists(text)) return
            Thread.sleep(300)
        }
        failWithTreeDump("متن یافت نشد: $text")
    }

    private fun waitTextContaining(part: String, timeoutMs: Long = 30_000) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            if (rule.onAllNodesWithText(part, substring = true, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()) return
            Thread.sleep(300)
        }
        failWithTreeDump("متن شامل «$part» یافت نشد")
    }

    private fun waitCd(prefix: String, timeoutMs: Long = 30_000) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            if (nodeExistsCd(prefix)) return
            Thread.sleep(300)
        }
        failWithTreeDump("contentDescription یافت نشد: $prefix")
    }

    private fun failWithTreeDump(reason: String): Nothing {
        val tree = try {
            rule.onRoot(useUnmergedTree = true).printToString()
        } catch (e: Exception) {
            "tree dump failed: ${e.message}"
        }
        throw AssertionError("$reason\n--- درخت UI (۱۲۰۰ نویسه اول) ---\n${tree.take(1200)}")
    }

    /** کلیک قطعی کلید کی‌پد: نود قابل‌کلیک با متن دقیق رقم (نمایشگر پاسخ قابل‌کلیک نیست) */
    private fun clickDigit(d: Int) {
        val label = d.toString().toPersianDigits()
        val matcher = SemanticsMatcher("کلید $label") { node ->
            node.config.getOrNull(SemanticsProperties.Text)?.any { it.text == label } == true &&
                node.config.getOrNull(SemanticsActions.OnClick) != null
        }
        val nodes = rule.onAllNodes(matcher).fetchSemanticsNodes()
        assertTrue("کلید $label یافت نشد", nodes.isNotEmpty())
        rule.onAllNodes(matcher)[0].performClick()
    }

    private fun repository() =
        (InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as UcmasApplication)
            .container.learningRepository

    /** سفر پیش‌نیاز: اگر پروفایل حذف شده باشد، آنبوردینگ را کامل می‌کند (همان مسیر Journey t01) */
    private fun ensureOnboarded() {
        val which = waitAnyOf("به چرتکه من خوش آمدی!", "شروع تمرین")
            ?: failWithTreeDump("نه آنبوردینگ و نه خانه نمایش داده نشد")
        if (which == "به چرتکه من خوش آمدی!") {
            rule.onNodeWithText("نام مستعار کودک (اختیاری)").performTextInput("آزیتا")
            device.executeShellCommand("input keyevent 111")
            device.waitForIdle(1_000)
            rule.onAllNodes(hasScrollAction())[0].performScrollToNode(hasText("۷ تا ۹ سال"))
            rule.onNodeWithText("۷ تا ۹ سال").performClick()
            rule.onAllNodes(hasScrollAction())[0].performScrollToNode(hasText("ساخت پروفایل و شروع"))
            rule.onNodeWithText("ساخت پروفایل و شروع").performClick()
        }
        waitText("شروع تمرین", timeoutMs = 45_000)
    }

    private fun waitAnyOf(vararg texts: String, timeoutMs: Long = 30_000): String? {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            texts.firstOrNull { nodeExists(it) }?.let { return it }
            Thread.sleep(300)
        }
        return texts.firstOrNull { nodeExists(it) }
    }

    // ─────────────── a01: تمرین فیزیکی (بخش B) ───────────────

    @Test
    fun a01_physicalPractice_fullFlowWithRealEvidence() {
        ensureOnboarded()
        // خانه: کارت جدید تمرین فیزیکی
        waitText("تمرین با چرتکه واقعی")
        screenshot("17-home-physical-card")
        rule.onNodeWithText("شروع تمرین فیزیکی").performClick()

        // آماده‌سازی: شیوه هدایت‌شده + مرحله ۰ (دکمه شروع زیر فولد است — اسکرول قطعی، الگوی fix 21)
        waitText("آماده‌سازی تمرین فیزیکی")
        screenshot("18-physical-setup")
        rule.onNodeWithText("تمرین هدایت‌شده").performClick()
        rule.onNodeWithText("مرحله ۰", substring = true).performClick()
        rule.onAllNodes(hasScrollAction())[0].performScrollToNode(hasText("شروع تمرین فیزیکی"))
        rule.onNodeWithText("شروع تمرین فیزیکی").performClick()

        // جلسه فعال: سؤال بزرگ + میز کار
        waitCd("سؤال تمرین فیزیکی")
        waitText("میز کار چرتکه")
        screenshot("19-physical-question-big")
        assertTrue("کی‌پد عددی باید باشد", nodeExists("پاک‌کردن"))

        // پاسخ درست (قطعی: بانک_L0_BM_030 ⇒ ۴) — جشن + شواهد فریمی
        clickDigit(4)
        // فریم ۱ بلافاصله پس از کلیک: انیمیشن ۹۰۰ms از لحظه کلیک آغاز می‌شود،
        // پس این فریم در میانه بارش ستاره‌هاست (شواهد F.3).
        rule.onNodeWithText("بررسی پاسخ").performClick()
        frameBurst("21-celebration-frame", count = 1, intervalMs = 0)
        waitText("آفرین! درست بود")
        Thread.sleep(1300) // پایان کامل انیمیشن — فریم تثبیت‌شده با کارت بازخورد
        frameBurst("22-celebration-settled", count = 1, intervalMs = 0)

        // سؤال بعدی: پاسخ نادرست عامدانه (۹۹) → بازخورد آرام‌بخش آموزشی
        rule.onNodeWithText("سؤال بعدی").performClick()
        waitCd("سؤال تمرین فیزیکی")
        clickDigit(9)
        clickDigit(9)
        rule.onNodeWithText("بررسی پاسخ").performClick()
        waitText("اشکالی ندارد، بیا با هم نگاه کنیم")
        screenshot("23-physical-wrong-feedback")

        // پایان جلسه → خلاصه واقعی + تأیید ذخیره
        rule.onNodeWithText("پایان تمرین").performClick()
        waitText("جمع‌بندی تمرین فیزیکی")
        waitTextContaining("در دستگاه ذخیره شد")
        screenshot("24-physical-summary")

        // ادعای قابل‌اثبات: تلاش‌های فیزیکی و جلسه واقعاً در Room ثبت شده‌اند
        val repo = repository()
        val profile = runBlocking { repo.getFirstProfile() }
        assertTrue("پروفایل باید موجود باشد", profile != null)
        val attempts = runBlocking { repo.getAllAttempts(profile!!.id) }
        val physicalAttempts = attempts.filter { it.promptType.startsWith("PHYS_") }
        assertTrue("دست‌کم دو تلاش فیزیکی باید ثبت شده باشد: ${physicalAttempts.size}", physicalAttempts.size >= 2)
        assertTrue("پاسخ درست PHYS باید ثبت شده باشد", physicalAttempts.any { it.isCorrect })
        assertTrue("پاسخ نادرست PHYS باید ثبت شده باشد", physicalAttempts.any { !it.isCorrect })
        val sessions = runBlocking { repo.getRecentPhysicalSessions(profile!!.id) }
        assertTrue("جلسه تمرین فیزیکی باید ثبت شده باشد", sessions.isNotEmpty())
        assertEquals(2, sessions.first().answeredCount)
        assertEquals(1, sessions.first().correctCount)

        rule.onNodeWithText("بازگشت به خانه").performClick()
        waitText("شروع تمرین")
    }

    // ─────────────── b01: هم‌زمانی سؤال و چرتکه در دو اندازه (بخش C) ───────────────

    @Test
    fun b01_lessonQuestionAndAbacusCoVisible_twoScreenSizes() {
        ensureOnboarded()
        waitText("شروع تمرین")
        openLessonAndAssertCoVisibility("25-lesson-covis-normal")

        // اندازه کوچک واقعی: wm size/density تغییر می‌کند و اکتیویتی بازسازی می‌شود
        try {
            device.executeShellCommand("wm size 720x1280")
            device.executeShellCommand("wm density 320")
            device.waitForIdle(2_000)
            rule.activityRule.scenario.recreate()
            waitText("شروع تمرین", timeoutMs = 40_000)
            openLessonAndAssertCoVisibility("26-lesson-covis-small")
        } finally {
            device.executeShellCommand("wm size reset")
            device.executeShellCommand("wm density reset")
            device.waitForIdle(2_000)
            rule.activityRule.scenario.recreate()
            waitText("شروع تمرین", timeoutMs = 40_000)
        }
    }

    private fun openLessonAndAssertCoVisibility(shotName: String) {
        rule.onNodeWithText("شروع تمرین").performClick()
        waitCd("سؤال:")
        waitCd("مقدار فعلی چرتکه")

        val root = rule.onRoot(useUnmergedTree = true).fetchSemanticsNode()
        val viewport = root.boundsInRoot
        val questionNodes = rule.onAllNodes(SemanticsMatcher("سؤال") { node ->
            node.config.getOrNull(SemanticsProperties.ContentDescription)?.any { it.startsWith("سؤال:") } == true
        }).fetchSemanticsNodes()
        val abacusNodes = rule.onAllNodes(SemanticsMatcher("چرتکه") { node ->
            node.config.getOrNull(SemanticsProperties.ContentDescription)?.any { it.startsWith("مقدار فعلی چرتکه") } == true
        }).fetchSemanticsNodes()
        assertTrue("سؤال در درخت نیست", questionNodes.isNotEmpty())
        assertTrue("چرتکه در درخت نیست", abacusNodes.isNotEmpty())

        val qBounds = questionNodes.first().boundsInRoot
        val aBounds = abacusNodes.first().boundsInRoot
        // ادعای هسته بخش C: سؤال و چرتکه هم‌زمان کاملاً داخل viewport بدون اسکرول
        assertTrue("سؤال بیرون از دید است: $qBounds / $viewport", qBounds.top >= viewport.top && qBounds.bottom <= viewport.bottom)
        assertTrue("چرتکه بیرون از دید است: $aBounds / $viewport", aBounds.top >= viewport.top && aBounds.bottom <= viewport.bottom)
        // دکمه بررسی در ناحیه جزئیاتِ اسکرول‌پذیر است؛ با اسکرول قطعی قابل‌دسترس می‌شود
        rule.onAllNodes(hasScrollAction())[0].performScrollToNode(hasText("بررسی پاسخ"))
        val checkNodes = rule.onAllNodesWithText("بررسی پاسخ").fetchSemanticsNodes()
        assertTrue("دکمه بررسی پاسخ نیست", checkNodes.isNotEmpty())
        val cBounds = checkNodes.first().boundsInRoot
        assertTrue("دکمه بررسی پس از اسکرول بیرون از دید است: $cBounds / $viewport", cBounds.top >= viewport.top && cBounds.bottom <= viewport.bottom)
        screenshot(shotName)
        // خروج به خانه برای تکرار در اندازه بعدی
        rule.onNodeWithText("پایان جلسه").performClick()
        waitText("شروع تمرین", timeoutMs = 40_000)
    }

    // ─────────────── c01: فریم‌های انیمیشن حرکت مهره (بخش F.3) ───────────────

    @Test
    fun c01_beadMoveAnimation_frameEvidence() {
        ensureOnboarded()
        waitText("شروع تمرین")
        rule.onNodeWithText("شروع تمرین").performClick()
        waitCd("مقدار فعلی چرتکه")

        // حرکت واقعی مهره: فعال‌کردن مهره زمینی شماره ۱ ستون یکان (CD قطعی)
        val earthBeadMatcher = SemanticsMatcher("مهره یکان") { node ->
            node.config.getOrNull(SemanticsProperties.ContentDescription)?.any {
                it.contains("ستون یکان") && it.contains("مهره زمینی شماره ۱")
            } == true
        }
        assertTrue(
            "مهره زمینی یکان یافت نشد",
            rule.onAllNodes(earthBeadMatcher).fetchSemanticsNodes().isNotEmpty(),
        )
        rule.onAllNodes(earthBeadMatcher)[0].performClick()

        // رشته فریم: میانه انیمیشن + حالت تثبیت‌شده (دو فریم متفاوت)
        frameBurst("27-beadmove-frame", count = 2, intervalMs = 90)
        // وضعیت بعدی واقعی: مهره دوم — فریم متفاوت قطعی
        rule.onAllNodes(SemanticsMatcher("مهره یکان ۲") { node ->
            node.config.getOrNull(SemanticsProperties.ContentDescription)?.any {
                it.contains("ستون یکان") && it.contains("مهره زمینی شماره ۲")
            } == true
        })[0].performClick()
        Thread.sleep(250)
        frameBurst("28-beadmove-settled", count = 1, intervalMs = 0)

        // بازگشت به خانه تا آزمون‌های بعدی (audio probe) حالت تمیز داشته باشند
        rule.onNodeWithText("پایان جلسه").performClick()
        waitText("شروع تمرین", timeoutMs = 40_000)
    }

    @After
    fun resetScreenSize() {
        // اطمینان: هر تغییر اندازه/چگالی حتماً برگردانده می‌شود
        device.executeShellCommand("wm size reset")
        device.executeShellCommand("wm density reset")
    }

    // ─────────────── d01: مسیر ماجراجویی با داده واقعی (بخش A) ───────────────

    @Test
    fun d01_adventurePath_realMasteryAndFunctionalStart() {
        ensureOnboarded()
        waitText("مسیر ماجراجویی")
        rule.onAllNodes(hasScrollAction())[0].performScrollToNode(hasText("مسیر ماجراجویی"))
        rule.onNodeWithText("مسیر ماجراجویی").performClick()
        waitText("مسیر ماجراجویی تو")
        // ایستگاه فعلی واقعی (پروفایل تازه ⇒ L0) در پایین نقشه است — اسکرول قطعی پیش از ثبت/کلیک
        waitText("از همین‌جا شروع کن")
        rule.onAllNodes(hasScrollAction())[0].performScrollToNode(hasText("از همین‌جا شروع کن"))
        device.waitForIdle(1_000)
        screenshot("29-adventure-path")
        // ادعای عملکردی: کلیک ایستگاه فعلی باید درس همان مهارت را واقعاً باز کند
        val currentNode = rule.onAllNodes(SemanticsMatcher("ایستگاه فعلی") { node ->
            node.config.getOrNull(SemanticsProperties.ContentDescription)?.any {
                it.contains("ایستگاه فعلی تو")
            } == true
        }).fetchSemanticsNodes()
        assertTrue("ایستگاه فعلی در نقشه یافت نشد", currentNode.isNotEmpty())
        rule.onAllNodes(SemanticsMatcher("ایستگاه فعلی") { node ->
            node.config.getOrNull(SemanticsProperties.ContentDescription)?.any {
                it.contains("ایستگاه فعلی تو")
            } == true
        })[0].performClick()
        waitCd("سؤال:")
        waitCd("مقدار فعلی چرتکه")
        // تمایز ساختاری شواهد: کارت راهنمای گام‌به‌گام باز می‌شود (چیدمان متفاوت از فریم‌های c01)
        rule.onNodeWithText("راهنما").performClick()
        waitTextContaining("گام")
        screenshot("30-adventure-path-starts-lesson")
        rule.onNodeWithText("پایان جلسه").performClick()
        waitText("شروع تمرین", timeoutMs = 40_000)
    }
}
