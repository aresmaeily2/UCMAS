# بسته شواهد ممیزی مستقل UCMAS — 2026-10-31

این بسته، شواهد خامِ قابل راستی‌آزمایی برای ممیز مستقل است. هیچ عددی در این بسته «محاسبه‌شده از حافظه» نیست؛ همگی از آرتیفکت‌های واقعی GitHub Actions استخراج شده‌اند.

## هویت مرجع

| مورد | مقدار |
|---|---|
| مخزن | `aresmaeily2/UCMAS` (خصوصی) |
| شاخه | `feat/ucmas-abacus-mvp` |
| پایه شواهد (کد) | `6062ed8c0153b669b299274487346f80b61d04b3` |
| Run کامل مرجع | **#107** — push، id `41108079988`، هر دو جاب سبز — https://github.com/aresmaeily2/UCMAS/actions/runs/41108079988 |
| Run هم‌زمان PR | #108 — pull_request، id `41108086473` — جاب instrumentation طبق طراحی `skipped` |
| کامیت docs بعدی | `35cebbe21df709a767c12231a4c245cb0601c012` — بازتأییدی در run #109 (push، هر دو جاب سبز) و #110 (pull_request) |

## خلاصه اعداد (از آرتیفکت‌های run #107)

| سنجه | مقدار | منبع |
|---|---|---|
| تست‌های core-domain (JVM) | ۵۷ تست / ۷ کلاس — ۰ شکست | `artifacts/test-results/core-domain/.../*.xml` |
| تست‌های app (testDebugUnitTest — ۳۵ Robolectric + ۵ JVM صوتی) | ۴۰ تست / ۹ کلاس — ۰ شکست | `artifacts/test-results/app/.../*.xml` |
| جمع واحد (بدون دوباره‌شماری) | **۹۷** — ۰ شکست/خطا/skip | همان XMLها |
| instrumentation (شبیه‌ساز API 30) | ۷/۷ (`OK (7 tests)`) + ۱/۱ probe صوتی اطلاعاتی | `artifacts/instrumentation-results/*.txt` |
| lint | ۰ خطا، ۱۵ هشدار (GradleDependency ۱۲، ModifierParameter ۱، MonochromeLauncherIcon ۱، OldTargetApi ۱)، ۱ اطلاع (AutoboxingStateCreation) | `artifacts/lint-report/lint-results-debug.xml` |
| APK دیباگ | ۸٬۴۸۶٬۳۹۰ بایت — SHA-256 `092df533785d9c17522c09c29e8d868fcb01eb5f34531507054645a9413dd2ab` | `artifacts/app-debug-apk/app-debug.apk` + `SHA256SUMS.txt` |
| اسکرین‌شات | ۱۳ عدد 1080×2340، همه PNG معتبر، md5 یکتا | `artifacts/device-capture/screenshots/` |
| کارایی مسیر لمس (شبیه‌ساز) | avg=28.9µs، p50=9µs، p95=14µs، max=5.14ms (هدف PRD: 100ms) | `artifacts/device-capture/reports/abacus_touch_path_emulator.txt` |
| probe صوتی (صادقانه) | `status=-1`، `engines=[]` — شبیه‌ساز CI سرویس TTS ندارد (L-2) | `artifacts/device-capture/reports/tts_availability.txt` |
| متادیتای دستگاه | Android 11 (API 30)، sdk_gphone_x86_64، x86_64، 1080×2340 @440dpi، fingerprint `RSR1.240422.006` | `artifacts/device-capture/device-metadata.txt` |

## ساختار بسته

```
run-107/
  metadata/
    run.json / jobs.json            ← متادیتای API برای run #107
    run-108.json / jobs-108.json    ← متادیتای run هم‌زمان pull_request
    artifacts.json                  ← فهرست آرتیفکت‌های #107 از API
    build-and-test-job-107.log      ← لاگ کامل جاب build (۴× BUILD SUCCESSFUL + سه snapshot گراف وابستگی)
  artifacts/
    test-results/                   ← ۱۷ XML خام آزمون (منبع شمارش)
    lint-report/                    ← lint-results-debug.xml + .html
    app-debug-apk/                  ← app-debug.apk + SHA256SUMS.txt
    instrumentation-results/        ← خروجی am instrument (هر دو فراخوانی)
    device-capture/                 ← ۱۳ اسکرین‌شات + reports + logcat + device-metadata
    raw-zips/                       ← فایل‌های zip آرتیفکت به همان‌صورت دانلود + SHA256SUMS-zips.txt
  parsed-summary.json               ← خروجی پارسر مستقل XML/PNG (اسکریپت scripts/parse_run107_evidence.py)
```

## بازتولید

1. `git clone https://github.com/aresmaeily2/UCMAS.git && cd UCMAS && git checkout 6062ed8`
2. `./gradlew :core-domain:test` → ۵۷ تست؛ `./gradlew testDebugUnitTest` → ۴۰ تست (نیازمند Android SDK)؛ `./gradlew lintDebug`؛ `./gradlew assembleDebug`
3. مقایسه SHA-256 APK با `SHA256SUMS.txt` — توجه: هش APK دیباگ بین runها ثابت نیست (timestamp در zip)؛ هش مرجع، هش آرتیفکت همان run است.
4. بازتولید JVM بدون Android SDK (انجام‌شده 2026-10-31): kotlinc 1.9.24 + JUnit4 روی کلون تمیز → `OK (57 tests)`.
5. instrumentation: طبق `.github/workflows/android-ci.yml` (جاب `instrumentation` — فقط push/workflow_dispatch، شبیه‌ساز API 30، pixel_5، KVM).

## هش zip آرتیفکت‌های #107 (به همان‌صورت دانلود از API)

```
bef0f71cc71299d4ca02efc307ea03e47c20ae3f73aa890cbca33e12b2cb0439  app-debug-apk.zip
fde8982b6021b30e129963c692add9d19e1548da17d1dbbe82d41eafcff3cf86  device-capture.zip
6cb595ec94c7e5302fbbb067ccae1072bdb7ca7150cea54cbcb8e8890920708b  instrumentation-results.zip
7342075eb5c35e6efa1bfbe6d2a40055c7ee5017932fd13a12749d8b0b892c9e  lint-report.zip
d3f474252a8b1735cd33e292f0c08245ed79ceedd9dc56536d1a5fccb044859d  test-results.zip
```
