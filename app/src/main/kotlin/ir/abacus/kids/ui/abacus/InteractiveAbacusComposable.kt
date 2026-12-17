package ir.abacus.kids.ui.abacus

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.DpSize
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
    val s = scale.coerceIn(0.15f, 1.0f)
    val abacusValue = state.toNumber().toPersianDigits()
    val valueCd = stringResource(R.string.abacus_value_cd, abacusValue)
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Column(
            modifier = modifier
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

            // قاب چرتکه: در چیدمان RTL، ستون ۰ (یکان) در سمت راست و ستون‌های بالاتر در سمت چپ قرار می‌گیرند
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow((6 * s).dp, RoundedCornerShape(22.dp))
                    // WS4: قاب چوب گردوی تیره با رگه‌های چوب (فقط نمایشی؛ هندسه و semantics بی‌تغییر)
                    .background(
                        Brush.verticalGradient(listOf(wood.frameTop, wood.frameMid, wood.frameBottom)),
                        RoundedCornerShape(22.dp),
                    )
                    .drawBehind { drawWoodGrain(wood, cornerPx = 22.dp.toPx()) }
                    .padding(((if (compact) 6 else 12) * s).dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                for (rodIndex in 0 until state.rodCount) {
                    val rod = state.rods[rodIndex]
                    val isHighlighted = highlightedRodIndex == rodIndex
                    AbacusRodColumn(
                        rodIndex = rodIndex,
                        rodState = rod,
                        isHighlighted = isHighlighted,
                        reduceMotion = reduceMotion,
                        fontScale = fontScale,
                        scale = s,
                        compact = compact,
                        interactive = interactive,
                        onToggleHeaven = { activate -> onToggleHeavenBead(rodIndex, activate) },
                        onSelectEarthCount = { count -> onSetEarthBeads(rodIndex, count) },
                    )
                }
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
    // مالک 5d15f8ba (۱۴۰۵-۰۹-۲۶): هندسهٔ مهره‌های زمینی از روی چرتکهٔ فیلم‌های تأییدشده
    // (video-factory/factory/graphics.py: earth_zone = 4×bead_h + travel، travel = 46/70 bead_h).
    // هر مهره دقیقاً هم‌ارتفاع اسلات لمس خودش است (کف ۴۸dp) و اسلات همراه مهره حرکت می‌کند؛
    // پس چهار مهرهٔ پایین در حالت استراحت کاملاً به هم چسبیده‌اند و هیچ دو هدف لمسی هم‌پوشان نیستند.
    val earthBeadHeight = (if (interactive) maxOf(48f, 48f * scale) else 48f * scale).dp
    val earthTravel = earthBeadHeight * (if (compact) 0.33f else 46f / 70f)
    val heavenSlotHeight = (if (interactive) maxOf(48f, 48f * scale) else 48f * scale).dp
    val heavenTravel = ((if (compact) 10f else 28f) * scale).dp // سفر فعال‌سازی مهره ۵ (compact کوتاه‌تر — تطبیق A-4)
    val slotWidth = (if (interactive) maxOf(48f, 56f * scale) else 56f * scale).dp
    val rodWidth = maxOf(64f * scale, 56f).dp

    val heavenTopOffset by animateDpAsState(
        targetValue = if (rodState.heavenActive) heavenTravel else (2f * scale).dp,
        animationSpec = animSpec,
        label = "heavenOffset",
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(rodWidth)
            .background(
                if (isHighlighted) wood.rodHighlight else Color.Transparent,
                RoundedCornerShape(12.dp),
            )
            .padding(vertical = ((if (compact) 3 else 6) * scale).dp),
    ) {
        if (!compact) {
            Text(
                text = placeName,
                color = wood.label,
                fontSize = (13 * fontScale * scale).toInt().coerceAtLeast(5).sp,
                fontWeight = FontWeight.Medium,
            )
            Spacer(modifier = Modifier.height(((if (compact) 4 else 6) * scale).dp))
        }

        // بخش مهره بهشتی (ارزش ۵) — اسلات لمس کف‌دار + سفر انیمیشن
        Box(
            modifier = Modifier
                // P1-BLOCK-01 (ریشه‌یابی RAW #231/#241): ارتفاع بخش بهشتی در «هر» پاس اندازه‌گیری
                // برقرار است — requiredHeight محدودیت والد را نادیده می‌گیرد؛ Modifier.height در پاس
                // bounded با محدودیت والد coerce می‌شد (الگوی RAW: جمع بخش‌ها ≈ ۱۵۷px ارتفاع weight).
                .requiredHeight(heavenSlotHeight + heavenTravel + (2f * scale).dp)
                .width(slotWidth),
            contentAlignment = Alignment.TopCenter,
        ) {
            // میله عمودی
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .width((6 * scale).dp)
                    .background(
                        Brush.horizontalGradient(listOf(wood.rodDark, wood.rodLight, wood.rodDark)),
                        RoundedCornerShape(3.dp),
                    ),
            )
            // ناحیه لمس مهره ۵ — کف ۴۸dp؛ برخلاف مهره‌های زمینی «کل اسلات» با انیمیشن
            // سفر می‌کند (تنها مهرهٔ بخش خودش است؛ هم‌پوشانی موضوعیت ندارد) و هدف لمس
            // همیشه دقیقاً روی مهرهٔ مرئی می‌ماند
            Box(modifier = Modifier.offset(y = heavenTopOffset)) {
                BeadTouchSlot(
                    width = slotWidth,
                    height = heavenSlotHeight,
                    beadOffset = 0.dp,
                    interactive = interactive,
                    onClick = { onToggleHeaven(!rodState.heavenActive) },
                    contentDescription = heavenBeadCd,
                    scale = scale,
                    active = rodState.heavenActive,
                    activeColor = wood.beadActive,
                    idleColor = wood.bead,
                    highlightPaddingTop = (5 * scale).dp,
                    highlightPaddingStart = (8 * scale).dp,
                    highlightPaddingEnd = (22 * scale).dp,
                    reduceMotion = reduceMotion,
                )
            }
        }

        // خط میانی (Beam) چرتکه
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(((if (compact) 6 else 10) * scale).dp)
                // WS4: تیغهٔ میانی چوب روشن با لبهٔ سایه‌دار
                .background(
                    Brush.verticalGradient(listOf(wood.beamLight, wood.beam, wood.beamShade)),
                    RoundedCornerShape(3.dp),
                ),
        )

        // بخش ۴ مهره زمینی — اسلات‌های پیوسته با گام ≥۴۸dp؛ مهره بصری داخل اسلات خودش سفر می‌کند
        Box(
            modifier = Modifier
                // P1-BLOCK-01 (ریشه‌یابی RAW #231/#241 — الگوی ۲۲px/۵۰px/صفر): این بخش در پاس
                // اندازه‌گیری bounded هرگز فشرده نمی‌شود؛ requiredHeight ارتفاع ثابت ۴×گام را
                // مستقل از محدودیت والد تضمین می‌کند و سرریزِ باقیمانده همان تطبیق مستند
                // compact (ناحیه اسکرول‌پذیر) است.
                .requiredHeight(earthBeadHeight * 4 + earthTravel)
                .width(slotWidth),
            contentAlignment = Alignment.TopCenter,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .width((6 * scale).dp)
                    .background(
                        Brush.horizontalGradient(listOf(wood.rodDark, wood.rodLight, wood.rodDark)),
                        RoundedCornerShape(3.dp),
                    ),
            )

            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                for (beadPos in 1..4) {
                    val isBeadActive = beadPos <= rodState.activeEarthCount
                    // فعال: چسبیده به تیغهٔ میانی؛ غیرفعال: چسبیده به هم در پایین میله (مثل فیلم)
                    val gapOffset by animateDpAsState(
                        targetValue = earthBeadHeight * (beadPos - 1) + if (isBeadActive) 0.dp else earthTravel,
                        animationSpec = animSpec,
                        label = "earthOffset$beadPos",
                    )
                    val earthBeadCd = stringResource(
                        R.string.abacus_earth_bead_cd,
                        placeName,
                        beadPos.toPersianDigits(),
                        if (isBeadActive) activeFa else inactiveFa,
                    )
                    Box(modifier = Modifier.offset(y = gapOffset)) {
                    BeadTouchSlot(
                        width = slotWidth,
                        height = earthBeadHeight,
                        beadOffset = 0.dp,
                        interactive = interactive,
                        onClick = {
                            val nextCount = if (isBeadActive && rodState.activeEarthCount == beadPos) {
                                beadPos - 1
                            } else {
                                beadPos
                            }
                            onSelectEarthCount(nextCount)
                        },
                        contentDescription = earthBeadCd,
                        scale = scale,
                        active = isBeadActive,
                        activeColor = wood.beadActive,
                        idleColor = wood.bead,
                        highlightPaddingTop = (5 * scale).dp,
                        highlightPaddingStart = (8 * scale).dp,
                        highlightPaddingEnd = (22 * scale).dp,
                        reduceMotion = reduceMotion,
                        beadVisualSize = DpSize(rodWidth - 2.dp, earthBeadHeight),
                    )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(((if (compact) 3 else 6) * scale).dp))

        // نمایش رقم همین ستون در پایین ستون — در compact مخفی (تطبیق ارتفاع A-4؛ CD قراردادی ندارد)
        if (!compact) Surface(
            color = if (rodState.digitValue > 0) wood.digitChip else Color.Transparent,
            shape = RoundedCornerShape(8.dp),
        ) {
            Text(
                text = rodState.digitValue.toPersianDigits(),
                color = if (rodState.digitValue > 0) wood.digitActive else wood.label,
                fontFamily = Lalezar,
                fontSize = (18 * fontScale * scale).toInt().coerceAtLeast(6).sp,
                modifier = Modifier.padding(horizontal = (10 * scale).dp, vertical = 1.dp),
            )
        }
    }
}

