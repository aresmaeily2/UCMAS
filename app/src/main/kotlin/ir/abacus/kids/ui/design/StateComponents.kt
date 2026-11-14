package ir.abacus.kids.ui.design

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import ir.abacus.kids.R
import ir.abacus.kids.ui.abacus.toPersianDigits
import ir.abacus.kids.ui.theme.LocalUcmasSpec
import ir.abacus.kids.ui.theme.UcmasMotion
import kotlinx.coroutines.delay

/**
 * اجزای حالت‌ها و سطوح رو UCMAS (بند ۱٫۴ و ۱٫۵ مأموریت P0-VISUAL-TRANSFORMATION):
 * EmptyState / LoadingState / ErrorState / UcmasIconButton / UcmasDialog /
 * UcmasBottomSheet / UcmasTooltip — همه با توکن‌های [UcmasDimens] و تم فعال.
 *
 * هدف: هیچ صفحه‌ای حالت خالی/خطا/بارگذاری را ad-hoc نسازد؛ شخصیت بصری و رفتار
 * حالت‌ها در کل اپ یکی است و کاهش حرکت همیشه رعایت می‌شود.
 */

// ────────────────────────────── حالت خالی ──────────────────────────────

/** حالت خالی واقعی: ماسکات آرام + پیام و راهنما؛ برای صفحه‌ها بدون داده */
@Composable
fun UcmasEmptyState(
    message: String,
    modifier: Modifier = Modifier,
    hint: String? = null,
    icon: ImageVector? = null,
) {
    val spec = LocalUcmasSpec.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = UcmasDimens.space2xl, vertical = UcmasDimens.space3xl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        if (icon != null) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .background(spec.primarySoft, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                androidx.compose.material3.Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = spec.primary,
                    modifier = Modifier.size(UcmasDimens.iconSizeLg),
                )
            }
            Spacer(modifier = Modifier.height(UcmasDimens.spaceMd))
        }
        Text(
            text = message,
            style = androidx.compose.material3.MaterialTheme.typography.titleMedium,
            color = spec.textSecondary,
            textAlign = TextAlign.Center,
        )
        hint?.let {
            Spacer(modifier = Modifier.height(UcmasDimens.space2xs))
            Text(
                text = it,
                style = androidx.compose.material3.MaterialTheme.typography.bodyMedium,
                color = spec.textFaint,
                textAlign = TextAlign.Center,
            )
        }
    }
}

// ────────────────────────────── حالت بارگذاری ──────────────────────────────

/**
 * حالت بارگذاری برندشده: ماسکات فکور + سه نقطه تپنده با توالی آرام.
 * با [reduceMotion] نقطه‌ها ثابت نمایش داده می‌شوند (بدون هیچ حرکتی).
 */
@Composable
fun UcmasLoadingState(
    message: String,
    modifier: Modifier = Modifier,
    reduceMotion: Boolean = false,
) {
    val spec = LocalUcmasSpec.current
    var tick by remember { mutableIntStateOf(0) }
    if (!reduceMotion) {
        LaunchedEffect(Unit) {
            while (true) {
                delay(420)
                tick = (tick + 1) % 3
            }
        }
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(UcmasDimens.space3xl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        MohrehMascot(mood = MascotMood.THINKING, size = 88.dp, gentleFloat = !reduceMotion)
        Spacer(modifier = Modifier.height(UcmasDimens.spaceMd))
        Text(
            text = message,
            style = androidx.compose.material3.MaterialTheme.typography.bodyLarge,
            color = spec.textSecondary,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(UcmasDimens.spaceMd))
        Row(horizontalArrangement = Arrangement.spacedBy(UcmasDimens.space2xs)) {
            repeat(3) { index ->
                val active = if (reduceMotion) true else tick == index
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .background(
                            if (active) spec.primary else spec.primarySoft,
                            CircleShape,
                        ),
                )
            }
        }
    }
}

// ────────────────────────────── حالت خطا ──────────────────────────────

/** حالت خطا با اقدام واقعی «تلاش دوباره»؛ بدون بنر خام M3 */
@Composable
fun UcmasErrorState(
    message: String,
    onRetry: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val spec = LocalUcmasSpec.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(UcmasDimens.space2xl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .background(spec.errorSoft, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            androidx.compose.material3.Icon(
                imageVector = UcmasIcons.Sparkle,
                contentDescription = null,
                tint = spec.error,
                modifier = Modifier.size(UcmasDimens.iconSizeLg),
            )
        }
        Spacer(modifier = Modifier.height(UcmasDimens.spaceMd))
        Text(
            text = message,
            style = androidx.compose.material3.MaterialTheme.typography.titleMedium,
            color = spec.textPrimary,
            textAlign = TextAlign.Center,
        )
        if (onRetry != null) {
            Spacer(modifier = Modifier.height(UcmasDimens.spaceLg))
            UcmasGhostButton(
                text = androidx.compose.ui.res.stringResource(R.string.state_error_retry),
                onClick = onRetry,
                height = UcmasDimens.touchTargetMin,
                contentColor = spec.primary,
            )
        }
    }
}

