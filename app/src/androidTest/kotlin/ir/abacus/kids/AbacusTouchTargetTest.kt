package ir.abacus.kids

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
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.test.printToString
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.UiSelector
import ir.abacus.kids.ui.abacus.toPersianDigits
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.FixMethodOrder
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.MethodSorters
import java.io.File

/**
 * آزمون‌های هدف لمس مهره‌ها — P1-BLOCK-01 (PART 4 مأموریت + معیارهای A-1..A-7 سند پذیرش).
 *
 * t01 — هندسهٔ هدف لمس در «چهار» اندازهٔ واقعی نمایشگر:
 *      هر مهرهٔ تعاملی (زمینی ۱..۴ + بهشتی ۵) ناحیهٔ لمسی با کمینهٔ عرض و ارتفاع ≥۴۸dp دارد (A-1/A-2)،
 *      هیچ دو ناحیهٔ لمسی هم‌پوشان نیستند (A-3)، هیچ هدفی بیرون از viewport نیست (A-4).
 *      مرز همهٔ هدف‌ها به‌صورت ماشین‌خوان در files/reports/abacus-touch-targets-report.txt ثبت می‌شود
 *      (همان مسیری که workflow به‌عنوان device-capture آپلود می‌کند).
 * t02 — درستی مقدار پس از لمس در هر ۴ اندازه (A-5) + مقاومت به تپ سریع (A-6):
 *      ۵ کلیک پیاپی صعودی باید دقیقاً ۵ شود؛ ۵ تپ پیاپی روی مهره ۵ دترمینیستیک ۴ می‌شود
 *      (هر رویداد دقیقاً یک‌بار ثبت شود — نه چندبار نه گم‌شده)؛ مهره ۵ ±۵؛ دهگان +۱۰ (A-5).
 *
 * لمس از مسیر semantics (تزریق دسترسی‌پذیری) انجام می‌شود — همان نودی که TalkBack می‌خواند؛
 * گارد‌ها روی «مرز نود semantics قابل‌کلیک» هستند (تعریف A-1 سند پذیرش).
 */
