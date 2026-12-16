package ir.abacus.kids.audio

import android.content.Context

/** تنظیم والد: آیا برای متنی که فایل صوتی آماده ندارد، از گوینده سیستم (TTS) استفاده شود؟ پیش‌فرض: بله. */
object AudioPrefs {
    private const val FILE = "audio_prefs"
    private const val KEY_TTS_FALLBACK = "tts_fallback_enabled"

    fun ttsFallbackEnabled(context: Context): Boolean =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getBoolean(KEY_TTS_FALLBACK, true)

    fun setTtsFallbackEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putBoolean(KEY_TTS_FALLBACK, enabled).apply()
    }
}
