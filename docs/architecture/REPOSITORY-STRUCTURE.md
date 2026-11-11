# ساختار مخزن (REPOSITORY-STRUCTURE)

مأموریت: P1-BLOCK-01 · PART 7 · Agent 1 (معماری) + Agent 3 (اجرا) · تاریخ: ۲۰۲۶-۱۱-۱۰
به‌روزرسانی ۲۰۲۶-۱۱-۱۱: انتقال لایهٔ حاکمیت به `governance/` مستقل (الگوی پروژهٔ مرجع ریاضی‌یار) — نقشهٔ جابه‌جایی: [`docs/quality/REPOSITORY-FILE-MOVE-MAP.md`](../quality/REPOSITORY-FILE-MOVE-MAP.md) · حسابرسی: [`docs/quality/REPOSITORY-RESTRUCTURE-AUDIT.md`](../quality/REPOSITORY-RESTRUCTURE-AUDIT.md)

## درخت ریشه (وضعیت نهایی بلوک)

```text
UCMAS/
├── .github/
│   ├── workflows/android-ci.yml        # CI کامل (JVM+unit+lint+build + instrumentation شبیه‌ساز)
│   ├── ISSUE_TEMPLATE/                 # گزارش باگ + محتوا/آموزش
│   └── PULL_REQUEST_TEMPLATE.md
├── app/                                # ماژول اندروید — دست‌نخورده در بازسازی
│   ├── src/                            # main (kotlin+res+assets/curriculum) ، androidTest ، test
│   └── schemas/                        # تاریخچه Room — قاعده ۱۴ (حفظ کامل)
├── core-domain/                        # هسته Pure Kotlin + همه آزمون‌های JVM
├── assets/
│   ├── illustrations/concepts/         # ۳ تصویر مفهومی ماسکات «مهره»
│   ├── reference/                      # مجوزهای OFL فونت‌های باندل‌شده (Lalezar، Vazirmatn)
│   └── screenshots/                    # after/ (۱۶) + before/ (۳۰) + gallery/ (۱۳ زیرپوشه) + README کاتالوگ
├── governance/                         # حاکمیت مستقل (الگوی ریاضی‌یار)
│   ├── DECISIONS/DECISIONS.md          # ADR-01.. به بعد
│   ├── AUDIT/                          # AUDIT.md · AGENT4-QA-REVIEW.md · AGENT5-EDUCATION-REVIEW.md · CODE_REVIEW_FINDINGS.md
│   ├── STATUS/                         # STATUS.md · KNOWN_LIMITATIONS.md · RELEASE-READINESS.md
│   ├── AGENT_ROLES.md                  # نقش پنج ایجنت مستقل
│   ├── QUALITY_GATES.md                # دروازه‌های کیفیت و خطوط قرمز الزام‌آور
│   └── README.md                       # راهنمای ناوبری حاکمیت
├── docs/
│   ├── architecture/                   # این سند — ساختار، اصول و مرزهای معماری
│   ├── curriculum/                     # CURRICULUM_REVIEW.md
│   ├── design/                         # ۵ سند طراحی (متن)
│   ├── education/                      # ماتریس درس‌ها + تنوع تمرین + طراحی ژنراتور
│   ├── product/                        # BACKLOG-45.md (برنامهٔ کاربردی محصول)
│   ├── quality/                        # P0R2-ACCEPTANCE ، P0R2-FIX7-RUN157 ، TRACEABILITY ، P1-BLOCK-01-* ، REPOSITORY-*
│   ├── reports/                        # WORKLOG.md + evidence/ (شواهد متعهدشده با گیت آزمون)
│   ├── security/                       # SECURITY-REVIEW.md
│   └── testing/                        # TESTING.md
├── SHA256SUMS.txt                      # مانیفست هش واقعی همهٔ فایل‌های ردیابی‌شده (به‌جز خودش)
├── CHANGELOG.md · CONTRIBUTING.md · README.md · SECURITY.md
├── .env.example · .gitignore
└── build.gradle.kts · settings.gradle.kts · gradle.properties · gradle/ · gradlew · gradlew.bat
```

