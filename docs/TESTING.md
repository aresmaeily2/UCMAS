# سند آزمون (TESTING.md)

آخرین به‌روزرسانی: 2026-10-30 (پس از فاز ۶) | شاخه: `feat/ucmas-abacus-mvp` | این سند تنها مرجع «فرمان‌ها، محیط، نتایج واقعی و تست‌های اجرا‌نشده» است و با RELEASE-READINESS.md ناسازگار نیست (RELEASE-READINESS جمع‌بندی انتشار است).

## ۱. محیط‌های اجرا

| محیط | مشخصات | چه چیزی در آن اجرا می‌شود |
|---|---|---|
| CI گیت‌هاب — جاب `build-and-test` (GitHub-hosted `ubuntu-latest`) | JDK 21 (Temurin)، Gradle 8.7 (wrapper)، AGP 8.4.2، Kotlin 1.9.24 | تست دامنه JVM، تست اندروید Robolectric، `lintDebug`، `assembleDebug` |
| CI گیت‌هاب — جاب `instrumentation` (همان runner + KVM + شبیه‌ساز API 30 google_apis/x86_64/pixel_5، بدون پنجره، swiftshader) | فقط روی push/workflow_dispatch | `installDebug` + `am instrument` — ۶ آزمون سفر واقعی + ۱ آزمون کارایی + گرفتن ۱۳ اسکرین‌شات + گزارش کارایی + logcat + متادیتای دستگاه |
| محلی (این محیط build) | JDK 21، **بدون Android SDK / بدون `/dev/kvm` / بدون adb** (کش Gradle نیز در reset محیط پاک شد) | در حال حاضر هیچ (اجرای آزمون به CI موکول می‌شود) |

نکته صداقت: ماژول `app` و شبیه‌ساز در محیط محلی قابل اجرا نیستند؛ اعتبارسنجی کامل هر push در CI انجام می‌شود و جاب instrumentation فقط روی push (نه pull_request) اجرا می‌شود (کنترل هزینه) — شواهد push برای کامیت head همان PR معتبر است.

## ۲. فرمان‌ها و نتیجه واقعی آخرین اجرا