/**
 * اسلات تعاملی مهره (P1-1): جعبه لمس «ثابت» با اندازه مستقل از scale (کف ۴۸dp) که
 * «کل ناحیه» آن clickable است و CD semantics را حمل می‌کند؛ مهره بصری
 * (بیضی سوروبان) داخل آن با [beadOffset] سفر می‌کند و صرفاً نمایشی است —
 * پس ناحیه لمس هیچ‌گاه جابه‌جا/هم‌پوشان نمی‌شود. استثنا: مهره بهشتی که کل اسلاتش
 * با انیمیشن سفر می‌کند (یک مهره در بخش خودش است؛ هم‌پوشانی موضوعیت ندارد).
 * وقتی [interactive=false] است action کلیک ثبت نمی‌شود (نمایش غیرتعاملی).
 */
@Composable
private fun BeadTouchSlot(
    width: Dp,
    height: Dp,
    beadOffset: Dp,
    interactive: Boolean,
    onClick: () -> Unit,
    contentDescription: String,
    scale: Float,
    active: Boolean,
    activeColor: Color,
    idleColor: Color,
    highlightPaddingTop: Dp,
    highlightPaddingStart: Dp,
    highlightPaddingEnd: Dp,
    reduceMotion: Boolean = false,
    beadVisualSize: DpSize? = null,
) {
    val baseColor = if (active) activeColor else idleColor
    // PHASE 3 (P0-VISUAL-TRANSFORMATION): بازخورد بصری فوری لمس مهره — فشرده‌شدن لطیف
    // «فقط مهرهٔ بصری»؛ هندسه اسلات لمس (requiredSize) و semantics بیتغییر می‌مانند
    // (قرارداد آزمون‌های RAW/TOUCH-REPORT حفظ می‌شود)؛ با کاهش حرکت snap است.
    val interaction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val beadScale by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = if (reduceMotion) snap() else UcmasMotion.quick(),
        label = "beadPress",
    )
    // P1-BLOCK-01 (ریشه‌یابی RAW #231/#241): اسلات تعاملی در «هر» پاس اندازه‌گیری دقیقاً
    // عرض×ارتفاع خودش است — requiredSize محدودیت والد را نادیده می‌گیرد؛ Modifier.size در
    // پاس bounded با محدودیت والد coerce می‌شد (زمینی ۱=۲۲px، ۲=۵۰px، ۳..۴=صفر).
    // در interactive=false کف ۴۸dp تکلیف نیست (نمایش VISUALIZE — هندسهٔ قدیمی P0).
    val slotModifier = if (interactive) {
        Modifier.requiredSize(width = width, height = height)
            .clickable(
                interactionSource = interaction,
                indication = null, // بازخورد لمس = فشرده‌شدن مهره؛ ripple عمومی حذف (شخصیت بصری)
                onClickLabel = contentDescription,
            ) { onClick() }
    } else {
        Modifier.size(width = width, height = height)
    }
    Box(
        modifier = slotModifier.semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.TopCenter,
    ) {
        // WS4: مهرهٔ دوکی (bicone) چوبی سوروبان با سایه، لبهٔ استوایی براق و هایلایت —
        // فقط نمایشی و در همان جعبهٔ ۵۴×۴۴ پیشین؛ ناحیه لمس همچنان «کل اسلات» است
        Box(
            modifier = if (beadVisualSize != null) {
                Modifier
                    .offset(y = beadOffset)
                    .scale(beadScale)
                    .requiredSize(beadVisualSize)
                    .drawBehind { drawBiconeBead(baseColor, active) }
            } else {
                Modifier
                    .offset(y = beadOffset)
                    .scale(beadScale)
                    .padding(vertical = (2 * scale).dp)
                    .size(width = (54 * scale).dp, height = (44 * scale).dp)
                    .drawBehind { drawBiconeBead(baseColor, active) }
            },
        )
    }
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
    // رنگ‌ها از چرتکهٔ فیلم‌های تأییدشده (video-factory/factory/graphics.py):
    // قاب (140,92,58)/(112,70,42)/(70,42,24)، تیغه (240,224,196)/(226,204,168)/(200,174,134)،
    // میله ۲۰۵→۱۳۵ با نسبت ۰٫۸۶/۰٫۶۸، مهره base (205,140,84).
    frameTop = Color(0xFF8C5C3A),
    frameMid = Color(0xFF70462A),
    frameBottom = Color(0xFF462A18),
    grain = Color(0xFF462A18),
    bevel = Color(0xFFA2754F),
    rodLight = Color(0xFFCDB08B),
    rodDark = Color(0xFF87745C),
    beam = Color(0xFFE2CCA8),
    beamLight = Color(0xFFF0E0C4),
    beamShade = Color(0xFFC8AE86),
    bead = Color(0xFFCD8C54),
    beadActive = Color(0xFFDDA066),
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

