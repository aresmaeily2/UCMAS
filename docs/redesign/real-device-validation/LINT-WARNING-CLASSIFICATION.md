# LINT-WARNING-CLASSIFICATION — طبقه‌بندی هشدارهای Lint (مأموریت §2.6)

**مأخذ اولیه:** `docs/redesign/evidence/lint-results-debug.txt` (تولید `:app:lintDebug` در کامیت `0c52d08`). **خطا: 0، هشدار: 28.**

## 1. طبقه‌بندی کامل ۲۸ هشدار کامیت `0c52d08`

| # | Rule | تعداد | موقعیت | طبقه‌بندی | سرنوشت |
|---|---|---:|---|---|---|
| 1 | `GradleDependency` | 12 | `app/build.gradle.kts` (خطوط 76–108) | اطلاعاتی — پیشنهاد نسخهٔ جدیدتر وابستگی‌ها | خارج از محدودهٔ بصری؛ نگهداری منظم |
| 2 | `UnusedResources` — قدیمی | 7 | `strings.xml` خطوط 155–175 (physical_listen_again، physical_voice_unavailable، physical_correct_value_prompt، physical_summary_top_error، physical_exit_confirm/yes/no) | Minor — بازماندهٔ تمرین فیزیکی P0-R2 | سه مورد physical_exit_* در گیت §8 دوباره زنده شدند (دیالوگ تأیید خروج U4)؛ بقیه بدون مرجع — حذف در کار پاکسازی |
| 3 | `UnusedResources` — جدید | 5 | `strings.xml` خطوط 199–204 (state_loading_generic، state_empty_generic، state_empty_hint، state_error_generic، common_got_it) | Minor/Major-attached — رشته‌های اجزای حالتِ وصل‌نشده | state_empty_hint با wiring UcmasEmptyState زنده شد؛ بقیه = رشته‌های کتابخانهٔ StateComponents |
| 4 | `UnusedAttribute` | 1 | `AndroidManifest.xml:11` — localeConfig | عمدی/بی‌ضرر — فقط API 33+ اعمال می‌شود | بدون اقدام |
| 5 | Modifier-order (Compose) | 2 | `InteractiveAbacusComposable.kt:111`، `Mascot.kt:43` | Minor (سبک) — توابع private | صف پاکسازی سبک |
| 6 | `MonochromeLauncherIcon` | 1 | `mipmap-anydpi-v26/ic_launcher.xml` | Minor — مرتبط با هویت بصری | **در گیت §8 رفع شد** — لایهٔ `<monochrome>` اضافه شد |

**جمع: 28 = 12 + 12 (7+5) + 1 + 2 + 1 — 0 Error.**

## 2. تصحیح صادقانهٔ ادعای کامیت `647d8ee`
پیام کامیت `647d8ee` نوشته بود «resolves 5 UnusedResources» — نادرست است: آن کامیت فقط `state_empty_hint` را به مرجع رساند (UcmasEmptyState) و سه رشتهٔ physical_exit_* را برای U4 زنده کرد؛ یعنی انتظار واقعی: حذف ~4 مورد از 28 و ماندن ~24 هشدار. بازخواندن QA این را از شواهد مستقل کشف کرد (reviews/QA-VERIFICATION.md) — اعداد دقیق lint پس از گیت در §3.

## 3. Lint پس از گیت §8 (کامیت نهایی این مرحله)

**مأخذ:** `app/build/reports/lint-results-debug.txt` از build سبز نهایی (دستور دقیق در FINAL-ACCEPTANCE-REPORT §4). **خطا: 0، هشدار: 23.**

| Rule | تعداد | تغییر نسبت به 28 | شرح |
|---|---:|---|---|
| `GradleDependency` | 12 | بدون تغییر | اطلاعاتی |
| `UnusedResources` | 8 | **−4** | حذف شدند: ۳ مورد physical_exit_* (زنده‌شدن با U4) + state_empty_hint (wiring UcmasEmptyState)؛ باقی ۸ = ۴ physical قدیمی (155–170) + ۴ رشتهٔ کتابخانهٔ StateComponents (state_loading/empty/error_generic، common_got_it) که به‌عنوان API سیستم طراحی با تعهد wiring مستند شده‌اند |
| `UnusedAttribute` | 1 | بدون تغییر | localeConfig — عمدی |
| `ModifierParameter` | 2 | بدون تغییر | سبک — توابع private |
| `MonochromeLauncherIcon` | 0 | **−1** | لایهٔ monochrome اضافه شد |
| **جمع** | **23** | **−5** | **0 Error** |

پیش‌بینی §2 (≈24) تأیید شد: 28 − 5 = 23.
