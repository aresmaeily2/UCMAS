package ir.abacus.kids.domain.reminder

/**
 * FR-14 — محاسبهٔ خالص زمان یادآور روزانه (بدون وابستگی به Android).
 * زمان‌ها «ساعت محلی دستگاه» هستند؛ لایهٔ اپ offset منطقهٔ زمانی را می‌دهد.
 *
 * قانون یگانهٔ بازهٔ زمانی (۲۰۲۶-۱۲-۱۴): ۰۷:۰۰ تا ۲۰:۳۰ هر دو مجاز؛ ۰۶:۵۹ و ۲۰:۳۱ غیرمجاز.
 * این قانون فقط همین‌جا تعریف می‌شود و UI، ذخیره و بارگذاری همه از آن استفاده می‌کنند.
 */
data class ReminderSettings(val enabled: Boolean = false, val hour: Int = 17, val minute: Int = 0) {
    init {
        require(hour in 0..23) { "hour باید بین ۰ تا ۲۳ باشد: $hour" }
        require(minute in 0..59) { "minute باید بین ۰ تا ۵۹ باشد: $minute" }
        require(isInWindow(hour, minute)) { "زمان یادآور باید بین ۰۷:۰۰ و ۲۰:۳۰ باشد: $hour:$minute" }
    }

    val minuteOfDay: Int get() = hour * 60 + minute

    fun labelFa(): String {
        val p = "۰۱۲۳۴۵۶۷۸۹"
        fun two(n: Int) = n.toString().padStart(2, '0').map { p[it - '0'] }.joinToString("")
        return "${two(hour)}:${two(minute)}"
    }

    companion object {
        /** ۰۷:۰۰ */
        const val EARLIEST_MINUTE_OF_DAY = 7 * 60
        /** ۲۰:۳۰ */
        const val LATEST_MINUTE_OF_DAY = 20 * 60 + 30
        const val STEP_MINUTES = 30

        fun isInWindow(hour: Int, minute: Int): Boolean =
            hour in 0..23 && minute in 0..59 &&
                (hour * 60 + minute) in EARLIEST_MINUTE_OF_DAY..LATEST_MINUTE_OF_DAY

        /** ساخت امن از مقدار ذخیره‌شده یا ورودی نامعتبر: همیشه داخل بازه برمی‌گرداند. */
        fun clamped(enabled: Boolean, hour: Int, minute: Int): ReminderSettings {
            val total = (hour.coerceIn(0, 23) * 60 + minute.coerceIn(0, 59))
                .coerceIn(EARLIEST_MINUTE_OF_DAY, LATEST_MINUTE_OF_DAY)
            return ReminderSettings(enabled, total / 60, total % 60)
        }

        /** جابه‌جایی گام‌به‌گام، محدود به بازه. */
        fun shifted(s: ReminderSettings, deltaMinutes: Int): ReminderSettings {
            val total = (s.minuteOfDay + deltaMinutes).coerceIn(EARLIEST_MINUTE_OF_DAY, LATEST_MINUTE_OF_DAY)
            return s.copy(hour = total / 60, minute = total % 60)
        }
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

    /**
     * همان محاسبه با در نظر گرفتن تغییر offset بین «اکنون» و «زمان هدف» (ساعت تابستانی).
     * offsetAt(epochMs) باید offset منطقهٔ زمانی در آن لحظه را بدهد.
     * نتیجه همیشه مثبت است و ساعت دیواری هدف را حفظ می‌کند.
     */
    fun delayUntilNextMs(nowEpochMs: Long, hour: Int, minute: Int, offsetAt: (Long) -> Long): Long {
        val first = delayUntilNextMs(nowEpochMs, offsetAt(nowEpochMs), hour, minute)
        val targetOffset = offsetAt(nowEpochMs + first)
        val corrected = first - (targetOffset - offsetAt(nowEpochMs))
        return if (corrected > 0) corrected else corrected + DAY_MS
    }

    /** شمارهٔ روز محلی؛ برای جلوگیری از دو اعلان در یک روز. */
    fun localDay(epochMs: Long, zoneOffsetMs: Long): Long = Math.floorDiv(epochMs + zoneOffsetMs, DAY_MS)

    /** اعلان فقط وقتی نمایش داده می‌شود که فعال باشد و امروز قبلاً نمایش داده نشده باشد. */
    fun shouldNotify(settings: ReminderSettings, lastShownDay: Long?, nowEpochMs: Long, zoneOffsetMs: Long): Boolean =
        settings.enabled && lastShownDay != localDay(nowEpochMs, zoneOffsetMs)
}
