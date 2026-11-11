# حسابرسی ازسرگیری بلوک اول P1 (Phase Zero — راستی‌آزمایی وضعیت واقعی)

تهیه‌کننده: Agent 4 (QA/CI) + Agent 1 (پذیرش) · تاریخ راستی‌آزمایی: ۲۰۲۶-۱۱-۱۰ (۱۹:۰۶–۱۹:۳۰ UTC)
روش: هیچ SHA، شماره run یا نتیجه CI از گزارش‌های قبلی کپی نشده است؛ همه موارد زیر با اجرای زنده `git` محلی و GitHub API (توکن مجاز، بدون نمایش) در زمان سند جمع‌آوری شده‌اند.

---

## ۱) وضعیت Git محلی (زنده)

| مورد | مقدار راستی‌آزمایی‌شده |
|---|---|
| شاخه فعال | `feat/ucmas-abacus-mvp` |
| HEAD محلی پیش از همگام‌سازی | `6dac25e` (عنوان: «p1b1-touch …») — یعنی کار لمسی P1-1 به‌صورت محلی کامیت شده بود ولی push نشده بود |
| وضعیت درخت | یک تغییر کامیت‌نشده: `core-domain/.../exercises/ExerciseBank.kt` (+1010/−525 نسبت به `6dac25e`) |
| اجداد | `cc4f5e2` **اجدادِ** `6dac25e` است (تأیید `git merge-base --is-ancestor`) — زنجیره سالم |
| checkpoint | پچ تغییر کامیت‌نشده ذخیره شد: `work/checkpoint-2026-11-10/exercisebank-uncommitted.patch` (۱۲۶٬۶۴۲ بایت) + `git stash` با پیام «phase0-checkpoint …» — هیچ داده‌ای از دست نرفته است |
| همگام‌سازی | پس از checkpoint، `git merge --ff-only origin/feat/ucmas-abacus-mvp` → HEAD محلی = `b515d1a`؛ درخت پاک؛ صفر کامیت محلی مافوق ریموت |

نکته: پیش‌نویس محلی ExerciseBank.kt (۱۵۱۷ خط در stash) **نسخه قدیمی‌تر** نسخه کامیت‌شده `14dd54a` (۲۴۲۰ خط + تست‌های به‌روزشده) است؛ مبنای کارِ ادامه، نسخه کامیت‌شده روی ریموت است و stash فقط به‌عنوان شواهد بازیابی حفظ می‌شود.

## ۲) وضعیت ریموت (GitHub API زنده)

| مورد | مقدار |
|---|---|
| `origin/main` | `83342ff` — «chore: initialize repository (bootstrap main)» (۲۰۲۶-۱۰-۲۸) — **دست‌نخورده؛ فقط کامیت bootstrap** |
| `origin/feat/ucmas-abacus-mvp` | `b515d1a` — در حین fetch از `cc4f5e2` به `b515d1a` جلو رفت (۲ کامیت جدید push شده بود) |
| PR #2 | `state: open`، `merged: false`، `draft: false`؛ head = `feat/ucmas-abacus-mvp` @ `b515d1a`؛ base = `main` @ `83342ff`؛ ۱۸۹ فایل، ۱۰۲ کامیت؛ `mergeable_state: unstable` (به‌دلیل CI قرمز) |
| کامیت‌های جدید ریموت | `14dd54a` «p1b1-bank (Agent 3-B, P1-2)»: بازنویسی ریشه‌ای تنوع بانک تمرین (۱۴۵ variantId متمایز؛ تکرار دقیق ۳۳٫۲٪→۷٫۴٪؛ سختی واقعی ۵سطحی؛ ۴ واریانت معنایی/مهارت؛ بازتولید شواهد) — ۹ فایل، +2202/−753 |
| | `b515d1a` «p1b1-ci (Agent 4)»: بهبود نگهبان اسکرین‌شات تکراری در `.github/workflows/android-ci.yml` (چاپ نام فایل‌های هم‌md5) — ۱ فایل، +2/−1 |
| مخزن | خصوصی؛ `default_branch: main`؛ آخرین push ریموت: ۲۰۲۶-۱۱-۱۰T12:29:42Z |
| issueهای باز | فقط #1 (ممیزی MVP) + خود PR #2؛ **issue اختصاصی RTL/bidi وجود ندارد** → باید در PART 9 مأموریت ساخته شود |

