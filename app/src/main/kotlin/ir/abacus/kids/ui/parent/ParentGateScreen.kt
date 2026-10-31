package ir.abacus.kids.ui.parent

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.abacus.kids.R
import ir.abacus.kids.data.repository.AdultChallengeGenerator
import ir.abacus.kids.data.repository.ParentCredentialStore
import ir.abacus.kids.ui.design.SoftCard
import ir.abacus.kids.ui.design.UcmasCard
import ir.abacus.kids.ui.design.UcmasGhostButton
import ir.abacus.kids.ui.design.UcmasGradientButton
import ir.abacus.kids.ui.design.UcmasIcons
import ir.abacus.kids.ui.design.UcmasTextField
import ir.abacus.kids.ui.abacus.toPersianDigits
import ir.abacus.kids.ui.theme.Lalezar
import ir.abacus.kids.ui.theme.LocalUcmasSpec

/**
 * دروازه بخش والد (PARENT-01 / PRIV-01): پین ۴ تا ۸ رقمی + چالش ریاضی بزرگسال.
 * کودک نمی‌تواند با لمس اتفاقی به گزارش یا حذف داده برسد.
 *
 * بازطراحی P0: هویت بصری «فضای بزرگسال» — سپر و قفل، کارت چالش با عدد نمایشی
 * و بنر خطای شفاف. قرارداد آزمون‌ها (لیبل‌های پین/تکرار پین/پاسخ و ارقام لاتین
 * چالش) دقیقاً حفظ شده است.
 */
@Composable
fun ParentGateScreen(
    credentialStore: ParentCredentialStore,
    onUnlocked: () -> Unit,
    onCancel: () -> Unit,
) {
    val spec = LocalUcmasSpec.current
    var pin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var challenge = remember { mutableStateOf(AdultChallengeGenerator.generate()) }
    var challengeAnswer by remember { mutableStateOf("") }
    var errorFa by remember { mutableStateOf<String?>(null) }

    val isSetup = !credentialStore.isPinConfigured()
    val context = LocalContext.current
    val challengeErrorFa = stringResource(R.string.parent_gate_error_challenge)
    val pinLengthErrorFa = stringResource(R.string.parent_gate_error_pin_length)
    val pinMismatchErrorFa = stringResource(R.string.parent_gate_error_pin_mismatch)
    val pinLockedErrorFa = stringResource(R.string.parent_gate_error_pin_locked)
    val pinWrongErrorFa = stringResource(R.string.parent_gate_error_pin_wrong)
    val setupButtonFa = stringResource(R.string.parent_gate_setup_button)
    val enterButtonFa = stringResource(R.string.parent_gate_enter_button)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            // فشرده‌سازی عمودی: دکمه تأیید باید حتی با کیبورد باز (viewport کوچک‌شده IME)
            // در دسترس لمس بماند — درس ایمنی از run #115
            .padding(horizontal = 22.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        // ── سربرگ فضای بزرگسال (فشرده) ──
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Surface(
                color = spec.primarySoft,
                shape = RoundedCornerShape(16.dp),
            ) {
                Box(modifier = Modifier.padding(9.dp)) {
                    androidx.compose.material3.Icon(
                        imageVector = UcmasIcons.Shield,
                        contentDescription = null,
                        tint = spec.primary,
                        modifier = Modifier.size(26.dp),
                    )
                }
            }
            Text(
                text = stringResource(R.string.parent_gate_title),
                style = MaterialTheme.typography.headlineSmall,
                color = spec.textPrimary,
                modifier = Modifier.padding(top = 7.dp),
            )
            Text(
                text = if (isSetup) {
                    stringResource(R.string.parent_gate_setup_subtitle)
                } else {
                    stringResource(R.string.parent_gate_enter_subtitle)
                },
                style = MaterialTheme.typography.bodyMedium,
                color = spec.textSecondary,
                modifier = Modifier.padding(top = 4.dp),
            )
            Text(
                text = stringResource(R.string.parent_gate_security_note),
                style = MaterialTheme.typography.bodySmall,
                color = spec.textFaint,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
        Spacer(modifier = Modifier.height(12.dp))

        UcmasTextField(
            value = pin,
            onValueChange = { pin = it.filter { ch -> ch.isDigit() }.take(ParentCredentialStore.MAX_PIN_LENGTH) },
            label = stringResource(R.string.parent_gate_pin_label),
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            modifier = Modifier.fillMaxWidth(),
        )
        if (isSetup) {
            UcmasTextField(
                value = confirmPin,
                onValueChange = { confirmPin = it.filter { ch -> ch.isDigit() }.take(ParentCredentialStore.MAX_PIN_LENGTH) },
                label = stringResource(R.string.parent_gate_pin_confirm_label),
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
            )
        }

        Spacer(modifier = Modifier.height(10.dp))
        SoftCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    androidx.compose.material3.Icon(
                        imageVector = UcmasIcons.Lock,
                        contentDescription = null,
                        tint = spec.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        stringResource(R.string.parent_gate_challenge_label),
                        style = MaterialTheme.typography.titleSmall,
                        color = spec.textPrimary,
                    )
                }
                Text(
                    challenge.value.questionFa,
                    fontFamily = Lalezar,
                    fontSize = 22.sp,
                    color = spec.textPrimary,
                    modifier = Modifier.padding(top = 4.dp),
                )
                UcmasTextField(
                    value = challengeAnswer,
                    onValueChange = { challengeAnswer = it.filter { ch -> ch.isDigit() }.take(4) },
                    label = stringResource(R.string.parent_gate_answer_label),
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                )
            }
        }

        errorFa?.let {
            Surface(
                color = spec.errorSoft,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(12.dp)) {
                    androidx.compose.material3.Icon(
                        imageVector = UcmasIcons.Close,
                        contentDescription = null,
                        tint = spec.error,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = it,
                        color = spec.error,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            UcmasGhostButton(
                text = stringResource(R.string.common_cancel),
                onClick = onCancel,
                modifier = Modifier.weight(1f),
            )
            UcmasGradientButton(
                text = if (isSetup) setupButtonFa else enterButtonFa,
                onClick = {
                    val answer = challengeAnswer.toIntOrNull()
                    if (answer == null || answer != challenge.value.answer) {
                        errorFa = challengeErrorFa
                        challenge.value = AdultChallengeGenerator.generate()
                        challengeAnswer = ""
                        return@UcmasGradientButton
                    }
                    if (isSetup) {
                        if (pin.length < ParentCredentialStore.MIN_PIN_LENGTH) {
                            errorFa = pinLengthErrorFa
                            return@UcmasGradientButton
                        }
                        if (pin != confirmPin) {
                            errorFa = pinMismatchErrorFa
                            return@UcmasGradientButton
                        }
                        credentialStore.savePin(pin)
                    } else if (credentialStore.isLockedOut()) {
                        // محدودیت تلاش ناموفق (SEC-02): پیام شفاف بدون افشای جزئیات
                        errorFa = context.getString(
                            R.string.parent_gate_error_locked,
                            credentialStore.remainingLockoutSeconds().toPersianDigits(),
                        )
                        pin = ""
                        return@UcmasGradientButton
                    } else if (!credentialStore.verifyPin(pin)) {
                        errorFa = if (credentialStore.isLockedOut()) pinLockedErrorFa else pinWrongErrorFa
                        pin = ""
                        return@UcmasGradientButton
                    }
                    onUnlocked()
                },
                modifier = Modifier.weight(1f),
            )
        }
    }
}
