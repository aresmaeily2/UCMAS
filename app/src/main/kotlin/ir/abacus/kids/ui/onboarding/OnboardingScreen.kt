package ir.abacus.kids.ui.onboarding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.unit.sp
import ir.abacus.kids.R
import ir.abacus.kids.domain.model.AgeBand
import ir.abacus.kids.ui.abacus.toPersianDigits

/**
 * ایجاد پروفایل کودک توسط والد (FR-01): کمینه‌سازی داده — فقط نام مستعار اختیاری
 * و گروه سنی تقریبی؛ تاریخ تولد و نام واقعی گرفته نمی‌شود (PRIV-01).
 */
@Composable
fun OnboardingScreen(
    onCreateProfile: (nickname: String, ageBand: AgeBand) -> Unit,
) {
    var nickname by remember { mutableStateOf("") }
    var selectedAgeBand by remember { mutableStateOf<AgeBand?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = stringResource(R.string.onboarding_title),
            style = MaterialTheme.typography.headlineMedium,
            fontSize = 26.sp,
        )
        Text(
            text = stringResource(R.string.onboarding_subtitle),
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(top = 8.dp),
        )
        Spacer(modifier = Modifier.height(20.dp))

        OutlinedTextField(
            value = nickname,
            onValueChange = { nickname = it.take(20) },
            label = { Text(stringResource(R.string.onboarding_nickname_label)) },
            supportingText = { Text(stringResource(R.string.onboarding_nickname_support)) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
        )

        Spacer(modifier = Modifier.height(16.dp))
        Text(stringResource(R.string.onboarding_ageband_label), fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
        Spacer(modifier = Modifier.height(8.dp))

        AgeBand.entries.forEach { band ->
            val isSelected = selectedAgeBand == band
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                    else MaterialTheme.colorScheme.surfaceVariant,
                ),
                onClick = { selectedAgeBand = band },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    // حالت انتخاب برای TalkBack (اعلان «انتخاب‌شده») و قطعیت آزمون instrumentation
                    .semantics { selected = isSelected },
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(band.labelFa, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                        Text(
                            stringResource(
                                R.string.onboarding_band_details,
                                band.defaultSessionMinutes.toPersianDigits(),
                                band.fontScaleMultiplier.toString().toPersianDigits(),
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))
        val canCreate = selectedAgeBand != null
        Button(
            onClick = { selectedAgeBand?.let { onCreateProfile(nickname.trim(), it) } },
            enabled = canCreate,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
        ) {
            Text(stringResource(R.string.onboarding_create_button), fontSize = 17.sp)
        }
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = stringResource(R.string.onboarding_consent_note),
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}
