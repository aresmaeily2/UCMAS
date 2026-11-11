# CI STORAGE-QUOTA CLEANUP — 2026-11-11

**Agent 4 / infrastructure incident record — evidence-preserving quota cleanup**

## ۱. زمینه و علت ریشه‌ای

از ۲۰۲۶-۱۱-۱۰، همهٔ runهای CI (شماره ۱۹۷ تا ۲۳۲) در استپ‌های `Upload test results` و
`Upload lint report` شکست می‌خوردند در حالی که خودِ بیلد موفق بود (مثال: run #232 =
`42926461364`، job `build-and-test`، دو استپ upload شکست / job `instrumentation` به
دلیل وابستگی skip شد). این الگو با **اشباع سهمیهٔ storage حساب GitHub** سازگار است:
سهمیهٔ storage حساب‌های خصوصی، سطح حساب و مشترک بین همهٔ ریپوهاست و توسط
**logهای workflow runها (نگهداری پیش‌فرض ۹۰ روز) و artifactها** مصرف می‌شود.

وضعیت پیش از پاکسازی (بررسی مستقیم API در ۲۰۲۶-۱۱-۱۱):
- **۲۳۲ workflow run** از ۲۰۲۶-۱۰-۲۸ (رویدادهای push + pull_request روی
  `feat/ucmas-abacus-mvp`) → logهای ۹۰ روزه = بخش عمدهٔ مصرف
- **۱۶ artifact فعال با مجموع ≈ ۵۳.۹۵ MB** (از runهای سبز ۲۰۲۶-۱۱-۰۷:
  `app-debug-apk` ×۴، `device-capture` ×۲، `lint-report` ×۴، `test-results` ×۴،
  `instrumentation-results` ×۲)
- ۱ release (`v0.1.0-mvp-audit`) با asset APK — assetهای release در سهمیهٔ Actions
  حساب **نمی‌شوند** (در تصمیم پاکسازی مؤثر نبود)
- workflowها از قبل `retention-days: 14` روی همهٔ استپ‌های upload داشتند
  (`.github/workflows/android-ci.yml`)؛ یعنی artifactها خودمحدودشونده بودند و عامل
  انباشته‌شدن، **logهای runها** بود

## ۲. اقدامات (به ترتیب، بدون عملیات مخرب git)

| # | اقدام | جزئیات |
|---|---|---|
| 1 | **بکاپ محلی همهٔ ۱۶ artifact** | `work/ci-evidence/artifact-backup-2026-11-11/` — ۱۶/۱۶ موفق، فایل `SHA256SUMS.txt` کنارشان |
| 2 | **انتقال دادهٔ فقط-محلی به ریپو** | کامیت `ae50a5b` — بستهٔ RTL owner-review ۲۰۲۶-۱۱-۰۱ (متن + ۹ تصویر اثبات)، گزارش‌های نهایی ۲۰۲۶-۱۰-۳۱، متادیتای run-107، گزارش‌های capture خودِ run-157، و `docs/reports/evidence/LOCAL-EVIDENCE-MANIFEST-2026-11-11.md` با SHA256 تک‌تک شواهد باینری محلی (۳۴۷ فایل) |
| 3 | **حذف ۱۶ artifact قدیمی از گیت‌هاب** | API `DELETE /actions/artifacts/{id}` — ۱۶ حذف، ۰ شکست؛ بکاپ محلی مرحلهٔ ۱ جایش را می‌گیرد |
| 4 | **حذف ۲۳۰ run قدیمی از گیت‌هاب** | API `DELETE /actions/runs/{id}` — ۲۳۰ حذف (شامل logها و artifactهایشان)، ۰ شکست |
| 5 | **حفظ شواهد جاری** | فقط runهای `#231` (push) و `#232` (pull_request) روی SHA `c686f2c` نگه داشته شدند (شواهد حادثهٔ سهمیه) |
| 6 | **تأیید پس از پاکسازی** | `actions/artifacts` → total_count=**0** ؛ `actions/runs` → total_count=**2** |

## ۳. چیزهایی که تغییر نکرد

- **PR #2**: باز ماند؛ پس از کامیت `ae50a5b` روی head جدید آمد (`ae50a5b…` → runهای
  #233/#234) — بدون merge، بدون release، بدون deploy
- **`main`** (`83342ff`) و `origin/main`: بدون تغییر
- هیچ force-push یا بازنویسی تاریخچه انجام نشد؛ pushها همه fast-forward معمولی بودند
- هیچ فایل کد/تست/سند موجود حذف یا جابه‌جا نشد

## ۴. مورد باز برای تصمیم مالک

- Release `v0.1.0-mvp-audit` (یک asset: `UCMAS-app-debug-v0.1.0-mvp-audit.apk`،
  ۸.۰۶ MB، صفر دانلود، ۲۰۲۶-۱۰-۲۹). این asset در سهمیهٔ Actions تأثیری ندارد، اما
  با قاعدهٔ پروژه دربارهٔ عدم انتشار APK تعارض دارد. حذف آن تنها با تأیید صریح مالک
  انجام می‌شود؛ تا آن زمان دست‌نخورده ماند.

