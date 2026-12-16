package ir.abacus.kids.ui.video

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import ir.abacus.kids.R
import ir.abacus.kids.media.VideoResolution
import ir.abacus.kids.ui.abacus.toPersianDigits
import ir.abacus.kids.ui.design.UcmasDimens
import ir.abacus.kids.ui.design.UcmasGradientButton
import ir.abacus.kids.ui.design.UcmasIconButton
import ir.abacus.kids.ui.design.UcmasIcons
import ir.abacus.kids.ui.theme.LocalUcmasSpec
import kotlinx.coroutines.delay

/**
 * صفحهٔ ویدئوی آموزشی درس (WS4 — G35/G38).
 *
 * - پخش کاملاً آفلاین از حافظهٔ داخلی اپ یا assets؛ مانیفست تعیین می‌کند کدام فایل.
 * - پیش از پخش SHA-256 بررسی می‌شود ([resolve] همین کار را انجام می‌دهد)؛ فایل آسیب‌دیده پخش نمی‌شود.
 * - زیرنویس فارسی WebVTT پیش‌فرض روشن است و با دکمهٔ ۴۸dp خاموش/روشن می‌شود.
 * - اگر درس ویدئو نداشته باشد، حالت صادقانهٔ «ویدئوی این درس به‌زودی» نمایش داده می‌شود؛
 *   هیچ ویدئوی جانشین/ساختگی پخش نمی‌شود.
 * - چیدمان صفحه RTL است؛ نوار زمان و دکمه‌های انتقال (عقب/پخش/جلو) طبق رهنمود Material
 *   برای کنترل‌های رسانه عمداً LTR می‌مانند (جهت زمان)، با CD فارسی و هدف لمس ≥۴۸dp.
 */
@Composable
fun LessonVideoScreen(
    lessonId: String,
    lessonTitleFa: String,
    resolve: suspend (String) -> VideoResolution,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    emptyStateIllustration: @Composable () -> Unit = {},
) {
    val spec = LocalUcmasSpec.current
    var resolution by remember(lessonId) { mutableStateOf<VideoResolution?>(null) }
    LaunchedEffect(lessonId) {
        resolution = runCatching { resolve(lessonId) }
            .getOrElse { VideoResolution.ManifestInvalid(it.message ?: "") }
    }
    BackHandler { onClose() }

    Surface(
        color = spec.bgTop,
        modifier = modifier.fillMaxSize(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = stringResource(R.string.lesson_video_title, lessonTitleFa),
                    style = MaterialTheme.typography.titleMedium,
                    color = spec.textPrimary,
                    maxLines = 2,
                    modifier = Modifier.weight(1f),
                )
                UcmasIconButton(
                    icon = UcmasIcons.Close,
                    contentDescription = stringResource(R.string.lesson_video_close_cd),
                    onClick = onClose,
                    tint = spec.textSecondary,
                )
            }
            Spacer(modifier = Modifier.height(10.dp))

            when (val r = resolution) {
                null -> CenteredMessage(text = stringResource(R.string.lesson_video_loading))
                VideoResolution.NoVideo -> NoVideoState(onClose = onClose, illustration = emptyStateIllustration)
                is VideoResolution.ManifestInvalid -> ErrorState(
                    detail = stringResource(R.string.lesson_video_error_manifest),
                    onClose = onClose,
                )
                is VideoResolution.FileMissing -> ErrorState(
                    detail = stringResource(R.string.lesson_video_error_missing),
                    onClose = onClose,
                )
                is VideoResolution.ChecksumMismatch -> ErrorState(
                    detail = stringResource(R.string.lesson_video_error_corrupt),
                    onClose = onClose,
                )
                is VideoResolution.Ready -> LessonVideoPlayer(ready = r, lessonTitleFa = lessonTitleFa)
            }
        }
    }
}

@Composable
private fun CenteredMessage(text: String) {
    val spec = LocalUcmasSpec.current
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(text = text, style = MaterialTheme.typography.bodyLarge, color = spec.textSecondary)
    }
}

