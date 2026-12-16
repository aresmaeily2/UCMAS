// Pure-Kotlin JVM module: abacus domain, adaptive engine, error taxonomy.
// Deliberately free of any Android dependency so the whole learning core is
// unit-testable on the JVM (see governance/DECISIONS/DECISIONS.md ADR-06).
plugins {
    id("org.jetbrains.kotlin.jvm")
    id("org.jetbrains.kotlin.plugin.serialization")
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

tasks.withType<org.jetbrains.kotlin.gradle.tasks.KotlinCompile>().configureEach {
    kotlinOptions.jvmTarget = "17"
}

dependencies {
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.6.3")
    testImplementation("junit:junit:4.13.2")
}

tasks.withType<Test>().configureEach {
    // Keep the working directory at the repo root so tests can read
    // app/src/main/assets/curriculum/mvp_curriculum_v1.json (single source of truth).
    workingDir = rootDir
}

// G40 (۲۰۲۶-۱۲-۱۵): قفل نسخهٔ همهٔ وابستگی‌ها (مستقیم و گذرا). هر تغییر ناخواستهٔ نسخه
// در resolve شکست می‌خورد. به‌روزرسانی فقط با ‎--write-locks‎ در CI و بازبینی PR (docs/reports/DEPENDENCY-LOCKING.md).
dependencyLocking {
    lockAllConfigurations()
}
