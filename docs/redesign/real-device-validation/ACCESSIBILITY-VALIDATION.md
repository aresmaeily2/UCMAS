# ACCESSIBILITY-VALIDATION — دسترسی‌پذیری (مأموریت §5+§7)

## 1. ایستا — اثبات‌شده (PASS)
| معیار | روش | نتیجه | مدرک |
|---|---|---|---|
| کنتراست رنگ — همهٔ جفت‌های متنی/مؤلفه‌ای | محاسبهٔ WCAG از ThemeSpec.kt (منبع حقیقت) — ۴.۵:۱ متن بدنه، ۳.۰:۱ متن بزرگ/غیرمتن | **90/90 PASS** پس از رفع D1/D2 (textFaint چهار تم روشن + secondary سه تم) | `evidence/contrast-audit-final.json` + `scripts/contrast_audit.py` |
| اهداف لمسی ≥48dp | توکن `UcmasDimens.touchTargetMin` + ممیزی ایستا؛ P0.2: دکمهٔ «پایان جلسه» به 48dp ارتقا یافت (U1) | PASS (ایستا) | LessonScreen.kt (heightIn 48dp) |
| contentDescription دکمه‌های آیکونی | رشته‌های home_open_* در strings.xml + قراردادها | PASS (ایستا) | HomeScreen، strings.xml |
| selected semantics کارت‌های تنظیمات | `selected` state description | PASS (ایستا) | SettingsScreen.kt — راستی‌آزمایی QA |
| localeConfig فارسی | locales_config.xml + strings پیش‌فرض فارسی | PASS | AndroidManifest |
| شفافیت قراردادها برای TalkBack | تست‌های Robolectric semantics (سؤال/بررسی/تلاش دوباره/پایان جلسه) | PASS (JVM) | ۱۶۶/۱۶۶ |

## 2. runtime — BLOCKED (صادقانه)
| معیار | وضعیت | دلیل |
|---|---|---|
| پیمایش کامل TalkBack واقعی | NOT_TESTED/BLOCKED | بدون دستگاه (DEVICE-EXECUTION-REPORT §2) |
| focus order و دابل‌تپ عملی روی همهٔ مقصدها | NOT_TESTED/BLOCKED | همان |
| fontScale بالا (1.3–2.0) روی دستگاه واقعی | NOT_TESTED/BLOCKED | همان |

**متدولوژی مالک:** فعال‌سازی TalkBack → پیمایش همهٔ ۱۲ مقصد (چک‌لیست SCREENSHOT-INVENTORY) → ثبت هر عنصر بی‌برچسب/غیرقابل‌فوکوس با `uiautomator dump` (اسکریپت `scripts/adbui.py dump` خروجی آمادهٔ ممیزی می‌دهد: bounds/clickable/text/desc).

## 3. تغییرات این مرحله (§8 gate)
- U1: دکمهٔ پایان جلسه ≥48dp ✓
- D1: پایپلاین ممیزی کنتراست اصلاح شد (resolve رنگ‌های Symbolic + اهداف درست WCAG) و ادعای نادرست «۶۶/۶۶» با 90/90 قابل‌اثبات جایگزین شد ✓
- D2: textFaint (پانویس نسخه/راهنما) در ۵ تم به حداقل 4.5:1 رسید ✓
- سه رنگ secondary در تم‌های روشن برای 1.4.11 (غیرمتن) و سرِ گرادیان دکمه اصلاح شد ✓
