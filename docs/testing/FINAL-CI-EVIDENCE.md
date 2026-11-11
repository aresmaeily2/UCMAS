# شواهد نهایی CI — Run #265 (و #266) روی SHA `2fef487`

> تاریخ ثبت: ۲۰۲۶-۱۱-۱۲ · مرجع خام: [`docs/reports/evidence/run-265-closeout/`](../reports/evidence/run-265-closeout/README.md)
> این سند جایگزین ادعای شفاهی است؛ هر گزاره با خط لاگ timestampدار در بستهٔ شواهد قابل‌بازبینی است.

## ۱) شناسه‌های اجرا

| مورد | مقدار |
|---|---|
| SHA نهایی | `2fef487309b84cf6a2d029b9bd81f3d8517df7a0` (`2fef487`) |
| شاخه | `feat/ucmas-abacus-mvp` · PR #2 (باز، بدون merge) |
| Run #265 (push) | [43074327342](https://github.com/aresmaeily2/UCMAS/actions/runs/43074327342) — `run_attempt: 2` |
| Run #266 (pull_request) | [43074337623](https://github.com/aresmaeily2/UCMAS/actions/runs/43074337623) — همان SHA |

## ۲) وضعیت مستقل هر دو Job — Run #265 (attempt 2)

| Job | نتیجه | شاهد |
|---|---|---|
| `instrumentation` | ✅ success | لاگ `run-265-attempt2-instrumentation.log` |
| `build-and-test` | ✅ success | API Jobs (`actions/runs/43074327342/jobs` → هر دو `completed/success`) |

Run #266 (pull_request — طبق طراحی workflow فقط `build-and-test`؛ instrumentation `skipped`):
`build-and-test` ✅ success — گام‌های واقعی از لاگ:

| گام | نتیجه واقعی |
|---|---|
| `:core-domain:test` | BUILD SUCCESSFUL در 1m54s |
| `:app:testDebugUnitTest` (شامل Robolectric مهاجرت‌های Room ۱→۴) | BUILD SUCCESSFUL در 1m48s |
| `:app:lintDebug` | BUILD SUCCESSFUL در 57s |
| `:app:assembleDebug` | BUILD SUCCESSFUL در 1m8s |

## ۳) نتیجهٔ ۱۸/۱۸ Instrumentation — از لاگ اصلی (نه از بج سبز)

سوییتهٔ گیت اصلی (۵ کلاس، ۱۸ `@Test`):
`JourneyInstrumentedTest` (۶) + `AbacusTouchPathPerfTest` (۱) + `P0R2InstrumentedTest` (۶) + `AbacusTouchTargetTest` (۲) + `AbacusTouchNonInteractiveTest` (۳) = **۱۸**

خطوط حکم در لاگ attempt 2 (فایل `run-265-attempt2-instrumentation.log`):

```
2026-11-11T18:38:18.1998143Z Time: 389.01
2026-11-11T18:38:18.2073375Z OK (18 tests)
2026-11-11T18:38:23.0239898Z INSTRUMENTATION_TESTS_OK
```

پروب صوتی اطلاعاتی (گیت کیفیت نیست — L-2): `OK (1 test)` در 18:38:20.

گاردهای صداقت شواهد، همگی سبز در همان لاگ:

| گارد | خط لاگ |
|---|---|
| اسکرین‌شات ≥۱۰ | `SCREENSHOTS_OK (>=10)` — ۴۲ فایل PNG واقعی pull شد (۱۰٬۱۴۴٬۳۵۶ بایت) |
| بدون فریم تکراری | `NO_DUPLICATE_SCREENSHOTS` (گیت md5) |
| گزارش کارایی لمس | `PERF_REPORT_OK` (`reports/abacus_touch_path_emulator.txt`) |
| گزارش پروب صوت | `AUDIO_PROBE_REPORT_OK` (`reports/tts_availability.txt`) |

مهم — تاریخچهٔ صادقانهٔ attemptها:

| attempt | پنجرهٔ زمانی (UTC) | نتیجه | جزئیات |
|---|---|---|---|
| 1 | 18:05 → 18:20:32 | ❌ failure | `Tests run: 18, Failures: 1` → `Error in t05_parentGateRejectsWrongPin(ir.abacus.kids.JourneyInstrumentedTest)` با `java.lang.AssertionError: متن یافت نشد: برای ورود، پین را وارد کنید.` |
| 2 (re-run، بدون تغییر کد) | 18:24 → 18:39 | ✅ success | `OK (18 tests)` + همهٔ گاردها |

پس «۱۸/۱۸ روی `2fef487`» به این معناست: attempt 2 با همان کد، کامل سبز؛ attempt 1 یک شکست flaky داشت
(ثبت‌شده در [`FLAKY-TEST-REGISTER.md`](FLAKY-TEST-REGISTER.md)). هیچ تستی حذف، skip یا تضعیف نشده است.

## ۴) خطاهای Upload و اثر `continue-on-error` — ثبت صریح

### ۴.۱) متن دقیق خطا (۷ رخداد در ۳ لاگ — هر ۵ گام آپلود)

```
##[error]Failed to CreateArtifact: Artifact storage quota has been hit. Unable to upload any new artifacts. Usage is recalculated every 6-12 hours.
```

