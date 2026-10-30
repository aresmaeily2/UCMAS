package ir.abacus.kids.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import ir.abacus.kids.R
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.abacus.kids.data.local.ChildProfileEntity
import ir.abacus.kids.domain.model.SkillId
import ir.abacus.kids.ui.abacus.toPersianDigits

/**
 * صفحه خانه کودک: ورودی اصلی جلسه تمرین. همه دکمه‌ها به جریان واقعی وصل‌اند.
 */
@Composable
fun HomeScreen(
    profile: ChildProfileEntity,
    onStartLesson: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenParentSection: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(R.string.home_greeting, profile.nickname),
            style = MaterialTheme.typography.headlineMedium,
            fontSize = (28 * profile.fontScale).toInt().coerceAtLeast(28).sp,
        )
        val skillTitle = SkillId.entries.firstOrNull { it.code == profile.currentSkillId }?.titleFa
        Text(
            text = if (skillTitle != null) {
                stringResource(R.string.home_current_skill, skillTitle)
            } else {
                stringResource(R.string.home_fallback_subtitle)
            },
            style = MaterialTheme.typography.bodyLarge,
            fontSize = (17 * profile.fontScale).toInt().coerceAtLeast(17).sp,
            modifier = Modifier.padding(top = 8.dp),
        )
        Spacer(modifier = Modifier.height(32.dp))

        Button(
            onClick = onStartLesson,
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
        ) {
            Text(stringResource(R.string.home_start_lesson), fontSize = (20 * profile.fontScale).toInt().coerceAtLeast(20).sp)
        }
        Spacer(modifier = Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = onOpenSettings,
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp),
            ) {
                Text(stringResource(R.string.settings_title), fontSize = (16 * profile.fontScale).toInt().coerceAtLeast(16).sp)
            }
            OutlinedButton(
                onClick = onOpenParentSection,
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp),
            ) {
                Text(stringResource(R.string.parent_gate_title), fontSize = (16 * profile.fontScale).toInt().coerceAtLeast(16).sp)
            }
        }
        Spacer(modifier = Modifier.height(20.dp))
        Text(
            text = stringResource(R.string.home_version_footer, "0.1.0-mvp".toPersianDigits()),
            style = MaterialTheme.typography.bodyMedium,
            fontSize = 13.sp,
        )
    }
}
