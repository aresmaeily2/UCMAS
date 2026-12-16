package ir.abacus.kids.ui.settings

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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.abacus.kids.R
import ir.abacus.kids.data.local.ChildProfileEntity
import ir.abacus.kids.data.repository.LearningRepository
import ir.abacus.kids.ui.design.MascotMood
import ir.abacus.kids.ui.design.MohrehMascot
import ir.abacus.kids.ui.design.SectionHeader
import ir.abacus.kids.ui.design.SoftCard
import ir.abacus.kids.ui.design.ThemePreviewBackground
import ir.abacus.kids.ui.design.UcmasCard
import ir.abacus.kids.ui.design.UcmasGradientButton
import ir.abacus.kids.ui.design.UcmasGhostButton
import ir.abacus.kids.ui.design.UcmasIcons
import ir.abacus.kids.ui.design.UcmasSwitchRow
import ir.abacus.kids.ui.design.UcmasTextField
import ir.abacus.kids.ui.abacus.toPersianDigits
import ir.abacus.kids.ui.theme.LocalUcmasSpec
import ir.abacus.kids.ui.theme.UcmasThemes
import ir.abacus.kids.ui.theme.themeById
import kotlinx.coroutines.launch

/**
 * تنظیمات دسترس‌پذیری، یادگیری و ظاهر (AND-02 / FR-01 / بند ۴ مأموریت P0):
 * کاهش حرکت، صوت، اندازه متن و انتخاب تم شش‌گانه — همه روی پروفایل واقعی ذخیره
 * می‌شود و تم انتخابی بلافاصله روی همه صفحه‌ها (از جمله همین صفحه) اعمال می‌گردد.
 */