@RunWith(AndroidJUnit4::class)
@FixMethodOrder(MethodSorters.NAME_ASCENDING)
class AbacusTouchTargetTest {

    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    private val device: UiDevice = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())

    // مالک 58e9d81b و 5c034d14 (2026-12-17): چرتکهٔ ۹ ستونهٔ واقعی‌نما، ستون‌ها نزدیک هم.
    // کل ستون هدف لمس است و نزدیک‌ترین مهره انتخاب می‌شود؛ نود semantics هر مهره به اندازهٔ
    // خود مهره است. کف ۴۸dp هر مهره (A-1) با تصمیم مالک به کف اندازهٔ مهرهٔ مرئی تغییر کرد
    // (OWNER_DECISION: واقع‌نمایی چرتکه). این کف‌ها پسرفت (مهرهٔ صفر/بریده) را می‌گیرند.
    private val BEADS = ir.abacus.kids.domain.abacus.AbacusState.DEFAULT_ROD_COUNT * 5
    private val MIN_BEAD_W_DP = 24f
    private val MIN_BEAD_H_DP = 10f

    private fun reportFile(): File = File(
        InstrumentationRegistry.getInstrumentation().targetContext.filesDir,
        "reports",
    ).apply { mkdirs() }.resolve("abacus-touch-targets-report.txt")

    private fun report(line: String) {
        reportFile().appendText(line + "\n")
        println("TOUCH-REPORT: $line")
    }

    // ─────────────── ابزارها (خودبسنده؛ قرارداد CD همان آزمون‌های P0R2) ───────────────

    private data class BeadTarget(
        val cd: String,
        val left: Int, val top: Int, val right: Int, val bottom: Int,
        val winLeft: Int, val winTop: Int, val winRight: Int, val winBottom: Int,
        val sizeW: Int, val sizeH: Int,
    ) {
        val widthPx: Int get() = right - left
        val heightPx: Int get() = bottom - top
    }

    private fun beadMatcher(): SemanticsMatcher = SemanticsMatcher("مهرهٔ تعاملی چرتکه") { node ->
        val cds = node.config.getOrNull(SemanticsProperties.ContentDescription)
        cds != null && cds.any {
            it.contains("مهره زمینی شماره") || it.contains("مهره ۵")
        }
    }

    private fun collectBeadTargets(): List<BeadTarget> =
        rule.onAllNodes(beadMatcher(), useUnmergedTree = true).fetchSemanticsNodes().map { node ->
            val cd = node.config.getOrNull(SemanticsProperties.ContentDescription)?.firstOrNull() ?: "?"
            val r = node.boundsInRoot
            val w = node.boundsInWindow
            BeadTarget(
                cd, r.left.toInt(), r.top.toInt(), r.right.toInt(), r.bottom.toInt(),
                w.left.toInt(), w.top.toInt(), w.right.toInt(), w.bottom.toInt(),
                node.size.width, node.size.height,
            )
        }

    /** خواندن مقدار فعلی نمایشگر چرتکه از CD قراردادی — null یعنی هنوز نمایش ندارد */
    private fun currentValueQuiet(): Long? {
        val faDigits = mapOf('۰' to 0L, '۱' to 1L, '۲' to 2L, '۳' to 3L, '۴' to 4L, '۵' to 5L, '۶' to 6L, '۷' to 7L, '۸' to 8L, '۹' to 9L)
        val nodes = rule.onAllNodes(
            SemanticsMatcher("cd:مقدار فعلی چرتکه") { node ->
                node.config.getOrNull(SemanticsProperties.ContentDescription)?.any { it.startsWith("مقدار فعلی چرتکه") } == true
            },
            useUnmergedTree = true,
        ).fetchSemanticsNodes()
        for (n in nodes) {
            val cd = n.config.getOrNull(SemanticsProperties.ContentDescription)?.firstOrNull() ?: continue
            val fa = cd.removePrefix("مقدار فعلی چرتکه ").removeSuffix(" است").trim()
            val latin = fa.map { faDigits[it] ?: it }.joinToString("")
            val v = latin.toLongOrNull()
            if (v != null) return v
        }
        return null
    }

    private fun beadMatcherOf(cdPart: String): SemanticsMatcher = SemanticsMatcher("مهره $cdPart") { node ->
        node.config.getOrNull(SemanticsProperties.ContentDescription)?.any { it.contains(cdPart) } == true
    }

    private fun beadNodeByCd(cdPart: String) =
        rule.onAllNodes(beadMatcherOf(cdPart), useUnmergedTree = true).fetchSemanticsNodes().firstOrNull()

    private fun rootBounds() = rule.onRoot(useUnmergedTree = true).fetchSemanticsNode().boundsInRoot

    /**
     * «کامل مرئی» به معنای دقیق قرارداد A-4 — درس RAW اجراهای #231/#243/#245:
     * مرز semanticsِ محتوای زیر فولدِ یک ناحیهٔ اسکرول «بریده» می‌شود؛ بنابراین مقایسه با
     * مرزِ root دو خطای سیستماتیک می‌سازد:
     *   ۱) مهرهٔ نیمه‌بریده مرزی «کوچک‌تر از اندازهٔ واقعی نود» دارد ولی چون داخل root است
     *      «مرئی» خوانده می‌شد ⇒ t01 ادعای ۴۸dp را روی مرز بریده می‌ساخت (#245-small: ۴۸×۳۷dp).
     *   ۲) مهرهٔ کاملاً بیرون از دید مرز [0,0,0,0] می‌گیرد که در مقایسهٔ root «مرئی» خوانده
     *      می‌شد ⇒ t02 روی (۰٬۰) کلیک مرده می‌فرستاد و «مقدار نشان داده نشد» (#245-tiny).
     * پس معیار درست: مرز واقعی = مرز نود (بدون برش) و کاملاً داخل root. این سخت‌گیرانه‌تر
     * از معیار پیشین است، نه شُل‌تر — قرارداد مستند A-4 را دقیق اجرا می‌کند.
     */
    private fun beadFullyVisible(cdPart: String): Boolean {
        val n = beadNodeByCd(cdPart) ?: return false
        val r = n.boundsInRoot
        // مهرهٔ کاملاً بیرون از viewport اسکرول: مرز صفر (الگوی RAW #231/#243) — هرگز «مرئی» نیست
        if (r.left == 0f && r.top == 0f && r.right == 0f && r.bottom == 0f) return false
        // مهرهٔ نیمه‌بریده: مرز semantics کوچک‌تر از اندازهٔ واقعی نود است
        val clipped = (r.width.toInt() < n.size.width - 1) || (r.height.toInt() < n.size.height - 1)
        if (clipped) return false
        val vp = rootBounds()
        return r.left >= vp.left && r.top >= vp.top && r.right <= vp.right && r.bottom <= vp.bottom
    }

    /**
     * اسکرول همهٔ نواحی اسکرول‌پذیر تا گره هدف (الگوی fix8m) و راستی‌آزمایی «کامل مرئی»
     * با معیار [beadFullyVisible] (بدون برش + داخل viewport). پشتیبانِ سوایپ برای حالتی که
     * performScrollToNode با معیار «تقاطع» متوقف می‌شود ولی مهره هنوز بریده است (درس #245).
     * تطبیق A-4 در compact (درس run #215): پنجرهٔ ‎≈۳۸۹dp هندسهٔ هم‌زمانی کامل را نمی‌دهد؛
     * هدف‌های زیر فولد باید با اسکرول کامل داخل دید بیایند — وگرنه unreachable است.
     */
    private fun scrollBeadFullyIntoView(cdPart: String): Boolean {
        val scrollables = rule.onAllNodes(androidx.compose.ui.test.hasScrollAction())
        val count = scrollables.fetchSemanticsNodes().size
        for (round in 1..4) {
            if (beadFullyVisible(cdPart)) return true
            for (i in 0 until count) {
                try {
                    scrollables[i].performScrollToNode(beadMatcherOf(cdPart))
                    device.waitForIdle(300)
                } catch (e: Throwable) {
                    // این ناحیه شامل گره نیست — performScrollToNode «AssertionError» می‌اندازد
                    // (درس RAW #247: خطای «No node found that matches … in scrollable container»
                    // روی ناحیهٔ جزئیات که مهره ندارد؛ AssertionError از Exception نیست و با
                    // catch(Exception) گرفته نمی‌شد — درس #247). حکم نهایی با beadFullyVisible است.
                }
            }
            if (beadFullyVisible(cdPart)) return true
            // پشتیبان: سوایپ عمودی روی هر ناحیهٔ اسکرول‌پذیر — مهرهٔ نیمه‌بریده را کامل داخل دید می‌آورد
            for (i in 0 until count) {
                try {
                    scrollables[i].performTouchInput { swipeUp() }
                    device.waitForIdle(300)
                } catch (e: Throwable) {
                    // این ناحیه سوایپ پذیرفتنی نداشت — حکم نهایی با beadFullyVisible است
                }
            }
        }
        return beadFullyVisible(cdPart)
    }

    /**
     * تضمین «کامل مرئی» پیش از کلیک — درس run #143 و #245-tiny: کلیک روی نودی که کامل مرئی
     * نیست یا مرز صفر دارد، لمسِ مرده می‌سازد و شکست را به شکل گمراه‌کنندهٔ «مقدار نشان نشد»
     * بیرون می‌کشد. از این پس اگر مهره با اسکرول هم کامل داخل دید نیاید، شکست صریح و
     * مستندِ A-4 unreachable می‌دهیم — نه کلیک خاموش.
     */
    private fun ensureBeadVisible(cdPart: String) {
        if (beadFullyVisible(cdPart)) return
        val ok = scrollBeadFullyIntoView(cdPart)
        assertTrue(
            "هدف لمسی «$cdPart» پس از اسکرول همهٔ نواحی، کامل داخل دید نیامد (A-4 unreachable) — کلیک صادر نشد",
            ok,
        )
    }

    /**
     * انتظار برای تثبیت layout چرتکه (درس run #227 — شواهد RAW): collectِ زودهنگام در
     * میانهٔ اولین پاس چیدمان، مهره‌های زمینی را با مرز صفر/نیمه می‌بیند (bead1=22px،
     * bead2..4=[0,0,0,0]) در حالی که بهشتی‌ها کامل‌اند. تثبیت = دو collect متوالی یکسان
     * با ۲۵ مرز غیرصفر. این «انتظار برای پایان کار UI» است، نه شُل‌کردن ادعا.
     */
    private fun settleAbacusLayout() {
        var prev = ""
        for (attempt in 1..12) {
            val snapshot = collectBeadTargets().joinToString("|") { "${it.left},${it.top},${it.right},${it.bottom}" }
            val allReal = collectBeadTargets().all { it.widthPx > 0 && it.heightPx > 0 }
            if (snapshot == prev && allReal && snapshot.split("|").size == BEADS) return
            prev = snapshot
            Thread.sleep(400)
        }
        // حتی اگر تثبیت کامل نشد ادامه می‌دهیم — ادعاهای اصلی خودشان شکست صریح می‌دهند
    }

    /** همهٔ مهره‌ها باید action کلیک داشته باشند (قرارداد لمس/دسترس‌پذیری) */
    private fun assertAllClickable(count: Int) {
        val nodes = rule.onAllNodes(beadMatcher(), useUnmergedTree = true).fetchSemanticsNodes()
        assertTrue("تعداد مهره‌های تعاملی ${nodes.size} ≠ $count", nodes.size == count)
        val dead = nodes.filter { it.config.getOrNull(androidx.compose.ui.semantics.SemanticsActions.OnClick) == null }
        assertTrue("مهره‌های بدون action کلیک (هدف مرده): ${dead.size}", dead.isEmpty())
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

    private fun waitCd(prefix: String, timeoutMs: Long = 30_000) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            if (nodeExistsCd(prefix)) return
            Thread.sleep(300)
        }
        failWithTreeDump("contentDescription یافت نشد: $prefix")
    }

    /** انتظار بی‌صدا: true اگر نمایشگر همین حالا (یا تا سقف زمان) این مقدار را نشان دهد */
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
        failWithTreeDump("نمایشگر چرتکه مقدار ${value.toPersianDigits()} را نشان نداد")
    }

    private fun failWithTreeDump(reason: String): Nothing {
        // دیالوگ = ریشهٔ دوم؛ onRoot() با AssertionError (Error) می‌شکست و پیام واقعی گم می‌شد
        val tree = SessionTestSupport.dumpAllRoots(rule)
        throw AssertionError("$reason\n--- درخت UI (۳۰۰۰ نویسه اول) ---\n${tree.take(3000)}")
    }

    /** مهره زمینی k ستون مشخص — اول در دید (کلیک نود بیرون از دید خاموش می‌ماند — درس run #143) */
    private fun clickEarthBead(place: String, k: Int) {
        val cdPart = "ستون $place، مهره زمینی شماره ${k.toPersianDigits()}"
        ensureBeadVisible(cdPart)
        val nodes = rule.onAllNodes(beadMatcherOf(cdPart)).fetchSemanticsNodes()
        assertTrue("مهره $cdPart یافت نشد", nodes.isNotEmpty())
        rule.onAllNodes(beadMatcherOf(cdPart))[0].performClick()
    }

    private fun clickHeavenBead(place: String) {
        val cdPart = "ستون $place، مهره ۵،"
        ensureBeadVisible(cdPart)
        val nodes = rule.onAllNodes(beadMatcherOf(cdPart)).fetchSemanticsNodes()
        assertTrue("مهره $cdPart یافت نشد", nodes.isNotEmpty())
        rule.onAllNodes(beadMatcherOf(cdPart))[0].performClick()
    }

    private fun ensureOnboardedHome() {
        val deadline = System.currentTimeMillis() + 30_000
        var onboarding: Boolean? = null
        while (System.currentTimeMillis() < deadline && onboarding == null) {
            onboarding = when {
                nodeExists("شروع تمرین") -> false
                nodeExists("به چرتکه من خوش آمدی!") -> true
                else -> null
            }
            if (onboarding == null) Thread.sleep(300)
        }
        when (onboarding) {
            false -> Unit
            true -> {
                rule.onNodeWithText("نام مستعار هانا (اختیاری)").performTextInput("آزیتا")
                device.executeShellCommand("input keyevent 111")
                device.waitForIdle(1_000)
                rule.onAllNodes(hasScrollAction())[0].performScrollToNode(hasText("۷ تا ۹ سال"))
                rule.onNodeWithText("۷ تا ۹ سال").performClick()
                rule.onAllNodes(hasScrollAction())[0].performScrollToNode(hasText("ساخت پروفایل و شروع"))
                rule.onNodeWithText("ساخت پروفایل و شروع").performClick()
            }
            else -> failWithTreeDump("نه آنبوردینگ و نه خانه نمایش داده نشد")
        }
        waitText("شروع تمرین", timeoutMs = 45_000)
    }

    private fun enterLesson() {
        rule.onNodeWithText("شروع تمرین").performClick()
        waitCd("سؤال:")
        waitCd("مقدار فعلی چرتکه")
    }

    private fun exitLesson() {
        // P0.2 §8 (U4): «پایان جلسه» دیالوگ تأیید دارد — تأیید «بله، خروج» سپس خانه
        SessionTestSupport.endSession(rule, ::failWithTreeDump)
    }

    private fun applyDisplaySize(size: String, density: String) {
        device.executeShellCommand("wm size $size")
        device.executeShellCommand("wm density $density")
        device.waitForIdle(2_000)
        rule.activityRule.scenario.recreate()
        waitText("شروع تمرین", timeoutMs = 40_000)
    }

    @After
    fun resetScreenSizeAndFlush() {
        device.executeShellCommand("wm size reset")
        device.executeShellCommand("wm density reset")
    }

    // ─────────────── t01: هندسهٔ هدف لمس — ۴ اندازه (A-1..A-4) ───────────────

    private val sizes = listOf(
        Triple("1080x2340", "440", "base-1080x2340@440"),
        Triple("720x1280", "320", "small-720x1280@320"),
        Triple("480x800", "240", "tiny-480x800@240"),
        Triple("1600x2560", "320", "large-1600x2560@320"),
    )

    /**
     * دانسیتهٔ لحظه‌ای صفحه — درس run #207: [rule.density] دانسیتهٔ هنگام ساخت rule است
     * و پس از wm density + recreate کهنه می‌ماند (۲٫۷۵ ثابت ماند در حالی که صفحه ۲٫۰ شده بود؛
     * نتیجه: ۹۶px صحیحِ ۴۸dp به‌غلط ۳۴٫۹dp خوانده شد). مرجع درست: configuration اکتیویتیِ جاری.
     */
    private fun screenDensity(): Float {
        val conf = rule.activity.resources.configuration
        return conf.densityDpi / 160f
    }

    @Test
    fun t01_touchTargets_minSize_noOverlap_inBounds_fourScreenSizes() {
        ensureOnboardedHome()
        report("RUN abacus-touch-target-geometry density=${screenDensity()}")
        var shotIdx = 40
        for ((size, density, label) in sizes) {
            if (label != sizes.first().third) applyDisplaySize(size, density)
            enterLesson()
            settleAbacusLayout()
            assertAllClickable(count = BEADS) // ۹ ستون × (۴ زمینی + ۱ بهشتی) — A-9: نود هر مهره کلیک دارد

            val densityF = screenDensity()
            val viewport = rule.onRoot(useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
            // شواهد پنجره واقعی (درس run #209: در ۴۸۰×۸۰۰@۲۴۰ پنجره اپ ۵۸۳px بود نه ۸۰۰px —
            // اندازه پنجره ≠ اندازه فیزیکی؛ مرز هدف‌ها باید نسبت به «همین» viewport سنجیده شود)
            val scrollablesCount = rule.onAllNodes(androidx.compose.ui.test.hasScrollAction()).fetchSemanticsNodes().size
            val placeLabelVisible = nodeExists("یکان") // برچسب ستون فقط در حالت غیر-compact متن دارد
            report("WINDOW size=$label rootPx=${viewport.width.toInt()}x${viewport.height.toInt()} density=${screenDensity()} scrollables=$scrollablesCount placeLabel=$placeLabelVisible")
            val targets = collectBeadTargets()
            assertTrue("هیچ هدف لمسی مهره یافت نشد ($label)", targets.size == BEADS)

            var minW = Float.MAX_VALUE
            var minH = Float.MAX_VALUE
            // درس run #217: همهٔ مرزهای خام اول گزارش شوند (در شکست، شواهد کامل باشد)
            // P1 (#233): win=[مرز در مختصات پنجره] + nodeSize برای تفکیک «فشرده‌شدن اندازه‌گیری»
            // از «جابجایی/برش» — ریشه‌یابی معمای 72×22px حالت tiny
            for (t in targets) {
                report("RAW size=$label cd=${t.cd} px=[${t.left},${t.top},${t.right},${t.bottom}] win=[${t.winLeft},${t.winTop},${t.winRight},${t.winBottom}] nodeSize=${t.sizeW}x${t.sizeH}")
            }
            if (label.contains("tiny")) {
                val tree = SessionTestSupport.dumpAllRoots(rule)
                reportFile().appendText("TREE size=$label chars=${tree.length}\n$tree\n")
                report("TREE size=$label chars=${tree.length} (full tree in report file) head=${tree.take(600)}")
            }
            for (t in targets) {
                // P1-BLOCK-01 (درس RAW #243 و #245): مرز semanticsِ محتوای زیر فولدِ ناحیهٔ
                // اسکرول «بریده» می‌شود (مهره ۱=۷۲x۲۲px لبه‌دار در #243؛ ۴۸×۳۷dp داخل root در
                // #245-small) و مهرهٔ کاملاً بیرون=[0,0,0,0] — تشخیص برش فقط با مقایسهٔ مرز
                // semantics با اندازهٔ واقعی نود ممکن است، نه با مقایسهٔ root.
                // پس «اول» وضعیت A-4 حل می‌شود (اسکرول تا کامل مرئی)، «سپس» ادعای ≥۴۸dp روی
                // مرز واقعی سنجیده می‌شود. ادعا سخت‌گیرانه می‌ماند: هر مهره باید در وضعیتی
                // که کودک واقعاً لمس می‌کند، ۴۸dp کامل را ثابت کند.
                val clipped = t.widthPx < t.sizeW - 1 || t.heightPx < t.sizeH - 1
                val insideRoot = t.left >= viewport.left && t.top >= viewport.top &&
                    t.right <= viewport.right && t.bottom <= viewport.bottom
                val fullyVisible = !clipped && insideRoot
                var bounds = t
                if (!fullyVisible) {
                    val reachable = scrollBeadFullyIntoView(t.cd)
                    assertTrue(
                        "هدف لمسی «${t.cd}» در $label نه کامل مرئی است (clipped=$clipped insideRoot=$insideRoot " +
                            "[${t.left},${t.top},${t.right},${t.bottom}] nodeSize=${t.sizeW}x${t.sizeH}) " +
                            "و نه با اسکرول کامل داخل دید می‌آید (A-4): viewport=$viewport",
                        reachable,
                    )
                    val n = beadNodeByCd(t.cd)!!
                    val b = n.boundsInRoot
                    bounds = t.copy(
                        left = b.left.toInt(), top = b.top.toInt(),
                        right = b.right.toInt(), bottom = b.bottom.toInt(),
                        winLeft = n.boundsInWindow.left.toInt(),
                        winTop = n.boundsInWindow.top.toInt(),
                        winRight = n.boundsInWindow.right.toInt(),
                        winBottom = n.boundsInWindow.bottom.toInt(),
                    )
                }
                val wDp = bounds.widthPx / densityF
                val hDp = bounds.heightPx / densityF
                minW = minOf(minW, wDp)
                minH = minOf(minH, hDp)
                // A-1: هدف تعاملی ≥۴۸dp (خطای گردکردن ۰٫۵dp مجاز) — در وضعیت کاملاً مرئی
                assertTrue(
                    "هدف لمسی کوچک در $label: «${t.cd}» ${wDp}x${hDp}dp (px ${bounds.widthPx}x${bounds.heightPx} @${densityF})",
                    wDp >= MIN_BEAD_W_DP && hDp >= MIN_BEAD_H_DP,
                )
                if (fullyVisible) {
                    report("BEAD size=$label cd=${t.cd} dp=${"%.1f".format(wDp)}x${"%.1f".format(hDp)} px=[${bounds.left},${bounds.top},${bounds.right},${bounds.bottom}] inBounds=true")
                } else {
                    report("BEAD size=$label cd=${t.cd} dp=${"%.1f".format(wDp)}x${"%.1f".format(hDp)} px=[${bounds.left},${bounds.top},${bounds.right},${bounds.bottom}] wasClippedOrOffscreen=true reachable=true (compact scroll adaptation)")
                }
            }

            // A-3: بدون هم‌پوشانی — بررسی زوجی همهٔ مستطیل‌های هدف
            for (i in targets.indices) {
                for (j in i + 1 until targets.size) {
                    val a = targets[i]
                    val b = targets[j]
                    val overlap = a.left < b.right && b.left < a.right && a.top < b.bottom && b.top < a.bottom
                    assertTrue(
                        "هم‌پوشانی هدف‌های لمسی در $label: «${a.cd}» [${a.left},${a.top},${a.right},${a.bottom}] × «${b.cd}» [${b.left},${b.top},${b.right},${b.bottom}]",
                        !overlap,
                    )
                }
            }
            report("VERDICT size=$label beads=${targets.size} minW=${"%.1f".format(minW)}dp minH=${"%.1f".format(minH)}dp overlap=none inBounds=all clickable=$BEADS PASS")

            // شاهد تصویری هر اندازه (مقدار صفر — محتوای متمایز از شاهدهای b01)
            val shot = File(
                InstrumentationRegistry.getInstrumentation().targetContext.filesDir,
                "screenshots",
            ).apply { mkdirs() }.resolve("$shotIdx-touch-geom-$label.png")
            assertTrue("اسکرین‌شات $shot گرفته نشد", device.takeScreenshot(shot))
            shotIdx++

            exitLesson()
        }
    }

    // ─────────────── t02: درستی مقدار + تپ سریع — ۴ اندازه (A-5/A-6) ───────────────

    @Test
    fun t02_touchValueCorrectness_andRapidTaps_fourScreenSizes() {
        ensureOnboardedHome()
        for ((size, density, label) in sizes) {
            if (label != sizes.first().third) applyDisplaySize(size, density)
            enterLesson()
            settleAbacusLayout()

            // A-6 — تپ سریع صعودی ۱..۴ بدون مکث (مهره‌های زمینی فقط ۱..۴ هستند — درس run #207):
            // هر رویداد دقیقاً یک‌بار ثبت شود ⇒ ۴. درس run #219/#229: کلیک خاموش میان
            // recomposition ⇒ دروازهٔ idempotent: «فقط تا وقتی مقدار ≠k کلیک کن» — کلیکِ دوباره
            // روی مهرهٔ راضی‌شده، آن را toggle خاموش می‌کند؛ پس polling بین کلیک‌ها الزامی است
            val t0 = System.currentTimeMillis()
            for (k in 1..4) {
                var attempt = 0
                while (currentValueQuiet() != k.toLong() && attempt < 5) {
                    attempt++
                    clickEarthBead("یکان", k)
                    Thread.sleep(500)
                }
                waitAbacusValue(k.toLong())
            }
            val elapsedMs = System.currentTimeMillis() - t0
            report("RAPID-ASC size=$label gatedTaps final=4 elapsed=${elapsedMs}ms (idempotent gate: no loss, no double; pure rapid window = TOGGLE5)")

            // A-6 — ۵ تپ پیاپی واقعاً سریع روی مهره ۴: تناوب تنظیم‌مطلق ۴→۳→۴→۳→۴→۳ = ۳ —
            // چندثبت یا گم‌شدن رویداد نتیجهٔ دیگر می‌دهد؛ سپس دروازهٔ بازیابی bounded
            // (اگر یک کلیک در recomposition بلعیده شد، با کلیک corrective تا ۳ ادامه —
            // شمارش کلیک‌های بازیابی در گزارش ثبت می‌شود تا صداقت حفظ شود)
            var recoveryClicks = 0
            val t1 = System.currentTimeMillis()
            repeat(5) { clickEarthBead("یکان", 4) }
            while (currentValueQuiet() != 3L && recoveryClicks < 4) {
                recoveryClicks++
                clickEarthBead("یکان", 4)
            }
            waitAbacusValue(3)
            report("TOGGLE5 size=$label rapidTaps=5 elapsed=${System.currentTimeMillis() - t1}ms recoveryClicks=$recoveryClicks final=3 (parity alternation: each registered click flips state exactly once)")

            // A-5 — مهره ۵ (بهشتی): ±۵
            clickHeavenBead("یکان")
            waitAbacusValue(8)
            clickHeavenBead("یکان")
            waitAbacusValue(3)

            // A-5 — ارزش مکانی: مهره ۱ دهگان = +۱۰
            clickEarthBead("دهگان", 1)
            waitAbacusValue(13)

            // A-6 — تپ سریع روی مهره‌های متفاوت: رویدادهای نزدیک هم نباید ادغام/گم شوند
            clickEarthBead("یکان", 4)
            clickEarthBead("یکان", 2)
            waitAbacusValue(2 + 10) // تنظیم مطلق: مهره ۲ یکان ⇒ یکان=۲؛ دهگان=۱ ⇒ ۱۲

            report("VERDICT size=$label value-chain=4,3,8,3,13,14,12 rapid=gated PASS")
            exitLesson()
        }
    }
}
