# گزارش تثبیت نهایی GitHub و آماده‌سازی تحویل به ممیز مستقل — UCMAS

تاریخ: 2026-10-31 | مأموریت تکمیلی کارفرما (بخش‌های A تا G) | اجرا: بدون Merge، بدون Release، بدون ادعای تأییدنشده

---

## ۱. وضعیت دقیق مخزن و SHA آخرین head

- شاخه `feat/ucmas-abacus-mvp` — head فعلی روی GitHub: **`35cebbe21df709a767c12231a4c245cb0601c012`** (کامیت فقط-مستندات «تثبیت نهایی»)
- والد آن: **`6062ed8c0153b669b299274487346f80b61d04b3`** (فاز ۱۰؛ آخرین تغییر کد واقعی: `42dec26` — hardening بکاپ فاز ۸)
- SHA `6062ed8` دقیقاً همان head اعلامی کارفرما بود و پیش از هر اقدام، از سه مسیر مستقل تأیید شد: API شاخه، `head_sha` هر دو run #107/#108 و `git fetch`.
- محیط اجرای محلی پس از reset سندباکس روی head قدیمی `bd5f16c` با ۷۳ فایل «تغییر» (محتوای قدیمی، بدون هیچ کار منتشرنشده) بود؛ diff آن به‌عنوان بیمه بایگانی شد و مخزن با `git reset --hard origin/feat/ucmas-abacus-mvp` دقیقاً هم‌تراز GitHub شد (status: صفر).
- **گزارش شفاف محدودیت:** کلون مستقیم از شبکه GitHub در این سندباکس سه بار timeout شد (محدودیت محیط)؛ هم‌ارزی GitHub به‌جای آن با `git fetch` (آبجکت‌های یکسان) + API head SHA تضمین و در WORKLOG ثبت شد. کلون تمیزِ محلی: ۸۱ فایل، status صفر، فهرست فایل‌ها یکسان.

## ۲. وضعیت main و شاخه توسعه

