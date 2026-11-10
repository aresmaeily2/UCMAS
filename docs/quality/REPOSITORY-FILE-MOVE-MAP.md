# نقشه جابجایی فایل‌های مخزن (REPOSITORY-FILE-MOVE-MAP)

مأموریت: P1-BLOCK-01 · PART 7 · تصویب: Agent 1 (معماری/پذیرش) · اجرا: Agent 3
پایه: وضعیت واقعی ریشه در کامیت `8f3892b` (۱۸۹ فایل trackشده؛ ریشه: `.github/ .gitignore README.md app/ build.gradle.kts core-domain/ docs/ gradle.properties gradle/ gradlew gradlew.bat settings.gradle.kts .env.example`)
هدف: ساختار اطلاعات هدف مأموریت (سازگار با نمای مخزن RahyAr) — **جابجایی بر اساس معنا، نه نام**؛ هیچ فایلی حذف نمی‌شود؛ تاریخچه با `git mv` حفظ می‌شود.

## ۰) طبقه‌بندی همه مسیرهای ریشه (قاعده ۱ مأموریت)

| مسیر فعلی | طبقه | تصمیم |
|---|---|---|
| `.github/` (workflows/android-ci.yml) | CI | می‌ماند؛ + ISSUE_TEMPLATE/ و PULL_REQUEST_TEMPLATE.md اضافه می‌شود |
| `app/` (src، schemas، build.gradle.kts) | ماژول اندروید | **دست‌نخورده** (قاعده ۲/۳/۱۴ — Room schemas حفظ) |
| `core-domain/` | ماژول JVM | **دست‌نخورده** (تست‌ها در همین ماژول می‌مانند — قاعده ۵) |
| `build.gradle.kts`, `settings.gradle.kts`, `gradle/`, `gradlew*`, `gradle.properties` | Gradle | **دست‌نخورده** (قاعده ۶) |
| `.gitignore` | Git | می‌ماند (قاعده ۲۶ — پوشش فعلی کافی ارزیابی شد) |
| `.env.example` | الگو env | می‌ماند — فقط placeholderهای امن دارد (قاعده ۲۵ ✓) |
| `README.md` | مستند ریشه | بازنویسی کامل (قاعده ۲۰) |
| `docs/` (۱۴ فایل تخت + design/ + evidence/ + quality/ + education/) | مستندات | بازسازماندهی طبق نقشه §۱ |
| LICENSE | — | **ساخته نمی‌شود** (قاعده ۲۴: تا مجوز مصوب مالک مشخص نشده، مجوزی اختراع نمی‌شود) |
| `brand/` | — | **ساخته نمی‌شود** (قاعده ۱۲: هیچ فایل brand واقعی — لوگو/آیکون — در مخزن نیست؛ هویت برند فعلاً سند + کد تم است) |
| `tools/`, `scripts/` | — | ساخته نمی‌شوند (هیچ اسکریپت نگهداریِ قابل‌انتقال در مخزن نیست؛ اجراگرهای JVM محلی به محیط sandbox وابسته‌اند و توزیع‌شدنی نیستند — تصمیم مستند در REPOSITORY-STRUCTURE.md) |

## ۱) نقشه جابجایی docs (قدیمی → جدید → دلیل → راستی‌آزمایی)

