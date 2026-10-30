package ir.abacus.kids.ui.abacus

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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

private val BeadShape = GenericShape { size, _ ->
    moveTo(size.width * 0.15f, 0f)
    lineTo(size.width * 0.85f, 0f)
    lineTo(size.width, size.height * 0.5f)
    lineTo(size.width * 0.85f, size.height)
    lineTo(size.width * 0.15f, size.height)
    lineTo(0f, size.height * 0.5f)
    close()
}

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
 * چرتکه تعاملی کودک با اهداف لمسی استاندارد (>= 48dp)، برچسب TalkBack فارسی و پشتیبانی از کاهش حرکت.
 */
@Composable
fun InteractiveAbacusComposable(
    state: AbacusState,
    highlightedRodIndex: Int? = null,
    reduceMotion: Boolean = false,
    fontScale: Float = 1.0f,
    onToggleHeavenBead: (rodIndex: Int, activate: Boolean) -> Unit,
    onSetEarthBeads: (rodIndex: Int, activeCount: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val abacusValue = state.toNumber().toPersianDigits()
    val valueCd = stringResource(R.string.abacus_value_cd, abacusValue)
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // نمایشگر عدد معادل وضعیت فعلی مهره‌ها (همیشه هم‌خوان با مدل خالص)
            Surface(
                color = Color(0xFF1E293B),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .padding(bottom = 12.dp)
                    .semantics {
                        contentDescription = valueCd
                    },
            ) {
                Text(
                    text = stringResource(R.string.abacus_value_label, abacusValue),
                    color = Color(0xFFF8FAFC),
                    fontSize = (24 * fontScale).toInt().coerceAtLeast(24).sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 10.dp),
                )
            }

            // قاب چرتکه: در چیدمان RTL، ستون ۰ (یکان) در سمت راست و ستون‌های بالاتر در سمت چپ قرار می‌گیرند
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF3E2723), RoundedCornerShape(20.dp))
                    .border(4.dp, Color(0xFF5D4037), RoundedCornerShape(20.dp))
                    .padding(12.dp),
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
    onToggleHeaven: (Boolean) -> Unit,
    onSelectEarthCount: (Int) -> Unit,
) {
    val placeName = AbacusEngine.placeValueNameFa(rodIndex)
    val activeFa = stringResource(R.string.abacus_state_active)
    val inactiveFa = stringResource(R.string.abacus_state_inactive)
    val heavenBeadCd = stringResource(R.string.abacus_heaven_bead_cd, placeName, if (rodState.heavenActive) activeFa else inactiveFa)
    val animSpec = if (reduceMotion) snap<Dp>() else tween(durationMillis = 140)
    val heavenTopOffset by animateDpAsState(
        targetValue = if (rodState.heavenActive) 28.dp else 2.dp,
        animationSpec = animSpec,
        label = "heavenOffset",
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(64.dp)
            .background(
                if (isHighlighted) Color(0x33FACC15) else Color.Transparent,
                RoundedCornerShape(12.dp),
            )
            .padding(vertical = 6.dp),
    ) {
        Text(
            text = placeName,
            color = Color(0xFFE2E8F0),
            fontSize = (13 * fontScale).toInt().coerceAtLeast(13).sp,
            fontWeight = FontWeight.Medium,
        )

        Spacer(modifier = Modifier.height(6.dp))

        // بخش مهره بهشتی (ارزش ۵)
        Box(
            modifier = Modifier
                .height(76.dp)
                .width(56.dp),
            contentAlignment = Alignment.TopCenter,
        ) {
            // میله عمودی
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(6.dp)
                    .background(Color(0xFF94A3B8)),
            )
            // مهره ۵
            Box(
                modifier = Modifier
                    .offset(y = heavenTopOffset)
                    .size(width = 54.dp, height = 44.dp)
                    .clip(BeadShape)
                    .background(if (rodState.heavenActive) Color(0xFFF59E0B) else Color(0xFFD97706))
                    .clickable { onToggleHeaven(!rodState.heavenActive) }
                    .semantics {
                        contentDescription = heavenBeadCd
                    },
            )
        }

        // خط میانی (Beam) چرتکه
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .background(Color(0xFFE2E8F0)),
        )

        // بخش ۴ مهره زمینی (هرکدام ارزش ۱)
        Box(
            modifier = Modifier
                .height(216.dp)
                .width(56.dp),
            contentAlignment = Alignment.TopCenter,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(6.dp)
                    .background(Color(0xFF94A3B8)),
            )

            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Top,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                for (beadPos in 1..4) {
                    val isBeadActive = beadPos <= rodState.activeEarthCount
                    val gapOffset by animateDpAsState(
                        targetValue = if (isBeadActive) 0.dp else 22.dp,
                        animationSpec = animSpec,
                        label = "earthOffset$beadPos",
                    )
                    val earthBeadCd = stringResource(
                        R.string.abacus_earth_bead_cd,
                        placeName,
                        beadPos.toPersianDigits(),
                        if (isBeadActive) activeFa else inactiveFa,
                    )
                    Box(
                        modifier = Modifier
                            .offset(y = gapOffset)
                            .padding(vertical = 2.dp)
                            .size(width = 54.dp, height = 44.dp)
                            .clip(BeadShape)
                            .background(if (isBeadActive) Color(0xFF10B981) else Color(0xFF047857))
                            .clickable {
                                val nextCount = if (isBeadActive && rodState.activeEarthCount == beadPos) {
                                    beadPos - 1
                                } else {
                                    beadPos
                                }
                                onSelectEarthCount(nextCount)
                            }
                            .semantics {
                                contentDescription = earthBeadCd
                            },
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // نمایش رقم همین ستون در پایین ستون
        Text(
            text = rodState.digitValue.toPersianDigits(),
            color = Color(0xFFFACC15),
            fontSize = (18 * fontScale).toInt().coerceAtLeast(18).sp,
            fontWeight = FontWeight.Bold,
        )
    }
}
