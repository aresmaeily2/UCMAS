# نگاشت OWASP MASVS (پروفایل L1) — ۲۰۲۶-۱۲-۱۴ (بازبینی متن ۲۰۲۶-۱۲-۱۵)

**این سند ممیزی مستقل نیست.** نگاشت داخلی برنامه‌نویس است تا بازبین بیرونی کار را از آن شروع کند. ستون «نتیجهٔ بازبینی مستقل» تا امضای بازبین بیرونی خالی (PENDING) می‌ماند. MASVS نسخهٔ ۲ سطح‌بندی L1/L2 را به «پروفایل‌های MAS» منتقل کرده است؛ این جدول کنترل‌های MASVS v2 را برای پروفایل L1 (پایه) پوشش می‌دهد و پروفایل R (مقاومت در برابر مهندسی معکوس) خارج از دامنه است.

مبنای نگاشت: PR #14 پس از `aec6207`. مبنای فعلی کد: `main` = `b25983744a0a0048eef72d330ef0a3423dc408c4` (پس از ادغام #14 تا #18). از آن زمان کنترل‌های امنیتی تغییر نکرده‌اند؛ PRهای #15 تا #18 فقط مستند، تم کنتراست بالا، استودیوی چرتکه و محتوای CPA اضافه کرده‌اند (بدون مجوز، شبکه یا ذخیره‌سازی جدید). بازبین مستقل باید SHA بازبینی‌شدهٔ خودش را ثبت کند.

| شناسه | کنترل | وضعیت | مسیر فایل | روش آزمون | شاهد | ریسک باقیمانده | بازبینی مستقل |
|---|---|---|---|---|---|---|---|
| MASVS-STORAGE-1 | ذخیرهٔ امن دادهٔ حساس | IMPLEMENTED_NOT_VERIFIED | `data/local/AppDatabase.kt`، `ParentCredentialStore.kt` | بازبینی کد + آزمون JVM | Room در حافظهٔ خصوصی، PIN با PBKDF2؛ `ParentCredentialStoreTest` | Room رمزنگاری اپ ندارد (D2) | PENDING |
| MASVS-STORAGE-2 | جلوگیری از نشت داده | IMPLEMENTED_NOT_VERIFIED | `AndroidManifest.xml`، `res/xml/backup_rules.xml`، `res/xml/data_extraction_rules.xml`، `res/xml/export_paths.xml` | aapt2 manifest gate + بازبینی | `allowBackup=false`؛ FileProvider با exported=false؛ متن اشتراک فقط نام مستعار (`ParentReportInstrumentedTest`) | logcat روی گوشی واقعی بررسی نشده | PENDING |
| MASVS-CRYPTO-1 | رمزنگاری قوی و به‌روز | IMPLEMENTED_NOT_VERIFIED | `ParentCredentialStore.kt` | آزمون JVM | PBKDF2WithHmacSHA256، ۱۲۰٬۰۰۰ تکرار، salt ۱۶ بایت، مقایسهٔ زمان‌ثابت | تعداد تکرار در برابر توصیهٔ روز OWASP باید بازبینی شود | PENDING |
| MASVS-CRYPTO-2 | مدیریت کلید | NOT_APPLICABLE فعلاً | — | — | کلید رمزنگاری‌ای جز salt وجود ندارد | اگر D2-۲ انتخاب شود، Keystore لازم است | PENDING |
| MASVS-AUTH-1/2/3 | احراز هویت | NOT_APPLICABLE (بدون حساب و سرور) | `ui/parent/ParentGateScreen.kt` | آزمون instrumentation | PIN + چالش بزرگسال + محدودیت تلاش ناموفق | PIN محلی است و جای احراز هویت سرور را نمی‌گیرد | PENDING |
| MASVS-NETWORK-1/2 | ارتباط امن | VERIFIED (ساختاری) | `AndroidManifest.xml` | گیت aapt2 در Quality Gates | مجوز INTERNET وجود ندارد | اگر D6-۳ انتخاب شود باید بازبینی شود | PENDING |
| MASVS-PLATFORM-1 | استفادهٔ امن از IPC | IMPLEMENTED_NOT_VERIFIED | `AndroidManifest.xml` | گیت `check_apk_manifest.py` (فقط Launcher exported) | Provider و `ReminderTimeChangeReceiver` با exported=false | — | PENDING |
| MASVS-PLATFORM-2 | WebView | NOT_APPLICABLE | — | — | WebView استفاده نمی‌شود | — | PENDING |
| MASVS-PLATFORM-3 | UI امن (صفحهٔ قفل، اسکرین‌شات) | IMPLEMENTED_NOT_VERIFIED | `reminder/PracticeReminder.kt` | r03 | متن اعلان بدون نام کودک | FLAG_SECURE روی صفحهٔ PIN تنظیم نشده است | PENDING |
| MASVS-CODE-1 | پلتفرم به‌روز | OWNER_DECISION_REQUIRED | `app/build.gradle.kts` | — | targetSdk 34 (D1) | — | PENDING |
| MASVS-CODE-2 | به‌روزرسانی اپ | NOT_STARTED | — | — | مکانیزم اجبار به‌روزرسانی ندارد (اپ آفلاین) | — | PENDING |
| MASVS-CODE-3 | وابستگی بدون آسیب‌پذیری شناخته‌شده | VERIFIED (OSV) | `tools/ci/osv_gradle_audit.py` | OSV روی releaseRuntimeClasspath | Quality Gates سبز | Dependency Review (GHAS) BLOCKED؛ OSV جایگزین آن نیست | PENDING |
| MASVS-CODE-4 | اعتبارسنجی ورودی | IMPLEMENTED_NOT_VERIFIED | `CurriculumValidator`، `ReminderSettings`، `MediaManifest` | آزمون JVM + گیت CI | ورودی PIN، زمان یادآور و مانیفست رسانه اعتبارسنجی می‌شوند | — | PENDING |
| MASVS-PRIVACY-1 | کمینه‌سازی داده | IMPLEMENTED_NOT_VERIFIED | Entityها | بازبینی | فقط نام مستعار و گروه سنی | — | PENDING |
| MASVS-PRIVACY-2 | جلوگیری از شناسایی | IMPLEMENTED_NOT_VERIFIED | — | بازبینی | بدون SDK تحلیل و تبلیغ | — | PENDING |
| MASVS-PRIVACY-3 | شفافیت | IMPLEMENTED_NOT_VERIFIED | `strings.xml` (`sync_local_only_note`) | UI | داشبورد می‌گوید داده روی گوشی می‌ماند | متن سیاست حریم خصوصی منتشرشده وجود ندارد | PENDING |
| MASVS-PRIVACY-4 | کنترل کاربر بر داده | IMPLEMENTED_NOT_VERIFIED | `LearningRepository.exportChildData/deleteEntireProfile/revokeConsent` | instrumentation | خروجی، حذف کامل، لغو رضایت | — | PENDING |

**یافته‌های داخلی برای بازبین:** (۱) `isMinifyEnabled = false` در release؛ (۲) FLAG_SECURE روی صفحهٔ PIN والد نیست؛ (۳) لاگ‌های `Log.e/w` فقط پیام ثابت و stack trace دارند و دادهٔ کودک را عمداً چاپ نمی‌کنند، ولی متن exceptionها روی گوشی واقعی بررسی نشده است.

**بازبین مستقل:** نام، تاریخ، نسخهٔ MASTG استفاده‌شده و SHA بازبینی‌شده در این بخش ثبت می‌شود. تا آن زمان G21 = BLOCKED.
