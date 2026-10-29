# گزارش ممیزی اولیه مستندات و ترمیم کد

تاریخ ممیزی: 2026-10-28 | اجرا پیش از هر کامیت طبق مرحله ۱ دستور کارفرما

## ۱. مدارک دریافتی و وضعیت خواندن

| سند | وضعیت | نتیجه مطالعه |
|---|---|---|
| `01-PRD-Abacus-Learning-App.docx` | سالم و کامل خوانده شد | ۱۵ نیازمندی (FR-01..FR-15)، محدوده MVP، اصول UX کودک، طرح پایلوت |
| `02-TSD-Abacus-Learning-App.docx` | سالم و کامل خوانده شد | معماری لایه‌ای، مدل داده اولیه، قرارداد محتوا، قرارداد چرتکه، راهبرد sync |
| `03-Learning-Specification-Abacus-App.docx` | سالم و کامل خوانده شد | نقشه مهارت L0..L7، ساختار درس، طبقه‌بندی خطا، قواعد موتور تطبیقی |
| `04-Development-Backlog-Abacus-App.xlsx` | سالم و کامل خوانده شد | ۲۷ تسک (DISC-01..REL-01) با وابستگی و اولویت |
| `UCMAS.txt` (و ۴ کپی یکسان «Pasted Content») | **متن دارای خرابی ساختاری** | سند پیاده‌سازی قبلی حاوی ~۱۰ قطعه کد Kotlin/Gradle/JSON |

نکته: چهار فایل «Pasted Content» با md5 یکسان، همان سند `UCMAS.txt` با تفاوت line-ending (CRLF/LF) هستند؛ مبنای کار فقط `UCMAS.txt` قرار گرفت.

نکته صداقت: بخش ابتدایی `UCMAS.txt` ادعا می‌کند «این نشست به شل/کامپایلر متصل نیست». این ادعا در محیط فعلی **نادرست** است (شل و Gradle در دسترس بودند)؛ از محتوای فنی سند استفاده شد و بخش ادعایی نادیده گرفته شد.

## ۲. خرابی‌های شناسایی‌شده در کد سند و نحوه ترمیم

کد داخل سند عیناً کپی نشد؛ بر اساس «قصد فنی» بازسازی و کامپایل شد. فهرست دقیق الگوهای خرابی:

| # | الگوی خرابی | مثال | ترمیم |
|---|---|---|---|
| 1 | حذف `_` از شناسه‌ها | `DEFAULTRODCOUNT`, `MIGRATION12`, `L3FIVECOMPLEMENTS` | بازگرداندن underscore: `DEFAULT_ROD_COUNT`, `MIGRATION_1_2`, `L3_FIVE_COMPLEMENTS` |
| 2 | حذف `*/` از کامنت‌ها | ` /` انتهای بلوک | بازسازی `*/` و `/**` |
| 3 | حذف عملگر `*` | `total += rod.digitValue  multiplier` | `total += rod.digitValue * multiplier` (و `multiplier *= 10L`، `24 * 60 * 60 * 1000L` و…) |
| 4 | حذف ستاره SQL | `SELECT  FROM childprofiles` | `SELECT * FROM child_profiles` |
| 5 | import ناقص | `import ir.abacus.kids.domain.model.` | `import …model.*` (سپس صریح‌سازی کامل imports) |
| 6 | `Long.MAXVALUE` | — | `Long.MAX_VALUE` |
| 7 | نام تابع تست با فاصله بدون بک‌تیک | `fun roundTrip conversion…()` | بک‌تیک: `` fun `roundTrip conversion…`() `` |
| 8 | نام فایل/شناسه بدون underscore | `mvpcurriculumv1.json`, `lessonl0v1` | `mvp_curriculum_v1.json`, `lesson_l0_v1` |
| 9 | مقایسه `Long?` با `Long` | `nextReviewDueAtEpochMs <= nowEpochMs` | `(… ?: Long.MAX_VALUE) <= nowEpochMs` |

## ۳. تناقض‌های مستندات و تصمیم فنی