// ────────────────────────────── دکمه آیکونی ──────────────────────────────

/**
 * دکمه آیکونی استاندارد: هدف لمس با کف [UcmasDimens.touchTargetMin] (۴۸dp) مستقل از
 * اندازه بصری آیکون؛ CD اجباری تا در TalkBack بی‌نام نماند.
 */
@Composable
fun UcmasIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color? = null,
) {
    val spec = LocalUcmasSpec.current
    androidx.compose.material3.IconButton(
        onClick = onClick,
        modifier = modifier
            .size(UcmasDimens.touchTargetMin)
            .semantics { this.contentDescription = contentDescription },
    ) {
        androidx.compose.material3.Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint ?: spec.textSecondary,
            modifier = Modifier.size(UcmasDimens.iconSizeLg),
        )
    }
}

// ────────────────────────────── دیالوگ ──────────────────────────────

/** دیالوگ استاندارد UCMAS: کارت تم‌محور با شعاع بزرگ و دکمه‌های واقعی */
@Composable
fun UcmasDialog(
    title: String,
    body: String = "",
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    confirmText: String,
    dismissText: String,
    icon: ImageVector? = null,
    isDestructive: Boolean = false,
    confirmEnabled: Boolean = true,
    content: (@Composable () -> Unit)? = null,
) {
    val spec = LocalUcmasSpec.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = spec.surface,
        titleContentColor = spec.textPrimary,
        textContentColor = spec.textSecondary,
        shape = RoundedCornerShape(UcmasDimens.radius2xl),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                icon?.let {
                    androidx.compose.material3.Icon(
                        imageVector = it,
                        contentDescription = null,
                        tint = if (isDestructive) spec.error else spec.primary,
                        modifier = Modifier.size(UcmasDimens.iconSizeLg),
                    )
                    Spacer(modifier = Modifier.width(UcmasDimens.spaceSm))
                }
                Text(
                    text = title,
                    style = androidx.compose.material3.MaterialTheme.typography.titleLarge,
                )
            }
        },
        text = {
            Column {
                if (content != null) {
                    content()
                } else if (body.isNotEmpty()) {
                    Text(
                        text = body,
                        style = androidx.compose.material3.MaterialTheme.typography.bodyLarge,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                enabled = confirmEnabled,
                colors = ButtonDefaults.textButtonColors(
                    contentColor = if (isDestructive) spec.error else spec.primary,
                ),
            ) {
                Text(
                    text = confirmText,
                    fontWeight = FontWeight.Bold,
                    style = androidx.compose.material3.MaterialTheme.typography.labelLarge,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = dismissText,
                    color = spec.textSecondary,
                    style = androidx.compose.material3.MaterialTheme.typography.labelLarge,
                )
            }
        },
    )
}

// ────────────────────────────── Bottom Sheet ──────────────────────────────

/** Bottom Sheet استاندارد با دستگیره و سطح تم؛ برای جزئیات درجا بدون ترک صفحه */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun UcmasBottomSheet(
    title: String,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit,
) {
    val spec = LocalUcmasSpec.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = spec.surface,
        shape = RoundedCornerShape(
            topStart = UcmasDimens.radiusHero,
            topEnd = UcmasDimens.radiusHero,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = UcmasDimens.space2xl),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // دستگیره لطیف
            Box(
                modifier = Modifier
                    .width(44.dp)
                    .height(UcmasDimens.space2xs + 2.dp)
                    .background(spec.textFaint.copy(alpha = 0.4f), RoundedCornerShape(2.dp)),
            )
            Spacer(modifier = Modifier.height(UcmasDimens.spaceMd))
            Text(
                text = title,
                style = androidx.compose.material3.MaterialTheme.typography.titleLarge,
                color = spec.textPrimary,
            )
            Spacer(modifier = Modifier.height(UcmasDimens.spaceLg))
            content()
            Spacer(modifier = Modifier.height(UcmasDimens.space2xl))
        }
    }
}

// ────────────────────────────── Tooltip آموزشی ──────────────────────────────

/** حباب راهنمای کوتاه (Tooltip آموزشی) — برای پیام‌های یک‌جمله‌ای کنار عنصر هدف */
@Composable
fun UcmasTooltip(
    text: String,
    modifier: Modifier = Modifier,
    tint: Color? = null,
) {
    val spec = LocalUcmasSpec.current
    Row(
        modifier = modifier
            .background(
                tint ?: spec.primary.copy(alpha = 0.14f),
                RoundedCornerShape(UcmasDimens.radiusSm),
            )
            .padding(horizontal = UcmasDimens.spaceMd, vertical = UcmasDimens.spaceXs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        androidx.compose.material3.Icon(
            imageVector = UcmasIcons.Sparkle,
            contentDescription = null,
            tint = tint ?: spec.primary,
            modifier = Modifier.size(14.dp),
        )
        Spacer(modifier = Modifier.width(UcmasDimens.spaceXs))
        Text(
            text = text,
            style = androidx.compose.material3.MaterialTheme.typography.labelMedium,
            color = spec.textPrimary,
        )
    }
}
