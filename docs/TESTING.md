# سند آزمون (TESTING.md)

آخرین به‌روزرسانی: 2026-10-29 | شاخه: `feat/ucmas-abacus-mvp` | این سند تنها مرجع «فرمان‌ها، محیط، نتایج واقعی و تست‌های اجرا‌نشده» است و با RELEASE-READINESS.md ناسازگار نیست (RELEASE-READINESS جمع‌بندی انتشار است).

## ۱. محیط‌های اجرا

| محیط | مشخصات | چه چیزی در آن اجرا می‌شود |
|---|---|---|
| CI گیت‌هاب (GitHub-hosted `ubuntu-latest`) | JDK 21 (Temurin)، Gradle 8.7 (wrapper)، AGP 8.4.2، Kotlin 1.9.24 | تست دامنه JVM، تست اندروید Robolectric، `lintDebug`، `assembleDebug` |
| محلی (این محیط build) | JDK 21 (OpenJDK 21.0.13)، Gradle 8.7 از wrapper، **بدون Android SDK / بدون `/dev/kvm` / بدون adb** | فقط `:core-domain:test` (ماژول JVM خالص) |

نکته صداقت: ماژول `app` در محیط محلی قابل build/test نیست چون Android SDK موجود نیست؛ اعتبارسنجی آن به CI موکول می‌شود که هر push/PR را می‌سازد.

## ۲. فرمان‌ها و نتیجه واقعی آخرین اجرا