| Run / Job | گام | آرتیفکت هدف (نام) | زمان خطا (UTC) |
|---|---|---|---|
| #265-att1 · instrumentation | Upload instrumentation results | `instrumentation-results` | 18:20:13.3255932 |
| #265-att1 · instrumentation | Upload real device screenshots + perf report | `device-capture` | 18:20:13.8315882 |
| #265-att2 · instrumentation | Upload instrumentation results | `instrumentation-results` | 18:38:44.6582041 |
| #265-att2 · instrumentation | Upload real device screenshots + perf report | `device-capture` | 18:38:45.0667516 |
| #266 · build-and-test | Upload test results | `test-results` | 18:11:10.3508104 |
| #266 · build-and-test | Upload lint report | `lint-report` | 18:11:10.6359962 |
| #266 · build-and-test | Upload debug APK (via `app-debug-apk`) | `app-debug-apk` | 18:11:10.9442050 |

(جمع: ۲ + ۲ + ۳ = ۷ رخداد، دقیقاً برابر count `grep -c 'Artifact storage quota has been hit'` روی سه لاگ بستهٔ شواهد.)

### ۴.۲) تعیین تکلیف علت — شاهد صریح داریم، quota

پیام خطا خودگویاست («Artifact storage quota has been hit») و نام گام/آرتیفکت و timestamp آن ثبت شده است؛
بنابراین نسبت‌دادن به سهمیهٔ artifact حساب، **بر پایهٔ شاهد صریح** است نه گمان. هیچ شاهدی بر عامل دیگر (مثلاً فایل بزرگ
یا مسیر نامعتبر) وجود ندارد: گام‌ها پیش از CreateArtifact مسیرها را resolve کرده و پیام سهمیه را گرفته‌اند.

### ۴.۳) اثر `continue-on-error: true` (بند ۶۰-۲۱۸ `.github/workflows/android-ci.yml`)

- هر ۵ گام آپلود `continue-on-error: true` دارند (4 گام با `if: always()`، گام APK بدون آن).
- اثر واقعی مشاهده‌شده: شکست CreateArtifact نتیجهٔ گام را `failure` کرد اما جاب را قرمز نکرد؛
  گیت‌های عملکردی (تست، اسکرین‌شات، md5، گزارش) مستقل از آپلود ارزیابی شدند و سبز ماندند.
- این تصمیم در کامنت‌های workflow و `governance/QUALITY_GATES.md` §۲ مستند است: «شکست آپلود هرگز شاهدِ سبز فرض نمی‌شود».

### ۴.۴) عوارض جانبی محیطی (برای شفافیت کامل)

- `Failed to restore gradle-home-v1|...: Cache service responded with 400` (restore) و ۸ خط
  `Failed to save cache entry ... Our services aren't available right now` (save) — همزمانی با
  **Partially degraded GitHub** آن ساعت؛ بر نتیجهٔ تست اثری نداشت (گارد مستقل سبز شد) و در لاگ ثبت است.

## ۵) وضعیت آرتیفکت‌ها — تفکیک سه‌گانهٔ الزامی

| ادعا | وضعیت | توضیح |
|---|---|---|
| ۱. تست موفق (۱۸/۱۸ روی شبیه‌ساز) | ✅ **VERIFIED** | لاگ اصلی `OK (18 tests)` + گاردهای شواهد؛ لاگ در ریپو متعهد شده و هش‌دار است |
| ۲. CI موفق (conclusion جاب‌ها) | ✅ **VERIFIED** | API: هر دو جاب `success` در #265-att2 و #266 |
| ۳. آرتیفکت ذخیره‌شده و قابل‌دانلود از این runs | ❌ **NOT SAVED** | هر ۵ آپلود با پیام صریح quota شکست خوردند؛ **صفر artifact جدید از #265/#266** — ادعای موجود نباید فرض شود |

جبران ازدست‌رفتن آرتیفکت: لاگ‌های کامل CI و گزیده‌های حکم در همین بستهٔ متنی متعهد شده‌اند
(جایگزین قابل‌قبول برای quota) + شواهد آرتیفکتی دوره‌های قبلی (`run-107`, `run-157`, artifact-backup)
در `docs/reports/evidence/` و مانیفست `LOCAL-EVIDENCE-MANIFEST-2026-11-11.md` باقی است.

## ۶) سابقهٔ نزدیک برای قضاوت پایداری (همه در بستهٔ شواهد یا `work/` محلی)

| Run | SHA | نتیجهٔ سوییتهٔ ۱۸تایی |
|---|---|---|
| #249 | `a5dbed3` | OK (18 tests) |
| #255 | `2f33dd1` | OK (18 tests) |
| #261 | `3b38a82` | OK (18 tests) |
| #263 | `e143dae` | ۴ شکست P0R2 (flaky — کد اپ با #265 یکسان) |
| #265-att1 | `2fef487` | ۱ شکست t05 (flaky) |
| #265-att2 | `2fef487` | OK (18 tests) |

جمع‌بندی: از ۶ اجرای اخیر سوییتهٔ اصلی، ۴ بار ۱۸/۱۸ کامل؛ شکست‌ها همه از جنس flaky محیطی/ترتیبی
(نه ادعای هندسی نادرست) — جدول کامل با علت احتمالی در `FLAKY-TEST-REGISTER.md`.
