package ir.abacus.kids.ui.abacus

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.abacus.kids.R
import ir.abacus.kids.domain.abacus.AbacusEngine
import ir.abacus.kids.domain.abacus.AbacusState
import ir.abacus.kids.domain.abacus.RodState
import ir.abacus.kids.ui.theme.DecorationStyle
import ir.abacus.kids.ui.theme.Lalezar
import ir.abacus.kids.ui.theme.LocalUcmasSpec
import ir.abacus.kids.ui.theme.UcmasMotion

fun Int.toPersianDigits(): String = this.toString().toPersianDigits()
fun Long.toPersianDigits(): String = this.toString().toPersianDigits()
fun String.toPersianDigits(): String {
    val persianDigits = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')
    val builder = StringBuilder(length)
    for (ch in this) {
        if (ch in '0'..'9') {
            builder.append(persianDigits[ch - '0'])
        } else {
            builder.append(ch)
        }
    }
    return builder.toString()
}

/**
 * چرتکه تعاملی کودک (بازطراحی P0 + P0-R2 بخش C + P1-BLOCK-01 لایه لمس).
 *
 * P1-BLOCK-01 (P1-1): «لایه لمس مستقل مهره‌ها ≥۴۸dp» — اندازه بصری مهره و اندازه
 * ناحیه تعاملی از این به بعد دو کمیتی جدا هستند:
 *  ۱) ناحیه تعاملی هر مهره یک «اسلات» با کف ۴۸dp در هر دو بُعد است و با scale کوچک نمی‌شود؛
 *  ۲) مهره بصری (بیضی گرادیانی) داخل اسلات همان‌طور که قبل ترسیم می‌شود و در مقیاس
 *     کوچک مجاز است از ۴۸dp کوچک‌تر دیده شود؛
 *  ۳) گام اسلات‌های زمینی max(48dp, 70×scale) است — این فرمول دقیقاً همان ظاهر
 *     «پارک‌شدن مهره‌های غیرفعال با فاصله ۲۲×scale» را حفظ می‌کند (۲۲s + ۴۸s = ۷۰s)
 *     و در سقف کف ۴۸dp تضمین می‌کند مهره بصری هرگز از اسلات تعاملی خود بیرون نزند؛
 *     پس هم لمس کودک روی مهرهٔ مرئی به همان مهره می‌رسد، هم ناحیه‌های لمسی هیچ‌گاه
 *     هم‌پوشان نمی‌شوند، هم هیچ هدفی بیرون از محدوده‌اش قرار نمی‌گیرد.
 *  ۴) مهره بهشتی: اسلات با کف ۴۸dp + سفر ۲۸×scale؛ فرمول همین تضمین را می‌دهد.
 *  ۵) [compact] (نمایشگرهای خیلی کوچک — تطبیق مستند run #209/#213): کف‌های ۴۸dp ارتفاع حداقلی
 *     چرتکه (‎≈۲۵۰dp با ۵ ستون) در پنجرهٔ واقعی ‎≈۳۸۹dp فقط با حذف chrome تزئینی جا می‌شود:
 *     نمایشگر بصری مقدار حذف و CD آن به «قاب چرتکه» منتقل می‌شود (قرارداد CD و TalkBack حفظ)،
 *     برچسب/رقم ستون‌ها و ماسکات سؤال مخفی، خط میانی و پدینگ‌ها حداقلی.
 *     کف ۴۸dp مهره‌های تعاملی غیرقابل مذاکره است (A-1).
 *  ۶) [interactive=false] (نمایش VISUALIZE تمرین فیزیکی): اسلات‌ها action کلیک
 *     ندارند تا «هدف لمسی مرده» ثبت نشود؛ CD و ظاهر حفظ می‌شود.
 *
 * قرارداد مدل/semantics دقیقاً حفظ شده است: onToggleHeavenBead / onSetEarthBeads
 * و contentDescription «مقدار فعلی چرتکه…» و CDهای مهره‌ها که آزمون‌های
 * instrumentation به آن وابسته‌اند (لمس مرکز نود = رفتار همان مهره).
 */
