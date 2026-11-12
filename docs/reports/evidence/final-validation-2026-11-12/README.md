# بستهٔ شواهد اعتبارسنجی نهایی — ۲۰۲۶-۱۱-۱۲ (مأموریت «اصلاح، اعتبارسنجی و آماده‌سازی»)

> جمع‌آوری: ۲۰۲۶-۱۱-۱۲، ساعت ~۰۹:۱۰–۰۹:۳۵ UTC · روش: دانلود مستقیم آرشیو لاگ جاب از API گیت‌هاب
> (`GET /repos/aresmaeily2/UCMAS/actions/jobs/{job_id}/logs`، curl با redirect) و استخراج برش‌های
> زمان‌دار از همان فایل خام. مکمل دو بستهٔ قبلی: [`run-265-closeout`](../run-265-closeout/README.md) و
> [`run-269-postcloseout`](../run-269-postcloseout/README.md) — هیچ فایلی از آن‌ها تغییر نکرده است.

## ۱) نقشهٔ فایل‌ها

| فایل | Run / جاب | محتوا |
|---|---|---|
| `run-275-instrumentation-compile-error.log` | #275-att1 (`85a9d7d`)، job `instrumentation` (id 130980573720) | **لاگ کامل خطای کامپایل Kotlin** — `:app:compileDebugAndroidTestKotlin FAILED` با پیام دقیق `P0R2InstrumentedTest.kt:247:50 Returns are not allowed for functions with expression body` (L304) و `BUILD FAILED in 5m 4s` (L520) |
| `run-287-instrumentation-final-sha-green.log` | #287 (`861f593` — SHA نهایی)، job `instrumentation` (id 131013588673) | **لاگ کامل سبزِ SHA نهایی** — `OK (18 tests)` (L713/717، `Time: 367.972`) + هر پنج گیت سبز |
| `excerpt-run275-kotlin-compile-error.txt` | از لاگ #275 | برش خطوط کلیدی خطای کامپایل با شمارهٔ خط و timestamp |
| `excerpt-run277-att2-tests-green-gate-red.txt` | #277-att2 (`100aacd`) | اثبات «۱۸/۱۸ سبز ولی جاب قرمز فقط با گیت یکپارچگی شواهد» (`DUPLICATE_SCREENSHOTS`) — ریشهٔ F-4 |
| `excerpt-run287-final-sha-green-gates.txt` | از لاگ #287 | برش هر پنج گیت + `OK (18 tests)` روی SHA نهایی |
| `excerpt-run287-upload-quota-failures-both-jobs.txt` | #287 هر دو جاب | ۵ پیام صریح `##[error]Failed to CreateArtifact: Artifact storage quota has been hit` — اثبات شکست آپلود با وجود step-conclusion «success» (اثر `continue-on-error`) |
| `gate-verification-runs-279-281-283-285-287.txt` | پنج اجرای متوالی سبز | بازرسی مستقل گیت‌ها با grep روی لاگ خام هر اجرا — همهٔ گیت‌ها + `OK (18 tests)` در هر پنج اجرا |
| `excerpt-run289-f2-recurrence.txt` | #289-att1 (dispatch تشخیصی، `861f593`) | ۱۴/۱۸ — بازگشت متناوب F-2 (a01/a02/d01/e01) روی **باینری ثابت** (همان SHA سبزِ #287)؛ **صفر SUBMIT-TRACE** (ارسال به اپ نرسید) + سبزی گیت هندسی `TOUCH-REPORT: VERDICT … PASS` و پروب صوت |
| `excerpt-run290-repeat-check.txt` | #290 (dispatch تشخیصی، همان SHA) | سنجش تکرارپذیری: **۱۸/۱۸ + هر ۵ گیت سبز** — شکست #289 متناوب/محیطی است نه تکرارپذیر |
| `artifact-status-runs-279-287.json.txt` | #279…#287 | ثبت صادقانه: **صفر آرتیفکت واقعی** (API `artifacts.total_count=0`) با وجود step-conclusion «success» برای گام‌های آپلود |
| `SHA256SUMS.txt` | — | هش SHA-256 تک‌تک فایل‌های همین بسته |

## ۲) ردیف‌های تعیین‌کنندهٔ مأموریت (کدام شواهد، کدام ادعا)

| ادعای مأموریت | شاهد در این بسته |
|---|---|
| «خطای کامپایل Kotlin در Run #275» | L304–L520 لاگ #275 — خطای دقیق، فایل/خط/ستون دقیق (`P0R2InstrumentedTest.kt:247:50`) |
| «رفع خطا و کامپایل سبز» | `OK (18 tests)` در #279/#281/#283/#285/#287 (ساخت androidTest پس از `100aacd` در همه سبز) |
| «SUBMIT-TRACE: received=88/999» | برش `excerpt-run273-submit-trace-smoking-gun.txt` در بستهٔ [`run-269-postcloseout`](../run-269-postcloseout/README.md) — `received==stateTyped` یعنی state اپ با ارسال هم‌خوان؛ ناهم‌خوانی از کلیک مضاعفِ ناشی از اسنپ‌شات کهنهٔ UiAutomator بود |
| «هر ۱۸ تست در دو اجرای مستقل» | پنج اجرای متوالی سبز در `gate-verification…` (#279 روی کد، #287 روی SHA نهایی؛ کد #281…#285 همان محتوای کد) |
| «وضعیت artifact صادقانه» | `artifact-status…json.txt` (صفر آرتیفکت) + ۵ پیام quota در `excerpt…quota…` |
| «هیچ تضعیفی در تست‌ها» | در گزارش مأموریت: شمار `@Test` (۱۸ مسیر اصلی + ۱ پروب) و شمار assertion (۶۸→۶۸) بین `2fef487` و `861f593` ثابت؛ صفر `@Ignore`/skip |

## ۳) هش‌ها

مانیفست `SHA256SUMS.txt` این بسته با `sha256sum -c` خودبازپویی می‌شود؛ هش هر فایل در همان
لحظهٔ جمع‌آوری محاسبه و در گزارش مأموریت (`docs/reports/MISSION-VALIDATION-REPORT-2026-11-12.md`)
ارجاع داده شده است.
