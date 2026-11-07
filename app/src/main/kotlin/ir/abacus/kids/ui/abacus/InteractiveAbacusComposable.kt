package ir.abacus.kids.ui.abacus

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.abacus.kids.R
import ir.abacus.kids.domain.abacus.AbacusEngine
import ir.abacus.kids.domain.abacus.AbacusState
import ir.abacus.kids.domain.abacus.RodState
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
 * چرتکه تعاملی کودک (بازطراحی P0 + P0-R2 بخش C): مهره‌های بیضی واقعی سوروبان با گرادیان و
 * هایلایت نور، قاب چوبی گرم هم‌رنگ تم، نمایشگر عدد نمایشی با فونت Lalezar و
 * اهداف لمسی استاندارد (>= 48dp)، برچسب TalkBack فارسی و پشتیبانی کامل از کاهش حرکت.
 *
 * P0-R2: پارامتر [scale] برای جای‌گیری هم‌زمان سؤال و چرتکه در هر اندازه نمایشگر —
 * چرتکه در فضای موجود جمع می‌شود تا کودک هرگز مجبور به جابه‌جایی بین
 * صفحه سؤال و صفحه چرتکه نشود. scale=1 (پیش‌فرض) دقیقاً همان ظاهر پیشین است.
 * مقیاس از P0-R2-fix7 به بعد توسط AbacusFitArea (اندازه‌گیری ذاتی بی‌سقف در همان
 * پاس چیدمان) حل می‌شود؛ اینجا فقط ضدصفر/ضدمنفی است — کف داخلی ۰٫۵۵ قبلی مقیاسِ
 * فراخواننده را باطل می‌کرد و در گوشی خیلی کوچک باعث سرریز و مرز صفر مهره‌ها می‌شد
 * (درس run #149/#151؛ فروپاشی هدف‌های لمسی در run #157).
 *
 * قرارداد مدل/semantics دقیقاً حفظ شده است: onToggleHeavenBead / onSetEarthBeads
 * و contentDescription «مقدار فعلی چرتکه…» که آزمون instrumentation به آن وابسته است.
 */
@Composable
fun InteractiveAbacusComposable(
    state: AbacusState,
    highlightedRodIndex: Int? = null,
    reduceMotion: Boolean = false,
    fontScale: Float = 1.0f,
    scale: Float = 1.0f,
    onToggleHeavenBead: (rodIndex: Int, activate: Boolean) -> Unit,
    onSetEarthBeads: (rodIndex: Int, activeCount: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spec = LocalUcmasSpec.current
    val s = scale.coerceIn(0.15f, 1.0f)
    val abacusValue = state.toNumber().toPersianDigits()
    val valueCd = stringResource(R.string.abacus_value_cd, abacusValue)
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .padding((12 * s).dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // نمایشگر عدد معادل وضعیت فعلی مهره‌ها — عدد قهرمان صفحه (فونت نمایشی Lalezar)
            Surface(
                color = spec.surface,
                shape = RoundedCornerShape(18.dp),
                shadowElevation = 3.dp,
                border = androidx.compose.foundation.BorderStroke(1.5.dp, spec.primary.copy(alpha = 0.35f)),
                modifier = Modifier
                    .padding(bottom = (12 * s).dp)
                    .semantics {
                        contentDescription = valueCd
                    },
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(R.string.abacus_value_label, abacusValue),
                        color = spec.primary,
                        fontFamily = Lalezar,
                        fontSize = (26 * fontScale * s).toInt().coerceAtLeast(8).sp,
                        modifier = Modifier.padding(horizontal = (22 * s).dp, vertical = (8 * s).dp),
                    )
                }
            }

            // قاب چرتکه: در چیدمان RTL، ستون ۰ (یکان) در سمت راست و ستون‌های بالاتر در سمت چپ قرار می‌گیرند
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow((6 * s).dp, RoundedCornerShape(22.dp))
                    .background(
                        Brush.verticalGradient(listOf(spec.abacusFrameTop, spec.abacusFrame)),
                        RoundedCornerShape(22.dp),
                    )
                    .padding((12 * s).dp),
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
    onToggleHeaven: (Boolean) -> Unit,
    onSelectEarthCount: (Int) -> Unit,
) {
    val spec = LocalUcmasSpec.current
    val placeName = AbacusEngine.placeValueNameFa(rodIndex)
    val activeFa = stringResource(R.string.abacus_state_active)
    val inactiveFa = stringResource(R.string.abacus_state_inactive)
    val heavenBeadCd = stringResource(R.string.abacus_heaven_bead_cd, placeName, if (rodState.heavenActive) activeFa else inactiveFa)
    val animSpec: androidx.compose.animation.core.FiniteAnimationSpec<Dp> =
        if (reduceMotion) snap() else tween(durationMillis = 160, easing = UcmasMotion.EasingStandard)
    val heavenTopOffset by animateDpAsState(
        targetValue = if (rodState.heavenActive) (30 * scale).dp else (2 * scale).dp,
        animationSpec = animSpec,
        label = "heavenOffset",
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width((64 * scale).dp)
            .background(
                if (isHighlighted) spec.secondary.copy(alpha = 0.22f) else Color.Transparent,
                RoundedCornerShape(12.dp),
            )
            .padding(vertical = (6 * scale).dp),
    ) {
        Text(
            text = placeName,
            color = spec.abacusLabel,
            fontSize = (13 * fontScale * scale).toInt().coerceAtLeast(5).sp,
            fontWeight = FontWeight.Medium,
        )

        Spacer(modifier = Modifier.height((6 * scale).dp))

        // بخش مهره بهشتی (ارزش ۵)
        Box(
            modifier = Modifier
                .height((76 * scale).dp)
                .width((56 * scale).dp),
            contentAlignment = Alignment.TopCenter,
        ) {
            // میله عمودی
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .width((6 * scale).dp)
                    .background(spec.abacusRod, RoundedCornerShape(3.dp)),
            )
            // مهره ۵ — بیضی سوروبان با گرادیان نور
            SorobanBead(
                active = rodState.heavenActive,
                activeColor = spec.heavenBeadActive,
                idleColor = spec.heavenBead,
                offsetY = heavenTopOffset,
                scale = scale,
                onClick = { onToggleHeaven(!rodState.heavenActive) },
                contentDescription = heavenBeadCd,
            )
        }

        // خط میانی (Beam) چرتکه
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height((10 * scale).dp)
                .background(spec.abacusBeam, RoundedCornerShape(3.dp)),
        )

        // بخش ۴ مهره زمینی (هرکدام ارزش ۱)
        Box(
            modifier = Modifier
                .height((216 * scale).dp)
                .width((56 * scale).dp),
            contentAlignment = Alignment.TopCenter,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .width((6 * scale).dp)
                    .background(spec.abacusRod, RoundedCornerShape(3.dp)),
            )

            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Top,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                for (beadPos in 1..4) {
                    val isBeadActive = beadPos <= rodState.activeEarthCount
                    val gapOffset by animateDpAsState(
                        targetValue = if (isBeadActive) 0.dp else (22 * scale).dp,
                        animationSpec = animSpec,
                        label = "earthOffset$beadPos",
                    )
                    val earthBeadCd = stringResource(
                        R.string.abacus_earth_bead_cd,
                        placeName,
                        beadPos.toPersianDigits(),
                        if (isBeadActive) activeFa else inactiveFa,
                    )
                    SorobanBead(
                        active = isBeadActive,
                        activeColor = spec.earthBeadActive,
                        idleColor = spec.earthBead,
                        offsetY = gapOffset,
                        scale = scale,
                        onClick = {
                            val nextCount = if (isBeadActive && rodState.activeEarthCount == beadPos) {
                                beadPos - 1
                            } else {
                                beadPos
                            }
                            onSelectEarthCount(nextCount)
                        },
                        contentDescription = earthBeadCd,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height((6 * scale).dp))

        // نمایش رقم همین ستون در پایین ستون
        Surface(
            color = if (rodState.digitValue > 0) spec.secondary.copy(alpha = 0.16f) else Color.Transparent,
            shape = RoundedCornerShape(8.dp),
        ) {
            Text(
                text = rodState.digitValue.toPersianDigits(),
                color = if (rodState.digitValue > 0) spec.textPrimary else spec.abacusLabel,
                fontFamily = Lalezar,
                fontSize = (18 * fontScale * scale).toInt().coerceAtLeast(6).sp,
                modifier = Modifier.padding(horizontal = (10 * scale).dp, vertical = 1.dp),
            )
        }
    }
}

