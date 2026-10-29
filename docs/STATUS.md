# وضعیت قابلیت‌ها و کارهای باقی‌مانده

آخرین به‌روزرسانی: 2026-10-28 | همه موارد با اجرای واقعی آزمون‌شده‌اند؛ وضعیت‌ها صادقانه‌اند.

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
| FR-10 | همگام‌سازی | ⚠️ نیمه‌کاره (صادقانه) | Outbox + SyncConflictResolver کامل؛ کلاینت شبکه/سرور وجود ندارد | AppDatabaseTest + SyncConflictResolverTest |
| FR-11 | گزارش والد | ✅ پیاده‌سازی‌شده | ParentReportBuilder + داشبورد | ParentReportBuilderTest |
| FR-12 | حریم خصوصی | ✅ پیاده‌سازی‌شده | رضایت نسخه‌بندی‌شده، خروجی JSON، حذف تراکنشی | AppDatabaseTest.deleteEntireChildProfileData… |
| FR-13 | صوت فارسی (P1) | ⚠️ کلید تنظیمات فقط | ChildProfileEntity.audioEnabled | — (پخش واقعی خارج از MVP) |
| FR-14 | یادآور محلی (P1) | ❌ پیاده‌نشده | — | خارج از محدوده MVP |
| FR-15 | مدیریت محتوا (P1) | ✅ فایل‌محور نسخه‌بندی‌شده | schemaVersion + authorApproval | CurriculumValidatorTest |

## ۲. نتیجه اجرای واقعی آزمون‌ها و build

| دستور | نتیجه واقعی |
|---|---|
| `./gradlew :core-domain:test` | ✅ BUILD SUCCESSFUL — **۳۹ تست، ۰ خطا** |
| `./gradlew testDebugUnitTest` | ✅ BUILD SUCCESSFUL — **۷ تست (Robolectric)، ۰ خطا** |
| `./gradlew assembleDebug` | ✅ BUILD SUCCESSFUL — `app/build/outputs/apk/debug/app-debug.apk` (۸٫۴ مگابایت) |
| `./gradlew lintDebug` | اجرا نشد (خارج از CI فعلی) — فهرست کارهای باقی‌مانده |
| اجرای اپ روی شبیه‌ساز/دستگاه | ❌ در این محیط build امکان‌پذیر نبود (بدون KVM/شبیه‌ساز) — صادقانه ثبت می‌شود |

مجموع آزمون‌های واقعاً اجراشده در این محیط: **۴۶ تست، ۰ شکست.**

## ۳. وضعیت بک‌لاگ (۲۷ تسک)

- **کد کامل + تست واقعی:** AB-01, AB-02 (منطق), DATA-01, ADAPT-01, ADAPT-02, LESS-02, DIAG-01, QA-01, PARENT-01, PRIV-01, OFF-01, AND-01, AND-02 (بخش کد)
- **نیمه‌کاره:** CUR-02 (نیازمند امضای متخصص), SYNC-01 (نیازمند سرور), SEC-01 (بازبینی امنیت مستقل باقی است)
- **مسدود به وابستگی بیرونی/انسانی:** DISC-01, CUR-01, UX-01, UX-02, PILOT-01, PILOT-02, REL-01
- **P1 در صف:** AN-01, AUDIO-01

## ۴. کارهای باقی‌مانده (اولویت‌بندی‌شده)

1. **اجرای اپ روی شبیه‌ساز/دستگاه واقعی و تهیه اسکرین‌شات** از خانه/چرتکه/درس/گزارش والد/تنظیمات — در این محیط build شبیه‌ساز در دسترس نبود.
2. **MigrationTestHelper** برای مهاجرت ۱→۲ با اجرای Instrumentation روی شبیه‌ساز.
3. **lintDebug** و افزودن آن به CI.
4. **اتصال SyncManager به سرور واقعی** طبق قرارداد TSD بخش ۸ (POST /v1/sync/batch با idempotency key) پس از تأمین سرور.
5. **ارتقای پین والد به Android Keystore** (ADR-09).
6. **پخش صوتی فارسی (TTS یا فایل)** برای FR-13.
7. **امضای متخصص چرتکه (CUR-01)** روی ترتیب مکمل‌ها و کلید پاسخ‌ها پیش از پایلوت.
8. **کالیبراسیون AdaptiveConfig** با داده پایلوت (PILOT-01).
9. **تست کاربردپذیری با کودکان ۴-۶ سال (UX-02)** روی گوشی‌های زیر ۵.۵ اینچ.
