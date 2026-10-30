package ir.abacus.kids

import android.content.Context
import android.speech.tts.TextToSpeech
import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.util.Locale
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/**
 * فاز ۷ — اندازه‌گیری صادقانه دسترس‌پذیری گوینده سیستم (FR-13) روی محیط اجرا.
 *
 * این آزمون «سنجش» است نه «گیت کیفیت»: نتیجه هرچه باشد (init موفق، init ناموفق،
 * بی‌پاسخ گوینده) صادقانه در فایل گزارش (files/reports/tts_availability.txt) و
 * logcat ثبت می‌شود و به device-capture پول می‌شود. خود اپ کاهش شایسته دارد
 * (گوینده غیرآماده → بدون صدا، بدون کرش) و این آزمون فقط همان واقعیت محیط را
 * مستند می‌کند. منشأ شکست init می‌تواند پشتیبانی صوتی محدود شبیه‌ساز CI باشد؛
 * سنجش قاطع روی دستگاه فیزیکی به‌عنوان L-8 باقی است.
 *
 * اجرای این کلاس در CI «بعد از» آزمون‌های مسیر اصلی انجام می‌شود (جداسازی
 * دوفراخوانی در android-ci.yml) تا هیچ تعامل آزمایشیِ گوینده با شواهد مسیر اصلی
 * تداخل نکند (درس run #86).
 */
@RunWith(AndroidJUnit4::class)
class AudioAvailabilityInstrumentedTest {

    @Test
    fun ttsAvailabilityIsMeasuredAndRecordedHonestly() {
        val context: Context = InstrumentationRegistry.getInstrumentation().targetContext
        val latch = CountDownLatch(1)
        var initStatus = Int.MIN_VALUE
        var tts: TextToSpeech? = null
        var constructorException: String? = null

        try {
            tts = TextToSpeech(context, TextToSpeech.OnInitListener { status ->
                initStatus = status
                latch.countDown()
            })
        } catch (t: Throwable) {
            constructorException = t.javaClass.simpleName + ": " + (t.message ?: "")
        }

        val outcome: String = if (constructorException != null) {
            "TTS constructor threw: $constructorException"
        } else {
            val arrived = latch.await(45, TimeUnit.SECONDS)
            when {
                !arrived -> "TTS init callback did NOT arrive within 45s (limited audio backend on this emulator image?)"
                initStatus != TextToSpeech.SUCCESS -> "TTS init callback arrived with status=$initStatus (not SUCCESS)"
                else -> {
                    val engine = tts!!
                    val faIr = engine.setLanguage(Locale("fa", "IR"))
                    val fa = engine.setLanguage(Locale("fa"))
                    "TTS init=SUCCESS; fa-IR availability=$faIr; fa availability=$fa"
                }
            }
        }

        val engines = try { tts?.engines?.joinToString { it.name } ?: "none" } catch (t: Throwable) { "unavailable" }
        val line = "tts_availability_probe: $outcome; engines=[$engines]; " +
            "device=${android.os.Build.MODEL} sdk=${android.os.Build.VERSION.SDK_INT}"
        Log.i("UcmasAudio", line)

        // ثبت فایل گزارش برای پول‌شدن به device-capture (شواهد ممیزی)
        val reportsDir = File(context.filesDir, "reports").apply { mkdirs() }
        File(reportsDir, "tts_availability.txt").writeText(
            line + "\n" +
                "Note: probe is informational (runs last, cannot fail the build); " +
                "system-TTS Persian voice quality varies by device — recorded as L-2 limitation.\n",
        )

        tts?.shutdown()
    }
}
