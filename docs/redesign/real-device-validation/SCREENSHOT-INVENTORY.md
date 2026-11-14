# SCREENSHOT-INVENTORY — فهرست پوشش شواهد بصری (مأموریت §4)

**حکم کلی:** هیچ اسکرین‌شات/ویدئوی واقعی از اجرای APK در این مرحله قابل ثبت نبود (اجرای روی دستگاه = `BLOCKED` — دلایل و ۸ تلاش مستند در `DEVICE-EXECUTION-REPORT.md`). این سند پوشش حداقلیِ مأموریت را نگاشت می‌کند تا پس از اجرای «بستهٔ اجرایی مالک» فیلد‌ها به‌صورت دقیق پر شوند. **هیچ ماکت تصویری به‌عنوان اسکرین‌شات ارائه نشده است.**

## 1. نگاشت پوشش مأموریت → صفحات واقعی اپ

| # | مورد مأموریت | صفحه/مسیر واقعی در کد | وضعیت شواهد بصری |
|---|---|---|---|
| 1 | Every real application screen | ۱۲ مقصد ناوبری — `docs/redesign/SCREEN-INVENTORY.md` | BLOCKED (runtime) |
| 2 | Every navigation destination | NavGraph (MainActivity) | BLOCKED |
| 3 | Home and dashboard | `HomeScreen.kt` | BLOCKED |
| 4 | Lesson selection | `LessonListScreen.kt` | BLOCKED |
| 5 | Lesson experience | `LessonScreen.kt` (چیدمان پین‌شده) | BLOCKED |
| 6 | Interactive abacus | `InteractiveAbacusComposable.kt` | BLOCKED |
| 7 | Exercise & answer submission | فاز Exercising + نوار اقدام | BLOCKED |
| 8 | Correct-answer feedback | جشن + ماسکات CELEBRATE | BLOCKED |
| 9 | Incorrect-answer feedback | بنر خطا + تلاش دوباره | BLOCKED |
| 10 | Adaptive learning feedback | پنل AdaptiveReasonCode (P0.2: فقط پس از خطا) | BLOCKED |
| 11 | Progress & achievements | Progress + Badge (Home/ProgressScreen) | BLOCKED |
| 12 | Settings | `SettingsScreen.kt` (۶ تم) | BLOCKED |
| 13 | Parent-facing screens | ParentGate → ParentDashboard (حذف پروفایل = UcmasDialog) | BLOCKED |
| 14 | Empty / loading / error / success states | UcmasEmptyState (Home)، LessonLoading، بنر خطا، جشن | BLOCKED |
| 15 | RTL/فارسی ۱۰۰٪ | strings.xml فارسی پیش‌فرض + locales_config | BLOCKED (رندر) — ایستا: 100% رشته‌های UI فارسی (QA-VERIFICATION) |

## 2. جایگزین‌های ایستای موجود (بدون ادعای «اسکرین‌شات»)
- تست‌های JVM (۱۶۶/۱۶۶) که قراردادهای semantics و رفتار صفحات را در Robolectric اجرا و اثبات می‌کنند (نه رندر).
- ممیزی کنتراست 90/90 (همهٔ ۶ تم × ۱۵ جفت) — `evidence/contrast-audit-final.json`.
- سه بازبینی مستقل روی کد/مستندات — `reviews/`.

## 3. چک‌لیست تکمیل پس از اجرای مالک
برای هر ردیف: `adb exec-out screencap -p` در حالت‌های خالی/بارگذاری/خطا/موفقیت + ویدئو برای تعاملات مهم (چرتکه، بازخورد، تغییر تم) + Before/After در برابر پایلاین‌شات‌های 2026-10-31 (در بستهٔ قبلی مالک). فایل‌ها باید با نام `shot_<screen>_<state>.png` در همین پوشه ثبت و در SHA256SUMS.txt آورده شوند.
