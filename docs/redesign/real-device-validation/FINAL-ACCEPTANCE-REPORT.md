# FINAL-ACCEPTANCE-REPORT — گزارش پذیرش نهایی (مأموریت UCMAS-P0.2 §10)

> **یادداشت به‌روزرسانی ۲۰۲۶-۱۲-۱۳:** این گزارش سند تاریخیِ زمان خودش است. ادعای «main روی `83342ff`» دیگر صادق نیست: `main` پس از ادغام PR #4 (`8630ece`) و PR #5 روی `8f675eb41fe3decfacbff8889cae7e5c82e27f2f` است. وضعیت جاری: [`governance/STATUS/STATUS.md`](../../../governance/STATUS/STATUS.md) و [`baseline/GAP-MATRIX.csv`](../../../baseline/GAP-MATRIX.csv).

**تاریخ:** 2026-11-14 · **شاخه:** `feat/p0-visual-transformation` · **کامیت گزارش‌شده:** `0c52d08` → **کامیت نهایی این مرحله:** (گیت §8 — sha در SHA256SUMS.txt) · **main محافظت‌شده:** `83342ffa` (دست‌نخورده — راستی‌آزمایی مستقل QA)

## 1. حکم نهایی

## `BLOCKED_PENDING_REAL_DEVICE_VALIDATION`

هیچ معیار runtime تأییدنشده‌ای PASS نشده است. پذیرش `PREMIUM_TRANSFORMATION_ACCEPTED` فقط پس از اجرای «بستهٔ اجرایی مالک» (DEVICE-EXECUTION-REPORT §5) و پر شدن جدول §2 با نتایج واقعی ممکن است.

## 2. جدول معیارهای مأموریت §7 — تکلیف تک‌به‌تک

| معیار | هدف | حکم | مقدار فعلی/روش | متدولوژی و دلیل حکم |
|---|---|---|---|---|
| پوشش بازطراحی صفحات | 100% | **PASS (ایستا)** | ۱۲/۱۲ مقصد با سیستم طراحی بازطراحی شده (SCREEN-INVENTORY) | تطبیق کد با فهرست مقصدهای NavGraph |
| کیفیت بصری | ≥95 | **NOT_TESTED (runtime)** — ایستا: 77/100 بازبین A (پیش از گیت) | reviews/VISUAL-REVIEW.md | رندر واقعی لازم است؛ امتیاز ایستا جایگزین آن نیست |
| کیفیت UX | ≥95 | **NOT_TESTED (runtime)** — ایستا: ≈82/100 بازبین B | reviews/UX-REVIEW.md | همان |
| کیفیت حرکت | ≥95 | **BLOCKED** | MOTION-PERFORMANCE.md | بدون دستگاه fps/P95 معنا ندارد |
| سازگاری طراحی | ≥95 | **NOT_TESTED (runtime)** — ایستا: سیستم توکن یکپارچه اثبات‌شده | بازبین A: «یک محصول واحد طراحی‌شده» | رندر لازم |
| تکمیل وظیفهٔ اصلی | ≥95% | **BLOCKED** | بستهٔ مالک | آزمون کاربر لازم؛ هیچ نتیجهٔ ساختگی ثبت نشده |
| پوشش RTL/فارسی | 100% | **PASS (ایستا)** | 100% رشته‌های UI فارسی + locales_config + RTL واقعی چرتکه | QA راستی‌آزمایی؛ رندر گلیف runtime باقی است |
| کنترل‌های تعاملی عملیاتی | 100% | **PASS (ایستا)** | ۱۶۶/۱۶۶ تست JVM قرارداد semantics؛ P0.2: دو مسیر مرده باقی (U1 48dp، U4 تأیید خروج) رفع شد | Robolectric + ممیزی ایستا؛ روی دستگاه مجدد سنجیده می‌شود |
| کنترل‌های مرده | 0 | **PASS (ایستا)** | U1/U4 رفع؛ هیچ دکمهٔ ساختگی در کد نیست | همان |
| مسدودکننده‌های بحرانی a11y | 0 | **PASS (ایستا)** | کنتراست 90/90، 48dp، selected semantics، CD | ACCESSIBILITY-VALIDATION.md؛ TalkBack runtime = BLOCKED |
| Crash در سناریوهای پذیرش | 0 | **BLOCKED** | بستهٔ مالک: `adb logcat` | نیاز به اجرا |
| ANR در سناریوهای پذیرش | 0 | **BLOCKED** | بستهٔ مالک | نیاز به اجرا |
| بازخورد تعامل P95 | ≤100ms | **BLOCKED** | بستهٔ مالک: gfxinfo framestats | TCG معتبر نیست |
| عملکرد انیمیشن | 60fps | **BLOCKED** | بستهٔ مالک | TCG معتبر نیست |
| فریم‌های >32ms | <1% | **BLOCKED** | بستهٔ مالک | TCG معتبر نیست |

