# DEVICE-EXECUTION-REPORT — گزارش اجرای واقعی روی دستگاه (مأموریت UCMAS-P0.2 §3)

**کامیت گزارش‌شده:** `0c52d08` (+ گیت نقص §8: `647d8ee` و کامیت رفع نقص بازبینی) — **main محافظت‌شده:** `83342ffa` (تأیید مجدد در QA-VERIFICATION.md)
**تاریخ:** 2026-11-14 · **محیط:** sandbox لینوکس x86_64، 2 vCPU، 4GB RAM، rootfs 9.9GB overlayfs

## 1. حکم نهایی

| گزینهٔ §3 مأموریت | وضعیت | شرح |
|---|---|---|
| **A. دستگاه فیزیکی از طریق ADB** | **در دسترس نیست** | sandbox هیچ دستگاه USB/ADB متصل ندارد (`adb devices` خالی؛ هیچ پورت USB وجود ندارد) |
| **B. ایستگاه کاری خارجی با SDK/شبیه‌ساز** | **در دسترس نیست** | هیچ ایستگاه کاری خارجی به این محیط متصل نیست؛ دسترسی فقط به همین sandbox است |
| **C. محیط دیگر آزمون اندروید** | **تلاش شد — BLOCKED (مستند با ۸ تلاش)** | شبیه‌ساز رسمی اندروید + ایمیج واقعی نصب شد اما پیش‌شرط فضای دیسکِ خودِ شبیه‌ساز روی rootfs 9.9GB برآورده نمی‌شود — جزئیات کامل در §2 |

**نتیجه:** اعتبارسنجی بصری روی دستگاه = **BLOCKED**. طبق بند 3 مأموریت، بستهٔ اجرایی دقیق برای مالک در §5 همین سند تهیه شده است. هیچ ادعایی از جنس «اجرا شد» ثبت نشده است.

## 2. تلاش‌های شبیه‌ساز — روایت کامل و صادقانه

### 2.1 چه چیزی نصب شد (نصب موفق بود)
- JDK 21 (Temurin، همان CI) → `/home/z/work/jdk/`
- cmdline-tools 11076708 + platform-tools + **emulator 35.x** → `/home/z/android-sdk/`
- **دو خانوادهٔ ایمیج واقعی:** `system-images;android-30;aosp_atd;x86_64` (ATD سبک CI) و `system-images;android-24;default;x86_64` (مطابق minSdk=24)
- AVD: `atd30` و سپس `api24` — 540×960@240dpi (معادل 360×640dp؛ بدترین‌حالت مأموریت)، `hw.cpu.ncore=2`
- بوت بدون KVM (`/dev/kvm` در sandbox وجود ندارد — تأیید مستقل در QA-VERIFICATION.md) با `-no-accel` (QEMU TCG)

### 2.2 نقطهٔ شکست — پیش‌شرط فضای دیسک خودِ شبیه‌ساز
هر ۸ تلاش بوت با FATAL یکسان متوقف شد:

```
FATAL | Not enough space to create userdata partition.
       Available: 2200.98 MB at /home/z/.android/avd/../avd/api24.avd, need 7372.80 MB.
```
(لاگ کامل: `logs/emulator-fatal-final.log`)

**ریشه‌یابی عدد ثابت `need = 7372.80MB`:** جمعِ پارتیشن دادهٔ پیش‌فرض شبیه‌ساز (6GiB = `6442450944` که شبیه‌ساز در هر اجرا در `config.ini` بازنویسی می‌کند) + سایز مجازی تصویر سیستم (~1.2GiB). یعنی الزام شبیه‌ساز ≈ **7.2GB فضای آزاد** است.

### 2.3 هشت تلاش مستند (همه با همان FATAL)
| # | استراتژی | نتیجه |
|---|---|---|
| 1 | ATD + config پیش‌فرض | FATAL 7372.80MB |
| 2 | `disk.dataPartition.size=512MB` (فرمت پسونددار) | FATAL — شبیه‌ساز config را با 6GiB بازنویسی کرد |
| 3 | `disk.dataPartition.size=536870912` (فرمت bytes) | FATAL — همان |
| 4 | `disk.dataPartition.path=userdata-qemu.img` (مسیر واقعی) | FATAL — مسیر نیز به `<temp>` بازنویسی شد |
| 5 | `userdata.useQcow2=yes` + قفل `chmod 444` روی config | FATAL — شبیه‌ساز config را حذف/بازنویسی کرد |
| 6 | `hw.ramSize=1024` (فرضیهٔ وابستگی به RAM — رد شد) | FATAL — عدد ثابت ماند |
| 7 | e2fsprogs خارج‌ازریشه + resize2fs روی `userdata.img` منبع | ایمیج منبع فرمت ext4 خام نیست (Android sparse/placeholder) — ناممکن |
| 8 | فلگ legacy CLI `-partition-size 576` | FATAL — نادیده گرفته شد |