## ۳) وضعیت CI — دقیق و به تفکیک SHA (زنده از API)

| run | رویداد | SHA | وضعیت | شرح شکست |
|---|---|---|---|---|
| #200 id=42816234664 | pull_request | `b515d1a` | **failure** | مراحل ۶–۹ (تست JVM، تست Android، Lint، Build APK) همگی **success**؛ شکست فقط در گام ۱۰/۱۱ «Upload test results / Upload lint report»؛ instrumentation: `skipped` |
| #199 id=42816225235 | push | `b515d1a` | **failure** | همان الگوی آپلود + instrumentation **اجرا شد**: `Tests run: 13, Failures: 3` |
| #198 id=42806266992 | pull_request | `6dac25e` | **failure** | همان الگوی آپلود؛ instrumentation: `skipped` |
| #197 id=42806253974 | push | `6dac25e` | **failure** | همان الگوی آپلود |
| #196 / #195 | pull_request / push | `cc4f5e2` | success | پایه سبز P0 (انکر قدیمی — فقط تاریخی) |

### ریشه‌یابی شکست‌ها (از لاگ کامل زنده، ذخیره در `work/run199-instrumentation.log`)

1. **آپلود artifact — سهمیه حساب پر شده است** (خطای صریح در لاگ): `Failed to CreateArtifact: Artifact storage quota has been hit. Unable to upload any new artifacts. Usage is recalculated every 6-12 hours.`
   - مصداق طبق PART 8 مأموریت: «شکست زیرساختی/ذخیره‌سازی» — نه شکست کد. مراحل واقعی build/test/lint روی هر ۴ SHA سبز بوده‌اند.
   - artifactهای این مخزن فقط ۱۶ مورد/۵۴MB (همگی ۲۰۲۶-۱۱-۰۷، شواهد P0) — پس سهمیهٔ ۵۰۰MB حساب توسط مخازن دیگرِ همین حساب مصرف شده است. billing API برای این توکن ۴۰۴ می‌دهد (اسکوپ ناکافی) — محدودیت ثبت شد.
   - هم‌زمان خطای سراسری زیرساخت GitHub در کش‌ها: `Our services aren't available right now` (چندین cache save شکست خورد) — نشان‌دهنده اختلال سمت GitHub در همان بازه.
2. **شکست واقعی instrumentation در #199**: `Tests run: 13, Failures: 3`.
   - یک شکست شناسایی‌شده: `e01_journeyProgressAfterRealLessonCompletion_withBadges` — خطای `waitText` (یافتن‌نشدن متن موردانتظار؛ dump درخت نشان می‌دهد صفحه درس/چرتکه در حالت «غیرفعال» رندر شده است). فرضیه فنی: شبیه‌ساز ۴۸۰×۸۰۰@۲۴۰ (عرض <۵۰۰dp) مسیر **compact layout** جدید کامیت `6dac25e` را فعال می‌کند و یک assert متن/ساختار قدیمی دیگر صادق نیست.
   - نام ۲ شکست دیگر از لاگ قابل بازیابی نیست، زیرا stdout کامل `am instrument` در فایلی بود که **به‌دلیل همان سهمیه آپلود نشد** (tail-40 فقط یک stack را در بر می‌گرفت). این «شکست با جزئیات ناکامل» صادقانه ثبت می‌شود؛ رفع پس از تحلیل کد آزمون + run جدید CI.

### نتیجه: CI روی تازه‌ترین SHA (`b515d1a`) **سبز نیست** — نه به‌خاطر کد، بلکه (الف) سهمیه artifact حساب، (ب) یک شکست واقعی ۳تایی در instrumentation. هر دو باید قبل از دروازه نهایی حل/مستند شوند.

## ۴) راستی‌آزمایی کد/تست در محلی (زنده، ۱۹:۲۰ UTC)

- اجراگر JVM محلی (`scripts/run_jvm_tests.sh` — kotlinc 1.9.24 + JUnit 4.13.2 + serialization plugin، jvmTarget 17) روی HEAD `b515d1a`:
  **۱۵ کلاس آزمون، ۱۱۲ تست، ۰ شکست — ALL JVM TESTS GREEN.**
- یعنی ادعای کامیت `14dd54a` («JVM suite 112/112 green locally») **راستی‌آزمایی و تأیید شد**.
- «۱۱۲/۱۱۲» شامل تست‌های نگهبان تنوع بانک (Diversity 6 + Evidence 3 + Generator 13) است.

