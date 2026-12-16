package ir.abacus.kids.ui.design

import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.selection.toggleable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.abacus.kids.ui.theme.Lalezar
import ir.abacus.kids.ui.theme.LocalUcmasSpec
import ir.abacus.kids.ui.theme.UcmasMotion

/**
 * کتابخانه اجزای UCMAS (بند ۱۰ مأموریت P0) — خانواده واحد اجزا با شخصیت بصری مشترک.
 * همه رنگ‌ها از توکن‌های تم می‌آیند؛ هیچ رنگ هاردکردی در اجزا مجاز نیست.
 * حالت‌های لمس/غیرفعال/انتخاب/بارگذاری/موفقیت/خطا در همین اجزا پشتیبانی می‌شود.
 */

// ────────────────────────────── کارت‌ها ──────────────────────────────

/** کارت استاندارد UCMAS: سطح سفید، انحنای بزرگ، سایه لطیف چندلایه */
@Composable
fun UcmasCard(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    borderColor: Color? = null,
    elevation: Dp = UcmasDimens.elevationMd,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
) {
    val spec = LocalUcmasSpec.current
    Card(
        modifier = modifier.shadow(
            elevation = elevation,
            shape = RoundedCornerShape(UcmasDimens.radiusXl),
            ambientColor = Color(0x33203A2A),
            spotColor = Color(0x26203A2A),
        ),
        shape = RoundedCornerShape(UcmasDimens.radiusXl),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = if (borderColor != null) BorderStroke(1.5.dp, borderColor) else BorderStroke(1.dp, spec.surfaceBorder),
        content = content,
    )
}

/** کارت ملایم با رنگ نرم (برای راهنماها/نکته‌ها) */
@Composable
fun SoftCard(
    modifier: Modifier = Modifier,
    color: Color = LocalUcmasSpec.current.primarySoft,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(UcmasDimens.radiusLg),
        colors = CardDefaults.cardColors(containerColor = color),
        content = content,
    )
}

/** تیره‌سازی ملایم رنگ برای گرادیان عمق دکمه‌ها */
private fun darken(color: Color, factor: Float): Color = Color(
    red = color.red * factor,
    green = color.green * factor,
    blue = color.blue * factor,
    alpha = color.alpha,
)

// ────────────────────────────── دکمه‌ها ──────────────────────────────

/** دکمه اصلی: گرادیان تم، سایه رنگی، فشرده‌شدن لطیف هنگام لمس */
@Composable
fun UcmasGradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    height: Dp = UcmasDimens.buttonHeightLg,
    gradient: Brush? = null,
    fontSizeSp: Int = 17,
    stateDescription: String? = null,
) {
    val spec = LocalUcmasSpec.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = UcmasMotion.quick(),
        label = "btnScale",
    )
    // گرادیان عمق تک‌خانواده‌ای (روشن←تیره از خود رنگ اصلی): کنتراست متن روی همه نقاط گرادیان حفظ می‌شود
    val brush = gradient ?: Brush.horizontalGradient(
        listOf(spec.primary, darken(spec.primary, 0.78f)),
    )
    Box(modifier = modifier.scale(scale)) {
        Button(
            onClick = onClick,
            enabled = enabled,
            interactionSource = interaction,
            shape = RoundedCornerShape(UcmasDimens.radiusLg),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color.Transparent,
                contentColor = spec.onPrimary,
                disabledContainerColor = Color.Transparent,
                disabledContentColor = spec.textFaint,
            ),
            border = if (!enabled) BorderStroke(1.dp, spec.surfaceBorder) else null,
            // a11y: وضعیت (مثلاً «در حال پخش/متوقف») روی همان گرهٔ قابل‌کلیک تا TalkBack نام و وضعیت را با هم بخواند
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
                .then(if (stateDescription != null) Modifier.semantics { this.stateDescription = stateDescription } else Modifier),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(height)
                    .background(
                        if (enabled) brush else Brush.horizontalGradient(listOf(spec.primarySoft, spec.primarySoft)),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = text,
                    fontSize = fontSizeSp.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

/** دکمه ثانویه خطی (Ghost) */
@Composable
fun UcmasGhostButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = UcmasDimens.buttonHeightMd,
    contentColor: Color = MaterialTheme.colorScheme.primary,
    fontSizeSp: Int = 15,
) {
    val spec = LocalUcmasSpec.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = UcmasMotion.quick(),
        label = "ghostScale",
    )
    OutlinedButton(
        onClick = onClick,
        interactionSource = interaction,
        shape = RoundedCornerShape(UcmasDimens.radiusMd),
        border = BorderStroke(1.6.dp, contentColor.copy(alpha = 0.55f)),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = contentColor),
        modifier = modifier
            .height(height)
            .scale(scale),
    ) {
        Text(
            text = text,
            fontSize = fontSizeSp.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

// ────────────────────────────── نشانگرها و چیپ‌ها ──────────────────────────────

/** چیپ آمار با آیکون و عدد نمایشی — عدد قهرمان با استایل نام‌دار و مقیاس فونت کودک */
@Composable
fun StatChip(
    icon: ImageVector,
    value: String,
    label: String,
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.primary,
    fontScale: Float = 1f,
) {
    val spec = LocalUcmasSpec.current
    Row(
        modifier = modifier
            .background(spec.primarySoft, RoundedCornerShape(UcmasDimens.radiusMd))
            .padding(horizontal = UcmasDimens.spaceMd, vertical = UcmasDimens.spaceSm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        androidx.compose.material3.Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(UcmasDimens.spaceXs))
        Text(
            text = value,
            style = ir.abacus.kids.ui.theme.UcmasNumericType.stat(fontScale, 18),
            color = spec.textPrimary,
        )
        Spacer(modifier = Modifier.width(UcmasDimens.space2xs))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = spec.textSecondary,
        )
    }
}

/** نقطه رنگی وضعیت مهارت */
@Composable
fun StatusDot(color: Color, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(10.dp)
            .background(color, CircleShape),
    )
}

