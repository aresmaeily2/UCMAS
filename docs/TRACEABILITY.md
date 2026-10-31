# ماتریس ردیابی نیازمندی‌ها (Requirements Traceability Matrix)

تاریخ ممیزی: 2026-10-29 (بازتأییدی 2026-10-31) | شاخه: `feat/ucmas-abacus-mvp` | مبنای مقایسه: 01-PRD، 02-TSD، 03-Learning-Specification (نسخه 0.1) | پایه شواهد CI: run #107 @ `6062ed8`

علامت‌ها: ✅ پیاده‌سازی‌شده و آزمون واقعی | 🟡 نیمه‌کاره/ناقص با توضیح | ❌ پیاده‌نشده (خارج از MVP یا مسدود)

## ۱. نیازمندی‌های کارکردی PRD (FR-01 تا FR-15)

| شناسه | نیازمندی PRD | محل پیاده‌سازی | آزمون واقعی | وضعیت | شکاف باقی‌مانده |
|---|---|---|---|---|---|
| FR-01 | پروفایل کودک با گروه سنی و دسترس‌پذیری توسط والد | OnboardingScreen، ChildProfileEntity، LearningRepository | AppDatabaseTest، AppDatabaseMigrationTest | ✅ | — |
| FR-02 | آزمون تشخیصی و نقطه شروع با دلیل | diagnosticItems در curriculum JSON + LessonViewModel | CurriculumValidatorTest، AdaptiveEngineTest | ✅ | پیشنهاد سطح با ReasonCode در UI درس نمایش داده می‌شود |
| FR-03 | چرتکه تعاملی؛ هم‌خوانی همیشگی عدد با مهره‌ها | AbacusEngine + InteractiveAbacusComposable | AbacusEngineTest + AbacusBoundaryTest (۲۳ تست) | ✅ | تست لمس واقعی روی دستگاه لازم است (L-6/L-8) |
| FR-04 | درس نسخه‌بندی‌شده با هدف/مثال/تمرین/بازخورد/معیار تسلط | mvp_curriculum_v1.json + CurriculumProvider + LessonScreen | CurriculumValidatorTest (۶ تست) | ✅ | — |
| FR-05 | ثبت کامل تلاش با داده کمینه | AttemptRecord/Entity + DAO (insertAttemptIdempotent) | AppDatabaseTest (idempotency) | ✅ | — |
| FR-06 | بازخورد مشخص، محترمانه، خطامحور | ErrorClassifier + ErrorType (۷ کد) + پیام‌های فارسی | ErrorClassifierTest (۹ تست) | ✅ | — |
| FR-07 | موتور تطبیقی قاعده‌محور نسخه‌بندی‌شده | AdaptiveEngine (۸ قاعده) + AdaptiveReasonCode | AdaptiveEngineTest (۸ شاخه) | ✅ | آستانه‌ها فرضیه اولیه‌اند تا پایلوت (PILOT-01) |
| FR-08 | مرور فاصله‌دار قابل تنظیم | reviewIntervalsDays [1,3,7,14] در AdaptiveConfig | AdaptiveEngineTest، SyncConflictResolverTest | ✅ | تنظیم نهایی با داده پایلوت |
| FR-09 | آفلاین کامل | Room + assets محلی + مانیفست بدون مجوز شبکه | AppDatabaseTest، CurriculumAssetPresenceTest | ✅ | — |
| FR-10 | همگام‌سازی بدون حذف بی‌صدا، قابل تکرار | SyncOutbox + idempotencyKey + SyncConflictResolver + DEAD_LETTER | AppDatabaseTest، SyncConflictResolverTest (۵ تست) | 🟡 | کلاینت شبکه/سرور وجود ندارد (نیازمند بک‌اند)؛ قرارداد REST در DECISIONS.md |
| FR-11 | گزارش والد با تعریف شفاف شاخص‌ها | ParentReportBuilder + ParentDashboardScreen | ParentReportBuilderTest (۵ تست) | ✅ | — |
| FR-12 | رضایت، خروجی داده، حذف پروفایل | ConsentRecordEntity + exportChildData + deleteEntireChildProfileData | AppDatabaseTest + AppDatabaseMigrationTest + ParentCredentialStoreTest | ✅ | فایل خروجی فقط در حافظه خصوصی اپ؛ اشتراک‌گذاری سیستمی در گام بعد |
| FR-13 | صوت فارسی قابل کنترل (P1) | TTS سیستم فارسی (audio/AndroidSpeechEngine) + گیت audioEnabled والد + کاهش شایسته | LessonAudioTest (۵) + AudioAvailabilityInstrumentedTest (۱، اطلاعاتی) | ✅ پیاده‌سازی | پخش خودکار سؤال/بازخورد واقعی است (ADR-15)؛ سنجش کیفیت گوینده روی دستگاه فیزیکی باقی است (L-2) |
| FR-14 | یادآور محلی (P1) | — | — | ❌ | خارج از محدوده MVP طبق PRD بخش ۵ (P0 قبل از P1) |
| FR-15 | مدیریت محتوا با شناسه/نسخه (P1) | schemaVersion + curriculumVersion + authorApproval | CurriculumValidatorTest | ✅ | گردش کار بازگشت نسخه دستی است (فایل‌محور) |

