package ir.abacus.kids.ui.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ir.abacus.kids.R
import ir.abacus.kids.ui.design.MascotMood
import ir.abacus.kids.ui.design.MohrehMascot
import ir.abacus.kids.ui.design.UcmasGradientButton
import ir.abacus.kids.ui.design.UcmasIcons
import ir.abacus.kids.ui.design.UcmasTextField
import ir.abacus.kids.ui.design.UcmasCard
import ir.abacus.kids.domain.model.AgeBand
import ir.abacus.kids.ui.abacus.toPersianDigits
import ir.abacus.kids.ui.theme.LocalUcmasSpec

/**
 * ایجاد پروفایل کودک توسط والد (FR-01): کمینه‌سازی داده — فقط نام مستعار اختیاری
 * و گروه سنی تقریبی؛ تاریخ تولد و نام واقعی گرفته نمی‌شود (PRIV-01).
 *
 * بازطراحی P0: خوش‌آمد گرم با ماسکات «مهره»، کارت‌های گروه سنی با آیکون و
 * نشان انتخاب واضح، و دکمه اصلی گرادیانی — با حفظ کامل قراردادهای semantics
 * (انتخاب‌شدگی برای TalkBack) که آزمون‌های instrumentation به آن وابسته‌اند.
 */
@Composable
fun OnboardingScreen(
    onCreateProfile: (nickname: String, ageBand: AgeBand) -> Unit,
) {
    val spec = LocalUcmasSpec.current
    var nickname by remember { mutableStateOf("") }
    var selectedAgeBand by remember { mutableStateOf<AgeBand?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 28.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        // ── قهرمان ورود: ماسکات «مهره» با جوانه رشد ──
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth(),
        ) {
            MohrehMascot(mood = MascotMood.HAPPY, size = 120.dp)
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = stringResource(R.string.onboarding_title),
                style = MaterialTheme.typography.headlineSmall,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                color = spec.textPrimary,
            )
            Text(
                text = stringResource(R.string.onboarding_subtitle),
                style = MaterialTheme.typography.bodyLarge,
                color = spec.textSecondary,
                modifier = Modifier.padding(top = 8.dp, bottom = 4.dp),
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        UcmasTextField(
            value = nickname,
            onValueChange = { nickname = it.take(20) },
            label = stringResource(R.string.onboarding_nickname_label),
            modifier = Modifier.fillMaxWidth(),
            supportingText = {
                Text(
                    stringResource(R.string.onboarding_nickname_support),
                    style = MaterialTheme.typography.bodySmall,
                    color = spec.textFaint,
                )
            },
        )

        Spacer(modifier = Modifier.height(18.dp))
        Text(
            stringResource(R.string.onboarding_ageband_label),
            fontWeight = FontWeight.SemiBold,
            style = MaterialTheme.typography.titleMedium,
            color = spec.textPrimary,
        )
        Spacer(modifier = Modifier.height(8.dp))

        AgeBand.entries.forEach { band ->
            val isSelected = selectedAgeBand == band
            AgeBandCard(
                band = band,
                isSelected = isSelected,
                onClick = { selectedAgeBand = band },
            )
        }

        Spacer(modifier = Modifier.height(22.dp))
        val canCreate = selectedAgeBand != null
        UcmasGradientButton(
            text = stringResource(R.string.onboarding_create_button),
            onClick = { selectedAgeBand?.let { onCreateProfile(nickname.trim(), it) } },
            enabled = canCreate,
        )
        Spacer(modifier = Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            androidx.compose.material3.Icon(
                imageVector = UcmasIcons.Leaf,
                contentDescription = null,
                tint = spec.mascotSprout,
                modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = stringResource(R.string.onboarding_consent_note),
                style = MaterialTheme.typography.bodyMedium,
                color = spec.textSecondary,
            )
        }
    }
}

@Composable
private fun AgeBandCard(
    band: AgeBand,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val spec = LocalUcmasSpec.current
    UcmasCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        containerColor = if (isSelected) spec.primarySoft else MaterialTheme.colorScheme.surface,
        borderColor = if (isSelected) spec.primary else null,
        elevation = if (isSelected) 4.dp else 2.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .androidClickable(onClick)
                // حالت انتخاب باید روی همان گره لمس‌پذیر باشد تا در درخت semantics ادغام‌شده
                // هم‌زمان با متن کارت دیده شود (TalkBack + قطعیت آزمون instrumentation)
                .semantics { selected = isSelected },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .background(if (isSelected) spec.primary.copy(alpha = 0.16f) else spec.primarySoft, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = when (band) {
                        AgeBand.AGE_4_6 -> "۴"
                        AgeBand.AGE_7_9 -> "۷"
                        AgeBand.AGE_10_12 -> "۱۰"
                    },
                    style = MaterialTheme.typography.titleLarge,
                    color = spec.primary,
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    band.labelFa,
                    style = MaterialTheme.typography.titleMedium,
                    color = spec.textPrimary,
                )
                Text(
                    stringResource(
                        R.string.onboarding_band_details,
                        band.defaultSessionMinutes.toPersianDigits(),
                        band.fontScaleMultiplier.toString().toPersianDigits(),
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = spec.textSecondary,
                )
            }
            if (isSelected) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .background(spec.primary, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    androidx.compose.material3.Icon(
                        imageVector = UcmasIcons.Check,
                        contentDescription = null,
                        tint = spec.onPrimary,
                        modifier = Modifier.size(16.dp),
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .border(2.dp, spec.surfaceBorder, CircleShape),
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
        }
    }
}

/** لامسه کارت با نشانگر لمس پیش‌فرض تم (Ripple سیستم از LocalIndication) */
private fun Modifier.androidClickable(onClick: () -> Unit): Modifier =
    this.then(Modifier.clickable(onClick = onClick))
