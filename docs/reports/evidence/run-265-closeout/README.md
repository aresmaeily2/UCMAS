# بستهٔ شواهد نهایی CI — Run #265/#266 روی SHA `2fef487` (Closeout UCMAS-P1)

> جمع‌آوری: ۲۰۲۶-۱۱-۱۲ · منبع: دانلود مستقیم آرشیو لاگ GitHub Actions (API `actions/runs/{id}/logs`)
> و منطبق‌سازی بایت‌به‌بایت با شواهد محلی جلسهٔ قبل (SHA256 یکسان — بخش ۳).

## ۱) این بسته چیست

شواهد خام (لاگ اصلی CI) برای **آخرین وضعیت اجرای instrumentation روی شبیه‌ساز** در کامیت نهایی
`2fef487309b84cf6a2d029b9bd81f3d8517df7a0` — شاخهٔ `feat/ucmas-abacus-mvp`، PR #2 (باز).

| فایل | Run | Job | محتوا |
|---|---|---|---|
| `run-265-attempt1-instrumentation.log` | #265 (push) attempt 1 — **failure** | instrumentation | `Tests run: 18, Failures: 1` → شکست flaky با تک‌مورد `t05_parentGateRejectsWrongPin` |
| `run-265-attempt2-instrumentation.log` | #265 attempt 2 — **success** | instrumentation | **`OK (18 tests)`** + همهٔ گاردهای شواهد سبز + ۲ خطای آپلود quota |
| `run-266-build-and-test.log` | #266 (pull_request، همان SHA) | build-and-test | ۴ گام build موفق + ۳ خطای آپلود quota |
| `run-263-instrumentation.log` | #263 (push، `e143dae` — فقط CI) | instrumentation | شواهد flaky بودن خانوادهٔ a01/a02/d01/e01 (P0R2): ۴ شکست متنی، سپس سبز در #265-att2 با کد اپ یکسان |

گزیده‌های متمرکز (فقط خطوط خروجی واقعی با timestamp):
`excerpt-attempt2-18of18-and-gates.txt` · `excerpt-attempt1-t05-failure.txt` · `excerpt-run266-build-and-quota.txt` · `excerpt-run263-p0r2-flaky.txt`

## ۲) لینک‌های رسمی

- Run #265: https://github.com/aresmaeily2/UCMAS/actions/runs/43074327342 (attempt 2 — نتیجهٔ نمایشی success)
- Run #266: https://github.com/aresmaeily2/UCMAS/actions/runs/43074337623
- Run #263: https://github.com/aresmaeily2/UCMAS/actions/runs/43074221626
- PR #2: https://github.com/aresmaeily2/UCMAS/pull/2

نکتهٔ صداقت: Run #265 ابتدا در attempt 1 قرمز شد (۱ شکست flaky) و پس از **re-run بدون هیچ تغییر کد**
در attempt 2 سبز شد. هر دو لاگ عمداً نگه داشته شده‌اند — موفقیتِ نهایی به‌خودی‌خود attempt 1 را پنهان نمی‌کند.

## ۳) صحت‌سنجی صحت فایل‌ها

- `run-265-attempt2-instrumentation.log` با دانلود تازهٔ ۲۰۲۶-۱۱-۱۲ از API گیت‌هاب **بایت‌به‌بایت یکسان** است
  (SHA256: `9b8bff8df53b65e96ba14db1f1c7eddbf162e4abee5e81140db7b78b4899ecc0`).
- لاگ‌ها پیش از کامیت با الگوهای توکن (`ghp_`، `gho_`، `github_pat_`، `x-access-token:`، `Bearer …`) اسکن و پاک تأیید شدند.

## ۴) هش SHA256 فایل‌های این بسته

فایل `SHA256SUMS.local.txt` هش همهٔ فایل‌های این پوشه را ثبت می‌کند (تولید ۲۰۲۶-۱۱-۱۲).
بازتولید: `sha256sum *.log *.txt > SHA256SUMS.local.txt` — خودِ این فایل در مانیفست ریشهٔ `SHA256SUMS.txt` هم پوشیده می‌شود.

## ۵) چرا آرتیفکت آپلود نشده — شاهد متنی صریح

در هر دو attempt از #265 (۲ خطا) و در #266 (۳ خطا)، دقیقاً این پیام ثبت شده (گزینهٔ quota با شاهد صریح، نه گمان):

```
##[error]Failed to CreateArtifact: Artifact storage quota has been hit. Unable to upload any new artifacts. Usage is recalculated every 6-12 hours.
```

اثر `continue-on-error: true` روی ۵ گام آپلود: شکست آپلود جاب را قرمز نکرده و نتیجهٔ تست/گیت‌های عملکردی سبز مانده است.
نتیجهٔ صادقانه: **آزمون ۱۸/۱۸ سبز (لاگ) ≠ ذخیرهٔ موفق آرتیفکت (ناموفق — صفر artifact جدید از این runs)**.
جزئیات کامل: `docs/testing/FINAL-CI-EVIDENCE.md`.
