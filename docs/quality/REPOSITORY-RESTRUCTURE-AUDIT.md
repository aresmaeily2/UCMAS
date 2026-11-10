# حسابرسی بازسازی مخزن (REPOSITORY-RESTRUCTURE-AUDIT)

مأموریت: P1-BLOCK-01 · PART 7 · Agent 4 (QA) · تاریخ: ۲۰۲۶-۱۱-۱۰
پایه: کامیت‌های `b7a8f00` (اسناد)، `e326915` (assets)، `d90a97c` (README/مشارکت) · نقشه: [`REPOSITORY-FILE-MOVE-MAP.md`](REPOSITORY-FILE-MOVE-MAP.md)

## ۱) مقایسه فهرست فایل‌های trackشده (قبل/بعد — قاعده پذیرش PART 7)

| سنجه | قبل از بازسازی (کامیت `8f3892b`) | بعد از بازسازی (کامیت `d90a97c`) | نتیجه |
|---|---|---|---|
| تعداد فایل trackشده | ۱۹۷ | ۲۰۴ | +۷ = فایل‌های جدید (MOVE-MAP + STRUCTURE + RESTRUCTURE-AUDIT + ۳ سند ریشه + ۳ قالب) — **صفر حذف** |
| فایل‌های جابجاشده | — | ۳۰ (گروه ①) + ۶۷ (گروه ②) | همگی `git mv` با rename آشکار (rename 100%/بالاتر در git) |
| فایل تکراری برای «شکل تمیزتر» | — | هیچ (قاعده ۱۳ ✓) | |

روش: `git ls-files` شمارش دستی + `git status --porcelain` خالی پس از هر گروه + `git diff --stat HEAD~n..HEAD` صرفاً rename/لینک‌آپدیت.

## ۲) راستی‌آزمایی مرجع‌ها و مسیرها

- ارجاع‌های متنی به‌روزشده: **۷۳ مورد در ۱۷ فایل** (README، KDoc کد، build.gradle.ktsها، اسناد متقابل) — اسکریپت ممیزی `apply_move_refs.py` با گیت «بدون ارجاع کهنه» (تنها استثنای مجاز: سند MOVE-MAP که مسیرهای قدیمی را به‌عنوان سابقه مستند می‌کند).
- مسیرهای **کارکردی** آزمون‌ها: ۳ آزمون شواهد JVM (`ExerciseBankEvidenceTest`، `PhysicalGuidedSequenceGuardTest`، `AdaptiveScenarioEvidenceTest`) به `docs/reports/evidence/` بازنشانگری شدند و **۱۱۲/۱۱۲ JVM محلی پس از جابجایی سبز** (اجرای واقعی ۲۰۲۶-۱۱-۱۰).
- مسیرهای حیاتی دست‌نخورده: `app/src/main/assets/curriculum/mvp_curriculum_v1.json` (بارگذاری runtime — `CurriculumValidatorTest` و `workingDir=rootDir` Gradle)، `app/schemas/`، `.github/workflows/` (فقط آپدیت‌های تصویب‌شده خود بلوک).
- کیس‌سنسitivity: همه مسیرهای جدید lowercase (قاعده ۱۸ — رفتار Linux CI امن).
- لینک‌های سرگردان پیشین: `docs/SECURITY.md` → `SECURITY.md` ریشه (ساخته شد)؛ `docs/TECH-DEBT.md` و `docs/RELEASE_CHECKLIST.md` در واقع «متن backlog» بودند نه لینک — دست‌نخورده (صادقانه به‌عنوان فایل‌های آینده backlog می‌مانند).

## ۳) Gradle / Room / منابع / CI / اسکریپت‌ها

| بند پذیرش | نتیجه |
|---|---|
| «Verify all Gradle modules» | `settings.gradle.kts` دست‌نخورده (:app، :core-domain)؛ کامپایل JVM کامل پس از هر گروه سبز |
| «Verify all Room schema files» | `app/schemas/ir.abacus.kids.data.local.AppDatabase/` بدون تغییر |
| «Verify curriculum loading» | فایل curriculum و مسیرش بدون تغییر؛ `CurriculumValidatorTest` سبز در مجموعه ۱۱۲تایی |
| «Verify Android resources» | `app/src/main/res/` (شامل فونت‌ها) بدون تغییر |
| «Verify CI workflow paths» | workflow به هیچ مسیر مستندات جابجاشده وابسته نیست (فقط build/test/artifact) — تفاوت diff آن فقط آپدیت‌های تصویب‌شده بلوک |
| «Verify documentation links» | §۲ بالا — گیت بدون-ارجاع-کهنه |
| «Verify scripts» | مخزن اسکریپت توزیع‌شدنی نداشت؛ چیزی جابجا/شکسته نشد |
| «Run build and tests» | JVM ۱۱۲/۱۱۲ محلی ×۲ (پس از گروه ① و ②)؛ CI کامل روی SHA نهایی بلوک اجرا می‌شود (PART 8) |
| «Inspect final diff» | تفاضل هر کامیت صرفاً rename + آپدیت متنی؛ هیچ باینری تولیدی/موقت اضافه نشد |

## ۴) چه چیزی عمداً انجام نشد (با دلیل)

- `LICENSE`: تا مجوز مصوب مالک مشخص نشود ساخته نمی‌شود (قاعده ۲۴).
- `brand/`، `docs/research/`، `docs/accessibility/`، `docs/performance/`، `scripts/`، `tools/`: بدون محتوای واقعی ساخته نشدند (قاعده ۱۲) — معیار ساخت در `REPOSITORY-STRUCTURE.md`.
- فونت‌های باندل‌شده از `app/src/main/res/font/` جابجا نشدند (منبع اندروید است، نه دارایی مستند).
- خروجی‌های build/cache/لاگ به هیچ پوشه سورس منتقل نشدند (قاعده ۱۱؛ `.gitignore` پوشش کافی).

## ۵) جمع‌بندی سه‌حالته

| موضوع | وضعیت |
|---|---|
| دسته‌بندی اسناد + بازنشانگری مسیرهای آزمون (گروه ①) | `implemented` — JVM ۱۱۲/۱۱۲ محلی سبز |
| دارایی‌های طراحی در `assets/` (گروه ②) | `implemented` — ۶۲ فایل rename 100% |
| README/CONTRIBUTING/SECURITY/CHANGELOG/قالب‌ها (گروه ③) | `implemented` |
| CI سبز روی SHA نهایی پس از بازسازی | `pending CI run` (PART 8 — تا ثبت نتیجه، VERIFIED نمی‌شود) |
| اسکرین‌شات صفحه ریشه GitHub (شواهد PART 12) | `pending` — پس از push نهایی از UI مخزن گرفته می‌شود |
