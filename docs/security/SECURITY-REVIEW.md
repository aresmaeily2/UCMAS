# گزارش بازبینی امنیتی و حریم خصوصی (SECURITY-REVIEW.md)

تاریخ بازبینی: 2026-10-29 | شاخه: `feat/ucmas-abacus-mvp` | دامنه: PIN والد، ذخیره‌سازی داده کودک، خروجی داده، حذف کامل
روش: بازبینی سطر‌به‌سطر کد + آزمون‌های واقعی اجراشده (ParentCredentialStoreTest، AppDatabaseTest، AppDatabaseMigrationTest)

## ۱. قفل والد (PIN + چالش بزرگسال)

| کنترل | وضعیت | شواهد کد/آزمون |
|---|---|---|
| پین هرگز خام ذخیره نمی‌شود | ✅ | ParentCredentialStore: **PBKDF2WithHmacSHA256 با ۱۲۰٬۰۰۰ تکرار + salt تصادفی ۱۶ بایتی** (ارتقای CR-01، فرمت نسخه‌دار `pbkdf2-hmac-sha256$…`)؛ آزمون `pin is never stored in plaintext` + `saved pin uses versioned pbkdf2 format` |
| مقایسه زمان‌ثابت (ضد timing attack) | ✅ | `MessageDigest.isEqual` در verifyPin |
| اعتبارسنجی ورودی پین | ✅ | طول ۴..۸ رقم، فقط رقم؛ آزمون `pin length and character validation` |
| **محدودیت تلاش ناموفق (brute-force)** | ✅ **اصلاح‌شده + پایدار پس از بسته‌شدن اپ** (state در SharedPreferences؛ آزمون بازسازی store) | یافته بازبینی: پیش‌تر هیچ قفلی وجود نداشت و پین ۴ رقمی (۱۰٫۰۰۰ ترکیب) در معرض جستجوی فرسایشی بود. اصلاح (SEC-02): پس از ۵ تلاش ناموفق، قفل موقت ۳۰ ثانیه‌ای؛ موفقیت شمارنده را صفر می‌کند. آزمون‌های واقعی: `five wrong attempts lock the gate even for the correct pin`، `successful verification resets the failure counter`، `remaining lockout seconds...` |
| چالش ریاضی بزرگسال | ✅ | AdultChallengeGenerator (جمع دو عدد دو رقمی، تولید مجدد پس از خطا) |
| مسیر ورود به بخش والد | ✅ | MainActivity: تمام عملیات حساس (خروجی/حذف/تنظیمات) از داشبورد والدِ پشت ParentGate می‌گذرد |

**به‌روزرسانی 2026-10-30 (CR-01):** SHA-256 تک‌گذره با PBKDF2WithHmacSHA256 (۱۲۰k تکرار، salt تصادفی، خروجی ۲۵۶ بیتی، فرمت نسخه‌دار) جایگزین شد و رکوردهای قدیمی در نخستین ورود موفق به‌صورت شفاف مهاجرت می‌کنند (آزمون واقعی). **Android Keystore:** ارزیابی شد — برای اطمینان از رفتار KeyStore در همه API levelها آزمون instrumentation روی دستگاه لازم است؛ پس از دسترسی به شبیه‌ساز/دستگاه انجام می‌شود. پیش از هر sync سروری، بازبینی مجدد الزامی است.

## ۲. ذخیره‌سازی اطلاعات کودک

| کنترل | وضعیت | شواهد |
|---|---|---|
| کمینه‌سازی داده | ✅ | فقط نام مستعار اختیاری + گروه سنی؛ بدون نام واقعی/تاریخ تولد دقیق/کد ملی (Entity و فرم Onboarding) |
| ذخیره‌سازی خصوصی | ✅ | Room در `databases/` حافظه خصوصی اپ؛ SharedPreferences با MODE_PRIVATE |
| بدون مجوز شبکه/حساس | ✅ | AndroidManifest هیچ مجوزی ندارد (حتی INTERNET)؛ ارسال داده بیرونی به‌طور ساختاری ممکن نیست |
| غیرفعال‌سازی Backup | ✅ | `android:allowBackup="false"` — داده کودک به cloud backup سیستم نمی‌رود |
| بدون ثبت لاگ حساس | ✅ | بازبینی: هیچ Log.v/d از داده کودک یا پین در کد نیست (`rg "Log\." app/src/main` → فقط استفاده‌نشده) |
| exportSchema Room | ✅ | اسکیمای نسخه‌بندی‌شده در مخزن (بدون داده کاربر) |

