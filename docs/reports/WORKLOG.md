# WORKLOG — دفتر کار مرحله‌به‌مرحله

هر ورودی: وضعیت، کامیت، فایل‌ها، فرمان‌های واقعاً اجراشده، مشکلات و گام بعد. این فایل طبق قاعده ۶ دستور کارفرما پس از هر مرحله به‌روزرسانی می‌شود.

---

## فاز ۰ — تثبیت وضعیت واقعی مخزن (2026-10-29)

**وضعیت: تکمیل‌شده**

- کامیت شروع فاز: `e623aa0` (head شاخه `feat/ucmas-abacus-mvp`)
- **کشف و بررسی تغییر هم‌زمان:** کامیت `e623aa0` توسط مالک مخزن (aresmaeily2) push شده بود («docs: align docs/product/STATUS.md with final CI run #11»). بازبینی شد: تغییر ۵ خطی معقول و صحیح در `docs/product/STATUS.md` (ارجاع CI از run #8 به run #11 و برچسب شواهد قدیمی). تصمیم: **حفظ بدون بازنویسی**؛ local با `git pull --ff-only` همگام شد.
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

## فاز ۶ — شبیه‌ساز CI، instrumentation، اسکرین‌شات واقعی و کارایی (2026-10-30)

**وضعیت: تکمیل‌شده (با ۲۱ fix و چرخه‌های CI صادقانه)**

- **زیرساخت:** job جدید `instrumentation` در `android-ci.yml` فقط روی push/workflow_dispatch (کنترل هزینه)؛ GitHub-hosted `ubuntu-latest` با KVM، شبیه‌ساز API 30 (google_apis، x86_64، pixel_5، swiftshader_indirect، بدون پنجره). Build از clone تمیز (فاز ۸).
- **آزمون سفر واقعی (`JourneyInstrumentedTest`، ۶ آزمون + ۱ آزمون کارایی `AbacusTouchPathPerfTest`):** آنبوردینگ (ساخت پروفایل «آرش»، ۷-۹ سال) ← خانه ← درس تشخیصی با چرتکه واقعی ← بازخورد آموزشی خطا (FR-06) ← تنظیمات ← قفل والد (تعیین پین 1234 + چالش بزرگسال واقعی حل‌شده از متن) ← داشبورد والد ← خروجی JSON (پیام موفقیت واقعی) ← پین نادرست 9999 ← حذف کامل پروفایل (FR-12) ← بازگشت به آنبوردینگ. هیچ mock یا داده ساختگی؛ Room واقعی.
- **تعداد fixها: ۲۱** — مهم‌ترین درس‌های ریشه‌ای (همه با شواهد XML/درخت UI/آرتیفکت):
  - fix 1-8: race فریم اول، importهای ناقص، wait اشتباه روی دیالوگ خروجی (inline Text بود)، اسکرول کامپوزیتی به‌جای swipe
  - fix 12: `connectedDebugAndroidTest` پس از اجرا اپ را UNINSTALL می‌کند و شواهد filesDir پاک می‌شد (run #58/#60) → نصب صریح + `am instrument` مستقیم
  - fix 13: بستن IME با KEYCODE_ESCAPE (۱۱۱) پس از هر تایپ — espresso-core در کلاس‌پاث نبود (از .module Maven تأیید شد)
  - fix 14: import `assert` (شکست صادقانه run #62)
  - fix 15: خروجی `am instrument -w`ِ موفق فقط «OK (n tests)» دارد؛ `Failures:/Errors:` فقط در شکست چاپ می‌شود (run #64: ۷/۷ پاس ولی verdict قرمز)
  - fix 16-18: فریم‌بافر شبیه‌ساز swiftshader چند فریم عقب است — «دو فریم یکسان» برای فریم گیرکرده هم صادق است؛ معیار نهایی: تمایز از اسکرین‌شات مرجع قبلی + ثبات دو فریم متوالی
  - fix 17: هر خطِ script در شل جدا اجرا می‌شود — متغیر بین خط‌ها باقی نمی‌ماند؛ verdictها تک‌خطی شدند (run #68: verdict تکرار باطل بود — false green)
  - fix 19: pull شواهد «قبل از» verdict — در شکست هم شواهد کامل آپلود می‌شود (run #72)
  - fix 20/21 (ریشه‌های واقعی 04==05 و flake t02): `waitAnyOf` با دکمه‌های پیش از بازخورد راضی می‌شد («راهنما»/«بررسی پاسخ» قبلاً روی صفحه‌اند)؛ و نوار اقدام با متن بلند سؤال زیر لبه دید می‌افتاد (شواهد run #76: دکمه در t=2236 ولی viewport تا b=2208 — کلیک به بیرون viewport می‌رفت). اصلاح: انتظار فقط «تلاش دوباره» + scroll کامپوزیتی به دکمه.
  - a11y (بند ۶ مرحله ۶): `selected` semantics روی کارت‌های گروه سنی (TalkBack اکنون «انتخاب‌شده» را اعلام می‌کند) + اهداف لمسی از قبل ≥۴۸dp
- **verdictهای سخت CI (همه در run #78 سبز):** `INSTRUMENTATION_TESTS_OK` (۷/۷)، `SCREENSHOTS_OK (>=10)`، `NO_DUPLICATE_SCREENSHOTS` (md5 تکراری = شکست job)، `PERF_REPORT_OK`.
- **شواهد نهایی (run #78 push — id 41069291572، کامیت `58945c5`):**
  - ۷/۷ instrumentation پاس (۶ سفر + ۱ کارایی)
  - **۱۳ اسکرین‌شات واقعی** بدون تکرار (md5 همه یکتا)، 1080×2340: آنبوردینگ، آنبوردینگ-پرشده، خانه («سلام آرش!»)، درس-تشخیصی، بازخورد-خطا (راهنمای گام‌به‌گام + چرتکه سوروبان کامل)، تنظیمات، قفل-والد، داشبورد-گزارش، داشبورد-داده، نتیجه-خروجی-JSON، پین-نادرست، دیالوگ-تأیید-حذف، آنبوردینگ-پس-از-حذف
  - متادیتای دستگاه: Android 11 (API 30)، `sdk_gphone_x86_64` x86_64، 1080×2340 @440dpi، fingerprint `RSR1.240422.006`
  - **گزارش کارایی مسیر لمس:** ۲۰۰۰ تکرار (۲۰۰ warmup) — avg 38.8µs، p50 12µs، p95 41µs، max 10.72ms — هدف PRD 100ms **با ضریب اطمینان بالای ۲۴۰۰× در p95**؛ یادداشت صادقانه: شبیه‌ساز، دستگاه مرجع فیزیکی نیست
  - APK دیباگ: ۸٬۴۶۶٬۷۵۷ بایت، SHA-256 `0efd55021c509848092d631f77f85177ea3aa2f9abd78434ba0cdec68132158e`
  - ۹۲ تست واحد (XML آرتیفکت) + lint ۰ خطا / ۱۸ هشدار / ۰ اطلاع
- **مجموع: ۹۹ آزمون (۹۲ واحد + ۷ دستگاه)، ۰ شکست.**

**فرمان‌ها:** کدنویسی + `git push` + API (runs/jobs/logs/artifacts) + تجزیه XML/PNG (PIL) + sha256sum.

**گام بعد:** فاز ۷ (FR-13 صوت واقعی، تصمیم FR-14، انتقال رشته‌ها)؛ TalkBack/دستگاه فیزیکی همچنان به دستگاه واقعی وابسته است (L-8).

## فاز ۷ — انتقال رشته‌های Compose به منابع + FR-13 صوت واقعی (2026-10-30)

**وضعیت: تکمیل‌شده (۶ کامیت، ۶ چرخه CI صادقانه — نهایی سبز در run #93)**

### فاز ۷-a — انتقال رشته‌ها (کامیت `bae4e11` — شواهد run #82 سبز)

- **۹۳ رشته منبع** در `res/values/strings.xml` از ۷ صفحه Compose استخراج شد (Lesson، Home، Onboarding، Settings، ParentGate، ParentDashboard، InteractiveAbacus) — **متن‌ها عیناً و بایت‌به‌بایت حفظ شدند** تا آزمون‌های instrumentation بدون تغییر سبز بمانند (مقایسه بایتی «حذف کامل» بین منبع و آزمون: EQUAL=True).
- نقاط غیر-composable (coroutine/onClick) با `context.getString` حل شدند؛ `contentDescription`ها بیرون از `semantics{}` resolve شدند (stringResource فقط در scope composable مجاز است).
- دو رشته بلااستفاده قبلی (`parent_gate_title`، `privacy_note`) اکنون واقعاً استفاده می‌شوند → **lint از ۱۸ به ۱۶ هشدار کاهش یافت** (run #82: ۱۶ هشدار، ۱ اطلاع؛ ۹۲ تست واحد سبز).
- رشته‌های LessonViewModel (۶ عدد) عمداً در Kotlin ماندند — خروجی state بیرون از composition است؛ الگوی Resource-ID در state برای locale دوم کار آینده است (ADR-14).
- **نتیجه واقعی run #82 (push، id 41073337956، کامیت `bae4e11`):** ۹۲ تست واحد XML، ۰ شکست؛ lint ۱۶ هشدار/۱ اطلاع؛ instrumentation ۷/۷ سبز.

### فاز ۷-b — FR-13 صوت واقعی (کامیت‌ها تا `8f5adee` — نهایی سبز run #93)

**پیاده‌سازی:**
- `audio/SpeechEngine` (قرارداد تست‌پذیر) + `audio/AndroidSpeechEngine` (TTS سیستم فارسی: fa-IR سپس fa؛ سرعت ۰.۹۵؛ init **خارج از رشته UI** روی executor تک‌رشته‌ای — اگر سرویس گوینده کند/معیوب باشد رشته UI هرگز مسدود نمی‌شود؛ race init همگام با holder حل شد) + `audio/LessonAudio` (گیت واقعی `audioEnabled` والد؛ ساخت تنبل؛ گفتن سؤال تازه + بازخورد «تیتر. توضیح»؛ release هنگام خروج از درس).
- اتصال: MainActivity با DisposableEffect، LessonScreen با LaunchedEffect روی promptFa/feedback.
- `LessonAudioTest` (۵ آزمون JVM): خاموش→هیچ گوینده‌ای ساخته نمی‌شود؛ روشن→سؤال+بازخورد گفته می‌شود و گوینده یک‌بار ساخته می‌شود؛ سؤال خالی نادیده؛ release→shutdown؛ پس از release موتور تازه.
- `AudioAvailabilityInstrumentedTest` — **probe اطلاعاتی** (نه گیت کیفیت): نتیجه هرچه باشد صادقانه در `reports/tts_availability.txt` (پول‌شده به device-capture) و logcat ثبت می‌شود.

**زنجیره چرخه‌های CI با ریشه‌یابی (همه با شواهد):**
- **run #84 (گیر، لغو):** probe آلفابتیک اول اجرا می‌شد و TTS روی شبیه‌ساز `-noaudio` هرگز پاسخ نداد → گیر تا گارد ۴۵ دقیقه‌ای. درس: کاوشگر بی‌مرز نباید قبل از شواهد مسیر اصلی اجرا شود.
- **run #86 (dispatch، شکست):** probe شکست صادقانه (init=-1) + **کرش t01 در teardown Compose** («Must run runDetachLifecycle()…») با فقط ۱ اسکرین‌شات → فرضیه آلودگی فرآیند توسط probeِ اول.
- **run #87 (fix1 — شکست صادقانه):** دوفراخوانی مجزا (مسیر اصلی اول، probe آخر با timeout شل ۱۸۰ ثانیه) → کرش t01 **ناپدید شد** (فرضیه آلودگی تأیید)؛ probe در ۰.۰۲ ثانیه ثبت شد؛ ولی **t06** دکمه «حذف کامل» را نیافت (۱ شکست از ۷).
- **run #89 (fix2 — شکست صادقانه):** ۷/۷ پاس ولی **گارد md5 اسکرین‌شات تکراری**: 10==11 — داشبورد «داده کافی نیست» آن‌قدر کوتاه است که swipe کور هیچ حرکتی نمی‌دهد و دو کپچر واقعاً یکسان‌اند (false positive گارد؛ خود گارد درست عمل کرد).
- **run #91 (fix3 — شکست صادقانه با تشخیص قطعی):** ۶/۷؛ t06 مجدد — این بار **dump درخت UI** نشان داد صفحه پشت‌زمینه «داشبورد والد» است، یعنی **دیالوگ بسته شده**. ریشه: اگر IME هنگام `keyevent 111` فوکوس نداشته باشد، ESCAPE به اپ می‌رسد و دیالوگ را می‌بندد (run #82 با IME باز سبز مانده بود — race زمانی، نه رگرسیون متن).
- **run #93 (fix4 — سبز کامل):** اپ اکنون متن تأیید نیمه‌تمام را هنگام بستن دیالوگ پاک می‌کند (رفتار درست محصول) و t06 بازکردن-مجدد قطعی دارد (دیالوگ دوباره، تایپ روی فیلد تازه، بستن IME — این بار ESCAPE فقط IME را می‌بندد) → **۷/۷ + probe ۱/۱ + ۱۳ اسکرین‌شات یکتا**.

**شواهد نهایی (run #93، push، id 41090175173، کامیت `8f5adee`):**
- ۹۷ تست واحد (XML: ۵۷ core-domain + ۴۰ app)، ۰ شکست/خطا
- instrumentation: `OK (7 tests)` مسیر اصلی + `OK (1 test)` probe اطلاعاتی
- probe صوتی ثبت صادقانه: `TTS init callback arrived with status=-1; engines=[]` + logcat `AppsFilter: ir.abacus.kids -> com.google.android.tts BLOCKED` — **شبیه‌ساز CI اصلاً سرویس TTS ندارد**؛ اپ کاهش شایسته را نشان داد (بدون صدا، بدون کرش). سنجش گوینده فارسی روی دستگاه فیزیکی در L-2 باقی است.
- ۱۳ اسکرین‌شات 1080×2340 بدون تکرار؛ کارایی p50=10µs، p95=16µs، avg=49.3µs، max=23ms
- APK: ۸٬۴۸۵٬۱۸۵ بایت، SHA-256 `61ad48bdff83f5a99ee170d6587eef057803cfa7a283e70c4e5463ee7984fcdf`
- lint: ۰ خطا / ۱۶ هشدار / ۱ اطلاع
- **مجموع: ۱۰۵ آزمون (۹۷ واحد + ۸ دستگاه)، ۰ شکست**

**تصمیم‌ها:** ADR-14 (رشته‌ها→منابع؛ دامنه: chrome Compose) و ADR-15 (FR-13=TTS سیستم؛ FR-14 و L6/L7 خارج از MVP باقی می‌مانند و نیازمند تصمیم/تأیید صریح کارفرما هستند — هیچ محتوای جدید بدون امضای متخصص).

**فرمان‌ها:** کدنویسی + `git push` + API (runs/jobs/logs/artifacts/dispatch/cancel) + تجزیه XML/PNG/sha256 + مقایسه بایتی رشته‌ها.

**گام بعد:** فاز ۸ — وابستگی‌ها/امنیت (dependency scanning، بازبینی مجوزها، pin Actions، build از clone تمیز، SHA-256 APK مرتبط با کامیت)؛ سپس فاز ۹ (پایلوت/متخصص — بلاکر انسانی).

### فاز ۷ — ادامه: fix5 و شواهد نهایی (2026-10-30، ادامه بخش بالا)

- **run #95 (کامیت docs `5a47e43` — کد همان `8f5adee` سبز #93 — شکست صادقانه):** t01 شکست خورد؛ failure-context نشان داد فیلد نام هنوز فوکوس‌دار و viewport تا b=1523 (IME باز) است در حالی که دکمه ساخت در y≈1712 است — **ESCAPE قبل از بازشدن کامل IME گم شده بود** (روی دیگر سکه race #91) و کلیک بیرون از viewport گم می‌شد؛ t02..t06 آبشارانه (DB خالی → آنبوردینگ همه‌جا).fix5: اسکرول کامپوزیتی به کارت گروه سنی و دکمه ساخت پیش از کلیک (الگوی fix 21) — کامیت `58275a3`.
- **run #97 (push، id 41095855929، کامیت `58275a3`) — سبز کامل:** ۹۷ تست واحد (XML، ۰ شکست) + ۷/۷ instrumentation + probe اطلاعاتی (ثبت همان شواهد: status=-1، engines=[]) + ۱۳ اسکرین‌شات یکتا + lint ۱۶ هشدار/۱ اطلاع + APK ۸٬۴۸۵٬۰۶۱ بایت SHA-256 `1e6cb9971d8a62c878382e0796a9c82965cb0d63bfc6ab71bf1111697b74464f` + کارایی p50=12µs، p95=21µs، avg=76.4µs، **max=77.8ms — حتی حداکثر زیر هدف ۱۰۰ms**.
- اسناد و متن PR #2 با مجموعه شواهد واحد run #97 هماهنگ شدند (این کامیت).


## فاز ۸ — امنیت زنجیره تأمین، permissions، secret scan و hardening بکاپ (2026-10-30)

**وضعیت: تکمیل‌شده (بندهای قابل اجرای بدون وابستگی بیرونی؛ R8 به گیت فاز ۱۲ موکول شد — عمداً)**

- **secret scan واقعی:** ۹ الگوی توکن/کلید/رمز (GitHub PAT/fine-grained، AWS، private key، JWT، Slack، کلید/رمز hardcode و…) روی ۷۸ فایل متنی مخزن → **صفر یافته** (`scripts/secret_scan.py`). هیچ jks/keystore/p12 در مخزن نیست؛ `.env.example` فقط placeholder است.
- **Dependabot vulnerability alerts + automated security fixes فعال شدند** (قبلاً غیرفعال بودند — API `PUT` → 204): نتیجه اسکن واقعی GitHub Advisory DB روی گراف وابستگی: **۰ هشدار باز**. dependency graph هم فعال شد (SBOM کامل پس از ثبت گراف در push).
- **بازبینی workflow:** `permissions: contents: read` (حداقلی، بدون secret) + pin همه اکشن‌ها با SHA — از فازهای قبل درست بود و تأیید مجدد شد.
- **بازبینی مجوزهای Android:** هیچ مجوزی در manifest اعلان نشده است (ادعای آفلاین/بدون شبکه معتبر می‌ماند).
- **سخت‌سازی بکاپ:** `allowBackup=false` قبلاً بود؛ اکنون `dataExtractionRules` (API 31+) و `fullBackupContent` (API ≤30) با exclude کامل اضافه شدند — هیچ داده کودکی به سرویس بکاپ سیستم نمی‌رود (FR-12/PRIV-01)؛ هشدار lint `DataExtractionRules` هم رفع شد (انتظار: ۱۶→۱۵ هشدار).
- **R8/minify (بند بررسی):** `isMinifyEnabled=false` در release فعلی است؛ فعال‌سازی کورکورانه انجام نشد چون نیازمند قواعد keep برای kotlinx-serialization/Room و **آزمون واقعی نصب/اجرای release امضاشده** است — به‌عنوان گیت فاز ۱۲ (Release) ثبت شد.
- **build از clone تمیز:** هر اجرای CI از checkout تازه build می‌کند — همین الگو ادامه دارد (شواهد run #97/#99).

**فرمان‌ها:** secret scan محلی، API (vulnerability-alerts/automated-security-fixes/dependency-graph/SBOM)، بازبینی manifest و gradle.

### فاز ۸ — ادامه: submission واقعی گراف و یافته مهم شاخه پیش‌فرض (2026-10-30)

- `dependency-graph: generate-and-submit` به setup-gradle جاب build اضافه شد؛ `contents: write` **فقط** به همان جاب داده شد (instrumentation همچنان read).
- **یافته با شواهد لاگ #103:** هر ۴ snapshot گراف «accepted» شد ولی GitHub اعلام کرد «not for the default branch — it will not update dependency results for the repository». یعنی اسکن مخزن‌سطحی Dependabot/SBOM **پس از Merge به main** فعال می‌شود (که عمداً در گیت تأیید کارفرماست).
- پاسخ صادقانه: فهرست دستی وابستگی‌های مستقیم (۱۱ مورد با نسخه، همه از Maven Central/Google Maven) در SECURITY-REVIEW §۴.۲.۱ ثبت شد؛ وضعیت گراف در همان جدول به‌روز شد.

## تثبیت نهایی پیش از ممیزی مستقل — مأموریت تکمیلی کارفرما (2026-10-31)

**وضعیت: تکمیل‌شده (بدون هیچ تغییر کد — فقط مستندات؛ متن PR از طریق API به‌روز شد)**

- **هویت پایه شواهد:** head شاخه پیش از این کامیت: `6062ed8` — تأیید از API (branch endpoint + run head_sha) و `git fetch` (کلون محلی در محیط resetشده روی head قدیمی `bd5f16c` با ۷۳ فایل تغییرِ صرفاً قدیمی بود؛ پس از بایگانی diff به‌عنوان بیمه، با `git reset --hard origin/feat/ucmas-abacus-mvp` دقیقاً هم‌تراز شد — status صفر). **run #107 (push، id 41108079988) هر دو جاب سبز روی همین SHA** — از API تأیید شد. run #108 (pull_request، id 41108086473، همان کامیت): فقط build-and-test سبز؛ جاب instrumentation طبق طراحی workflow (`if: push || workflow_dispatch`) `skipped` — با #107 اشتباه گرفته نشد.
- **بخش A — استخراج مجدد شواهد از آرتیفکت‌های واقعی #107** (هر ۵ آرتیفکت دانلود و تجزیه شد — هیچ عددی از runهای قبلی به این کامیت نسبت داده نشد):
  - `test-results` (zip `d3f47425…`): ۱۷ XML — core-domain: ۷ کلاس/۵۷ تست؛ app (`testDebugUnitTest`): ۹ کلاس/۴۰ تست (۳۵ Robolectric + ۵ LessonAudioTest روی JVM)؛ جمع ۹۷، صفر شکست/خطا/skip — شمارش بدون دوباره‌شماری (دو ماژول مجزا).
  - `instrumentation-results` + `device-capture`: `OK (7 tests)` (۶ سفر + ۱ کارایی، ۱۰۹.۶ ثانیه) + `OK (1 test)` probe اطلاعاتی (status=-1، engines=[] — همان ثبت صادقانه L-2).
  - `lint-report`: ۰ خطا، ۱۵ هشدار (GradleDependency ۱۲، ModifierParameter ۱، MonochromeLauncherIcon ۱، OldTargetApi ۱)، ۱ اطلاع (AutoboxingStateCreation).
  - `app-debug-apk`: ۸٬۴۸۶٬۳۹۰ بایت، SHA-256 `092df533785d9c17522c09c29e8d868fcb01eb5f34531507054645a9413dd2ab` (روی فایل واقعی دانلودشده).
  - ۱۳ اسکرین‌شات 1080×2340: همه PNG معتبر، md5 یکتا (سه نمونه بازبینی بصری شد: خانه، داشبورد والد، دیالوگ تأیید حذف)؛ کارایی: avg=28.9µs، p50=9µs، p95=14µs، max=5.14ms (هدف ۱۰۰ms؛ شبیه‌ساز — دستگاه مرجع فیزیکی باقی است)؛ متادیتا: Android 11 (API 30)، sdk_gphone_x86_64، x86_64، 440dpi، fingerprint `RSR1.240422.006`.
  - لاگ جاب build #107: چهار `BUILD SUCCESSFUL` + «Enabling dependency graph generation» + سه snapshot گراف نوشته/submit شد.
- **بخش D — بازتأییدی امنیت:** PBKDF2WithHmacSHA256 (۱۲۰k تکرار، salt ۱۶ بایتی، فرمت نسخه‌دار، مهاجرت شفاف legacy) با کد `ParentCredentialStore` و ۱۳ آزمون کلاس `ParentCredentialStoreTest` هم‌خوان است؛ **Keystore صادقانه «پیاده‌سازی/آزمون‌نشده» باقی است** (L-10)؛ هیچ jks/keystore/p12 در مخزن؛ پویش الگوهای توکن/کلید (`ghp_/gho_/github_pat_/AKIA/private key/AIza`) روی **کل تاریخچه git** (`git log -p --all`) و کلون تمیز → صفر؛ `permissions` workflow (read + write فقط جاب build برای گراف) و pin SHA هر ۵ اکشن بازبینی شد؛ Dependabot: `GET /vulnerability-alerts` → 204، `GET /automated-security-fixes` → `{"enabled":true,"paused":false}` — **بدون فایل `dependabot.yml` روی هیچ شاخه‌ای** (version updates فعال نیست)؛ SBOM API اکنون فقط بسته ریشه (۱ package) — نتایج مخزن‌سطحی فقط از شاخه پیش‌فرض. هیچ ادعای رمزنگاری دیتابیس در اسناد نیست (SECURITY-REVIEW §۳ صادقانه: بدون ادعا).
- **بخش E — کامل بودن مخزن:** کلون تمیز: ۸۱ فایل، status صفر، فهرست فایل‌ها == مخزن محلی (بعد از reset). **بازتولید:** kotlinc 1.9.24 + JUnit4 روی کلون تمیز → `OK (57 tests)` (هم‌نتیجه CI کلاس‌به‌کلاس). کلون از شبکه GitHub در این sandbox سه بار timeout شد (محدودیت محیط اجرا) — هم‌ارزی GitHub با `git fetch` (آبجکت‌های یکسان) + API head SHA تضمین و همین در WORKLOG ثبت شد. هیچ فایل ضروری فقط-محلی وجود ندارد؛ `local.properties`/`.env` ignore شده‌اند.
- **بخش B — هماهنگ‌سازی ۱۲ سند:** README، STATUS، TESTING، RELEASE-READINESS، KNOWN_LIMITATIONS، SECURITY-REVIEW، CODE_REVIEW_FINDINGS، AUDIT، TRACEABILITY، CURRICULUM_REVIEW، DECISIONS و همین WORKLOG — همه ارجاع‌های «شواهد فعلی» به run #107 @ `6062ed8` منتقل و اعداد از آرتیفکت همان run بازنویسی شد (APK قدیمی `1e6cb997…`/`61ad48bd…`/`1b9de243…`/`0efd5502…` فقط تاریخی ماند)؛ run #97 به‌عنوان شاهد تاریخی حفظ شد؛ وضعیت instrumentation push در برابر pull_request جدا توضیح داده شد؛ جدول شاخص شواهد AUDIT §۶.۲ با #107/#108 به‌روز شد.
- **بخش C — متن PR #2:** عنوان دیگر «تأیید صوت فارسی واقعی» را نمی‌گوید (تمایز «پیاده‌سازی TTS» از «تأیید کیفیت گوینده روی دستگاه فیزیکی»)؛ لینک CI مرجع → run #107؛ اعداد از آرتیفکت #107؛ وضعیت Dependabot/dependency graph دقیق شد؛ FR-14 و L6/L7 خارج از MVP ماندند؛ SME/پایلوت مسدود انسانی باقی ماند.
- **گیت‌های انسانی باز ماندند:** فاز ۹ (امضای متخصص چرتکه + پایلوت واقعی با کودکان)، فاز ۱۱ (ممیزی مستقل امنیت/معماری/UX/محتوا/آزمون/کیفیت)، فاز ۱۲ (Release/انتشار — فقط با تأیید صریح کارفرما). **هیچ Merge و هیچ Release انجام نشد.**

**فرمان‌های واقعاً اجراشده:** API (branches/runs/jobs/artifacts+downloads/pulls GET+PATCH/logs/SBOM/vulnerability-alerts/automated-security-fixes/contents)، `git fetch`، `git reset --hard`، `git clone` محلی، تجزیه XML با پارسر مستقل، PIL روی PNG، sha256sum، بازتولید kotlinc+JUnit4، `rg` الگوهای secret روی تاریخچه.

**گام بعد:** push این کامیت → راستی‌آزمایی مجدد SHA/CI از API (run جدید push + pull_request) → ثبت نتیجه در گزارش تحویل و PATCH نهایی PR #2 → تحویل بسته شواهد به ممیز مستقل.
