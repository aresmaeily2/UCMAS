# DESIGN-SYSTEM — سیستم طراحی UCMAS (مرجع فنی)

تک‌منبع حقیقت توکن‌ها و اجزای مشترک. هر تغییر بصری آینده باید از همین مدارها عبور کند.

## ۱) لایه‌های سیستم

| لایه | فایل | محتوا |
|---|---|---|
| رنگ | `ui/theme/ThemeSpec.kt` | `UcmasThemeSpec` — شش تم کامل (۶۲ توکن رنگ هر کدام): پس‌زمینهٔ محیطی، پالت M3، معنایی، پالت چرتکه، ماسکات، پیش‌نمایش |
| نقش‌های M3 | `ThemeSpec.toColorScheme()` | نگاشت صریح همهٔ نقش‌های Material3 از توکن‌های تم |
| تایپ | `ui/theme/Type.kt` | Vazirmatn (۴ وزن) + Lalezar؛ `ucmasTypography(fontScale)`؛ **جدید:** `UcmasNumericType.display/stat/math` |
| بُعد | `ui/design/Dimens.kt` (**جدید**) | `UcmasDimens` — فاصله (2xs…3xl)، شعاع (Xs…Hero)، سایه (Sm…Xl)، هدف لمس ۴۸dp، اندازه‌های ثابت |
| حرکت | `ui/theme/Motion.kt` | منحنی‌ها + مدت‌ها + `adaptive(reduceMotion)` |
| شکل | `ui/theme/Theme.kt` | `UcmasShapes` (M3 Shapes پنج‌مرحله‌ای) |
| اجزا | `ui/design/Components.kt` + `ui/design/StateComponents.kt` (**جدید**) | کتابخانهٔ زیر |

## ۲) تایپوگرافی — نقش‌های نام‌دار

| نقش مأموریت (§1.3) | پیاده‌سازی |
|---|---|
| Display | `displayLarge/Medium/Small` (لاله‌زار 46/38/32sp) |
| Page Title | `headlineSmall/Medium/Large` |
| Section Title | `titleLarge/Medium/Small` (Vazirmatn Bold/SemiBold) |
| Body | `bodyLarge/Medium/Small` (Vazirmatn) |
| Caption | `labelSmall/Medium` |
| Button | `labelLarge` + `UcmasGradientButton(fontSizeSp)` |
| Numerical Display | `UcmasNumericType.display/stat(fontScale)` (**جدید**) |
| Mathematical Content | `UcmasNumericType.math(fontScale)` (**جدید**) |

مقیاس فونت کودک (fontScale از پروفایل: 1.0/1.1/1.25) در خود تابع bake می‌شود؛ چیپ‌های آمار حالا هم fontScale می‌گیرند (رفع ناهماهنگی مقیاس عدد).

## ۳) کتابخانهٔ اجزا

**موجود قبلی (بازطراحی‌شده روی توکن‌ها):** `UcmasCard`، `SoftCard`، `UcmasGradientButton`، `UcmasGhostButton`، `StatChip`(+fontScale)، `StatusDot`، `BadgeChip`، `UcmasProgressTrack`، `UcmasSwitchRow`، `UcmasTextField`، `SectionHeader`، `AmbientBackground`، `CelebrationOverlay`، `MohrehMascot`، `ThemePreviewBackground`، `UcmasIcons` (۲۲ آیکون vector اختصاصی)، `InteractiveAbacusComposable`، `AbacusFitArea`.

**افزوده در این مأموریت (`ui/design/StateComponents.kt`):**

| جزء | حالت‌ها | قرارداد |
|---|---|---|
| `UcmasEmptyState` | پیام + hint + آیکون اختیاری | جایگزین حالت‌های خالی ad-hoc |
| `UcmasLoadingState` | ماسکات فکور + ۳ نقطهٔ تپنده؛ `reduceMotion` → ثابت | حرکت فقط وقتی مجاز |
| `UcmasErrorState` | پیام + `onRetry` واقعی | بدون بنر خام |
| `UcmasIconButton` | هدف لمس دقیقاً ۴۸dp؛ CD اجباری | بند ۴۸dp مأموریت |
| `UcmasDialog` | تأیید/انصراف/خرابکار (isDestructive) | جایگزین دیالوگ‌های خام |
| `UcmasBottomSheet` | دستگیره + عنوان + محتوا | `@OptIn(ExperimentalMaterial3Api)` |
| `UcmasTooltip` | حباب راهنمای کوتاه | برای پیام‌های یک‌جمله‌ای |

**اجزای آموزشی/چرتکه (مستند در SCREEN-INVENTORY):** سؤال پین‌شده، چیپ مقدار سنجاق‌شده، پنل بازخورد، گام‌های راهنما، خلاصهٔ جلسه، کی‌پد فارسی (≥48dp)، میز کار تمرین، ایستگاه مسیر، چیپ «نوع یادگیری این پاسخ» (**جدید**).

## ۴) تغییرهای توکنی این مأموریت (با ردپای diff)

1. `UcmasDimens` معرفی و در `Components.kt` اعمال شد: شعاع کارت 22→`radiusXl`، کارت نرم 20→`radiusLg`، دکمهٔ اصلی 20→`radiusLg` و ارتفاع 58→`buttonHeightLg`، Ghost 18→`radiusMd`/52→`buttonHeightMd`، چیپ آمار 16→`radiusMd`، نشان 14→`radiusSm`، آیکون‌باکس تنظیمات 12→`radiusSm`، فیلد ورودی 16→`radiusMd`، نوار پیشرفت 10→`progressHeight`.
2. `StatChip` با `UcmasNumericType.stat(fontScale)` — عدد قهرمان یکدست + مقیاس‌پذیر.
3. **اصلاح WCAG (اثبات ریاضی در ACCESSIBILITY-REPORT):** `warning` در چهار تم روشن تیره‌تر شد تا کنتراست روی `warningSoft` از 2.16–2.69 به ≥3.28 برسد: WonderGarden `DD9226→B9791D`، DreamySky `DE8F2E→BD761E`، CreativeStudio `E09A2C→B67A1B`، PremiumNature `B98A3D→A57B36`. هویت کهربایی با HSL (تنها L کم شد) حفظ شد؛ سایر قراردادهای `ThemeSpecTest` (≥3.5 روی دکمهٔ اصلی، ≥7 متن اصلی، آلفا، تمایز) دست‌نخورده.
4. بازخورد لمسی چرتکه: فشرده‌شدن 0.92 مهرهٔ بصری هنگام لمس (فقط نمایش؛ هندسهٔ اسلات و semantics ثابت) با `indication=null` (شخصیت بصری مهره، بدون ripple عمومی).

## ۵) قواعد مصرف

- رنگ فقط از `LocalUcmasSpec.current` / `MaterialTheme.colorScheme`؛ شعاع/فاصله فقط از `UcmasDimens`؛ عدد فقط از `UcmasNumericType`؛ انیمیشن فقط از `UcmasMotion` (با گیت کاهش حرکت).
- هر جزء جدید باید حالت‌های disabled/focus/pressed خود را همان‌جا تعریف کند.
- CD فارسی اجباری برای عنصر معنادار؛ تزئینی‌ها `contentDescription = null`.
