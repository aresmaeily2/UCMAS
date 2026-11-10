# گزارش آزمون بلوک اول P1 (P1-BLOCK-01-TEST-REPORT)

Agent 4 (QA/CI/Security) · به‌روزرسانی: ۲۰۲۶-۱۱-۱۰ (زنده، بدون کپی از گزارش‌های قدیمی)
پایه: SHA زنجیره بلوک `b515d1a → 95186a7 → 8f3892b → c3b2beb` (کامیت‌های docs/بازسازی پس از آن: `979dd82..960aa81`)

---

## ۱) وضعیت اجرای واقعی آزمون‌ها (به تفکیک لایه)

### ۱.۱ آزمون‌های JVM هسته دامنه (`:core-domain:test`) — VERIFIED محلی

| اجرا | محیط | نتیجه |
|---|---|---|
| HEAD `b515d1a` (بانک جدید) | kotlinc 1.9.24 + JUnit 4.13.2، jvmTarget 17، اجراگر `scripts/run_jvm_tests.sh` | **۱۵ کلاس، ۱۱۲ تست، ۰ شکست** (۱۹:۲۰ UTC) |
| پس از جابجایی docs (گروه ① بازسازی) | همان | **۱۱۲/۱۱۲ سبز** — آزمون‌های شواهد با مسیر جدید `docs/reports/evidence/` پاس شدند |
| پس از جابجایی assets (گروه ②) | همان | **۱۱۲/۱۱۲ سبز** |

پوشش: AbacusEngine (۹+۱۴ مرزی)، Adaptive (۹+۱۲+۱+۹)، بانک تمرین (۱۳ ژنراتور + ۶ تنوع/نگهبان + ۳ شواهد)، درس (۶)، تمرین فیزیکی (۹+۳ گارد)، پیشرفت (۸)، والد (۵)، همگام‌سازی (۵).

### ۱.۲ instrumentation شبیه‌ساز (CI) — وضعیت فعلی: **قرمز با ریشه مستند**

| run | SHA | نتیجه | تشخیص |
|---|---|---|---|
| #195/#196 | `cc4f5e2` | ✅ هر دو جاب سبز (۱۳/۱۳) | انکر سبز P0 |
| #197 | `6dac25e` | ۱۳/۱۳ تست OK؛ job قرمز فقط با گارد `DUPLICATE_SCREENSHOTS` | شواهد تصویری تکراری — نه شکست تست |
| #199 | `b515d1a` | **۱۳ اجرا، ۳ شکست** | e01 تأییدشده (waitText پس از «بررسی پاسخ»)؛ ۲ مورد در tail-40 نیامد (stdout آپلود نشد — سهمیه) |
| #201 | `95186a7` | **۱۳ اجرا، ۳ شکست** | dump از صفحه تمرین فیزیکی — الگوی جابه‌جا بین runها ⇒ flaky تعامل، نه رگرسیون قطعی بانک (گارد دنباله JVM سالم است) |
| #203 | `8f3892b` | شکست **کامپایل** androidTest | ۵ خطای فایل‌های جدید (member/extension API) — رفع در `c3b2beb`؛ تست‌های قدیمی اجرا نشدند |
| #205 | `c3b2beb` | در حال اجرا | شامل ۱۸ آزمون (۱۳ قبلی + ۵ هدف لمس جدید) + diag ارتقایافته |

> اصل صادقانه: تا ثبت نتیجه سبز #205، وضعیت instrumentation «شکست با ریشه مستند» است، نه سبز و نه پنهان.

### ۱.۳ گاردهای صداقت شواهد در workflow (همه فعال)

verdict تک‌خطی خودبسنده · حداقل ۱۰ اسکرین‌شات · **گارد md5 تکراری** (با چاپ نام فایل‌های متضاد) · گیت گزارش کارایی لمس (`abacus_touch_path_emulator.txt`) · probe صوتی اطلاعاتی (گیت نیست — L-2) · در شکست: خطوط شناسه‌دار آزمون‌های شکسته + origins استک + شمارش خطوط stdout + آرشیو stdout در device-capture.

## ۲) آزمون‌های جدید هدف لمس (PART 4 — اجرا در #205)

