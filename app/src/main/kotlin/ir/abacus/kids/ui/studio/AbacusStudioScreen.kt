package ir.abacus.kids.ui.studio

import android.app.ActivityManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import ir.abacus.kids.ui.design.UcmasDimens
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import ir.abacus.kids.R
import ir.abacus.kids.domain.studio.AbacusStudioPlayer
import ir.abacus.kids.domain.studio.AbacusStudioScript
import ir.abacus.kids.ui.design.SoftCard
import ir.abacus.kids.ui.design.UcmasGhostButton
import ir.abacus.kids.ui.design.UcmasGradientButton
import ir.abacus.kids.ui.design.UcmasIcons
import ir.abacus.kids.ui.design.UcmasSwitchRow
import ir.abacus.kids.ui.abacus.InteractiveAbacusComposable
import ir.abacus.kids.ui.theme.LocalUcmasSpec
import kotlinx.coroutines.delay

/** برچسب دکمهٔ نمونه با همان قالب عبارت درس‌ها («۱۲ + ۹»، با فاصله) تا جهت‌نمایی در کل اپ یکسان باشد. */
fun studioPresetLabel(s: Long, o: Long, add: Boolean): String =
    "${AbacusStudioScript.fa(s)} ${if (add) "+" else "−"} ${AbacusStudioScript.fa(o)}"

/** خوانش TalkBack با همان قاعدهٔ روایت فیلم‌ها: «به‌علاوهٔ» / «منهای»، بدون نماد. */
fun studioPresetSpoken(s: Long, o: Long, add: Boolean): String =
    "${AbacusStudioScript.fa(s)} ${if (add) "به‌علاوهٔ" else "منهای"} ${AbacusStudioScript.fa(o)}"

/** دکمهٔ فشردهٔ نمونه: یک‌خطی (بدون شکستن «۳ +» و «۴» در دو سطر روی عرض ۳۲۰–۳۹۳dp)، هدف لمس ۵۲dp. */
@Composable
private fun StudioPresetChip(
    label: String,
    spoken: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spec = LocalUcmasSpec.current
    val shape = RoundedCornerShape(UcmasDimens.radiusMd)
    Box(
        modifier = modifier
            .height(UcmasDimens.buttonHeightMd)
            .clip(shape)
            .background(if (selected) spec.primary else Color.Transparent)
            .border(BorderStroke(1.6.dp, spec.primary.copy(alpha = if (selected) 1f else 0.55f)), shape)
            .selectable(selected = selected, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = spoken },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            maxLines = 1,
            softWrap = false,
            fontSize = 15.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
            color = if (selected) spec.onPrimary else spec.primary,
        )
    }
}

/** نمونه‌های استودیو: همان راهبردهای درس‌های L3 تا L5 (مستقیم، دوست کوچک ۵، دوست بزرگ ۱۰، قرض). */
val StudioPresets: List<Triple<Long, Long, Boolean>> = listOf(
    Triple(3L, 4L, true),
    Triple(8L, 5L, true),
    Triple(12L, 9L, true),
    Triple(7L, 3L, false),
    Triple(11L, 4L, false),
)

/** محدوده‌های نما: بزرگ‌نمایی و چرخش طوری محدودند که چرتکه هرگز از قاب بیرون نزند. */
object StudioView {
    const val ZOOM_MIN = 0.6f
    const val ZOOM_MAX = 1.0f
    const val ZOOM_DEFAULT = 0.85f
    const val TILT_X_MAX = 22f
    const val TILT_Y_MAX = 14f
    const val STEP_MS_NORMAL = 1400L
    const val STEP_MS_REDUCED = 2200L

    fun clampZoom(z: Float) = z.coerceIn(ZOOM_MIN, ZOOM_MAX)
    fun clampTiltX(t: Float) = t.coerceIn(-TILT_X_MAX, TILT_X_MAX)
    fun clampTiltY(t: Float) = t.coerceIn(-TILT_Y_MAX, TILT_Y_MAX)
}

private fun isLowEndDevice(context: Context): Boolean =
    (context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager)?.isLowRamDevice ?: false