/** مهره بیضی سوروبان: گرادیان نوری + هایلایت براق + سایه لطیف — هم‌رنگ تم فعال */
@Composable
private fun SorobanBead(
    active: Boolean,
    activeColor: Color,
    idleColor: Color,
    offsetY: Dp,
    scale: Float = 1.0f,
    onClick: () -> Unit,
    contentDescription: String,
) {
    val baseColor = if (active) activeColor else idleColor
    Box(
        modifier = Modifier
            .offset(y = offsetY)
            .padding(vertical = (2 * scale).dp)
            .size(width = (54 * scale).dp, height = (44 * scale).dp)
            .shadow(3.dp, CircleShape, clip = false)
            .clip(CircleShape)
            .background(
                Brush.verticalGradient(
                    listOf(
                        baseColor.copy(alpha = 0.96f),
                        baseColor.darkenForBead(),
                    ),
                ),
            )
            .clickable { onClick() }
            .semantics { this.contentDescription = contentDescription },
    ) {
        // هایلایت براق بالا (حس مهره‌ی چوبی/صیقلی)
        Box(
            modifier = Modifier
                .padding(top = (5 * scale).dp, start = (8 * scale).dp, end = (22 * scale).dp)
                .size(width = (24 * scale).dp, height = (10 * scale).dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.4f)),
        )
    }
}

private fun Color.darkenForBead(): Color = Color(
    red = (red * 0.72f).coerceIn(0f, 1f),
    green = (green * 0.72f).coerceIn(0f, 1f),
    blue = (blue * 0.72f).coerceIn(0f, 1f),
    alpha = alpha,
)
