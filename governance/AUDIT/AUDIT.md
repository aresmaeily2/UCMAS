# گزارش ممیزی اولیه مستندات و ترمیم کد

تاریخ ممیزی: 2026-10-28 | اجرا پیش از هر کامیت طبق مرحله ۱ دستور کارفرما

## ۱. مدارک دریافتی و وضعیت خواندن

| سند | وضعیت | نتیجه مطالعه |
|---|---|---|
| `01-PRD-Abacus-Learning-App.docx` | سالم و کامل خوانده شد | ۱۵ نیازمندی (FR-01..FR-15)، محدوده MVP، اصول UX کودک، طرح پایلوت |
| `02-TSD-Abacus-Learning-App.docx` | سالم و کامل خوانده شد | معماری لایه‌ای، مدل داده اولیه، قرارداد محتوا، قرارداد چرتکه، راهبرد sync |
| `03-Learning-Specification-Abacus-App.docx` | سالم و کامل خوانده شد | نقشه مهارت L0..L7، ساختار درس، طبقه‌بندی خطا، قواعد موتور تطبیقی |
| `04-Development-Backlog-Abacus-App.xlsx` | سالم و کامل خوانده شد | ۲۷ تسک (DISC-01..REL-01) با وابستگی و اولویت |
| `UCMAS.txt` (و ۴ کپی یکسان «Pasted Content») | **متن دارای خرابی ساختاری** | سند پیاده‌سازی قبلی حاوی ~۱۰ قطعه کد Kotlin/Gradle/JSON |

نکته: چهار فایل «Pasted Content» با md5 یکسان، همان سند `UCMAS.txt` با تفاوت line-ending (CRLF/LF) هستند؛ مبنای کار فقط `UCMAS.txt` قرار گرفت.

نکته صداقت: بخش ابتدایی `UCMAS.txt` ادعا می‌کند «این نشست به شل/کامپایلر متصل نیست». این ادعا در محیط فعلی **نادرست** است (شل و Gradle در دسترس بودند)؛ از محتوای فنی سند استفاده شد و بخش ادعایی نادیده گرفته شد.

## ۲. خرابی‌های شناسایی‌شده در کد سند و نحوه ترمیم

کد داخل سند عیناً کپی نشد؛ بر اساس «قصد فنی» بازسازی و کامپایل شد. فهرست دقیق الگوهای خرابی:

| # | الگوی خرابی | مثال | ترمیم |
|---|---|---|---|
| 1 | حذف `_` از شناسه‌ها | `DEFAULTRODCOUNT`, `MIGRATION12`, `L3FIVECOMPLEMENTS` | بازگرداندن underscore: `DEFAULT_ROD_COUNT`, `MIGRATION_1_2`, `L3_FIVE_COMPLEMENTS` |
| 2 | حذف `*/` از کامنت‌ها | ` /` انتهای بلوک | بازسازی `*/` و `/**` |
| 3 | حذف عملگر `*` | `total += rod.digitValue  multiplier` | `total += rod.digitValue * multiplier` (و `multiplier *= 10L`، `24 * 60 * 60 * 1000L` و…) |
| 4 | حذف ستاره SQL | `SELECT  FROM childprofiles` | `SELECT * FROM child_profiles` |
| 5 | import ناقص | `import ir.abacus.kids.domain.model.` | `import …model.*` (سپس صریح‌سازی کامل imports) |
| 6 | `Long.MAXVALUE` | — | `Long.MAX_VALUE` |
| 7 | نام تابع تست با فاصله بدون بک‌تیک | `fun roundTrip conversion…()` | بک‌تیک: `` fun `roundTrip conversion…`() `` |
| 8 | نام فایل/شناسه بدون underscore | `mvpcurriculumv1.json`, `lessonl0v1` | `mvp_curriculum_v1.json`, `lesson_l0_v1` |
| 9 | مقایسه `Long?` با `Long` | `nextReviewDueAtEpochMs <= nowEpochMs` | `(… ?: Long.MAX_VALUE) <= nowEpochMs` |

## ۳. تناقض‌های مستندات و تصمیم فنی