کامیت مرجع (فعلی): `82d8306` (CI run #28 push — id 41015402479 و run #29 pull_request — id 41015407481، هر دو `success`). اجراهای #20/#21 (`36a9ab8`) و #8/#9 (`44681b3`) شواهد تاریخی همان کامیت‌های خودند. اجراهای قبلی (run #8/#9 روی `44681b3`، #12/#13 روی `e623aa0`، #16/#17 روی `873ad79`) شواهد تاریخی همان کامیت‌های خودند.

| فرمان | محیط | نتیجه واقعی | مدرک |
|---|---|---|---|
| `./gradlew :core-domain:test` | CI | ✅ **۵۳ تست، ۰ شکست، ۰ خطا، ۰ ردشده** | آرتیفکت `test-results` (XML تجزیه‌شده: ۷ کلاس) |
| `./gradlew testDebugUnitTest` | CI | ✅ **۱۴ تست، ۰ شکست** (Robolectric) | همان آرتیفکت، پوشه `app/...` |
| `./gradlew lintDebug` | CI | ✅ **۰ خطا، ۱۶ هشدار، ۱ اطلاع** | آرتیفکت `lint-report` (`lint-results-debug.xml` تجزیه‌شده) |
| `./gradlew assembleDebug` | CI | ✅ `app-debug.apk` — **۸٬۴۵۰٬۹۴۹ بایت**، SHA-256: `1b9de243fb42757c830509cbe85970ab833aeafb3d7f29b071ee3b8152c0057d` | آرتیفکت `app-debug-apk` (hash محاسبه‌شده روی فایل دانلودشده) |
| `./gradlew :core-domain:test` | محلی (2026-10-29 ساعت 08:30 به‌وقت محیط) | ✅ **۵۳ تست، ۰ شکست** | XMLهای `core-domain/build/test-results/test/` با mtime همان زمان |

لینک اجرای سبز: https://github.com/aresmaeily2/UCMAS/actions/runs/41015402479

## ۳. تفکیک کامل ۸۵ آزمون (از XML آرتیفکت test-results، run #28)

| کلاس آزمون | تعداد | نتیجه | حوزه |
|---|---|---|---|
| AbacusEngineTest | 7 | ۰ شکست | تبدیل دوطرفه، حرکات غیرمجاز، مکمل ۵/۱۰ (۲۰۰۰ عدد تصادفی با seed ثابت) |
| AbacusBoundaryTest | 14 | ۰ شکست | انتقال/قرض زنجیره‌ای (9999+1، 10000−1 و…)، مرزهای مکمل ۵، سرریز، صفر، reset |
| AdaptiveEngineTest | 8 | ۰ شکست | هر ۸ شاخه تصمیم موتور تطبیقی |
| ErrorClassifierTest | 9 | ۰ شکست | هر ۷ نوع خطا + مرزها |
| CurriculumValidatorTest | 5 | ۰ شکست | اسکیمای محتوا، کلید پاسخ، پوشش L0..L5 |
| ParentReportBuilderTest | 5 | ۰ شکست | گزارش والد با داده کم/کامل |
| SyncConflictResolverTest | 5 | ۰ شکست | حل تعارض بدون کاهش شواهد |
| AppDatabaseTest | 7 | ۰ شکست | Room، idempotency، حذف کامل، سنگ‌قبر PROFILE_DELETE (Robolectric) |
| AppDatabaseMigrationTest | 1 | ۰ شکست | مهاجرت واقعی Room ۱→۲ (Robolectric) |
| ParentCredentialStoreTest | 13 | ۰ شکست | PBKDF2 + مهاجرت legacy + قفل ۵ تلاش/۳۰ ثانیه (CR-01/SEC-02) |
| CurriculumAssetPresenceTest | 1 | ۰ شکست | وجود محتوا در assets |
| LearningRepositoryPrivacyTest | 4 | ۰ شکست | حذف کامل+سنگ‌قبر، شمارش SQL، لغو رضایت، کامل‌بودن خروجی |
| SyncManagerOutboxTest | 6 | ۰ شکست | صف بدون سرور/موفق/موقت/دائمی/مختلط/تکرار (فاز ۴) |
| **جمع** | **85** | **۰ شکست، ۰ خطا** | |

## ۴. تست‌های اجرا‌نشده / پوشش‌نداده (فهرست صادقانه)

| حوزه | وضعیت | دلیل فنی | اقدام لازم برای پوشش |
|---|---|---|---|
| تست instrumentation/UI (Espresso یا Compose UI Test) | ❌ اجرا نشده | نیاز به دستگاه/شبیه‌ساز؛ این محیط بدون KVM و SDK است | runner با شبیه‌ساز (macOS یا self-hosted) در CI |
| اجرای APK روی دستگاه/شبیه‌ساز + اسکرین‌شات | ❌ انجام نشده | `/dev/kvm` وجود ندارد؛ adb/emulator نصب نیست (بررسی 2026-10-29) | نصب آرتیفکت `app-debug-apk` روی دستگاه Android 7.0+ توسط کارفرما/تستر |
| آزمون TalkBack فارسی و لمس واقعی (اهداف ≥۴۸dp) | ❌ انجام نشده | نیازمند دستگاه فیزیکی | بازبینی دستی با TalkBack روی دستگاه |
| اندازه‌گیری کارایی (پاسخ ≤100ms روی دستگاه مرجع — PRD §7) | ❌ اندازه‌گیری نشده | مسیر لمس بدون I/O طراحی شده ولی بنچمارک دستگاه اجرا نشده | بنچمارک روی دستگاه مرجع پس از آلفا |
| crash-recovery خودکار | ❌ تست خودکار نداریم | — | تست دستی kill/restart در آلفا |
| property-based گسترده | 🟡 جزئی | فقط ۲۰۰۰ عدد تصادفی با seed ثابت در AbacusEngineTest | افزایش حجم/fuzz در گام بعد |
| مهاجرت ۱→۲ با MigrationTestHelper روی instrumentation | 🟡 جایگزین اجرا شده | نسخه Robolectric همین سناریو در CI سبز است (AppDatabaseMigrationTest) | MigrationTestHelper هنگام دسترسی به شبیه‌ساز |
| بازبینی امنیتی مستقل (MASVS) | ❌ انجام نشده | نیازمند بودجه/دسترسی بیرونی | در KNOWN_LIMITATIONS.md ثبت شده |

## ۵. روش بازتولید نتایج

```bash
git clone https://github.com/aresmaeily2/UCMAS.git
cd UCMAS && git checkout feat/ucmas-abacus-mvp
./gradlew :core-domain:test      # ۵۳ تست دامنه
./gradlew testDebugUnitTest      # ۱۴ تست Robolectric (نیازمند Android SDK)
./gradlew lintDebug              # lint (نیازمند Android SDK)
./gradlew assembleDebug          # ساخت APK (نیازمند Android SDK)
```

نتایج خام هر اجرا در آرتیفکت‌های run مربوطه (`test-results`، `lint-report`، `app-debug-apk`) پیش‌فرض ۹۰ روز نگه‌داری می‌شود (مطابق expires_at واقعی آرتیفکت‌های run #8 که از API خوانده شد).
