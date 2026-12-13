# وضعیت قابلیت‌ها و کارهای باقی‌مانده

> **به‌روزرسانی ۲۰۲۶-۱۲-۱۳ (ادغام PR #4 و PR #5 در main با تأیید مالک):** `main` دیگر روی `83342ff` نیست. PR #4 (`fix/ci-exit-dialog-tests` — تأیید دیالوگ خروج در آزمون‌های instrumentation، چاپ خطای واقعی، concurrency) با merge commit `8630ece` و سپس PR #5 (`feat/hana-media-abacus` — ویدئوی آفلاین Media3 با مانیفست SHA-256، شش ویدئوی درس L0–L5 با زیرنویس فارسی، چرتکهٔ چوبی، ماسکات هانا، پیام جایگزین نبود صدای فارسی) با merge commit `8f675eb41fe3decfacbff8889cae7e5c82e27f2f` ادغام شد. CI روی main سبز است: Run #318 (`8630ece`، پس از PR #4) با OK (18 tests) و Run #319 (شناسه 49094922257، `8f675eb`) با build-and-test موفق و instrumentation موفق — OK (24 tests) + پروب صوت، اسکرین‌شات ≥۱۰ بدون تکرار. وضعیت صادقانه: همهٔ شواهد دستگاهی فقط شبیه‌ساز CI (API 30) است؛ دستگاه واقعی، شنیدن روایت توسط گویشور/SME، تصمیم «UCMAS» لاتین در سلب‌مسئولیت ویدئوها و راهبرد حجم APK (حدود ۴۳٫۶MB) باز است. ماتریس شکاف به‌روز: [`baseline/GAP-MATRIX.csv`](../../baseline/GAP-MATRIX.csv)؛ پویش امنیتی: [`baseline/SECURITY-SCAN.md`](../../baseline/SECURITY-SCAN.md). دو ابهام RTL در Issue #3 دست‌نخورده است. هیچ Release/Tag جدیدی ساخته نشد.

> **به‌روزرسانی ۲۰۲۶-۱۱-۱۲ (اعتبارسنجی نهایی مأموریت اصلاح/اعتبارسنجی):** پس از closeout، چرخهٔ #269→#277 کامل ریشه‌یابی شد: خطای کامپایل `#275` (`P0R2InstrumentedTest.kt:247:50` — expression body با return) در `100aacd` رفع شد؛ ناهم‌خوانی «نمایشِ تأییدشده/بازخورد نادرست» با SUBMIT-TRACE در #273 به اسنپ‌شات کهنهٔ UiAutomator + کلیک مضاعفِ تست نسبت داده شد (`received==stateTyped` — منطق اپ سالم) و در `85a9d7d`/`100aacd` با خواندن تازهٔ semantics و مسیر «پاک‌کردن/تایپ مجدد» یکتا اصلاح شد؛ گیت فریم تکراری (#277-att2) با `ScreenshotHistory` در `02ab1a6` اصلاح شد. نتیجه: **۱۸/۱۸ در پنج اجرای متوالی attempt-1 (#279…#287)** + راستی‌آزمایی مستقل گیت‌ها با grep روی لاگ خام ([`docs/reports/evidence/final-validation-2026-11-12/`](../../docs/reports/evidence/final-validation-2026-11-12/README.md)). هیچ تستی حذف/skip/تضعیف نشده (assertion ثابت ۶۸→۶۸). آرتیفکت‌ها همچنان صفر (۵ گام آپلود × پیام صریح quota در هر اجرا؛ ثبت صادقانه). گزارش کامل: [`docs/reports/MISSION-VALIDATION-REPORT-2026-11-12.md`](../../docs/reports/MISSION-VALIDATION-REPORT-2026-11-12.md). PR #2 باز، `main` روی `83342ff`، بدون merge/release/tag جدید (تگ میراث `v0.1.0-mvp-audit` از ۲۰۲۶-۱۰-۲۹ دست‌نخورده). **رخداد پسین (۱۰:۱۱ UTC):** پس از push مستندات (`c62f4e7`)، راه‌اندازی runnerهای Actions مسدود شد — ۶ شکست پیوستهٔ ۰-گامی/بی‌لاگ (#291 att1..3، #292 att1..2)؛ محتمل: اتمام سهمیهٔ دقیقهٔ ماهانهٔ حساب خصوصی؛ زیرساختی و بی‌ربط به محتوای docs؛ رفع مالکیتی + re-run. شواهد کد از #287/#289/#290 روی `861f593` معتبر می‌ماند (کدِ `c62f4e7` بایت‌به‌بایت همان است).

> **به‌روزرسانی ۲۰۲۶-۱۱-۱۲ (Closeout نهایی P1):** مأموریت UCMAS-P1-CLOSEOUT ثبت و بسته شد. شواهد ۱۸/۱۸ instrumentation روی `2fef487` از لاگ اصلی استخراج و متعهد شد ([`docs/testing/FINAL-CI-EVIDENCE.md`](../../docs/testing/FINAL-CI-EVIDENCE.md) + بستهٔ `docs/reports/evidence/run-265-closeout/`) — با ثبت صادقانهٔ attempt 1 قرمز flaky (t05) و attempt 2 سبز، ۷ رخداد خطای صریح سهمیهٔ artifact و اثر `continue-on-error`، و تفکیک «تست موفق ≠ CI موفق ≠ artifact ذخیره‌شده» (آرتیفکت‌های این runs ذخیره نشدند). موارد باز تکلیف شد ([`docs/quality/OPEN-ITEMS-REGISTER.md`](../../docs/quality/OPEN-ITEMS-REGISTER.md)): Room `4.json` BLOCKED (پوشش زمان‌اجرای مهاجرت ۱→۴ با Robolectric در CI)، کالیبراسیون ACCEPTED RISK (L-13/PILOT-01)، flaky در [`docs/testing/FLAKY-TEST-REGISTER.md`](../../docs/testing/FLAKY-TEST-REGISTER.md). ممیزی ساختار: ۸۴ لینک نسبی صفر شکسته، صفر فایل حساس، مانیفست SHA256SUMS بازتولید و self-verify ([`governance/AUDIT/FINAL-REPOSITORY-AUDIT.md`](../AUDIT/FINAL-REPOSITORY-AUDIT.md)). پذیرش نهایی: [`governance/STATUS/FINAL-CLOSEOUT.md`](FINAL-CLOSEOUT.md) — PR #2 باز، `main` روی `83342ff` دست‌نخورده.

> **به‌روزرسانی ۲۰۲۶-۱۱-۱۱ (ادامهٔ بلوک اول P1 — instrumentation ۱۸/۱۸ + حاکمیت مستقل):** ریشه‌یابی قطعی runs #245..#253 کامل شد: هر دو شکست باقی‌ماندهٔ `AbacusTouchTargetTest` ریشهٔ آزمون‌مایا داشتند (مرز semanticsِ بریده‌شده توسط viewport اسکرول که با مقایسهٔ root «مرئی» خوانده می‌شد → t01 ادعای ۴۸dp را روی مرز بریدهٔ ۴۸×۳۷dp می‌ساخت؛ مهرهٔ کاملاً بیرون با مرز [0,0,0,0] «مرئی» و کلیک مرده در (۰٬۰) → t02-tiny «مقدار ۲ نشان داده نشد») — رفع در `dcf3bbd` + `a5dbed3` (معیار beadFullyVisible: بدون برش + داخل viewport؛ fail-fast به‌جای کلیک خاموش) و **run #249 و #255 هرکدام ۱۸/۱۸ سبز + ۴۲/۴۰ اسکرین‌شات واقعی بدون تکرار md5 + گزارش کارایی + پروب صوت**. تغییر اپ: فقط `reduceMotion` به FeedbackCard (از طریق LessonDetailsArea) پاس شد — `2f33dd1`. محتوای آموزشی: دو نقص Agent 5 رفع شد (روایت غیرممکنِ «۱۱ مهره در یک ستون» در مثال قرض‌گیری L5 + پیش‌فرض غیرواقعی READ در ex_l1_1) و نگاشت خطای سند ماتریس با کد هم‌راستا شد — `8287f7b`، نسخهٔ محتوا `1.0.1-mvp`. بازآرایی حاکمیت: `governance/{DECISIONS,AUDIT,STATUS}` مستقل + AGENT_ROLES + QUALITY_GATES + مانیفست `SHA256SUMS.txt` (۲۴۲ فایل، self-verified) — `fed7250`/`5ebc222` (الگوی ریاضی‌یار). سهمیهٔ artifact حساب: ۵۷.۸MB آرتیفکت ماندهٔ SUCCER-COOCH حذف شد (مصرف واقعی ~۱MB)؛ شکست آپلودهای run #255 صرفاً تأخیر محاسبهٔ سهمیهٔ GitHub است (پیام صریح `Artifact storage quota has been hit`) — گیت‌های عملکردی همه سبز. PR #2 باز، `main` دست‌نخورده (`83342ff`)، بدون merge/release.

> **به‌روزرسانی ۲۰۲۶-۱۱-۱۰ (بلوک اول P1 — در جریان):** فاز صفر راستی‌آزمایی زنده انجام شد ([`docs/quality/P1-BLOCK-01-RESUME-AUDIT.md`](../../docs/quality/P1-BLOCK-01-RESUME-AUDIT.md)): PR #2 باز روی `b515d1a`+، `main` دست‌نخورده. سه جریان بلوک: (A) لایه لمس ۴۸dp پیاده شد (`6dac25e`) + مجموعه آزمون هدف لمس ۴ اندازه (`8f3892b`/`c3b2beb`)؛ (B) بانک تمرین بازنویسی شد — ۱۴۵ واریانت معنایی، تکرار یکسان ۳۳٫۲٪→۷٫۴٪، دشواری ۵سطحی واقعی (`14dd54a`)، JVM ۱۱۲/۱۱۲ محلی؛ (C) ماتریس اعتبارسنجی ۸ محوری هر ۶ درس + ممیزی تنوع + طراحی ژنراتور نوشته شد. CI فعلی قرمز با دو ریشه مستند: سهمیه artifact حساب (مخزن دیگر ۴۰۰MB از ۵۰۰MB — تصمیم مالک برای آزادسازی) و ۳ شکست flaky instrumentation تحت ریشه‌یابی با تشخیص ارتقایافته (run #205). بازسازی حرفه‌ای مخزن کامل شد (docs دسته‌بندی + assets/ + README/CONTRIBUTING/SECURITY/CHANGELOG + قالب‌ها) — [`docs/quality/REPOSITORY-RESTRUCTURE-AUDIT.md`](../../docs/quality/REPOSITORY-RESTRUCTURE-AUDIT.md).

> **به‌روزرسانی ۲۰۲۶-۱۱-۰۷ (چرخهٔ fix7/fix8 — گیت P0):** پس از ممیزی API/CI مشخص شد آخرین run push کاملاً سبز **#137 روی `514bb9a`** بوده و runs #143..#157 همگی در instrumentation شکست خورده بودند (fix2..fix6 هرگز سبز نشده بودند). در این چرخه ریشه‌های واقعی با شواهد درخت/تصویر ریشه‌یابی و رفع شدند: فروپاشی هدف‌های لمسی مهره در ۴۸۰×۸۰۰ (b01)، خطای slot-reuse، گیت‌های شواهد (فریم تکراری md5)، و کلیک‌های خاموشِ نودِ زیر فولد. **نتیجه: run #193 روی `51b86ac` هر دو جاب سبز — ۱۳/۱۳ instrumentation + ۳۸ اسکرین‌شات واقعی بدون تکرار md5 + تست‌های واحد سبز (۱۰۶ تست core-domain محلی + ۴ نگهبان جدید تنوع بانک تمرین = ۱۱۰).** جزئیات: `docs/quality/P0R2-FIX7-RUN157.md`، بک‌لاگ مأموریت‌های ۱–۴۵: `docs/product/BACKLOG-45.md`، حسابرسی بانک تمرین: `docs/reports/evidence/exercise-bank-audit-2026-11-07.md`. جدول پایین به پایهٔ شواهد run #125 ارجاع دارد و برای فراتر از آن باید با runs جدید سنجیده شود.

آخرین به‌روزرسانی: 2026-10-31 (بازطراحی P0 هویت بصری و UX — پایه شواهد: run #125 @ `a8a9826`؛ سند طراحی: docs/design/) | همه موارد با اجرای واقعی آزمون‌شده‌اند؛ وضعیت‌ها صادقانه‌اند. نتایج کامل آزمون در `docs/testing/TESTING.md` است.

## ۱. وضعیت نیازمندی‌های کارکردی (FR)

| شناسه | قابلیت | وضعیت واقعی | محل | آزمون واقعی اجراشده |
|---|---|---|---|---|
| FR-01 | پروفایل کودک | ✅ پیاده‌سازی‌شده | OnboardingScreen, ChildProfileEntity, LearningRepository | AppDatabaseTest (Robolectric) |
| FR-02 | آزمون تشخیصی | ✅ پیاده‌سازی‌شده | diagnosticItems + LessonViewModel | CurriculumValidatorTest |
| FR-03 | چرتکه تعاملی | ✅ پیاده‌سازی‌شده | AbacusEngine + InteractiveAbacusComposable | AbacusEngineTest (۴۰ حالت + ۲۰۰۰ عدد تصادفی) |
| FR-04 | درس نسخه‌بندی‌شده | ✅ پیاده‌سازی‌شده | mvp_curriculum_v1.json (۶ درس) | CurriculumValidatorTest |
| FR-05 | ثبت پاسخ | ✅ پیاده‌سازی‌شده | AttemptRecord/Entity + DAO | AppDatabaseTest (idempotency) |
| FR-06 | بازخورد آموزشی | ✅ پیاده‌سازی‌شده | ErrorClassifier + ۷ کد خطا | ErrorClassifierTest |
| FR-07 | موتور تطبیقی | ✅ پیاده‌سازی‌شده | AdaptiveEngine | AdaptiveEngineTest (۸ شاخه) |
| FR-08 | مرور فاصله‌دار | ✅ پیاده‌سازی‌شده | reviewIntervalsDays ۱/۳/۷/۱۴ | AdaptiveEngineTest |
| FR-09 | آفلاین | ✅ پیاده‌سازی‌شده | Room + assets | AppDatabaseTest |
| FR-10 | همگام‌سازی | ⚠️ نیمه‌کاره (صادقانه) | ماشین وضعیت کامل با قرارداد Transport؛ بدون سرور، صف PENDING می‌ماند و dead-letter کاذب حذف شد (CR-02) | SyncManagerOutboxTest (۶) + SyncConflictResolverTest (۵) |
| FR-11 | گزارش والد | ✅ پیاده‌سازی‌شده | ParentReportBuilder + داشبورد | ParentReportBuilderTest |
| FR-12 | حریم خصوصی | ✅ پیاده‌سازی‌شده | رضایت نسخه‌بندی‌شده، خروجی JSON، حذف تراکنشی | AppDatabaseTest.deleteEntireChildProfileData… |
| (امنیت پین) | قفل والد | ✅ PBKDF2 ۱۲۰k + مهاجرت شفاف (CR-01، 2026-10-30) | ParentCredentialStore | ParentCredentialStoreTest (۱۳ آزمون) |
| (CR-12) | چرخه داده | ✅ باگ بحرانی serialization کشف و رفع شد (کامپایل می‌شد، runtime کرش می‌کرد) | AppDatabase.kt | LearningRepositoryPrivacyTest (۴) |
| FR-13 | صوت فارسی (P1) | ✅ پیاده‌سازی‌شده — پخش خودکار سؤال/بازخورد با گوینده سیستم فارسی، گیت audioEnabled والد، init خارج رشته UI، کاهش شایسته (گوینده ناموجود → بدون صدا، بدون کرش) | audio/LessonAudio + AndroidSpeechEngine + SpeechEngine | LessonAudioTest (۵) + AudioAvailabilityInstrumentedTest (۱ — ثبت صادقانه؛ شبیه‌ساز CI سرویس TTS ندارد: status=-1، engines=[]، AppsFilter BLOCKED — همان ثبت در run #125) |
| FR-14 | یادآور محلی (P1) | ❌ پیاده‌نشده | — | خارج از محدوده MVP |
| FR-15 | مدیریت محتوا (P1) | ✅ فایل‌محور نسخه‌بندی‌شده | schemaVersion + authorApproval | CurriculumValidatorTest |

## ۲. نتیجه اجرای واقعی آزمون‌ها و build (به‌روز — پس از فاز ۷)

پایه شواهد برای آخرین CI (کد): `a8a9826` — **run #125 (push، id 41202364587) هر دو جاب سبز** (build-and-test + instrumentation روی شبیه‌ساز با دوفراخوانی مجزا: آزمون‌های مسیر اصلی اول، probe صوتی اطلاعاتی آخر). در run #126 (pull_request، id 41202370261، همین کامیت) جاب instrumentation طبق طراحی workflow (`if: push || workflow_dispatch`) اجرا نمی‌شود و فقط build-and-test سبز است. شواهد قدیمی (run #97 برای `58275a3`، run #93 برای `8f5adee`، run #78 برای `58945c5`، run #82 برای `bae4e11` و…) تاریخی و فقط برای نسخه‌های خودشان معتبرند.

| دستور | محیط | نتیجه واقعی |
|---|---|---|
| `./gradlew :core-domain:test` | CI run #125 | ✅ **۶۵ تست، ۰ شکست** (۵۷ + ۸ ProgressSummaryBuilder) |
| `./gradlew testDebugUnitTest` | CI run #125 | ✅ **۴۷ تست (۴۰ قبلی + ۷ ThemeSpec)، ۰ شکست** |
| `./gradlew lintDebug` | CI run #125 | ✅ **۰ خطا، ۱۶ هشدار** (GradleDependency ۱۲، ModifierParameter ۲، UnusedResources ۲ و…) |
| `./gradlew assembleDebug` | CI run #125 | ✅ `app-debug.apk` — ۹٬۰۳۸٬۵۹۲ بایت (+۵۵۰KB فونت‌های OFL)، SHA-256 `63cf55bd06856aaf39dd29acde014ce4140d9f3db5fa21548cb6aaa92c5a779c` (آرتیفکت `app-debug-apk`) |
| instrumentation روی شبیه‌ساز (API 30، KVM در CI) | CI run #125 | ✅ **۷/۷ پاس** (۶ آزمون سفر + ۱ کارایی) + **۱/۱ probe صوتی اطلاعاتی** (گیت کیفیت نیست — L-2) |
| اسکرین‌شات واقعی | CI run #125 | ✅ **۱۶ تصویر 1080×2340 بدون تکرار (verdict md5)** — آنبوردینگ تا حذف کامل + انتخابگر تم، خانه تم تاریک، نشان اولین قدم |
| اندازه‌گیری کارایی مسیر لمس | CI run #125 | ✅ p50=36µs، p95=80µs — هدف ۱۰۰ms (روی شبیه‌ساز؛ دستگاه مرجع فیزیکی باقی است) |
| آزمون TalkBack و لمس واقعی روی دستگاه فیزیکی | — | ❌ نیازمند دستگاه فیزیکی (L-8) — صادقانه ثبت می‌شود |

**مجموع ۱۰۵ آزمون (۹۷ واحد + ۸ دستگاه)، ۰ شکست، ۰ خطا** — تفکیک در `docs/testing/TESTING.md`.

## ۳. وضعیت بک‌لاگ (۲۷ تسک)

- **کد کامل + تست واقعی:** AB-01, AB-02 (منطق), DATA-01, ADAPT-01, ADAPT-02, LESS-02, DIAG-01, QA-01, PARENT-01, PRIV-01, OFF-01, AND-01, AND-02 (بخش کد)
- **نیمه‌کاره:** CUR-02 (نیازمند امضای متخصص), SYNC-01 (نیازمند سرور)
- **تکمیل‌شده در ممیزی نهایی:** SEC-01 (بازبینی امنیتی داخلی کامل شد → SECURITY-REVIEW.md؛ بازبینی مستقل MASVS باقی است)، QA مرزی چرتکه (AbacusBoundaryTest)، آزمون مهاجرت ۱→۲، قفل brute-force پین (SEC-02)
- **مسدود به وابستگی بیرونی/انسانی:** DISC-01, CUR-01, UX-01, UX-02, PILOT-01, PILOT-02, REL-01
- **P1 در صف:** AN-01 (AUDIO-01 در فاز ۷ تکمیل شد — ADR-15)

## ۴. کارهای باقی‌مانده (اولویت‌بندی‌شده — پس از فاز ۷، 2026-10-30)

1. **آزمون TalkBack فارسی و لمس واقعی روی دستگاه فیزیکی** (L-8) — instrumentation و اسکرین‌شات در CI انجام شد؛ TalkBack نیازمند دستگاه است.
2. **اتصال SyncManager به سرور واقعی** طبق قرارداد TSD بخش ۸ (POST /v1/sync/batch با idempotency key) پس از تأمین سرور.
3. **Keystore برای پین والد** (تکمیل L-10) + بازبینی امنیتی مستقل MASVS و dependency scanning.
4. **سنجش کیفیت/دسترس‌پذیری گوینده فارسی TTS روی دستگاه فیزیکی** (تکمیل L-2) — پیاده‌سازی و کاهش شایسته کامل است؛ کیفیت گوینده متنوع دستگاه سنجیده نشده.
5. **امضای متخصص چرتکه (CUR-01)** روی ترتیب مکمل‌ها و کلید پاسخ‌ها پیش از پایلوت.
6. **کالیبراسیون AdaptiveConfig** با داده پایلوت (PILOT-01).
7. **تست کاربردپذیری با کودکان ۴-۶ سال (UX-02)** روی گوشی‌های زیر ۵.۵ اینچ.
8. **انجام MigrationTestHelper روی instrumentation** برای مهاجرت‌های آینده (نسخه Robolectric سبز است).
9. **تصمیم کارفرما: FR-14 (یادآور محلی)** — خارج از محدوده MVP باقی است؛ فعال‌سازی نیازمند تأیید صریح کارفرما (ADR-15/L-3).
10. **تصمیم کارفرما: گسترش محتوای L6/L7** — مرز MVP یکسان مانده؛ هر محتوای جدید نیازمند اعتبارسنجی خودکار + امضای متخصص است (L-4).
