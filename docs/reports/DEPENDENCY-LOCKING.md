# قفل وابستگی‌ها (G40) — ۲۰۲۶-۱۲-۱۵

## سازوکار
- `dependencyLocking { lockAllConfigurations() }` در `app/build.gradle.kts` و `core-domain/build.gradle.kts`.
- قفل‌ها در `app/gradle.lockfile` و `core-domain/gradle.lockfile` ثبت می‌شوند و نسخهٔ دقیق هر وابستگی مستقیم و گذرا را برای هر configuration نگه می‌دارند.
- Android CI در هر اجرا روی یک clone تازه ساخته می‌شود. اگر lockfile ثبت شده باشد، هر resolve با آن سنجیده می‌شود و تغییر نسخه build را شکست می‌دهد.
- اگر lockfile ثبت نشده باشد (اولین اجرا، یا به‌روزرسانی بازبینی‌شده)، CI با `./gradlew :app:dependencies :core-domain:dependencies --write-locks` قفل همهٔ configurationهای قابل resolve را می‌نویسد و بقیهٔ build با همان قفل‌ها ادامه می‌دهد. خروجی در artifact «gradle-locks» بالا می‌رود.
- درخت وابستگی runtime و test در همان artifact است: `app-releaseRuntimeClasspath.txt`، `app-debugUnitTestRuntimeClasspath.txt`، `core-domain-runtimeClasspath.txt` و `core-domain-testRuntimeClasspath.txt`.

## به‌روزرسانی مجاز یک نسخه
1. تغییر نسخه در `build.gradle.kts` و حذف lockfile مربوط در همان PR.
2. CI قفل تازه را می‌نویسد. lockfile از artifact برداشته و در PR ثبت می‌شود.
3. بازبین diff قفل را می‌خواند (نسخه‌های گذرای تغییرکرده) و OSV در Quality Gates باید سبز باشد.

## محدودیت‌ها
- افزونه‌های Gradle (plugins) با نسخهٔ ثابت در `build.gradle.kts` ریشه سنجاق شده‌اند و wrapper با sha256 قفل است؛ classpath خود buildscript قفل جداگانه ندارد.
- configurationهای جداشده‌ای که Android Gradle Plugin در زمان اجرا می‌سازد (مثلاً بخشی از lint یا ksp) ممکن است در lockfile نباشند. در حالت پیش‌فرض Gradle این‌ها resolve عادی دارند؛ این محدودیت پنهان نمی‌شود.
