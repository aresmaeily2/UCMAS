# SCREEN-INVENTORY — فهرست صفحات واقعی UCMAS و پوشش بازطراحی

مأخذ: کد واقعی شاخهٔ `feat/p0-visual-transformation`. هیچ صفحهٔ mock/ساختگی وجود ندارد؛ هر صفحه به دادهٔ واقعی Room وصل است (ADR-11).

| # | صفحه | فایل | ناوبری ورودی | حالت‌های پشتیبانی‌شده | پوشش بازطراحی این مأموریت |
|---|---|---|---|---|---|
| 1 | Splash برندشده | `MainActivity.kt::BrandedSplash` | خودکار (لود پروفایل) | Loading (هالهٔ نبض)؛ **جدید:** گیت مقیاس انیمیتور سیستم | ✅ گیت reduce-motion |
| 2 | Onboarding | `OnboardingScreen.kt` | خودکار (بدون پروفایل) | disabled دکمه تا انتخاب؛ `selected` semantics کارت‌ها | ✅ (قراردادها حفظ) |
| 3 | Home / داشبورد | `HomeScreen.kt` | از همهٔ صفحه‌ها | Empty آمار (`home_no_data_yet`)، Loading داده، Success | ✅ هدر آیکونی ۴۸dp؛ عدد قهرمان fontScale؛ توکن‌ها |
| 4 | درس مجازی | `LessonScreen.kt` | Home «شروع تمرین» / Journey ایستگاه | Loading (`LessonLoading`)، compact، بازخورد درست/غلط، گام‌های راهنما، خطا (`ErrorBanner`)، خلاصهٔ جلسه، جشن | ✅ پنل «نوع یادگیری این پاسخ» (نوع خطا) |
| 5 | تمرین فیزیکی — Setup | `PhysicalPracticeScreens.kt` | Home | disabled تا انتخاب شیوه/مهارت؛ انتخاب کارت‌ها | ✅ (توکن‌ها در کتابخانهٔ مشترک) |
| 6 | تمرین فیزیکی — Active | همان فایل | Setup | سؤال بزرگ، توقف/ادامه (لایه)، تشخیص خطا، تصویرسازی (غیرتعاملی‌سازی درست)، شنیداری، زنجیره، زمان‌سنج | ✅ بازخورد لمسی مهره‌ها در میز کار |
| 7 | تمرین فیزیکی — Summary | همان فایل | Active | آمار واقعی + نکتهٔ خطای پرتکرار | ✅ (توکن‌ها) |
| 8 | مسیر ماجراجویی | `AdventurePathScreen.kt` | Home | CURRENT/LEARNING/MASTERED/REVIEW_DUE/LOCKED با رنگ‌های معنایی تم | ✅ (توکن‌ها) |
| 9 | دروازهٔ والد | `ParentGateScreen.kt` | Home | خطای چالش/طول پین/عدم‌تطابق/قفل‌شدگی — هرکدام پیام اختصاصی | ✅ (فضای بزرگسال — بدون ماسکات، صحیح) |
| 10 | داشبورد والد | `ParentDashboardScreen.kt` | ParentGate | حذف پروفایل با تأیید | ✅ (توکن‌ها؛ `UcmasDialog` برای استفاده‌های آینده) |
| 11 | تنظیمات | `SettingsScreen.kt` | Home | Saving/Saved/Failed با پیام واقعی؛ **جدید:** `selected` semantics کارت فونت و تم | ✅ |
| 12 | گذار صفحه‌ها | `MainActivity.kt::ScreenCrossfade` (**جدید**) | همه | `reduceMotion` + مقیاس انیمیتور سیستم → snap | ✅ B-01 رفع شد |

**پوشش بازطراحی: ۱۲/۱۲ صفحهٔ Inventory** (صفحه‌ای خارج از این فهرست در کد وجود ندارد — تأیید با `git grep '@Composable'`).

**Screenshotهای قبل/بعد: BLOCKED** — sandbox فاقد `/dev/kvm` و دستگاه فیزیکی است؛ شبیه‌ساز قابل اجرا نیست و هیچ تصویری ساختگی تولید نشده است. جایگزین صادقانه: تطبیق صفحه‌به‌صفحهٔ کد (جدول بالا + پیوندهای diff در BEFORE-AFTER-COMPARISON).
