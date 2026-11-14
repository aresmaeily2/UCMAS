# DEFECT-REGISTER — دفتر ثبت نقص‌ها (دروازهٔ §8)

**منابع:** سه بازبینی مستقل §6 (`reviews/`) + تحلیل §2. عدد شدت: critical/major/minor.

## 1. رفع‌شده در این مرحله (کامیت فعلی)
| ID | شدت | توضیح | رفع | مدرک |
|---|---|---|---|---|
| D1 | **critical** | پایپلاین شواهد کنتراست می‌شکست (Color.White رزولوه نمی‌شد) و JSON قدیمی ۱۶ ردیف MISSING_TOKEN داشت ولی «90/90 PASS» ادعا می‌شد — نقص یکپارچگی شواهد | اسکریپت بازنویسی شد (resolve symbolic + اهداف درست WCAG: 4.5 بدنه/3.0 بزرگ‌ومؤلفه‌ای)؛ JSON جدید: **90 اندازه‌گیری‌شده / 90 PASS / 0 گمشده** | `scripts/contrast_audit.py`، `evidence/contrast-audit-final.json` |
| D2/U-a11y | major | `textFaint` (پانویس نسخه در Home) در ۵ تم زیر 4.5:1 بود | سایه‌های منطبق محاسبه و اعمال شد (WonderGarden 68736A، DreamySky 6F7688، MagicalUniverse 898EB8، CreativeStudio 83736E، PremiumNature 69756F) | ThemeSpec.kt + audit 90/90 |
| D-sec | major | رنگ `secondary` در ۳ تم روشن هم برای White-on-sec و هم برای non-text (1.4.11) زیر 3:1 بود | D07C34 / 1EA49C / 859656 (فقط کاهش L، حفظ hue) | audit 90/90 |
| U1 | major | دکمهٔ «پایان جلسه» ~۳۴dp (زیر 48dp) | heightIn(48dp) + padding/آیکون بازطراحی | LessonScreen.kt |
| U2 | major | پنل AdaptiveReasonCode («نوع خطا») پس از پاسخ درست هم نمایش داده می‌شد | گیت `state.feedback?.isCorrect != true` | LessonScreen.kt |
| U4 | major | خروج از درس بدون تأیید (دکمه و Back) | دیالوگ تأیید با UcmasDialog + BackHandler؛ رشته‌های موجود physical_exit_* دوباره زنده شدند | LessonScreen.kt |
| §2.5-wiring | major-attached | ۶ جزء جدید سیستم طراحی استفاده‌نشده بودند (Empty/Loading/Error/Dialog/BottomSheet/Tooltip) | UcmasEmptyState در Home، UcmasDialog در حذف والد + خروج درس؛ ۳ جزء باقی‌مانده به‌عنوان کتابخانه با تعهد wiring مستند شد | HomeScreen، ParentDashboardScreen، LessonScreen |
| Lint-6 | minor | MonochromeLauncherIcon | لایهٔ `<monochrome>` به adaptive-icon اضافه شد | mipmap-anydpi-v26/ic_launcher.xml |

## 2. باز — با دلیل (رفع در runtime/تصمیم مالک؛ thresholds کاهش نیافته‌اند)
| ID | شدت | توضیح | چرا اینجا بسته نمی‌شود |
|---|---|---|---|
| U3 | major | جانمایی دودویی تشخیص سطح (L0/L3) در موتور انطباقی | تصمیم آموزشی (پداگوژی) — نیازمند تأیید مالک + ارزیابی runtime؛ تغییر کورکورانه خلاف §1 مأموریت است |
| U5 | major | ExerciseBank سیم‌کشی نشده (تکرار ثابت ۵ تمرین) | ویژگی‌محور؛ تست‌های موجود رفتار فعلی را قرارداد کرده‌اند — پس از اعتبارسنجی دستگاه |
| D5/D6/D7,D8–D13 | minor | جوهر ماسکات در تم کنتراست‌بالا، مصرف‌نداشتن UcmasMotion.adaptive، ساعت انیمیشن محیطی زیر reduce-motion، پراکندگی Lalezar و… | فهرست کامل + پیشنهاد در reviews/VISUAL-REVIEW.md؛ صف پاکسازی بعدی |
| U6,U7,… minorها | minor | کی‌پد ۴۶dp، شماره‌گذاری «۳)»، برچسب بازگشت نقشه و… | reviews/UX-REVIEW.md — صف بعد از اعتبارسنجی runtime |

## 3. قاعدهٔ گیت
critical/major ایستا: همگی رفع شدند (§1). majorهای باز (U3/U5) صرفاً پداگوژی/ویژگی‌اند و تغییرشان بدون شواهد runtime ممنوع است (§1 مأموریت) — در FINAL-ACCEPTANCE-REPORT با حکم صادقانه بازتاب یافته‌اند.
