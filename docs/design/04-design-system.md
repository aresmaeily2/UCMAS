# Design System UCMAS — سند فنی پیاده‌سازی (مرحله C مأموریت P0)

> معماری واقعی کد. هر توکن/جزء اینجا فقط یک منبع حقیقت دارد.

## ۱. معماری لایه‌ها

```
app/src/main/kotlin/ir/abacus/kids/ui/
├── theme/                    ← لایه توکن (Design Tokens)
│   ├── ThemeSpec.kt          ← UcmasThemeSpec: ۳۰+ توکن رنگ × ۶ تم + toColorScheme()
│   ├── Theme.kt              ← UcmasTheme composable + LocalUcmasSpec + Shapes + نوار وضعیت
│   ├── Type.kt               ← فونت‌ها (Vazirmatn/Lalezar) + ucmasTypography(fontScale)
│   └── Motion.kt             ← UcmasMotion: منحنی‌ها، مدت‌ها، گیت reduceMotion
├── design/                   ← کتابخانه اجزا (Component Library)
│   ├── Mascot.kt             ← شخصیت «مهره» (Canvas وکتوری، ۵ حالت احساسی)
│   ├── UcmasIcons.kt         ← ۱۸ آیکون اختصاصی (ImageVector، شبکه ۲۴dp)
│   ├── AmbientBackground.kt  ← لایه تجربه محیطی (گرادیان + تزئین موضوعی تم)
│   ├── Components.kt         ← UcmasCard/SoftCard/GradientButton/GhostButton/StatChip/
│   │                            BadgeChip/ProgressTrack/SwitchRow/TextField/SectionHeader
│   └── Celebration.kt        ← جشن ستاره‌ای موفقیت (gated با reduceMotion)
└── <screen>/                 ← صفحه‌ها: فقط ترکیب اجزا؛ رنگ/فونت هاردکرد ممنوع
```

## ۲. Design Tokens (رنگ)

**منبع:** `UcmasThemeSpec` — هر تم ۳۰+ توکن:
`bgTop/bgBottom` (گرادیان محیطی) • `decorA/B/C` (تزئین) • `primary/onPrimary/primarySoft` •
`secondary/onSecondary/secondarySoft` • `tertiary` • `surface/surfaceHigh/surfaceBorder` •
`textPrimary/textSecondary/textFaint` • `success/error/warning (+on/soft)` •
پالت چرتکه `abacusFrame/FrameTop/Rod/Beam/Label/heavenBead(+Active)/earthBead(+Active)` •
پالت ماسکات `mascotBody/BodyDark/Blush/Sprout` • پیش‌نمایش `previewA/B/C` •
`isDark` + `decoration: DecorationStyle` (GARDEN/SKY/SPACE/STUDIO/NATURE/CONTRAST).

دسترسی: `LocalUcmasSpec.current` (CompositionLocal). تبدیل به Material3:
`spec.toColorScheme()` — همه نقش‌های M3 صریحاً از توکن‌ها پر می‌شوند (شامل surfaceContainer*).

## ۳. Theme Management

- ۶ تم در `UcmasThemes`؛ تم پیش‌فرض = `WonderGardenTheme`.
- انتخاب کاربر: `ChildProfileEntity.themeId` (Room v3، مهاجرت MIGRATION_2_3 با DEFAULT 'wonder_garden').
- اعمال: `MainActivity` → `UcmasTheme(themeSpec = themeById(profile.themeId), fontScale = profile.fontScale)`.
- تغییر تم از تنظیمات → ذخیره در Room → `onProfileUpdated` → recompose سراسری بلافاصله (روی همه صفحه‌ها نمایش داده می‌شود، نه فقط تنظیمات).
- نوار وضعیت/ناوبری هم‌رنگ تم + آیکون‌های روشن/تیره خودکار (`isAppearanceLightStatusBars`).
- مقدار ناموجود/آینده → `themeById` به پیش‌فرض برمی‌گردد (بدون کرش).

## ۴. Typography Tokens

`ucmasTypography(fontScale: Float)` → Typography کامل M3؛ همه صفحه‌ها از
`MaterialTheme.typography` استفاده می‌کنند (بدون ضرب دستی sp — الگوی قدیمی حذف شد).
فونت‌های باندل‌شده با مجوز OFL: `res/font/vazirmatn_{regular,medium,semibold,bold}.ttf` + `lalezar.ttf`
(اسناد مجوز: `docs/design/fonts/`).

## ۵. Shape / Elevation / Spacing

