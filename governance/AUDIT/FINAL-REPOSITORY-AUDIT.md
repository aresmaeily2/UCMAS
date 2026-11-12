# ممیزی نهایی ساختار مخزن (FINAL-REPOSITORY-AUDIT.md)

> تاریخ: ۲۰۲۶-۱۱-۱۲ · مأموریت: UCMAS-P1-CLOSEOUT · بازرس: مستقل از نویسندهٔ تغییرات (Agent 4 نقش فنی)
> SHA ممیزی‌شده: `2fef487` (+ کامیت closeout پس از این سند روی همان شاخه — مانیفست بازتولید و تأیید شد)

## ۱) حکم کلی

ساختار ریشهٔ مخزن با الگوی مرجع RIAZI-YAR (ریاضی‌یار) **هم‌خوان** است: پوشه‌های سطح بالا با مسئولیت روشن،
لایهٔ حاکمیتی مستقل `governance/`، مستندات دسته‌بندی‌شدهٔ `docs/`، مانیفست هش در ریشه، و ساختار Gradle/Android
استاندارد و دست‌نخورده. **نتیجهٔ اعتبارسنجی ماشینی: ۸۴ لینک نسبی Markdown در ۶۰ فایل — صفر لینک شکسته.**

## ۲) مقایسه با الگوی RIAZI-YAR — چک‌لیست الزامات مأموریت

| الزام | وضعیت | شاهد |
|---|---|---|
| پوشهٔ مستقل `governance/` | ✅ | `governance/DECISIONS/` (ADR سجل) · `governance/AUDIT/` (۴ سند ممیزی مستقل) · `governance/STATUS/` (۳ سند وضعیت) + `AGENT_ROLES.md` + `QUALITY_GATES.md` + `README.md` |
| `docs/` با دسته‌های محصول/معماری/آموزش/کیفیت/گزارش | ✅ | `docs/{architecture,curriculum,design,education,product,quality,reports,security,testing}` — ۵۸ فایل در `2fef487`؛ ۷۱ فایل در HEAD پس از closeout؛ 40 فایل md در docs/ در snapshot پایش (۵۶۵a17d — بستهٔ شواهد run-269-postcloseout) |
| `SHA256SUMS.txt` در ریشه | ✅ | ۲۷۶ مدخل در snapshot پایش پس از closeout (۵۶۵a17d، ۲۰۲۶-۱۱-۱۲) — self-verify سبز؛ ۲۵۷ مدخل در snapshot closeout (۳۷۸e7d2) — اعداد هرکدام مال snapshot خودشان است |
| حفظ ساختار استاندارد Android/Gradle | ✅ | `app/` (src/main/kotlin، src/test، src/androidTest/kotlin، res، schemas/) · `core-domain/` · `build.gradle.kts` · `settings.gradle.kts` · `gradle/wrapper/` · `gradlew(.bat)` — هیچ مسیر قراردادی برای «شباهت ظاهری» جابه‌جا نشده |
| README با درخت واقعی و به‌روز | ✅ | بخش «ساختار مخزن (خلاصه)» با درخت منطبق بر واقعیت + نقشهٔ مستندات با لینک‌های سالم |
| اعتبار همهٔ لینک‌ها و مسیرهای نسبی | ✅ | اسکریپت ماشینی روی HEAD پس از closeout: **۶۰ فایل md، ۸۴ لینک نسبی، ۰ شکسته** (Run ممیزی: 2026-11-12). برای مرجع: در SHA ممیزی‌شدهٔ `2fef487` همین بررسی ۵۴ فایل md و ۶۲ لینک / ۰ شکسته بود — دو عدد مربوط به دو snapshot متفاوت‌اند (قبل/بعد از افزودن اسناد closeout) |
| هیچ فایل حساس/کلید امضا/.env در Git | ✅ | `git ls-files` = 277 فایل (snapshot پایش ۵۶۵a17d)؛ صفر `*.jks|*.keystore|*.pem|*.key|*.apk|*.aab`؛ فقط `.env.example` (بدون مقدار واقعی — الگوی placeholder)؛ `.gitignore` شامل `.env` و `local.properties`؛ لاگ‌های CI متعهدشده با الگوهای توکن اسکن و پاک تأیید شدند |