- `main`: head `83342ffa2eaa` — **دست‌نخورده**؛ هیچ push/merge ای به main انجام نشد.
- `feat/ucmas-abacus-mvp`: ۵۵ کامیت جلوتر از main (کل PR #2)؛ آخرین CI شاخه: run #109/#110 (سبز) — تفکیک در بند ۴.

## ۳. وضعیت PR #2 و تأیید عدم Merge

- **state: `open` | merged: `False` | mergeable_state: `clean`** — تأیید مجدد از API پس از PATCH (2026-10-31).
- head PR: `35cebbe` | base: `main` (`83342ff`).
- عنوان و متن PR با وضعیت واقعی هماهنگ شد (PATCH از طریق API): لینک CI مرجع → run #107 روی `6062ed8`؛ اعداد از آرتیفکت همان run؛ عنوان دیگر «صدای فارسی واقعیِ تأییدشده» را نمی‌گوید — تمایز صریح «پیاده‌سازی Android TTS» از «تأیید کیفیت صدای فارسی روی دستگاه فیزیکی»؛ وضعیت Dependabot/dependency graph دقیق؛ FR-14 و L6/L7 صریحاً خارج از محدوده MVP؛ SME/پایلوت «مسدود انسانی».

## ۴. جدول CI — run #107 و #108 (+ #109/#110 پس از push)

| Run | Event | id | head | جاب‌ها | نتیجه | نکته |
|---|---|---|---|---|---|---|
| **#107** | push | 41108079988 | `6062ed8` | build-and-test + instrumentation (شبیه‌ساز KVM) | هر دو **success** | **پایه شواهد** — هر ۵ آرتیفکت دانلود و تجزیه شد؛ ۱۸:34→18:43 UTC |
| **#108** | pull_request | 41108086473 | `6062ed8` | build-and-test سبز؛ **instrumentation: `skipped`** | success | طبق طراحی workflow (`if: push \|\| workflow_dispatch`) — با #107 اشتباه نشود |
| #109 | push | 41171654332 | `35cebbe` | build-and-test + instrumentation | هر دو **success** | راستی‌آزمایی پس از push؛ از آرتیفکت واقعی: ۹۷ تست واحد ۰ شکست؛ APK جدید `8aa5bd00…` (۸٬۴۸۶٬۳۴۶ بایت — هش دیباگ بین runها ثابت نیست؛ این کامیت هیچ تغییری در کد ندارد) |
| #110 | pull_request | 41171659131 | `35cebbe` | build-and-test سبز؛ instrumentation skipped | success | همان الگوی #108 |

لاگ جاب build #107 (در بسته شواهد): چهار `BUILD SUCCESSFUL` (تست دامنه، تست Android، lint، assembleDebug) + «Enabling dependency graph generation» + سه snapshot گراف وابستگی.

## ۵. نتایج دقیق آزمون‌ها — از XML آرتیفکت run #107 (بدون دوباره‌شماری)

**core-domain (JVM):** ۷ کلاس، **۵۷ تست، ۰ شکست/خطا/skip** — AbacusBoundaryTest 14، AbacusEngineTest 9 (شامل property round-trip ۳ seed × ۲۰۰۰ = ۶۰۰۰ تبدیل)، AdaptiveEngineTest 9، ErrorClassifierTest 9، CurriculumValidatorTest 6، ParentReportBuilderTest 5، SyncConflictResolverTest 5.

**app — testDebugUnitTest:** ۹ کلاس، **۴۰ تست (۳۵ Robolectric + ۵ LessonAudioTest روی JVM)، ۰ شکست** — ParentCredentialStoreTest 13 (PBKDF2 + مهاجرت legacy + قفل)، AppDatabaseTest 7، SyncManagerOutboxTest 6، LearningRepositoryPrivacyTest 4، LessonAudioTest 5، ProcessDeathRecoveryTest 2، AppDatabaseMigrationTest 1، CurriculumAssetPresenceTest 1، EntitySerializationRegressionTest 1.

**جمع واحد: ۹۷ — ۰ شکست** (دو ماژول مجزا؛ شمارش مستقیم از ۱۷ فایل XML).

**instrumentation (شبیه‌ساز API 30):** `OK (7 tests)` در ۱۰۹.۶s (۶ JourneyInstrumentedTest + ۱ AbacusTouchPathPerfTest) + `OK (1 test)` probe صوتی اطلاعاتی (AudioAvailabilityInstrumentedTest) → **جمع کل: ۱۰۵ بررسی خودکار، ۰ شکست**.

## ۶. نتایج Lint (از `lint-results-debug.xml` آرتیفکت #107)

**۰ خطا | ۱۵ هشدار | ۱ اطلاع** — تفکیک: GradleDependency ۱۲، ModifierParameter ۱، MonochromeLauncherIcon ۱، OldTargetApi ۱، AutoboxingStateCreation (اطلاع) ۱. (اعداد runهای قبلی — ۱۶ یا ۱۸ هشدار — فقط تاریخی‌اند و در اسناد برچسب خورده‌اند.)

## ۷. APK — حجم و SHA-256 واقعی

| Run | بایت | SHA-256 |
|---|---|---|
| **#107 (روی `6062ed8` — مرجع اسناد)** | **۸٬۴۸۶٬۳۹۰** | **`092df533785d9c17522c09c29e8d868fcb01eb5f34531507054645a9413dd2ab`** |
| #109 (روی `35cebbe` — کامیت docs) | ۸٬۴۸۶٬۳۴۶ | `8aa5bd00c0ffe687b3d789f94a5cecda151cfbd93444553daff0352057eb141c` |

هر دو هش روی فایل واقعی دانلودشده از آرتیفکت محاسبه شده است. تفاوت هش طبیعی است (APK دیباگ zip با timestamp است؛ کد بین دو run یکسان است — ۹۷/۰ در هر دو). اسناد مخزن هش APK را صریحاً به run #107 @ `6062ed8` منتسب می‌کنند و هش‌های قدیمی (`1b9de243…`، `0efd5502…`، `61ad48bd…`، `1e6cb997…`) فقط تاریخی باقی‌اند.

## ۸. اسکرین‌شات‌ها و شواهد instrumentation

- **۱۳ اسکرین‌شات واقعی** 1080×2340 از شبیه‌ساز (همه PNG معتبر، md5 یکتا — گارد سخت CI): 01-onboarding، 02-onboarding-filled، 03-home، 04-lesson-diagnostic، 05-lesson-error-feedback، 08-settings، 09-parent-gate، 10-parent-dashboard-report، 11-parent-dashboard-data، 12-export-json-result، 13-parent-gate-wrong-pin، 14-delete-confirm-dialog، 15-after-delete-onboarding. سه نمونه بازبینی بصری شد (خانه با نام «آرش»، داشبورد والد، دیالوگ تأیید حذف RTL) — واقعی و باکیفیت. (فاصله شماره‌ها 06/07 مطابق نام‌گذاری سفر است؛ ۱۳ فایل واقعی موجودند.)
- **گزارش کارایی:** avg=28.9µs، p50=9µs، p95=14µs، max=5.14ms (۲۰۰۰ تکرار + ۲۰۰ warmup؛ هدف PRD 100ms) — با یادداشت صادقانه «شبیه‌ساز، دستگاه مرجع فیزیکی نیست».
- **probe صوتی صادقانه:** `TTS init status=-1؛ engines=[]` → شبیه‌ساز CI سرویس TTS ندارد؛ ثبت در `tts_availability.txt` (L-2).
- **متادیتای دستگاه:** Android 11 (API 30)، sdk_gphone_x86_64، x86_64، 440dpi، fingerprint `RSR1.240422.006` + logcat کامل (۴.۶MB) در بسته شواهد.
- verdictهای سخت لاگ: `INSTRUMENTATION_TESTS_OK`، `SCREENSHOTS_OK (>=10)`، `NO_DUPLICATE_SCREENSHOTS`، `PERF_REPORT_OK`، `AUDIO_PROBE_REPORT_OK`.

## ۹. وضعیت امنیت، PIN، Keystore، Dependabot و SBOM

- **PBKDF2 (CR-01):** با کد واقعی تطبیق شد — `PBKDF2WithHmacSHA256`، ۱۲۰٬۰۰۰ تکرار، salt تصادفی ۱۶ بایتی، خروجی ۲۵۶ بیتی، فرمت نسخه‌دار، مقایسه زمان‌ثابت، مهاجرت شفاف legacy SHA-256 در نخستین ورود موفق؛ ۱۳ آزمون `ParentCredentialStoreTest` در run #107 سبز (شامل مهاجرت legacy، رکورد خراب، مرزهای قفل).
- **Keystore:** پیاده‌سازی/آزمون نشده و در هیچ سندی «کامل» اعلام نشده (L-10 — صادقانه)؛ هیچ jks/keystore/p12 و هیچ signingConfig در مخزن نیست.
- **Secrets:** پویش الگوهای `ghp_/gho_/github_pat_/AKIA/private key/AIza` روی **کل تاریخچه git** (`git log -p --all`) + کلون تمیز → **صفر یافته**؛ `.env.example` فقط placeholder؛ `allowBackup=false`.
- **workflow:** `permissions: contents: read` در سطح workflow؛ تنها استثنا جاب build با `contents: write` برای submit گراف وابستگی؛ هر ۵ اکشن با SHA کامل pin شده‌اند؛ بدون هیچ secret.
- **Dependabot:** vulnerability alerts فعال (`GET /vulnerability-alerts` → **204**)؛ automated security fixes فعال (`{"enabled":true,"paused":false}`)؛ **`dependabot.yml` (version updates) روی هیچ شاخه‌ای وجود ندارد** — version-update PRها فعال نیستند.
- **Dependency graph / SBOM:** submission واقعی در هر push (لاگ #107: سه snapshot) ولی نتایج مخزن‌سطحی فقط از شاخه پیش‌فرض ساخته می‌شود («not for the default branch» در لاگ #103/#107) → اسکن مخزن‌سطحی و SBOM کامل عملاً **پس از merge به main** فعال می‌شود؛ SBOM API فعلاً فقط بسته ریشه (۱ package).
- **بدون ادعای رمزنگاری دیتابیس:** هیچ SQLCipher/Crypto افزوده نشده و هیچ سندی چنین ادعایی ندارد (SECURITY-REVIEW §۳: «بررسی‌شده، بدون ادعا»).

## ۱۰. وضعیت همه اسناد و PR

هر ۱۲ سند با شواهد run #107 @ `6062ed8` هماهنگ و در کامیت `35cebbe` push شد:

| سند | تغییر کلیدی |
|---|---|
| `README.md` | وضعیت با لینک #107؛ شمارش ۵۷/۴۰؛ پین → PBKDF2؛ اصلاح دو محدودیت قدیمی (TTS/اسکرین‌شات) |
| `docs/STATUS.md` | پایه شواهد → #107؛ جدول نتایج با اعداد #107 (APK/lint/perf)؛ یادداشت #108 |
| `docs/TESTING.md` | کامیت مرجع → #107؛ جدول push-vs-PR؛ بازتولید محلی kotlinc ثبت شد؛ perf/آرتیفکت‌ها به‌روز |
| `docs/RELEASE-READINESS.md` | «شواهد فعلی» → #107؛ §۶/§۷ با واقعیت CI شبیه‌ساز هماهنگ (تاریخی حفظ شد) |
| `docs/KNOWN_LIMITATIONS.md` | L-2/L-6/L-7/L-9/L-16 → #107؛ L-11 با وضعیت دقیق Dependabot/SBOM/dependabot.yml |
| `docs/SECURITY-REVIEW.md` | §۴.۲ بازتأییدی 2026-10-31: secret scan تاریخچه، Dependabot API، گراف/SBOM، permissions، pin |
| `docs/CODE_REVIEW_FINDINGS.md` | بازتأییدی وضعیت FIXED روی `6062ed8`/run #107؛ تاریخچه `1688d04` حفظ شد |
| `docs/AUDIT.md` | §۶.۱ head/PR → #107؛ §۶.۲ افزودن #107 و #108 (با تفاوت push/pull_request)؛ §۶.۳ هش کامل ۵ zip آرتیفکت؛ §۶.۴ دستور بازتولید → `6062ed8` |
| `docs/TRACEABILITY.md` | crash-recovery/§۱۰/جمع‌بندی با واقعیت CI شبیه‌ساز اصلاح شد؛ شمارش‌های قدیمی (۲۱/۶۶) به‌روز |
| `docs/CURRICULUM_REVIEW.md` | ۶ تست با نام آزمون ششم؛ آخرین اجرا → #107 + بازتولید محلی |
| `docs/DECISIONS.md` | ADR-15: probe → #107 و تمایز «پیاده‌سازی ≠ تأیید کیفیت گوینده» |
| `docs/WORKLOG.md` | ورودی کامل «تثبیت نهایی — مأموریت تکمیلی 2026-10-31» با فرمان‌های واقعاً اجراشده |

PR #2: باز، merge‌نشده، متن/عنوان هماهنگ با #107 + شفاف‌سازی #109/#110 (جزئیات بند ۳).

## ۱۱. فایل‌های تغییرکرده و SHA کامیت‌های جدید

**کامیت جدید:** `35cebbe21df709a767c12231a4c245cb0601c012` — ۱۲ فایل، +۱۱۲/−۷۲ (فقط مستندات؛ هیچ فایل کد):
`README.md`، `docs/STATUS.md`، `docs/TESTING.md`، `docs/RELEASE-READINESS.md`، `docs/KNOWN_LIMITATIONS.md`، `docs/SECURITY-REVIEW.md`، `docs/CODE_REVIEW_FINDINGS.md`، `docs/AUDIT.md`، `docs/TRACEABILITY.md`، `docs/CURRICULUM_REVIEW.md`، `docs/DECISIONS.md`، `docs/WORKLOG.md`

- تغییرات محلی/untracked/push‌نشده: **صفر** (پس از push: `git status` صفر؛ origin == HEAD).
- تغییرات قدیمی محیط (`bd5f16c`-era، ۷۳ فایل) بایگانی شد در `work/local-worktree-diff-vs-6062ed8.patch` — هیچ کار منتشرنشده‌ای در آن نبود.
- پس از push، وضعیت GitHub مجدداً خوانده و تأیید شد: head `35cebbe`، run #109/#110 سبز (بند ۴).

## ۱۲. موارد باقی‌مانده، بلاکرهای انسانی و پیشنهاد مرحله بعد

**گیت‌های انسانی (عمداً باز ماندند):**
1. **فاز ۹** — امضای نهایی متخصص چرتکه (`PILOT_READY_PENDING_FINAL_SME_SIGN_OFF`) + پایلوت واقعی با کودکان (L-5/L-14).
2. **فاز ۱۱** — ممیزی مستقل امنیت/معماری/UX/محتوا/آزمون/کیفیت؛ سپس رفع همه یافته‌ها (L-11).
3. **فاز ۱۲** — ساخت release نهایی، امضا (keystore بیرون از مخزن)، R8، آزمون نصب/ارتقا و انتشار — **فقط با تأیید صریح کارفرما**.

**موارد فنی باقی‌مانده (نیازمند منبع بیرونی):** دستگاه فیزیکی (TalkBack L-8، لمس واقعی L-6، کیفیت گوینده فارسی L-2، بنچمارک دستگاه مرجع L-9، Keystore L-10)، سرور sync (L-1)، کالیبراسیون AdaptiveConfig با داده پایلوت (L-13)، تصمیم FR-14 و L6/L7 (نیازمند تصمیم صریح کارفرما — خارج از MVP ماندند).

**پیشنهاد مرحله بعد:** تحویل همین بسته شواهد به ممیز مستقل (فاز ۱۱)؛ پس از دریافت گزارش ممیزی، رفع یافته‌ها در چرخه CI همان‌گونه (کامیت + شواهد) و سپس ورود به گیت‌های فاز ۹ و ۱۲.

---

### پیوست — بسته شواهد

`UCMAS-Evidence-Package-2026-10-31/` (کنار همین گزارش): آرتیفکت‌های خام run #107 (XML آزمون، lint، APK + SHA، ۱۳ اسکرین‌شات، گزارش‌های TTS/perf، متادیتا، لاگ جاب)، متادیتای API هر ۴ run، خروجی پارسر مستقل و `SHA256SUMS-zips.txt`. راهنمای بازتولید: `README.md` همان بسته.
