# ممیزی نهایی مخزن UCMAS — ۲۰۲۶-۱۲-۱۳

وضعیت‌ها: VERIFIED (با SHA/تست/CI) · IMPLEMENTED_NOT_VERIFIED · NOT_STARTED · BLOCKED · OWNER_DECISION_REQUIRED.
«VERIFIED (شبیه‌ساز)» یعنی فقط روی شبیه‌ساز CI اثبات شده؛ هیچ ادعای دستگاه واقعی در این سند نیست.

## ۱. وضعیت مخزن و PRها

| مورد | مقدار |
|---|---|
| مبنای درخواست مالک | `8f675eb41fe3decfacbff8889cae7e5c82e27f2f` (پس از #4 و #5)، CI main #319 سبز، ۲۴ آزمون دستگاهی |
| PR #7 `feat/app-robustness` | پیش از ادغام: HEAD `e485d89` روی پایهٔ `8f675eb`، CI #328 (push، شامل instrumentation) و #329 (PR) سبز → ادغام: `83da1e28af63355a767327661edfd5df25ab1d62` |
| PR #6 `chore/docs-hygiene` | به‌روزرسانی با main (`b85c271`)، بازسازی SHA256SUMS (۳۹۹ فایل، `sha256sum -c` بدون خطا) → `5d63ee8`، CI #332 سبز → ادغام: `daa4afb76f9452b02bfc6e47ba7838f1665093e4` |
| PRهای تازهٔ این مأموریت (باز، منتظر OK ادغام) | #8 `feat/screen-states` @`0bf652e` — CI #334 سبز پس از اجرای مجدد (اولین اجرا: flake شناخته‌شدهٔ `P0R2InstrumentedTest.a01` کیبورد، بی‌ارتباط با تغییر) · #9 `feat/guava-security` @`c1dac07` — CI #336 سبز با instrumentation · #10 `feat/quality-gates` @`ca7f46f` — Android CI #343 (30 آزمون دستگاهی) و Quality Gates #3 سبز |
| شاخه‌ها | هیچ شاخه‌ای حذف نشد؛ هیچ تگ/Release تازه‌ای ساخته نشد |

## ۲. فهرست کد و آزمون

- Kotlin اصلی: ۵۲ فایل (app + core-domain)، ~۱۱٬۲۰۰ خط در app.
- آزمون‌ها: core-domain ۱۱۲ آزمون JVM (۱۵ فایل)، app ۸۱ آزمون JVM/Robolectric (۱۶ فایل؛ +۴ `LoadStateTest`)، androidTest ۳۱ آزمون (۱۰ فایل؛ +۱ `MediaAllLessonsInstrumentedTest`).
- TODO/FIXME/XXX/STUB/DUMMY در کد Kotlin/Gradle/XML/YAML: **صفر مورد**.
- دارایی‌ها: ۶ MP4 + ۶ VTT + ۶ WebP thumbnail در assets/media؛ ۵ تصویر هانا در drawable-nodpi؛ ۵ فونت.
- Room: نسخه ۴ با مهاجرت‌های 1→2، 2→3، 3→4 و schema JSON؛ بدون fallbackToDestructiveMigration؛ `AppDatabaseMigrationTest`.

## ۳. پایداری و معماری

| مورد | وضعیت | شاهد |
|---|---|---|
| حفظ صفحه با چرخش و Process Death | VERIFIED (شبیه‌ساز) | PR #7، `AppNavViewModelTest` (۷)، `NavRobustnessInstrumentedTest` n01–n04، CI #328 |
| Back سیستم به خانه؛ تأیید خروج از تمرین فعال | VERIFIED (شبیه‌ساز) | همان |
| حفاظت PIN والد پس از Process Death | VERIFIED (شبیه‌ساز) | همان + `ParentCredentialStoreTest` |
| بازیابی جلسهٔ نیمه‌تمام | VERIFIED (JVM) | `ProcessDeathRecoveryTest` |
| خطای DB در صفحه‌ها (crash/صفحهٔ خالی) | IMPLEMENTED_NOT_VERIFIED → در `feat/screen-states` | §۴ |
| Coroutine: لغو به «خطا» تبدیل نمی‌شود | VERIFIED (JVM) | `LoadStateTest.cancellation_is_rethrown_not_failure` |
| ANR | IMPLEMENTED_NOT_VERIFIED | همهٔ خواندن‌های Room روی Dispatchers.IO؛ داشبورد والد پیش‌تر روی Main بود و اصلاح شد؛ اندازه‌گیری ANR روی گوشی واقعی BLOCKED |
| FileProvider/Share | VERIFIED (شبیه‌ساز) | `ExportShareInstrumentedTest`؛ provider با exported=false |

## ۴. گزارش وضعیت هر صفحه (Loading / Success / Error / Empty / Offline / Retry)

اپ هیچ مجوز INTERNET ندارد، پس «Offline» حالت جداگانه ندارد: همه‌چیز همیشه آفلاین کار می‌کند (N/A).

| صفحه | Loading | Error + Retry | Empty | تغییر این مأموریت |
|---|---|---|---|---|
| ریشه (بارگذاری پروفایل) | اسپلش برند | ✓ جدید | آنبوردینگ | خطای DB دیگر به آنبوردینگ (و پروفایل تکراری) نمی‌رود |
| خانه | ماسکات/پیش‌فرض | ✓ جدید (کارت خطای خلاصه) | `UcmasEmptyState` موجود | CTA درس همیشه فعال |
| درس | `LessonLoading` موجود | ✓ جدید (تمام‌صفحه + پایان جلسه) | — | متن خام استثنا دیگر به کودک نشان داده نمی‌شود |
| ویدئوی درس | ✓ موجود | ✓ موجود (manifest/missing/checksum) | «به‌زودی» صادقانه | — |
| تمرین فیزیکی | ✓ موجود | DB خوانش با پیش‌فرض امن | — | — |
| مسیر ماجراجویی | ✓ جدید | ✓ جدید | — | پیش‌تر نقشهٔ خالیِ بی‌صدا |
| تنظیمات | داده از پروفایل | try/catch موجود در ذخیره | — | — |
| دروازهٔ والد | — | پیام‌های خطای PIN/قفل موجود | — | — |
| داشبورد والد | ✓ جدید | ✓ جدید | «دادهٔ کافی نیست» موجود | پیش‌تر استثنای DB به crash می‌رسید |

وضعیت کلی: کد در PR #8 با CI سبز (کامپایل، ۴ آزمون LoadState، همهٔ آزمون‌های دستگاهی قبلی بدون رگرسیون)؛ مسیرهای خطا روی دستگاه فقط با تزریق خطا قابل اثبات‌اند (آزمون دستگاهی تزریق خطا: NOT_STARTED).

## ۵. آموزش و یادگیری تطبیقی (core-domain)

| مورد | وضعیت | شاهد |
|---|---|---|
| ثبت و طبقه‌بندی پاسخ نادرست (ErrorType) | VERIFIED (JVM) | `ErrorClassifierTest`، `AdaptiveEngineTest` |
| پاسخ درست با راهنما ≠ پاسخ مستقل | VERIFIED (JVM) | `NEEDS_INDEPENDENT_EVIDENCE`؛ ≥۲ راهنما → E_HELP |
| تسلط با یک پاسخ درست اعلام نمی‌شود | VERIFIED (JVM) | `INSUFFICIENT_DATA_HOLD`، `FLUENCY_BUILDING_HOLD` |
| پیش‌نیازها | VERIFIED (JVM) | `PREREQUISITE_UNCERTAIN`، `SkillId.prerequisites` |
| مرور فاصله‌دار ۱/۳/۷/۱۴ روز | VERIFIED (JVM) | `reviewIntervalsDays = listOf(1, 3, 7, 14)`، `AdaptiveScenarioEvidenceTest` |
| علت تغییر مسیر قابل توضیح | VERIFIED (JVM) | `AdaptiveReasonCode.explanationFa` |
| صحت ریاضی تمرین‌ها با AbacusEngine | VERIFIED (JVM) | `ExerciseBankGeneratorTest`، `ExerciseBankEvidenceTest`، `CurriculumValidatorTest` |
| آزمون تشخیصی کوتاه (ورود اول) | IMPLEMENTED_NOT_VERIFIED | `LessonViewModel` (DIAG-02)؛ طراحی «کم‌اضطراب» نیازمند پایلوت |
| هانا به‌عنوان معلم: نردبان راهنما ۶ مرحله‌ای | NOT_STARTED (کامل) | امروز: بازخورد طبقه‌بندی‌شده + راهنمای گام‌به‌گام AbacusEngine + تلاش دوباره؛ «مثال مشابه» و «تأیید یادگیری» جدا نیست |
| Concrete → Pictorial → Abstract برای ۶ درس | IMPLEMENTED_NOT_VERIFIED (جزئی) | چرتکهٔ تعاملی (Concrete) و عدد/عبارت (Abstract) هست؛ لایهٔ Pictorial جداگانه نیست |
| تأیید SME محتوای آموزشی | BLOCKED | متخصص در دسترس نیست |

## ۶. RTL و دسترس‌پذیری

| مورد | وضعیت | شاهد |
|---|---|---|
| RTL Guard ایستا در CI | IMPLEMENTED (سبز در Quality Gates #1، static-gates) | `tools/ci/rtl_guard.py`: صفر مورد؛ تنها استثنای مستند LTR نوار پخش ویدئو |
| آزمون screenshot/semantics اختصاصی RTL در ۴ اندازه (issue #3 بندهای ۱–۷) | NOT_STARTED | — |
| دو ابهام issue #3 | OWNER_DECISION_REQUIRED | دست‌نخورده |
| اهداف لمس ≥۴۸dp | VERIFIED (شبیه‌ساز) | `AbacusTouchTargetTest` |
| Reduce Motion (پروفایل + سیستم) | VERIFIED (شبیه‌ساز، جزئی) | P0R2 / Journey tests |
| فونت بزرگ (fontScale پروفایل) | VERIFIED (شبیه‌ساز، جزئی) | `JourneyInstrumentedTest` |
| TalkBack / ترتیب فوکوس | BLOCKED | نیاز به گوشی واقعی و شنونده |
| High Contrast | NOT_STARTED | — |

## ۷. امنیت و دادهٔ کودک

| مورد | وضعیت | شاهد |
|---|---|---|
| PIN والد: PBKDF2-HMAC-SHA256، ۱۲۰٬۰۰۰ تکرار، salt ۱۶ بایت، مقایسهٔ زمان‌ثابت، قفل | VERIFIED (JVM) | `ParentCredentialStoreTest` |
| بکاپ: allowBackup=false + data_extraction_rules همه‌چیز exclude | VERIFIED در گیت | `check_apk_manifest.py` |
| بدون INTERNET / مجوزهای حساس | VERIFIED در گیت | همان |
| لاگ‌ها: نام/PIN کودک لاگ نمی‌شود | VERIFIED (بازبینی کد) | فقط تگ و استثنا |
| Export/Delete پروفایل | VERIFIED (شبیه‌ساز/JVM) | `ExportShareInstrumentedTest`، `LearningRepositoryPrivacyTest` |
| همگام‌سازی | Local-only (outbox بدون سرور، ADR-12) | سرور: BLOCKED |
| رمزنگاری DB (SQLCipher) | OWNER_DECISION_REQUIRED | — |
| Gitleaks (کل تاریخچه) | VERIFIED، در CI اجباری | Quality Gates #1 |
| OSV runtime | با PR #9: ۱۱۰ مختصات releaseRuntimeClasspath، ۰ یافته (Quality Gates #3) | Guava 32.1.3 → 33.8.0-android |
| Dependency Review action | BLOCKED | برای مخزن خصوصی GitHub Advanced Security لازم است |
| Toolchain (AGP 8.4.2 / Kotlin 1.9.24) آسیب‌پذیری build-time | NOT_STARTED (PR مستقل لازم) | `baseline/SECURITY-SCAN.md` §2b |
| MASVS-L1 نگاشت کامل | IMPLEMENTED_NOT_VERIFIED (پیش‌نویس در SECURITY-REVIEW) | بازبینی مستقل: BLOCKED |

## ۸. قابلیت‌های باقی‌ماندهٔ محصول

| # | قابلیت | وضعیت | زمان تقریبی | پیچیدگی/ریسک |
|---|---|---|---|---|
| 1 | استودیوی سه‌بعدی چرتکه | NOT_STARTED | ۲–۳ هفته | بالا (کارایی روی گوشی اقتصادی) |
| 2 | چرخش/بزرگ‌نمایی چرتکه | NOT_STARTED | ۳–۵ روز | متوسط (تداخل با ژست مهره) |
| 3 | اجرای مرحله‌ای حرکت مهره‌ها | IMPLEMENTED_NOT_VERIFIED (متنی؛ بدون انیمیشن) | ۱ هفته | متوسط |
| 4 | بازپخش تمرین | NOT_STARTED | ۱ هفته | متوسط |
| 5 | یادآورهای FR-14 | NOT_STARTED | ۳–۴ روز | متوسط (مجوز اعلان در Android 13+، تصمیم مالک) |
| 6 | گزارش هفتگی/ماهانهٔ والد | NOT_STARTED (گزارش ۷روزه هست) | ۳ روز | کم |
| 7 | Download Manager | OWNER_DECISION_REQUIRED (وابسته به تصمیم حجم APK) | ۱ هفته | متوسط؛ مجوز INTERNET سیاست حریم خصوصی را تغییر می‌دهد |
| 8 | تکمیل Character Bible | IMPLEMENTED_NOT_VERIFIED | — | تأیید متن تابلو و مجوز تصاویر |
| 9 | Hint Ladder هانا | NOT_STARTED | ۱ هفته | متوسط؛ نیاز SME |
| 10 | Placement Diagnostic | IMPLEMENTED_NOT_VERIFIED | ۳ روز برای بازطراحی | پایلوت کودک لازم |
| 11 | C/P/A | جزئی | ۱–۲ هفته | نیاز SME |
| 12 | همگام‌سازی واقعی | OWNER_DECISION_REQUIRED (فعلاً Local-only) | — | سرور و رضایت والد |

## ۹. CI و گیت‌های کیفیت

| گیت | محل | وضعیت |
|---|---|---|
| Clean checkout | هر دو workflow | ✓ |
| Gradle wrapper validation | Quality Gates | ✓ (تازه) |
| Domain / Android unit tests | Android CI | ✓ |
| Instrumentation (شبیه‌ساز) | Android CI (push) | ✓ |
| Lint | Android CI | ✓ |
| Debug build | Android CI | ✓ |
| Release build (APK + AAB) | Quality Gates | ✓ #3: APK بی‌امضا 40,546,685 بایت، AAB 39,830,628 بایت |
| Security scan (gitleaks، کلیدها) | Quality Gates | ✓ |
| Dependency audit (OSV) | Quality Gates | ✓ |
| Media manifest | Quality Gates | ✓ |
| SHA-256 verification | Signed Release (پیش از امضا) | تازه |
| RTL tests | ایستا ✓؛ آزمون screenshot اختصاصی NOT_STARTED | — |
| Accessibility tests | لمس ۴۸dp ✓؛ TalkBack BLOCKED | — |
| APK/AAB validation | aapt2 + bundletool | ✓ #3: bundletool validate بدون خطا؛ مجوزها فقط ACCESS_NETWORK_STATE، FOREGROUND_SERVICE، RECEIVE_BOOT_COMPLETED، WAKE_LOCK (از WorkManager) — بدون INTERNET |

`continue-on-error` فقط روی گام‌های آپلود artifact (سهمیهٔ ذخیره‌سازی) در Android CI است، نه روی آزمون‌ها؛ گیت‌های تازه هیچ continue-on-error ندارند.

## ۱۰. انتشار

| مورد | وضعیت |
|---|---|
| applicationId `ir.abacus.kids`، versionName `0.1.0-mvp`، versionCode 1، minSdk 24، targetSdk 34 | خوانده از `app/build.gradle.kts` |
| خط لولهٔ امضای امن (release.yml + signingConfig از env) | IMPLEMENTED_NOT_VERIFIED |
| Keystore و GitHub Secrets | **BLOCKED** — توکن من به Secrets دسترسی ندارد (HTTP 403) و کلید امضا باید در اختیار مالک بماند |
| APK/AAB امضاشده و GitHub Release | BLOCKED تا تعریف secrets |
| targetSdk 34 | Google Play از ۲۰۲۶-۰۸-۳۱ برای اپ جدید و به‌روزرسانی targetSdk 36 می‌خواهد (support.google.com/googleplay/android-developer/answer/11926878) — ارتقای compileSdk/targetSdk به 36 (همراه AGP جدید) کار جداگانه است؛ OWNER_DECISION_REQUIRED اگر Play هدف است. انتشار GitHub Release تحت تأثیر نیست |
| نصب/ارتقا/حفظ داده روی گوشی واقعی | BLOCKED |

## ۱۱. مسدودها (نیازمند انسان/سخت‌افزار)
گوشی واقعی میان‌رده و اقتصادی؛ SME آموزشی؛ گویشور بومی؛ پایلوت کودک؛ keystore و secrets؛ صدای حرفه‌ای؛ بازبینی MASVS؛ سرور همگام‌سازی.