## ۵) فهرست کامل فایل‌های تغییر/تولید/بی‌توجه

- `modified` (پیش از همگام‌سازی): فقط `ExerciseBank.kt` → checkpoint شد؛ پس از ff-only: **درخت پاک**.
- `untracked`: هیچ.
- `ignored`: `.gradle/` (و خروجی‌های build سمت ریموت‌گذاری‌نشده). فایل‌های trackشده کل مخزن: **۱۸۹**.
- ریشه فعلی مخزن: `.github/ .gitignore README.md app/ build.gradle.kts core-domain/ docs/ gradle.properties gradle/ gradlew gradlew.bat settings.gradle.kts .env.example` — یعنی برخلاف ساختار هدف PART 7، پوشه‌های `assets/ brand/ scripts/ tools/` و سندهای `CHANGELOG/CONTRIBUTING/SECURITY/LICENSE` وجود ندارند؛ `docs/` عمدتاً تخت است (۱۴ فایل در ریشه docs + design/ + evidence/ + quality/).

## ۶) شکاف‌های باقی‌مانده نسبت به مأموریت (نقشه ادامه)

| بخش مأموریت | وضعیت فعلی | کار باقی‌مانده |
|---|---|---|
| PART 4 — لایه لمس چرتکه | کد لمس در `6dac25e` (کامیت‌شده، ۴۸dp/کامپکت/غیرتعاملی)؛ **آزمون‌های اختصاصی هدف لمس وجود ندارند** (جستجوی TouchTarget/48dp در androidTest: هیچ) | آزمون instrumentation جدید هدف لمس: ۴ اندازه، ≥۴۸dp، هم‌پوشانی صفر، تپ سریع، مرزها، compact/regular، non-interactive؛ + رفع ۳ شکست instrumentation |
| PART 5 — ExerciseBank | بازنویسی `14dd54a` + ۲۲ تست بانک سبز محلی | راستی‌آزمایی B-1..B-8 با متریک واقعی؛ مستندسازی طراحی |
| PART 6 — تنوع/اعتبارسنجی | audit قدیمی ۲۰۲۶-۱۱-۰۷ + report جدید | `LESSON-VALIDATION-MATRIX.md`، `EXERCISE-DIVERSITY-AUDIT.md`، `EXERCISE-GENERATOR-DESIGN.md` — هر سه **وجود ندارند** |
| PART 7 — بازسازی مخزن | انجام نشده | نقشه جابجایی + اجرای تدریجی + README/CONTRIBUTING/SECURITY/CHANGELOG + سندهای سه‌گانه معماری/کیفیت |
| PART 8 — CI سبز نهایی | قرمز (سهمیه + instrumentation) | رفع ۳ شکست؛ کاهش retention/درخواست پاک‌سازی سهمیه با تأیید مالک (بدون حذف شواهد P0)؛ run نهایی روی آخرین SHA |
| PART 9 — RTL | issue مستقل وجود ندارد | ایجاد issue + معیارهای پذیرش RTL (بدون تغییر گسترده در همین شاخه) |

## ۷) تصمیم ادامه بر پایه وضعیت واقعی

ترتیب PART 11 حفظ می‌شود؛ اولویت نخست: رفع ۳ شکست instrumentation (بند DoD «هیچ آزمون مهم قبلی نشکند») و سپس آزمون‌های جدید هدف لمس، تا CI بتواند روی SHA نهایی سبز شود. مسئله سهمیه artifact موازی پیگیری می‌شود و در گزارش نهایی به‌صورت VERIFIED/BLOCKED تفکیک می‌گردد.

---

## ۸) فاز صفر تازه‌یابی — ۲۰۲۶-۱۱-۱۱ (بازدید مجدد کامل؛ بدون اتکا به بخش‌های بالا)

**اجرا با دستور صریح مأموریت: «Do not assume old reports represent the current repository.»**

### ۸-۱. حالت زندهٔ مخزن (تأیید مستقیم git + API، ۰۷:۱۹ UTC)