| آزمون | معیار پذیرش | ادعا |
|---|---|---|
| `AbacusTouchTargetTest.t01_touchTargets_min48dp_noOverlap_inBounds_fourScreenSizes` | A-1..A-4، A-7 | ۲۵ هدف در ۴ اندازه (1080×2340@420، 720×1280@320، 480×800@240، 1600×2560@320): ≥۴۸dp دو بُعد، بدون هم‌پوشانی زوجی، درون viewport، همه کلیک‌پذیر؛ گزارش ماشین‌خوان `files/reports/abacus-touch-targets-report.txt` + ۴ اسکرین‌شات |
| `AbacusTouchTargetTest.t02_touchValueCorrectness_andRapidTaps_fourScreenSizes` | A-5، A-6 | زنجیره مقادیر دقیق ۵→۴→۹→۴→۱۴→۱۲ در ۴ اندازه + ۵ تپ پیاپی <۱s با درستی نهایی (پرونده رویداد: نه گم، نه چندثبت) |
| `AbacusTouchNonInteractiveTest.t04a/t04b` | A-8، A-9 | interactive=false: صفر هدف لمسی مرده؛ CDها حفظ |
| `AbacusTouchNonInteractiveTest.t05` | A-9 | ۲۵/۲۵ مهره کلیک‌پذیر + CD مقدار |

## ۳) شکست‌های زیرساختی (تفکیک الزامی PART 8)

| نوع | مصداق | شواهد |
|---|---|---|
| **Artifact storage failure** | مراحل Upload (test-results/lint/apk/device-capture) در #199..#203 | خطای صریح: `Artifact storage quota has been hit. Usage is recalculated every 6-12 hours.` |
| ریشه سهمیه | مخزن خصوصی دیگر حساب (`SUCCER-COOCH`) = ۶۰ artifact / **۴۰۰MB**؛ UCMAS فقط ۵۴MB؛ سقف ۵۰۰MB | audit API ۱۹:۵۵ UTC؛ انقضای خودکار آن‌ها ۲۰۲۷-۰۱-۲۸/۲۹ |
| اثر | هیچ آپلودی (شامل stdout کامل و اسکرین‌شات‌های #199..#205) تا آزادشدن سقف ممکن نیست | — |
| گام‌های انجام‌شده در همین بلوک | `retention-days: 14` روی همه آپلودها (رشد آینده محدود)؛ آرشیو stdout داخل device-capture؛ تشخیص نام آزمون‌ها در لاگ | کامیت‌های `95186a7`، `8f3892b` |
| **در انتظار تصمیم مالک (BLOCKED)** | حذف/کاهش artifactهای مخزن دیگر (۴۰۰MB) — بدون تأیید مالک مجاز نیست | پیشنهاد: پاک‌سازی دستی از UI مخزن SUCCER-COOCH یا کاهش retention همان مخزن؛ پس از آن retry CI و آپلود کامل شواهد |
| Infrastructure (GitHub) | اختلال کش/سرویس هم‌زمان (`Our services aren't available right now`) در لاگ #199 | گذرا؛ runهای بعدی build را مستقل پاس کردند |
| Code/test failure | ۳ شکست flaky instrumentation (جزئیات در §۱.۲) | در حال ریشه‌یابی با diag #205 |

## ۴) امنیت و بهداشت مخزن (Agent 4)

- بدون secret جدید؛ توکن‌ها فقط سمت sandbox/CI-uuid خارج از مخزن؛ `.env.example` فقط placeholder (بازبینی شد).
- `permissions: contents: read` workflow (build-and-test: write برای گراف وابستگی — طبق SECURITY-REVIEW §۴.۲)؛ اکشن‌ها pin به SHA.
- بدون force-push، بدون تغییر `main`، بدون merge، بدون Release — تایید git log.
- .gitignore پوشش build/cache/IDE/env دارد (بازبینی شد — کافی).

## ۵) جمع‌بندی

| بند DoD | وضعیت |
|---|---|
| JVM کامل سبز | ✅ VERIFIED (۱۱۲/۱۱۲، دو بار پس از هر گروه بازسازی) |
| instrumentation سبز روی SHA نهایی بلوک | ⏳ در حال اجرا (#205) — تا ثبت، pending |
| آپلود شواهد کامل | 🚫 BLOCKED (سهمیه حساب — تصمیم مالک) |
| آزمون‌های قدیمی نشکسته | ۱۳/۱۳ در #197 OK روی `6dac25e`؛ وضعیت فعلی flaky ۳تایی در حال تشخیص |
| گزارش نهایی پس از #205 | به‌روزرسانی می‌شود — بدون ادعای سبز بدون شاهد |
