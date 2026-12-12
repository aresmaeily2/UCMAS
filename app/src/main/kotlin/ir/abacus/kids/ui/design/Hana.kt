package ir.abacus.kids.ui.design

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ir.abacus.kids.R
import ir.abacus.kids.ui.theme.LocalUcmasSpec

/**
 * «هانا، معلم چرتکه» (WS4 — G22/G30): شخصیت راهنمای اپ با حالت‌های چهره مطابق
 * assets/hana/CHARACTER-BIBLE.md. تصاویر بیت‌مپ WebP در res/drawable-nodpi (۶۴۰px ارتفاع).
 *
 * قاعدهٔ لحن (Character Bible): هانا هرگز ناامید یا سرزنشگر نیست — پاسخ نادرست با حالت
 * «همدل» (EMPATHETIC) و پاسخ درست با «تشویق» (ENCOURAGING) همراه است.
 *
 * مجوز/رضایت: تصاویر بر پایهٔ عکس ارائه‌شده با رضایت والد و «فقط برای همین اپ» ساخته شده‌اند
 * (ASSET-CATALOG.md)؛ استفادهٔ بیرون از اپ مجاز نیست.
 */
enum class HanaExpression(@DrawableRes val drawableRes: Int, @StringRes val contentDescriptionRes: Int) {
    /** سلام و خوش‌آمد (خانه)، جمع‌بندی موفق */
    HAPPY(R.drawable.hana_happy, R.string.hana_cd_happy),

    /** معرفی درس/مفهوم تازه */
    CURIOUS(R.drawable.hana_curious, R.string.hana_cd_curious),

    /** انتظار برای پاسخ کودک */
    THINKING(R.drawable.hana_thinking, R.string.hana_cd_thinking),

    /** پاسخ درست، «تو می‌تونی» */
    ENCOURAGING(R.drawable.hana_encouraging, R.string.hana_cd_encouraging),

    /** پاسخ نادرست — «اشکالی ندارد، دوباره امتحان کنیم» */
    EMPATHETIC(R.drawable.hana_empathetic, R.string.hana_cd_empathetic),
}

/** برچسب آزمون مشترک برای همهٔ نمایش‌های هانا (آزمون instrumentation). */
const val HANA_TEST_TAG = "hana_mascot"

/**
 * آواتار گرد هانا (برش از بالای تصویر: کلاه، چهره، شانه‌ها) — برای سربرگ‌ها و کارت بازخورد.
 * CD فارسی هر حالت از strings.xml خوانده می‌شود (TalkBack).
 */
@Composable
fun HanaAvatar(
    expression: HanaExpression,
    size: Dp,
    modifier: Modifier = Modifier,
) {
    val spec = LocalUcmasSpec.current
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(spec.primarySoft, CircleShape)
            .border(2.dp, spec.surface, CircleShape),
        contentAlignment = Alignment.TopCenter,
    ) {
        Image(
            painter = painterResource(expression.drawableRes),
            contentDescription = stringResource(expression.contentDescriptionRes),
            contentScale = ContentScale.Crop,
            alignment = Alignment.TopCenter,
            modifier = Modifier
                .size(size)
                .testTag(HANA_TEST_TAG),
        )
    }
}

/** پرترهٔ نیم‌تنهٔ هانا (بدون برش) — برای حالت‌های خالی/معرفی بزرگ‌تر. */
@Composable
fun HanaPortrait(
    expression: HanaExpression,
    height: Dp,
    modifier: Modifier = Modifier,
) {
    Image(
        painter = painterResource(expression.drawableRes),
        contentDescription = stringResource(expression.contentDescriptionRes),
        contentScale = ContentScale.Fit,
        modifier = modifier
            .height(height)
            .testTag(HANA_TEST_TAG),
    )
}
