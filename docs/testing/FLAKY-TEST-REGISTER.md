# ثبت‌نام آزمون‌های Flaky — سوییتهٔ Instrumentation (به‌روزشده ۲۰۲۶-۱۱-۱۲)

> محدودهٔ داده: لاگ‌های محلی runs #231…#265 + لاگ‌های متعهدشدهٔ [`docs/reports/evidence/run-265-closeout/`](../reports/evidence/run-265-closeout/README.md).
> قاعدهٔ طبقه‌بندی: «flaky» فقط وقتی ثبت می‌شود که **همین کد** حداقل یک بار سبز و یک بار قرمز شده باشد
> (re-run همان SHA یا SHAهای هم‌کدِ پشت‌سرهم) — نه صرفِ شکست پراکنده.

## ۱) جدول اصلی

| # | آزمون (کلاس) | Runهای شکست‌خورده | Runهای موفق مجدد (کد یکسان/هم‌ارز) | پیام / شاهد RAW | علت احتمالی | وضعیت نهایی |
|---|---|---|---|---|---|---|
| F-1 | `t05_parentGateRejectsWrongPin` (`JourneyInstrumentedTest`) | #265 attempt 1 (`2fef487`، 18:19:52 UTC) | **#265 attempt 2 (همان SHA، re-run بدون تغییر کد)** — `OK (18 tests)` | `Error in t05_parentGateRejectsWrongPin` + `java.lang.AssertionError: متن یافت نشد: برای ورود، پین را وارد کنید.` (پنجرهٔ `waitText` ۳۰ثانیه؛ درخت UI چاپ شد) | جست‌وجوی متن روی صفحهٔ گیت پین پس از مسیرِ t04→t05 در بوت سرد شبیه‌ساز؛ ناوبری/انیمیشنِ لایهٔ کلیدواژه یا کارت پین در پنجرهٔ ۳۰ثانیه‌ای نیفتاده. فقط ۱ رخداد در ۶ اجرای اخیر | `ACCEPTED RISK` — فلگی تأییدشده با re-run؛ پایش در اجراهای بعدی؛ تثبیت‌سازی (reset ناوبری بین آزمون‌ها) به بک‌لاگ مالک (بدون تضعیف تست) |
| F-2 | `a01_physicalPractice_fullJourneyWithRetryPauseResume`, `a02_physicalPractice_earlyExitSavesPartialSession`, `d01_adventurePath_currentNodeAndRealLessonStart`, `e01_journeyProgressAfterRealLessonCompletion_withBadges` (`P0R2InstrumentedTest`) | #241 (`2972123`) · #259 (`cbb6278`) · #263 (`e143dae`) | #249 (`a5dbed3`) · #255 (`2f33dd1`) · #261 (`3b38a82` — فقط تغییر CI، کد اپ یکسان) · **#265-att2 (`2fef487`)** — کد اپِ #263 و #265 یکسان است (فقط SHA256SUMS عوض شده بود) | `Error in a01/a02/d01/e01` + `متن یافت نشد: آفرین! درست بود` و `کلیک «مسیر ماجراجویی» پس از 3 تلاش اثر نکرد` (گزیدهٔ RAW: `excerpt-run263-p0r2-flaky.txt`) | وابستگی ترتیبی/حالتی در جریان «تمرین فیزیکی» (کلیک بالادستی ننشسته و کارت بازخورد ظاهر نشده) + زمان‌بندی شبیه‌ساز تحت بار CI؛ شکست‌ها همیشه دسته‌ای (۴تا) می‌آیند نه تکی | `ACCEPTED RISK` — فلگی ثبت‌شده؛ ۴ از ۷ اجرای اخیر کاملاً سبز؛ تثبیت‌سازی (حالت تمیز بین آزمون‌های P0R2 + افزایش پایداری کلیک) در بک‌لاگ مالک؛ حذف/skip/کوتاه‌کردن انتظارها ممنوع |
| F-3 | `t01_touchTargets_min48dp_noOverlap_inBounds_fourScreenSizes`, `t02_touchValueCorrectness_andRapidTaps_fourScreenSizes` (`AbacusTouchTargetTest`) | #231 (`c686f2c`) · #241 · #243 (`9c222ac`) · #245 (`e777c64`) · #247 (`dcf3bbd`) — هر ۵ پیوسته | #249، #255، #261، #265-att2 — **۴ سبز پیوسته** پس از `a5dbed3` | تاریخی: `هدف لمسی <۴۸dp در tiny-480x800@240: 48.0x14.7dp` و `مقدار ۴ را نشان نداد`؛ #247: `No node found … in scrollable container` | **flaky نبود — باگ هندسی واقعی**: مرز semantics بریده‌شده با viewport اسکرول به‌عنوان «مرئی» خوانده می‌شد؛ ریشه‌یابی و رفع در `dcf3bbd`+`a5dbed3` (معیار beadFullyVisible: بدون برش + داخل viewport؛ fail-fast به‌جای کلیک خاموش) | `FIXED` — شاهد پس از رفع: در لاگ **attempt 1** از #265 (دیاگِ شکستِ flaky t05) گزارش ماشینی TOUCH-REPORT دو صفحه base/small شامل `VERDICT … overlap=none inBounds=all clickable=25 PASS` با تطبیق compact چاپ شده (چون مسیر موفقِ attempt 2 dump چاپ نمی‌کند، شاهد ماشینی در بلوک تشخیصی att1 است؛ گیت t01 در att2 درون `OK (18 tests)` سبز شده است) |

## ۲) رخدادهای غیر-flaky که نباید با flaky اشتباه شوند (برای جلوگیری از طبقه‌بندی غلط)

| Run | SHA | رخداد | ماهیت | تکلیف |
|---|---|---|---|---|
| #251 | `fed7250` | `INSTRUMENTATION_RESULT: shortMsg=Process crashed.` میانهٔ سوییته؛ آرتیفکت به‌دلیل quota در دسترس نیست | کرش فرایند اپ (محیط/حافظه شبیه‌ساز) — re-run همان SHA هرگز انجام نشد | `ACCEPTED RISK` — تک‌رخداد؛ از #255 به بعد ۴ اجرا سبز؛ در صورت تکرار: اضافه‌کردن `adb shell dumpsys meminfo` به شواهد |
| #253 | `9d37345` | `:app:compileDebugKotlin FAILED` | **رگرسیون کامپایل واقعی** — CI درست کار کرد و باگ را گرفت | `FIXED` — در `2f33dd1` (همان روز) رفع شد |

## ۳) جمع‌بندی آماری (۶ اجرای اخیر سوییتهٔ ۱۸تایی: #249، #255، #261، #263، #265-att1/att2)

- سبز کامل: ۴ از ۶ اجرا (#249، #255، #261، #265-att2).
- شکست‌های ثبت‌شده همه از دو خانوادهٔ F-1/F-2 (متنی/ناوبری) بودند — هیچ شکستِ هندسی (F-3) پس از رفع باقی نمانده است.
- سیاست حاکمیتی: طبق `governance/QUALITY_GATES.md`، آزمون flaky **حذف/skip/تضعیف نمی‌شود**؛
  تثبیت‌سازی در سطح ناوبری/حالت آزمون انجام می‌شود و هر re-run سبز باید با «attempt قبلی قرمز» در گزارش ذکر شود
  (الگوی همین سند و `FINAL-CI-EVIDENCE.md` §۳).
