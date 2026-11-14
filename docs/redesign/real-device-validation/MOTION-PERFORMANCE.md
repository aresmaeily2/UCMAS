# MOTION-PERFORMANCE — حرکت و عملکرد (مأموریت §5+§7)

**حکم:** سنجه‌های runtime (fps، P95، frames>32ms، ANR) = **BLOCKED** — بدون دستگاه قابل اندازه‌گیری نیستند. متدولوژی دقیق برای اندازه‌گیری توسط مالک ثبت شده است. هیچ عددی از خودساخته نیست.

## 1. موجودی حرکت (ایستا، از کد)
| افکت | محل | گیت کاهش حرکت |
|---|---|---|
| ScreenCrossfade بین مقصدهای ناوبری | MainActivity (`ScreenCrossfade`) | دوگانه: سیستم + تنظیمات درون‌برنامه |
| بازخورد فشردن مهره (visual-only، هندسهٔ اسلات دست‌نخورده) | InteractiveAbacusComposable | reduce-motion |
| جشن ستاره‌ای پاسخ درست | CelebrationOverlay | خاموش در reduce-motion |
| ماسکات «مهره» | MohrehMascot | غیبت در reduce-motion |
| انتقال state درس (فازها) | LessonScreen | کاهش حرکت |

یافتهٔ بازبین طراحی (D6/D7 — باز): `UcmasMotion.adaptive()` توکن رسمی اما کم‌مصرف؛ ساعت انیمیشن محیطی زیر reduce-motion می‌چرخد — ثبت در DEFECT-REGISTER (minor/major-open).

## 2. متدولوژی اندازه‌گیری (برای مالک — چگونه §7 پر می‌شود)
| سنجه | دستور دقیق | معیار مأموریت |
|---|---|---|
| Main interaction feedback P95 | `adb shell dumpsys gfxinfo ir.abacus.kids framestats` هنگام سناریوی «فشردن مهره → بازخورد»؛ P95 از توزیع frame time | ≤100ms |
| Animation performance | همان حین جشن/کرفاس | هدف 60fps |
| Frames > 32ms | تعداد فریم‌های >32ms تقسیم بر کل در بازهٔ ۶۰ ثانیهٔ screenrecord | <1% |
| Crash/ANR | `adb logcat -d \| grep -E "FATAL EXCEPTION\|ANR in"` پس از کل سناریو | 0 |
| تفسیر هشدار: TCG (شبیه‌ساز بدون KVM) اعداد عملکرد معتبری نمی‌دهد — فقط دستگاه فیزیکی/شبیه‌ساز KVM.

## 3. چرا BLOCKED
- شبیه‌ساز در sandbox اصلاً بوت نشد (DEVICE-EXECUTION-REPORT §2)؛ TCG اگر هم بوت می‌شد، timingهای آن (frame time/P95) قابل‌استناد به «تجربهٔ کاربر واقعی» نبود و گزارش‌کردنش خلاف امانت‌داری §7 می‌بود.
