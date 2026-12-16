# گزارش پذیرش نهایی (FINAL-ACCEPTANCE-REPORT) — به‌روزرسانی ۲۰۲۶-۱۲-۱۶

**حکم: تحویل نهایی انجام نشده است (NOT_ACCEPTED).** عبارت‌های «تحویل کامل»، «آماده انتشار» و «تأیید نهایی» تا برقراری همهٔ شروط پذیرش به کار نمی‌روند.

## مبنا (۲۰۲۶-۱۲-۱۶، ساعت تهران)
- `main` = `630c69992f6ff78a52d8ec235b7c74e0e8d4e559` پس از ادغام PR #30. Android CI run 49872233737 (build-and-test، instrumentation) و Quality Gates run 49872233302 (static-gates، release-build-and-audit) روی همین SHA موفق‌اند. core-domain: ۱۷۷ آزمون JVM، ۰ شکست.
- همهٔ شواهد دستگاهی **شبیه‌ساز** است (pixel_5، API 30). هیچ آزمونی روی گوشی واقعی انجام نشده است.

### ادغام‌های ۲۰۲۶-۱۲-۱۶
| PR | head | commit ادغام | موضوع |
|---|---|---|---|
| #19 | `ac7f1f8` | `abff3c7` | همگام‌سازی گزارش‌ها با b259837 |
| #21 | `67f4ce0` | `d8c7b12` | G33 تزریق خطای پایگاه داده، G38 چرخهٔ عمر ویدئو، G10 ترتیب خوانش Semantics |
| #22 | `c0cb01c` | `2171a71` | G11 مقایسهٔ پیکسلی Golden با Roborazzi (ADR-18) |
| #24 | `6259fec` | `b7a60a2` | ۵۹۱ (اکنون ۶۲۴) کلیپ صوتی همراه بسته با صدای دیلارا؛ TTS دستگاه اختیاری |
| #25 | `10a9a6e` | `1a59384` | فیلم‌های 480p همراه بسته |
| #26 | `ea74bc4` | `75aa2e5` | منوی اصلی جدید، بخش فیلم‌ها، پیشرفت من، انتخاب چرتکهٔ مجازی/فیزیکی |
| #29 | `40b0e62` | `10fa615` | G41 دروازهٔ lint و G40 قفل وابستگی‌ها |
| #28 | `d08ac61` | `7721fc5` | درس‌های L6 و L7 با فیلم، صدا و تمرین |
| #30 | `e6396f2` | `630c699` | هشت فیلم و ۲۱۹ کلیپ داخل اپ با تلفظ و اعراب تأییدشدهٔ مالک (a8e6615e، de0ce2dc، 11406df2) |

### سابقهٔ ۲۰۲۶-۱۲-۱۵
- `main` = `b25983744a0a0048eef72d330ef0a3423dc408c4` پس از ادغام ترتیبی PRهای #14 تا #18 (دستور مالک ۲۰۲۶-۱۲-۱۵).
- همهٔ شواهد دستگاهی **شبیه‌ساز** است (pixel_5، API 30). هیچ آزمونی روی گوشی واقعی انجام نشده است.

| PR | head ادغام‌شده | commit ادغام روی main | Android CI روی main | Quality Gates روی main |
|---|---|---|---|---|
| #14 راهنمای هانا، گزارش دوره‌ای، یادآور FR-14 + اصلاحات ممیزی | `cb4057f` | `ed16edd` | run 49513650604 موفق | run 49513650513 موفق |
| #15 بسته‌های تصمیم مالک D1–D9، نگاشت MASVS داخلی، SME، پایلوت، گوشی واقعی | `a3e5ad3` | `ed12382` | run 49516943532 موفق | run 49516943508 موفق |
| #16 کنتراست بالا (G57) | `78ad13d` | `f4720cc` | run 49520189458 موفق | run 49520189402 موفق |
| #17 استودیوی چرتکه (G55، ADR-17) | `e264e41` | `07711af` | run 49522631346 موفق (اجرای اول) | run 49522631305 موفق |
| #18 آموزش سه‌گامی CPA (G23) | `e919847` | `b259837` | run 49526164545 موفق | run 49526164437 موفق |