/** حالت صادقانهٔ «ویدئوی این درس به‌زودی» — بدون هیچ ویدئوی جانشین. */
@Composable
private fun NoVideoState(onClose: () -> Unit, illustration: @Composable () -> Unit) {
    val spec = LocalUcmasSpec.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        illustration()
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = stringResource(R.string.lesson_video_coming_soon),
            style = MaterialTheme.typography.headlineSmall,
            color = spec.textPrimary,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.lesson_video_coming_soon_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = spec.textSecondary,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(18.dp))
        UcmasGradientButton(
            text = stringResource(R.string.lesson_video_back_to_lesson),
            onClick = onClose,
            fontSizeSp = 17,
        )
    }
}

@Composable
private fun ErrorState(detail: String, onClose: () -> Unit) {
    val spec = LocalUcmasSpec.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = stringResource(R.string.lesson_video_error_title),
            style = MaterialTheme.typography.titleLarge,
            color = spec.error,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = detail,
            style = MaterialTheme.typography.bodyMedium,
            color = spec.textSecondary,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(18.dp))
        UcmasGradientButton(
            text = stringResource(R.string.lesson_video_back_to_lesson),
            onClick = onClose,
            fontSizeSp = 17,
        )
    }
}

@Composable
private fun LessonVideoPlayer(ready: VideoResolution.Ready, lessonTitleFa: String) {
    val spec = LocalUcmasSpec.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val player = remember(ready.entry.lessonId, ready.entry.version) {
        ExoPlayer.Builder(context).build().also { LessonPlayerRegistry.onCreated(it) }
    }
    // G38 (۲۰۲۶-۱۲-۱۵): موقعیت پخش در چرخش صفحه/بازسازی اکتیویتی حفظ می‌شود؛ پس از بازگشت
    // پخش خودکار شروع نمی‌شود (کودک خودش «پخش» را می‌زند). سرعت پخش تصمیم مالک است (D8) و تغییر نکرده.
    var savedPositionMs by rememberSaveable(ready.entry.lessonId) { mutableLongStateOf(0L) }
    var isPlaying by remember { mutableStateOf(false) }
    var positionMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(ready.entry.durationMs) }
    var subtitlesOn by remember { mutableStateOf(true) }
    var playbackError by remember { mutableStateOf(false) }
    var scrubFraction by remember { mutableFloatStateOf(-1f) }

    DisposableEffect(player) {
        val item = lessonMediaItem(ready)
        player.applyLessonTrackPreferences(ready.entry.subtitleLanguage)
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                val d = player.duration
                if (d != C.TIME_UNSET && d > 0) durationMs = d
            }

            override fun onPlayerError(error: PlaybackException) {
                android.util.Log.w("UcmasMedia", "playback error", error)
                playbackError = true
            }
        }
        player.addListener(listener)
        player.setMediaItem(item, savedPositionMs)
        player.prepare()
        onDispose {
            savedPositionMs = player.currentPosition.coerceAtLeast(0L)
            player.removeListener(listener)
            LessonPlayerRegistry.onReleased(player)
            player.release()
        }
    }

    // چرخهٔ عمر: با رفتن اپ به پس‌زمینه پخش متوقف می‌شود (کودک بی‌اطلاع صدا نمی‌شنود)
    DisposableEffect(lifecycleOwner, player) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) player.pause()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(player) {
        while (true) {
            positionMs = player.currentPosition.coerceAtLeast(0L)
            savedPositionMs = positionMs
            delay(400)
        }
    }

    val surfaceCd = stringResource(R.string.lesson_video_surface_cd, lessonTitleFa)
    Column(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .background(Color.Black, RoundedCornerShape(UcmasDimens.radiusMd))
                .semantics { contentDescription = surfaceCd },
        ) {
            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        useController = false
                        this.player = player
                    }
                },
                update = { view -> view.player = player },
                modifier = Modifier.fillMaxSize(),
            )
        }
        if (playbackError) {
            Text(
                text = stringResource(R.string.lesson_video_playback_error),
                color = spec.error,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
        Spacer(modifier = Modifier.height(12.dp))

        val total = durationMs.coerceAtLeast(1L)
        val fraction = if (scrubFraction >= 0f) scrubFraction else (positionMs.toFloat() / total).coerceIn(0f, 1f)
        val positionCd = stringResource(
            R.string.lesson_video_position_cd,
            formatTimeFa(positionMs),
            formatTimeFa(durationMs),
        )
        // کنترل‌های انتقال رسانه: جهت زمان LTR (رهنمود Material برای پخش‌کننده‌ها)
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Slider(
                    value = fraction,
                    onValueChange = { scrubFraction = it },
                    onValueChangeFinished = {
                        if (scrubFraction >= 0f) player.seekTo((scrubFraction * total).toLong())
                        scrubFraction = -1f
                    },
                    colors = SliderDefaults.colors(
                        thumbColor = spec.primary,
                        activeTrackColor = spec.primary,
                        inactiveTrackColor = spec.primarySoft,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .sizeIn(minHeight = UcmasDimens.touchTargetMin)
                        .semantics { stateDescription = positionCd },
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(formatTimeFa(positionMs), style = MaterialTheme.typography.labelMedium, color = spec.textSecondary)
                    Text(formatTimeFa(durationMs), style = MaterialTheme.typography.labelMedium, color = spec.textSecondary)
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    MediaControlButton(
                        icon = VideoIcons.Rewind,
                        contentDescription = stringResource(R.string.lesson_video_rewind_cd),
                        onClick = { player.seekTo((player.currentPosition - SEEK_STEP_MS).coerceAtLeast(0L)) },
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    MediaControlButton(
                        icon = if (isPlaying) VideoIcons.Pause else VideoIcons.Play,
                        contentDescription = stringResource(
                            if (isPlaying) R.string.lesson_video_pause_cd else R.string.lesson_video_play_cd,
                        ),
                        onClick = {
                            if (player.isPlaying) {
                                player.pause()
                            } else {
                                if (player.playbackState == Player.STATE_ENDED) player.seekTo(0L)
                                player.play()
                            }
                        },
                        large = true,
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    MediaControlButton(
                        icon = VideoIcons.Forward,
                        contentDescription = stringResource(R.string.lesson_video_forward_cd),
                        onClick = {
                            val d = player.duration
                            val target = player.currentPosition + SEEK_STEP_MS
                            player.seekTo(if (d != C.TIME_UNSET && d > 0) target.coerceAtMost(d) else target)
                        },
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    MediaControlButton(
                        icon = VideoIcons.Subtitles,
                        contentDescription = stringResource(
                            if (subtitlesOn) R.string.lesson_video_subtitles_on_cd else R.string.lesson_video_subtitles_off_cd,
                        ),
                        selected = subtitlesOn,
                        onClick = {
                            subtitlesOn = !subtitlesOn
                            player.trackSelectionParameters = player.trackSelectionParameters
                                .buildUpon()
                                .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, !subtitlesOn)
                                .build()
                        },
                    )
                }
            }
        }
    }
}

/** دکمهٔ کنترل رسانه با هدف لمس ≥۴۸dp (اصلی ۶۴dp) و CD فارسی. */
@Composable
private fun MediaControlButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    large: Boolean = false,
    selected: Boolean = false,
) {
    val spec = LocalUcmasSpec.current
    val size = if (large) 64.dp else UcmasDimens.touchTargetMin
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(size)
            .background(
                when {
                    large -> spec.primary
                    selected -> spec.primarySoft
                    else -> Color.Transparent
                },
                RoundedCornerShape(50),
            )
            .clickable(onClick = onClick)
            .semantics {
                this.contentDescription = contentDescription
                role = Role.Button
            },
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (large) spec.onPrimary else spec.textPrimary,
            modifier = Modifier.size(if (large) 34.dp else 26.dp),
        )
    }
}

