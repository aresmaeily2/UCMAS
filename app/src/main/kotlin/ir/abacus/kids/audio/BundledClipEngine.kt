package ir.abacus.kids.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import ir.abacus.kids.domain.audio.SpeechClipKey

/**
 * دستور مالک b4826a3d بند ۴: مسیر اصلی صدا = فایل‌های صوتی واقعی داخل اپ
 * (صدای تأییدشدهٔ «دیلارا» + واژه‌نامهٔ تلفظ مالک، assets/audio/<key>.m4a).
 * Android TTS فقط پشتیبان اختیاری است: برای متنی که فایل ندارد و فقط اگر والد آن را روشن گذاشته باشد.
 */
class BundledClipEngine internal constructor(
    private val hasClip: (String) -> Boolean,
    private val playClip: (String) -> Unit,
    private val stopClip: () -> Unit,
    private val fallbackAllowed: () -> Boolean,
    private val fallbackProvider: () -> SpeechEngine,
) : SpeechEngine {

    constructor(context: Context, fallbackAllowed: () -> Boolean) : this(
        ClipCatalog(context)::has,
        AssetClipPlayer(context)::play,
        { AssetClipPlayer.stopCurrent() },
        fallbackAllowed,
        { AndroidSpeechEngine(context) },
    )

    private var fallback: SpeechEngine? = null
    private var listener: (() -> Unit)? = null

    /** آخرین مسیر پخش؛ برای آزمون و گزارش (CLIP یا TTS یا NONE). */
    @Volatile
    internal var lastRoute: String = "NONE"
        private set

    override val isReady: Boolean get() = true
    override val isUnavailable: Boolean get() = false

    override fun speak(text: String) {
        val key = SpeechClipKey.of(text)
        if (hasClip(key)) {
            lastRoute = "CLIP"
            playClip(key)
            return
        }
        if (!fallbackAllowed()) {
            lastRoute = "NONE"
            return
        }
        stopClip()
        lastRoute = "TTS"
        val engine = fallback ?: fallbackProvider().also {
            fallback = it
            it.setOnAvailabilityResolved(listener)
        }
        engine.speak(text)
    }

    override fun setOnAvailabilityResolved(listener: (() -> Unit)?) {
        this.listener = listener
        fallback?.setOnAvailabilityResolved(listener)
        listener?.invoke()
    }

    override fun shutdown() {
        stopClip()
        fallback?.shutdown()
        fallback = null
    }
}

/** فهرست کلیدهای موجود در assets/audio/index.txt (یک کلید در هر سطر). */
internal class ClipCatalog(context: Context) {
    private val keys: Set<String> by lazy {
        runCatching {
            context.assets.open("audio/index.txt").bufferedReader().readLines()
                .map { it.trim() }.filter { it.isNotEmpty() }.toSet()
        }.getOrDefault(emptySet())
    }

    fun has(key: String): Boolean = key in keys
}

/** پخش یک فایل از assets با MediaPlayer؛ هر پخش تازه، پخش قبلی را قطع می‌کند. */
internal class AssetClipPlayer(private val context: Context) {
    fun play(key: String) {
        stopCurrent()
        runCatching {
            context.assets.openFd("audio/$key.m4a").use { afd ->
                val player = MediaPlayer()
                player.setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build(),
                )
                player.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                player.setOnCompletionListener { done ->
                    done.release()
                    synchronized(lock) { if (current === done) current = null }
                }
                player.setOnPreparedListener { it.start() }
                synchronized(lock) { current = player }
                player.prepareAsync()
            }
        }
    }

    companion object {
        private val lock = Any()
        private var current: MediaPlayer? = null

        fun stopCurrent() {
            val p = synchronized(lock) { current.also { current = null } } ?: return
            runCatching { p.stop() }
            runCatching { p.release() }
        }
    }
}