/** نشان دستاورد (قفل/باز) */
@Composable
fun BadgeChip(
    title: String,
    earned: Boolean,
    modifier: Modifier = Modifier,
) {
    val spec = LocalUcmasSpec.current
    val bg = if (earned) spec.primarySoft else spec.surfaceHigh
    val fg = if (earned) spec.textPrimary else spec.textFaint
    Row(
        modifier = modifier
            .background(bg, RoundedCornerShape(UcmasDimens.radiusSm))
            .padding(horizontal = UcmasDimens.spaceXl / 2, vertical = UcmasDimens.space2xs + 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        androidx.compose.material3.Icon(
            imageVector = if (earned) UcmasIcons.Star else UcmasIcons.StarOutline,
            contentDescription = null,
            tint = if (earned) spec.secondary else spec.textFaint,
            modifier = Modifier.size(14.dp),
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (earned) FontWeight.SemiBold else FontWeight.Normal,
            color = fg,
        )
    }
}

// ────────────────────────────── نوار پیشرفت ──────────────────────────────

/** نوار پیشرفت گرد با گرادیان تم */
@Composable
fun UcmasProgressTrack(
    fraction: Float,
    modifier: Modifier = Modifier,
    height: Dp = UcmasDimens.progressHeight,
) {
    val spec = LocalUcmasSpec.current
    val animated by animateFloatAsState(
        targetValue = fraction.coerceIn(0f, 1f),
        animationSpec = UcmasMotion.standard(),
        label = "progress",
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .background(spec.primarySoft, RoundedCornerShape(height / 2)),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(animated)
                .height(height)
                .background(
                    Brush.horizontalGradient(listOf(spec.primary, spec.secondary)),
                    RoundedCornerShape(height / 2),
                ),
        )
    }
}

// ────────────────────────────── ردیف‌های فرم ──────────────────────────────

/** ردیف کلید تنظیمات با آیکون اختصاصی و سوئیچ رنگ‌شده تم */
@Composable
fun UcmasSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spec = LocalUcmasSpec.current
    UcmasCard(modifier = modifier.padding(vertical = 5.dp)) {
        // a11y (یافتهٔ RtlGalleryInstrumentedTest روی e32c017): Switch به‌تنهایی هدف لمسی 52x32dp داشت؛
        // حالا کل ردیف یک کلید واحد (Role.Switch) با هدف لمسی ≥۴۸dp است و TalkBack عنوان و وضعیت را با هم می‌خواند.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(spec.primarySoft, RoundedCornerShape(UcmasDimens.radiusSm)),
                contentAlignment = Alignment.Center,
            ) {
                androidx.compose.material3.Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = spec.primary,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = spec.textPrimary)
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = spec.textSecondary)
            }
            Switch(
                checked = checked,
                onCheckedChange = null,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = spec.primary,
                    uncheckedThumbColor = Color.White,
                    uncheckedTrackColor = spec.textFaint.copy(alpha = 0.4f),
                ),
            )
        }
    }
}

/** فیلد ورودی استایل UCMAS */
@Composable
fun UcmasTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    visualTransformation: androidx.compose.ui.text.input.VisualTransformation = androidx.compose.ui.text.input.VisualTransformation.None,
    keyboardOptions: androidx.compose.foundation.text.KeyboardOptions = androidx.compose.foundation.text.KeyboardOptions.Default,
    supportingText: (@Composable () -> Unit)? = null,
) {
    val spec = LocalUcmasSpec.current
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = singleLine,
        visualTransformation = visualTransformation,
        keyboardOptions = keyboardOptions,
        shape = RoundedCornerShape(UcmasDimens.radiusMd),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = spec.primary,
            unfocusedBorderColor = spec.surfaceBorder,
            focusedLabelColor = spec.primary,
            cursorColor = spec.primary,
        ),
        supportingText = supportingText,
        modifier = modifier,
    )
}

// ────────────────────────────── سرصفحه بخش‌ها ──────────────────────────────

/** سرصفحه بخش با آیکون اختصاصی */
@Composable
fun SectionHeader(
    icon: ImageVector,
    title: String,
    modifier: Modifier = Modifier,
) {
    val spec = LocalUcmasSpec.current
    Row(
        modifier = modifier.padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        androidx.compose.material3.Icon(
            imageVector = icon,
            contentDescription = null,
            tint = spec.primary,
            modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            title,
            style = MaterialTheme.typography.titleMedium,
            color = spec.textPrimary,
        )
    }
}