@Composable
fun SettingsScreen(
    profile: ChildProfileEntity,
    repository: LearningRepository,
    onProfileUpdated: (ChildProfileEntity) -> Unit,
    onBack: () -> Unit,
) {
    val spec = LocalUcmasSpec.current
    var reduceMotion by remember { mutableStateOf(profile.reduceMotion) }
    var audioEnabled by remember { mutableStateOf(profile.audioEnabled) }
    var fontScale by remember { mutableFloatStateOf(profile.fontScale) }
    var selectedThemeId by remember { mutableStateOf(profile.themeId) }
    var savedNote by remember { mutableStateOf<String?>(null) }
    var isSaved by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 18.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            MohrehMascot(mood = MascotMood.CHEER, size = 54.dp)
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    stringResource(R.string.settings_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = spec.textPrimary,
                )
                Text(
                    stringResource(R.string.settings_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = spec.textSecondary,
                )
            }
        }
        Spacer(modifier = Modifier.height(16.dp))

        // ── پروفایل کودک (نمایش فقط‌خواندنی؛ کمینه‌سازی داده PRIV-01) ──
        SectionHeader(icon = UcmasIcons.Book, title = stringResource(R.string.settings_profile_card_title))
        UcmasCard(modifier = Modifier.padding(vertical = 5.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .background(spec.primarySoft, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    MohrehMascot(mood = MascotMood.HAPPY, size = 34.dp)
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    profile.nickname,
                    style = MaterialTheme.typography.titleMedium,
                    color = spec.textPrimary,
                )
            }
        }

        // ── دسترس‌پذیری ──
        SectionHeader(icon = UcmasIcons.Wind, title = stringResource(R.string.settings_section_accessibility))
        UcmasSwitchRow(
            icon = UcmasIcons.Wind,
            title = stringResource(R.string.settings_reduce_motion),
            subtitle = stringResource(R.string.settings_reduce_motion_desc),
            checked = reduceMotion,
            onCheckedChange = { reduceMotion = it; isSaved = false },
        )

        Spacer(modifier = Modifier.height(8.dp))

        // ── یادگیری و صدا ──
        SectionHeader(icon = UcmasIcons.Sound, title = stringResource(R.string.settings_section_learning))
        UcmasSwitchRow(
            icon = UcmasIcons.Sound,
            title = stringResource(R.string.settings_audio),
            subtitle = stringResource(R.string.settings_audio_desc),
            checked = audioEnabled,
            onCheckedChange = { audioEnabled = it; isSaved = false },
        )

        Spacer(modifier = Modifier.height(8.dp))

        // ── نمایش و ظاهر ──
        SectionHeader(icon = UcmasIcons.TextSize, title = stringResource(R.string.settings_section_display))
        UcmasCard(modifier = Modifier.padding(vertical = 5.dp)) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    stringResource(R.string.settings_font_size),
                    style = MaterialTheme.typography.titleMedium,
                    color = spec.textPrimary,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        1.0f to stringResource(R.string.settings_font_normal),
                        1.1f to stringResource(R.string.settings_font_large),
                        1.25f to stringResource(R.string.settings_font_xlarge),
                    ).forEach { (scale, label) ->
                        val isSelected = fontScale == scale
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .weight(1f)
                                    .background(
                                        if (isSelected) spec.primarySoft else spec.surfaceHigh,
                                        RoundedCornerShape(14.dp),
                                    )
                                    .border(
                                        2.dp,
                                        if (isSelected) spec.primary else spec.surfaceBorder,
                                        RoundedCornerShape(14.dp),
                                    )
                                    // PHASE 5 (B-09): حالت انتخاب روی گره لمس‌پذیر همان کارت
                                    // منتشر می‌شود تا TalkBack وضعیت را اعلام کند
                                    .clickable { fontScale = scale; isSaved = false }
                                    .semantics { selected = isSelected }
                                    .padding(vertical = 10.dp),
                            ) {
                            Text(
                                "آ",
                                fontSize = (18f * scale).sp,
                                color = if (isSelected) spec.primary else spec.textSecondary,
                            )
                            Text(
                                label,
                                style = MaterialTheme.typography.labelSmall,
                                color = spec.textSecondary,
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // ── انتخاب تم شش‌گانه (بند ۴ مأموریت) ──
        SectionHeader(icon = UcmasIcons.Palette, title = stringResource(R.string.theme_section_title))
        UcmasCard(modifier = Modifier.padding(vertical = 5.dp)) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    stringResource(R.string.theme_section_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = spec.textSecondary,
                )
                Spacer(modifier = Modifier.height(10.dp))
                UcmasThemes.chunked(2).forEach { rowThemes ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(vertical = 4.dp),
                    ) {
                        rowThemes.forEach { theme ->
                            val isSelected = selectedThemeId == theme.id
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .weight(1f)
                                    .background(
                                        if (isSelected) spec.primarySoft else spec.surfaceHigh,
                                        RoundedCornerShape(16.dp),
                                    )
                                    .border(
                                        2.dp,
                                        if (isSelected) spec.primary else spec.surfaceBorder,
                                        RoundedCornerShape(16.dp),
                                    )
                                    .clickable { selectedThemeId = theme.id; isSaved = false }
                                    .semantics { selected = isSelected }
                                    .padding(8.dp),
                            ) {
                                ThemePreviewBackground(
                                    previewColors = listOf(theme.previewA, theme.previewC, theme.previewB),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp),
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (theme.isDark) {
                                        androidx.compose.material3.Icon(
                                            imageVector = UcmasIcons.Star,
                                            contentDescription = null,
                                            tint = theme.previewA,
                                            modifier = Modifier.size(12.dp),
                                        )
                                        Spacer(modifier = Modifier.width(3.dp))
                                    }
                                    Text(
                                        theme.labelFa,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = spec.textPrimary,
                                    )
                                }
                            }
                        }
                        repeat(2 - rowThemes.size) { Spacer(modifier = Modifier.weight(1f)) }
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    stringResource(R.string.settings_theme_applied_now),
                    style = MaterialTheme.typography.bodySmall,
                    color = spec.textFaint,
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        UcmasGradientButton(
            text = stringResource(R.string.settings_save_button),
            onClick = {
                val updated = profile.copy(
                    reduceMotion = reduceMotion,
                    audioEnabled = audioEnabled,
                    fontScale = fontScale,
                    themeId = selectedThemeId,
                )
                savedNote = context.getString(R.string.settings_saving)
                isSaved = false
                scope.launch {
                    try {
                        repository.updateProfileSettings(updated, System.currentTimeMillis())
                        savedNote = context.getString(R.string.settings_saved)
                        isSaved = true
                        // اعمال فوری تم/فونت در کل اپ (شامل صفحه خانه پس از بازگشت)
                        onProfileUpdated(updated)
                    } catch (e: Exception) {
                        savedNote = context.getString(R.string.settings_save_failed, e.message ?: "")
                    }
                }
            },
        )

        savedNote?.let {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp)) {
                if (isSaved) {
                    androidx.compose.material3.Icon(
                        imageVector = UcmasIcons.Check,
                        contentDescription = null,
                        tint = spec.success,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Text(
                    it,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isSaved) spec.success else spec.textSecondary,
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        SoftCard(color = spec.primarySoft, modifier = Modifier.fillMaxWidth()) {
            Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                androidx.compose.material3.Icon(
                    imageVector = UcmasIcons.Shield,
                    contentDescription = null,
                    tint = spec.primary,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        stringResource(R.string.settings_privacy_title),
                        style = MaterialTheme.typography.titleSmall,
                        color = spec.textPrimary,
                    )
                    Text(
                        stringResource(R.string.privacy_note),
                        style = MaterialTheme.typography.bodyMedium,
                        color = spec.textSecondary,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        UcmasGhostButton(
            text = stringResource(R.string.common_back),
            onClick = onBack,
            modifier = Modifier.fillMaxWidth(),
            contentColor = spec.textSecondary,
        )
        Spacer(modifier = Modifier.height(10.dp))
    }
}