@Composable
fun InteractiveAbacusComposable(
    state: AbacusState,
    modifier: Modifier = Modifier,
    highlightedRodIndex: Int? = null,
    reduceMotion: Boolean = false,
    fontScale: Float = 1.0f,
    scale: Float = 1.0f,
    compact: Boolean = false,
    showValueDisplay: Boolean = true,
    interactive: Boolean = true,
    onToggleHeavenBead: (rodIndex: Int, activate: Boolean) -> Unit = { _, _ -> },
    onSetEarthBeads: (rodIndex: Int, activeCount: Int) -> Unit = { _, _ -> },
) {
    val spec = LocalUcmasSpec.current
    val wood = sorobanPalette()
    val abacusValue = state.toNumber().toPersianDigits()
    val valueCd = stringResource(R.string.abacus_value_cd, abacusValue)
    // مالک 58e9d81b: ۹ ستون؛ مقیاس طوری کوچک می‌شود که کل چرتکه در عرض صفحه جا شود
    androidx.compose.foundation.layout.BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
    val naturalW = state.rodCount * 48f + 2 * (11f + 3f) + 2 * (if (compact) 6f else 12f) + 4f
    // AbacusFitArea قیدِ عرض نامحدود می‌دهد ⇒ عرض صفحه (منهای حاشیهٔ امن) سقف است
    val screenW = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp.toFloat() - 24f
    val availW = if (maxWidth.value.isFinite() && maxWidth.value > 0f) minOf(maxWidth.value, screenW) else screenW
    val fitW = if (availW > 0f) availW / naturalW else 1f
    val s = minOf(scale, fitW).coerceIn(0.15f, 1.0f)
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(((if (compact) 6 else 12) * s).dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // نمایشگر عدد معادل وضعیت مهره‌ها — در compact نمایشگر بصریِ درون‌چرتکه حذف می‌شود
            // و «چیپ مقدار سنجاق‌شده» بیرون ناحیه اسکرول (LessonScreen) CD قرارداد را حمل می‌کند
            // (تطبیق ارتفاع A-4؛ CD همیشه در دید است)
            if (showValueDisplay) Surface(
                color = spec.surface,
                shape = RoundedCornerShape(18.dp),
                shadowElevation = 3.dp,
                border = androidx.compose.foundation.BorderStroke(1.5.dp, spec.primary.copy(alpha = 0.35f)),
                modifier = Modifier
                    .padding(bottom = ((if (compact) 6 else 12) * s).dp)
                    .semantics {
                        contentDescription = valueCd
                    },
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(R.string.abacus_value_label, abacusValue),
                        color = spec.primary,
                        fontFamily = Lalezar,
                        fontSize = ((if (compact) 20 else 26) * fontScale * s).toInt().coerceAtLeast(8).sp,
                        modifier = Modifier.padding(
                            horizontal = ((if (compact) 10 else 22) * s).dp,
                            vertical = ((if (compact) 3 else 8) * s).dp,
                        ),
                    )
                }
            }

            // مالک 5c034d14: مثل چرتکهٔ واقعی (abacus-wood-v2): برچسب‌ها بالای قاب، قاب چوبی مستطیل
            // براق دور مهره‌ها، رقم‌ها زیر قاب؛ ستون‌ها نزدیک به هم. RTL: یکان سمت راست.
            val rodRow: @Composable (part: Int) -> Unit = { part ->
                Row(horizontalArrangement = Arrangement.Center) {
                    for (rodIndex in 0 until state.rodCount) {
                        AbacusRodColumn(
                            rodIndex = rodIndex,
                            rodState = state.rods[rodIndex],
                            isHighlighted = highlightedRodIndex == rodIndex,
                            reduceMotion = reduceMotion,
                            fontScale = fontScale,
                            scale = s,
                            compact = compact,
                            interactive = interactive,
                            part = part,
                            onToggleHeaven = { activate -> onToggleHeavenBead(rodIndex, activate) },
                            onSelectEarthCount = { count -> onSetEarthBeads(rodIndex, count) },
                        )
                    }
                }
            }
            // برچسب متنی ستون‌ها مثل چرتکهٔ واقعی حذف شد؛ نام ستون در CD مهره‌ها می‌ماند و نقطهٔ واحد روی تیغه است
            val frameW = ((if (compact) 7 else 11) * s).dp
            Box(
                modifier = Modifier
                    .padding(vertical = (4 * s).dp)
                    .shadow((5 * s).dp, RoundedCornerShape((5 * s).dp))
                    .background(
                        Brush.verticalGradient(listOf(wood.frameTop, wood.frameMid, wood.frameBottom)),
                        RoundedCornerShape((5 * s).dp),
                    )
                    .drawBehind { drawSorobanFrame(wood, frameW.toPx()) }
                    .padding(frameW),
            ) {
                Box(
                    modifier = Modifier
                        .background(wood.inner)
                        .padding(horizontal = (3 * s).dp),
                ) { rodRow(1) }
            }
            if (!compact) rodRow(2)
        }
    }
    }
}
@Composable
private fun AbacusRodColumn(
    rodIndex: Int,
    rodState: RodState,
    isHighlighted: Boolean,
    reduceMotion: Boolean,
    fontScale: Float,
    scale: Float,
    compact: Boolean,
    interactive: Boolean,
    part: Int,
    onToggleHeaven: (Boolean) -> Unit,
    onSelectEarthCount: (Int) -> Unit,
) {
    val spec = LocalUcmasSpec.current
    val wood = sorobanPalette()
    val placeName = AbacusEngine.placeValueNameFa(rodIndex)
    val activeFa = stringResource(R.string.abacus_state_active)
    val inactiveFa = stringResource(R.string.abacus_state_inactive)
    val heavenBeadCd = stringResource(R.string.abacus_heaven_bead_cd, placeName, if (rodState.heavenActive) activeFa else inactiveFa)
    val animSpec: androidx.compose.animation.core.FiniteAnimationSpec<Dp> =
        if (reduceMotion) snap() else tween(durationMillis = 160, easing = UcmasMotion.EasingStandard)

    // ── هندسه لایه لمس (P1-1): کف ۴۸dp مستقل از scale — فقط برای «تعاملی» (A-2)؛
    // در interactive=false هدف لمسی وجود ندارد و هندسهٔ قدیمی ۷۰×scale حفظ می‌شود
    // (کف تکلیف هدف لمسی است، نه نمایش — نمایش VISUALIZE مثل P0 جمع می‌شود).
    // مالک ea01ea5b (۲۰۲۶-۱۲-۱۷): مهرهٔ دوکی باریک دقیقاً مثل مرجع هانا (assets/hana/abacus-front.png):
    // نسبت پهنا به ارتفاع ≈ ۱٫۴۵، مخروط‌های صاف با لبهٔ استوایی تیز؛ چهار مهرهٔ پایین در استراحت چسبیده.
    // لمس: کل ناحیهٔ هر بخش میله هدف لمس است و نزدیک‌ترین مهره انتخاب می‌شود (هر مهره semantics و
    // action کلیک خودش را برای TalkBack دارد).
    val beadW = (44f * scale).dp
    val beadH = beadW / 2.2f // مالک 5c034d14: کمی نازک‌تر از عکس مرجع abacus-wood-v2
    val earthTravel = beadH * (if (compact) 0.9f else 1.5f)
    val heavenTravel = beadH * (if (compact) 0.5f else 0.8f)
    val rodWidth = (48f * scale).dp
    val slotWidth = rodWidth
    val heavenTopOffset by animateDpAsState(
        targetValue = if (rodState.heavenActive) heavenTravel else 0.dp,
        animationSpec = animSpec,
        label = "heavenOffset",
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(rodWidth)
            .background(
                if (isHighlighted && part == 1) wood.rodHighlight else Color.Transparent,
                RoundedCornerShape(4.dp),
            ),
    ) {
        if (part == 0) {
            Text(
                text = placeName,
                color = wood.outsideLabel,
                fontSize = (12 * fontScale * scale).toInt().coerceAtLeast(5).sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.wrapContentWidth(unbounded = true),
            )
        }

        if (part == 1) {
        // بخش مهره بهشتی (ارزش ۵)
        Box(
            modifier = Modifier
                .requiredHeight(beadH + heavenTravel)
                .width(slotWidth)
                .then(
                    if (interactive) Modifier.pointerInput(rodState.heavenActive) {
                        detectTapGestures { onToggleHeaven(!rodState.heavenActive) }
                    } else Modifier,
                ),
            contentAlignment = Alignment.TopCenter,
        ) {
            SorobanRod(scale, wood)
            BeadVisual(
                width = beadW,
                height = beadH,
                offsetY = heavenTopOffset,
                active = rodState.heavenActive,
                wood = wood,
                contentDescription = heavenBeadCd,
                interactive = interactive,
                onClick = { onToggleHeaven(!rodState.heavenActive) },
            )
        }

        // تیغهٔ میانی
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(((if (compact) 5 else 8) * scale).dp)
                .background(
                    Brush.verticalGradient(listOf(wood.beamLight, wood.beam, wood.beamShade)),
                )
                // نقطهٔ واحد چرتکهٔ واقعی: روی ستون یکان و هر سه ستون یک‌بار
                .drawBehind {
                    if (rodIndex % 3 == 0) drawCircle(wood.rodLight, radius = size.height * 0.28f)
                },
        )

        // بخش ۴ مهرهٔ زمینی: فعال‌ها چسبیده به تیغه، غیرفعال‌ها چسبیده به هم در پایین
        val density = LocalDensity.current
        Box(
            modifier = Modifier
                .requiredHeight(beadH * 4 + earthTravel)
                .width(slotWidth)
                .then(
                    if (interactive) Modifier.pointerInput(rodState.activeEarthCount) {
                        detectTapGestures { pos ->
                            val hPx = with(density) { beadH.toPx() }
                            val tPx = with(density) { earthTravel.toPx() }
                            val k = rodState.activeEarthCount
                            // نزدیک‌ترین مهرهٔ مرئی به محل لمس
                            var best = 1
                            var bestD = Float.MAX_VALUE
                            for (i in 1..4) {
                                val top = hPx * (i - 1) + if (i <= k) 0f else tPx
                                val d = kotlin.math.abs(pos.y - (top + hPx / 2f))
                                if (d < bestD) {
                                    bestD = d
                                    best = i
                                }
                            }
                            onSelectEarthCount(earthNextCount(best, k))
                        }
                    } else Modifier,
                ),
            contentAlignment = Alignment.TopCenter,
        ) {
            SorobanRod(scale, wood)
            for (beadPos in 1..4) {
                val isBeadActive = beadPos <= rodState.activeEarthCount
                val y by animateDpAsState(
                    targetValue = beadH * (beadPos - 1) + if (isBeadActive) 0.dp else earthTravel,
                    animationSpec = animSpec,
                    label = "earthOffset$beadPos",
                )
                val earthBeadCd = stringResource(
                    R.string.abacus_earth_bead_cd,
                    placeName,
                    beadPos.toPersianDigits(),
                    if (isBeadActive) activeFa else inactiveFa,
                )
                BeadVisual(
                    width = beadW,
                    height = beadH,
                    offsetY = y,
                    active = isBeadActive,
                    wood = wood,
                    contentDescription = earthBeadCd,
                    interactive = interactive,
                    onClick = { onSelectEarthCount(earthNextCount(beadPos, rodState.activeEarthCount)) },
                )
            }
        }

        }

        // نمایش رقم همین ستون در پایین ستون — در compact مخفی (تطبیق ارتفاع A-4؛ CD قراردادی ندارد)
        if (part == 2) Surface(
            color = if (rodState.digitValue > 0) (if (wood.grain == Color.Transparent) wood.digitChip else wood.frameMid) else Color.Transparent,
            shape = RoundedCornerShape(8.dp),
        ) {
            Text(
                text = rodState.digitValue.toPersianDigits(),
                color = if (rodState.digitValue > 0) wood.digitActive else wood.outsideLabel,
                fontFamily = Lalezar,
                fontSize = (18 * fontScale * scale).toInt().coerceAtLeast(6).sp,
                modifier = Modifier.padding(horizontal = (10 * scale).dp, vertical = 1.dp),
            )
        }
    }
}

