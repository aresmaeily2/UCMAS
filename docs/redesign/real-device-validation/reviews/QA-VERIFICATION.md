# QA-VERIFICATION — راستی‌آزمایی مستقل زنجیرهٔ شواهد (بازبین C)

**تاریخ بازبینی:** ۲۰۲۶-۱۱-۱۴ | **مخزن:** `/home/z/my-project/ucmas-repo` (شاخهٔ `feat/p0-visual-transformation`)
**روش کلی:** هر ادعا با اجرای مستقیم دستور/اسکریپت محک زده شد (git، sha256sum، پارس XML با پایتون، بازحساب WCAG از سورس Kotlin، مطالعهٔ لاگ‌ها). چیزی که اجرا نشد، «UNVERIFIABLE» ثبت شده است، نه PASS.

---

## ۱) وضعیت main روی origin

| مورد | روش راستی‌آزمایی | نتیجهٔ واقعی | حکم |
|---|---|---|---|
| main = `83342ffa` و دست‌نخورده | `git ls-remote origin refs/heads/main` | `83342ffa2eaa79d33ab3033fb1a6f83014793f5f` | **MATCH** |

## ۲) شاخهٔ کاری، HEAD، والد و diff

| مورد | روش راستی‌آزمایی | نتیجهٔ واقعی | حکم |
|---|---|---|---|
| شاخهٔ کاری = origin/feat/p0-visual-transformation | `git status -sb` + `git ls-remote` | شاخه ردیابی origin را دارد و `origin/feat/p0-visual-transformation = 647d8eec…` = HEAD محلی | **MATCH** |
| HEAD = `647d8ee` | `git rev-parse HEAD` | `647d8eec5edd3dad1b3bd2cbd716413243b30427` | **MATCH** |
| والد = `0c52d08` | `git rev-parse HEAD~1` | `0c52d08e053b58e4011b7abfa049c335dbaf820b` | **MATCH** |
| diff `0baa666..0c52d08` = ۲۵۰۹ insertions در ۳۲ فایل | `git diff --numstat` و شمارش مستقل با awk | `32 files changed, 2509 insertions(+), 69 deletions(-)`؛ awk: `files: 32, insertions: 2509` | **MATCH** |
| کل محتوای مستندات real-device-validation کامیت شده | `git status` + `find` | پوشهٔ `docs/redesign/real-device-validation/` **untracked** است (فقط ۲ لاگ در آن هست؛ `LINT-WARNING-CLASSIFICATION.md` وجود ندارد) | **MISMATCH** (جزئیات در بند ۷) |

## ۳) APK ادعایی و اثبات بازسازی

| مورد | روش راستی‌آزمایی | نتیجهٔ واقعی | حکم |
|---|---|---|---|
| SHA256 فایل = هش داخل نام (`c16ea7a0…`) | `sha256sum` | `c16ea7a06807c121f3fc0305dafca4595fef24c2ec65577704c59c93fb1a4fcc` — دقیقاً برابر نام فایل | **MATCH** |
| build تازه در `ucmas-repo/app/build/outputs/apk/debug/` | `ls` / `find` | پوشه وجود ندارد؛ هیچ APK تازه‌ای در repo نیست (تنها APK دیگر: `/home/z/my-project/work/apk/app-debug.apk` مورخ Oct-29 با SHA متفاوت `3bdf96ad…` — قدیمی، مربوط به این مأموریت نیست) | **UNVERIFIABLE** |
| اثبات بازسازی پس از بازیافت (SHA بازساخته = c16ea7a0) | مطالعهٔ `work/p02_build_final.log` | تنها تلاش ثبت‌شدهٔ بازسازی در ۰۴:۴۰ روز ۱۴ نوامبر **BUILD FAILED** (حل نشدن پلاگین KSP از مخازن/mirror؛ `P02_BUILD_EXIT=1`) و `cp` فایل APK هم شکست خورده است. هیچ لاگ یا آرتیفایتی از یک build موفق ۱۴ نوامبر وجود ندارد (mtime دقتیق ۰۴:۳۳ِ APK زمانِ کپی آن به evidence-pre است) | **MISMATCH** (اثبات بازسازی محقق نشده؛ خود APK سالم است) |

**توضیح MISMATCH:** پیام کامیت 647d8ee می‌گوید «SHA بازسازی باید برابر c16ea7a0 شود تا بازسازی اثبات شود». شرط است؛ اما تنها تلاش ثبت‌شده شکست خورده و اثبات هرگز ثبت نشد. فایل موجود در evidence-pre محتمل‌ترین تفسیر «APK اصلیِ پیش از بازیافت» است، نه بازساخته.

## ۴) نتایج تست JVM (166/166؟)

