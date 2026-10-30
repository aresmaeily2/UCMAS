# WORKLOG — دفتر کار مرحله‌به‌مرحله

هر ورودی: وضعیت، کامیت، فایل‌ها، فرمان‌های واقعاً اجراشده، مشکلات و گام بعد. این فایل طبق قاعده ۶ دستور کارفرما پس از هر مرحله به‌روزرسانی می‌شود.

---

## فاز ۰ — تثبیت وضعیت واقعی مخزن (2026-10-29)

**وضعیت: تکمیل‌شده**

- کامیت شروع فاز: `e623aa0` (head شاخه `feat/ucmas-abacus-mvp`)
- **کشف و بررسی تغییر هم‌زمان:** کامیت `e623aa0` توسط مالک مخزن (aresmaeily2) push شده بود («docs: align docs/STATUS.md with final CI run #11»). بازبینی شد: تغییر ۵ خطی معقول و صحیح در `docs/STATUS.md` (ارجاع CI از run #8 به run #11 و برچسب شواهد قدیمی). تصمیم: **حفظ بدون بازنویسی**؛ local با `git pull --ff-only` همگام شد.
- وضعیت شاخه: تمیز، بدون stash، بدون کامیت منتشرنشده؛ `feat/ucmas-abacus-mvp...origin` هم‌گام.
- CI روی `e623aa0`: run #12 (push) و run #13 (pull_request) — هر دو **success** (کامل‌شده، نه در حال اجرا).
- PR #2: باز، mergeable=True، head=`e623aa0`، **بدون Merge**.
- **متن PR به‌روزرسانی شد** (طبق بند ۵ فاز ۰): اعداد قدیمی ۳۹/۷ تست فقط در خط «شواهد تاریخی» برچسب‌خورده باقی‌اند؛ شواهد فعلی: ۵۳+۱۴=۶۷ تست، lint ۰ خطا/۱۶ هشدار/۱ اطلاع، APK ۸٬۴۵۰٬۹۴۹ بایت، SHA-256، run #12/#13. عنوان PR قبلاً توسط مالک اصلاح شده بود — دست نخورد.
- نگهداری آرتیفکت: از API خوانده شد (`expires_at=2027-01-27` برای run #8) → پیش‌فرض ۹۰ روز؛ حدس زده نشد.

**فرمان‌های واقعاً اجراشده:** `git fetch`، `git status`، `git log`، `git show e623aa0`، `git pull --ff-only`، API: `/user`، `/actions/runs`، `/pulls/2` (GET+PATCH)، محتوای `android-ci.yml`.

**گام بعد:** فاز ۱ — بازبینی کد فایل‌های حساس و هماهنگ‌سازی کامل اسناد.

## فاز ۲ — ارتقای امنیت PIN والد (CR-01) (2026-10-29/30)

**وضعیت: تکمیل‌شده**

- کامیت‌ها: `57b1898` (کد + آزمون‌ها) → **CI قرمز (run #18/#19)**: خطای کامپایل رشته تست (`$not` به‌عنوان template) → اصلاح `36a9ab8` → **CI سبز: run #20 (push، id 41011597477) و run #21 (pull_request، id 41011606325)**.
- تغییر کد: `ParentCredentialStore` — فرمت نسخه‌دار `pbkdf2-hmac-sha256$<iters>$<salt>$<hash>` با PBKDF2WithHmacSHA256 (۱۲۰٬۰۰۰ تکرار، salt تصادفی ۱۶ بایتی، ۲۵۶ بیت)؛ مهاجرت شفاف رکورد قدیمی SHA-256 در نخستین verify موفق؛ مقایسه زمان‌ثابت حفظ شد؛ پاک‌سازی آرایه کاراکتر پین از حافظه؛ هیچ پین خام ذخیره/لاگ نمی‌شود.
- Keystore: ارزیابی شد — نیازمند آزمون instrumentation روی دستگاه برای اطمینان از رفتار در همه API levelها؛ به‌عنوان گام پس از دسترسی به شبیه‌ساز ثبت شد (SECURITY-REVIEW §۱).
- آزمون‌های مرزی قفل (بند ۵ دستور): عبور از زمان قفل (۱ms قبل/در لحظه پایان/قفل دوم پس از خطای جدید)، موفقیت پس از قفل، **پایداری قفل پس از بازسازی store (bسته/بازشدن اپ)**، رکورد خراب بدون کرش، رکورد legacy با پین غلط بدون مهاجرت، پاک‌کردن داده اپ (CR-10 — رفتار ذاتی اندروید، صادقانه).
- نتیجه واقعی (از XML آرتیفکت run #20): **۷۴ تست، ۰ شکست** (ParentCredentialStoreTest: ۶→۱۳).
- پاک‌کردن داده اپ/نصب مجدد (بند ۶): گیت ریست می‌شود ولی داده کودک هم با همان عمل پاک می‌شود — رفتار ذاتی Sandbox اندروید؛ در SECURITY-REVIEW مستند شد. هیچ راه‌حل ساختگی اضافه نشد.

**فرمان‌ها:** کدنویسی + `git push` + API: `/actions/runs`، `/actions/jobs/*/logs`، دانلود آرتیفکت test-results و تجزیه XML.

**گام بعد:** فاز ۳ — پایگاه داده و حریم خصوصی (CR-03، CR-04، CR-05، MigrationTestHelper).

## فاز ۳ و ۴ — پایگاه داده/حریم خصوصی (CR-03/04/05) و صف همگام‌سازی (CR-02) + کشف باگ بحرانی CR-12 (2026-10-30)

**وضعیت: تکمیل‌شده (با دو چرخه CI صادقانه)**

- کامیت‌ها: `35ab8ff` (فاز ۳) → CI قرمز (run #24/#25): **کشف باگ بحرانی CR-12** → `cd750a6` (اصلاح CR-12) + `ac11f04` (فاز ۴) → CI قرمز (run #26/#27): دو آزمون با ادعای غلط/قدیمی → `82d8306` → **CI سبز: run #28 (id 41015402479) و #29 (id 41015407481)**.
- **CR-12 (بحرانی، کشف با آزمون):** موجودیت‌های Room و بسته خروجی فاقد `@Serializable` بودند؛ کد کامپایل می‌شد ولی `json.encodeToString` در runtime خطای SerializationException می‌داد → ثبت تلاش، ساخت پروفایل، ذخیره تسلط، خروجی و حذف روی دستگاه واقعی کرش می‌کرد. تست‌های قبلی هرگز مسیر LearningRepository را نکوبیده بودند. اصلاح: افزودن @Serializable به ۵ موجودیت + ChildDataExportBundle.
- CR-03: `pendingCount()` اکنون `SELECT COUNT(*)` است؛ آزمون SQL-count.
- CR-04: حذف کامل، سنگ‌قبر PROFILE_DELETE را در صف نگه می‌دارد (حق فراموشی برای سرور آینده)؛ حذف دوباره دوباره‌نویسی نمی‌کند (idempotencyKey)؛ متن UI داشبورد والد به‌روز شد.
- CR-05: `revokeConsent` + `isConsentGranted`؛ پس از لغو، ثبت محلی ادامه دارد ولی هیچ عملیات جدید sync صف نمی‌شود؛ خود اعلان لغو صف می‌شود.
- CR-02: قرارداد `SyncTransport` (Success/Retryable/Permanent)؛ بدون سرور (transport=null) صف برای همیشه PENDING می‌ماند و شمارنده‌ها بی‌حرکت‌اند (رفتار قدیمی: DEAD_LETTER کاذب پس از ۵ دور محلی)؛ dead-letter فقط پس از ۵ تلاش واقعی موقت یا ۱ تلاش دائمی؛ ۶ آزمون چرخه کامل با فیک‌های فقط-آزمونی.
- MigrationTestHelper (بند ۴): فایل اسکیمای `1.json` هرگز export نشده (نسخه ۱ منتشر نشده) → Helper برای v1 قابل استفاده نیست؛ آزمون دستی DDL حفظ شد و استفاده از Helper برای مهاجرت‌های آینده (با export خودکار schema از همین نسخه) در WORKLOG ثبت شد.
- رمزنگاری پایگاه داده (بند ۹): نیازمندی بررسی و گزینه‌ها (SQLCipher و هزینه/مهاجرت) در SECURITY-REVIEW ثبت شد؛ **هیچ ادعای رمزنگاری** انجام نشد.
- نتیجه واقعی (XML آرتیفکت run #28): **۸۵ تست، ۰ شکست** (AppDatabaseTest 7، LearningRepositoryPrivacyTest 4، SyncManagerOutboxTest 6، ParentCredentialStoreTest 13).

**گام بعد:** فاز ۵ — crash-recovery و شرایط خطا؛ سپس فاز ۶ — شبیه‌ساز CI و instrumentation.

## فاز ۵ — آزمون‌های property-based با seed ثبت‌شده، لبه‌های AdaptiveEngine و crash-recovery (2026-10-30)

**وضعیت: تکمیل‌شده (با یک چرخه CI صادقانه)**

- کامیت‌ها: `ad9a16e` (تست‌های فاز ۵) → CI قرمز (run #35): خطای کامپایل — import ناموجود در آزمون رگرسیون CR-12 → `a4ad55f` جایگزینی probe موقت با آزمون رگرسیون واقعی → `56fbd7e` (import entityهای ناموجود؛ تشخیص صادقانه از CI) → سبز در runهای بعدی تا `797cdb9`.
- **Property round-trip چرتکه (بند ۳ دستور):** سه seed مستقل ثبت‌شده — `1L`, `123456789L`, `987654321L` — هر یک ۲۰۰۰ عدد در بازه 0..99999 (AbacusEngineTest، `property round trip holds across multiple seeds - expanded phase 5 coverage`) = ۶۰۰۰ تبدیل دوطرفه بازتولیدپذیر؛ seedها در کد تست ثابت‌اند.
- **چرخه‌های reset/صفر/ظرفیت (بند ۴):** `state survives full reset and rebuild cycle repeatedly` — ۵۰ چرخه reset/rebuild + آزمون‌های مرزی انتقال/قرض زنجیره‌ای در AbacusBoundaryTest (۱۴ آزمون).
- **AdaptiveEngine با داده کم/پاسخ متناقض (بند ۶):** `alternating correct and incorrect answers hold at learning without promotion (contradictory evidence)` — شواهد متضاد متناوب، ارتقا را مسدود و در LEARNING نگه می‌دارد؛ `missing prerequisite mastery routes back to prerequisite check` برای داده ناکافی.
- **اعتبارسنجی کلید پاسخ همه درس‌ها (بند ۷):** گسترش CurriculumValidatorTest (۵→۶) — ساختار و کلید پاسخ هر ۶ درس × ۵ تمرین L0..L5 بررسی می‌شود.
- **آزمون crash-recovery (بند ۸):** `ProcessDeathRecoveryTest` روی فایل واقعی Room (Robolectric + tmpdir): بستن اجباری (close بدون unregister) → بازگشایی → ادامه درس؛ `dataSurvivesForcedCloseAndLessonContinuesAfterRelaunch` (پروفایل/رضایت/تلاش‌ها/تسلط/outbox و idempotencyKey پس از restart دست‌نخورده) و `relaunchWithEmptyDatabaseIsCleanState_notCorruption`.
- **رگرسیون CR-12:** `EntitySerializationRegressionTest` — همه ۵ موجودیت Room + ChildDataExportBundle چرخه کامل kotlinx-serialization.

**نتیجه واقعی (XML آرتیفکت test-results از run #60، کامیت `797cdb9`):** **۹۲ تست واحد، ۰ شکست، ۰ خطا** — core-domain: AbacusBoundaryTest 14، AbacusEngineTest 9، AdaptiveEngineTest 9، ErrorClassifierTest 9، CurriculumValidatorTest 6، ParentReportBuilderTest 5، SyncConflictResolverTest 5 (جمع ۵۷)؛ app/Robolectric: ParentCredentialStoreTest 13، AppDatabaseTest 7، SyncManagerOutboxTest 6، LearningRepositoryPrivacyTest 4، ProcessDeathRecoveryTest 2، AppDatabaseMigrationTest 1، CurriculumAssetPresenceTest 1، EntitySerializationRegressionTest 1 (جمع ۳۵).

**فرمان‌ها:** کدنویسی + `git push` + API آرتیفکت‌ها و تجزیه XML.

**گام بعد:** فاز ۶ — شبیه‌ساز CI (KVM در GitHub-hosted)، instrumentation و اسکرین‌شات واقعی.
