package ir.abacus.kids.reminder

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import ir.abacus.kids.MainActivity
import ir.abacus.kids.R
import ir.abacus.kids.domain.reminder.ReminderSchedule
import ir.abacus.kids.domain.reminder.ReminderSettings
import java.util.TimeZone
import java.util.concurrent.TimeUnit

/**
 * FR-14 — یادآور روزانهٔ تمرین (۲۰۲۶-۱۲).
 * - فقط والد (پشت PIN، داشبورد والد) آن را روشن/خاموش و زمانش را انتخاب می‌کند.
 * - WorkManager با کار یکتا (REPLACE): هیچ‌وقت دو زمان‌بندی هم‌زمان وجود ندارد و پس از راه‌اندازی مجدد
 *   دستگاه خود WorkManager کار را بازیابی می‌کند (بدون BroadcastReceiver اختصاصی).
 * - حداکثر یک اعلان در هر روز محلی (lastShownDay)؛ متن اعلان نام کودک را ندارد (حریم خصوصی روی صفحهٔ قفل).
 * - بدون مجوز POST_NOTIFICATIONS (Android 13+) هیچ اعلانی ارسال نمی‌شود و اپ از کار نمی‌افتد.
 */
object PracticeReminder {
    const val CHANNEL_ID = "practice_reminder"
    const val WORK_NAME = "ucmas_daily_practice_reminder"
    const val NOTIFICATION_ID = 4101
    private const val PREFS = "ucmas_reminder"

    fun load(context: Context): ReminderSettings {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        // قانون بازه فقط در ReminderSettings تعریف شده؛ مقدار خراب یا قدیمی هرگز خارج از بازه بارگذاری نمی‌شود.
        return ReminderSettings.clamped(
            enabled = p.getBoolean("enabled", false),
            hour = p.getInt("hour", 17),
            minute = p.getInt("minute", 0),
        )
    }

    fun save(context: Context, settings: ReminderSettings) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putBoolean("enabled", settings.enabled)
            .putInt("hour", settings.hour)
            .putInt("minute", settings.minute)
            .apply()
        reschedule(context, settings)
    }

    fun lastShownDay(context: Context): Long? =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getLong("lastShownDay", Long.MIN_VALUE)
            .takeIf { it != Long.MIN_VALUE }

    fun markShown(context: Context, day: Long) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putLong("lastShownDay", day).apply()
    }

    fun zoneOffsetMs(nowEpochMs: Long): Long = TimeZone.getDefault().getOffset(nowEpochMs).toLong()

    fun canPostNotifications(context: Context): Boolean =
        Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    /** زمان‌بندی (یا لغو) نوبت بعدی؛ کار یکتا با REPLACE از تکرار جلوگیری می‌کند. */
    fun reschedule(context: Context, settings: ReminderSettings = load(context)) {
        val wm = WorkManager.getInstance(context)
        if (!settings.enabled) {
            wm.cancelUniqueWork(WORK_NAME)
            return
        }
        val now = System.currentTimeMillis()
        // offset در لحظهٔ هدف هم لحاظ می‌شود (ساعت تابستانی).
        val delay = ReminderSchedule.delayUntilNextMs(now, settings.hour, settings.minute) { zoneOffsetMs(it) }
        val request = OneTimeWorkRequestBuilder<PracticeReminderWorker>()
            .setInitialDelay(delay, TimeUnit.MILLISECONDS)
            .addTag(WORK_NAME)
            .build()
        wm.enqueueUniqueWork(WORK_NAME, ExistingWorkPolicy.REPLACE, request)
    }

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= 26) {
            val nm = context.getSystemService(NotificationManager::class.java) ?: return
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.reminder_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply { description = context.getString(R.string.reminder_channel_desc) }
            nm.createNotificationChannel(channel)
        }
    }

    /** @return true اگر اعلان واقعاً ارسال شد. */
    fun showNow(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return false
        }
        ensureChannel(context)
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pending = PendingIntent.getActivity(
            context, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_reminder)
            .setContentTitle(context.getString(R.string.reminder_notification_title))
            .setContentText(context.getString(R.string.reminder_notification_text))
            .setContentIntent(pending)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        return try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
            true
        } catch (e: SecurityException) {
            android.util.Log.w("PracticeReminder", "notification permission revoked", e)
            false
        }
    }
}

/**
 * تغییر منطقهٔ زمانی یا ساعت دستگاه: تأخیر WorkManager مطلق است، پس نوبت بعدی با ساعت محلی جدید
 * دوباره محاسبه می‌شود. (راه‌اندازی مجدد دستگاه را خود WorkManager بازیابی می‌کند.)
 * این دو broadcast جزو استثناهای مجاز broadcast ضمنی در Android 8+ هستند.
 */
class ReminderTimeChangeReceiver : android.content.BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_TIMEZONE_CHANGED, Intent.ACTION_TIME_CHANGED ->
                PracticeReminder.reschedule(context.applicationContext)
        }
    }
}

class PracticeReminderWorker(appContext: Context, params: WorkerParameters) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        val ctx = applicationContext
        val settings = PracticeReminder.load(ctx)
        val now = System.currentTimeMillis()
        val offset = PracticeReminder.zoneOffsetMs(now)
        if (ReminderSchedule.shouldNotify(settings, PracticeReminder.lastShownDay(ctx), now, offset)) {
            if (PracticeReminder.showNow(ctx)) {
                PracticeReminder.markShown(ctx, ReminderSchedule.localDay(now, offset))
            }
        }
        // نوبت فردا (یا لغو اگر خاموش شده باشد)
        PracticeReminder.reschedule(ctx, settings)
        return Result.success()
    }
}
