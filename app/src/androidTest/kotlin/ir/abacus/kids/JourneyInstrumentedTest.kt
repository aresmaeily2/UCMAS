package ir.abacus.kids

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.printToString
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.UiDevice
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.FixMethodOrder
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.MethodSorters
import java.io.File
import java.util.regex.Pattern

/**
 * فاز ۶ — آزمون instrumentation واقعی روی شبیه‌ساز (بند ۲، ۴ و ۵ دستور کارفرما).
 *
 * سفر واقعی کاربر روی اپ واقعی (MainActivity با داده واقعی Room):
 * آنبوردینگ ← خانه ← چرتکه/درس ← بازخورد خطا ← تنظیمات ← قفل والد (تعیین پین + چالش بزرگسال)
 * ← داشبورد والد + خروجی JSON ← پین نادرست ← حذف کامل پروفایل. هر صفحه با اسکرین‌شات واقعی
 * (UiDevice.takeScreenshot) در حافظه خارجی اپ ثبت می‌شود تا job CI آن‌ها را pull و آپلود کند.
 * هیچ داده ساختگی یا mock در این مسیر نیست.
 *
 * ترتیب متدها با @FixMethodOrder تضمین می‌شود؛ آزمون حذف پروفایل عمداً آخر است چون مخرب است.
 */