## 3. آنچه این مرحله واقعاً اثبات کرد (شواهد قابل‌اتکا)
1. **۱۶۶/۱۶۶ تست JVM سبز** پس از گیت §8 (دستور §4) — XML ها: `evidence/test-results-postgate*/`.
2. **Lint 0 خطا / 23 هشدار** (28→23؛ طبقه‌بندی کامل: LINT-WARNING-CLASSIFICATION.md).
3. **ممیزی کنتراست 90/90** با متدولوژی اصلاح‌شده (D1) — `evidence/contrast-audit-final.json`.
4. **سه بازبینی مستقل** (طراحی 77/100 ایستا، UX ≈82/100 ایستا، QA زنجیرهٔ شواهد) — `reviews/`، `VISUAL-REVIEW.md`، `UX-REVIEW.md`.
5. **گیت §8:** ۸ نقص رفع شد (critical×1 + major×6 + minor×1) — DEFECT-REGISTER §1.
6. **راستی‌آزمایی مستقل QA:** main=83342ffa، شمارش diff 32فایل/2509insertions، 3 ادعای نمونهٔ اسناد MATCH — دو MISMATCH کشف و اصلاح شد (۶۶/۶۶ و «۵ رفع lint») — QA-VERIFICATION.md.

## 4. دستور دقیق اجرای شواهد (تکرارپذیر)
```bash
git fetch origin && git checkout feat/p0-visual-transformation && git rev-parse HEAD
./gradlew --no-daemon \
  -ProbolectricLocalRepo=<local-m2> -ProbolectricRepoUrl=https://maven.aliyun.com/repository/central \
  clean :app:assembleDebug :app:testDebugUnitTest :core-domain:test :app:lintDebug --console=plain
# نتیجه: BUILD SUCCESSFUL (7m13s) — 166/166 — lint 0 errors/23 warnings
sha256sum app/build/outputs/apk/debug/app-debug.apk   # = 94af77c7... (evidence/)
```
(در sandbox این مرحله، `init-script` میرور + میزبانی محلی KSP به‌دلیل 502 شدن `aliyun gradle-plugin` استفاده شد — `scripts/maven_mirror.init.gradle`؛ خروجی بیلد متأثر از آن نیست.)

## 5. یادداشت صادقانه دربارهٔ APK و بازسازی
- APK کانونی تحویل: `evidence/app-debug-94af77c7.apk` (از کامیت نهایی گیت §8، شامل ۵ فیکس پس از بازبینی).
- APK قدیمی `app-debug-c16ea7a0.apk` (کامیت ازدست‌رفتهٔ pre-recycle) اثر یتیم است — با هیچ کامیت موجودی تطبیق‌پذیر نیست و به‌عنوان شواهد کنار گذاشته شد؛ «اثبات بازسازی بایت‌به‌بایت» محقق نشد (کد از آن زمان تکامل یافته است) و ادعای کامیت 647d8ee در این راستا اصلاح می‌شود.
- XMLهای تست `work/evidence-pre` نیز یتیم‌اند؛ نسخهٔ کانونی: `evidence/test-results-postgate*/`.

## 6. مسیر پذیرش (برای مالک)
1) اجرای بستهٔ §5 در DEVICE-EXECUTION-REPORT روی دستگاه واقعی؛ 2) پر کردن ستون‌های BLOCKED/NOT_TESTED همین جدول؛ 3) اگر همگی PASS شدند → `PREMIUM_TRANSFORMATION_ACCEPTED` با پیوست اسکرین‌شات/ویدئو/گfxinfo. آستانه‌ها به هیچ عنوان کاهش نیافته‌اند.