کامیت مرجع (فعلی): `8f5adee` — **run #93 (push، id 41090175173)**، هر دو جاب `success`.
لینک: https://github.com/aresmaeily2/UCMAS/actions/runs/41090175173
اجراهای قبلی (run #78 روی `58945c5`، #82 روی `bae4e11`، #11 روی `1089bab` و…) شواهد تاریخی همان کامیت‌های خودند.

| فرمان | محیط | نتیجه واقعی | مدرک |
|---|---|---|---|
| `./gradlew :core-domain:test` | CI run #93 | ✅ **۵۷ تست، ۰ شکست، ۰ خطا** | آرتیفکت `test-results` (XML تجزیه‌شده: ۷ کلاس) |
| `./gradlew testDebugUnitTest` | CI run #93 | ✅ **۴۰ تست (۳۵ Robolectric + ۵ JVM صوتی)، ۰ شکست** | همان آرتیفکت، پوشه `app/...` |
| `./gradlew lintDebug` | CI run #93 | ✅ **۰ خطا، ۱۶ هشدار، ۱ اطلاع** (فاز ۷-a: ۲ UnusedResources حذف شد) | آرتیفکت `lint-report` (`lint-results-debug.xml` تجزیه‌شده) |
| `./gradlew assembleDebug` | CI run #93 | ✅ `app-debug.apk` — **۸٬۴۸۵٬۱۸۵ بایت**، SHA-256: `61ad48bdff83f5a99ee170d6587eef057803cfa7a283e70c4e5463ee7984fcdf` | آرتیفکت `app-debug-apk` (hash روی فایل دانلودشده) |
| `am instrument` (۶ سفر + ۱ کارایی) | CI run #93 — شبیه‌ساز API 30 | ✅ **۷/۷ پاس** — `OK (7 tests)` | آرتیفکت `device-capture` + verdict `INSTRUMENTATION_TESTS_OK` در لاگ جاب |
| `am instrument` (probe صوتی اطلاعاتی) | CI run #93 — فراخوانی مجزا پس از مسیر اصلی | ✅ **۱/۱** — `OK (1 test)`؛ ثبت صادقانه: شبیه‌ساز CI سرویس TTS ندارد (status=-1، engines=[]، AppsFilter BLOCKED) — L-2 | `device-capture/reports/tts_availability.txt` + verdict `AUDIO_PROBE_REPORT_OK` |
| اسکرین‌شات واقعی | CI run #93 | ✅ **۱۳ تصویر 1080×2340، md5 همه یکتا** (verdict `NO_DUPLICATE_SCREENSHOTS`) | آرتیفکت `device-capture/screenshots` |
| گزارش کارایی | CI run #93 | ✅ `reports/abacus_touch_path_emulator.txt` — **p50=10µs، p95=16µs، avg=49.3µs، max=23.0ms** (هدف PRD: 100ms) | همان آرتیفکت + verdict `PERF_REPORT_OK` |

## ۳. تفکیک کامل ۹۷ آزمون واحد + ۸ آزمون دستگاه (از XML آرتیفکت test-results، run #93)

| کلاس آزمون | تعداد | نتیجه | حوزه |
|---|---|---|---|
| AbacusBoundaryTest | 14 | ۰ شکست | انتقال/قرض زنجیره‌ای (9999+1، 10000−1 و…)، مرزهای مکمل ۵، سرریز، صفر، reset، چرخه‌های بازسازی |
| AbacusEngineTest | 9 | ۰ شکست | تبدیل دوطرفه، حرکات غیرمجاز، مکمل ۵/۱۰ + **property round-trip سه seed ثبت‌شده (۱، 123456789، 987654321) × ۲۰۰۰ عدد = ۶۰۰۰ تبدیل** |
| AdaptiveEngineTest | 9 | ۰ شکست | شاخه‌های تصمیم موتور تطبیقی + **پاسخ متناقض متناوب در LEARNING می‌ماند** + پیش‌نیاز ناکافی |
| ErrorClassifierTest | 9 | ۰ شکست | هر ۷ نوع خطا + مرزها |
| CurriculumValidatorTest | 6 | ۰ شکست | اسکیمای محتوا، **کلید پاسخ و ساختار هر ۶ درس × ۵ تمرین L0..L5** |
| ParentReportBuilderTest | 5 | ۰ شکست | گزارش والد با داده کم/کامل |
| SyncConflictResolverTest | 5 | ۰ شکست | حل تعارض بدون کاهش شواهد |
| ParentCredentialStoreTest | 13 | ۰ شکست | PBKDF2 + مهاجرت legacy + قفل ۵ تلاش/۳۰ ثانیه + مرزهای زمان قفل (CR-01/SEC-02) |
| AppDatabaseTest | 7 | ۰ شکست | Room، idempotency، حذف کامل چندجدولی، سنگ‌قبر PROFILE_DELETE (Robolectric) |
| SyncManagerOutboxTest | 6 | ۰ شکست | صف بدون سرور (PENDING می‌ماند — بدون DEAD_LETTER کاذب)/موفق/موقت/دائمی/مختلط/تکرار (فاز ۴) |
| LearningRepositoryPrivacyTest | 4 | ۰ شکست | حذف کامل+سنگ‌قبر، شمارش SQL COUNT، لغو رضایت، کامل‌بودن خروجی |
| ProcessDeathRecoveryTest | 2 | ۰ شکست | **بستن اجباری → بازگشایی → ادامه درس؛ داده کامل باقی (فاز ۵)**؛ DB خالی = حالت پاک نه خرابی |
| AppDatabaseMigrationTest | 1 | ۰ شکست | مهاجرت واقعی Room ۱→۲ (Robolectric) |
| CurriculumAssetPresenceTest | 1 | ۰ شکست | وجود محتوا در assets |
| EntitySerializationRegressionTest | 1 | ۰ شکست | رگرسیون CR-12: ۵ موجودیت + بسته خروجی چرخه کامل serialization |
| LessonAudioTest | 5 | ۰ شکست | **FR-13 (فاز ۷)**: صوت خاموش → هیچ گوینده‌ای ساخته/صدا‌یی پخش نمی‌شود؛ صوت روشن → سؤال + بازخورد («تیتر. توضیح») گفته می‌شود؛ سؤال خالی نادیده؛ release گوینده را می‌بندد؛ پس از release موتور تازه ساخته می‌شود |
| **جمع واحد** | **97** | **۰ شکست، ۰ خطا** | |
| JourneyInstrumentedTest (شبیه‌ساز) | 6 | ۰ شکست | سفر کامل واقعی: آنبوردینگ←خانه←درس+بازخورد←تنظیمات←قفل والد(پین+چالش بزرگسال)←داشبورد+خروجی JSON←پین نادرست←حذف کامل←آنبوردینگ (فاز ۷: اسکرول کامپوزیتی قطعی در داشبورد + تلاش مجدد قطعی دیالوگ حذف) |
| AbacusTouchPathPerfTest (شبیه‌ساز) | 1 | ۰ شکست | بنچمارک مسیر لمس: ۲۰۰۰ تکرار — p95=16µs (هدف 100ms) |
| AudioAvailabilityInstrumentedTest (شبیه‌ساز، اطلاعاتی) | 1 | ۰ شکست | **FR-13**: اندازه‌گیری صادقانه دسترس‌پذیری گوینده — روی این شبیه‌ساز هیچ سرویس TTS نیست (status=-1، engines=[])؛ نتیجه در `reports/tts_availability.txt`؛ گیت کیفیت نیست (L-2) |
| **جمع دستگاه** | **8** | **۰ شکست** | |
| **مجموع کل** | **105** | **۰ شکست، ۰ خطا** | |

## ۴. تست‌های اجرا‌نشده / پوشش‌نداده (فهرست صادقانه — به‌روز پس از فاز ۷)

| حوزه | وضعیت | دلیل فنی | اقدام لازم برای پوشش |
|---|---|---|---|
| تست instrumentation/UI (Compose UI Test) | ✅ در CI روی شبیه‌ساز سبز (run #93، ۷/۷ + probe) | — | — |
| اجرای APK + اسکرین‌شات واقعی | ✅ در CI (۱۳ تصویر بدون تکرار + متادیتای دستگاه) | — | بازبینی بصری انسانی اسکرین‌شات‌ها (کارفرما/طراح) |
| اندازه‌گیری کارایی ≤100ms | ✅ روی شبیه‌ساز (p95=16µs؛ **دستگاه مرجع فیزیکی نیست** — در گزارش صادقانه ثبت شده) | — | تکرار بنچمارک روی دستگاه مرجع پس از آلفا |
| crash-recovery | ✅ ProcessDeathRecoveryTest (Robolectric، فایل واقعی Room) + سفر instrumentation شامل حذف کامل | — | — |
| property-based با seed | ✅ ۶۰۰۰ تبدیل با ۳ seed ثبت‌شده + ۵۰ چرخه reset/ظرفیت | — | توسعه fuzz بیشتر در صورت صلاحدید |
| پخش واقعی صوت TTS فارسی | ✅ پیاده‌سازی + کاهش شایسته (فاز ۷، ADR-15)؛ 🟡 سنجش کیفیت گوینده روی دستگاه فیزیکی | شبیه‌ساز CI هیچ سرویس TTS ندارد (probe اطلاعاتی run #93: status=-1، engines=[]) | سنجش گوینده فارسی روی دستگاه فیزیکی (L-2) |
| آزمون TalkBack فارسی و لمس واقعی روی دستگاه | ❌ انجام نشده | نیازمند دستگاه فیزیکی | بازبینی دستی با TalkBack روی دستگاه (L-8) |
| مهاجرت ۱→۲ با MigrationTestHelper روی instrumentation | 🟡 جایگزین Robolectric سبز است | فایل اسکیمای v1 export نشده بود (نسخه ۱ منتشر نشده) | Helper برای مهاجرت‌های آینده (schema export از نسخه فعلی فعال است) |
| بازبینی امنیتی مستقل (MASVS) و dependency scanning | ❌ انجام نشده | نیازمند بودجه/دسترسی بیرونی | در KNOWN_LIMITATIONS.md (L-11) ثبت شده |
| اتصال واقعی sync به سرور | ❌ انجام نشده | سرور وجود ندارد | پس از تأمین بک‌اند (L-1) |

## ۵. روش بازتولید نتایج

```bash
git clone https://github.com/aresmaeily2/UCMAS.git
cd UCMAS && git checkout feat/ucmas-abacus-mvp   # کامیت 58945c5 یا جدیدتر
./gradlew :core-domain:test        # ۵۷ تست دامنه
./gradlew testDebugUnitTest        # ۳۵ تست Robolectric (نیازمند Android SDK)
./gradlew lintDebug                # lint (نیازمند Android SDK)
./gradlew assembleDebug            # ساخت APK (نیازمند Android SDK)
./gradlew installDebug installDebugAndroidTest   # نیازمند شبیه‌ساز/دستگاه متصل
adb shell am instrument -w ir.abacus.kids.test/androidx.test.runner.AndroidJUnitRunner
```

اجرای instrumentation در CI به‌صورت خودکار با شبیه‌ساز انجام می‌شود (`.github/workflows/android-ci.yml`، جاب `instrumentation`) و شواهد (اسکرین‌شات/گزارش کارایی/logcat/متادیتا) در آرتیفکت `device-capture` هر run push آپلود می‌شود.

نتایج خام هر اجرا در آرتیفکت‌های run مربوطه (`test-results`، `lint-report`، `app-debug-apk`، `instrumentation-results`، `device-capture`) با نگهداری پیش‌فرض GitHub (۹۰ روز؛ مطابق `expires_at` واقعی از API) نگه‌داری می‌شود.
