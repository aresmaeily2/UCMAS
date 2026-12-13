package ir.abacus.kids.ui.design

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ir.abacus.kids.R
import ir.abacus.kids.ui.theme.Lalezar
import ir.abacus.kids.ui.theme.LocalUcmasSpec

/** برچسب آزمون کارت جایگزین صوتی. */
const val VOICE_FALLBACK_TEST_TAG = "voice_fallback_notice"

/**
 * WS4 (G15، بند ۴D مأموریت — «سکوت نامرئی ممنوع»): وقتی صدای فارسی در دسترس نیست
 * (یا راهنمای صوتی خاموش است و تمرین شنیداری است)، کودک یک پیام ملایم + متن جایگزین
 * موجود («گوینده در دسترس نیست؛ صورت نوشتاری سؤال را استفاده کن.») می‌بیند و اگر
 * [writtenText] داده شود، صورت نوشتاری آنچه قرار بود شنیده شود هم بزرگ نمایش داده می‌شود.
 *
 * @param voiceDisabled true یعنی والد صدا را خاموش کرده است (پیام ملایم متفاوت).
 */
@Composable
fun VoiceFallbackNotice(
    modifier: Modifier = Modifier,
    writtenText: String? = null,
    voiceDisabled: Boolean = false,
) {
    val spec = LocalUcmasSpec.current
    SoftCard(
        color = spec.warningSoft,
        modifier = modifier
            .fillMaxWidth()
            .testTag(VOICE_FALLBACK_TEST_TAG),
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = UcmasIcons.Sound,
                    contentDescription = null,
                    tint = spec.warning,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(
                        if (voiceDisabled) R.string.voice_fallback_gentle_disabled else R.string.voice_fallback_gentle,
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = spec.textPrimary,
                )
            }
            // متن جایگزین موجود اپ (پیش‌تر بلااستفاده بود — lint UnusedResources)
            Text(
                text = stringResource(R.string.physical_voice_unavailable),
                style = MaterialTheme.typography.bodySmall,
                color = spec.textSecondary,
                modifier = Modifier.padding(top = 4.dp),
            )
            if (!writtenText.isNullOrBlank()) {
                Text(
                    text = stringResource(R.string.voice_fallback_written, writtenText),
                    style = MaterialTheme.typography.headlineSmall,
                    fontFamily = Lalezar,
                    color = spec.textPrimary,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
        }
    }
}