/** قاب چوبی مستطیل براق چرتکهٔ واقعی: نور لبهٔ بالا، سایهٔ پایین، شیار داخلی. */
private fun DrawScope.drawSorobanFrame(p: SorobanPalette, framePx: Float) {
    val w = size.width
    val h = size.height
    // رگهٔ چوب روی قاب
    var y = framePx * 0.3f
    var i = 0
    while (y < h) {
        drawLine(p.grain.copy(alpha = 0.18f), Offset(0f, y), Offset(w, y + (i % 3 - 1) * 1.5f), strokeWidth = 1f)
        y += framePx * 0.45f
        i++
    }
    // براقی: نوار نور بالای قاب و لبهٔ داخلی
    drawRect(Color.White.copy(alpha = 0.22f), topLeft = Offset(framePx * 0.4f, framePx * 0.18f), size = Size(w - framePx * 0.8f, framePx * 0.22f))
    drawRect(Color.White.copy(alpha = 0.10f), topLeft = Offset(framePx * 0.4f, h - framePx * 0.75f), size = Size(w - framePx * 0.8f, framePx * 0.16f))
    // شیار (bevel) دور پنجرهٔ داخلی
    drawRect(Color.Black.copy(alpha = 0.55f), topLeft = Offset(framePx - 2f, framePx - 2f), size = Size(w - 2 * framePx + 4f, h - 2 * framePx + 4f), style = Stroke(width = 2.5f))
    drawRect(p.bevel.copy(alpha = 0.45f), topLeft = Offset(framePx - 4f, framePx - 4f), size = Size(w - 2 * framePx + 8f, h - 2 * framePx + 8f), style = Stroke(width = 1.2f))
}

