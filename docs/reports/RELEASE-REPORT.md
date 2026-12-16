# گزارش انتشار (RELEASE-REPORT) — به‌روزرسانی ۲۰۲۶-۱۲-۱۶

**وضعیت: BLOCKED.** هیچ APK یا AAB امضاشده‌ای ساخته نشده و هیچ نسخه‌ای منتشر نشده است. هیچ فایل debug به‌عنوان Release معرفی نمی‌شود.

مبنا: `main` = `630c69992f6ff78a52d8ec235b7c74e0e8d4e559` (پس از ادغام PR #30؛ Android CI run 49872233737 و Quality Gates run 49872233302 موفق، شامل assembleRelease + bundleRelease بدون امضا).

| مورد | وضعیت | شاهد |
|---|---|---|
| `release.yml` (tag `v*` یا dispatch، فقط draft، امضا از Secrets، اگر Secrets نباشد با BLOCKED متوقف می‌شود) | VERIFIED (کد و اجرای بدون امضا) | PR #10، ادغام `5ed84f4` |
| signingConfig مبتنی بر env در `app/build.gradle.kts` | VERIFIED | Quality Gates: assembleRelease + bundleRelease بدون امضا، bundletool 1.18.3 validate |
| Keystore معتبر مالک | BLOCKED | چهار Secret تعریف نشده است: `UCMAS_KEYSTORE_BASE64`، `UCMAS_KEYSTORE_PASSWORD`، `UCMAS_KEY_ALIAS`، `UCMAS_KEY_PASSWORD` |
| `UCMAS-v1.0.0-android-release.apk` / `.aab` | NOT_STARTED | نیازمند Secrets و تأیید tag |
| بررسی امضا (apksigner/jarsigner) | NOT_STARTED | پس از ساخت فایل امضاشده |
| نصب و ارتقا روی دستگاه واقعی | BLOCKED | REAL-DEVICE-VALIDATION.md |
| Release قدیمی `v0.1.0-mvp-audit` | فقط APK دیباگ دارد؛ به آن دست زده نشد | — |
| مقادیر فعلی `app/build.gradle.kts` | ثبت | `compileSdk = 34`، `targetSdk = 34`، `versionCode = 1`، `versionName = "0.1.0-mvp"` (تغییر فقط با تأیید مالک) |
| گیت SHA256SUMS پیش از امضا | VERIFIED در Quality Gates (از ۲۰۲۶-۱۲-۱۴ روی هر PR) | `tools/ci/verify_sha256sums.py` |
| APK آزمایشی main فعلی | artifact `app-debug-apk` در Android CI run 49872233737؛ فقط آزمون، امضای debug؛ **نسخهٔ انتشار نیست** | — |
| APK آزمایشی `UCMAS-b259837-debug-TEST-ONLY.apk` (main پس از #18) | منسوخ؛ امضای debug؛ **نسخهٔ انتشار نیست** | sha256 `ad0c6e9f3a3dfd096a9f320c9548fce7fbc58b1ef4e65cf17e7ca054801f32b6`، ۴۳٬۸۹۶٬۸۰۳ بایت، Android CI run 49526164545 |
| APK آزمایشی قبلی `UCMAS-f2bf8e0-debug-TEST-ONLY.apk` | منسوخ (head پیشین PR #14) | sha256 `d11658f11c76800500ad543d1fc2ade7360e0d2359232c44bc7462c34cd381dd` |
| targetSdk | ۳۴. Google Play از ۲۰۲۶-۰۸-۳۱ برای برنامه‌های جدید targetSdk 36 می‌خواهد؛ GitHub Release مشمول این قانون نیست | OWNER_DECISION_REQUIRED |

نسخهٔ پیشنهادی: versionName `1.0.0`، versionCode `2` و tag `v1.0.0`. این مقادیر فقط با تأیید مالک و پس از تکمیل آزمون‌های الزامی اعمال می‌شوند. هیچ کلید جایگزین یا امضای ساختگی ساخته نخواهد شد.

پس از تعریف Secretها: assembleRelease، bundleRelease، بررسی APK با `apksigner verify --print-certs`، بررسی AAB با `jarsigner -verify`، بررسی مانیفست، نصب و ارتقای واقعی، تولید SHA256SUMS انتشار، ساخت Draft Release و ارائهٔ لینک APK و AAB. انتشار عمومی فقط پس از تأیید مالک.
