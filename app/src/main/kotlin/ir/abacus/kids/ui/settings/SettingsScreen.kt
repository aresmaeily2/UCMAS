package ir.abacus.kids.ui.settings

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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.abacus.kids.R
import ir.abacus.kids.data.local.ChildProfileEntity
import ir.abacus.kids.data.repository.LearningRepository
import kotlinx.coroutines.launch

/**
 * تنظیمات دسترس‌پذیری و ترجیحات (AND-02 / FR-01):
 * کاهش حرکت، صوت، اندازه متن — همه روی پروفایل واقعی ذخیره می‌شود.
 */
@Composable
fun SettingsScreen(
    profile: ChildProfileEntity,
    repository: LearningRepository,
    onBack: () -> Unit,
) {
    var reduceMotion by remember { mutableStateOf(profile.reduceMotion) }
    var audioEnabled by remember { mutableStateOf(profile.audioEnabled) }
    var fontScale by remember { mutableStateOf(profile.fontScale) }
    var savedNote by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
    ) {
        Text(stringResource(R.string.settings_title), style = MaterialTheme.typography.headlineMedium, fontSize = 24.sp)
        Text(
            stringResource(R.string.settings_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(top = 4.dp),
        )
        Spacer(modifier = Modifier.height(16.dp))

        SettingsSwitchRow(
            title = stringResource(R.string.settings_reduce_motion),
            subtitle = stringResource(R.string.settings_reduce_motion_desc),
            checked = reduceMotion,
            onCheckedChange = { reduceMotion = it },
        )
        SettingsSwitchRow(
            title = stringResource(R.string.settings_audio),
            subtitle = stringResource(R.string.settings_audio_desc),
            checked = audioEnabled,
            onCheckedChange = { audioEnabled = it },
        )

        Spacer(modifier = Modifier.height(14.dp))
        Text(stringResource(R.string.settings_font_size), fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
        listOf(
            1.0f to stringResource(R.string.settings_font_normal),
            1.1f to stringResource(R.string.settings_font_large),
            1.25f to stringResource(R.string.settings_font_xlarge),
        ).forEach { (scale, label) ->
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (fontScale == scale) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                    else MaterialTheme.colorScheme.surfaceVariant,
                ),
                onClick = { fontScale = scale },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 3.dp),
            ) {
                Row(modifier = Modifier.padding(14.dp)) {
                    Text(label, fontSize = 16.sp * scale, fontWeight = FontWeight.Medium)
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))
        Button(
            onClick = {
                val updated = profile.copy(
                    reduceMotion = reduceMotion,
                    audioEnabled = audioEnabled,
                    fontScale = fontScale,
                )
                savedNote = context.getString(R.string.settings_saving)
                scope.launch {
                    try {
                        repository.updateProfileSettings(updated, System.currentTimeMillis())
                        savedNote = context.getString(R.string.settings_saved)
                    } catch (e: Exception) {
                        savedNote = context.getString(R.string.settings_save_failed, e.message ?: "")
                    }
                }
            },
            modifier = Modifier.fillMaxWidth(),
        ) { Text(stringResource(R.string.settings_save_button)) }

        savedNote?.let {
            Text(it, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 8.dp))
        }

        Spacer(modifier = Modifier.height(18.dp))
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(stringResource(R.string.settings_privacy_title), fontWeight = FontWeight.Bold)
                Text(
                    stringResource(R.string.privacy_note),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        Button(onClick = onBack, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.common_back)) }
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Card(modifier = Modifier.padding(vertical = 4.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.SemiBold)
                Text(subtitle, style = MaterialTheme.typography.bodyMedium)
            }
            Switch(checked = checked, onCheckedChange = onCheckedChange)
        }
    }
}