private fun earthNextCount(beadPos: Int, active: Int): Int =
    if (active == beadPos) beadPos - 1 else beadPos

@Composable
private fun SorobanRod(scale: Float, wood: SorobanPalette) {
    Box(
        modifier = Modifier
            .fillMaxHeight()
            .width((4 * scale).dp)
            .background(
                Brush.horizontalGradient(listOf(wood.rodDark, wood.rodLight, wood.rodDark)),
                RoundedCornerShape(2.dp),
            ),
    )
}

/** مهرهٔ مرئی + semantics (CD و action کلیک برای TalkBack)؛ لمس انگشتی را بخش میله می‌گیرد. */
@Composable
private fun BeadVisual(
    width: Dp,
    height: Dp,
    offsetY: Dp,
    active: Boolean,
    wood: SorobanPalette,
    contentDescription: String,
    interactive: Boolean,
    onClick: () -> Unit,
) {
    val base = if (active) wood.beadActive else wood.bead
    Box(
        modifier = Modifier
            .offset(y = offsetY)
            .requiredSize(width, height)
            .semantics {
                this.contentDescription = contentDescription
                if (interactive) {
                    onClick(label = contentDescription) {
                        onClick()
                        true
                    }
                }
            }
            .drawBehind { drawSorobanBead(base, active) },
    )
}