## ۳) درخت واقعی ریشه (snapshot ۲۰۲۶-۱۱-۱۲)

```text
UCMAS/
├── .github/            # android-ci.yml + قالب‌های issue/PR
├── app/                # ماژول اندروید (68 فایل: src، schemas/Room 2-3، res)
├── core-domain/        # هسته Pure Kotlin + آزمون‌های JVM (26 فایل)
├── governance/         # حاکمیت مستقل (11 فایل)
│   ├── DECISIONS/DECISIONS.md
│   ├── AUDIT/          # AUDIT · AGENT4-QA-REVIEW · AGENT5-EDUCATION-REVIEW · CODE_REVIEW_FINDINGS
│   ├── STATUS/         # STATUS · KNOWN_LIMITATIONS · RELEASE-READINESS (+ FINAL-CLOSEOUT در این closeout)
│   ├── AGENT_ROLES.md · QUALITY_GATES.md · README.md
├── assets/             # illustrations · reference (OFL) · screenshots (62 فایل)
├── docs/               # 9 دسته، 58 فایل — شواهد متنی در docs/reports/evidence/
├── gradle/ · gradlew · gradlew.bat · build.gradle.kts · settings.gradle.kts · gradle.properties
├── SHA256SUMS.txt      # مانیفست هش
└── README.md · CHANGELOG.md · CONTRIBUTING.md · SECURITY.md · .gitignore · .env.example
```

## ۴) نقشهٔ جابه‌جایی‌های انجام‌شده (بازآرایی‌های قبلی — بدون تغییر در این closeout)

بازآرایی governance (کامیت `fed7250`/`5ebc222`) با نقشهٔ کامل old→new در
[`docs/quality/REPOSITORY-FILE-MOVE-MAP.md`](../../docs/quality/REPOSITORY-FILE-MOVE-MAP.md) ثبت شده است.
این closeout **فقط افزودنی** است (اسناد جدید) و هیچ جابه‌جایی/تغییر مسیر قراردادی انجام نداده — پس ریسک شکستن
ارجاعات صفر است و اعتبارسنجی ماشینی لینک‌ها هم آن را تأیید می‌کند.

## ۵) مانیفست SHA256SUMS — روش و راستی‌آزمایی

- روش (مطابق سابقهٔ `5ebc222` به بعد): `git ls-files | grep -v '^SHA256SUMS.txt$' | sort | xargs sha256sum`
  → فایل‌های خروجی موقت/تولیدنشده (build/، .gradle/، local.properties، .env) ذاتاً خارج‌اند چون ردیابی‌شده نیستند؛
  خود مانیفست هم مستثناست (self-reference ناممکن).
- در این closeout پس از افزودن اسناد جدید **بازتولید کامل** شد و صحتش با
  `sha256sum -c SHA256SUMS.txt` (257/257 OK) تأیید شد.

## ۶) یافته‌ها و پیشنهادها (غیرمسدودکننده)

| # | یافته | شدت | پیشنهاد |
|---|---|---|---|
| A-1 | لاگ‌های CI متعهدشده (بستهٔ run-265-closeout ≈ ۴۰۰KB متن) رشد شواهد متنی را بالا می‌برد | کم | در صورت رشد بیشتر، فشرده‌سازی یا آرشیو دوره‌ای به‌جای افزودن لاگ خام |
| A-2 | `governance/AUDIT/` چهار سند ممیزی دارد؛ سند closeout جدید در STATUS است | اطلاع | الگو حفظ شد (وضعیت→STATUS، ممیزی→AUDIT) |
| A-3 | `2.json`/`3.json` اسکیمای Room موجود، `4.json` هنوز تولیدنشده | متوسط (ابزاری) | «OPEN-ITEMS-REGISTER» §۱ — گام CI کوچک برای صادرات و کامیت |
