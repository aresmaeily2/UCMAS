# ساختار مخزن (REPOSITORY-STRUCTURE)

مأموریت: P1-BLOCK-01 · PART 7 · Agent 1 (معماری) + Agent 3 (اجرا) · تاریخ: ۲۰۲۶-۱۱-۱۰
پایه: کامیت‌های بازسازی `b7a8f00`، `e326915`، `d90a97c` · نقشه کامل جابجایی: [`docs/quality/REPOSITORY-FILE-MOVE-MAP.md`](../quality/REPOSITORY-FILE-MOVE-MAP.md) · حسابرسی: [`docs/quality/REPOSITORY-RESTRUCTURE-AUDIT.md`](../quality/REPOSITORY-RESTRUCTURE-AUDIT.md)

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
├── docs/
│   ├── adr/DECISIONS.md                # ADR-01.. به بعد
│   ├── architecture/                   # این سند (+ ADR مرز تولید/انتخاب در ادامه)
│   ├── audit/                          # AUDIT.md ، CODE_REVIEW_FINDINGS.md
│   ├── curriculum/                     # CURRICULUM_REVIEW.md
│   ├── design/                         # ۵ سند طراحی (متن)
│   ├── education/                      # ماتریس درس‌ها + تنوع تمرین + طراحی ژنراتور
│   ├── product/                        # STATUS.md ، BACKLOG-45.md ، KNOWN_LIMITATIONS.md
│   ├── quality/                        # P0R2-ACCEPTANCE ، P0R2-FIX7-RUN157 ، TRACEABILITY ، P1-BLOCK-01-* ، REPOSITORY-*
│   ├── release/                        # RELEASE-READINESS.md
│   ├── reports/                        # WORKLOG.md + evidence/ (شواهد متعهدشده با گیت آزمون)
│   ├── security/                       # SECURITY-REVIEW.md
│   └── testing/                        # TESTING.md
├── CHANGELOG.md · CONTRIBUTING.md · README.md · SECURITY.md
├── .env.example · .gitignore
└── build.gradle.kts · settings.gradle.kts · gradle.properties · gradle/ · gradlew · gradlew.bat
```

## اصول سازمان‌دهی

1. **معنا، نه نام**: هر سند در دسته‌ای است که «نوع دانش» آن را تعیین می‌کند (پذیرش ≠ آزمون ≠ ممیزی ≠ انتشار).
2. **کد و مستند از هم جدا اما هم‌خانه‌اند**: شواهد ماشینی (`docs/reports/evidence/`) با گیت آزمون هم‌نسخه‌بودن به ژنراتور قفل‌اند — مسیرشان بخشی از قرارداد آزمون است و در سند پذیرش ثبت شده.
3. **دارایی باینری در `assets/`**: تصاویر شواهد UI، هنر مفهومی و مجوز فونت از متن مستند جدا شدند تا `docs/` قابل جست‌وجوی متنی بماند.
4. **قراردادهای دست‌نخورده**: `app/src/main/assets/curriculum/` (بارگذاری runtime)، `app/schemas/` (تاریخچه Room)، ساختار ماژول‌ها و Gradle — هیچ‌کدام در بازسازی حرکت نکردند.
5. **هیچ پوشه خالی بدون هدف**: پوشه‌هایی که محتوای واقعی ندارند (`brand/`، `docs/research/`، `docs/accessibility/`، `docs/performance/`، `scripts/`، `tools/`) **ساخته نشدند**؛ معیار ساختشان در «پوشه‌های آینده» آمده است.
6. **کامیت‌های کوچک قابل‌ردیابی**: ۳ کامیت بازسازی — ① دسته‌بندی اسناد + بازنشانگری مسیرهای آزمون ② دارایی‌های طراحی ③ README/مشارکت/امنیت/تغییرات. تاریخچه فایل‌ها با `git mv` حفظ شد (rename 100% در git).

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

«این اپ چیست؟» → [README](../../README.md) · «کجا شروع کنم؟» → [CONTRIBUTING](../../CONTRIBUTING.md) · «وضعیت واقعی چه می‌گوید؟» → [product/STATUS](../product/STATUS.md) · «چرا این‌طور ساخته شد؟» → [adr/DECISIONS](../adr/DECISIONS.md) · «شواهد کجاست؟» → [reports/evidence](../reports/evidence/)
