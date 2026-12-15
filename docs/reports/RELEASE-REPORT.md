# گزارش انتشار (RELEASE-REPORT) — به‌روزرسانی ۲۰۲۶-۱۲-۱۴

**وضعیت: BLOCKED.** هیچ APK یا AAB امضاشده‌ای ساخته یا منتشر نشده است.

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
| APK آزمایشی `UCMAS-f2bf8e0-debug-TEST-ONLY.apk` | فقط آزمون؛ امضای debug؛ **نسخهٔ انتشار نیست** | sha256 `d11658f11c76800500ad543d1fc2ade7360e0d2359232c44bc7462c34cd381dd` |
| targetSdk | ۳۴. Google Play از ۲۰۲۶-۰۸-۳۱ برای برنامه‌های جدید targetSdk 36 می‌خواهد؛ GitHub Release مشمول این قانون نیست | OWNER_DECISION_REQUIRED |

نسخهٔ پیشنهادی: versionName `1.0.0`، versionCode `2` و tag `v1.0.0`. این مقادیر فقط با تأیید مالک و پس از تکمیل آزمون‌های الزامی اعمال می‌شوند. هیچ کلید جایگزین یا امضای ساختگی ساخته نخواهد شد.
