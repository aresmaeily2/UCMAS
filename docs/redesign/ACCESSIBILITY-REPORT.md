# ACCESSIBILITY-REPORT — گزارش دسترس‌پذیری و بومی‌سازی (PHASE 5)

## ۱) کنتراست WCAG 2.1 — اثبات ریاضی (محاسبه با اسکریپت، نه خوداظهاری)

اسکریپت `scripts/contrast_audit.py` مقادیر واقعی `ThemeSpec.kt` را می‌خواند و نسبت کنتراست ۱۱ جفت معنایی × ۶ تم را محاسبه می‌کند (شمارهٔ log Williamson WCAG relative luminance). نتیجهٔ نهایی پس از اصلاح:

| جفت معنایی | هدف | نتیجه روی ۶ تم |
|---|---|---|
| textPrimary روی bgBottom / surface | ≥4.5 | **PASS ×۶** (قرارداد ≥7 در ThemeSpecTest قفل است) |
| textSecondary روی surface | ≥4.5 | **PASS ×۶** |
| textPrimary روی primarySoft | ≥4.5 | **PASS ×۶** |
| onPrimary روی primary (دکمهٔ اصلی) | ≥3.0 | **PASS ×۶** (≥3.5 در ThemeSpecTest قفل) |
| onSuccess/onError/onWarning روی رنگ خود | ≥3.0 | **PASS ×۶** |
| success/error/warning روی soft خود (کارت بازخورد) | ≥3.0 | **PASS ×۶** |

**یافته و اصلاح مستند:** ممیزی اولیه ۴ شکست واقعی پیدا کرد — `warning روی warningSoft` در چهار تم روشن با نسبت 2.16–2.69 (`work/contrast_audit.json` نسخهٔ اول). رنگ هشدار چهار تم با روش HSL (فقط کاهش L، حفظ H/S کهربایی) اصلاح شد → نسبت نهایی 3.28–3.31. **بازممیزی نهایی: ۶۶/۶۶ PASS — صفر شکست.** (diff: ThemeSpec.kt با کامنت «WCAG audit» روی هر خط تغییر)

## ۲) هدف لمس ۴۸dp

- چرتکه (حیاتی‌ترین سطح): اسلات‌های لمس با کف ۴۸dp مستقل از scale (P1-BLOCK-01) — حفظ شد؛ بازخورد جدیدِ فشرده‌شدن فقط روی مهرهٔ بصری است و **هندسهٔ اسلات را تغییر نمی‌دهد** (`requiredSize` ثابت).
- **جدید:** `UcmasIconButton` دقیقاً ۴۸dp (هدر Home)؛ `UcmasErrorState` دکمهٔ retry با `touchTargetMin`.
- دکمه‌های اصلی/ثانویه: 58dp/52dp (≥48) — توکن‌محور.
- **راستی‌آزمایی runtime روی دستگاه: BLOCKED** (بدون شبیه‌ساز) — کف‌ها در کد و در آزمون‌های instrumentation قبلی (AbacusTouchTargetTest) اثبات شده‌اند.

## ۳) TalkBack / Semantics

- همهٔ CDهای قراردادی فارسی (سؤال/مقدار چرتکه/مهره‌ها/توقف) حفظ شدند — ممیزی diff: صفر تغییر در متن CDها.
- **جدید:** `selected` semantics روی کارت‌های فونت و تم تنظیمات؛ CD فارسی دو دکمهٔ هدر Home (`home_open_settings_cd`، `home_open_parent_cd`).
- تزئین‌ها (ماسکات، پس‌زمینه) CD=null — بدون نویز TalkBack (منطبق روال قبلی).
- **تست runtime با TalkBack واقعی: BLOCKED** (بدون دستگاه).

## ۴) RTL و فارسی

- `resourceConfigurations=fa`، فونت‌های باندل Vazirmatn+Lalezar، ارقام فارسی با `toPersianDigits` در همهٔ نمایش‌ها — حفظ.
- چرتکه: `LocalLayoutDirection.Rtl` صریح — حفظ.
- **جدید:** `res/xml/locales_config.xml` + `android:localeConfig` در manifest (per-app language برای API 33+؛ برای نسخه‌های پایین‌تر بی‌اثر و بی‌ضرر).
- ارقام چرتکه با `UcmasNumericType` یکدست شدند — خوانایی عدد در اولویت، مطابق بند ۱٫۳ مأموریت.

## ۵) Reduced Motion — گیت دوبل

| سطح | رفتار |
|---|---|
| پروفایل کودک (`reduceMotion=true`) | همهٔ انیمیشن‌ها از `UcmasMotion.adaptive/snap` عبور می‌کنند — حفظ + گسترش |
| مقیاس انیمیتور سیستم = 0 | **جدید:** گذر صفحه‌ها (`ScreenCrossfade`) و نبض اسپلش هم snap/ثابت می‌شوند |
| مهرهٔ چرتکه | فشرده‌شدن لمس با `snap()` در حالت کاهش حرکت |
| جشن/پس‌زمینهٔ محیطی | مثل قبل کاملاً خاموش در حالت کاهش حرکت |

## ۶) Font Scaling

- مقیاس در `ucmasTypography(fontScale)` bake می‌شود؛ چیپ‌های آمار (جدید) و استایل‌های عددی (جدید) هم fontScale می‌گیرند.
- چیدمان‌های فشرده (compact) قبلی مانع قطع‌شدن متن در 1.25× است؛ maxLines/Ellipsis فقط روی متن ثانویه.
- **راستی‌آزمایی runtime در 1.25× روی دستگاه: BLOCKED.**

## ۷) جدول وضعیت شاخص‌های دسترس‌پذیری مأموریت

| شاخص | وضعیت | شواهد |
|---|---|---|
| کنتراست متن عادی ≥4.5:1 | **PASS** (استاتیک-ریاضی) | contrast_audit.json — 66/66 |
| کنتراست متن بزرگ ≥3:1 | **PASS** (استاتیک-ریاضی) | همان |
| Touch Target ≥48dp | **PASS** (استاتیک) + BLOCKED runtime | کد + آزمون قبلی AbacusTouchTargetTest |
| Reduced Motion 100% | **PASS** (استاتیک) + BLOCKED runtime | گیت دوبل کد |
| TalkBack / TTS واقعی | **BLOCKED** | بدون دستگاه — صادقانه ثبت |
| Font Scaling بدون قطع‌شدگی | PARTIAL — کد سازگار، runtime **BLOCKED** | — |
