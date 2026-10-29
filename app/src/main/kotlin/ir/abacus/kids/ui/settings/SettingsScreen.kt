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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
    ) {
        Text("تنظیمات", style = MaterialTheme.typography.headlineMedium, fontSize = 24.sp)
        Text(
            "این تنظیمات روی تجربه کودک بلافاصله اعمال و ذخیره می‌شود.",
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(top = 4.dp),
        )
        Spacer(modifier = Modifier.height(16.dp))

        SettingsSwitchRow(
            title = "کاهش حرکت",
            subtitle = "انیمیشن مهره‌ها بدون حرکت نرم نمایش داده می‌شود (مناسب حساسیت به حرکت).",
            checked = reduceMotion,
            onCheckedChange = { reduceMotion = it },
        )
        SettingsSwitchRow(
            title = "راهنمای صوتی",
            subtitle = "فعال بودن صدا برای توضیح درس‌ها (پخش خودکار صوت پس از MVP فعال می‌شود).",
            checked = audioEnabled,
            onCheckedChange = { audioEnabled = it },
        )

        Spacer(modifier = Modifier.height(14.dp))
        Text("اندازه متن", fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
        listOf(1.0f to "عادی", 1.1f to "بزرگ", 1.25f to "بزرگ‌تر").forEach { (scale, label) ->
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
                savedNote = "در حال ذخیره…"
                scope.launch {
                    try {
                        repository.updateProfileSettings(updated, System.currentTimeMillis())
                        savedNote = "تنظیمات ذخیره شد."
                    } catch (e: Exception) {
                        savedNote = "ذخیره ناموفق بود: ${e.message}"
                    }
                }
            },
            modifier = Modifier.fillMaxWidth(),
        ) { Text("ذخیره تنظیمات") }

        savedNote?.let {
            Text(it, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 8.dp))
        }

        Spacer(modifier = Modifier.height(18.dp))
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text("حریم خصوصی", fontWeight = FontWeight.Bold)
                Text(
                    "داده‌های کودک (تمرین‌ها، پیشرفت و تنظیمات) فقط در پایگاه داده محلی همین دستگاه ذخیره می‌شود. " +
                        "هیچ داده‌ای به سرور ارسال نمی‌شود و از بخش والدین قابل خروجی‌گیری یا حذف کامل است.",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        Button(onClick = onBack, modifier = Modifier.fillMaxWidth()) { Text("بازگشت") }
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
