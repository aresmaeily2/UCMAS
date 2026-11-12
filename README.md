# UCMAS — پلتفرم خودآموز چرتکه برای کودکان

اپلیکیشن اندرویدی **فارسی و راست‌چین** برای آموزش مرحله‌ای چرتکه سوروبان (۱:۴) به کودکان ۷ تا ۹ سال، با موتور تطبیقی توضیح‌پذیر، ذخیره‌سازی آفلاین و گزارش والد. پیاده‌سازی MVP واقعی و قابل ساخت بر اساس مستندات PRD/TSD/Learning-Specification.

> **وضعیت (به‌روز ۲۰۲۶-۱۱-۱۲):** instrumentation روی شبیه‌ساز **۱۸/۱۸ سبز در پنج اجرای متوالی (#279…#287، attempt 1)** — ریشه‌های flaky (F-1 پین والد · F-2 خانوادهٔ P0R2 با شواهد SUBMIT-TRACE: `received==stateTyped` یعنی ناهم‌خوانی از اسنپ‌شات کهنهٔ UiAutomator بود نه منطق اپ · F-4 فریم تکراری md5) ریشه‌یابی و با تستِ «راستی‌آزمایی‌محور» پایدار شدند؛ هیچ تستی حذف/skip/تضعیف نشده است (شمار assertion ثابت ۶۸→۶۸). آخرین CI سبز کامل: runs **#287 (push) / #288 (pull_request)** روی `861f593`. وضعیت صادقانهٔ آرتیفکت: آپلودها با پیام صریح `Artifact storage quota has been hit` شکست می‌خورند (اثر `continue-on-error` فقط روی گام‌های آپلود — گیت‌های عملکردی مستقل‌اند) و شواهد به‌جای آن در [`docs/reports/evidence/`](docs/reports/evidence/) با هش متعهد می‌شوند. آمادگی SME/Pilot: کد/تست/CI آمادهٔ بازبینی مستقل؛ سنجش گوینده روی دستگاه فیزیکی (L-2)، TalkBack فیزیکی (L-8) و کالیبراسیون با داده پایلوت (L-13) باقی است — [`governance/STATUS/KNOWN_LIMITATIONS.md`](governance/STATUS/KNOWN_LIMITATIONS.md). گزارش اعتبارسنجی نهایی: [`docs/reports/MISSION-VALIDATION-REPORT-2026-11-12.md`](docs/reports/MISSION-VALIDATION-REPORT-2026-11-12.md).

## چه چیزهایی دارد

| قابلیت | توضیح |
|---|---|
| چرتکه تعاملی سوروبان ۱:۴ | حرکت مهره بهشتی (۵) و ۴ مهره زمینی؛ **لایه لمس مستقل با کف ۴۸dp** (هدف لمسی جدا از اندازه بصری)؛ نمایش عدد زنده با اعداد فارسی |
| مسیر آموزش L0 تا L5 | ۶ درس نسخه‌بندی‌شده با مثال حل‌شده + بانک ۴۷۰ تمرین تولیدی قطعی (۱۴۵ واریانت معنایی، دشواری ۵سطحی واقعی) |
| طبقه‌بندی خطا | ۷ کد خطای آموزشی (E-REP تا E-HELP) با بازخورد محترمانه فارسی |
| موتور تطبیقی | قواعد شفاف با ReasonCode؛ ممنوعیت ارتقا با یک پاسخ یا سرعت؛ مرور فاصله‌دار ۱/۳/۷/۱۴ روز |
| آزمون تشخیصی | ۳ آیتم کوتاه برای تعیین نقطه شروع با سیاست محافظه‌کارانه |
| پروفایل کودک و قفل والد | کمینه‌سازی داده، پین + چالش ریاضی بزرگسال، رضایت نسخه‌بندی‌شده |
| گزارش والد | دقت، استقلال، استمرار ۷ روزه، خطای پرتکرار؛ اعلام صادقانه کمبود داده |
| حریم خصوصی (FR-12) | خروجی کامل JSON و حذف تراکنشی کامل داده کودک |
| Offline-First | Room منبع حقیقت؛ صف Outbox با idempotencyKey برای همگام‌سازی آینده |

## برای چه کسی؟

- **کودک ۷–۹ سال**: درس‌های کوتاه (۶–۱۲ دقیقه) با چرتکه مجازی، بازخورد آرام، جشن پیشرفت و نشان‌های واقعی.
- **والد**: داشبورد پیشرفت، کنترل صوت/حرکت/مقیاس متن، خروجی و حذف کامل داده.
- **متخصص آموزشی/توسعه‌دهنده**: قراردادهای پذیرش مکتوب، ماتریس اعتبارسنجی ۸ محوری هر درس، بانک تمرین ممیزی‌پذیر با شواهد متعهدشده.

## معماری

```mermaid
flowchart TB
    subgraph app[":app — Compose UI + Room + WorkManager"]
        UI["ui/ onboarding → home → lesson → physical → parent"]
        REPO["data/repository (LearningRepository)"]
        DB[("data/local (Room, DAO, Outbox)")]
    end
    subgraph core[":core-domain — Pure Kotlin (بدون اندروید)"]
        ENG["abacus/AbacusEngine (چرتکه ۱:۴)"]
        GEN["exercises/ExerciseBankGenerator (قطعی، seedدار)"]
        AD["adaptive/AdaptiveEngine + ErrorClassifier"]
        CUR["curriculum/CurriculumValidator"]
        REP["report/ParentReportBuilder + sync/SyncConflictResolver"]
    end
    JSON["app/src/main/assets/curriculum/mvp_curriculum_v1.json<br/>(۶ درس نسخه‌دار، authorApproval)"]
    UI -->|"هر لمس مهره = یک رویداد"| ENG
    UI --> REPO --> DB
    GEN --> AD
    CUR --> JSON
    AD --> REPO
```

- منطق ریاضی/تطبیقی **Pure Kotlin** و ۱۰۰٪ تست‌پذیر روی JVM (ADR-06 — [`governance/DECISIONS/DECISIONS.md`](governance/DECISIONS/DECISIONS.md)).
- جریان یک پاسخ: لمس ← موتور ← `ErrorClassifier` ← ثبت تلاش در Room ← `AdaptiveEngine` ← به‌روزرسانی تسلط/مرور.
- مرز تولید/انتخاب: بانک تمرین قطعی تولید می‌شود؛ انتخاب جلسه توسط موتور تطبیقی انجام می‌شود ([`docs/education/EXERCISE-GENERATOR-DESIGN.md`](docs/education/EXERCISE-GENERATOR-DESIGN.md)).

## ساخت و تست

```bash
./gradlew test                  # همه آزمون‌های JVM (core-domain + app)
./gradlew :core-domain:test     # فقط هسته دامنه (۱۱۲ تست)
./gradlew testDebugUnitTest     # آزمون‌های Android unit (Robolectric)
./gradlew lintDebug             # Android Lint
./gradlew assembleDebug         # APK دیباگ → app/build/outputs/apk/debug/
./gradlew installDebug installDebugAndroidTest   # برای instrumentation روی دستگاه/شبیه‌ساز متصل
```

پیش‌نیازها: JDK 17+ (تست‌شده Temurin 21)، Android SDK (compileSdk 34 / minSdk 24)، Gradle 8.7 (wrapper). `local.properties` کامیت نمی‌شود. CI: `.github/workflows/android-ci.yml` — هر push: JVM + unit + lint + build؛ push همچنین instrumentation روی شبیه‌ساز KVM با جمع‌آوری اسکرین‌شات/گزارش واقعی و گاردهای صداقت شواهد (md5 فریم تکراری، حداقل ۱۰ تصویر، گزارش کارایی لمس).

## ساختار مخزن (خلاصه)

```text
UCMAS/
├── .github/            # CI workflow + قالب‌های issue/PR
├── app/                # ماژول اندروید (src، schemas/Room، res)
├── core-domain/        # هسته Pure Kotlin + همه آزمون‌های JVM
├── governance/         # حاکمیت مستقل (الگوی ریاضی‌یار)
│   ├── DECISIONS/      # سجل تصمیم‌های معماری (ADR)
│   ├── AUDIT/          # ممیزی‌های مستقل (Agent 4 فنی · Agent 5 آموزشی · ممیزی اولیه)
│   ├── STATUS/         # وضعیت واقعی · محدودیت‌ها · آمادگی انتشار
│   ├── AGENT_ROLES.md  # نقش پنج ایجنت مستقل
│   └── QUALITY_GATES.md # دروازه‌های کیفیت و خطوط قرمز
├── assets/
│   ├── illustrations/  # تصاویر مفهومی ماسکات
│   ├── reference/      # مجوزهای OFL فونت‌های باندل‌شده
│   └── screenshots/    # گالری قبل/بعد + برش‌های موضوعی (شواهد واقعی CI)
├── docs/
│   ├── architecture/   # ساختار مخزن و معماری
│   ├── curriculum/     # بازبینی برنامه درسی
│   ├── design/         # اسناد طراحی (۵ سند)
│   ├── education/      # ماتریس درس‌ها، تنوع تمرین، طراحی ژنراتور
│   ├── product/        # بک‌لاگ محصول
│   ├── quality/        # دروازه‌های پذیرش P0/P1 + حسابرسی بازسازی
│   ├── reports/        # دفتر کار + شواهد ماشینی متعهدشده (evidence/)
│   ├── security/       # بازبینی امنیت
│   └── testing/        # راهنما و نتایج آزمون
├── app/src/main/assets/curriculum/   # منبع واحد محتوا (runtime)
├── SHA256SUMS.txt      # مانیفست هش واقعی فایل‌های ردیابی‌شده
└── README.md · CHANGELOG.md · CONTRIBUTING.md · SECURITY.md
```

دسترس‌پذیری: RTL کامل و اعداد فارسی؛ کف هدف لمسی ۴۸dp برای هر مهره (تست ماشینی ۴ اندازه صفحه)؛ TalkBack با CD فارسی همه مهره‌ها؛ کاهش حرکت و مقیاس متن قابل تنظیم. حریم خصوصی: بدون اینترنت/تبلیغ/ردیابی؛ پین والد PBKDF2-120k؛ حذف تراکنشی کامل (FR-12).

## مشارکت

راهنمای کامل شاخه/کامیت/PR/بازبینی: [`CONTRIBUTING.md`](CONTRIBUTING.md) · گزارش آسیب‌پذیری: [`SECURITY.md`](SECURITY.md) · تاریخ نسخه‌ها: [`CHANGELOG.md`](CHANGELOG.md)

### نقشه مستندات

| دسته | مسیر |
|---|---|
| حاکمیت | [`governance/`](governance/) — نقش‌ها ([`AGENT_ROLES.md`](governance/AGENT_ROLES.md)) · دروازه‌های کیفیت ([`QUALITY_GATES.md`](governance/QUALITY_GATES.md)) |
| وضعیت و برنامه | [`governance/STATUS/STATUS.md`](governance/STATUS/STATUS.md) · [`docs/product/BACKLOG-45.md`](docs/product/BACKLOG-45.md) |
| پذیرش و کیفیت | [`docs/quality/P0R2-ACCEPTANCE.md`](docs/quality/P0R2-ACCEPTANCE.md) · [`docs/quality/TRACEABILITY.md`](docs/quality/TRACEABILITY.md) · [`docs/quality/P1-BLOCK-01-ACCEPTANCE.md`](docs/quality/P1-BLOCK-01-ACCEPTANCE.md) |
| آموزشی | [`docs/education/LESSON-VALIDATION-MATRIX.md`](docs/education/LESSON-VALIDATION-MATRIX.md) · [`docs/education/EXERCISE-DIVERSITY-AUDIT.md`](docs/education/EXERCISE-DIVERSITY-AUDIT.md) · [`docs/education/EXERCISE-GENERATOR-DESIGN.md`](docs/education/EXERCISE-GENERATOR-DESIGN.md) · [`docs/curriculum/CURRICULUM_REVIEW.md`](docs/curriculum/CURRICULUM_REVIEW.md) |
| طراحی و دارایی‌ها | [`docs/design/`](docs/design/) · [`assets/screenshots/`](assets/screenshots/) · [`assets/illustrations/`](assets/illustrations/) |
| آزمون و انتشار | [`docs/testing/TESTING.md`](docs/testing/TESTING.md) · [`docs/testing/FINAL-CI-EVIDENCE.md`](docs/testing/FINAL-CI-EVIDENCE.md) · [`docs/testing/FLAKY-TEST-REGISTER.md`](docs/testing/FLAKY-TEST-REGISTER.md) · [`governance/STATUS/RELEASE-READINESS.md`](governance/STATUS/RELEASE-READINESS.md) |
| ممیزی و امنیت | [`governance/AUDIT/AUDIT.md`](governance/AUDIT/AUDIT.md) · [`governance/AUDIT/CODE_REVIEW_FINDINGS.md`](governance/AUDIT/CODE_REVIEW_FINDINGS.md) · [`docs/security/SECURITY-REVIEW.md`](docs/security/SECURITY-REVIEW.md) |
| شواهد و تصمیمات | [`docs/reports/evidence/`](docs/reports/evidence/) · [`governance/DECISIONS/DECISIONS.md`](governance/DECISIONS/DECISIONS.md) · [`docs/reports/WORKLOG.md`](docs/reports/WORKLOG.md) |
| Closeout نهایی P1 | [`governance/STATUS/FINAL-CLOSEOUT.md`](governance/STATUS/FINAL-CLOSEOUT.md) · [`governance/AUDIT/FINAL-REPOSITORY-AUDIT.md`](governance/AUDIT/FINAL-REPOSITORY-AUDIT.md) · [`docs/quality/OPEN-ITEMS-REGISTER.md`](docs/quality/OPEN-ITEMS-REGISTER.md) · [`docs/reports/evidence/run-265-closeout/README.md`](docs/reports/evidence/run-265-closeout/README.md) |
