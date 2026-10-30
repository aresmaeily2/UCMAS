package ir.abacus.kids.ui.parent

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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import ir.abacus.kids.ui.abacus.toPersianDigits

/**
 * دروازه بخش والد (PARENT-01 / PRIV-01): پین ۴ تا ۸ رقمی + چالش ریاضی بزرگسال.
 * کودک نمی‌تواند با لمس اتفاقی به گزارش یا حذف داده برسد.
 */
@Composable
fun ParentGateScreen(
    credentialStore: ParentCredentialStore,
    onUnlocked: () -> Unit,
    onCancel: () -> Unit,
) {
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
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = stringResource(R.string.parent_gate_title),
            style = MaterialTheme.typography.headlineMedium,
        )
        Text(
            text = if (isSetup) {
                stringResource(R.string.parent_gate_setup_subtitle)
            } else {
                stringResource(R.string.parent_gate_enter_subtitle)
            },
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(top = 8.dp),
        )
        Spacer(modifier = Modifier.height(18.dp))

        OutlinedTextField(
            value = pin,
            onValueChange = { pin = it.filter { ch -> ch.isDigit() }.take(ParentCredentialStore.MAX_PIN_LENGTH) },
            label = { Text(stringResource(R.string.parent_gate_pin_label)) },
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
        )
        if (isSetup) {
            OutlinedTextField(
                value = confirmPin,
                onValueChange = { confirmPin = it.filter { ch -> ch.isDigit() }.take(ParentCredentialStore.MAX_PIN_LENGTH) },
                label = { Text(stringResource(R.string.parent_gate_pin_confirm_label)) },
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp),
                singleLine = true,
            )
        }

        Spacer(modifier = Modifier.height(18.dp))
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(stringResource(R.string.parent_gate_challenge_label), fontWeight = FontWeight.SemiBold)
                Text(challenge.value.questionFa, fontSize = 22.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 6.dp))
                OutlinedTextField(
                    value = challengeAnswer,
                    onValueChange = { challengeAnswer = it.filter { ch -> ch.isDigit() }.take(4) },
                    label = { Text(stringResource(R.string.parent_gate_answer_label)) },
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    singleLine = true,
                )
            }
        }

        errorFa?.let {
            Text(text = it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 10.dp))
        }

        Spacer(modifier = Modifier.height(18.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(onClick = onCancel, modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.common_cancel))
            }
            Button(
                onClick = {
                    val answer = challengeAnswer.toIntOrNull()
                    if (answer == null || answer != challenge.value.answer) {
                        errorFa = challengeErrorFa
                        challenge.value = AdultChallengeGenerator.generate()
                        challengeAnswer = ""
                        return@Button
                    }
                    if (isSetup) {
                        if (pin.length < ParentCredentialStore.MIN_PIN_LENGTH) {
                            errorFa = pinLengthErrorFa
                            return@Button
                        }
                        if (pin != confirmPin) {
                            errorFa = pinMismatchErrorFa
                            return@Button
                        }
                        credentialStore.savePin(pin)
                    } else if (credentialStore.isLockedOut()) {
                        // محدودیت تلاش ناموفق (SEC-02): پیام شفاف بدون افشای جزئیات
                        errorFa = context.getString(
                            R.string.parent_gate_error_locked,
                            credentialStore.remainingLockoutSeconds().toPersianDigits(),
                        )
                        pin = ""
                        return@Button
                    } else if (!credentialStore.verifyPin(pin)) {
                        errorFa = if (credentialStore.isLockedOut()) pinLockedErrorFa else pinWrongErrorFa
                        pin = ""
                        return@Button
                    }
                    onUnlocked()
                },
                modifier = Modifier.weight(1f),
            ) {
                Text(if (isSetup) setupButtonFa else enterButtonFa)
            }
        }
    }
}