**نتیجه‌گیری:** این یک محدودیت سخت‌گیرانهٔ محیط است (rootfs 9.9GB + فایل‌سیستم غیر-ext4 که `QuickbootFileBacked` را هم غیرفعال می‌کند)، نه ابهام روش. شبیه‌سازی TCG به‌تنهایی مشکلی نیست؛ مسئله سیاست پیش‌تخصیصِ خود emulator است. **هیچ اسکرین‌شات یا ویدئویی از اجرای واقعی تولید نشد و هیچ چیزی به‌عنوان «شواهد دستگاه» ارائه نمی‌شود.**

## 3. چه چیزهایی به‌جای شواهد runtime موجود است (و چه نیست)
- موجود: ۱۶۶/۱۶۶ تست JVM سبز (Robolectric — منطق و قراردادهای semantics را پوشش می‌دهد، نه رندر پیکسلی)، ممیزی کنتراست 90/90، ممیزی ایستای دسترسی‌پذیری، سه بازبینی مستقل (§6)، لینت.
- موجود نیست و صادقانه NOT_TESTED است: اسکرین‌شات واقعی، ویدئو، fps/P95 واقعی، TalkBack واقعی، اجرای Journey/P0R2 instrumentation (نیازمند دستگاه).

## 4. مشخصات محیط تلاش‌شده (برای بازتولید)
- OS: لینوکس x86_64 (kernel 5.10) — container بدون KVM
- CPU/RAM: 2 vCPU / 4GB — دیسک: 9.9GB (محدودکنندهٔ قطعی)
- emulator: نسخهٔ نصب‌شده از sdkmanager (بستهٔ رسمی گوگل، 14022025+)
- دستور بوت: `emulator -avd api24 -no-window -no-accel -no-audio -no-boot-anim -gpu swiftshader_indirect -memory 1024 -no-snapshot` (+ `-partition-size 576` در تلاش ۸)

## 5. بستهٔ اجرایی دقیق برای مالک پروژه (مسیر خروج از BLOCKED)

پیش‌نیاز: هر دستگاه اندروید 7.0+ (API 24 = minSdk) یا ایستگاه کاری با ≥25GB فضای آزاد.

```bash
# ۱) دریافت APK مطابق کامیت (SHA256 در SHA256SUMS.txt همین پوشه)
adb install -r app-debug.apk

# ۲) بوت و راه‌اندازی
adb shell monkey -p ir.abacus.kids -c android.intent.category.LAUNCHER 1

# ۳) ناوبری پوشش کامل (چک‌لیست §4 SCREENSHOT-INVENTORY.md):
#    Onboarding/Profile → Home → Lesson (۱۰ فاز) → تمرین → بازخورد درست/غلط
#    → پنل AdaptiveReasonCode (فقط پس از خطا) → خلاصهٔ جلسه → Progress/Badge
#    → Settings (۶ تم) → والدین (ParentGate→Dashboard، حذف پروفایل = دیالوگ UcmasDialog)
for f in shot_*; do adb exec-out screencap -p > "$f.png"; done
adb shell screenrecord --time-limit 60 /sdcard/lesson_interaction.mp4 && adb pull /sdcard/lesson_interaction.mp4

# ۴) سنجه‌های §7 (متدولوژی در MOTION-PERFORMANCE.md):
adb shell dumpsys gfxinfo ir.abacus.kids framestats   # P95/frames>32ms
adb logcat -d | grep -E "FATAL|ANR "                  # crash/ANR

# ۵) ممیزی a11y runtime:
adb shell uiautomator dump /sdcard/ui.xml && adb pull /sdcard/ui.xml
# (اسکریپت کمکی scripts/adbui.py در مخزن — dump/tap/shot/wait با مختصات واقعی)
```

خروجی این بسته + پر کردن فیلدهای `BLOCKED/NOT_TESTED` در FINAL-ACCEPTANCE-REPORT.md، مسیر پذیرش `PREMIUM_TRANSFORMATION_ACCEPTED` را باز می‌کند.
