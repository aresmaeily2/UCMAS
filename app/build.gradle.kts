plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.serialization")
    id("com.google.devtools.ksp")
    id("io.github.takahirom.roborazzi")
}

android {
    namespace = "ir.abacus.kids"
    compileSdk = 34

    defaultConfig {
        applicationId = "ir.abacus.kids"
        minSdk = 24
        targetSdk = 34
        versionCode = 1
        versionName = "0.1.0-mvp"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        resourceConfigurations += listOf("fa")
        vectorDrawables {
            useSupportLibrary = true
        }
    }

    // انتشار امضاشده: کلید فقط از متغیرهای محیطی که release.yml از GitHub Secrets می‌سازد خوانده
    // می‌شود؛ هیچ keystore یا رمزی در مخزن نیست. بدون این متغیرها release بی‌امضا ساخته می‌شود
    // (فقط برای گیت اعتبارسنجی CI؛ هرگز منتشر نمی‌شود).
    val releaseKeystore = System.getenv("UCMAS_KEYSTORE_FILE")
    signingConfigs {
        if (releaseKeystore != null) {
            create("release") {
                storeFile = file(releaseKeystore)
                storePassword = System.getenv("UCMAS_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("UCMAS_KEY_ALIAS")
                keyPassword = System.getenv("UCMAS_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            if (releaseKeystore != null) signingConfig = signingConfigs.getByName("release")
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    composeOptions {
        kotlinCompilerExtensionVersion = "1.5.14"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    testOptions {
        unitTests {
            isIncludeAndroidResources = true
            isReturnDefaultValues = true
        }
        // P0-VISUAL-TRANSFORMATION (محیط اجرا، نه رفتار تست): Robolectric هنگام اجرا
        // android-all را از Maven Central می‌گیرد؛ در sandbox محدودشده (HTTP 429) با
        // پرچم‌های اختیاری -P مسیر محلی و mirror می‌دهیم. بدون پرچم (CI) رفتار پیش‌فرض
        // دست‌نخورده می‌ماند؛ صحت آرتیفکت با SHA1 توسط خود Robolectric راستی‌آزمایی می‌شود.
        unitTests.all { test ->
            val roboLocal = project.findProperty("robolectricLocalRepo") as String?
            val roboMirror = project.findProperty("robolectricRepoUrl") as String?
            if (roboLocal != null) test.systemProperty("maven.repo.local", roboLocal)
            if (roboMirror != null) test.systemProperty("robolectric.dependency.repo.url", roboMirror)
        }
    }

    // WS4: ویدئوهای درس (assets/media/**/*.mp4) فشرده‌نشده بسته‌بندی می‌شوند تا ExoPlayer
    // (AssetDataSource) بتواند مستقیم و با seek سریع از assets پخش کند.
    androidResources {
        noCompress += listOf("mp4")
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

ksp {
    // خروجی schema جداول Room برای بازبینی و مهاجرت‌های آینده
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    implementation(project(":core-domain"))

    val composeBom = platform("androidx.compose:compose-bom:2024.06.00")
    implementation(composeBom)
    androidTestImplementation(composeBom)

    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.2")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.2")
    // B2a (G38): SavedStateHandle برای ناوبری قابل‌ذخیره (پیش‌تر فقط وابستگی گذرا)
    implementation("androidx.lifecycle:lifecycle-viewmodel-savedstate:2.8.2")
    implementation("androidx.activity:activity-compose:1.9.0")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")

    // Room Local Database (Offline-First Source of Truth)
    val roomVersion = "2.6.1"
    implementation("androidx.room:room-runtime:$roomVersion")
    implementation("androidx.room:room-ktx:$roomVersion")
    ksp("androidx.room:room-compiler:$roomVersion")

    // Resilient local outbox processing (server binding postponed; see governance/DECISIONS/DECISIONS.md ADR-12)
    implementation("androidx.work:work-runtime-ktx:2.9.0")

    // WS4 (G35): پخش آفلاین ویدئوی درس (ExoPlayer + PlayerView برای سطح ویدئو و زیرنویس)
    val media3Version = "1.3.1"
    implementation("androidx.media3:media3-exoplayer:$media3Version")
    implementation("androidx.media3:media3-ui:$media3Version")

    // SEC (baseline/SECURITY-SCAN.md §2a): media3 1.3.1 گوآوا 32.1.3-android را می‌آورد که مشمول
    // GHSA-xxph-c9ww-hj94 / CVE-2026-102554 است (اصلاح در 33.7.2-android). با constraint نسخهٔ
    // اصلاح‌شده در کلاس‌پث runtime و تست اجباری می‌شود؛ API گوآوا مستقیم در اپ استفاده نمی‌شود.
    constraints {
        implementation("com.google.guava:guava:33.8.0-android") {
            because("GHSA-xxph-c9ww-hj94: fixed in 33.7.2-android; pulled transitively by media3")
        }
        testImplementation("com.google.guava:guava:33.8.0-android") {
            because("GHSA-xxph-c9ww-hj94 (robolectric also pulls 32.1.3-android)")
        }
        androidTestImplementation("com.google.guava:guava:33.8.0-android") {
            because("GHSA-xxph-c9ww-hj94")
        }
    }

    // Kotlinx Serialization for Versioned Curriculum & Data Export
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.6.3")

    // Testing
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.8.1")
    testImplementation("org.robolectric:robolectric:4.12.2")
    testImplementation("androidx.test:core-ktx:1.5.0")
    // G11 (ADR-18): Roborazzi golden tests — test classpath only, never in the APK
    testImplementation(composeBom)
    testImplementation("androidx.compose.ui:ui-test-junit4")
    testImplementation("androidx.test.ext:junit:1.1.5")
    testImplementation("io.github.takahirom.roborazzi:roborazzi:1.11.0")
    testImplementation("io.github.takahirom.roborazzi:roborazzi-compose:1.11.0")
    androidTestImplementation("androidx.test.ext:junit:1.1.5")
    androidTestImplementation("androidx.test:runner:1.5.2")
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    // P1-BLOCK-01 (run #205/#207): createComposeRule برای آزمون قرارداد non-interactive به
    // EmptyComposeActivity از ui-test-manifest نیاز دارد؛ این وابستگی باید در manifest اپِ
    // debug ادغام شود (debugImplementation) — androidTestImplementation باعث می‌شد activity در
    // پروسه test رزولو شود («Intent resolved to different process») و هر ۳ آزمون compose-rule بمیرند
    debugImplementation("androidx.compose.ui:ui-test-manifest")
    androidTestImplementation("androidx.test.uiautomator:uiautomator:2.2.0")
}

// G40 (۲۰۲۶-۱۲-۱۵): قفل نسخهٔ همهٔ وابستگی‌ها (مستقیم و گذرا). هر تغییر ناخواستهٔ نسخه
// در resolve شکست می‌خورد. به‌روزرسانی فقط با ‎--write-locks‎ در CI و بازبینی PR (docs/reports/DEPENDENCY-LOCKING.md).
dependencyLocking {
    lockAllConfigurations()
}
