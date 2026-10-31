# سند آزمون (TESTING.md)

آخرین به‌روزرسانی: 2026-10-31 (بازطراحی P0 — پایه: run #125 @ `a8a9826`؛ پایه قبلی: run #107 @ `6062ed8` تاریخی شد) | شاخه: `feat/ucmas-abacus-mvp` | این سند تنها مرجع «فرمان‌ها، محیط، نتایج واقعی و تست‌های اجرا‌نشده» است و با RELEASE-READINESS.md ناسازگار نیست (RELEASE-READINESS جمع‌بندی انتشار است).

## ۱. محیط‌های اجرا

| محیط | مشخصات | چه چیزی در آن اجرا می‌شود |
|---|---|---|
| CI گیت‌هاب — جاب `build-and-test` (GitHub-hosted `ubuntu-latest`) | JDK 21 (Temurin)، Gradle 8.7 (wrapper)، AGP 8.4.2، Kotlin 1.9.24 | تست دامنه JVM، تست اندروید Robolectric، `lintDebug`، `assembleDebug` |
| CI گیت‌هاب — جاب `instrumentation` (همان runner + KVM + شبیه‌ساز API 30 google_apis/x86_64/pixel_5، بدون پنجره، swiftshader) | فقط روی push/workflow_dispatch | `installDebug` + `am instrument` — ۶ آزمون سفر واقعی + ۱ آزمون کارایی + گرفتن ۱۳ اسکرین‌شات + گزارش کارایی + logcat + متادیتای دستگاه |
| محلی (این محیط build) | JDK 21، **بدون Android SDK / بدون `/dev/kvm` / بدون adb** (کش Gradle نیز در reset محیط پاک شد) | 2026-10-31: بازتولید JVM دامنه روی کلون تمیز با kotlinc 1.9.24 + JUnit4 → `OK (57 tests)` — هم‌نتیجه با CI؛ ماژول app و شبیه‌ساز فقط در CI اجرا می‌شوند |

نکته صداقت: ماژول `app` و شبیه‌ساز در محیط محلی قابل اجرا نیستند؛ اعتبارسنجی کامل هر push در CI انجام می‌شود و جاب instrumentation فقط روی push (نه pull_request) اجرا می‌شود (کنترل هزینه) — شواهد push برای کامیت head همان PR معتبر است.

## ۲. فرمان‌ها و نتیجه واقعی آخرین اجرا

پایه شواهد (آخرین اجرای کامل): `a8a9826` — **run #125 (push، id 41202364587)**، هر دو جاب `success`. در run #126 (pull_request همین کامیت) جاب instrumentation طبق طراحی workflow اجرا نمی‌شود.
لینک: https://github.com/aresmaeily2/UCMAS/actions/runs/41108079988
وضعیت instrumentation در دو نوع event: روی **push** اجرا می‌شود (run #125 — هر دو جاب)؛ روی **pull_request** طبق طراحی workflow (`if: github.event_name == 'push' || 'workflow_dispatch'`) جاب instrumentation `skipped` می‌شود (run #126، id 41202370261، فقط build-and-test سبز) — شواهد push برای کامیت head همان PR معتبر است.
اجراهای قبلی (run #97 روی `58275a3`، #78 روی `58945c5`، #82 روی `bae4e11`، #11 روی `1089bab` و…) شواهد تاریخی همان کامیت‌های خودند.

| فرمان | محیط | نتیجه واقعی | مدرک |
|---|---|---|---|
| `./gradlew :core-domain:test` | CI run #125 | ✅ **۶۵ تست، ۰ شکست، ۰ خطا** (۵۷ قبلی + ۸ آزمون ProgressSummaryBuilder) | آرتیفکت `test-results` (XML تجزیه‌شده) |
| `./gradlew testDebugUnitTest` | CI run #125 | ✅ **۴۷ تست، ۰ شکست** (۴۰ قبلی + ۷ آزمون ThemeSpec) | همان آرتیفکت، پوشه `app/...` |
| `./gradlew lintDebug` | CI run #125 | ✅ **۰ خطا، ۱۶ هشدار** (GradleDependency ۱۲، ModifierParameter ۲، UnusedResources و…) | آرتیفکت `lint-report` (`lint-results-debug.xml` تجزیه‌شده) |
| `./gradlew assembleDebug` | CI run #125 | ✅ `app-debug.apk` — **۹٬۰۳۸٬۵۹۲ بایت** (+۵۵۰KB فونت‌های OFL)، SHA-256: `63cf55bd06856aaf39dd29acde014ce4140d9f3db5fa21548cb6aaa92c5a779c` | آرتیفکت `app-debug-apk` (hash روی فایل دانلودشده) |
| `am instrument` (۶ سفر + ۱ کارایی) | CI run #125 — شبیه‌ساز API 30 | ✅ **۷/۷ پاس** (سفر کامل + انتخاب تم با اثبات DB + نشان اولین قدم) — `OK (7 tests)` | آرتیفکت `device-capture` + verdict `INSTRUMENTATION_TESTS_OK` در لاگ جاب |
| `am instrument` (probe صوتی اطلاعاتی) | CI run #107 — فراخوانی مجزا پس از مسیر اصلی | ✅ **۱/۱** — `OK (1 test)`؛ ثبت صادقانه: شبیه‌ساز CI سرویس TTS ندارد (status=-1، engines=[]، AppsFilter BLOCKED) — L-2 | `device-capture/reports/tts_availability.txt` + verdict `AUDIO_PROBE_REPORT_OK` |
| اسکرین‌شات واقعی | CI run #125 | ✅ **۱۶ تصویر 1080×2340، md5 همه یکتا** (شامل 06 انتخابگر تم، 07 خانه تم تاریک، 16 نشان اولین قدم) (verdict `NO_DUPLICATE_SCREENSHOTS`) | آرتیفکت `device-capture/screenshots` |
| گزارش کارایی | CI run #125 | ✅ `reports/abacus_touch_path_emulator.txt` — **p50=36µs، p95=80µs** (هدف PRD: 100ms) | همان آرتیفکت + verdict `PERF_REPORT_OK` |

## ۳. تفکیک ۱۱۲ آزمون واحد + ۸ آزمون دستگاه (از XML آرتیفکت test-results، run #125؛ تفکیک ۹۷تایی run #107 تاریخی)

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
| AbacusTouchPathPerfTest (شبیه‌ساز) | 1 | ۰ شکست | بنچمارک مسیر لمس: ۲۰۰۰ تکرار — p95=14µs (هدف 100ms) |
| AudioAvailabilityInstrumentedTest (شبیه‌ساز، اطلاعاتی) | 1 | ۰ شکست | **FR-13**: اندازه‌گیری صادقانه دسترس‌پذیری گوینده — روی این شبیه‌ساز هیچ سرویس TTS نیست (status=-1، engines=[])؛ نتیجه در `reports/tts_availability.txt`؛ گیت کیفیت نیست (L-2) |
| **جمع دستگاه** | **8** | **۰ شکست** | |
| **مجموع کل** | **105** | **۰ شکست، ۰ خطا** | |

## ۴. تست‌های اجرا‌نشده / پوشش‌نداده (فهرست صادقانه — به‌روز پس از فاز ۷)

| حوزه | وضعیت | دلیل فنی | اقدام لازم برای پوشش |
|---|---|---|---|
| تست instrumentation/UI (Compose UI Test) | ✅ در CI روی شبیه‌ساز سبز (آخرین: run #125، ۷/۷ + probe) | — | — |
| اجرای APK + اسکرین‌شات واقعی | ✅ در CI (۱۳ تصویر بدون تکرار + متادیتای دستگاه) | — | بازبینی بصری انسانی اسکرین‌شات‌ها (کارفرما/طراح) |
| اندازه‌گیری کارایی ≤100ms | ✅ روی شبیه‌ساز (p95=80µs در run #125؛ **دستگاه مرجع فیزیکی نیست** — در گزارش صادقانه ثبت شده) | — | تکرار بنچمارک روی دستگاه مرجع پس از آلفا |
| crash-recovery | ✅ ProcessDeathRecoveryTest (Robolectric، فایل واقعی Room) + سفر instrumentation شامل حذف کامل | — | — |
| property-based با seed | ✅ ۶۰۰۰ تبدیل با ۳ seed ثبت‌شده + ۵۰ چرخه reset/ظرفیت | — | توسعه fuzz بیشتر در صورت صلاحدید |
| پخش واقعی صوت TTS فارسی | ✅ پیاده‌سازی + کاهش شایسته (فاز ۷، ADR-15)؛ 🟡 سنجش کیفیت گوینده روی دستگاه فیزیکی | شبیه‌ساز CI هیچ سرویس TTS ندارد (probe اطلاعاتی run #125: status=-1، engines=[]) | سنجش گوینده فارسی روی دستگاه فیزیکی (L-2) |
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

اجرای instrumentation در CI به‌صورت خودکار با شبیه‌ساز انجام می‌شود (`.github/workflows/android-ci.yml`، جاب `instrumentation` — فقط روی push/workflow_dispatch؛ در runهای pull_request طبق همین شرط `skipped` می‌شود) و شواهد (اسکرین‌شات/گزارش کارایی/logcat/متادیتا) در آرتیفکت `device-capture` هر run push آپلود می‌شود.

بازتولید JVM بدون Android SDK (ثبت واقعی 2026-10-31): کلون تمیز `6062ed8` + kotlinc 1.9.24 (با پلاگین serialization) + JUnit4 → `OK (57 tests)` — دقیقاً همان ۵۷ تست کلاس‌به‌کلاس CI (`:core-domain:test`).

نتایج خام هر اجرا در آرتیفکت‌های run مربوطه (`test-results`، `lint-report`، `app-debug-apk`، `instrumentation-results`، `device-capture`) با نگهداری پیش‌فرض GitHub (۹۰ روز؛ مطابق `expires_at` واقعی از API) نگه‌داری می‌شود.