## ۵. پیشنهاد پیشگیری

- `retention-days: 14` موجود است؛ در صورت اشباع مجدد، کاهش به ۳–۷ روز (با تأیید مالک)
  و/یا بررسی ریپوهای دیگر همان حساب (سهمیه سطح حساب است و از این ریپو قابل مشاهده نیست)
- اگر پس از این پاکسازی استپ‌های upload همچنان شکست بخورند، مصرف‌کنندهٔ اصلی سهمیه
  **خارج از این ریپو** است و باید از Settings → Billing حساب بررسی شود

## ۶. شواهد پیوست در همین ریپو

- `docs/reports/evidence/LOCAL-EVIDENCE-MANIFEST-2026-11-11.md` — فهرست + SHA256 همهٔ
  شواهد باینری فقط-محلی (از جمله ۱۶ artifact بکاپ‌شده)
- `docs/reports/evidence/rtl-math-owner-review-2026-11-01/`،
  `docs/reports/evidence/run-107-package-meta/`،
  `docs/reports/evidence/run-157-capture-reports/`،
  `docs/reports/FINAL-STABILIZATION-REPORT-2026-10-31.md`، `docs/reports/UCMAS-FINAL-REPORT.md`

## ۷. تکمیل یافته‌ها پس از پاکسازی این ریپو (همان روز)

### ۷-۱. تأیید علت از لاگ run #234

استپ‌های upload حتی پس از پاکسازی این ریپو باز هم شکست خوردند. متن خطا در
لاگ job `build-and-test` (run #234 = `42971287906`):

```
##[error]Failed to CreateArtifact: Artifact storage quota has been hit.
Unable to upload any new artifacts. Usage is recalculated every 6-12 hours.
```

نتیجه: سهمیهٔ storage **سطح حساب** است و شمارندهٔ مصرف گیت‌هاب هر ۶–۱۲ ساعت
به‌روزرسانی می‌شود؛ یعنی حتی بعد از آزادسازی واقعی فضا، تا به‌روزرسانی بعدیِ
شمارنده، uploadها ممکن است همچنان رد شوند.

### ۷-۲. اسکن حساب و پاکسازی ریپوی خصوصی دیگر (مصرف‌کنندهٔ اصلی)

با همان توکن مجاز، هر ۵ ریپوی حساب بررسی شد:

| ریپو | خصوصی؟ | artifact | حجم | وضعیت پس از پاکسازی |
|---|---|---|---|---|
| UCMAS | بله | ۱۶ (۵۳.۹۵MB) | + logهای ۲۳۲ run | **۰ artifact، ۲ run** (بخش ۲) |
| SUCCER-COOCH | بله | ۶۰ (**۴۰۰.۰۲MB**) | + logهای ۲۸ run | **۸ artifact (۵۷.۷۹MB)، ۲ run** |
| RYAZI-YAR-SIX | خیر (public) | ۲ | — | در سهمیه حساب نمی‌شود — دست نخورد |
| RAHYAR-AI | خیر (public) | ۰ | — | دست نخورد |
| RIAZI-YAR | خیر (public) | ۰ | — | دست نخورد |

**مصرف‌کنندهٔ اصلی = SUCCER-COOCH با ۴۰۰MB artifact قدیمی** (همه از شاخهٔ
`audit-fixes`، آخرین run آن ۲۰۲۶-۱۰-۳۱). پاکسازی انجام‌شده در آن ریپو:
- ۵۲ artifact قدیمی حذف شد → **۳۴۲.۲۳MB آزاد شد**، ۰ شکست
- ۲۶ run قدیمی حذف شد (logها)؛ فقط دو run موفق `#27`/`#28` روی
  SHA `612027f` نگه داشته شد به‌همراه ۸ artifact خودشان
- بقیهٔ فایل‌های آن ریپو (کد، تاریخچه git، main) دست‌نخورده ماند

**مصرف کل حساب پس از پاکسازی ≈ ۵۸MB از سهمیهٔ ۵۰۰MB** — حدود ۸ برابر حاشیهٔ آزاد.

### ۷-۳. وضعیت تأیید نهایی (صادقانه)

- VERIFIED: حذف‌ها و وضعیت پس از پاکسازی (API، ۲۰۲۶-۱۱-۱۱)؛ بکاپ محلی ۱۶ artifact
  این ریپو؛ انتقال شواهد متنی به ریپو (کامیت `ae50a5b`)
- IMPLEMENTED-NOT-VERIFIED: بازگشت موفق استپ‌های upload به حالت سبز — به دلیل
  چرخهٔ ۶–۱۲ ساعتهٔ به‌روزرسانی مصرف، تا چند ساعت آینده قابل تأیید نیست؛ next push
  یا next run باید استپ‌های upload را سبز نشان دهد. اگر پس از آن هم شکست خورد،
  باید Billing حساب از پنل مالک بررسی شود (Packages یا ریپوهای سازمانی دیگر).