- Shapes: 10/14/20/26/32dp (xs→xl) در `UcmasShapes`.
- Elevation: کارت ۳dp (سایه‌های رنگ‌ته‌دار `0x33203A2A`)، کارت جشن ۸dp، دکمه گرادیانی با کانتینر گرادیان.
- Spacing: شبکه ۴dp؛ پدینگ صفحه ۲۰–۲۸dp، کارت ۱۴–۱۸dp، فاصله بخش‌ها ۱۴–۱۶dp.

## ۶. Background System

`AmbientBackground(reduceMotion)` در ریشه `MainActivity` زیر همه صفحات:
گرادیان عمودی `bgTop→bgBottom` + ۴ لکه نور نرم + ۱۰ عنصر تزئینی کوچکِ مخصوص
زبان تم (شکوفه/ابر/ستاره چهارپر/حلقه-مثلث-مربع/برگ) با seed ثابت (چیدمان پایدار
بین recomposeها). چرخه شناوری ۱۶s؛ با `reduceMotion=true` فاز ثابت می‌شود (بدون تایمر).
تم CONTRAST بدون هیچ تزئینی (الزام دسترس‌پذیری).

## ۷. Motion Tokens

`UcmasMotion`: منحنی‌های EasingStandard/Exit/Playful/Ambient، مدت‌های
۹۰/۱۸۰/۲۶۰/۳۲۰/۹۰۰/۱۶۰۰۰ms و تابع گیت `adaptive(reduceMotion)` → tween یا snap.
هر انیمیشن اپ (مهره، جشن، دکمه، پس‌زمینه، ماسکات) از این توکن‌ها تغذیه می‌شود.

## ۸. Component Library — وضعیت‌های پشتیبانی‌شده

| جزء | حالت‌ها |
|---|---|
| UcmasGradientButton | enabled/disabled (گرادیان→سطح نرم + قاب)، pressed scale ۰٫۹۷، ارتفاع/فونت پارامتری |
| UcmasGhostButton | رنگ محتوا پارامتری (خطا/ثانویه/اصلی)، pressed scale |
| UcmasCard / SoftCard | سطح/قاب/برجستگی، محتوای ColumnScope |
| UcmasSwitchRow | آیکون اختصاصی + سوئیچ رنگ‌شده تم |
| UcmasProgressTrack | انیمیشن تغییر مقدار، ارتفاع پارامتری |
| StatChip / BadgeChip / StatusDot | رنگ از توکن، حالت کسب‌شده/قفل |
| MohrehMascot | ۵ mood، اندازه دلخواه، tint تم، شناوری اختیاری |
| CelebrationOverlay | یک‌بار اجرا با trigger، رنگ از تم، خاموش در reduceMotion |
| UcmasTextField | قاب/فوکوس/کرسر رنگ تم؛ لیبل‌های قراردادی آزمون حفظ شده |

## ۹. Accessibility Tokens

- کنتراست: تست خودکار `ThemeSpecTest` — متن اصلی/زمینه ≥۷، متن روی دکمه اصلی ≥۳٫۵ در هر ۶ تم.
- هدف لمسی: دکمه‌ها ≥۵۲dp، کارت‌های انتخاب ۴۶dp+آیکون، مهره‌ها ۵۴×۴۴dp.
- TalkBack: همه CDهای فارسی قبلی حفظ شد (`سؤال:…`، `مقدار فعلی چرتکه…`، وضعیت مهره‌ها، `selected` گروه سنی).
- کاهش حرکت: گیت سراسری واقعی (رفع شکاف ممیزی G7) — چرتکه/جشن/پس‌زمینه/ماسکات.
- تم High Contrast: بدون تزئین، حاشیه‌های تیره، حداکثر خوانایی.
- متن‌های آموزشی حداقل ۱۴sp پایه با ضریب مقیاس پروفایل.

## ۱۰. Performance

- هیچ بیت‌مپ/تصویر جدیدی اضافه نشد؛ ماسکات/پس‌زمینه/آیکون‌ها وکتور و draw-in-place هستند.
- چیدمان تزئینات با seed ثابت → بدون تخصیص در هر فریم؛ جشن ۹۰۰ms یک‌بار اجرا و می‌ایستد.
- فونت‌ها ۴ وزن Vazirmatn + ۱ Lalezar (≈۵۹۰KB مجموع) → APK از 8.49MB به 9.04MB (debug).
- انیمیشن‌های چرخه‌ای فقط infiniteTransition سبک (float) هستند؛ روی دستگاه ضعیف با reduceMotion قابل خاموش‌کردن کامل.
