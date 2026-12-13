package ir.abacus.kids

import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.printToString

/**
 * کمک‌کننده‌های مشترک آزمون‌های instrumentation.
 *
 * P0.2 §8 (U4): از a290b42 دکمهٔ «پایان جلسه» در LessonScreen یک UcmasDialog تأیید باز می‌کند
 * (عنوان «پایان جلسه»، تأیید `physical_exit_yes` = «بله، خروج»، انصراف `physical_exit_no` =
 * «ادامه تمرین»). آزمون‌هایی که جلسه را می‌بندند باید دیالوگ را صریحاً تأیید کنند — run #302:
 * ۷/۱۸ آزمون بدون تأیید دیالوگ در انتظار «شروع تمرین» شکست خوردند.
 *
 * دیالوگ پنجرهٔ جداست؛ با دو ریشهٔ compose، `onRoot()` خطای AssertionError (Error، نه
 * Exception) می‌دهد و پیام واقعی شکست گم می‌شد. [dumpAllRoots] همهٔ ریشه‌ها را چاپ می‌کند و
 * هر Throwable را می‌گیرد تا علت واقعی همیشه در پیام شکست بماند.
 */
object SessionTestSupport {
    /** R.string.lesson_end_session */
    const val END_SESSION = "پایان جلسه"

    /** R.string.physical_exit_yes — دکمهٔ تأیید دیالوگ خروج از درس */
    const val EXIT_CONFIRM_YES = "بله، خروج"

    /** R.string.home_start_lesson — نشانهٔ بازگشت به خانه */
    const val HOME_START = "شروع تمرین"

    private fun nodeExists(rule: ComposeTestRule, text: String): Boolean =
        rule.onAllNodesWithText(text, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()

    /**
     * پایان جلسهٔ درس: کلیک «پایان جلسه» ← انتظار و کلیک «بله، خروج» در دیالوگ تأیید ←
     * انتظار «شروع تمرین» در خانه (و بسته‌شدن دیالوگ). هر گام در شکست با [fail] (tree dump) قطع می‌شود.
     */
    fun endSession(
        rule: ComposeTestRule,
        fail: (String) -> Nothing,
        dialogTimeoutMs: Long = 15_000,
        homeTimeoutMs: Long = 40_000,
    ) {
        rule.onNodeWithText(END_SESSION).performClick()

        val dialogDeadline = System.currentTimeMillis() + dialogTimeoutMs
        while (!nodeExists(rule, EXIT_CONFIRM_YES) && System.currentTimeMillis() < dialogDeadline) {
            Thread.sleep(250)
        }
        if (!nodeExists(rule, EXIT_CONFIRM_YES)) {
            fail("دیالوگ تأیید خروج («$EXIT_CONFIRM_YES») پس از کلیک «$END_SESSION» ظاهر نشد")
        }
        rule.onNodeWithText(EXIT_CONFIRM_YES).performClick()

        val homeDeadline = System.currentTimeMillis() + homeTimeoutMs
        while (System.currentTimeMillis() < homeDeadline) {
            if (nodeExists(rule, HOME_START) && !nodeExists(rule, EXIT_CONFIRM_YES)) return
            Thread.sleep(300)
        }
        if (nodeExists(rule, HOME_START) && !nodeExists(rule, EXIT_CONFIRM_YES)) return
        fail("پس از تأیید «$EXIT_CONFIRM_YES» خانه («$HOME_START») نمایش داده نشد")
    }

    /**
     * چاپ درخت semantics همهٔ ریشه‌ها (اکتیویتی + دیالوگ/پاپ‌آپ‌ها) با useUnmergedTree.
     * هرگز throw نمی‌کند: هر Throwable (از جمله AssertionError چندریشه‌ای) به متن تبدیل می‌شود.
     */
    fun dumpAllRoots(rule: ComposeTestRule): String = try {
        val count = rule.onAllNodes(isRoot(), useUnmergedTree = true).fetchSemanticsNodes().size
        if (count == 0) {
            "tree dump: no compose roots"
        } else {
            (0 until count).joinToString("\n") { i ->
                val body = try {
                    rule.onAllNodes(isRoot(), useUnmergedTree = true)[i].printToString()
                } catch (t: Throwable) {
                    "root dump failed: ${t.javaClass.name}: ${t.message}"
                }
                "=== root ${i + 1}/$count ===\n$body"
            }
        }
    } catch (t: Throwable) {
        "tree dump failed: ${t.javaClass.name}: ${t.message}"
    }
}