## ۲. نیازمندی‌های غیرکارکردی PRD (بخش ۷)

| نیازمندی | شواهد پیاده‌سازی/آزمون | وضعیت |
|---|---|---|
| کارایی (پاسخ ≤100ms روی دستگاه مرجع) | منطق خالص قطعی بدون I/O در مسیر لمس (AbacusEngine)؛ اندازه‌گیری واقعی روی دستگاه مرجع هنوز انجام نشده | 🟡 نیازمند اندازه‌گیری دستگاه |
| پایداری (خروج ناگهانی پیشرفت را نبرد) | Room تراکنشی؛ ثبت تلاش بلافاصله پس از هر پاسخ؛ حالت UI از DB بازسازی می‌شود | ✅ — `ProcessDeathRecoveryTest` (بستن اجباری → بازگشایی → ادامه درس؛ فاز ۵، سبز در run #107) |
| دسترس‌پذیری | اهداف لمسی ≥۴۸dp، fontScale در مدل، reduceMotion (ستون مهاجرت ۱→۲)، برچسب TalkBack فارسی، RTL سراسری | ✅ کد + 🟡 تست TalkBack روی دستگاه باقی است |
| امنیت | PIN هش‌شده با salt + مقایسه زمان‌ثابت + قفل تلاش (SEC-02)؛ بدون مجوز شبکه؛ allowBackup=false | ✅ + بازبینی کامل در SECURITY-REVIEW.md |
| حریم خصوصی | داده کمینه (نام مستعار، گروه سنی)، رضایت نسخه‌بندی‌شده، حذف/خروجی کامل | ✅ |
| نگهداری | دو ماژول (core-domain خالص JVM + app)، ۹۷ آزمون واحد + ۸ آزمون دستگاه در CI (run #107)، lint در CI | ✅ |
| محلی‌سازی | رشته‌های فارسی در کد/محتوا، تبدیل ارقام فارسی، RTL | ✅ استخراج رشته‌ها به strings.xml کامل نیست (بخشی) 🟡 |

## ۳. قراردادهای TSD

| بند TSD | الزام | شواهد | وضعیت |
|---|---|---|---|
| §۱ معماری لایه‌ای، وابستگی به Domain | core-domain بدون وابستگی اندروید؛ app → core-domain | build.gradle.kts هر دو ماژول | ✅ |
| §۳ پشته | Compose/M3، ViewModel+StateFlow، Room، WorkManager، CI | کد app | ✅ — DI ساده (AppContainer دستی) به‌جای Hilt/Koin (تصمیم ADR-06؛ TSD «تصمیم تیم» را مجاز می‌داند) ✅ |
| §۴ ماژول‌ها | تفکیک app/core-domain | ساختار مخزن | ✅ (تجمیع چند feature در app به‌جای ماژول‌های جدا — مقیاس MVP) |
| §۵ مدل داده | ۷ موجودیت TSD | ۵ موجودیت Room: ChildProfile، ConsentRecord، Attempt، SkillMastery، SyncOperation | ✅ (Skill و Lesson در فایل JSON نسخه‌بندی‌شده — مطابق §۶) |
| §۶ قرارداد محتوا | id/version/locale/objective/.../authorApproval | mvp_curriculum_v1.json + CurriculumValidatorTest | ✅ — feedbackMap و accessibilityNotes به‌صورت پیام‌های ErrorType/متن درس؛ فیلد صریح JSON ندارند 🟡 |
| §۷ قرارداد چرتکه | pure/deterministic، invariant، تست مرزی | AbacusEngine + ۲۳ تست (مرزی جدید شامل انتقال/قرض زنجیره‌ای، صفر، بیشینه، reset + property ۶۰۰۰ تبدیل با ۳ seed) | ✅ |
| §۸ همگام‌سازی | Outbox، retry+backoff، dead-letter، ادغام تعارض | SyncManager + SyncConflictResolver + تست‌ها | 🟡 کلاینت شبکه نیازمند سرور |
| §۹ امنیت | بدون اسرار در مخزن، حداقل داده، MASVS | SECURITY-REVIEW.md؛ بازبینی کامل MASVS مستقل هنوز انجام نشده 🟡 | 🟡 |
| §۱۰ آزمون و CI | Unit (چرتکه/قواعد/**migration**)، Property-based، lint، build | CI: تست دامنه + تست Android + lintDebug + build + مهاجرت ۱→۲ واقعی + **تست UI خودکار در مسیر بحرانی روی شبیه‌ساز KVM (از فاز ۶؛ run #107: ۷/۷ + probe اطلاعاتی)** | ✅ (تکرار دوره‌ای روی دستگاه‌های فیزیکی متنوع باقی است — L-7) |
| §۱۱ انتشار | محیط‌های جدا، feature flags، rollback | اعمال‌نشده — مرحله انتشار پس از پایلوت | ❌ (طبق برنامه مرحله‌ای، مسدود به تصمیم کارفرما) |

## ۴. مشخصات آموزشی Learning-Specification

| بند | الزام | شواهد | وضعیت |
|---|---|---|---|
| §۲ اصول | مثال حل‌شده → تمرین هدایت‌شده → بازیابی مستقل؛ بازخورد خطامحور | workedExample + exercises(guided) + ErrorType | ✅ |
| §۳ گروه‌های سنی | ۴–۶، ۷–۹، ۱۰–۱۲؛ سن فقط برای UX | AgeBand (defaultSessionMinutes، fontScale) | ✅ |
| §۴ نقشه مهارت | L0..L7 با پیش‌نیاز | SkillId (L0..L7 + prerequisites) | ✅ — درس‌های L0..L5 کامل با کلید پاسخ و اعتبارسنجی خودکار (CurriculumValidatorTest: «covers base path L0 to L5»)؛ L6/L7 بدون درس — صریحاً خارج از محدوده محتوای MVP؛ **امضای انسانی متخصص (CUR-01) باقی است** 🟡 |
| §۵ ساختار درس | هدف کودک‌فهم، بازیابی پیش‌نیاز، مثال، تمرین، جمع‌بندی | curriculum JSON + LessonScreen | ✅ (بازیابی کوتاه پیش‌نیاز به‌صورت آیتم تشخیصی درس) |
| §۶ طبقه‌بندی خطا | ۷ کد با پاسخ آموزشی | ErrorType + ErrorClassifierTest | ✅ |
| §۷ موتور تطبیقی | ۷ قاعده + reasonCode | AdaptiveEngine ۸ قاعده + AdaptiveReasonCode (۹ کد) | ✅ |
| §۸ تسلط و مرور | وضعیت کیفی ۴گانه؛ مرور ۱/۳/۷/۱۴ | MasteryStatus + reviewIntervalsDays | ✅ |
| §۹ عدالت | بدون برچسب ضعیف/باهوش؛ بازگشت بدون حس شکست | پیام‌های بازخورد محترمانه؛ DELAYED_REVIEW_WEAK بدون پاک‌کردن سابقه | ✅ |
| §۱۱ تأیید محتوا | پاسخ مرجع مستقل، بدون دوپهلو، ثبت نسخه/بازبین | CurriculumValidator + authorApproval | ✅ فنی — **امضای انسانی متخصص چرتکه (CUR-01) هنوز انجام نشده؛ مسدود به کارفرما** |

## ۵. جمع‌بندی شکاف‌های ناقص (خلاصه صادقانه)

1. **همگام‌سازی سرور (FR-10):** منطق سمت دستگاه کامل؛ بدون سرور واقعی قابل پایان نیست.
2. **محتوای درس‌ها:** مسیر پایه L0..L5 کامل با کلید پاسخ و اعتبارسنجی خودکار است؛ L6/L7 صریحاً خارج از محدوده محتوای MVP است؛ **امضای متخصص چرتکه (CUR-01/CUR-02) باقی است.**
3. **صوت (FR-13) و یادآور (FR-14):** صوت با TTS سیستم پیاده شد (فاز ۷، ADR-15) — سنجش کیفیت گوینده روی دستگاه فیزیکی باقی است (L-2)؛ یادآور پیاده‌نشده و نیازمند تأیید کارفرما (L-3).
4. **تست UI خودکار:** روی شبیه‌ساز KVM در CI سبز است (run #107 — ۷/۷ سفر + probe اطلاعاتی + ۱۳ اسکرین‌شات)؛ **اجرای لمسی/TalkBack روی دستگاه فیزیکی واقعی** به بازبینی کارفرما/تستر موکول می‌شود (L-6/L-8).
5. **بازبینی مستقل OWASP MASVS و dependency scanning:** ساختار امنیتی رعایت شده؛ بازبینی امنیتی مستقل بیرونی در صف.
6. **استخراج کامل رشته‌های فارسی به resources:** بخشی از رشته‌ها هنوز در کد Compose هستند.