| تناقض | اسناد | تصمیم (ثبت در DECISIONS.md) |
|---|---|---|
| ADR-02 می‌گوید «Kotlin 2.0 + Hilt + DataStore» ولی Gradle سند با `composeOptions kotlinCompilerExtensionVersion` (الگوی 1.9) نوشته شده و Hilt/DataStore در وابستگی‌ها نیست | UCMAS.txt بخش ۳.۱ و ۲ | **ADR-07/08:** نسخه‌بندی یکدست Kotlin 1.9.24 + AGP 8.4.2 + Compose BOM 2024.06.00 + compiler 1.5.14؛ DI دستی؛ بدون DataStore (تنظیمات روی Entity پروفایل). نیازمندی حذف نشد — حالت ساده‌تر همان نیازها را پوشش داد. |
| درخت پروژه سند «L0 تا L5» را وعده می‌دهد ولی JSON فقط درس L0 و L3 دارد | UCMAS.txt بخش ۳ و ۸ | درس‌های L1، L2، L4، L5 با کلید پاسخ قابل راستی‌آزمایی اضافه شد؛ L6/L7 صریحاً خارج از محتوای MVP ثبت شد. |
| «LearningRepository/SyncManager/RtlTheme/LessonScreen/LessonViewModel» در درخت پروژه هستند ولی کد آن‌ها در سند وجود ندارد | UCMAS.txt بخش ۳ | به‌طور کامل و واقعی پیاده‌سازی شد (بدون placeholder). |
| جدول‌های Room سند با نام‌های بدون underscore (`childprofiles`) ولی migration SQL روی همان نام‌ها | UCMAS.txt بخش ۶ | نام‌ها به snake_case استاندارد (`child_profiles`) یکدست شد؛ migration متناسب اصلاح و schema v2 خروجی گرفته شد. |

## ۴. ایرادهای فنی سند که در پیاده‌سازی رفع شدند

1. **مقایسه nullable:** در `AdaptiveEngine` مقایسه `nextReviewDueAtEpochMs <= nowEpochMs` کامپایل نمی‌شد (بند ۹ جدول بالا).
2. **آزمون تشخیصی بدون اتصال به شروع:** سند آزمون تشخیصی را تعریف کرده بود ولی هیچ منطقی برای «تعیین نقطه شروع» نداشت؛ در `LessonViewModel` پیاده شد (۳ پاس درست → شروع از L3، وگرنه L0 با سیاست محافظه‌کارانه).
3. **Policy کامل نبودن درس‌ها:** تمرین‌های بدون `requiresComplement` درست، و ریسک کلید پاسخ غلط — با `CurriculumValidatorTest` کل کلیدها هنگام build راستی‌آزمایی می‌شود.
4. **حلقه بی‌پایان احتمالی `explainOperationSteps`:** نگهبان `rodIndex < rodCount` حفظ و رفتار قرض/انتقال با تست مرزی (۱۱−۴، ۴۰−۱۵، ۵۲−۳۸) تثبیت شد.

## ۵. وضعیت تأیید و محدودیت‌های صادقانه

- **متخصص آموزشی (CUR-01):** امضای نهایی وجود ندارد؛ `authorApproval.status = PILOT_READY_PENDING_FINAL_SME_SIGN_OFF` عیناً حفظ شد.
- **آستانه‌های تسلط (PILOT-01):** مقادیر `AdaptiveConfig` فرضیه اولیه است و پس از پایلوت کالیبره می‌شود.
- **سرور و کلید خارجی:** وجود ندارد؛ sync فقط به‌صورت Outbox محلی کار می‌کند (ADR-12) و هیچ ادعای همگام‌سازی واقعی ثبت نشده.
- **تست مهاجرت ۱→۲ روی دستگاه:** نیازمند Instrumentation است؛ مهاجرت پیاده‌سازی شده و schema v2 در مخزن ثبت است، ولی اجرای واقعی migration-test به اجرای شبیه‌ساز موکول شد (در STATUS ثبت است).
  - **به‌روزرسانی 2026-10-29:** این محدودیت بخشی رفع شد — آزمون واقعی `AppDatabaseMigrationTest` (Robolectric، بازسازی DDL نسخه ۱ + بازکردن با `MIGRATION_1_2` واقعی و اعتبارسنجی سخت‌گیرانه اسکیما) در CI سبز است. نسخه MigrationTestHelper روی instrumentation همچنان نیازمند شبیه‌ساز است.
- **داده ناکافی و بی‌پایان بودن پایلوت:** گزارش والد در کمتر از ۵ تمرین عمداً شاخص ساختگی نشان نمی‌دهد و کمبود را اعلام می‌کند (تست‌شده).

---

## ۶. بسته شواهد ممیزی مستقل (فاز ۱۰ @ `ee9fdcf` + تثبیت نهایی 2026-10-31 @ `6062ed8` — پایه شواهد: run #107)