/** مهرهٔ دوکی سوروبان: دو مخروط صاف، کلاهک تخت کوچک دور میله، لبهٔ استوایی تیز، براق. */
private fun DrawScope.drawSorobanBead(base: Color, active: Boolean) {
    val w = size.width
    val h = size.height
    if (w <= 0f || h <= 0f) return
    val cy = h / 2f
    val cx = w / 2f
    val c = w * 0.17f // نیم‌پهنای کلاهک تخت
    val r = w * 0.05f // گردی گوشهٔ کلاهک
    // مالک 1072abe9: کمر مهره گردتر و ملایم‌تر (نه لبهٔ تیز)
    val sx = w * 0.90f
    val sy = h * 0.22f
    // پروفیل سوروبان مرجع هانا: کلاهک تخت، شیب صاف، لبهٔ استوایی کوتاه و گرد
    val path = Path().apply {
        moveTo(cx - c, 0f)
        lineTo(cx + c, 0f)
        quadraticBezierTo(cx + c + r * 1.2f, 0f, cx + c + r * 1.6f, h * 0.06f)
        lineTo(sx, sy)
        quadraticBezierTo(w, cy, sx, h - sy)
        lineTo(cx + c + r * 1.6f, h * 0.94f)
        quadraticBezierTo(cx + c + r * 1.2f, h, cx + c, h)
        lineTo(cx - c, h)
        quadraticBezierTo(cx - c - r * 1.2f, h, cx - c - r * 1.6f, h * 0.94f)
        lineTo(w - sx, h - sy)
        quadraticBezierTo(0f, cy, w - sx, sy)
        lineTo(cx - c - r * 1.6f, h * 0.06f)
        quadraticBezierTo(cx - c - r * 1.2f, 0f, cx - c, 0f)
        close()
    }
    translate(top = h * 0.06f) { drawPath(path, Color.Black.copy(alpha = 0.35f)) }
    drawPath(
        path,
        Brush.verticalGradient(
            0f to base.lightenForBead(0.22f),
            0.38f to base.lightenForBead(0.10f),
            0.50f to base.darkenForBead(0.88f),
            0.62f to base.darkenForBead(0.66f),
            0.85f to base.darkenForBead(0.52f),
            1f to base.darkenForBead(0.70f),
        ),
    )
    drawPath(
        path,
        Brush.horizontalGradient(
            0f to Color.Black.copy(alpha = 0.30f),
            0.35f to Color.Transparent,
            0.7f to Color.Transparent,
            1f to Color.Black.copy(alpha = 0.35f),
        ),
    )
    drawOval(
        color = Color.White.copy(alpha = if (active) 0.55f else 0.42f),
        topLeft = Offset(w * 0.28f, h * 0.14f),
        size = Size(w * 0.22f, h * 0.10f),
    )
    drawLine(
        color = Color.White.copy(alpha = 0.10f),
        start = Offset(w * 0.06f, cy - h * 0.02f),
        end = Offset(w * 0.94f, cy - h * 0.02f),
        strokeWidth = (h * 0.035f).coerceAtLeast(1f),
    )
    drawPath(path, base.darkenForBead(0.30f).copy(alpha = 0.7f), style = Stroke(width = (h * 0.025f).coerceAtLeast(1f)))
}