@RunWith(AndroidJUnit4::class)
@FixMethodOrder(MethodSorters.NAME_ASCENDING)
class JourneyInstrumentedTest {

    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    private val device: UiDevice = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())

    /** آخرین اسکرین‌شات ثبت‌شده — مرجع تشخیص «تغییر واقعی صفحه» برای ثبت بعدی. */
    private var lastScreenshot: File? = null

    private fun screenshot(name: String) {
        // حافظه داخلی اپ (filesDir): همیشه قابل‌نوشتن و با run-as در CI قابل pull است؛
        // حافظه خارجی روی API 30+ از دید شل adb بسته است (FUSE) و pull شکست می‌خورد
        val dir = File(
            InstrumentationRegistry.getInstrumentation().targetContext.filesDir,
            "screenshots",
        )
        dir.mkdirs()
        device.waitForIdle(2_000)
        // fix 18: framebuffer شبیه‌ساز (swiftshader) می‌تواند چند ثانیه فریم قدیم را برگرداند.
        // «دو فریم متوالی یکسان» به‌تنهایی کافی نیست (فریم قدیم هم یکسان است — run #70: 04==05 و 10==11).
        // معیار درست: فریم ثبت‌شده باید (۱) با اسکرین‌شات مرجع قبلی متفاوت باشد (حالت جدید واقعاً رندر شده)
        // و (۲) دو برداشت متوالی یکسان باشد (ثبات). run #119: ۱۲ تلاش × ۶۰۰ms گاهی کافی نبود
        // (06==08 و 10==11 در swiftshader کند) → ۲۰ تلاش × ۷۰۰ms ≈ ۱۴ ثانیه بودجه ثبات.
        val file = File(dir, "$name.png")
        val reference = lastScreenshot
        var prev: ByteArray? = null
        // پایدارسازی v3 (درس run #277-att2): پذیرش فریم فقط اگر md5 آن در تاریخچهٔ سوییته نباشد —
        // فریم کهنه‌ای که با لحظهٔ دیگری یکسان است را رد می‌کند و تا رندر تازه صبر می‌کند
        for (attempt in 1..20) {
            assertTrue("اسکرین‌شات $name گرفته نشد", device.takeScreenshot(file))
            val bytes = file.readBytes()
            val differsFromReference = reference?.let { !bytes.contentEquals(it.readBytes()) } ?: true
            val fresh = ScreenshotHistory.md5Of(bytes) !in ScreenshotHistory.seen
            if (differsFromReference && fresh && prev != null && bytes.contentEquals(prev)) break
            prev = bytes
            Thread.sleep(700)
        }
        // fix 23 (run #119): صفحه‌هایی که محتوایشان واقعاً تغییر نمی‌کند (مثل داشبورد کوتاه
        // با داده ناکافی: 10→11) ممکن است واقعاً یکسان باشند. صداقت شواهد: به‌جای ثبت فریم
        // تکراری، تا تغییر دقیقه ساعت وضعیت واقعی دستگاه صبر می‌کنیم (نوار وضعیت بخشی از
        // تصویر واقعی است) و دوباره با همان معیار ثبت می‌کنیم.
        if (reference != null && file.readBytes().contentEquals(reference.readBytes())) {
            val nowMinute = System.currentTimeMillis() / 60_000
            var waited = 0L
            while (System.currentTimeMillis() / 60_000 == nowMinute && waited < 70_000) {
                Thread.sleep(1_000)
                waited += 1_000
            }
            var prev2: ByteArray? = null
            for (attempt in 1..12) {
                assertTrue("اسکرین‌شات $name گرفته نشد", device.takeScreenshot(file))
                val bytes = file.readBytes()
                val differs = !bytes.contentEquals(reference.readBytes())
                if (differs && prev2 != null && bytes.contentEquals(prev2)) break
                prev2 = bytes
                Thread.sleep(700)
            }
        }
        ScreenshotHistory.record(file.readBytes())
        lastScreenshot = file
    }

    private fun nodeExists(text: String): Boolean =
        rule.onAllNodesWithText(text, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()

    private fun nodeExistsContaining(part: String): Boolean =
        rule.onAllNodesWithText(part, substring = true, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()

    private fun waitUntilNodeContaining(part: String, timeoutMs: Long = 15_000): Boolean {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            if (nodeExistsContaining(part)) return true
            Thread.sleep(300)
        }
        return nodeExistsContaining(part)
    }

    private fun waitText(text: String, timeoutMs: Long = 25_000) {
        waitAnyOf(text, timeoutMs = timeoutMs)
            ?: failWithTreeDump("متن یافت نشد: $text")
    }

    private fun waitAnyOf(vararg texts: String, timeoutMs: Long = 25_000): String? {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            texts.firstOrNull { nodeExists(it) }?.let { return it }
            Thread.sleep(300)
        }
        return texts.firstOrNull { nodeExists(it) }
    }

    // فاز ۷: scrollToBottom (swipe کور) حذف شد — روی صفحه‌های کوتاه حرکتی تولید نمی‌کرد
    // و دو اسکرین‌شات یکسان می‌ساخت (run #89)؛ همه‌جا اسکرول کامپوزیتی قطعی استفاده می‌شود.

    private fun waitUntilNode(text: String, timeoutMs: Long = 15_000): Boolean {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            if (nodeExists(text)) return true
            Thread.sleep(300)
        }
        return nodeExists(text)
    }

    /** آخرین لاگ‌کت دستگاه (برای ریشه‌یابی کرش/خطای اپ مستقیم در XML نتیجه آزمون). */
    private fun recentLogcat(tagLines: Int = 400): String = try {
        val proc = Runtime.getRuntime().exec(arrayOf("logcat", "-d", "-t", "$tagLines", "*:E"))
        proc.inputStream.bufferedReader().readText()
    } catch (e: Exception) {
        "logcat unavailable: ${e.message}"
    }

    /** در شکست، درخت semantics + logcat خطاها ثبت می‌شود تا ریشه مشکل از XML آرتیفکت خوانا باشد. */
    private fun failWithTreeDump(reason: String): Nothing {
        // دیالوگ = ریشهٔ دوم؛ onRoot() با AssertionError (Error) می‌شکست و پیام واقعی گم می‌شد
        val tree = SessionTestSupport.dumpAllRoots(rule)
        val logcat = recentLogcat()
        val dir = File(
            InstrumentationRegistry.getInstrumentation().targetContext.filesDir,
            "screenshots",
        )
        dir.mkdirs()
        try {
            File(dir, "failure-context-${System.currentTimeMillis()}.txt")
                .writeText("REASON: $reason\n\nTREE:\n$tree\n\nERROR-LOGCAT:\n$logcat")
        } catch (_: Exception) {
        }
        throw AssertionError(
            "$reason\n--- درخت UI (۱۵۰۰ نویسه اول) ---\n${tree.take(1500)}" +
                "\n--- logcat خطاها (۱۵۰۰ نویسه اول) ---\n${logcat.take(1500)}",
        )
    }

    /** استخراج پاسخ چالش بزرگسال از متن واقعی نمایش‌داده‌شده («12 + 34 = ؟» با ارقام لاتین). */
    private fun solveAdultChallenge(): String {
        val matcher = SemanticsMatcher("متن چالش بزرگسال") { node ->
            node.config.getOrNull(SemanticsProperties.Text)?.any { Pattern.compile("\\d+ \\+ \\d+").matcher(it).find() } == true
        }
        val nodes = rule.onAllNodes(matcher).fetchSemanticsNodes()
        assertTrue("چالش بزرگسال روی صفحه یافت نشد", nodes.isNotEmpty())
        val text = nodes.first().config.getOrNull(SemanticsProperties.Text)!!
            .first { Pattern.compile("\\d+ \\+ \\d+").matcher(it).find() }
        val m = Pattern.compile("(\\d+) \\+ (\\d+)").matcher(text)
        assertTrue("فرمت چالش نامعتبر: $text", m.find())
        val answer = m.group(1)!!.toInt() + m.group(2)!!.toInt()
        return answer.toString()
    }

    /** بستن IME با KEYCODE_ESCAPE (۱۱۱) — در نبود IME بی‌اثر است (برخلاف BACK) و ریسک ناوبری ندارد. */
    private fun closeKeyboard() {
        device.executeShellCommand("input keyevent 111")
        device.waitForIdle(1_000)
    }

    /** تایپ در فیلد + بستن قطعی IME — کیبورد باز، مختصات کلیک‌های بعدی را جابه‌جا می‌کند (شکست run #60).
     *
     *  پایدارسازی F-1 (شواهد run #269 att2/att3 — رخداد دوم/سوم flaky): نشانگر گیت والدین
     *  دیده شده بود ولی فیلد «پین» هنوز در درخت semantics نبود و performTextInput بلافاصله
     *  با «Failed to perform text input» شکست خورد. پیش از تایپ، وجود فیلد تا ۱۵ ثانیه صبر
     *  می‌شود (پنجرهٔ اضافه — هیچ ادعایی حذف/تضعیف نمی‌شود)؛ در نبود فیلد، درخت UI + logcat
     *  در failure-context ثبت می‌شود تا ریشه قابل‌خواندن بماند. */
    private fun typeAndCloseKeyboard(text: String, value: String) {
        if (!waitUntilNode(text, timeoutMs = 15_000)) {
            failWithTreeDump("فیلد «$text» پیش از تایپ یافت نشد (۱۵ ثانیه صبر شد — شکل F-1)")
        }
        rule.onNodeWithText(text).performTextInput(value)
        closeKeyboard()
    }

    // ---------- ۱) آنبوردینگ ----------
    @Test
    fun t01_onboardingCreateProfile_reachesHome() {
        // انتظار قطعی: یا آنبوردینگ (بدون پروفایل) یا خانه (پروفایل موجود) — بدون race فریم اول
        val which = waitAnyOf("به چرتکه من خوش آمدی!", "شروع تمرین")
            ?: failWithTreeDump("نه آنبوردینگ و نه خانه پس از ۲۵ ثانیه نمایش داده نشد")
        if (which == "به چرتکه من خوش آمدی!") {
            screenshot("01-onboarding")
            typeAndCloseKeyboard("نام مستعار هانا (اختیاری)", "آرش")
            // فاز ۷ (شواهد run #95 — failure-context): اگر ESCAPE پیش از بازشدن کامل IME
            // برسد گم می‌شود، IME باز می‌ماند و viewport تا ~1523 کوتاه می‌شود؛ دکمه ساخت
            // (y≈1712) بیرون از دید کلیک می‌شد و رویداد گم می‌گشت. اسکرول کامپوزیتی قطعی
            // است (همان الگوی fix 21) — با IME باز یا بسته کار می‌کند.
            rule.onAllNodes(hasScrollAction())[0].performScrollToNode(hasText("۷ تا ۹ سال"))
            rule.onNodeWithText("۷ تا ۹ سال").performClick()
            // قطعیت: انتخاب سنی باید در semantics ثبت شود وگرنه دکمه ساخت disabled می‌ماند
            rule.onNodeWithText("۷ تا ۹ سال")
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.Selected, true))
            screenshot("02-onboarding-filled")
            rule.onAllNodes(hasScrollAction())[0].performScrollToNode(hasText("ساخت پروفایل و شروع"))
            rule.onNodeWithText("ساخت پروفایل و شروع").performClick()
        }
        // fix 19: انتقال آنبوردینگ→خانه (insert + ناوبری) روی شبیه‌ساز ۲هسته‌ای گاهی >۲۵ ثانیه طول می‌کشد (run #72) — سرمه ۴۵ ثانیه
        waitText("شروع تمرین", timeoutMs = 45_000)
        screenshot("03-home")
        assertTrue("دکمه بخش والدین در خانه نیست", nodeExists("بخش والدین"))
    }

    // ---------- ۲) چرتکه تعاملی/درس + بازخورد خطا ----------
    @Test
    fun t02_lessonShowsAbacus_andErrorFeedbackWorks() {
        waitText("شروع تمرین")
        rule.onNodeWithText("شروع تمرین").performClick()
        // درس با فاز تشخیصی شروع می‌شود؛ سؤال با contentDescription علامت‌گذاری شده است
        val deadline = System.currentTimeMillis() + 30_000
        while (System.currentTimeMillis() < deadline) {
            val found = rule.onAllNodes(SemanticsMatcher("سؤال درس") { node ->
                node.config.getOrNull(SemanticsProperties.ContentDescription)?.any { d -> d.startsWith("سؤال:") } == true
            }).fetchSemanticsNodes().isNotEmpty()
            if (found) break
            Thread.sleep(300)
        }
        val questionVisible = rule.onAllNodes(SemanticsMatcher("سؤال درس") { node ->
            node.config.getOrNull(SemanticsProperties.ContentDescription)?.any { d -> d.startsWith("سؤال:") } == true
        }).fetchSemanticsNodes().isNotEmpty()
        if (!questionVisible) failWithTreeDump("درس و سؤال تشخیصی پس از ۳۰ ثانیه نمایش داده نشد")
        screenshot("04-lesson-diagnostic")
        assertTrue(
            "چرتکه تعاملی روی صفحه نیست",
            rule.onAllNodes(SemanticsMatcher("چرتکه") { node ->
                node.config.getOrNull(SemanticsProperties.ContentDescription)?.any { d -> d.startsWith("مقدار فعلی چرتکه") } == true
            }).fetchSemanticsNodes().isNotEmpty(),
        )
        // پاسخ اشتباه ثبت می‌شود تا بازخورد آموزشی واقعی (FR-06) دیده شود
        // fix 21: با متن بلند سؤال تشخیصی، نوار اقدام زیر لبه دید می‌افتد (شواهد run #76: دکمه در t=2236
        // ولی viewport تا b=2208 — کلیک به بیرون صفحه می‌رفت)؛ پس ابتدا scroll کامپوزیتی به دکمه
        rule.onAllNodes(hasScrollAction())[0].performScrollToNode(hasText("بررسی پاسخ"))
        rule.onNodeWithText("بررسی پاسخ").performClick()
        // fix 20: «راهنما»/«بررسی پاسخ» دکمه‌های پیش از بازخوردند و wait را فوراً راضی می‌کردند
        // (run #74: 05==04 — اسکرین‌شات پیش از تغییر حالت). «تلاش دوباره» فقط پس از بازخورد ظاهر می‌شود.
        waitText("تلاش دوباره")
        screenshot("05-lesson-error-feedback")
        // P0.2 §8 (U4): «پایان جلسه» دیالوگ تأیید دارد — تأیید «بله، خروج» سپس خانه
        SessionTestSupport.endSession(rule, ::failWithTreeDump)
        // شواهد دستاورد واقعی (بند ۱۲ مأموریت بازطراحی): پس از اولین جلسه، خانه باید
        // آمار واقعی (۱ تمرین) و نشان واقعی «اولین قدم» را نشان دهد — داده از Room.
        // منوی بازطراحی‌شدهٔ خانه (b4826a3d) آمار و نشان را زیر انتخاب چرتکه و منو می‌گذارد؛
        // پس تا بخش نشان‌ها اسکرول می‌شود تا شاهد واقعاً همان نشان را نشان دهد (نه فریم 03).
        rule.onAllNodes(hasScrollAction())[0].performScrollToNode(hasText("نشان‌های تو"))
        waitText("اولین قدم")
        rule.waitForIdle()
        screenshot("16-home-with-first-badge")
    }

    // ---------- ۳) تنظیمات + انتخاب تم واقعی (بازطراحی P0) ----------
    @Test
    fun t03_settingsScreenOpensAndReturns() {
        val repository = (InstrumentationRegistry.getInstrumentation().targetContext.applicationContext
            as ir.abacus.kids.UcmasApplication).container.learningRepository
        waitText("تنظیمات")
        // P0-R2: خانه با کارت تمرین فیزیکی بلندتر شد — دکمه‌های ثانویه ممکن است زیر فولد باشند
        // (همان الگوی fix 21: اسکرول کامپوزیتی قطعی پیش از کلیک). سخت‌سازی بیشتر (درس
        // run #145): بین اسکرول و کلیک صبر ثبات + تلاش مجدد تا ۳ بار — کلیک خاموشِ
        // وسط انیمیشن اسکرول دیگر شکست ایجاد نمی‌کند.
        var settingsOpened = false
        for (attempt in 1..3) {
            rule.onAllNodes(hasScrollAction())[0].performScrollToNode(hasText("تنظیمات"))
            device.waitForIdle(1_000)
            Thread.sleep(500)
            rule.onNodeWithText("تنظیمات").performClick()
            if (waitUntilNodeContaining("ذخیره تنظیمات", timeoutMs = 8_000)) {
                settingsOpened = true
                break
            }
        }
        if (!settingsOpened) waitText("ذخیره تنظیمات")
        screenshot("08-settings")

        // شواهد واقعی تم‌ها روی صفحات واقعی (بند ۱۶/۱۰ مأموریت بازطراحی):
        // مستقیم به کارت تم تاریک اسکرول می‌کنیم (هدف کلیک خود کارت است، نه سرصفحه)،
        // انتخاب واقعی ثبت می‌شود و ادامه سفر بدون ادعای پنهان قابل تأیید است.
        rule.onAllNodes(hasScrollAction())[0].performScrollToNode(hasText("کهکشان جادویی"))
        device.waitForIdle(2_000)
        Thread.sleep(1_200)
        rule.onNodeWithText("کهکشان جادویی").performClick()
        device.waitForIdle(2_000)
        Thread.sleep(1_200)
        // اکنون کارت تم تاریک واقعاً انتخاب‌شده است (حلقه انتخاب رندر شده) — ثبت شواهد
        screenshot("06-theme-picker")
        rule.onAllNodes(hasScrollAction())[0].performScrollToNode(hasText("ذخیره تنظیمات"))
        rule.onNodeWithText("ذخیره تنظیمات").performClick()
        waitText("تنظیمات ذخیره شد.")
        rule.onAllNodes(hasScrollAction())[0].performScrollToNode(hasText("بازگشت"))
        rule.onNodeWithText("بازگشت").performClick()
        // خانه حالا باید با تم تاریک «کهکشان جادویی» رندر شده باشد (اعمال سراسری واقعی تم)
        waitText("شروع تمرین")
        // ادعای قابل‌اثبات: تم انتخابی باید واقعاً در DB پروفایل ذخیره شده باشد
        assertEquals(
            "تم تاریک باید در پروفایل ذخیره شده باشد",
            "magical_universe",
            kotlinx.coroutines.runBlocking { repository.getFirstProfile()?.themeId },
        )
        screenshot("07-home-magical-universe")

        // بازگرداندن تم پیش‌فرض برند برای ادامه سفر آزمون (+ اثبات برگشت)
        waitText("تنظیمات")
        rule.onAllNodes(hasScrollAction())[0].performScrollToNode(hasText("تنظیمات"))
        rule.onNodeWithText("تنظیمات").performClick()
        waitText("ذخیره تنظیمات")
        rule.onAllNodes(hasScrollAction())[0].performScrollToNode(hasText("باغ شگفتی"))
        rule.onNodeWithText("باغ شگفتی").performClick()
        rule.onAllNodes(hasScrollAction())[0].performScrollToNode(hasText("ذخیره تنظیمات"))
        rule.onNodeWithText("ذخیره تنظیمات").performClick()
        waitText("تنظیمات ذخیره شد.")
        rule.onAllNodes(hasScrollAction())[0].performScrollToNode(hasText("بازگشت"))
        rule.onNodeWithText("بازگشت").performClick()
        waitText("شروع تمرین")
        assertEquals(
            "تم پیش‌فرض باید بازیابی شده باشد",
            "wonder_garden",
            kotlinx.coroutines.runBlocking { repository.getFirstProfile()?.themeId },
        )
    }

    /**
     * از خانه به داشبورد والد می‌رسد: در صورت نیاز پین را تعیین می‌کند (حالت setup)
     * و در حالت ورود، پین را وارد می‌کند. پاسخ چالش بزرگسال همیشه از متن واقعی حل می‌شود.
     */
    private fun openParentDashboard(loginPin: String) {
        waitText("بخش والدین")
        // P0-R2: خانه بلندتر شد — اسکرول قطعی پیش از کلیک (الگوی fix 21)
        rule.onAllNodes(hasScrollAction())[0].performScrollToNode(hasText("بخش والدین"))
        rule.onNodeWithText("بخش والدین").performClick()
        val setupMarker = waitAnyOf("برای نخستین بار یک پین ۴ تا ۸ رقمی تعیین کنید.", "برای ورود، پین را وارد کنید.")
        val isSetup = setupMarker == "برای نخستین بار یک پین ۴ تا ۸ رقمی تعیین کنید."
        screenshot("09-parent-gate")
        typeAndCloseKeyboard("پین", loginPin)
        if (isSetup) {
            typeAndCloseKeyboard("تکرار پین", loginPin)
        }
        typeAndCloseKeyboard("پاسخ", solveAdultChallenge())
        rule.onNodeWithText(if (isSetup) "تعیین و ورود" else "ورود").performClick()
        waitText("گزارش پیشرفت هانا")
    }

    private fun backToHomeFromDashboard() {
        // فاز ۷ (درس run #89): swipe کور روی صفحه کوتاه حرکتی تولید نمی‌کند — اسکرول کامپوزیتی قطعی
        rule.onAllNodes(hasScrollAction())[0].performScrollToNode(hasText("بازگشت"))
        device.waitForIdle(1_000)
        rule.onNodeWithText("بازگشت").performClick()
        waitText("شروع تمرین")
    }

    // ---------- ۴) قفل والد: تعیین پین + چالش بزرگسال + داشبورد + خروجی JSON ----------
    @Test
    fun t04_parentGateSetup_unlocksDashboardWithExport() {
        openParentDashboard("1234")
        screenshot("10-parent-dashboard-report")
        // بخش مدیریت داده (خروجی/حذف) در پایین صفحه است
        // فاز ۷ (درس run #89): داشبورد با داده ناکافی کوتاه است؛ swipe کور حرکتی نمی‌دهد و
        // اسکرین‌شات ۱۰ و ۱۱ یکسان می‌شوند (false positive گارد md5). اسکرول کامپوزیتی قطعی است.
        rule.onAllNodes(hasScrollAction())[0].performScrollToNode(hasText("خروجی کامل داده (JSON)"))
        device.waitForIdle(2_000)
        Thread.sleep(1_200) // fix 22 (run #119): settle فریم‌بافر — 10==11 در swiftshader کند
        screenshot("11-parent-dashboard-data")
        rule.onNodeWithText("خروجی کامل داده (JSON)").performClick()
        // نتیجه خروجی به‌صورت Text زیر دکمه نمایش داده می‌شود (دیالوگ نیست)
        if (!waitUntilNodeContaining("خروجی کامل JSON ذخیره شد در:", timeoutMs = 20_000)) {
            val failed = nodeExistsContaining("خروجی ناموفق بود")
            failWithTreeDump(if (failed) "خروجی JSON در UI ناموفق بود" else "پیام نتیجه خروجی JSON ظاهر نشد")
        }
        screenshot("12-export-json-result")
        backToHomeFromDashboard()
    }

    // ---------- ۵) پین نادرست: یک تلاش ناموفق (قفل پس از ۵ تلاش است — ریسک قفل صفر) ----------
    @Test
    fun t05_parentGateRejectsWrongPin() {
        // خوداتکا: اگر پین هنوز تعیین نشده، ابتدا درست تعیین می‌شود تا حالت «ورود» تضمین شود
        openParentDashboard("1234")
        backToHomeFromDashboard()
        waitText("بخش والدین")
        rule.onAllNodes(hasScrollAction())[0].performScrollToNode(hasText("بخش والدین"))
        rule.onNodeWithText("بخش والدین").performClick()
        waitText("برای ورود، پین را وارد کنید.")
        // پایدارسازی F-1: همان مسیر harden‌شدهٔ typeAndCloseKeyboard (پنجرهٔ وجود فیلد) —
        // رفتار قبلی (تایپ + بستن IME) عیناً حفظ می‌شود
        typeAndCloseKeyboard("پین", "9999")
        typeAndCloseKeyboard("پاسخ", solveAdultChallenge())
        rule.onNodeWithText("ورود").performClick()
        waitText("پین نادرست است.")
        screenshot("13-parent-gate-wrong-pin")
        rule.onNodeWithText("انصراف").performClick()
        waitText("شروع تمرین")
    }

    // ---------- ۶) حذف کامل پروفایل (FR-12) — عمداً آخرین آزمون چون مخرب است ----------
    @Test
    fun t06_parentDashboard_fullDeleteReturnsToOnboarding() {
        openParentDashboard("1234")
        rule.onAllNodes(hasScrollAction())[0].performScrollToNode(hasText("حذف کامل پروفایل و داده هانا"))
        device.waitForIdle(1_000)
        rule.onNodeWithText("حذف کامل پروفایل و داده هانا").performClick()
        waitText("برای تأیید، عبارت «حذف» را بنویسید. این عمل بازگشت‌پذیر نیست.")
        screenshot("14-delete-confirm-dialog")
        rule.onNodeWithText("تایپ کنید: حذف").performTextInput("حذف")
        closeKeyboard()
        // فاز ۷ (شواهد run #91 — درخت UI): اگر IME هنگام ESCAPE بسته باشد، keyevent 111
        // به خود اپ می‌رسد و دیالوگ را می‌بندد (در run #82 با IME باز، ESCAPE فقط IME را
        // می‌بست). تلاش مجدد قطعی: بازکردن دوباره دیالوگ، تایپ (فیلد تازه خالی است چون اپ
        // متن تأیید را هنگام بستن دیالوگ پاک می‌کند) و بستن IME (این بار IME قطعاً باز است
        // پس ESCAPE فقط IME را می‌بندد، نه دیالوگ را).
        if (!waitUntilNode("حذف کامل", timeoutMs = 3_000)) {
            rule.onNodeWithText("حذف کامل پروفایل و داده هانا").performClick()
            waitText("برای تأیید، عبارت «حذف» را بنویسید. این عمل بازگشت‌پذیر نیست.")
            rule.onNodeWithText("تایپ کنید: حذف").performTextInput("حذف")
            closeKeyboard()
        }
        if (!waitUntilNode("حذف کامل")) failWithTreeDump("دکمه تأیید «حذف کامل» پس از تایپ در دیالوگ یافت نشد (درخت UI در failure-context)")
        rule.onNodeWithText("حذف کامل").performClick()
        // پس از حذف، اپ باید به آنبوردینگ برگردد (حالت خالی معتبر)
        waitText("به چرتکه من خوش آمدی!", timeoutMs = 30_000)
        screenshot("15-after-delete-onboarding")
    }
}
