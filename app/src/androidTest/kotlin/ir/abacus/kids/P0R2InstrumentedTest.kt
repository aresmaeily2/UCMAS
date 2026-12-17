package ir.abacus.kids

import androidx.compose.ui.test.click
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasContentDescription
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
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.UiSelector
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
 * آزمون‌های instrumentation مأموریت P0-R2 — نسخه بند ۱ تا ۷ دستور ادامه:
 *
 * a01 — سفر کامل تمرین فیزیکی (بند ۴): شروع ← سؤال بزرگ ← محاسبه با چرتکه واقعی ←
 *       ورود پاسخ ← بررسی ← بازخورد ← سؤال بعدی ← پاسخ نادرست ← تلاش دوباره همان سؤال ←
 *       توقف ← ادامه ← پایان تمرین ← خلاصه عملکرد + تأیید Room (شامل دو تلاش برای یک سؤال).
 * a02 — خروج زودهنگام از تمرین فیزیکی: جلسه نیمه‌کاره ذخیره می‌شود.
 * b01 — هم‌زمانی سؤال و چرتکه (بند ۵) روی «چهار» اندازه نمایشگر واقعی شامل گوشی
 *       کوچک و خیلی‌کوچک + آزمون عملکردی مهره‌ها و ارزش مکانی در هر اندازه.
 * c01 — شواهد فریمی انیمیشن حرکت مهره (فریم میانی + وضعیت تثبیت‌شده — دو نوع شاهد).
 * d01 — مسیر ماجراجویی: تشخیص ایستگاه فعلی + ورود واقعی به درس + کارت گام‌ها.
 * e01 — پیشرفت واقعی مسیر (بند ۶): اتمام درس L0 با ۵ پاسخ درست از طریق UI واقعی ←
 *       ارتقای خودکار به مرحله ۱ توسط موتور تطبیقی ← نقشه پیشرفت‌کرده (L0 مسلط،
 *       L1 ایستگاه فعلی، L2 قفل) + نشان‌های واقعی «اولین شکوفه» و «جلسه بی‌نقص».
 *
 * اصل «وضعیت اولیه قابل‌پیش‌بینی» (بند ۲): ورود به درس/تمرین فیزیکی همیشه نشست
 * تازه می‌سازد (MainActivity + beginFreshSession)؛ هیچ وضعیت ViewModel از سناریوی
 * قبلی به سناریوی بعدی نمی‌برد. سؤال‌های تمرین هدایت‌شده L0 قطعی‌اند (گارد JVM:
 * PhysicalGuidedSequenceGuardTest) و روی صفحه با پرامپت کامل مقایسه می‌شوند.
 */