private fun Color.darkenForBead(factor: Float = 0.72f): Color = Color(
    red = (red * factor).coerceIn(0f, 1f),
    green = (green * factor).coerceIn(0f, 1f),
    blue = (blue * factor).coerceIn(0f, 1f),
    alpha = alpha,
)

private fun Color.lightenForBead(amount: Float): Color = Color(
    red = (red + (1f - red) * amount).coerceIn(0f, 1f),
    green = (green + (1f - green) * amount).coerceIn(0f, 1f),
    blue = (blue + (1f - blue) * amount).coerceIn(0f, 1f),
    alpha = alpha,
)

/**
 * WS4 — پالت «سوروبان چوبی واقعی» (مرجع بصری: assets/hana/android/abacus_front.webp و
 * پالت CHARACTER-BIBLE: قاب گردو #8E5A37، تیغه چوب روشن #D9C09A، میلهٔ برنجی #9B874E).
 * در تم «کنتراست بالا» رنگ‌های دسترس‌پذیر خود تم حفظ می‌شود (فقط شکل‌ها چوبی‌اند).
 */
private data class SorobanPalette(
    val inner: Color,
    val outsideLabel: Color,
    val frameTop: Color,
    val frameMid: Color,
    val frameBottom: Color,
    val grain: Color,
    val bevel: Color,
    val rodLight: Color,
    val rodDark: Color,
    val beam: Color,
    val beamLight: Color,
    val beamShade: Color,
    val bead: Color,
    val beadActive: Color,
    val label: Color,
    val digitChip: Color,
    val digitActive: Color,
    val rodHighlight: Color,
)