private const val SEEK_STEP_MS = 10_000L

/** «دقیقه:ثانیه» با ارقام فارسی (جهت ارقام LTR است). */
internal fun formatTimeFa(ms: Long): String {
    val totalSec = (ms.coerceAtLeast(0L) / 1000L)
    val m = totalSec / 60
    val s = totalSec % 60
    return "$m:${s.toString().padStart(2, '0')}".toPersianDigits()
}

/** آیکون‌های کنترل پخش (هم‌خانوادهٔ UcmasIcons؛ شبکهٔ ۲۴). */
internal object VideoIcons {
    private fun icon(name: String, block: ImageVector.Builder.() -> Unit): ImageVector =
        ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply(block).build()

    val Play: ImageVector = icon("VideoPlay") {
        path(fill = SolidColor(Color.Black)) {
            moveTo(8f, 5f)
            lineTo(19f, 12f)
            lineTo(8f, 19f)
            close()
        }
    }

    val Pause: ImageVector = icon("VideoPause") {
        path(fill = SolidColor(Color.Black)) {
            moveTo(6.5f, 5f)
            lineTo(10f, 5f)
            lineTo(10f, 19f)
            lineTo(6.5f, 19f)
            close()
            moveTo(14f, 5f)
            lineTo(17.5f, 5f)
            lineTo(17.5f, 19f)
            lineTo(14f, 19f)
            close()
        }
    }