## اصول سازمان‌دهی

1. **معنا، نه نام**: هر سند در دسته‌ای است که «نوع دانش» آن را تعیین می‌کند (تصمیم ≠ ممیزی ≠ وضعیت ≠ آزمون ≠ پذیرش).
2. **حاکمیت جدا از فنی**: تصمیم‌ها (`governance/DECISIONS/`)، ممیزی‌های مستقل (`governance/AUDIT/`) و وضعیت واقعی (`governance/STATUS/`) از مستندات فنی `docs/` جدا شده‌اند تا «چرایی»، «بازبینی» و «وضعیت» هرگز در میان اسناد فنی گم نشوند.
3. **کد و مستند از هم جدا اما هم‌خانه‌اند**: شواهد ماشینی (`docs/reports/evidence/`) با گیت آزمون هم‌نسخه‌بودن به ژنراتور قفل‌اند — مسیرشان بخشی از قرارداد آزمون است و در سند پذیرش ثبت شده.
4. **دارایی باینری در `assets/`**: تصاویر شواهد UI، هنر مفهومی و مجوز فونت از متن مستند جدا شدند تا `docs/` قابل جست‌وجوی متنی بماند.
5. **قراردادهای دست‌نخورده**: `app/src/main/assets/curriculum/` (بارگذاری runtime)، `app/schemas/` (تاریخچه Room)، ساختار ماژول‌ها و Gradle — هیچ‌کدام برای شباهت ظاهری جابه‌جا نمی‌شوند.
6. **هیچ پوشه خالی بدون هدف**: پوشه‌هایی که محتوای واقعی ندارند **ساخته نمی‌شوند**؛ معیار ساختشان جدول «پوشه‌های آینده» است.
7. **کامیت‌های کوچک قابل‌ردیابی**: هر بازآرایی در کامیت مستقل با `git mv` (حفظ rename) و به‌روزرسانی کامل ارجاع‌ها — و پس از آن بیلد/تست/CI مجدد.

## پوشه‌های آینده (معیار ساخت)

| پوشه | زمان ساخت | شرط |
|---|---|---|
| `docs/research/` | نخستین سند کتاب‌شناسی مستقل | ارجاع‌های علمی فعلاً داخل ماتریس آموزشی‌اند |
| `docs/accessibility/` | نخستین ممیزی دسترس‌پذیری مستقل | فعلاً پوشش داخل ممیزی لمس و STATUS |
| `docs/performance/` | نخستین گزارش کارایی مستقل | فعلاً گزارش کارایی لمس در evidence دستگاه است |
| `brand/` | نخستین دارایی برند واقعی (لوگو/آیکون) | فعلاً هویت برند = سند + کد تم |
| `scripts/` | نخستین اسکریپت نگهداریِ قابل‌توزیع | اجراگرهای فعلی محیط‌وارِه‌اند |
| `LICENSE` | پس از تصمیم مالک درباره مجوز | قاعده ۲۴ مأموریت — مجوزی اختراع نمی‌شود |

## ناوبری سریع (۳۰ ثانیه برای توسعه‌دهنده جدید)

«این اپ چیست؟» → [README](../../README.md) · «کجا شروع کنم؟» → [CONTRIBUTING](../../CONTRIBUTING.md) · «وضعیت واقعی چه می‌گوید؟» → [governance/STATUS](../../governance/STATUS/STATUS.md) · «چرا این‌طور ساخته شد؟» → [governance/DECISIONS](../../governance/DECISIONS/DECISIONS.md) · «ممیزی‌ها کجاست؟» → [governance/AUDIT](../../governance/AUDIT/AUDIT.md) · «شواهد کجاست؟» → [reports/evidence](../reports/evidence/)