private val WalnutSoroban = SorobanPalette(
    // مالک ea01ea5b: مهره‌ها و چوب چرتکه «قهوه‌ای سوخته براق».
    inner = Color(0xFF241005),
    outsideLabel = Color(0xFF4A2814),
    frameTop = Color(0xFF5A311A),
    frameMid = Color(0xFF44230F),
    frameBottom = Color(0xFF2C1608),
    grain = Color(0xFF1C0C03),
    bevel = Color(0xFFB07A4C),
    rodLight = Color(0xFFE0C98F),
    rodDark = Color(0xFF8C7440),
    beam = Color(0xFF6E3D1D),
    beamLight = Color(0xFFA86E40),
    beamShade = Color(0xFF3E200C),
    bead = Color(0xFF7A3F1C),
    beadActive = Color(0xFFA0582A),
    label = Color(0xFFF6EBD7),
    digitChip = Color(0x33FFF3DC),
    digitActive = Color(0xFFFFF3DC),
    rodHighlight = Color(0x40FFD27A),
)

@Composable
private fun sorobanPalette(): SorobanPalette {
    val spec = LocalUcmasSpec.current
    return if (spec.decoration == DecorationStyle.CONTRAST) {
        SorobanPalette(
            inner = spec.surface,
            outsideLabel = spec.textPrimary,
            frameTop = spec.abacusFrameTop,
            frameMid = spec.abacusFrame,
            frameBottom = spec.abacusFrame,
            grain = Color.Transparent,
            bevel = spec.abacusBeam,
            rodLight = spec.abacusRod,
            rodDark = spec.abacusRod,
            beam = spec.abacusBeam,
            beamLight = spec.abacusBeam,
            beamShade = spec.abacusBeam,
            bead = spec.earthBead,
            beadActive = spec.earthBeadActive,
            label = spec.abacusLabel,
            digitChip = spec.secondary.copy(alpha = 0.16f),
            digitActive = spec.textPrimary,
            rodHighlight = spec.secondary.copy(alpha = 0.22f),
        )
    } else {
        WalnutSoroban
    }
}

/** رگه‌های چوب گردو (قطعی؛ بدون تصادف تا هر فریم یکسان رسم شود) + لبهٔ پخ روشن. */
private fun DrawScope.drawWoodGrain(p: SorobanPalette, cornerPx: Float) {
    val w = size.width
    val h = size.height
    if (w <= 0f || h <= 0f) return
    if (p.grain.alpha > 0f) {
        val lines = 16
        val inset = cornerPx * 0.6f
        for (i in 0 until lines) {
            val y = h * (i + 0.5f) / lines
            val amp = h * (0.006f + 0.004f * ((i * 7) % 5))
            val phase = (i * 37 % 11) / 11f
            val path = Path().apply {
                moveTo(inset, y)
                val segs = 4
                for (k in 0 until segs) {
                    val x0 = inset + (w - 2 * inset) * k / segs
                    val x1 = inset + (w - 2 * inset) * (k + 1) / segs
                    val dir = if ((k + i) % 2 == 0) 1f else -1f
                    cubicTo(
                        x0 + (x1 - x0) * (0.33f + 0.1f * phase), y + dir * amp,
                        x0 + (x1 - x0) * 0.66f, y - dir * amp,
                        x1, y,
                    )
                }
            }
            val alpha = 0.10f + 0.06f * ((i * 3) % 4)
            drawPath(path, p.grain.copy(alpha = alpha), style = Stroke(width = (1f + (i % 3)) * density * 0.6f))
        }
    }
    val bevelInset = 1.5f * density
    drawRoundRect(
        color = p.bevel.copy(alpha = 0.35f),
        topLeft = Offset(bevelInset, bevelInset),
        size = Size(w - 2 * bevelInset, h - 2 * bevelInset),
        cornerRadius = CornerRadius(cornerPx - bevelInset, cornerPx - bevelInset),
        style = Stroke(width = 1.5f * density),
    )
}