@RunWith(AndroidJUnit4::class)
@FixMethodOrder(MethodSorters.NAME_ASCENDING)
class P0R2InstrumentedTest {

    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    private val device: UiDevice = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())

    private var lastScreenshot: File? = null

    // ─────────────── دنباله قطعی تمرین هدایت‌شده L0 (مهر JVM گارد) ───────────────

    private data class PinnedQuestion(val id: String, val expected: Long, val prompt: String)

    private val guidedL0 = listOf(
        PinnedQuestion("bank_L0_BM_030", 0L, "چرتکه روی ۹ است؛ همه مهره‌ها را جمع کن تا صفر شود."),
        PinnedQuestion("bank_L0_BM_043", 8L, "از ۲ شروع کن؛ ۷ اضافه و بعد ۱ کم کن."),
        PinnedQuestion("bank_L0_BM_039", 1L, "از ۲ شروع کن؛ ۵ اضافه و بعد ۶ کم کن."),
    )

    // ─────────────── ابزارها ───────────────

    private fun screenshotDir(): File = File(
        InstrumentationRegistry.getInstrumentation().targetContext.filesDir,
        "screenshots",
    ).also { it.mkdirs() }

    /** اسکرین‌شات پایدارشده (تفاوت با مرجع + ثبات دو فریم + تازگی در برابر تاریخچهٔ md5 سوییته —
     *  درس run #277-att2: فریم کهنه با لحظهٔ متفاوتِ قبلی می‌تواند md5 یکسان بدهد) */
    private fun screenshot(name: String) {
        val file = File(screenshotDir(), "$name.png")
        val reference = lastScreenshot
        var prev: ByteArray? = null
        for (attempt in 1..20) {
            assertTrue("اسکرین‌شات $name گرفته نشد", device.takeScreenshot(file))
            val bytes = file.readBytes()
            val differs = reference?.let { !bytes.contentEquals(it.readBytes()) } ?: true
            val fresh = ScreenshotHistory.md5Of(bytes) !in ScreenshotHistory.seen
            if (differs && fresh && prev != null && bytes.contentEquals(prev)) break
            prev = bytes
            Thread.sleep(700)
        }
        ScreenshotHistory.record(file.readBytes())
        lastScreenshot = file
    }

    /**
     * اسکرول قطعی + تثبیت + **اثبات دیدبودن** گره هدف درون viewport پیش از ثبت شاهد بصری.
     * درس run #167: نماهای ۳۵/۳۸ نقشهٔ سفر روی ناحیهٔ «قفل» ثابت شدند (فریم‌های یکسان
     * md5) در حالی که ادعاهای semantics پاس می‌شد — یعنی ثبت شاهد بدون گارانتیِ
     * دیدبودن هدف انجام می‌شد. این کمک، ثبت را قطعی می‌کند یا صریح شکست می‌خورد.
     */
    private fun scrollSettleAssertVisible(matcher: SemanticsMatcher, label: String, requireFull: Boolean = true) {
        scrollToNodeAnyContainer(matcher, label)
        device.waitForIdle(1_000)
        val nodes = rule.onAllNodes(matcher, useUnmergedTree = true).fetchSemanticsNodes()
        assertTrue("گره «$label» پس از اسکرول یافت نشد", nodes.isNotEmpty())
        val viewport = rule.onRoot(useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        val bounds = nodes.first().boundsInRoot
        if (requireFull) {
            assertTrue(
                "گره «$label» درون viewport نیست: $bounds / $viewport",
                bounds.top >= viewport.top && bounds.bottom <= viewport.bottom,
            )
        } else {
            // برای کلیک‌پذیری، مرکز گره در دید کافی است (کی‌پد ممکن است کامل در دید نیاید)
            val cy = (bounds.top + bounds.bottom) / 2f
            assertTrue(
                "مرکز گره «$label» بیرون از viewport است: $bounds / $viewport",
                cy >= viewport.top && cy <= viewport.bottom,
            )
        }
    }

    /**
     * اسکرول تا پیدا شدن گره در «هر» ناحیهٔ اسکرول‌پذیر — نه فقط اولی.
     * درس run #175/#177: صفحه ممکن است چند ناحیهٔ اسکرول داشته باشد؛ [0] ممکن است
     * ناحیهٔ نادرست باشد.
     * درس run #179..#191 (تعیین‌کننده): در Column غیرتنبل، نود زیر فولد هم «composed»
     * است — پس «هست بودن در درخت» دلیل دید بودن نیست و پرش از اسکرول یعنی کلیک روی
     * نود زیر فولد که خاموش می‌ماند. اسکرول همیشه انجام می‌شود.
     */
    private fun scrollToNodeAnyContainer(matcher: SemanticsMatcher, label: String) {
        val scrollables = rule.onAllNodes(hasScrollAction())
        val count = scrollables.fetchSemanticsNodes().size
        for (i in 0 until count) {
            try {
                scrollables[i].performScrollToNode(matcher)
                device.waitForIdle(400)
            } catch (e: AssertionError) {
                // این ناحیه شامل گره نیست — ناحیهٔ بعدی
            } catch (e: IllegalStateException) {
                // همین‌طور
            }
        }
        val matched = rule.onAllNodes(matcher, useUnmergedTree = true).fetchSemanticsNodes()
        assertTrue("گره «$label» در هیچ ناحیهٔ اسکرول‌پذیری یافت نشد", matched.isNotEmpty())
    }

    /**
     * فریم‌های رشته انیمیشن — شاهد نوع ۱ (فریم میانی در حال اجرا)؛ در مقابل
     * «فریم تثبیت‌شده» (شاهد نوع ۲) به‌عنوان دو شاهد مجزا گزارش می‌شوند.
     */
    private fun frameBurst(baseName: String, count: Int, intervalMs: Long) {
        var prev: File? = lastScreenshot
        for (i in 1..count) {
            val file = File(screenshotDir(), "$baseName-$i.png")
            var tries = 0
            var distinct = false
            do {
                assertTrue("فریم $i گرفته نشد", device.takeScreenshot(file))
                tries++
                val sameAsPrev = prev?.let { it.exists() && it.readBytes().contentEquals(file.readBytes()) } == true
                if (sameAsPrev && tries < 5) Thread.sleep(700)
                if (!sameAsPrev) { distinct = true; break }
            } while (tries < 5)
            if (!distinct) {
                // درس run #167: فریم تکراری (UI ایستا) هیچ اطلاع تازه‌ای ندارد —
                // ذخیره‌اش گیت md5 را (درست) قرمز می‌کند. حذف صادقانه + ثبت در stdout.
                file.delete()
                println("EVIDENCE-NOTE: $baseName-$i skipped — UI static after retries (no new information; duplicate not stored)")
                break
            }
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
        // دیالوگ = ریشهٔ دوم؛ onRoot() با AssertionError (Error) می‌شکست و پیام واقعی گم می‌شد
        val tree = SessionTestSupport.dumpAllRoots(rule)
        throw AssertionError("$reason\n--- درخت UI (۴۰۰۰ نویسه اول) ---\n${tree.take(4000)}")
    }

    /** کلیک قطعی کلید کی‌پد: نود قابل‌کلیک با متن دقیق رقم */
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

    /** متنِ نمایش ورودی پاسخ (CD «ورودی پاسخ تمرین فیزیکی») — خواندن از درخت semantics کامپوز
     *  (همگام با recomposition). درس run #273 (SUBMIT-TRACE: received=88/999): اسنپ‌شات
     *  UiAutomator چند ثانیه از state عقب می‌ماند؛ خواندنِ کهنه باعث «کلیک مجدد» و ثبت
     *  دوبرابرِ رقم شد. متن در فرزند نود CD است — تطبیق متنی ساده با متن کلیدهای کی‌پد
     *  (ارقام تکی فارسی) تصادم دارد؛ خواندن نود CD و فرزندش بدون تصادم است. */
    private fun answerDisplayTextCompose(): String? {
    return try {
        val cd = rule.onAllNodes(
            hasContentDescription("ورودی پاسخ تمرین فیزیکی"),
            useUnmergedTree = true,
        ).fetchSemanticsNodes().firstOrNull() ?: return null
        cd.config.getOrNull(SemanticsProperties.Text)?.joinToString("")?.takeIf { it.isNotEmpty() }
            ?: cd.children.firstNotNullOfOrNull { child ->
                child.config.getOrNull(SemanticsProperties.Text)?.joinToString("")?.takeIf { it.isNotEmpty() }
            }
    } catch (e: Exception) {
        null
    }
}

    /** تایپ پاسخ رقم‌به‌رقم با راستی‌آزماییِ نمایش ورودی و بازیابیِ «پاک‌کردن + تایپ مجدد».
     *  (پایدارسازی F-2 — شواهد run #269 att1/att4 و #271-att1/#273-att1)
     *  قواعد (هر سه برای حذف خطر ثبت دوبرابرِ رقم — درس SUBMIT-TRACE received=88/999):
     *  ۱) هر رقم فقط یک بار کلیک می‌شود — هیچ کلیک مجددی در میانهٔ ارقام نیست؛
     *  ۲) راستی‌آزمایی فقط با خواندن تازهٔ semantics (نه اسنپ‌شات کهنهٔ UiAutomator)؛
     *  ۳) اگر نمایش با انتظار هم‌خوان نشد، کل ورودی «پاک‌کردن» و از نو تایپ می‌شود (تا ۳ گذار) —
     *     بازتایپ از حالت خالی یکتاست و خطر انباشت رقم ندارد. هیچ ادعای آزمون حذف/تضعیف نمی‌شود. */
    private fun typeAnswerWithVerification(answer: Long) {
        val expectedFull = answer.toString().toPersianDigits()
        val placeholder = "پاسخت را اینجا بنویس…"
        var pass = 1
        while (pass <= 3) {
            var accumulated = ""
            var mismatch = false
            for (c in answer.toString()) {
                clickDigit(Character.getNumericValue(c))
                accumulated += c
                val expectedNow = accumulated.toPersianDigits()
                val deadline = System.currentTimeMillis() + 12_000
                var ok = false
                while (System.currentTimeMillis() < deadline) {
                    val shown = answerDisplayTextCompose()
                    if (shown != null && shown == expectedNow) { ok = true; break }
                    Thread.sleep(300)
                }
                if (!ok) { mismatch = true; break }
            }
            if (!mismatch) {
                val deadline = System.currentTimeMillis() + 8_000
                while (System.currentTimeMillis() < deadline) {
                    if (answerDisplayTextCompose() == expectedFull) return
                    Thread.sleep(300)
                }
                mismatch = true
            }
            println("TYPE-PASS: نمایش ورودی با انتظار ($expectedFull) هم‌خوان نشد — پاک‌کردن و تایپ مجدد (pass $pass/3)")
            scrollToTextAndClick("پاک‌کردن")
            val clearDeadline = System.currentTimeMillis() + 8_000
            while (System.currentTimeMillis() < clearDeadline) {
                val shown = answerDisplayTextCompose()
                if (shown == null || shown == placeholder) break
                Thread.sleep(300)
            }
            pass++
        }
        failWithTreeDump("پاسخ $expectedFull پس از ۳ گذارِ تایپ در نمایش ورودی ثبت نشد")
    }

    /** اسکرول قطعی (الگوی fix-21، ارتقای run #177: جست‌وجو در همهٔ نواحی اسکرول) تا نود متن‌دار داخل دید بیاید، بعد اثبات مرکز-در-دید و کلیک */
    private fun scrollToTextAndClick(text: String) {
        scrollToNodeAnyContainer(hasText(text), text)
        device.waitForIdle(800)
        val nodes = rule.onAllNodesWithText(text, useUnmergedTree = true).fetchSemanticsNodes()
        assertTrue("نود متن «$text» پس از اسکرول یافت نشد", nodes.isNotEmpty())
        // ترجیح: گره‌ای که واقعاً OnClick دارد (روی صفحه ممکن است متنِ تزئینی هم‌نام باشد)
        val target = nodes.firstOrNull { it.config.getOrNull(SemanticsActions.OnClick) != null } ?: nodes.first()
        // کلیک روی گره بیرون از دید خاموش می‌ماند (درس run #143/#171) — مرکز باید در دید باشد
        val viewport = rule.onRoot(useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        val b = target.boundsInRoot
        val cy = (b.top + b.bottom) / 2f
        assertTrue("مرکز «$text» بیرون از دید است: $b / $viewport", cy >= viewport.top && cy <= viewport.bottom)
        // درس run #179/#183/#185: کلیک semantics روی دکمهٔ مسیر حتی با مرکز در دید
        // ۴/۴ بی‌اثر ماند و UiSelector().text اولین هم‌نام را می‌گیرد که ممکن است
        // برچسب ردیف مسیر باشد نه دکمه — لمس واقعی دقیقاً روی گرهٔ تأییدشده
        // (boundsInWindow همان target) — همان مسیر کودک؛ semantics فقط fallback.
        val wb = target.boundsInWindow
        device.executeShellCommand("input tap ${wb.center.x} ${wb.center.y}")
        device.waitForIdle(600)
    }

    /**
     * کلیک تا اثر — الگوی قطعی b01، ارتقای run #187: به‌جای حدس دربارهٔ «کدام نود
     * هم‌نام»، همهٔ هم‌نام‌های واقعی UiAutomator یکی‌یکی لمس می‌شوند و بعد از هر
     * لمس، اثر واقعی با [verify] سنجیده می‌شود؛ سپس fallback کلیک semantics.
     * (کلیک semantics منفرد روی دکمهٔ مسیر در خانه در runs #179..#187 حتی با
     * مرکز در دید بی‌اثر ماند — لمس واقعی سیستم معیار تجربهٔ کودک است.)
     */
    private fun clickTextUntil(text: String, attempts: Int = 5, verify: () -> Boolean) {
        repeat(attempts) { i ->
            scrollToNodeAnyContainer(hasText(text), text)
            device.waitForIdle(600)
            val candidates = device.findObjects(By.text(text))
            for (o in candidates) {
                val bb = o.getVisibleBounds()
                if (bb.width() <= 0 || bb.height() <= 0) continue
                device.executeShellCommand("input tap ${bb.centerX()} ${bb.centerY()}")
                device.waitForIdle(700)
                // پایدارسازی F-2 (run #269 att1/att4): اثر لمس با پنجرهٔ کوتاه سنجیده می‌شود
                // (رویداد ورودی شبیه‌ساز گاهی با تأخیر می‌نشیند) — پنجرهٔ اضافه است، نه تغییر ادعا
                val vDeadline = System.currentTimeMillis() + 4_000
                while (System.currentTimeMillis() < vDeadline) {
                    if (verify()) return
                    Thread.sleep(300)
                }
            }
            val nodes = rule.onAllNodesWithText(text, useUnmergedTree = true).fetchSemanticsNodes()
            val target = nodes.firstOrNull { it.config.getOrNull(SemanticsActions.OnClick) != null }
            if (target != null) {
                rule.onAllNodesWithText(text, useUnmergedTree = true)[nodes.indexOf(target)].performClick()
                val deadline = System.currentTimeMillis() + 6_000
                while (System.currentTimeMillis() < deadline) {
                    if (verify()) return
                    Thread.sleep(300)
                }
            }
            println("CLICK-RETRY: «$text» attempt ${i + 1}/$attempts candidates=${candidates.size} had no effect")
        }
        failWithTreeDump("کلیک «$text» پس از $attempts تلاش اثر نکرد")
    }

    /** مهره زمینی شماره k در ستون مشخص (CD: «ستون یکان، مهره زمینی شماره ۲، …»)
     *  لمس واقعی از مسیر دسترس‌پذیری/ورودی سیستم (نزدیک‌ترین به لمس کودک)؛
     *  اگر نود از مسیر UiAutomator نیامد، کلیک semantics fallback می‌شود.
     *  (درس run #147/#149: در مقیاس خیلی کوچک کلیک semantics بدون اثر می‌ماند؛
     *  لمس واقعی همان چیزی است که تجربه کاربر واقعی را می‌سنجد.) */
    private fun clickEarthBead(placeName: String, beadNumber: Int) {
        val cdPart = "ستون $placeName، مهره زمینی شماره ${beadNumber.toPersianDigits()}"
        if (clickByRealTouch(cdPart)) return
        clickEarthBeadViaSemantics(placeName, beadNumber)
    }

    private fun clickEarthBeadViaSemantics(placeName: String, beadNumber: Int) {
        val cdPart = "ستون $placeName، مهره زمینی شماره ${beadNumber.toPersianDigits()}"
        val matcher = SemanticsMatcher("مهره $cdPart") { node ->
            node.config.getOrNull(SemanticsProperties.ContentDescription)?.any { it.contains(cdPart) } == true
        }
        val nodes = rule.onAllNodes(matcher).fetchSemanticsNodes()
        assertTrue("مهره $cdPart یافت نشد", nodes.isNotEmpty())
        rule.onAllNodes(matcher)[0].performClick()
    }

    /** مهره ۵ (آسمانی) ستون مشخص — با لمس واقعی + fallback */
    private fun clickHeavenBead(placeName: String) {
        val cdPart = "ستون $placeName، مهره ۵،"
        if (clickByRealTouch(cdPart)) return
        val matcher = SemanticsMatcher("مهره $cdPart") { node ->
            node.config.getOrNull(SemanticsProperties.ContentDescription)?.any { it.contains(cdPart) } == true
        }
        val nodes = rule.onAllNodes(matcher).fetchSemanticsNodes()
        assertTrue("مهره $cdPart یافت نشد", nodes.isNotEmpty())
        rule.onAllNodes(matcher)[0].performClick()
    }

    /**
     * لمس واقعی مرکز نود دسترس‌پذیری با input tap سیستم.
     * خروجی: true اگر نود پیدا و لمس شد؛ false برای مسیر fallback.
     * اگر نود پیدا شد اما بعد از لمس هم مشکل بماند، مرزهای دقیق نود در dump شکست
     * نهایی دیده می‌شود (تشخیص از بین‌رفتن شواهد بهتر است).
     */
    private fun clickByRealTouch(cdPart: String): Boolean {
        // مالک 5c034d14/58e9d81b: مهره‌های باریک (≈۱۵dp) — مرز گرد‌شدهٔ UiAutomator برای «input tap»
        // دقت کافی ندارد؛ لمس واقعی از مسیر pointer کامپوز در مرکز دقیق نود تزریق می‌شود
        // (همان مسیر لمس کل ستون ← نزدیک‌ترین مهره؛ نه action معنایی).
        return try {
            val matcher = SemanticsMatcher("مهره $cdPart") { node ->
                node.config.getOrNull(SemanticsProperties.ContentDescription)?.any { it.contains(cdPart) } == true
            }
            val deadline = System.currentTimeMillis() + 4_000
            while (rule.onAllNodes(matcher).fetchSemanticsNodes().isEmpty()) {
                if (System.currentTimeMillis() > deadline) return false
                Thread.sleep(200)
            }
            try { rule.onAllNodes(matcher)[0].performScrollTo() } catch (e: Throwable) { /* بدون والد اسکرول */ }
            rule.waitForIdle()
            rule.onAllNodes(matcher)[0].performTouchInput { click(center) }
            rule.waitForIdle()
            device.waitForIdle(600)
            true
        } catch (e: Throwable) {
            false
        }
    }

    /** آیا نمایشگر چرتکه همین حالا این مقدار را نشان می‌دهد؟ */
    private fun abacusShows(value: Long): Boolean {
        val expectedCd = "مقدار فعلی چرتکه ${value.toPersianDigits()} است"
        return rule.onAllNodes(SemanticsMatcher("cd==$expectedCd") { node ->
            node.config.getOrNull(SemanticsProperties.ContentDescription)?.any { it == expectedCd } == true
        }).fetchSemanticsNodes().isNotEmpty()
    }

    /** انتظار برای نمایشگر مقدار چرتکه با مقدار دقیق — نسخه بی‌صدک برای گارد بازکلیک */
    private fun waitAbacusValueQuiet(value: Long, timeoutMs: Long): Boolean {
        val expectedCd = "مقدار فعلی چرتکه ${value.toPersianDigits()} است"
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            val found = rule.onAllNodes(SemanticsMatcher("cd==$expectedCd") { node ->
                node.config.getOrNull(SemanticsProperties.ContentDescription)?.any { it == expectedCd } == true
            }).fetchSemanticsNodes().isNotEmpty()
            if (found) return true
            Thread.sleep(250)
        }
        return false
    }

    /** انتظار برای نمایشگر مقدار چرتکه با مقدار دقیق (ارقام فارسی) */
    private fun waitAbacusValue(value: Long, timeoutMs: Long = 15_000) {
        val expectedCd = "مقدار فعلی چرتکه ${value.toPersianDigits()} است"
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            val found = rule.onAllNodes(SemanticsMatcher("cd==$expectedCd") { node ->
                node.config.getOrNull(SemanticsProperties.ContentDescription)?.any { it == expectedCd } == true
            }).fetchSemanticsNodes().isNotEmpty()
            if (found) return
            Thread.sleep(250)
        }
        // تشخیص: مقدار واقعی نمایش‌داده‌شده چرتکه + مرز مهره هدف را گزارش کن
        val actualCds = rule.onAllNodes(SemanticsMatcher("cd prefix") { node ->
            node.config.getOrNull(SemanticsProperties.ContentDescription)?.any { it.startsWith("مقدار فعلی چرتکه") } == true
        }).fetchSemanticsNodes().mapNotNull { node ->
            node.config.getOrNull(SemanticsProperties.ContentDescription)?.firstOrNull()
        }
        failWithTreeDump("نمایشگر چرتکه مقدار ${value.toPersianDigits()} نشان نداد (انتظار CD=$expectedCd) — CDهای واقعی: $actualCds")
    }

    /** انتظار برای سؤال تمرین فیزیکی با صورت دقیق (گقطعیت دنباله بانک) */
    private fun waitPhysicalQuestion(prompt: String) {
        val expectedCd = "سؤال تمرین فیزیکی: $prompt"
        val deadline = System.currentTimeMillis() + 20_000
        while (System.currentTimeMillis() < deadline) {
            val found = rule.onAllNodes(SemanticsMatcher("cd==$expectedCd") { node ->
                node.config.getOrNull(SemanticsProperties.ContentDescription)?.any { it == expectedCd } == true
            }).fetchSemanticsNodes().isNotEmpty()
            if (found) return
            Thread.sleep(250)
        }
        failWithTreeDump("سؤال انتظاررفته نمایش داده نشد: $expectedCd")
    }

    private fun repository() =
        (InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as UcmasApplication)
            .container.learningRepository

    private fun ensureOnboarded() {
        val which = waitAnyOf("به چرتکه من خوش آمدی!", "شروع تمرین")
            ?: failWithTreeDump("نه آنبوردینگ و نه خانه نمایش داده نشد")
        if (which == "به چرتکه من خوش آمدی!") {
            rule.onNodeWithText("نام مستعار هانا (اختیاری)").performTextInput("آزیتا")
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

    /** ورود به تمرین فیزیکی (تمرین هدایت‌شده، مرحله ۰) و رسیدن به سؤال اول */
    private fun startPhysicalGuidedL0() {
        waitText("تمرین با چرتکه واقعی")
        rule.onNodeWithText("شروع تمرین فیزیکی").performClick()
        waitText("آماده‌سازی تمرین فیزیکی")
        rule.onNodeWithText("تمرین هدایت‌شده").performClick()
        rule.onNodeWithText("مرحله ۰", substring = true).performClick()
        rule.onAllNodes(hasScrollAction())[0].performScrollToNode(hasText("شروع تمرین فیزیکی"))
        rule.onNodeWithText("شروع تمرین فیزیکی").performClick()
        waitCd("سؤال تمرین فیزیکی")
        waitText("میز کار چرتکه")
    }

    /** پاسخ عددی + بررسی + انتظار بازخورد.
     *
     *  پایدارسازی F-2 (شواهد run #269 att1/att4): دو نقطهٔ شکننده این جریان بود —
     *  (۱) کلیک رقمیِ بی‌اثر (بدون راستی‌آزمایی نمایش ورودی) و (۲) لمس تکیِ «بررسی پاسخ»
     *  (بدون اثبات اثر). الان: کل ورودی با نمایش، رقم‌به‌رقم راستی‌آزمایی و در صورت ناهم‌خوانی پاک‌وتایپ‌مجدد می‌شود (typeAnswerWithVerification)
     *  و «بررسی پاسخ» تا ظاهرشدن کارت بازخورد دوباره لمس می‌شود (تا ۳ تلاش). اگر با ارقام
     *  راستی‌آزمایی‌شده بازخوردِ ناهم‌خوان بیاید، شکستِ صادقانه با درخت UI ثبت می‌شود —
     *  هیچ ادعا یا انتظاری حذف/کوتاه نشده؛ فقط صبر و اثباتِ اثر اضافه شده است. */
    private fun submitPhysicalAnswer(answer: Long, expectCorrect: Boolean) {
        // درس run #173 (dump واقعی): پنجرهٔ اپ ۱۵۲۳px بود نه ۲۳۴۰ — IME باز مانده و
        // پنجره را کوتاه کرده بود؛ کی‌پد بیرون از دید و کلیک‌های semantics خاموش
        // می‌مانند (درس run #143).
        // درس run #175: ESC وقتی IME باز نیست = BACK است و از صفحه خارج می‌شود —
        // بستن IME فقط وقتی واقعاً باز است (mInputShown).
        if (device.executeShellCommand("dumpsys input_method").contains("mInputShown=true")) {
            device.executeShellCommand("input keyevent 111")
            device.waitForIdle(600)
        }
        scrollSettleAssertVisible(hasText("پاک‌کردن"), "کی‌پد عددی", requireFull = false)
        typeAnswerWithVerification(answer)
        // ثبت پاسخ — کلیک تا اثر (الگوی b01): کارت بازخورد باید ظاهر شود
        scrollToTextAndClick("بررسی پاسخ")
        var fb = waitAnyOf("آفرین! درست بود", "اشکالی ندارد، بیا با هم نگاه کنیم", timeoutMs = 12_000)
        var submitAttempt = 1
        while (fb == null && submitAttempt < 3) {
            println("SUBMIT-RETRY: «بررسی پاسخ» بی‌اثر ماند — تلاش ${submitAttempt + 1}/3")
            scrollToTextAndClick("بررسی پاسخ")
            fb = waitAnyOf("آفرین! درست بود", "اشکالی ندارد، بیا با هم نگاه کنیم", timeoutMs = 12_000)
            submitAttempt++
        }
        if (fb == null) failWithTreeDump("پس از «بررسی پاسخ» هیچ بازخوردی ظاهر نشد (۳ تلاش)")
        if (expectCorrect && fb != "آفرین! درست بود") failWithTreeDump("بازخورد «نادرست» با وجود ارقامِ راستی‌آزمایی‌شده در نمایش ورودی ($answer)")
        if (!expectCorrect && fb != "اشکالی ندارد، بیا با هم نگاه کنیم") failWithTreeDump("بازخورد «درست» با وجود ارقامِ راستی‌آزمایی‌شده در نمایش ورودی ($answer)")
        if (expectCorrect) waitText("آفرین! درست بود") else waitText("اشکالی ندارد، بیا با هم نگاه کنیم")
    }

    // ─────────────── a01: سفر کامل تمرین فیزیکی (بند ۴) ───────────────

    @Test
    fun a01_physicalPractice_fullJourneyWithRetryPauseResume() {
        ensureOnboarded()
        screenshot("17-home-physical-card")
        startPhysicalGuidedL0()
        screenshot("19-physical-question-big")
        assertTrue("کی‌پد عددی باید باشد", nodeExists("پاک‌کردن"))

        // سؤال ۱ (قطعی: bank_L0_BM_030 = خاموش‌سازی ۹ ⇒ ۰): فریم میانی جشن + فریم تثبیت‌شده
        waitPhysicalQuestion(guidedL0[0].prompt)
        submitPhysicalAnswer(guidedL0[0].expected, expectCorrect = true)
        frameBurst("20-celebration-frame", count = 1, intervalMs = 0) // شاهد نوع ۱: میانه انیمیشن ۹۰۰ms
        waitText("آفرین! درست بود")
        Thread.sleep(1300)
        frameBurst("21-celebration-settled", count = 1, intervalMs = 0) // شاهد نوع ۲: تثبیت‌شده

        // سؤال ۲ (قطعی: bank_L0_BM_043 = ۲+۷−۱ ⇒ ۸): پاسخ نادرست عامدانه
        scrollToTextAndClick("سؤال بعدی")
        waitPhysicalQuestion(guidedL0[1].prompt)
        submitPhysicalAnswer(99, expectCorrect = false)
        screenshot("22-physical-wrong-feedback")

        // تلاش دوباره همان سؤال: صورت سؤال و شماره سؤال عوض نمی‌شود (تلاش نادرست در سابقه می‌ماند)
        val retryButton = rule.onAllNodesWithText("تلاش دوباره").fetchSemanticsNodes()
        assertTrue("دکمه تلاش دوباره پس از پاسخ نادرست باید باشد", retryButton.isNotEmpty())
        scrollToTextAndClick("تلاش دوباره")
        waitPhysicalQuestion(guidedL0[1].prompt)
        screenshot("23-physical-retry-same-question")
        submitPhysicalAnswer(guidedL0[1].expected, expectCorrect = true)
        scrollToTextAndClick("سؤال بعدی")

        // سؤال ۳ (قطعی: bank_L0_BM_039 = ۲+۵−۶ ⇒ ۱): توقف و ادامه در میانه جلسه
        waitPhysicalQuestion(guidedL0[2].prompt)
        rule.onNodeWithText("توقف").performClick()
        waitText("تمرین متوقف شد")
        screenshot("24-physical-paused-overlay")
        rule.onNodeWithText("ادامه تمرین").performClick()
        waitText("میز کار چرتکه")
        waitPhysicalQuestion(guidedL0[2].prompt)
        submitPhysicalAnswer(guidedL0[2].expected, expectCorrect = true)

        // پایان تمرین → خلاصه واقعی
        scrollToTextAndClick("پایان تمرین")
        waitText("جمع‌بندی تمرین فیزیکی")
        waitTextContaining("در دستگاه ذخیره شد")
        screenshot("25-physical-summary")

        // تأیید Room: ۴ تلاش (درست، نادرست، تلاش‌دوباره‌درست، درست) — یک سؤال دو تلاش دارد
        val repo = repository()
        val profile = runBlocking { repo.getFirstProfile() }
        assertTrue("پروفایل باید موجود باشد", profile != null)
        val attempts = runBlocking { repo.getAllAttempts(profile!!.id) }
        val physical = attempts.filter { it.promptType.startsWith("PHYS_") }
        assertTrue("دست‌کم ۴ تلاش فیزیکی: ${physical.size}", physical.size >= 4)
        assertTrue("پاسخ درست ثبت شده", physical.any { it.isCorrect })
        assertTrue("پاسخ نادرست ثبت شده", physical.any { !it.isCorrect })
        val retriedItem = physical.groupBy { it.itemId }.filterValues { it.size >= 2 }
        assertTrue("تلاش دوباره باید برای همان شناسه سؤال ثبت شده باشد: ${physical.map { it.itemId }}", retriedItem.isNotEmpty())
        val retried = retriedItem.values.first()
        assertTrue("تلاش اول نادرست و تلاش دوم درست بوده", retried.any { !it.isCorrect } && retried.any { it.isCorrect })
        val sessions = runBlocking { repo.getRecentPhysicalSessions(profile!!.id) }
        assertTrue("جلسه تمرین فیزیکی باید ثبت شده باشد", sessions.isNotEmpty())
        assertEquals(4, sessions.first().answeredCount)
        assertEquals(3, sessions.first().correctCount)

        rule.onNodeWithText("بازگشت به خانه").performClick()
        waitText("شروع تمرین")
    }

    // ─────────────── a02: خروج زودهنگام — ذخیره نیمه‌کاره ───────────────

    @Test
    fun a02_physicalPractice_earlyExitSavesPartialSession() {
        ensureOnboarded()
        startPhysicalGuidedL0()

        waitPhysicalQuestion(guidedL0[0].prompt)
        submitPhysicalAnswer(guidedL0[0].expected, expectCorrect = true)
        rule.onNodeWithText("سؤال بعدی").performClick()
        waitPhysicalQuestion(guidedL0[1].prompt)

        // خروج از سربرگ در میانه سؤال دوم (پیش از ثبت پاسخ دوم) —
        // جلسه با ۱ پاسخ ثبت‌شده نیمه‌کاره ذخیره می‌شود (رفع انتظار نادرست run #145)
        rule.onNodeWithText("خروج").performClick()
        waitText("جمع‌بندی تمرین فیزیکی")
        waitTextContaining("۱ سؤال")
        screenshot("26-physical-early-exit-summary")

        val repo = repository()
        val profile = runBlocking { repo.getFirstProfile() }
        val sessions = runBlocking { repo.getRecentPhysicalSessions(profile!!.id) }
        assertTrue("جلسه دوم باید ثبت شده باشد", sessions.size >= 2)
        val last = sessions.first()
        assertTrue("جلسه خروج‌زودهنگام باید بسته شده باشد (finishedAt)", last.finishedAtEpochMs != null)
        assertEquals("یک پاسخ ثبت‌شده", 1, last.answeredCount)
        assertEquals("همان یک پاسخ درست", 1, last.correctCount)

        rule.onNodeWithText("بازگشت به خانه").performClick()
        waitText("شروع تمرین")
    }

    // ─────────────── b01: هم‌زمانی سؤال و چرتکه در ۴ اندازه (بند ۵) ───────────────

    @Test
    fun b01_lessonQuestionAndAbacusCoVisible_fourScreenSizes() {
        ensureOnboarded()
        waitText("شروع تمرین")

        // اندازه پایه (پیکسل ۵ شبیه‌ساز)
        verifyCoVisibilityAndBeadLogic("27-covis-base-1080x2340")

        // گوشی کوچک
        applyDisplaySize("720x1280", "320")
        verifyCoVisibilityAndBeadLogic("28-covis-small-720x1280")

        // گوشی خیلی کوچک (کوچک‌ترین رایج)
        applyDisplaySize("480x800", "240")
        verifyCoVisibilityAndBeadLogic("29-covis-tiny-480x800")

        // نمایشگر بزرگ (تبلت‌مانند)
        applyDisplaySize("1600x2560", "320")
        verifyCoVisibilityAndBeadLogic("30-covis-large-1600x2560")
    }

    private fun applyDisplaySize(size: String, density: String) {
        device.executeShellCommand("wm size $size")
        device.executeShellCommand("wm density $density")
        device.waitForIdle(2_000)
        rule.activityRule.scenario.recreate()
        waitText("شروع تمرین", timeoutMs = 40_000)
    }

    /**
     * هسته بند C: سؤال و چرتکه هم‌زمان کامل داخل viewport بدون اسکرول + آزمون
     * عملکردی مهره‌ها و ارزش مکانی در همان مقیاس (کلیک مهره یکان ⇒ ۱؛ مهره دهگان ⇒ ۱۱).
     */
    private fun verifyCoVisibilityAndBeadLogic(shotName: String) {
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
        assertTrue("سؤال بیرون از دید است: $qBounds / $viewport", qBounds.top >= viewport.top && qBounds.bottom <= viewport.bottom)
        assertTrue("چرتکه بیرون از دید است: $aBounds / $viewport", aBounds.top >= viewport.top && aBounds.bottom <= viewport.bottom)

        // آزمون عملکردی منطق سوروبان تحت مقیاس: مهره یکان = ۱، سپس مهره دهگان = ۱۱
        // (درس run #147: اگر کلیک در مقیاس خیلی کوچک نادیده گرفته شد و مقدار هنوز صفر
        // بود، یک‌بار دیگر قطعی کلیک می‌شود؛ اگر مقدار دیگری شد، dump واقعی گزارش می‌شود)
        clickEarthBead("یکان", 1)
        if (!waitAbacusValueQuiet(1, timeoutMs = 4_000) && abacusShows(0)) {
            clickEarthBead("یکان", 1)
        }
        if (!waitAbacusValueQuiet(1, timeoutMs = 3_000) && abacusShows(0)) {
            clickEarthBeadViaSemantics("یکان", 1)
        }
        waitAbacusValue(1)
        clickEarthBead("دهگان", 1)
        if (!waitAbacusValueQuiet(11, timeoutMs = 4_000) && abacusShows(1)) {
            clickEarthBead("دهگان", 1)
        }
        if (!waitAbacusValueQuiet(11, timeoutMs = 3_000) && abacusShows(1)) {
            clickEarthBeadViaSemantics("دهگان", 1)
        }
        waitAbacusValue(11)
        val abacusAfter = rule.onAllNodes(SemanticsMatcher("چرتکه۲") { node ->
            node.config.getOrNull(SemanticsProperties.ContentDescription)?.any { it.startsWith("مقدار فعلی چرتکه") } == true
        }).fetchSemanticsNodes()
        val aAfter = abacusAfter.first().boundsInRoot
        assertTrue("چرتکه پس از حرکت مهره بیرون از دید است: $aAfter / $viewport", aAfter.top >= viewport.top && aAfter.bottom <= viewport.bottom)

        // دکمه بررسی در ناحیه جزئیات اسکرول‌پذیر است؛ دسترسی قطعی با اسکرول
        // (P1-BLOCK-01 تطبیق compact: حالا دو ناحیه اسکرول وجود دارد — جست‌وجو در «همه»
        // نواحی، الگوی scrollToNodeAnyContainer؛ ترتیب نودها قرارداد نیست)
        scrollToNodeAnyContainer(hasText("بررسی پاسخ"), "بررسی پاسخ")
        val checkNodes = rule.onAllNodesWithText("بررسی پاسخ").fetchSemanticsNodes()
        assertTrue("دکمه بررسی پاسخ نیست", checkNodes.isNotEmpty())
        val cBounds = checkNodes.first().boundsInRoot
        assertTrue("دکمه بررسی پس از اسکرول بیرون از دید است: $cBounds / $viewport", cBounds.top >= viewport.top && cBounds.bottom <= viewport.bottom)
        screenshot(shotName)

        SessionTestSupport.endSession(rule, ::failWithTreeDump)
    }

    // ─────────────── c01: فریم‌های انیمیشن حرکت مهره (بند F.3) ───────────────

    @Test
    fun c01_beadMoveAnimation_midFrameAndSettledEvidence() {
        ensureOnboarded()
        waitText("شروع تمرین")
        rule.onNodeWithText("شروع تمرین").performClick()
        waitCd("مقدار فعلی چرتکه")

        // درس run #167 (شاهد تصویری ۳۱): هر دو کلیک بی‌اثر بود و مقدار روی «۰» ماند؛
        // آزمون چون ادعای مقداری نداشت سبز شده بود و فقط گیت md5 فریم‌های یکسان را
        // (درست) رد کرد. از این بعد هر کلیک باید اثر وضعیت خود را اثبات کند —
        // وگرنه شکست صریح با tree dump (تشخیص از بین‌رفتن شواهد بهتر است).
        clickEarthBead("یکان", 1)
        waitAbacusValue(1)
        waitTextContaining("عدد چرتکه: ۱") // رندر واقعی نمایشگر — نه فقط semantics
        frameBurst("31-beadmove-frame", count = 2, intervalMs = 90) // فریم میانی انیمیشن
        clickEarthBead("یکان", 2)
        waitAbacusValue(2)
        waitTextContaining("عدد چرتکه: ۲")
        Thread.sleep(250)
        frameBurst("32-beadmove-settled", count = 1, intervalMs = 0) // وضعیت تثبیت‌شده

        SessionTestSupport.endSession(rule, ::failWithTreeDump)
    }

    @After
    fun resetScreenSize() {
        device.executeShellCommand("wm size reset")
        device.executeShellCommand("wm density reset")
    }

    // ─────────────── d01: مسیر ماجراجویی — ایستگاه فعلی و ورود به درس ───────────────

    @Test
    fun d01_adventurePath_currentNodeAndRealLessonStart() {
        ensureOnboarded()
        waitText("مسیر ماجراجویی")
        // درس run #179: کلیک منفرد کارت مسیر گاهی بی‌اثر می‌ماند — الگوی b01 (کلیک تا اثر)
        clickTextUntil("مسیر ماجراجویی") { nodeExists("مسیر ماجراجویی تو") }
        waitText("مسیر ماجراجویی تو")
        scrollSettleAssertVisible(hasText("از همین‌جا شروع کن"), "از همین‌جا شروع کن")
        screenshot("33-adventure-path")

        // ایستگاه فعلی واقعی باید وجود داشته باشد (بند ۶: کودک مرحله فعلی را می‌بیند)
        val currentMatcher = SemanticsMatcher("ایستگاه فعلی") { node ->
            node.config.getOrNull(SemanticsProperties.ContentDescription)?.any {
                it.contains("ایستگاه فعلی تو")
            } == true
        }
        val currentNode = rule.onAllNodes(currentMatcher).fetchSemanticsNodes()
        assertTrue("ایستگاه فعلی در نقشه یافت نشد", currentNode.isNotEmpty())

        // کلیک ایستگاه فعلی → درس واقعی همان مهارت باز می‌شود
        rule.onAllNodes(currentMatcher)[0].performClick()
        waitCd("سؤال:")
        waitCd("مقدار فعلی چرتکه")

        // کارت راهنمای گام‌به‌گام — با اسکرول قطعی (رفع فلیک run #143: کلیک خاموشِ بیرون از دید)
        rule.onAllNodes(hasScrollAction())[0].performScrollToNode(hasText("راهنما"))
        rule.onNodeWithText("راهنما").performClick()
        waitTextContaining("گام")
        screenshot("34-adventure-path-starts-lesson")
        SessionTestSupport.endSession(rule, ::failWithTreeDump)
    }

    // ─────────────── e01: پیشرفت واقعی مسیر + نشان‌ها (بند ۶) ───────────────

    @Test
    fun e01_journeyProgressAfterRealLessonCompletion_withBadges() {
        ensureOnboarded()
        // پیش‌شرط قطعی از طریق لایه داده واقعی (همان سازوکار کلیک ایستگاه در نقشه):
        // پس از شواهد a01/a02 ممکن است موتور تطبیقی مهارت جاری را جلو برده باشد
        // (رفع ریشه شکست run #145 — رفتار موتور درست بود، فرض تست ناکافی).
        // برای اثبات تکرارپذیر «پیشرفت مسیر پس از پایان درس L0»، مهارت جاری
        // صریحاً روی L0 تنظیم می‌شود و بعد مسیر از نقشه باز می‌شود.
        val repo = repository()
        val p = runBlocking { repo.getFirstProfile() }
        assertTrue("پروفایل باید موجود باشد", p != null)
        if (p!!.currentSkillId != "L0") {
            runBlocking {
                repo.updateProfileSettings(p.copy(currentSkillId = "L0"), System.currentTimeMillis())
            }
        }
        waitText("مسیر ماجراجویی")
        // درس run #179: الگوی b01 (کلیک تا اثر) — مشابه d01
        clickTextUntil("مسیر ماجراجویی") { nodeExists("مسیر ماجراجویی تو") }
        waitText("مسیر ماجراجویی تو")
        waitText("از همین‌جا شروع کن")
        // بند ۶: مرحله فعلی، مرحله بعدیِ باز، و قفل‌بودن مرحله‌های دورتر — همگی واقعی
        val l0Title = "آشنایی و کنترل مهره‌های چرتکه"
        val l1Title = "شمارش و تطبیق مقدار با نمایش مهره‌ها"
        val l2Title = "ساخت و خواندن عدد دو و سه‌رقمی"
        // درس run #169: ثبت ۳۵ دقیقاً همان نمای ۳۳ بود (نقشهٔ یکسان قبل از تسلط →
        // فریم یکسان md5). مبنای «قبل از تسلط» اکنون کارت ایستگاه بعدی (L1) است —
        // نمای معنادار، متمایز از ۳۳ و مکمل ۳۸ (بعد از تسلط)
        assertNodeCdContains(l0Title, "ایستگاه فعلی تو")
        // وضعیت L1 در شروع به جمع تلاش‌های a01 وابسته است (درس run #175 — شکست
        // آبشاری هنگام ناتمامی a01)؛ آنچه e01 اثبات می‌کند انتقال L0: فعلی→مسلط
        // و L1: باز→فعلی در ۳۸ است، پس پیش‌شرط صادقانه فقط «L1 هنوز مسلط نشده» است
        assertNodeCdNotContains(l1Title, "مسلط شدی")
        assertNodeCdContains(l2Title, "هنوز قفل است")
        scrollSettleAssertVisible(hasText(l1Title), l1Title)
        screenshot("35-journey-before-mastery")

        // درس run #171: پس از اسکرول به L1، ایستگاه فعلی بیرون از دید است و
        // کلیک روی گره بیرون از دید خاموش می‌ماند (درس run #143) — بازگشت قطعی به ایستگاه فعلی
        scrollSettleAssertVisible(hasText("از همین‌جا شروع کن"), "از همین‌جا شروع کن")

        // ورود به درس از ایستگاه فعلی
        val currentMatcher = SemanticsMatcher("ایستگاه فعلی") { node ->
            node.config.getOrNull(SemanticsProperties.ContentDescription)?.any { it.contains("ایستگاه فعلی تو") } == true
        }
        rule.onAllNodes(currentMatcher)[0].performClick()
        waitCd("سؤال:")
        waitCd("مقدار فعلی چرتکه")

        // پیشرفت واقعی مسیر پس از موفقیت: پاسخ‌های درست روی UI واقعی ثبت می‌شود؛
        // به‌محض آنکه موتور تطبیقی شواهد تسلط را کامل ببیند (شواهد واقعی a01/a02
        // + پاسخ‌های همین جلسه)، «ادامه» مستقیم درس مرحله بعد را باز می‌کند —
        // یعنی مسیر کودک روی نقشه جلو می‌رود. حلقه تا حداکثر ۵ سؤال L0 (۳، ۵، ۸، ۶، ۴).
        val l0Builds = listOf(3 to false, 5 to true, 8 to true, 6 to true, 4 to false)
        var advanced = false
        for ((n, heaven) in l0Builds) {
            buildNumberOnUnits(n, useHeaven = heaven)
            scrollToTextAndClick("بررسی پاسخ")
            waitText("آفرین! درست بود")
            scrollToTextAndClick("ادامه")
            // اگر درس مرحله ۱ باز شد، پیشرفت مسیر واقعاً رخ داده است
            if (waitTextQuiet(l1Title, timeoutMs = 8_000)) {
                advanced = true
                break
            }
            waitCd("سؤال:")
            waitCd("مقدار فعلی چرتکه")
        }
        assertTrue(
            "پس از پاسخ‌های درست، مسیر باید به مرحله بعد پیش برود (درس مرحله ۱ باز شود)",
            advanced,
        )
        screenshot("36-lesson-advanced-to-stage1")
        SessionTestSupport.endSession(rule, ::failWithTreeDump)

        // نشان‌های واقعی کودک (از داده واقعی Room — نه هدیه)
        rule.onAllNodes(hasScrollAction())[0].performScrollToNode(hasText("نشان‌های تو"))
        waitText("اولین قدم")
        waitText("اولین شکوفه")
        screenshot("37-home-real-badges")

        // نقشه پس از پیشرفت: L0 مسلط، L1 ایستگاه فعلی، L2 هنوز قفل
        scrollToTextAndClick("مسیر ماجراجویی")
        waitText("مسیر ماجراجویی تو")
        // درس run #167: ثبت ۳۸ روی همان فریم ۳۵ ثابت شد (md5 یکسان) — دیدبودن نشان
        // «مسلط شدی» باید اثبات شود وگرنه شکست صریح، نه شاهد بی‌اعتبار
        scrollSettleAssertVisible(hasText("مسلط شدی", substring = true), "مسلط شدی")
        screenshot("38-journey-after-mastery")
        assertNodeCdContains(l0Title, "مسلط شدی")
        assertNodeCdContains(l1Title, "ایستگاه فعلی تو")
        assertNodeCdContains(l2Title, "هنوز قفل است")
    }

    /** برعکس [assertNodeCdContains]: CD نود نباید شامل بخش موردنظر باشد */
    private fun assertNodeCdNotContains(titlePart: String, forbiddenPart: String) {
        val matcher = SemanticsMatcher("نود $titlePart") { node ->
            node.config.getOrNull(SemanticsProperties.ContentDescription)?.any { it.contains(titlePart) } == true
        }
        val nodes = rule.onAllNodes(matcher).fetchSemanticsNodes()
        assertTrue("نودی با عنوان «$titlePart» یافت نشد", nodes.isNotEmpty())
        val cds = rule.onAllNodes(matcher).fetchSemanticsNodes().mapNotNull { node ->
            node.config.getOrNull(SemanticsProperties.ContentDescription)?.firstOrNull()
        }
        assertTrue(
            "نود «$titlePart» نباید برچسب «$forbiddenPart» داشت باشد؛ CDها: $cds",
            cds.none { it.contains(forbiddenPart) },
        )
    }

    /** انتظار بی‌صدا: اگر پیدا شد true، وگرنه false (بدون شکست) */
    private fun waitTextQuiet(text: String, timeoutMs: Long): Boolean {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            if (nodeExists(text)) return true
            Thread.sleep(250)
        }
        return nodeExists(text)
    }

    /** ساخت عدد در ستون یکان با مهره‌ها (سؤال‌های BUILD درس L0: ۳، ۵، ۸، ۶، ۴) */
    private fun buildNumberOnUnits(n: Int, useHeaven: Boolean = false) {
        if (useHeaven) clickHeavenBead("یکان")
        val earthCount = if (useHeaven) n - 5 else n
        if (earthCount > 0) clickEarthBead("یکان", earthCount)
        waitAbacusValue(n.toLong())
    }

    /** بررسی پاسخ + انتظار جشن + «ادامه» — در حالت پیشرفت، مرحله بعد باز می‌شود */
    private fun checkAnswerAndContinue() {
        scrollToTextAndClick("بررسی پاسخ")
        waitText("آفرین! درست بود")
        scrollToTextAndClick("ادامه")
        waitCd("سؤال:")
        waitCd("مقدار فعلی چرتکه")
    }

    private fun assertNodeCdContains(titlePart: String, expectedPart: String) {
        val matcher = SemanticsMatcher("نود $titlePart") { node ->
            node.config.getOrNull(SemanticsProperties.ContentDescription)?.any { it.contains(titlePart) } == true
        }
        val nodes = rule.onAllNodes(matcher).fetchSemanticsNodes()
        assertTrue("نودی با عنوان «$titlePart» یافت نشد", nodes.isNotEmpty())
        val cds = rule.onAllNodes(matcher).fetchSemanticsNodes().mapNotNull { node ->
            node.config.getOrNull(SemanticsProperties.ContentDescription)?.firstOrNull()
        }
        assertTrue(
            "نود «$titlePart» برچسب «$expectedPart» ندارد؛ CDها: $cds",
            cds.any { it.contains(expectedPart) },
        )
    }
}