## ۳. خروجی گرفتن داده (FR-12)

| کنترل | وضعیت | شواهد |
|---|---|---|
| خروجی کامل JSON شامل همه جداول کودک | ✅ | exportChildData: پروفایل + آخرین رضایت + تسلط‌ها + تمام تلاش‌ها |
| محل ذخیره ایمن | ✅ | `context.filesDir/exports/` — حافظه خصوصی اپ؛ بدون مجوز ذخیره‌سازی خارجی |
| بدون عبور از gate والد | ❌→✅ | مسیر دکمه خروجی فقط در ParentDashboardScreen (پشت ParentGate) قابل دسترسی است |
| رمزنگاری پایگاه داده | 🟡 بررسی‌شده، بدون ادعا | گزینه‌ها (SQLCipher و اثر بر مهاجرت/بازیابی) در DECISIONS ثبت شد؛ فعال‌سازی نیازمند تصمیم محصول + آزمون — تا آن زمان ادعای رمزنگاری نداریم |
| باگ CR-12 (کرش runtime در مسیر داده) | ✅ رفع شد (2026-10-30) | افزودن @Serializable؛ کشف توسط آزمون‌های فاز ۳ (run #24 قرمز → run #28 سبز) |
| رضایت نسخه‌بندی‌شده پیش از پردازش | ✅ | ConsentRecord با policyVersion="1.0.0-mvp" هنگام ساخت پروفایل ثبت می‌شود |

نکته بهبود بعدی: فایل خروجی پس از تولید در حافظه خصوصی باقی می‌ماند؛ افزودن «حذف فایل‌های خروجی» یا اشتراک سیستمی با انتخاب مقصد در گام بعد.

## ۴. حذف کامل داده‌ها (FR-12)

| کنترل | وضعیت | شواهد |
|---|---|---|
| حذف تراکنشی از همه جداول | ✅ | DAO.deleteEntireChildProfileData با @Transaction: attempts، skill_mastery، consent_records، sync_outbox (به‌جز سنگ‌قبر PROFILE_DELETE — CR-04)، child_profiles |
| آزمون واقعی حذف | ✅ | AppDatabaseTest: `deleteEntireChildProfileData removes all child data` |
| همگام‌سازی با صف خروجی | ✅ | enqueueProfileDeletion (عملیات DELETE در Outbox) برای سرور آینده |
| بازگردانی پس از حذف | ✅ | آزمون مهاجرت/بازگشایی DB پس از حذف، پایگاه داده خالی معتبر می‌ماند |

## ۴.۱ گوینده صوتی سیستم (TTS) — فاز ۷ (ADR-15)

- گفتار TTS **فقط متن محتوای درس** (دستور سؤال و بازخورد آموزشی) است؛ نام مستعار کودک یا هیچ داده هویتی هرگز گفته یا به گوینده فرستاده نمی‌شود.
- گوینده سیستم کاملاً روی خود دستگاه اجرا می‌شود؛ **هیچ مسیر شبکه‌ای جدیدی باز نمی‌شود** (ادعای «بدون مجوز شبکه» برقرار می‌ماند).
- init گوینده خارج از رشته UI است و در نبود گوینده/زبان فارسی، صادقانه غیرفعال می‌شود (بدون صدا، بدون کرش) — آزمون‌شده با probe اطلاعاتی run #93.

## ۴.۲ امنیت زنجیره تأمین و build (فاز ۸، 2026-10-30)

| بررسی | نتیجه واقعی | مدرک |
|---|---|---|
| secret scan کل مخزن (۹ الگوی توکن/کلید/رمز) | ✅ پاک — ۷۸ فایل، صفر یافته | `scripts/secret_scan.py` (اجرای واقعی محلی 2026-10-30)؛ **بازتأییدی 2026-10-31**: پویش الگوهای `ghp_/gho_/github_pat_/AKIA/private key/AIza` روی **کل تاریخچه git** (`git log -p --all`) و روی کلون تمیز `6062ed8` → صفر یافته |
| کلید امضا/keystore در مخزن | ✅ هیچ فایل jks/keystore/p12 وجود ندارد؛ release signing خارج از مخزن خواهد بود (فاز ۱۲) | جستجوی `git ls-files` + فایل‌سیستم |
| `.env.example` | ✅ فقط placeholder؛ بدون مقدار واقعی | بازبینی دستی |
| Dependabot vulnerability alerts + automated security fixes | ✅ فعال در سطح مخزن — بازتأییدی API 2026-10-31: `GET /vulnerability-alerts` → 204، `GET /automated-security-fixes` → `{"enabled":true,"paused":false}`. **اسکن مخزن‌سطحی پس از Merge به main** فعال می‌شود — GitHub نتایج وابستگی را فقط از شاخه پیش‌فرض می‌سازد (لاگ #103: «snapshot was accepted, but it is not for the default branch»). **فایل `dependabot.yml` (version updates) روی هیچ شاخه‌ای وجود ندارد** (بررسی `GET /contents/.github` روی هر دو شاخه، 2026-10-31) — یعنی Dependabot version-update PR ها فعال نیستند و فعال‌سازی آن‌ها تصمیم آینده است | API + لاگ جاب build-and-test #103/#107 |
| dependency graph / SBOM | ✅ submission واقعی در هر push (`dependency-graph: generate-and-submit`؛ جاب build `contents: write` دارد — تنها استثنا؛ instrumentation فقط read). لاگ run #107 (بازتأییدی 2026-10-31): «Enabling dependency graph generation» + سه snapshot نوشته و submit شد؛ SBOM مخزن‌سطحی پس از merge به main پر می‌شود (API SBOM اکنون فقط بسته ریشه — ۱ package). **فهرست دستی وابستگی‌ها (میان‌یار):** پایین این جدول | android-ci.yml + لاگ #107 + API SBOM |
| مجوزهای workflow | ✅ سطح workflow `permissions: contents: read` (حداقلی؛ هیچ secret استفاده نمی‌شود)؛ تنها استثنا: جاب build-and-test با `contents: write` برای submit گراف وابستگی — جاب instrumentation فقط read | android-ci.yml (بازتأییدی 2026-10-31) |
| pin اکشن‌ها | ✅ هر ۵ اکشن (`checkout`، `setup-java`، `setup-gradle`، `upload-artifact`، `android-emulator-runner`) با SHA کامل + برچسب نسخه | android-ci.yml (بازتأییدی 2026-10-31) |
| مجوزهای Android | ✅ **هیچ** مجوزی در manifest اعلان نشده (بدون شبکه — ادعای آفلاین معتبر) | AndroidManifest.xml |
| بکاپ/استخراج داده | ✅ `allowBackup=false` + `dataExtractionRules`/`fullBackupContent` با exclude کامل (فاز ۸ — سخت‌سازی جدید؛ هشدار lint DataExtractionRules هم رفع شد) | AndroidManifest.xml + res/xml/* |
| R8/minify در release | 🟡 `isMinifyEnabled=false` فعلاً — فعال‌سازی R8 نیازمند قواعد keep برای kotlinx-serialization/Room و **آزمون نصب/اجرای release امضاشده** است؛ گیت فاز ۱۲ (release) ثبت شد — کورکورانه flip نمی‌شود | app/build.gradle.kts §buildTypes |
| build از clone تمیز | ✅ هر اجرای CI از checkout تازه روی runner تازه build می‌کند (بدون وابستگی به cache محلی) — run #97/#99 | android-ci.yml + WORKLOG فاز ۶ |

### ۴.۲.۱ فهرست وابستگی‌های مستقیم (میان‌یار تا فعال‌شدن SBOM مخزن‌سطحی)

| وابستگی | نسخه | حوزه |
|---|---|---|
| androidx.compose:compose-bom | 2024.06.00 | UI (ui، material3 از BOM) |
| androidx.core:core-ktx | 1.13.1 | پایه اندروید |
| androidx.lifecycle:lifecycle-runtime-ktx / viewmodel-compose | 2.8.2 | چرخه حیات |
| androidx.activity:activity-compose | 1.9.0 | Activity/Compose |
| androidx.room:runtime/ktx/compiler (KSP) | 2.6.1 | پایگاه داده |
| androidx.work:work-runtime-ktx | 2.9.0 | کار پس‌زمینه (صف sync محلی) |
| org.jetbrains.kotlinx:kotlinx-serialization-json | 1.6.3 | serialization (موتور و محتوا) |
| org.jetbrains.kotlinx:kotlinx-coroutines-test | 1.8.1 | تست |
| junit:junit | 4.13.2 | تست |
| org.robolectric:robolectric | 4.12.2 | تست Robolectric |
| androidx.test:core-ktx | 1.5.0 | تست |

همه از مخازن رسمی Maven Central / Google Maven هستند؛ هیچ وابستگی از مخازن شخصی/رام‌شده وجود ندارد.

## ۵. جمع‌بندی ریسک

| # | ریسک | شدت | اقدام |
|---|---|---|---|
| R-1 | brute-force پین والد | متوسط | ✅ همین نسخه: قفل ۵ تلاش/۳۰ ثانیه + آزمون |
| R-2 | SHA-256 تک‌گذره برای پین | ✅ رفع شد (CR-01، 2026-10-30): PBKDF2-HMAC-SHA256 با ۱۲۰k تکرار + salt تصادفی + مهاجرت شفاف (ParentCredentialStoreTest، ۱۳ آزمون) | — |
| R-3 | بازبینی امنیت مستقل بیرونی (OWASP MASVS کامل) | کم برای MVP آفلاین | در صف کارهای بعدی؛ نیازمند بودجه/دسترسی |
| R-4 | باقی ماندن فایل خروجی در حافظه خصوصی | خیلی کم | پیشنهاد بهبود ثبت شد |

**نتیجه:** هیچ مسیر نشت داده بیرونی در MVP وجود ندارد (بدون مجوز شبکه). دو یافته اصلاح‌شده/ثبت‌شده و هیچ بلاکر امنیتی برای انتشار آلفای داخلی باقی نیست.

## ۶. بازبینی امنیتی ۲۰۲۶-۱۲-۱۳ (مأموریت نهایی)

| # | یافته | شدت | مسیر | اثر احتمالی | راهکار | نتیجهٔ آزمون پس از اصلاح |
|---|---|---|---|---|---|---|
| S1 | Guava 32.1.3 (GHSA-xxph-c9ww-hj94 / CVE-2026-102554) در classpath تستی/transitive | متوسط (فقط کتابخانهٔ تستی/transitive؛ مسیر سوءاستفاده در اپ آفلاین یافت نشد) | `app/build.gradle.kts` | — | قید Gradle به `guava:33.8.0-android` (PR #9، ادغام `e703452`) | OSV روی releaseRuntimeClasspath: ۰ یافته (Quality Gates روی main) |
| S2 | رمزنگاری پایگاه‌داده وجود ندارد | متوسط | `app/.../data/local/AppDatabase.kt` (Room v4) | دسترسی به دادهٔ پیشرفت کودک روی گوشی روت‌شده یا با دسترسی فیزیکی و دیباگ | SQLCipher یا EncryptedFile — **OWNER_DECISION_REQUIRED** | تغییری اعمال نشد. `allowBackup=false` و قواعد استخراج داده فقط کپی ابری/انتقال را می‌بندند و **به معنی رمزنگاری نیستند** |
| S3 | PIN والد | — | `ParentLock*` | حدس PIN | PBKDF2-HMAC-SHA256، ۱۲۰٬۰۰۰ تکرار، salt ۱۶ بایتی | تست‌های JVM سبز؛ رفتار PIN پس از Process Death روی دستگاه واقعی: BLOCKED |
| S4 | Logcat | کم | `MainActivity.kt`، `HomeScreen.kt`، `ParentDashboardScreen.kt`، `LessonViewModel.kt`، `LessonMediaRepository.kt`، `LessonVideoScreen.kt` | فقط برچسب ثابت + شیء استثنا لاگ می‌شود؛ نام، سن یا پاسخ کودک لاگ نمی‌شود | از PR #8 متن خام استثنا دیگر در UI کودک نشان داده نمی‌شود | بازبینی کد: هیچ فراخوانی لاگی دادهٔ پروفایل را چاپ نمی‌کند |
| S5 | FileProvider | کم | `AndroidManifest.xml` (`${applicationId}.exports`، exported=false، grantUriPermissions)، `res/xml/export_paths.xml` (فقط `files/exports/`)، `ExportShare.kt` (MIME `application/json`) | اشتراک ناخواسته فایل‌های دیگر | فقط یک پوشه باز است | ExportShareInstrumentedTest در CI شبیه‌ساز سبز است؛ بازکردن فایل در اپ دیگر روی گوشی واقعی: BLOCKED |
| S6 | مجوزها | — | مانیفست ادغام‌شدهٔ release | — | ACCESS_NETWORK_STATE، FOREGROUND_SERVICE، RECEIVE_BOOT_COMPLETED و WAKE_LOCK (از WorkManager/Media3) + POST_NOTIFICATIONS (یادآور FR-14، فقط با روشن‌کردن والد، از ۲۰۲۶-۱۲-۱۴)؛ receiver جدید `ReminderTimeChangeReceiver` با exported=false (فقط broadcast سیستمی TIMEZONE_CHANGED/TIME_SET)؛ **INTERNET ندارد** | گیت aapt2 در Quality Gates سبز است |
| S7 | ارسال داده به بیرون | — | SyncManager/Outbox | — | بدون INTERNET، هیچ دادهٔ کودکی خارج نمی‌شود؛ Sync فقط Local-only است | تست‌های JVM نشان می‌دهند وضعیت pending می‌ماند |
| S8 | اسرار | — | مخزن + CI | نشت کلید | Gitleaks 8.30.1 روی کل تاریخچه در Quality Gates؛ امضا فقط از GitHub Secrets؛ keystore و `.env` در مخزن ممنوع است | Quality Gates سبز است؛ `release.yml` بدون Secrets با خطای BLOCKED متوقف می‌شود |
| S9 | Dependency Review | — | — | — | برای مخزن خصوصی به GitHub Advanced Security نیاز دارد | BLOCKED. OSV و Gitleaks فعال می‌مانند ولی **جایگزین Dependency Review نیستند** (اصلاح ۲۰۲۶-۱۲-۱۵) |
| S10 | MASVS-L1 | — | — | — | نگاشت داخلی در `docs/security/MASVS-L1-MAPPING.md` (۲۰۲۶-۱۲-۱۴) | **ممیزی داخلی است، نه مستقل.** G21 = BLOCKED تا بازبین بیرونی نسخه و SHA را ثبت، همهٔ کنترل‌ها را بررسی و نتیجه را با نام و تاریخ امضا کند |

## ۷. بازبینی G51 روی main `b259837` (۲۰۲۶-۱۲-۱۵)
| مورد | وضعیت | شاهد | باقی‌مانده |
|---|---|---|---|
| Room رمزنگاری نشده است | OWNER_DECISION_REQUIRED (D2) | `AppDatabase.kt` | بدون تصمیم مالک SQLCipher یا راهکار دیگر وارد نمی‌شود |
| PIN با PBKDF2 | IMPLEMENTED_NOT_VERIFIED | `ParentCredentialStore.kt`، `ParentCredentialStoreTest` | رفتار پس از Process Death روی گوشی واقعی |
| `allowBackup=false` | VERIFIED (ساختاری) | مانیفست + گیت `check_apk_manifest.py` | — |
| بدون مجوز INTERNET | VERIFIED (ساختاری) | گیت aapt2 روی APK release در Quality Gates | — |
| اعلان صفحهٔ قفل بدون نام کودک | IMPLEMENTED_NOT_VERIFIED | `PracticeReminder.kt`، r01/r03 شبیه‌ساز | گوشی واقعی (ردیف ۱۵) |
| Share فقط نام مستعار | IMPLEMENTED_NOT_VERIFIED | `ParentReportInstrumentedTest` g27 | اپ مقصد روی گوشی واقعی |
| FLAG_SECURE روی صفحهٔ PIN | NOT_STARTED | در کد وجود ندارد | پیشنهاد افزودن؛ رفتار Screenshot آزمون بعدی را تغییر می‌دهد |
| Logcat واقعی | BLOCKED | بازبینی کد: لاگ‌ها فقط برچسب ثابت و exception | اجرای Logcat روی گوشی واقعی (بستهٔ آزمون §۴) |
