# UCMAS — پلتفرم خودآموز چرتکه برای کودکان

اپلیکیشن اندرویدی فارسی و راست‌چین برای آموزش مرحله‌ای چرتکه سوروبان (۱:۴) با موتور تطبیقی توضیح‌پذیر، ذخیره‌سازی آفلاین و گزارش والد. این مخزن پیاده‌سازی MVP واقعی و قابل ساخت بر اساس مستندات PRD/TSD/Learning-Specification است.

> **وضعیت:** MVP قابل build با ۱۲۰ بررسی خودکار سبز در CI (۱۱۲ آزمون واحد + ۷ آزمون شبیه‌ساز + ۱ probe اطلاعاتی صوتی)، lint بدون خطا (۱۶ هشدار)، ۱۶ اسکرین‌شات واقعی از شبیه‌ساز CI و **پیاده‌سازی** صوت TTS فارسی — **کیفیت گوینده فارسی روی دستگاه فیزیکی سنجیده نشده** (شبیه‌ساز CI سرویس TTS ندارد؛ probe اطلاعاتی: status=-1). **بازطراحی P0 هویت بصری/UX کامل شد:** ۶ تم، Design System توکن‌محور، ماسکات «مهره»، فونت‌های Vazirmatn/Lalezar، خانه داده‌محور — گالری در [`docs/design/gallery/`](docs/design/gallery/README.md). پایه شواهد: [run #125 (push)](https://github.com/aresmaeily2/UCMAS/actions/runs/41202364587) روی کامیت `a8a9826`. آزمون لمسی دستگاه فیزیکی، تأیید متخصص آموزشی و پایلوت هنوز انجام نشده‌اند (فهرست دقیق در [`docs/product/KNOWN_LIMITATIONS.md`](docs/product/KNOWN_LIMITATIONS.md)). جزئیات وضعیت در [`docs/product/STATUS.md`](docs/product/STATUS.md).

## قابلیت‌های اصلی

| قابلیت | توضیح |
|---|---|
| چرتکه تعاملی سوروبان ۱:۴ | حرکت مهره بهشتی (۵) و ۴ مهره زمینی با invariantهای قانونی؛ نمایش عدد زنده با اعداد فارسی |
| مسیر آموزش L0 تا L5 | درس‌های نسخه‌بندی‌شده با مثال حل‌شده، تمرین هدایت‌شده/مستقل و کلید پاسخ راستی‌آزمایی‌شده توسط موتور |
| طبقه‌بندی خطا | ۷ کد خطای آموزشی (E-REP تا E-HELP) با بازخورد محترمانه فارسی |
| موتور تطبیقی | قواعد شفاف با ReasonCode؛ ممنوعیت ارتقا با یک پاسخ یا سرعت؛ مرور فاصله‌دار ۱/۳/۷/۱۴ روز |
| آزمون تشخیصی | ۳ آیتم کوتاه برای تعیین نقطه شروع با سیاست محافظه‌کارانه |
| پروفایل کودک و قفل والد | کمینه‌سازی داده، پین + چالش ریاضی بزرگسال، رضایت نسخه‌بندی‌شده |
| گزارش والد | دقت، استقلال، استمرار ۷ روزه، خطای پرتکرار؛ اعلام صادقانه کمبود داده |
| حریم خصوصی (FR-12) | خروجی کامل JSON و حذف تراکنشی کامل داده کودک |
| Offline-First | Room منبع حقیقت؛ صف Outbox با idempotencyKey برای همگام‌سازی آینده |

## پیش‌نیازها

- **JDK 17+** (تست‌شده با Temurin 21)
- **Android SDK**: `compileSdk=34`, `minSdk=24`, `targetSdk=34` (تست‌شده با build-tools 34.0.0)
- **Gradle 8.7** (از طریق wrapper دانلود می‌شود)
- Kotlin **1.9.24** + AGP **8.4.2** + KSP **1.9.24-1.0.20** (نسخه‌ها در `build.gradle.kts` ریشه پین شده‌اند)

## ساخت، اجرا و تست

```bash
# ۱) اجرای همه آزمون‌های واحد (دامنه + اپ؛ روی JVM، بدون شبیه‌ساز)
./gradlew test

# یا جداگانه:
./gradlew :core-domain:test        # ۵۷ تست موتور چرتکه/تطبیقی/محتوا/گزارش/تعارض
./gradlew testDebugUnitTest        # ۴۰ تست Room/PIN/مهاجرت/صوت (۳۵ Robolectric + ۵ JVM صوتی)

# ۲) ساخت APK قابل نصب Debug
./gradlew assembleDebug
# خروجی: app/build/outputs/apk/debug/app-debug.apk

# ۳) نصب روی دستگاه/شبیه‌ساز متصل
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

پروژه از یک clone تازه قابل ساخت است؛ `local.properties` به‌صورت خودکار/دستی با `sdk.dir` ساخته می‌شود و نباید کامیت شود. CI در `.github/workflows/android-ci.yml` همین مراحل را روی هر PR اجرا می‌کند.

## معماری

```
┌───────────────────────────────────────────────┐
│ :app (Compose UI + Room + WorkManager)        │
│  ui/onboarding → home → lesson → parent       │
│         ↓ (فراخوانی)                          │
│  data/repository (LearningRepository)         │
│  data/local (Room, DAO, Outbox)               │
└──────────────┬────────────────────────────────┘
               ↓ وابستگی یک‌طرفه
┌───────────────────────────────────────────────┐
│ :core-domain (Pure Kotlin — بدون اندروید)     │
│  abacus/AbacusEngine — چرتکه ۱:۴ و گام‌ها     │
│  adaptive/AdaptiveEngine + ErrorClassifier    │
│  curriculum/CurriculumValidator               │
│  report/ParentReportBuilder                   │
│  sync/SyncConflictResolver                    │
└───────────────────────────────────────────────┘
```

- منطق ریاضی و تطبیقی **Pure Kotlin** و ۱۰۰٪ تست‌پذیر روی JVM است (ADR-06).
- رندر Compose فقط نمایش مدل است؛ هر لمس مهره یک رویداد به `AbacusEngine` می‌فرستد.
- جریان یک پاسخ: لمس ← موتور ← بررسی با `ErrorClassifier` ← ثبت تلاش در Room ← `AdaptiveEngine` ← به‌روزرسانی تسلط/مرور.

## دسترس‌پذیری

- چیدمان RTL کامل و اعداد فارسی
- اهداف لمسی مهره ۵۴×۴۴dp با فاصله؛ برچسب‌های TalkBack فارسی برای همه مهره‌ها و نمایشگر
- کلید «کاهش حرکت» در تنظیمات (انیمیشن snap)
- مقیاس متن قابل تنظیم (۱.۰ / ۱.۱ / ۱.۲۵) بر اساس گروه سنی

## حریم خصوصی

- بدون اینترنت، بدون تبلیغ، بدون ردیابی؛ همه داده در Room محلی
- نام مستعار اختیاری؛ بدون نام واقعی، کد ملی یا تاریخ تولد
- رضایت والد نسخه‌بندی‌شده، خروجی JSON کامل و حذف تراکنشی (FR-12)
- پین والد با PBKDF2-HMAC-SHA256 (۱۲۰٬۰۰۰ تکرار + salt تصادفی + فرمت نسخه‌دار) ذخیره می‌شود و رکوردهای قدیمی SHA-256 در نخستین ورود موفق شفاف مهاجرت می‌کنند (ADR-09 به‌روز؛ Keystore پس از MVP — L-10)

## محدودیت‌های شناخته‌شده MVP

- درس‌های L6 و L7 محتوا ندارند؛ موتور و UI این را صادقانه اعلام می‌کنند و در L5 تثبیت ادامه می‌یابد.
- همگام‌سازی ابری: مکانیزم Outbox/تعارض کامل است ولی کلاینت شبکه و سرور وجود ندارد (ADR-12).
- صوت فارسی (FR-13) با TTS سیستم پیاده‌سازی شده است (گیت والد + کاهش شایسته — فاز ۷)؛ **کیفیت گوینده فارسی روی دستگاه فیزیکی سنجیده نشده** (شبیه‌ساز CI سرویس TTS ندارد — L-2).
- یادآور محلی (FR-14) خارج از محدوده MVP است (فعال‌سازی نیازمند تصمیم صریح کارفرما).
- آزمون instrumentation و ۱۶ اسکرین‌شات واقعی روی شبیه‌ساز KVM در CI انجام می‌شود (run #125)؛ آزمون لمسی/TalkBack روی دستگاه فیزیکی باقی است (L-6/L-8). فهرست کامل در `docs/product/STATUS.md`.

## مستندات تکمیلی

- [`docs/audit/AUDIT.md`](docs/audit/AUDIT.md) — گزارش ممیزی مستندات و ترمیم کد
- [`docs/audit/CODE_REVIEW_FINDINGS.md`](docs/audit/CODE_REVIEW_FINDINGS.md) — یافته‌های بازبینی کد با شناسه/شدت/وضعیت
- [`docs/adr/DECISIONS.md`](docs/adr/DECISIONS.md) — تصمیمات فنی (ADR)
- [`docs/product/STATUS.md`](docs/product/STATUS.md) — وضعیت قابلیت‌ها و کارهای باقی‌مانده
- [`docs/testing/TESTING.md`](docs/testing/TESTING.md) — فرمان‌ها، محیط، نتایج واقعی و تست‌های اجرا‌نشده
- [`docs/design/`](docs/design/) — بازطراحی P0: ممیزی، مفاهیم، هویت بصری، Design System و گالری تصاویر واقعی
- [`docs/security/SECURITY-REVIEW.md`](docs/security/SECURITY-REVIEW.md) — بازبینی امنیت و حریم خصوصی
- [`docs/curriculum/CURRICULUM_REVIEW.md`](docs/curriculum/CURRICULUM_REVIEW.md) — وضعیت محتوای آموزشی و تأیید انسانی
- [`docs/release/RELEASE-READINESS.md`](docs/release/RELEASE-READINESS.md) — معیارهای پذیرش و آمادگی انتشار
- [`docs/product/KNOWN_LIMITATIONS.md`](docs/product/KNOWN_LIMITATIONS.md) — محدودیت‌های تأییدشده
- [`docs/quality/TRACEABILITY.md`](docs/quality/TRACEABILITY.md) — ماتریس ردیابی FR-01..FR-15
- [`docs/reports/WORKLOG.md`](docs/reports/WORKLOG.md) — دفتر کار مرحله‌به‌مرحله