| بند | مقدار واقعی |
|---|---|
| HEAD محلی و `origin/feat/ucmas-abacus-mvp` | `920127550421` (برابر) |
| `origin/main` | `83342ffa2eaa` — **دست‌نخورده** |
| PR #2 | `state=open`، `merged=false`، head=`9201275`، base=`main`/`83342ff` |
| ancestry | `cc4f5e2` و `6dac25e` هر دو **نیای HEAD** (تأیید merge-base) |
| working tree | ۰ modified، ۰ untracked، ۱۰ ignored (فقط `.gradle/` محلی) |
| runهای CI جاری | #۲۳۳..#۲۳۸ (SHAs `ae50a5b`/`231f05e`/`9201275`) — همه «failure» با فقط-آپلود (سهمیه) |

### ۸-۲. سهمیه artifact — از BLOCKED به VERIFIED-resolved

پیش از این فاز، §۱.۲ و §۳ همین سند سهمیه را «در انتظار تصمیم مالک» ثبت کرده بودند.
**مالک در ۲۰۲۶-۱۱-۱۱ رسماً مجاز حذف فایل‌های قدیمی/غیرضروری برای آزادسازی سهمیه شد**
(«سهمیه artifact حساب پر است... مخزن خصوصی رو با حذف فایل‌های قدیمی و غیرضروری خالی کن»).
اقدام اجرا‌شده با همان مجوز:

- بکاپ محلی ۱۶ artifact این مخزن (`work/ci-evidence/artifact-backup-2026-11-11/` + SHA256SUMS)
- انتقال شواهد فقط-محلی به مخزن (کامیت `ae50a5b`: بسته RTL owner-review، گزارش‌های نهایی،
  متادیتای run-107/157 + مانیفست SHA256 برای ۳۴۷ فایل)
- حذف ۱۶ artifact + ۲۳۰ run قدیمی از UCMAS (فقط runهای #231/#232 روی `c686f2c` ماندند)
- **مصرف‌کنندهٔ اصلی: ریپوی خصوصی دیگر حساب (`SUCCER-COOCH`) با ۴۰۰MB artifact** —
  با همان مجوز مالک، ۵۲ artifact (۳۴۲.۲۳MB) + ۲۶ run قدیمی حذف شد؛ فقط runهای موفق
  آخر (SHA `612027f`) + ۸ artifact خودشان ماندند
- مصرف حساب پس از پاکسازی ≈ **۵۸MB از ۵۰۰MB**
- سند حادثه: `docs/quality/CI-QUOTA-CLEANUP-2026-11-11.md`

### ۸-۳. فاصله باقی‌مانده تا بستن بلوک (تنها دو مورد کد/شواهد)

1. **t01-tiny (معمای 72×22px)** — تحلیل عددی RAW #227 در همین فاز: بهشتی ۸۳px کامل،
   beam≈۵px، بخش زمینی دقیقاً ۲۲px و جمع ≈ ۱۵۷px (ارتفاع تخصیص weight) ⇒ یک پاس
   اندازه‌گیری **bounded** به درخت چرتکه رسیده است. رفع سازه‌ای: سپر
   `wrapContentHeight(unbounded=true)` روی گره‌های هندسه‌حیاتی (اسلات‌ها + ستون مهره) تا
   کف ۴۸dp مستقل از هر محدودیت والد شود؛ + تشخیص‌های جدید آزمون (win/nodeSize/TREE).
2. **t02-large** — منطق retry کور (کلیک دوباره روی مهرهٔ راضی‌شده = toggle خاموش‌شدن)
   ⇒ دروازهٔ idempotent با polling مقدار بین کلیک‌ها + دروازهٔ بازیابی bounded برای
   ۵-تپ تناوبی (هر ثبتِ کلیک دقیقاً یک flip).
3. CI سبز روی SHA نهایی: پس از push این رفع‌ها، به‌محض به‌روزرسانی شمارندهٔ مصرف
   گیت‌هاب (۶–۱۲ ساعت)، run تأیید نهایی اجرا می‌شود؛ استپ‌های upload باید سبز شوند و
   instrumentation واقعاً اجرا شود (تفکیک PART 8 حفظ می‌شود).

### ۸-۴. تغییر فایل‌ها در این فاز

- `modified`: `InteractiveAbacusComposable.kt` (سپر + import)، `AbacusTouchTargetTest.kt` (تشخیص‌ها + t02)، سه سند کیفیت
- `untracked`: هیچ — `ignored`: همان ۱۰ مورد `.gradle/`
- بدون تغییر در `app/src/main` بیرون از `ui/abacus/`، بدون تغییر schemas/curriculum/Gradle/CI