هر ادغام از نوع merge commit است، پس درخت فایل‌های main پس از هر ادغام با head همان PR یکسان است و `SHA256SUMS.txt` همان PR (۴۵۰ فایل، ۰ مشکل) معتبر ماند. Quality Gates (شامل `verify_sha256sums.py`) روی هر SHA جدید main دوباره اجرا و سبز شد. در این پنج اجرا آزمون ناپایدار P0R2 شکست نخورد.

آزمون‌های JVM روی `b259837` (run 49526164545): core-domain ۱۶۲ آزمون، ۰ شکست، ۰ رد، ۲٫۶ ثانیه؛ app ۸۹ آزمون، ۰ شکست. آزمون instrumentation شبیه‌ساز در همان run موفق است.

## وضعیت بخش‌ها
| بخش | وضعیت | شاهد / قدم بعدی |
|---|---|---|
| G54 یکپارچگی SHA256SUMS | VERIFIED | `tools/ci/verify_sha256sums.py` در Quality Gates هر push و PR |
| G22 نردبان راهنمای هانا | IMPLEMENTED_NOT_VERIFIED | `HanaHintLadderTest` (۱۶ آزمون JVM، ماتریس ۹ دسته × ۴ پله)، h01 شبیه‌ساز. بازبینی SME و پایلوت انجام نشده است |
| G27 گزارش هفتگی/ماهانه | IMPLEMENTED_NOT_VERIFIED | `PeriodReportBuilderTest` (۶ JVM)، `ParentReportInstrumentedTest` g27 روی Room واقعی (متن اشتراک فقط نام مستعار). Share Sheet روی گوشی واقعی آزموده نشده است |
| FR-14 / G20 یادآور | IMPLEMENTED_NOT_VERIFIED | `ReminderScheduleTest` (۹) و `ReminderShiftTest` (۱)، r01 و r03 شبیه‌ساز. reboot، Doze و دیالوگ مجوز Android 13+ فقط روی گوشی واقعی |
| G23 آموزش سه‌گامی لمس ← تصویر ← نماد | IMPLEMENTED_NOT_VERIFIED | ۱۲ مفهوم (۲ در هر درس L0–L5)، ۵ مدل تصویری؛ `CpaTest` و `CpaLessonInstrumentedTest` (هر ۶ درس، بدون نمایش جواب پیش از پاسخ کودک). تأیید SME ندارد |
| G55 استودیوی چرتکه | IMPLEMENTED_NOT_VERIFIED (چرخش مش سه‌بعدی واقعی: BLOCKED_BY_OWNER) | `AbacusStudioTest` و `AbacusStudioInstrumentedTest`. جزئیات پنج‌گانه در `GAP-MATRIX.csv` و ADR-17 |
| G57 کنتراست بالا | IMPLEMENTED_NOT_VERIFIED | `HighContrastThemeTest` (نسبت‌های WCAG) و `HighContrastInstrumentedTest` (۲ پالت × ۴ عرض × ۲ مقیاس فونت). خوانایی در نور زیاد/تاریکی روی گوشی واقعی باقی است |
| FR-10 Sync | Local-only (صادقانه در UI) | Backend وجود ندارد |
| G09/G11 گالری RTL و Golden | IMPLEMENTED_NOT_VERIFIED | ۸ رندر شبیه‌ساز و ۸ تصویر مرجع Golden (Roborazzi، تحمل صفر) در `app/src/test/golden/` با `REQUIRED`؛ بازبینی چشمی مالک باقی است |
| G10 ترتیب خواندن TalkBack | IMPLEMENTED_NOT_VERIFIED | `TalkBackSemanticsInstrumentedTest` (PR #21) روی شبیه‌ساز؛ TalkBack واقعی در G50 |
| فیلم‌ها و صدای داخل اپ | APPROVED_BY_OWNER (فهرست واژه‌ها و جمله‌ها) | هشت فیلم L0–L7 با ۲۳۹ واژهٔ اعراب‌دار و ۱۲۰ جملهٔ تأییدشده؛ ۱۲۰/۱۲۰ ورودی TTS یکسان با فهرست؛ `docs/content/NARRATION-PRONUNCIATION.md`. بازبینی SME ریاضی (G48) باقی است |
| منوی اصلی، فیلم‌ها، پیشرفت، انتخاب چرتکه | IMPLEMENTED_NOT_VERIFIED | `HomeMenuInstrumentedTest` (شبیه‌ساز) |
| درس‌های L6 و L7 | IMPLEMENTED_NOT_VERIFIED | محتوا PILOT_READY_PENDING_FINAL_SME_SIGN_OFF |
| G13 / Issue #3 | OWNER_DECISION_REQUIRED | گالری گزینه‌های A و B (`Issue3OptionsGalleryTest`)؛ رفتار اپ تغییر نکرده است |
| G37 Download Manager | OWNER_DECISION_REQUIRED | بدون مجوز INTERNET؛ پیاده‌سازی نمی‌شود |
| G17/G48 SME، G18 پایلوت | BLOCKED | `docs/education/SME-REVIEW-PACK.md` (شامل ۱۲ مفهوم CPA)، `CHILD-PILOT-PROTOCOL.md` |
| G21 MASVS مستقل | BLOCKED | `docs/security/MASVS-L1-MAPPING.md` فقط نگاشت داخلی است، نه ممیزی مستقل |
| Dependency Review | BLOCKED | به GitHub Advanced Security نیاز دارد. OSV و Gitleaks فعال‌اند ولی جایگزین Dependency Review نیستند |
| G01–G04، G50، G53 گوشی واقعی | BLOCKED | `REAL-DEVICE-VALIDATION.md` |
| G52 امضا و Release | BLOCKED | چهار Secret امضا تعریف نشده‌اند. هیچ APK/AAB امضاشده‌ای ساخته نشده است (`RELEASE-REPORT.md`) |

شمارش وضعیت‌های `baseline/GAP-MATRIX.csv` با `csv` پایتون (نه split روی کاما): ۵۷ ردیف؛ VERIFIED ۱۷، IMPLEMENTED_NOT_VERIFIED ۲۲، BLOCKED ۱۱، APPROVED_BY_OWNER ۵، OWNER_DECISION_REQUIRED ۲، NOT_STARTED ۰.

## موارد باقی‌مانده که فقط مالک می‌تواند باز کند
- چهار Secret امضا (G52) و نسخه/tag انتشار.
- آزمون روی گوشی واقعی (G01–G04، G50، G53).
- فایل `.glb` مدل سه‌بعدی چرتکه برای چرخش واقعی (D11).
- فهرست دکمه‌هایی که از نظر مالک کار نمی‌کنند (دستور b4826a3d بند ۸).
- بازبینی SME، پایلوت کودک، ممیزی مستقل MASVS، Dependency Review (GHAS).

## موارد تأییدشدهٔ مالک (APPROVED_BY_OWNER، بدون تغییر)
تصاویر و هویت بصری هانا، گویش و تلفظ و صدای فارسی، مدل سه‌بعدی هانا و مدل سه‌بعدی چرتکه (G24 فقط تأیید دارایی را ثبت می‌کند). هیچ‌کدام بازطراحی یا بازتولید نشد.

## انحراف ثبت‌شده
در نشست ۲۰۲۶-۱۲-۱۴ پیش از دستور «بدون subagent» از subagent استفاده شده بود. از آن پس همهٔ کارها مستقیم انجام می‌شود.