| مورد | روش راستی‌آزمایی | نتیجهٔ واقعی | حکم |
|---|---|---|---|
| ۱۶۶/۱۶۶ بدون failure/error | پارس مستقل ۲۶ فایل XML با پایتون (`scripts/qa_test_aggregate.py`) | `test-results`: ۱۱ فایل، ۵۴ تست / `test-results-core`: ۱۵ فایل، ۱۱۲ تست → جمع: **166 tests, 0 failures, 0 errors, 0 skipped** | **MATCH** |
| ملاکِ آخر = نتایج تازه در repo/build | `find app/build` | `app/build` وجود ندارد؛ نتایج evidence-pre جدیدترین است | — (ملاک همان evidence-pre شد) |
| تازگی شواهد نسبت به 647d8ee | مهر زمانی داخل XMLها | اجرای تست‌ها `2026-11-13T03:57–04:07` است، یعنی **قبل از** کامیت 647d8ee (۲۰۲۶-۱۱-۱۴ ۰۴:۳۴). تست‌ها پس از 647d8ee دوباره اجرا نشده‌اند (build تازه شکست خورد) | **MISMATCH جزئی** (شواهد متعلق به درخت 0c52d08 است؛ فایل‌های تغییر یافتهٔ 647d8ee فقط UI هستند اما پوشش صریح تست ندارند) |

نکتهٔ فرعی: `final-build-verdict.txt` تاریخ تست‌ها را «2026-11-12» نوشته در حالی که XMLها 2026-11-13 هستند (ناهماهنگی کوچک مستندسازی).

## ۵) کنتراست WCAG — بازحساب مستقل از ThemeSpec.kt

روش: استخراج hex مستقیم از `ThemeSpec.kt` با regex پایتون + فرمول WCAG 2.x (خطی‌سازی sRGB، L=0.2126R+0.7152G+0.0722B، نسبت=(L1+0.05)/(L2+0.05)) و مقایسه با JSON.

| جفت (تم) | رنگ fg/bg از کد | بازحساب من | JSON | حکم |
|---|---|---|---|---|
| textPrimary روی bgBottom (WonderGarden) | 24352A / FDF4DC | 11.84 | 11.84 | MATCH |
| textPrimary روی surface (WonderGarden) | 24352A / FFFFFF | 12.98 | 12.98 | MATCH |
| textSecondary روی surface (WonderGarden) | 5A6B5E / FFFFFFF | 5.68 | 5.68 | MATCH |
| onWarning روی warning (WonderGarden) | 3D2A05 / B9791D | 3.80 | 3.8 | MATCH |
| warning روی warningSoft (DreamySky) — جفتِ رفع‌شده | BD761E / FDF3DF | 3.30 | 3.3 | MATCH |
| warning روی warningSoft (CreativeStudio) | B67A1B / FDF3DF | 3.29 | 3.29 | MATCH |
| warning روی warningSoft (PremiumNature) | A57B36 / F5EEDF | 3.31 | 3.31 | MATCH |
| warning روی warningSoft (WonderGarden) | B9791D / FDF3DF | 3.28 | 3.28 | MATCH |
| success روی successSoft (WonderGarden) | 1F9D61 / E2F6EC | 3.08 | 3.08 | MATCH |
| textPrimary روی bgBottom (HighContrast) | 000000 / FFFFFF | 21.00 | 21.0 | MATCH |

**نتیجهٔ عددی: ۱۰/۱۰ مطابقت کامل (تفاوت 0.00).** اعداد ممیزی کنتراست واقعی و درست‌اند.

**اما — ادعای «90/90 PASS» نادرست است:**

| مورد | واقعیت | حکم |
|---|---|---|
| محتوای خود JSON | ۶۶ جفت = **۵۰ PASS + ۱۶ MISSING_TOKEN** (onPrimary/onError/onSuccess/onWarning برای ۵ تم؛ علت: ابزار ممیزی `Color.White` را به hex تبدیل نکرده) | **MISMATCH** با عبارت «۶۶/۶۶» در پیام کامیت و ACCESSIBILITY-REPORT |
| بازحساب من برای همان ۱۶ جفتِ ارزیابی‌نشده | همه ≥۳.۰ (معیار اجزای غیرمتنی/متن بزرگ) **اما ۱۳ از ۱۶ < ۴.۵** هستند (مثلاً دکمهٔ سفید-روی-primary در سه تم روشن: 3.8–3.9؛ onSuccess 3.41–3.47) | ادعای «PASS برای متن عادی ≥4.5» فقط برای ۵۰ جفتِ ارزیابی‌شده پشتوانه دارد |

## ۶) BLOCKED بودن emulator