| مسیر قدیمی | مسیر جدید | دلیل (معنا) | راستی‌آزمایی |
|---|---|---|---|
| `docs/AUDIT.md` | `docs/audit/AUDIT.md` | ممیزی‌های مستقل | grep بدون لینک کهنه + فهرست نهایی |
| `docs/CODE_REVIEW_FINDINGS.md` | `docs/audit/CODE_REVIEW_FINDINGS.md` | یافته‌های بازبینی = audit | همان |
| `docs/SECURITY-REVIEW.md` | `docs/security/SECURITY-REVIEW.md` | امنیت | همان |
| `docs/TESTING.md` | `docs/testing/TESTING.md` | نتایج/راهنمای آزمون | همان |
| `docs/STATUS.md` | `docs/product/STATUS.md` | وضعیت محصول | همان |
| `docs/BACKLOG-45.md` | `docs/product/BACKLOG-45.md` | برنامه محصول | همان |
| `docs/KNOWN_LIMITATIONS.md` | `docs/product/KNOWN_LIMITATIONS.md` | محدودیت‌های محصول | همان |
| `docs/CURRICULUM_REVIEW.md` | `docs/curriculum/CURRICULUM_REVIEW.md` | بازبینی برنامه درسی | همان |
| `docs/P0R2-ACCEPTANCE.md` | `docs/quality/P0R2-ACCEPTANCE.md` | دروازه پذیرش | همان |
| `docs/P0R2-FIX7-RUN157.md` | `docs/quality/P0R2-FIX7-RUN157.md` | شواهد دروازه کیفیت | همان |
| `docs/TRACEABILITY.md` | `docs/quality/TRACEABILITY.md` | ردیابی نیازمندی‌ها | همان |
| `docs/RELEASE-READINESS.md` | `docs/release/RELEASE-READINESS.md` | آمادگی انتشار | همان |
| `docs/DECISIONS.md` | `docs/adr/DECISIONS.md` | سجل تصمیمات معماری (ADR-01..) | همان |
| `docs/WORKLOG.md` | `docs/reports/WORKLOG.md` | گزارش زمانی کار | همان |
| `docs/evidence/adaptive-report.md` | `docs/reports/evidence/adaptive-report.md` | شواهد ماشینی = گزارش | **آزمون JVM**: AdaptiveScenarioEvidenceTest مسیر جدید |
| `docs/evidence/exercise-bank-report.md` | `docs/reports/evidence/exercise-bank-report.md` | همان | ExerciseBankEvidenceTest مسیر جدید |
| `docs/evidence/exercise-bank-table.csv` | `docs/reports/evidence/exercise-bank-table.csv` | همان | همان آزمون |
| `docs/evidence/physical-guided-l0-sequence.md` | `docs/reports/evidence/physical-guided-l0-sequence.md` | همان | PhysicalGuidedSequenceGuardTest مسیر جدید |
| `docs/evidence/exercise-bank-audit-2026-11-07.md` | `docs/reports/evidence/exercise-bank-audit-2026-11-07.md` | شواهد تاریخی (بدون گیت) | grep لینک‌ها |
| `docs/design/after/*.png` (۱۶) | `assets/screenshots/after/` | منابع تصویری طراحی ≠ متن مستند | لینک‌های docs/design به‌روز + inventory قبل/بعد |
| `docs/design/before/*.png` (۴۵) | `assets/screenshots/before/` | همان | همان |
| `docs/design/gallery/README.md` | `assets/screenshots/README.md` | نمای گالری همراه تصاویر است | لینک‌ها |
| (جدید) `docs/architecture/REPOSITORY-STRUCTURE.md` | — | سند ساختار پس از بازسازی | — |
| (جدید) `docs/quality/REPOSITORY-RESTRUCTURE-AUDIT.md` | — | حسابرسی پیش/پس | — |
| (جدید) ریشه: `CHANGELOG.md`, `CONTRIBUTING.md`, `SECURITY.md` | — | قواعد ۲۱–۲۳ | — |
| (جدید) `.github/PULL_REQUEST_TEMPLATE.md`, `.github/ISSUE_TEMPLATE/` | — | چارچوب مشارکت | — |

**ساخته نشده (با دلیل)**: `docs/research/` (هیچ سند کتاب‌شناسی مستقلی هنوز نیست — ارجاع‌های علمی داخل ماتریس آموزشی است)، `docs/accessibility/`، `docs/performance/`، `brand/`، `scripts/`، `tools/`، `LICENSE` (قاعده ۱۲/۲۴).

## ۲) قواعد حفظ‌شده هنگام اجرا

1. همه جابجایی‌ها با `git mv` (تاریخچه فایل حفظ — بدون حذف/تکرار).
2. مسیرهای **کارکردی** به‌روز می‌شوند: ۳ آزمون JVM شواهد + همه لینک‌های نسبی مارک‌داون + ارجاع‌های KDoc/متنی.
3. لینک‌های سرگردان پیشین (به `docs/SECURITY.md`، `docs/TECH-DEBT.md`، `docs/RELEASE_CHECKLIST.md` ناموجود) اصلاح می‌شوند: SECURITY.md در ریشه ساخته می‌شود؛ دو مورد دیگر به مقصد معنایی درست هدایت یا حذف ارجاع صادقانه می‌شوند.
4. مسیرهای حیاتی **دست‌نخورده**: `app/src/main/assets/curriculum/` (مسیر بارگذاری runtime — قاعده ۱۵)، `app/schemas/` (تاریخچه Room — قاعده ۱۴)، `gradle*`، `.github/workflows/` (فقط آپدیت‌های قبلی خود بلوک).
5. کیس‌سنسitivity: همه مسیرهای جدید lowercase هستند (رفتار Linux CI امن — قاعده ۱۸).
6. کامیت‌های کوچک تفکیک‌شده (قاعده PART 11): ① docs reorganization + مسیرهای آزمون ② assets/screenshots ③ README/CONTRIBUTING/SECURITY/CHANGELOG/templates ④ سندهای ساختار/حسابرسی.
7. پس از هر کامیت: `git ls-files` inventory (تعداد باید ثابت بماند جز فایل‌های جدید)، اجرای JVM suite محلی، و در پایان CI کامل روی SHA نهایی.