/** مهرهٔ دوکی سوروبان: نیمهٔ بالا روشن (نور از بالا)، نیمهٔ پایین تیره، لبهٔ استوایی براق. */
private fun DrawScope.drawBiconeBead(base: Color, active: Boolean) {
    val w = size.width
    val h = size.height
    if (w <= 0f || h <= 0f) return
    val cy = h / 2f
    val path = Path().apply {
        moveTo(0f, cy)
        cubicTo(w * 0.05f, cy - h * 0.34f, w * 0.30f, 0f, w * 0.5f, 0f)
        cubicTo(w * 0.70f, 0f, w * 0.95f, cy - h * 0.34f, w, cy)
        cubicTo(w * 0.95f, cy + h * 0.34f, w * 0.70f, h, w * 0.5f, h)
        cubicTo(w * 0.30f, h, w * 0.05f, cy + h * 0.34f, 0f, cy)
        close()
    }
    // سایهٔ نرم زیر مهره
    translate(top = h * 0.07f) {
        drawPath(path, Color.Black.copy(alpha = 0.30f))
    }
    drawPath(
        path,
        Brush.verticalGradient(
            0f to base.lightenForBead(0.38f),
            0.47f to base,
            0.53f to base.darkenForBead(0.82f),
            1f to base.darkenForBead(0.52f),
        ),
    )
    // لبهٔ استوایی براق (ویژگی شاخص مهرهٔ دوکی)
    drawLine(
        color = base.lightenForBead(0.55f).copy(alpha = 0.75f),
        start = Offset(w * 0.05f, cy - h * 0.025f),
        end = Offset(w * 0.95f, cy - h * 0.025f),
        strokeWidth = (h * 0.045f).coerceAtLeast(1f),
    )
    // هایلایت براق بالا-راست (نور صحنه)
    drawOval(
        color = Color.White.copy(alpha = if (active) 0.42f else 0.30f),
        topLeft = Offset(w * 0.24f, h * 0.10f),
        size = Size(w * 0.30f, h * 0.15f),
    )
    // خط دور تیره برای خوانایی روی قاب تیره
    drawPath(path, base.darkenForBead(0.45f).copy(alpha = 0.55f), style = Stroke(width = (h * 0.03f).coerceAtLeast(1f)))
}
