# وضعیت قابلیت‌ها و کارهای باقی‌مانده

آخرین به‌روزرسانی: 2026-10-29 (پس از ممیزی نهایی) | همه موارد با اجرای واقعی آزمون‌شده‌اند؛ وضعیت‌ها صادقانه‌اند. نتایج کامل آزمون در `docs/TESTING.md` است.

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
| FR-13 | صوت فارسی (P1) | ⚠️ کلید تنظیمات فقط | ChildProfileEntity.audioEnabled | — (پخش واقعی خارج از MVP) |
| FR-14 | یادآور محلی (P1) | ❌ پیاده‌نشده | — | خارج از محدوده MVP |
| FR-15 | مدیریت محتوا (P1) | ✅ فایل‌محور نسخه‌بندی‌شده | schemaVersion + authorApproval | CurriculumValidatorTest |

## ۲. نتیجه اجرای واقعی آزمون‌ها و build (به‌روز — پس از ممیزی نهایی)

کامیت مرجع برای آخرین CI: `1089bab67f2d20bbc7e18dbae8923eb568cc439d` — run #11 (pull_request، id 40844781776) سبز است. شواهد قدیمی run #8/#9 فقط برای نسخه `44681b3` هستند و نباید به‌عنوان CI کامیت نهایی معرفی شوند.

| دستور | محیط | نتیجه واقعی |
|---|---|---|
| `./gradlew :core-domain:test` | CI run #11 | ✅ **۵۳ تست، ۰ شکست** |
| `./gradlew testDebugUnitTest` | CI run #11 | ✅ **۱۴ تست (Robolectric)، ۰ شکست** |
| `./gradlew lintDebug` | CI run #11 (کامیت `1089bab`) | ✅ **۰ خطا، ۱۶ هشدار، ۱ اطلاع** |
| `./gradlew assembleDebug` | CI run #11 | ✅ `app-debug.apk` — ۸٬۴۵۰٬۹۴۹ بایت (آرتیفکت `app-debug-apk`) |
| اجرای اپ روی شبیه‌ساز/دستگاه | — | ❌ در این محیط build امکان‌پذیر نبود (بدون KVM/adb/SDK؛ بررسی مجدد 2026-10-29) — صادقانه ثبت می‌شود |

**مجموع ۸۵ تست، ۰ شکست، ۰ خطا** (پس از فازهای ۲-۴ و کشف/اصلاح CR-12 بحرانی) — تفکیک در `docs/TESTING.md`.

## ۳. وضعیت بک‌لاگ (۲۷ تسک)

- **کد کامل + تست واقعی:** AB-01, AB-02 (منطق), DATA-01, ADAPT-01, ADAPT-02, LESS-02, DIAG-01, QA-01, PARENT-01, PRIV-01, OFF-01, AND-01, AND-02 (بخش کد)
- **نیمه‌کاره:** CUR-02 (نیازمند امضای متخصص), SYNC-01 (نیازمند سرور)
- **تکمیل‌شده در ممیزی نهایی:** SEC-01 (بازبینی امنیتی داخلی کامل شد → SECURITY-REVIEW.md؛ بازبینی مستقل MASVS باقی است)، QA مرزی چرتکه (AbacusBoundaryTest)، آزمون مهاجرت ۱→۲، قفل brute-force پین (SEC-02)
- **مسدود به وابستگی بیرونی/انسانی:** DISC-01, CUR-01, UX-01, UX-02, PILOT-01, PILOT-02, REL-01
- **P1 در صف:** AN-01, AUDIO-01

## ۴. کارهای باقی‌مانده (اولویت‌بندی‌شده — پس از ممیزی نهایی 2026-10-29)

1. **اجرای اپ روی شبیه‌ساز/دستگاه واقعی و تهیه اسکرین‌شات** از خانه/چرتکه/درس/گزارش والد/تنظیمات — در این محیط build شبیه‌ساز در دسترس نبود (بدون KVM/SDK).
2. **تست instrumentation/UI و MigrationTestHelper** پس از دسترسی به runner با شبیه‌ساز (نسخه Robolectric مهاجرت اکنون سبز است).
3. **اتصال SyncManager به سرور واقعی** طبق قرارداد TSD بخش ۸ (POST /v1/sync/batch با idempotency key) پس از تأمین سرور.
4. **ارتقای پین والد به PBKDF2/Android Keystore** (ADR-09) — پیش از فعال‌شدن sync سروری.
5. **پخش صوتی فارسی (TTS یا فایل)** برای FR-13.
6. **امضای متخصص چرتکه (CUR-01)** روی ترتیب مکمل‌ها و کلید پاسخ‌ها پیش از پایلوت.
7. **کالیبراسیون AdaptiveConfig** با داده پایلوت (PILOT-01).
8. **تست کاربردپذیری با کودکان ۴-۶ سال (UX-02)** روی گوشی‌های زیر ۵.۵ اینچ.
9. **بازبینی امنیتی مستقل (MASVS) و dependency scanning** — در KNOWN_LIMITATIONS.md (L-11).
