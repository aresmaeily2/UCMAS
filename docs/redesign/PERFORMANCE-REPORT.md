# PERFORMANCE-REPORT — گزارش عملکرد (PHASE 6)

## ۱) شواهد مهندسی واقعی این مأموریت (sandbox)

| شواهد | نتیجه | مأخذ |
|---|---|---|
| Build کامل debug با همهٔ تغییرات (`assembleDebug`) | **سبز** — APK `app-debug.apk` (9.3MB) تولید شد | `work/final_build4.log` — `BUILD SUCCESSFUL in 1m 10s` |
| تست‌های JVM (:app unit شامل ۴۱ تست Robolectric + :core-domain) | **۱۶۶/۱۶۶ سبز — صفر شکست، صفر خطا** | XML نتایج `build/test-results` |
| lintDebug | **۰ خطا / ۲۸ هشدار** (بخش بزرگی UnusedResources کامپوننت‌های حالت جدید که هنوز به صفحه‌ها وصل نشده‌اند + UnusedAttribute موردانتظار localeConfig در minSdk 24) | `app/build/reports/lint-results-debug.txt` |
| محیط تست JVM | Robolectric android-all با SHA1 راستی‌آزمایی‌شده از mirror (چون Maven Central این IP را 429 می‌کند)؛ پرچم‌های `-P` اختیاری — CI بدون پرچم رفتار پیش‌فرض دارد | `app/build.gradle.kts` (کامنت)، `work/fakehome/.m2` |
| Build پایه قبل از تغییرات (0baa666) | JVM: زیرمجموعهٔ غیر-Robolectric سبز؛ assemble متوقف به‌دلیل نبود jlink در JRE sandbox → با JDK کامل Temurin 21 حل شد (محیطی، نه کد) | `baseline_build3.log` |

**هیچ شاخصی از این جدول به‌عنوان معیار runtime مأموریت (P95/fps/frame metrics) جعل نشده است.**

## ۲) شاخص‌های runtime مأموریت — وضعیت صادقانه

| شاخص مأموریت | هدف | وضعیت | دلیل |
|---|---|---|---|
| P95 بازخورد اولیه UI ≤100ms | PASS لازم | **BLOCKED** | فاقد شبیه‌ساز/دستگاه (`/dev/kvm` غایب)؛ اجرای اپ ممکن نیست |
| روانی انیمیشن 60fps | هدف | **BLOCKED** | همان |
| فریم‌های کند <1% (>32ms) | هدف | **BLOCKED** | همان |
| Crash صفر در سناریوهای پذیرش | صفر | **BLOCKED** | سناریوی runtime قابل اجرا نیست |
| ANR صفر | صفر | **BLOCKED** | همان |

## ۳) تحلیل استاتیک هزینهٔ تغییرها روی عملکرد (اثبات کد)

- گذر صفحه‌ها: یک `Crossfade` با مدت 260ms و منحنی توکن‌محور — تنها در تغییر وضعیت ناوبری؛ حین گذر دو لایه موقتاً رندر می‌شوند (هزینهٔ یک‌بار در هر جابه‌جایی، نه در فریم‌های idle).
- بازخورد مهره: `animateFloatAsState` واحد در هر مهره هنگام press (تنها مهرهٔ لمس‌شده)؛ بدون recomposition سراسری — scale فقط روی Box بصری.
- `AnimatedContent/InfiniteTransition`های محیطی قبلی بدون تغییر؛ انیمیشن تکرارشوندهٔ جدیدی افزوده نشد (نقطه‌های LoadingState با `delay(420)` حلقوی سبک و فقط در صفحهٔ بارگذاری؛ در reduceMotion حلقوی وجود ندارد).
- چرخهٔ نقطهٔ بارگذاری: 3 tick/ثانیه یک state عددی — ناچیز؛ و در reduceMotion کاملاً حذف.

## ۴) پیشنهاد سنجش پس از رفع زیرساخت

اجرای یک instrumentation سبک با `gfxinfo framestats` روی میز کار چرتکه (P95 متد `onTouch` تا تغییر اولین فریم) و تست‌های موجود `AbacusTouchPathPerfTest` روی دستگاه هدف — سناریوی دقیق در docs/testing موجود است و پس از فراهم‌شدن emulator/device قابل اجرای بی‌تغییر کد است.