| مورد | روش راستی‌آزمایی | نتیجهٔ واقعی | حکم |
|---|---|---|---|
| واقعی بودن FATAL «need 7372.80 MB» | مطالعهٔ `logs/emulator-fatal-final.log` | `FATAL \| Not enough space to create userdata partition. Available: 2200.98 MB … need 7372.80 MB` + هشدار «2 CPU cores» | **MATCH** (لاگ واقعی و سازگار) |
| سازگاری عدد 7372.80 با configهای متفاوت | تحلیل `config.ini` فعلی AVD (chmod 444) و ریاضیات | `disk.dataPartition.size = 6442450944` (دقیقاً 6 GiB) + ~1.2 GiB تصویر سیستم = 7372.80 MB. این «need» تابع CPU/RAM/GPU نیست؛ پس اگر کانفیگ‌های دیگری با همان پارتیشن امتحان شده باشد، همه با همین عدد شکست می‌خورده‌اند — سازگار | **MATCH** (سازگار) |
| تلاش با «configهای متفاوت» | فهرست لاگ‌ها | فقط **یک** لاگ نگه داشته شده (`emulator-fatal-final.log`)؛ لاگ تلاش‌های قبلی موجود نیست | **UNVERIFIABLE** |
| عدم وجود KVM | `ls /dev/kvm` | «No such file or directory» — بازبینی مستقل تأیید کرد | **MATCH** |
| کمبود دیسک واقعی | `df -h` + `env-rebuild-v2.log` | در زمان خطا 2.7G آزاد (لاگ) و 2200.98MB هنگام اجرای emulator؛ حتی الان هم 5.8G < 7.2G نیاز | **MATCH** |
| انصاف حکم BLOCKED | جمع‌بندی | حکم برای «همین پیکربندی» منصفانه و صادقانه است؛ **اما** نیاز 7.2G خودساخته است (انتخاب پارتیشن 6GiB) و کوچک‌کردن `disk.dataPartition.size` (مثلاً 1–1.5GiB) یا فلگ `-partition-size` هرگز مستند نشده که امتحان شده باشد | **MATCH با ضعف مستندسازی** |

## ۷) هشدارهای lint

| مورد | روش راستی‌آزمایی | نتیجهٔ واقعی | حکم |
|---|---|---|---|
| 28 Warning / 0 Error | `grep -c "Warning:"` و `"Error:"` روی `evidence/lint-results-debug.txt` | ۲۸ و ۰ — ترکیب: 12 UnusedResources + 12 GradleDependency + 2 ModifierParameter (Mascot.kt، InteractiveAbacusComposable.kt) + 1 UnusedAttribute (localeConfig) + 1 MonochromeLauncherIcon | **MATCH** |
| تطبیق با `LINT-WARNING-CLASSIFICATION.md` | جستجوی سراسری فایل | **چنین فایلی هیچ‌جا وجود ندارد** (در untracked dir فقط logs/ هست) | **MISMATCH** (سند ارجاع‌شده غایب است) |
| پیش‌بینی: کدام UnusedResourcesها پس از 647d8ee حذف می‌شوند؟ | `git show 647d8ee` + شمارش ارجاع‌های `R.string.*` در کد فعلی | فقط `state_empty_hint` ارجاع جدید گرفت (HomeScreen → UcmasEmptyState). چهار رشتهٔ دیگرِ سیستم حالت (`state_loading_generic`, `state_empty_generic`, `state_error_generic`, `common_got_it`) و هر ۷ رشتهٔ `physical_*` همچنان صفر ارجاع‌اند؛ سیم‌کشی ParentDashboard هم فقط از رشته‌های از قبل استفاده‌شده (`dashboard_*`) استفاده می‌کند | **MISMATCH**: ادعای پیام کامیت «resolves 5 UnusedResources» بیش‌برآورد است؛ lint تازه باید **۱۱ UnusedResources (جمعاً ۲۷ هشدار)** نشان دهد نه ۲۳ |

نکته: در `work/lint/lint-results-debug.xml` (Oct-29) یک اجرای قدیمی‌تر با ۱۶ هشدار و فقط ۲ UnusedResources هست — دو نسل شواهد lint با اعداد متفاوت وجود دارد و فقط نسخهٔ متنِ ۲۸تایی در repo کامیت شده.

## ۸) اسناد در برابر کد (۳ ادعای نمونه)

