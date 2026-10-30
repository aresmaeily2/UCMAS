package ir.abacus.kids

import android.content.Context
import android.speech.tts.TextToSpeech
import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.util.Locale
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/**
 * فاز ۷ — شواهد واقعی FR-13 روی گوینده سیستم شبیه‌ساز CI:
 * ۱) TTS سیستم روی دستگاه واقعیِ شبیه‌ساز init می‌شود (SUCCESS).
 * ۲) دسترس‌پذیری گوینده فارسی (fa-IR و fa) اندازه‌گیری و به‌صورت فایل + logcat ثبت
 *    می‌شود؛ نتیجه در device-capture (files/reports) پول می‌شود.
 *
 * صداقت: اگر گوینده فارسی روی این نسخه شبیه‌ساز نباشد، آزمون «شکست نمی‌خورد» ولی
 * نتیجه صادقانه در گزارش ثبت می‌شود — این محدودیت همان L-2 در KNOWN_LIMITATIONS است
 * (در اپ واقعی، موتور صادقانه غیرآماده می‌شود و UI بدون صوت کار می‌کند).
 */
@RunWith(AndroidJUnit4::class)
class AudioAvailabilityInstrumentedTest {

    @Test
    fun systemTtsInitializesAndPersianAvailabilityIsRecorded() {
        val context: Context = InstrumentationRegistry.getInstrumentation().targetContext
        val latch = CountDownLatch(1)
        var initStatus = Int.MIN_VALUE
        val tts = TextToSpeech(context, TextToSpeech.OnInitListener { status ->
            initStatus = status
            latch.countDown()
        })

        val initialized = latch.await(45, TimeUnit.SECONDS)
        try {
            assertTrue("TTS init callback never arrived within 45s", initialized)
            assertTrue("TTS init failed with status=$initStatus", initStatus == TextToSpeech.SUCCESS)

            val faIr = tts.setLanguage(Locale("fa", "IR"))
            val fa = tts.setLanguage(Locale("fa"))
            val engines = tts.engines?.joinToString { it.name } ?: "none"
            val faReady = faIr != TextToSpeech.LANG_MISSING_DATA && faIr != TextToSpeech.LANG_NOT_SUPPORTED
            val faBaseReady = fa != TextToSpeech.LANG_MISSING_DATA && fa != TextToSpeech.LANG_NOT_SUPPORTED
            val line = "TTS init=SUCCESS; fa-IR availability=$faIr (ready=$faReady); " +
                "fa availability=$fa (ready=$faBaseReady); engines=[$engines]"
            Log.i(TAG, line)

            // ثبت فایل گزارش برای پول‌شدن به device-capture (شواهد ممیزی)
            val reportsDir = File(context.filesDir, "reports").apply { mkdirs() }
            File(reportsDir, "tts_availability.txt").writeText(
                line + "\n" +
                    "Note: system-TTS Persian voice quality varies by device; recorded honestly as L-2 limitation.\n" +
                    "device=${android.os.Build.MODEL} sdk=${android.os.Build.VERSION.SDK_INT}\n",
            )

            // گوینده فارسی یا آماده است (faReady) یا صادقانه غیرآماده ثبت می‌شود؛
            // هر دو حالت پذیرفتنی‌اند (کاهش شایسته L-2) و آزمون بر دسترس‌پذیری خود
            // موتور TTS تمرکز دارد که در بالا assert شد.
        } finally {
            tts.shutdown()
        }
    }

    private companion object {
        const val TAG = "UcmasAudio"
    }
}
