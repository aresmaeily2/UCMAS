# نقش‌های ایجنت‌ها (AGENT_ROLES)

مدل اجرای پروژه: پنج ایجنت مستقل با مسئولیت روشن. هیچ ایجنتی کار خودش را تأیید نمی‌کند
(تفکیک سازنده/بازبین — همان قاعده‌ای که در [`QUALITY_GATES.md`](QUALITY_GATES.md) الزامی شده است).

| ایجنت | نقش | مسئولیت | خروجی مستندشده |
|---|---|---|---|
| Agent 1 | Product, Architecture & Learning Director | تدوین معیارهای پذیرش، تطبیق نهایی هر بلوک با معیارها، ثبت تصمیم و برچسب سه‌حالتهٔ نهایی | [`docs/quality/P1-BLOCK-01-ACCEPTANCE.md`](../docs/quality/P1-BLOCK-01-ACCEPTANCE.md) و سجل [`DECISIONS/DECISIONS.md`](DECISIONS/DECISIONS.md) |
| Agent 2 | UX & Design Reviewer | بازبینی مستقل تجربهٔ کاربری، ظاهر و خوانایی ساختار مستندات | یافته‌ها در گزارش هر بلوک + سندهای [`docs/design/`](../docs/design/) |
| Agent 3 | Code Health & Abacus/Exercise-Bank Reviewer | سلامت کد، درستی چرتکه (موتور ۱:۴) و بانک تمرین (تنوع، دشواری، قطعیت) | یافته‌ها در گزارش هر بلوک + [`docs/reports/evidence/exercise-bank-audit-2026-11-07.md`](../docs/reports/evidence/exercise-bank-audit-2026-11-07.md) |
| Agent 4 | Independent Technical QA (CI/Security/Reproducibility) | بازبینی مستقل فنی: CI، امنیت، بازتولیدپذیری بیلد و شواهد | [`AUDIT/AGENT4-QA-REVIEW.md`](AUDIT/AGENT4-QA-REVIEW.md) |
| Agent 5 | Independent Educational Reviewer | بازبینی مستقل صحت آموزشی و محتوای تمرین‌ها | [`AUDIT/AGENT5-EDUCATION-REVIEW.md`](AUDIT/AGENT5-EDUCATION-REVIEW.md) |

## قواعد همکاری

1. **استقلال**: خروجی هر ایجنت فقط بر پایهٔ شواهد موجود در مخزن (کد، لاگ CI، آرتیفکت، اسناد) است — نه بر پایهٔ ادعای ایجنت دیگر.
2. **عدم خودتأییدی**: ایجنتی که کد/سندی را تولید می‌کند، تأیید نهایی همان خروجی را صادر نمی‌کند؛ تأیید با ایجنت بازبین یا Agent 1 است.
3. **ثبت مکتوب**: هر بازبینی به یک فایل در `governance/AUDIT/` یا بخش گزارش بلوک در `docs/quality/` ختم می‌شود — بازبینی شفاهی اعتبار ندارد.
4. **برچسب سه‌حالته**: هر قابلیت در گزارش‌ها فقط یکی از `implemented` / `partial` / `designed-NOT VERIFIED` می‌گیرد؛ «تأییدشده» فقط پس از احراز دروازه‌های [`QUALITY_GATES.md`](QUALITY_GATES.md).
5. **خطوط قرمز مالک بر همهٔ ایجنت‌ها الزامی است** — فهرست کامل در [`QUALITY_GATES.md`](QUALITY_GATES.md) §خطوط قرمز.

آخرین به‌روزرسانی: ۲۰۲۶-۱۱-۱۱ (انتقال به `governance/` — بازآرایی الگوی ریاضی‌یار؛ محتوا بر پایهٔ سندهای موجود پروژه).