| ادعا | محل اثبات در کد | حکم |
|---|---|---|
| «UcmasEmptyState در Home استفاده شده» | `HomeScreen.kt` خط ۴۰ (import) و بلوک GrowthPathCard (~خطوط ۳۳۱–۳۳۶): جایگزینی SoftCard با `UcmasEmptyState(message=home_no_data_yet, hint=state_empty_hint, icon=UcmasIcons.Abacus)` | **MATCH** |
| «selected semantics در تنظیمات» | `SettingsScreen.kt` خط ۱۸۷ (چیپ‌های مقیاس فونت) و خط ۲۳۹ (کارت‌های تم): `.semantics { selected = isSelected }` | **MATCH** |
| «گیت reduce-motion دوگانه» | `MainActivity.kt` خطوط ۱۱۵–۱۲۲: `animateScreenTransitions = !(profile?.reduceMotion) && ANIMATOR_DURATION_SCALE > 0f` (گیت پروفایل + گیت سیستم) و مصرف در خط ۱۴۰ (`animate = …`) + انتشار به AmbientRoot | **MATCH** |
| (الحاقی) صحت‌سنجی چک‌سام‌ها | `sha256sum -c docs/redesign/SHA256SUMS.txt` در همان پوشه: هر ۱۵ مدخل OK. اما ریشه‌ای `SHA256SUMS.txt`: مدخل‌های `HomeScreen.kt` و `ParentDashboardScreen.kt` پس از 647d8ee **FAILED** می‌شوند (مانیفست به‌روز نشده) | MATCH / **MISMATCH جزئی** |

---

## جمع‌بندی اعتمادبه‌زنجیرهٔ شواهد

**قوی:** هویت گیت کاملاً درست است (main دست‌نخورده؛ HEAD/والد/remote دقیق؛ شمارش diff دقیقاً ۳۲/۲۵۰۹). اعدادِ سختِ فنی قابل اعتمادند: SHA256 APK با نام خودش می‌خواند، ۱۶۶/۱۶۶ تست با پارس مستقل XML تأیید شد، تمام نسبت‌های کنتراستِ ارزیابی‌شده با بازحساب مستقل صفر خطا مطابقت دارند، lint 28/0 درست شمرده می‌شود، و هر سه ادعای نمونهٔ مستندات واقعاً در کد حضور دارند. گزارش پذیرش هم صادقانه NOT_ACCEPTED را به‌خاطر موانع runtime ثبت کرده، نه Pass قشنگ.

**ضعیف — زنجیره در سه حلقه پاره است:** (۱) «بازسازی پس از بازیافت» اثبات نشد: تنها تلاش بازسازی با BUILD FAILED (KSP قابل‌حل نبود) ثبت شده و هیچ APK بازساخته‌ای وجود ندارد؛ پیام کامیت به یک گزارهٔ اثبات‌نشده ارجاع می‌دهد. (۲) چند ادعای متنی بیش‌برآورد است: «90/90 PASS» (واقعیت JSON: ۵۰ PASS + ۱۶ MISSING_TOKEN که ۱۳ موردش زیر 4.5:1 است)، «resolves 5 UnusedResources» (واقعیت: فقط ۱ مورد سیم‌کشی شده؛ lint تازه باید ۲۷ هشدار بدهد)، و ارجاع به `LINT-WARNING-CLASSIFICATION.md` که وجود ندارد. (۳) شواهد کهنه/ناقص‌اند: تست‌ها و lint مربوط به درخت 0c52d08 هستند و برای 647d8ee اجرا نشده‌اند؛ مانیفست ریشه‌ای SHA256SUMS برای دو فایلِ تغییرکرده FAILED می‌شود؛ پوشهٔ real-device-validation اصلاً کامیت نشده و از تلاش‌های «کانفیگ‌های متفاوت» emulator فقط یک لاگ مانده (در حالی که نیاز 7.2GB خودساختهٔ پارتیشن 6GiB بود و کاهش پارتیشن مستند نشده).

**حکم نهایی بازبین:** شواهدِ عددیِ موجود سالم و قابل اتکا هستند و هیچ نشانهٔ جعل دیده نشد؛ اما ادعاهای رواییِ لبه‌ای (بازسازی، ۵ رفع lint، ۶۶/۶۶) را باید پیش از هر تصمیم پذیرش، اصلاح یا بازتولید کرد.

### فایل‌های بازبینی‌شده (کلید)
- مخزن: `/home/z/my-project/ucmas-repo` (شاخهٔ `feat/p0-visual-transformation`، HEAD `647d8ee`)
- APK: `/home/z/my-project/work/evidence-pre/app-debug-c16ea7a0.apk`
- تست‌ها: `/home/z/my-project/work/evidence-pre/test-results*/`
- لاگ‌ها: `/home/z/my-project/ucmas-repo/docs/redesign/real-device-validation/logs/`، `/home/z/my-project/work/p02_build_final.log`، `/home/z/my-project/work/env_v2.log` (نسخهٔ اصلی env-rebuild)
- اسکریپت‌های راستی‌آزمایی: `/home/z/my-project/scripts/qa_test_aggregate.py`، `qa_contrast_recheck.py`، `qa_contrast_missing_tokens.py`