این بخش، شاخص واحد و بازتولیدپذیر همه شواهد است؛ ممیز مستقل بدون اعتماد به این سند می‌تواند هر مورد را بازتولید کند.

### ۶.۱ هویت کد و PR

| مورد | مقدار |
|---|---|
| مخزن | `aresmaeily2/UCMAS` (خصوصی) |
| شاخه | `feat/ucmas-abacus-mvp` |
| پایه شواهد (آخرین run کامل) | `6062ed8` — run #107 (push، id 41108079988، هر دو جاب سبز)؛ آخرین تغییر کد: `42dec26` (فاز ۸)؛ کامیت‌های docs-only پس از آن در WORKLOG ثبت‌اند (بازتأییدی 2026-10-31) |
| PR | **#2** — باز، بدون merge تا تأیید صریح کارفرما؛ متن PR با مجموعه شواهد run #107 هماهنگ است (2026-10-31) |
| تگ ممیزی قبلی | `v0.1.0-mvp-audit` (`44681b3`) |

### ۶.۲ زنجیره CI پذیرفته‌شده برای شواهد (push runs)

| run | کامیت | نتیجه | نکته شواهد |
|---|---|---|---|
| [#107](https://github.com/aresmaeily2/UCMAS/actions/runs/41108079988) | `6062ed8` | هر دو جاب سبز | **شواهد اصلی کد (فعلی — بازتأییدی 2026-10-31 از آرتیفکت‌های واقعی):** ۹۷ تست واحد (XML: ۵۷ core-domain + ۴۰ app) + ۷/۷ instrumentation + probe صوتی اطلاعاتی ۱/۱ + ۱۳ اسکرین‌شات یکتا + APK SHA-256 `092df533785d9c17522c09c29e8d868fcb01eb5f34531507054645a9413dd2ab` (۸٬۴۸۶٬۳۹۰ بایت) + lint ۱۵ هشدار/۱ اطلاع + submission گراف وابستگی (لاگ: سه snapshot) |
| [#108](https://github.com/aresmaeily2/UCMAS/actions/runs/41108086473) | `6062ed8` | سبز | run هم‌زمان از نوع **pull_request**: فقط build-and-test سبز؛ جاب instrumentation طبق طراحی (`if: push \|\| workflow_dispatch`) `skipped` — با #107 اشتباه نشود |
| [#97](https://github.com/aresmaeily2/UCMAS/actions/runs/41095855929) | `58275a3` | هر دو جاب سبز | **شواهد اصلی کد (قبلی — تاریخی):** ۹۷ تست واحد (XML) + ۷/۷ instrumentation + probe صوتی + ۱۳ اسکرین‌شات یکتا + APK SHA-256 `1e6cb9971d8a62c878382e0796a9c82965cb0d63bfc6ab71bf1111697b74464f` (۸٬۴۸۵٬۰۶۱ بایت) + lint ۱۵ هشدار/۱ اطلاع |
| [#99](https://github.com/aresmaeily2/UCMAS/actions/runs/41098209652) | `e97baf8` | سبز | تأیید docs فاز ۷ |
| [#101](https://github.com/aresmaeily2/UCMAS/actions/runs/41100220402) | `42dec26` | سبز | فاز ۸ (hardening بکاپ؛ lint ۱۶→۱۵ هشدار) |
| [#103](https://github.com/aresmaeily2/UCMAS/actions/runs/41103959241) | `9083095` | سبز | submission گراف وابستگی (۴ snapshot پذیرفته شد — «not default branch» مستند شده) |
| [#105](https://github.com/aresmaeily2/UCMAS/actions/runs/41106587546) | `ee9fdcf` | سبز | تأیید docs فاز ۸ |

اجراهای تاریخی (#8/#11/#28/#78/#82/#84/#86/#87/#89/#91/#93/#95 و…) فقط برای کامیت‌های خودشان معتبرند و در WORKLOG با ریشه‌یابی ثبت شده‌اند.

### ۶.۳ آرتیفکت‌های ممیزی (هر run: test-results / lint-report / app-debug-apk / device-capture / instrumentation-results)

- XML نتایج آزمون (منبع اعداد) — تجزیه مستقل با پارسر XML؛ اعداد سند TESTING.md عیناً از همین XMLها است
- هش SHA-256 آرتیفکت‌های دانلودشده run #107 (فایل zip آرتیفکت — ثبت 2026-10-31، فایل کامل `SHA256SUMS-zips.txt` در بسته شواهد تحویلی ممیز):
  - `test-results.zip` = `d3f474252a8b1735cd33e292f0c08245ed79ceedd9dc56536d1a5fccb044859d`
  - `lint-report.zip` = `7342075eb5c35e6efa1bfbe6d2a40055c7ee5017932fd13a12749d8b0b892c9e`
  - `app-debug-apk.zip` = `bef0f71cc71299d4ca02efc307ea03e47c20ae3f73aa890cbca33e12b2cb0439`
  - `instrumentation-results.zip` = `6cb595ec94c7e5302fbbb067ccae1072bdb7ca7150cea54cbcb8e8890920708b`
  - `device-capture.zip` = `fde8982b6021b30e129963c692add9d19e1548da17d1dbbe82d41eafcff3cf86`
  - APK استخراج‌شده: `092df533785d9c17522c09c29e8d868fcb01eb5f34531507054645a9413dd2ab` (۸٬۴۸۶٬۳۹۰ بایت)
- گزارش lint (XML + HTML)
- APK دیباگ + SHA-256 (hash روی فایل دانلودشده از آرتیفکت محاسبه شده)
- device-capture: ۱۳ اسکرین‌شات (md5 یکتا — گارد CI) + متادیتای دستگاه + گزارش کارایی + `tts_availability.txt` (probe صوتی صادقانه)
- لاگ‌های جاب (verdictهای سخت: `INSTRUMENTATION_TESTS_OK`، `SCREENSHOTS_OK`، `NO_DUPLICATE_SCREENSHOTS`، `PERF_REPORT_OK`، `AUDIO_PROBE_REPORT_OK`)

### ۶.۴ دستور بازتولید از clone تمیز

```bash
git clone https://github.com/aresmaeily2/UCMAS.git && cd UCMAS
git checkout feat/ucmas-abacus-mvp   # سپس کامیت هدف (پایه شواهد فعلی: 6062ed8)
./gradlew :core-domain:test          # ۵۷ تست، ۰ شکست
./gradlew testDebugUnitTest          # ۴۰ تست، ۰ شکست
./gradlew lintDebug                  # ۰ خطا، ۱۵ هشدار، ۱ اطلاع
./gradlew assembleDebug              # APK — SHA-256 را با artifact run #107 مقایسه کنید
# instrumentation روی شبیه‌ساز (KVM): طبق .github/workflows/android-ci.yml (API 30، pixel_5)
```

بازتولید JVM بدون Android SDK (فقط دامنه — ثبت واقعی 2026-10-31): کامپایل core-domain با kotlinc 1.9.24 + اجرای JUnit4 روی کلون تمیز `6062ed8` → `OK (57 tests)`.

هیچ مرحله‌ای به cache محلی، فایل خارج از مخزن یا تعامل دستی وابسته نیست (build از clone تمیز — الگوی ثابت CI).

### ۶.۵ وضعیت بندهای دستور ۱۲مرحله‌ای در لحظه بسته شواهد

| مرحله | وضعیت | محل شواهد |
|---|---|---|
| ۰–۶ | ✅ تکمیل (با چرخه‌های CI صادقانه) | WORKLOG فازهای ۰–۶ |
| ۷ (رشته‌ها + FR-13) | ✅ تکمیل؛ FR-14/L6-L7 نیازمند تأیید کارفرما | WORKLOG فاز ۷، ADR-14/15 |
| ۸ (زنجیره تأمین) | ✅ تکمیل؛ R8 به گیت فاز ۱۲؛ اسکن مخزن‌سطحی پس از merge به main فعال می‌شود | SECURITY-REVIEW §۴.۲ |
| ۹ (پایلوت + متخصص) | 🔴 **مسدود — انسانی**: امضای متخصص چرتکه (CUR-01) و پایلوت با کودکان واقعی ممکن نیست تا کارفرما متخصص/دستگاه تأمین کند؛ **بدون این مرحله انتشار عمومی ممنوع است** | KNOWN_LIMITATIONS L-5/L-8 |
| ۱۰ (بسته شواهد) | ✅ همین سند (§۶) | — |
| ۱۱ (ممیزی مستقل) | 🟡 در انتظار ممیز انسانی/بیرونی — همه مدارک آماده بازبینی مستقل است (§۶.۴) | این سند |
| ۱۲ (Release) | 🔴 **مسدود — نیازمند تأیید صریح کارفرما** + تکمیل ۹ و ۱۱؛ R8/امضا/آزمون ارتقا در همین گیت انجام می‌شود | RELEASE-READINESS §۳ |