    val Rewind: ImageVector = icon("VideoRewind") {
        path(fill = SolidColor(Color.Black)) {
            moveTo(11f, 6f)
            lineTo(11f, 18f)
            lineTo(3f, 12f)
            close()
            moveTo(20f, 6f)
            lineTo(20f, 18f)
            lineTo(12f, 12f)
            close()
        }
    }

    val Forward: ImageVector = icon("VideoForward") {
        path(fill = SolidColor(Color.Black)) {
            moveTo(4f, 6f)
            lineTo(12f, 12f)
            lineTo(4f, 18f)
            close()
            moveTo(13f, 6f)
            lineTo(21f, 12f)
            lineTo(13f, 18f)
            close()
        }
    }

    val Subtitles: ImageVector = icon("VideoSubtitles") {
        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.9f,
        ) {
            moveTo(4f, 6f)
            lineTo(20f, 6f)
            lineTo(20f, 18f)
            lineTo(4f, 18f)
            close()
        }
        path(fill = SolidColor(Color.Black)) {
            moveTo(6.5f, 13f)
            lineTo(11.5f, 13f)
            lineTo(11.5f, 14.8f)
            lineTo(6.5f, 14.8f)
            close()
            moveTo(13f, 13f)
            lineTo(17.5f, 13f)
            lineTo(17.5f, 14.8f)
            lineTo(13f, 14.8f)
            close()
        }
    }
}

/**
 * MediaItem پخش درس: ویدئوی راستی‌آزمایی‌شده + زیرنویس فارسی WebVTT (پیش‌فرض روشن).
 * جدا شده تا آزمون دستگاه (Ws4FeatureInstrumentedTest.t06) دقیقاً همین پیکربندی را پخش کند.
 */
internal fun lessonMediaItem(ready: VideoResolution.Ready): MediaItem {
    val subtitle = MediaItem.SubtitleConfiguration.Builder(ready.subtitleUri)
        .setMimeType(MimeTypes.TEXT_VTT)
        .setLanguage(ready.entry.subtitleLanguage)
        .setSelectionFlags(C.SELECTION_FLAG_DEFAULT)
        .build()
    return MediaItem.Builder()
        .setUri(ready.videoUri)
        .setMediaId(ready.entry.lessonId)
        .setSubtitleConfigurations(listOf(subtitle))
        .build()
}

/** ترجیح زبان زیرنویس و روشن‌بودن مسیر متن (همان تنظیم صفحهٔ ویدئو). */
internal fun Player.applyLessonTrackPreferences(subtitleLanguage: String) {
    trackSelectionParameters = trackSelectionParameters
        .buildUpon()
        .setPreferredTextLanguage(subtitleLanguage)
        .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
        .build()
}

/**
 * G38 (۲۰۲۶-۱۲-۱۵): شمارندهٔ پخش‌کننده‌های زنده برای جلوگیری از پخش هم‌زمان و آزمون چرخهٔ عمر.
 * فقط شمارش و ارجاع ضعیف؛ هیچ دادهٔ کودک نگه داشته نمی‌شود.
 */
internal object LessonPlayerRegistry {
    private val live = java.util.concurrent.atomic.AtomicInteger(0)
    private val maxSeen = java.util.concurrent.atomic.AtomicInteger(0)
    @Volatile private var currentRef: java.lang.ref.WeakReference<Player>? = null

    fun onCreated(p: Player) {
        val n = live.incrementAndGet()
        maxSeen.accumulateAndGet(n) { a, b -> maxOf(a, b) }
        currentRef = java.lang.ref.WeakReference(p)
    }

    fun onReleased(p: Player) {
        live.decrementAndGet()
        if (currentRef?.get() === p) currentRef = null
    }

    val liveCount: Int get() = live.get()
    val maxConcurrent: Int get() = maxSeen.get()
    val current: Player? get() = currentRef?.get()

    @androidx.annotation.VisibleForTesting
    fun resetForTest() { maxSeen.set(live.get()) }
}