/**
 * G55 — استودیوی تعاملی چرتکه (ADR-17). همان چرتکهٔ چوبی تأییدشدهٔ اپ رسم می‌شود (بدون دارایی جدید).
 * نمای «سه‌بعدی» = کج‌کردن و بزرگ‌نمایی همان رندر با graphicsLayer؛ نمای ساده (دوبعدی) برای دستگاه ضعیف
 * یا کاهش حرکت. همهٔ اعداد و وضعیت مهره‌ها از AbacusStudioScript (یعنی AbacusEngine) می‌آیند.
 */
@Composable
fun AbacusStudioScreen(reduceMotion: Boolean, onBack: () -> Unit) {
    val spec = LocalUcmasSpec.current
    val context = LocalContext.current
    var presetIndex by rememberSaveable { mutableIntStateOf(1) }
    val script = remember(presetIndex) {
        val (s, o, add) = StudioPresets[presetIndex]
        AbacusStudioScript.build(s, o, add)
    }
    val player = remember(script) { AbacusStudioPlayer(script) }
    // نسخهٔ قابل مشاهدهٔ وضعیت پخش (player حالت خالص است؛ tick بازترکیب را راه می‌اندازد)
    var tick by remember { mutableIntStateOf(0) }
    fun act(block: AbacusStudioPlayer.() -> Unit) { player.block(); tick++ }

    val lowEnd = remember { isLowEndDevice(context) }
    var simpleView by rememberSaveable { mutableStateOf(reduceMotion || lowEnd) }
    var zoom by rememberSaveable { mutableFloatStateOf(StudioView.ZOOM_DEFAULT) }
    var tiltX by rememberSaveable { mutableFloatStateOf(12f) }
    var tiltY by rememberSaveable { mutableFloatStateOf(0f) }

    // پخش خودکار: فقط وقتی «پخش» فعال است؛ در انتها خودش متوقف می‌شود (بدون انیمیشن بی‌پایان → مصرف باتری کم)
    LaunchedEffect(player, tick) {
        if (player.playing) {
            delay(if (reduceMotion) StudioView.STEP_MS_REDUCED else StudioView.STEP_MS_NORMAL)
            act { next() }
        }
    }

    // خواندن tick تا وضعیت پخش در هر بازترکیب تازه باشد
    val frame = tick.let { player.current }
    val before = player.previous
    val a11y = player.accessibilityDescriptionFa()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag("studio_root"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(stringResource(R.string.studio_title), style = MaterialTheme.typography.headlineMedium, color = spec.textPrimary)
        Text(stringResource(R.string.studio_subtitle), style = MaterialTheme.typography.bodyMedium, color = spec.textSecondary)

        // انتخاب نمونه
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            StudioPresets.forEachIndexed { i, (s, o, add) ->
                StudioPresetChip(
                    label = studioPresetLabel(s, o, add),
                    spoken = studioPresetSpoken(s, o, add),
                    selected = i == presetIndex,
                    onClick = { if (i != presetIndex) { presetIndex = i; tick++ } },
                    modifier = Modifier.weight(1f).testTag("studio_preset_$i"),
                )
            }
        }

        // ناحیهٔ چرتکه: کج‌کردن و بزرگ‌نمایی فقط روی نمایش؛ هیچ محاسبه‌ای این‌جا نیست
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("studio_stage")
                .pointerInput(simpleView) {
                    detectTransformGestures { _, pan, gestureZoom, _ ->
                        zoom = StudioView.clampZoom(zoom * gestureZoom)
                        if (!simpleView) {
                            tiltX = StudioView.clampTiltX(tiltX - pan.y / 6f)
                            tiltY = StudioView.clampTiltY(tiltY + pan.x / 6f)
                        }
                    }
                }
                .semantics {
                    contentDescription = a11y
                    liveRegion = LiveRegionMode.Polite
                },
        ) {
            InteractiveAbacusComposable(
                state = frame.state,
                highlightedRodIndex = frame.changedRod,
                reduceMotion = reduceMotion || simpleView,
                compact = true,
                interactive = false,
                // testTag پس از graphicsLayer: مرزهای معنایی همان مرزهای تبدیل‌شده‌اند (آزمون بیرون‌زدگی)
                modifier = Modifier
                    .graphicsLayer {
                        scaleX = zoom
                        scaleY = zoom
                        rotationX = if (simpleView) 0f else tiltX
                        rotationY = if (simpleView) 0f else tiltY
                        cameraDistance = 16f * density
                    }
                    .testTag("studio_abacus"),
            )
        }

        // قبل و بعد از گام جاری (عددها از موتور)
        SoftCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    stringResource(
                        R.string.studio_step_label,
                        AbacusStudioScript.fa(frame.index.toLong()),
                        AbacusStudioScript.fa(script.lastIndex.toLong()),
                    ),
                    style = MaterialTheme.typography.titleSmall,
                    color = spec.textPrimary,
                    modifier = Modifier.testTag("studio_step"),
                )
                Text(
                    if (before == null) {
                        stringResource(R.string.studio_value_start, AbacusStudioScript.fa(frame.value))
                    } else {
                        stringResource(R.string.studio_before_after, AbacusStudioScript.fa(before.value), AbacusStudioScript.fa(frame.value))
                    },
                    style = MaterialTheme.typography.bodyLarge,
                    color = spec.textPrimary,
                    modifier = Modifier.testTag("studio_value"),
                )
                Text(frame.explanationFa, style = MaterialTheme.typography.bodyMedium, color = spec.textSecondary)
            }
        }

        // کنترل پخش (هدف لمسی ≥ ۴۸dp)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            UcmasGhostButton(text = stringResource(R.string.studio_prev), onClick = { act { pause(); previousStep() } }, modifier = Modifier.weight(1f).testTag("studio_prev"))
            UcmasGradientButton(
                text = stringResource(if (player.playing) R.string.studio_pause else R.string.studio_play),
                onClick = { act { toggle() } },
                modifier = Modifier.weight(1.3f).testTag("studio_play").semantics {
                    stateDescription = if (player.playing) "در حال پخش" else "متوقف"
                },
                fontSizeSp = 15,
                stateDescription = if (player.playing) "در حال پخش" else "متوقف",
            )
            UcmasGhostButton(text = stringResource(R.string.studio_next), onClick = { act { pause(); next() } }, modifier = Modifier.weight(1f).testTag("studio_next"))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            UcmasGhostButton(text = stringResource(R.string.studio_replay), onClick = { act { replay() } }, modifier = Modifier.weight(1f).testTag("studio_replay"))
            UcmasGhostButton(text = stringResource(R.string.studio_reset), onClick = { act { reset() } }, modifier = Modifier.weight(1f).testTag("studio_reset"))
        }

        // نما: بزرگ‌نمایی و چرخش با دکمه هم (برای کودکی که هنوز دو انگشتی کار نمی‌کند)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            UcmasGhostButton(text = stringResource(R.string.studio_zoom_out), onClick = { zoom = StudioView.clampZoom(zoom - 0.1f) }, modifier = Modifier.weight(1f).testTag("studio_zoom_out"))
            UcmasGhostButton(text = stringResource(R.string.studio_zoom_in), onClick = { zoom = StudioView.clampZoom(zoom + 0.1f) }, modifier = Modifier.weight(1f).testTag("studio_zoom_in"))
            if (!simpleView) {
                UcmasGhostButton(
                    text = stringResource(R.string.studio_rotate),
                    onClick = { tiltY = if (tiltY >= StudioView.TILT_Y_MAX) -StudioView.TILT_Y_MAX else StudioView.clampTiltY(tiltY + 7f) },
                    modifier = Modifier.weight(1f).testTag("studio_rotate"),
                )
            }
        }
        UcmasGhostButton(
            text = stringResource(R.string.studio_view_reset),
            onClick = { zoom = StudioView.ZOOM_DEFAULT; tiltX = 12f; tiltY = 0f },
            modifier = Modifier.fillMaxWidth().testTag("studio_view_reset"),
        )
        UcmasSwitchRow(
            icon = UcmasIcons.Abacus,
            title = stringResource(R.string.studio_simple_view),
            subtitle = stringResource(R.string.studio_simple_view_desc),
            checked = simpleView,
            onCheckedChange = { simpleView = it },
            modifier = Modifier.testTag("studio_simple_view"),
        )
        Spacer(modifier = Modifier.height(4.dp))
        UcmasGhostButton(text = stringResource(R.string.studio_back), onClick = onBack, modifier = Modifier.fillMaxWidth().testTag("studio_back"))
    }
}