| تناقض | اسناد | تصمیم (ثبت در DECISIONS.md) |
|---|---|---|
| ADR-02 می‌گوید «Kotlin 2.0 + Hilt + DataStore» ولی Gradle سند با `composeOptions kotlinCompilerExtensionVersion` (الگوی 1.9) نوشته شده و Hilt/DataStore در وابستگی‌ها نیست | UCMAS.txt بخش ۳.۱ و ۲ | **ADR-07/08:** نسخه‌بندی یکدست Kotlin 1.9.24 + AGP 8.4.2 + Compose BOM 2024.06.00 + compiler 1.5.14؛ DI دستی؛ بدون DataStore (تنظیمات روی Entity پروفایل). نیازمندی حذف نشد — حالت ساده‌تر همان نیازها را پوشش داد. |
| درخت پروژه سند «L0 تا L5» را وعده می‌دهد ولی JSON فقط درس L0 و L3 دارد | UCMAS.txt بخش ۳ و ۸ | درس‌های L1، L2، L4، L5 با کلید پاسخ قابل راستی‌آزمایی اضافه شد؛ L6/L7 صریحاً خارج از محتوای MVP ثبت شد. |
| «LearningRepository/SyncManager/RtlTheme/LessonScreen/LessonViewModel» در درخت پروژه هستند ولی کد آن‌ها در سند وجود ندارد | UCMAS.txt بخش ۳ | به‌طور کامل و واقعی پیاده‌سازی شد (بدون placeholder). |
| جدول‌های Room سند با نام‌های بدون underscore (`childprofiles`) ولی migration SQL روی همان نام‌ها | UCMAS.txt بخش ۶ | نام‌ها به snake_case استاندارد (`child_profiles`) یکدست شد؛ migration متناسب اصلاح و schema v2 خروجی گرفته شد. |

## ۴. ایرادهای فنی سند که در پیاده‌سازی رفع شدند

1. **مقایسه nullable:** در `AdaptiveEngine` مقایسه `nextReviewDueAtEpochMs <= nowEpochMs` کامپایل نمی‌شد (بند ۹ جدول بالا).
2. **آزمون تشخیصی بدون اتصال به شروع:** سند آزمون تشخیصی را تعریف کرده بود ولی هیچ منطقی برای «تعیین نقطه شروع» نداشت؛ در `LessonViewModel` پیاده شد (۳ پاس درست → شروع از L3، وگرنه L0 با سیاست محافظه‌کارانه).
3. **Policy کامل نبودن درس‌ها:** تمرین‌های بدون `requiresComplement` درست، و ریسک کلید پاسخ غلط — با `CurriculumValidatorTest` کل کلیدها هنگام build راستی‌آزمایی می‌شود.
4. **حلقه بی‌پایان احتمالی `explainOperationSteps`:** نگهبان `rodIndex < rodCount` حفظ و رفتار قرض/انتقال با تست مرزی (۱۱−۴، ۴۰−۱۵، ۵۲−۳۸) تثبیت شد.

## ۵. وضعیت تأیید و محدودیت‌های صادقانه

- **متخصص آموزشی (CUR-01):** امضای نهایی وجود ندارد؛ `authorApproval.status = PILOT_READY_PENDING_FINAL_SME_SIGN_OFF` عیناً حفظ شد.
- **آستانه‌های تسلط (PILOT-01):** مقادیر `AdaptiveConfig` فرضیه اولیه است و پس از پایلوت کالیبره می‌شود.
- **سرور و کلید خارجی:** وجود ندارد؛ sync فقط به‌صورت Outbox محلی کار می‌کند (ADR-12) و هیچ ادعای همگام‌سازی واقعی ثبت نشده.
- **تست مهاجرت ۱→۲ روی دستگاه:** نیازمند Instrumentation است؛ مهاجرت پیاده‌سازی شده و schema v2 در مخزن ثبت است، ولی اجرای واقعی migration-test به اجرای شبیه‌ساز موکول شد (در STATUS ثبت است).
  - **به‌روزرسانی 2026-10-29:** این محدودیت بخشی رفع شد — آزمون واقعی `AppDatabaseMigrationTest` (Robolectric، بازسازی DDL نسخه ۱ + بازکردن با `MIGRATION_1_2` واقعی و اعتبارسنجی سخت‌گیرانه اسکیما) در CI سبز است. نسخه MigrationTestHelper روی instrumentation همچنان نیازمند شبیه‌ساز است.
- **داده ناکافی و بی‌پایان بودن پایلوت:** گزارش والد در کمتر از ۵ تمرین عمداً شاخص ساختگی نشان نمی‌دهد و کمبود را اعلام می‌کند (تست‌شده).
