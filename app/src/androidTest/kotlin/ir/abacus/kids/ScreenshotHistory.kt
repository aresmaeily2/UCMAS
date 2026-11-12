package ir.abacus.kids

import java.security.MessageDigest

/**
 * تاریخچهٔ md5 همهٔ اسکرین‌شات‌های ثبت‌شده در سوییته — مشترک بین کلاس‌های آزمون.
 *
 * درس run #277-att2: فریم کهنهٔ framebuffer (swiftshader) می‌تواند با اسکرین‌شاتِ
 * یک لحظهٔ متفاوتِ قبلی پیکسل‌به‌پیکسل یکسان باشد (`03-home.png` در برابر
 * `16-home-with-first-badge.png` — همان md5) و گیت md5 سطح CI جاب را قرمز کند،
 * در حالی که ادعاهای semantics همان لحظه سبز بودند (درخت تازه، فریم کهنه).
 *
 * هر رندرِ واقعاً تازه به‌خاطر ساعت نوار وضعیت (بخشی از تصویر) متمایز است؛
 * پس برخورد md5 با تاریخچه = فریم کهنه. این ابزار فقط سخت‌گیریِ شواهد را بیشتر
 * می‌کند (هیچ ادعایی حذف/تضعیف نمی‌شود)؛ داوری نهایی همچنان گیت مستقل md5 در CI است.
 */
object ScreenshotHistory {
    val seen = HashSet<String>()

    fun md5Of(bytes: ByteArray): String =
        MessageDigest.getInstance("MD5").digest(bytes).joinToString("") { "%02x".format(it) }

    /** ثبت md5 فریم پذیرفته‌شده */
    fun record(bytes: ByteArray) {
        seen.add(md5Of(bytes))
    }
}
