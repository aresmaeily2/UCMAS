package ir.abacus.kids.domain.reminder

/**
 * FR-14 — محاسبهٔ خالص زمان یادآور روزانه (بدون وابستگی به Android).
 * زمان‌ها «ساعت محلی دستگاه» هستند؛ لایهٔ اپ offset منطقهٔ زمانی را می‌دهد.
 */
data class ReminderSettings(val enabled: Boolean = false, val hour: Int = 17, val minute: Int = 0) {
    init {
        require(hour in 0..23) { "hour باید بین ۰ تا ۲۳ باشد: $hour" }
        require(minute in 0..59) { "minute باید بین ۰ تا ۵۹ باشد: $minute" }
    }

    /** محدودهٔ مجاز برای کودک ۷ تا ۹ سال: نه پیش از ۷ صبح و نه پس از ۹ شب. */
    val isChildFriendlyHour: Boolean get() = hour in 7..20

    fun labelFa(): String {
        val p = "۰۱۲۳۴۵۶۷۸۹"
        fun two(n: Int) = n.toString().padStart(2, '0').map { p[it - '0'] }.joinToString("")
        return "${two(hour)}:${two(minute)}"
    }
}

object ReminderSchedule {
    const val DAY_MS = 24L * 60L * 60L * 1000L

    /** میلی‌ثانیه تا نوبت بعدیِ hour:minute محلی؛ اگر همین لحظه باشد، فردا. همیشه در (0, DAY_MS]. */
    fun delayUntilNextMs(nowEpochMs: Long, zoneOffsetMs: Long, hour: Int, minute: Int): Long {
        val localNow = nowEpochMs + zoneOffsetMs
        val sinceMidnight = Math.floorMod(localNow, DAY_MS)
        val target = (hour * 60L + minute) * 60_000L
        val delay = target - sinceMidnight
        return if (delay > 0) delay else delay + DAY_MS
    }

    /** شمارهٔ روز محلی؛ برای جلوگیری از دو اعلان در یک روز. */
    fun localDay(epochMs: Long, zoneOffsetMs: Long): Long = Math.floorDiv(epochMs + zoneOffsetMs, DAY_MS)

    /** اعلان فقط وقتی نمایش داده می‌شود که فعال باشد و امروز قبلاً نمایش داده نشده باشد. */
    fun shouldNotify(settings: ReminderSettings, lastShownDay: Long?, nowEpochMs: Long, zoneOffsetMs: Long): Boolean =
        settings.enabled && lastShownDay != localDay(nowEpochMs, zoneOffsetMs)
}
