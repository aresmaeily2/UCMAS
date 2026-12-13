# Security scan: secrets and dependency vulnerabilities

- Date: 2026-12-13, about 13:30 IRST (+0330).
- Scanned tree: `main` @ `8f675eb41fe3decfacbff8889cae7e5c82e27f2f` (the merge of PR #5).
- Scope: one-off scan from outside CI. Nothing here runs in CI yet (GAP G42 stays open).
- No code or dependency was changed because of this scan. Fixes are proposed below and need the owner's OK.

## 1. Secrets scan (gitleaks 8.21.2, default rules)

| Target | How | Result |
|---|---|---|
| Working tree at `8f675eb` (394 tracked files, from the GitHub tarball) | `gitleaks dir <tree> --redact` | **0 findings** |
| History: every commit reachable from `main`, all 5 other branches and tag `v0.1.0-mvp-audit` (184 unique commits) | Each commit's patch fetched via the REST API (`Accept: application/vnd.github.diff`), then `gitleaks dir` over the 184 patches | **0 findings** |

Limits:
- `git clone` is not available from the scanning sandbox, so `gitleaks git` (native history mode) was not used. The patch-based scan covers added lines of every commit. Binary files (APK, mp4, webp, png) are not inspected by gitleaks in either mode.
- A manual check for sensitive file types found no keystore (`*.jks`, `*.keystore`, `*.p12`), no `.env` and no `google-services.json`. `.env.example` holds only placeholder values (`api-staging.example.com`).
- One committed binary worth noting: `docs/redesign/real-device-validation/evidence/app-debug-94af77c7.apk` (a historical **debug** APK used as evidence). It is not a secret, but release policy may prefer APKs as release assets only.

## 2. Dependency vulnerabilities (OSV)

Method:
- The resolved dependency graph comes from GitHub's dependency graph. CI's `build-and-test` job submits it (Gradle dependency-submission), and it was exported as SPDX via `GET /repos/aresmaeily2/UCMAS/dependency-graph/sbom` (created 2026-12-13 13:27 +0330, 362 Maven packages + 5 GitHub Actions).
- Scanned with `osv-scanner 1.9.1 --sbom` against the OSV database on 2026-12-13.
- Dependabot alerts could not be read (`403 Resource not accessible by personal access token`).

Result: **18 package versions with known advisories.** They split into three groups.

### 2a. Shipped in the APK (runtime)

| Package | Version | Pulled in by | Advisory | Exploitability here |
|---|---|---|---|---|
| `com.google.guava:guava` | 32.1.3-android | `androidx.media3:media3-common:1.3.1` | GHSA-xxph-c9ww-hj94 (HIGH, CWE-502/770): CompactHashMap/CompactHashSet/MapMakerInternalMap **Java native deserialization** can trigger unbounded allocation. Fixed in 33.7.2-android. | **Low.** The app never uses Java native deserialization: no `ObjectInputStream` or `readObject` in `app/src/main` or `core-domain/src/main`. Persistence and export use kotlinx.serialization JSON. The app has no INTERNET permission, so it takes no untrusted serialized input. |

**Proposed fix (owner OK needed, separate PR):** add a constraint `implementation("com.google.guava:guava:33.7.2-android")`, or the newest `-android` release at fix time, or move to a media3 release that already depends on a fixed Guava. Then confirm with `./gradlew :app:dependencies --configuration debugRuntimeClasspath` and full CI.

### 2b. Build toolchain only (Android Gradle Plugin 8.4.2, Kotlin Gradle Plugin 1.9.24, lint, KSP/Room processor)

These run on the developer or CI machine during the build and are **not packaged into the APK**:

| Package | Version | Pulled in by (shortest path) | Advisories (OSV IDs) |
|---|---|---|---|
| `io.netty:netty-codec-http2` / `-codec-http` / `-codec` / `-common` / `-handler` / `-handler-proxy` | 4.1.93.Final | `io.grpc:grpc-netty:1.57.0` ← AGP 8.4.2 | 9 + 19 + 3 + 2 + 7 + 1 advisories (HTTP/2 rapid reset, request smuggling, zip-bomb DoS and others) |
| `org.bouncycastle:bcprov-jdk18on` / `bcpkix-jdk18on` | 1.77 | `com.android.tools:sdk-common:31.4.2` ← AGP | 10 + 2 |
| `org.bitbucket.b_c:jose4j` | 0.7.0 | `bundletool:1.15.6` ← AGP | 4 |
| `org.apache.commons:commons-compress` | 1.21 | `com.android.tools:repository:31.4.2` ← AGP | 2 |
| `commons-io:commons-io` | 2.13.0 | `databinding-compiler-common:8.4.2` ← AGP | 1 |
| `com.google.protobuf:protobuf-java` | 3.22.3 | `lint-checks:31.4.2` ← AGP lint | 1 |
| `org.jdom:jdom2` | 2.0.6 | `jetifier-processor:1.0.0-beta10` ← AGP | 1 (XXE) |
| `org.apache.httpcomponents:httpclient` | 4.5.6 | build classpath | 1 |
| `com.google.guava:guava` | 32.0.1-jre / 31.1-jre | AGP databinding / Room compiler processing (KSP) | 1 / 3 |
| `org.jetbrains.kotlin:kotlin-gradle-plugin` | 1.9.24 | root `build.gradle.kts` plugin | GHSA-r937-wjx7-w2jp (unsafe deserialization in the Kotlin build cache) |

Exposure:
- These matter only if the build machine processes hostile input: a malicious dependency, a poisoned build cache, or a network man-in-the-middle during dependency download.
- CI pins action SHAs and the Gradle wrapper checksum, and resolves only from `google()` and `mavenCentral()`.
- Risk: **low to moderate, supply-chain only.**

Proposed fix: one toolchain-upgrade PR (AGP 8.4.2 → current 8.x, Kotlin 1.9.24 → 2.x with the Compose compiler plugin, KSP to match). This is a larger change that needs a full CI cycle and owner OK. Do not combine it with feature work.

### 2c. Test-only

Robolectric 4.12.2 also depends on guava 32.1.3-android, covered by 2a. No other test-only advisories.

## 3. Other quick checks (static, no device)

- `AndroidManifest.xml`: `allowBackup="false"`. There is no `INTERNET` permission. Only the launcher activity is exported.
- `android.util.Log` calls in `app/src/main`: 6 calls (`Log.e`/`Log.w`), all with fixed messages plus a throwable. No child data is logged.
- Room DB is unencrypted. This is still an open owner decision (GAP G51).

## 4. What stays open

- G42: run secrets and dependency scans **in CI** (for example gitleaks plus `actions/dependency-review-action` on PRs, or OSV-Scanner on the submitted graph).
- G21/G51: MASVS-L1 mapping, DB encryption decision, external review.
- Toolchain upgrade (2b) and the Guava constraint (2a): need owner OK, each as its own PR.
- The PAT lacks Dependabot-alerts read, so GitHub's own alert list was not cross-checked.
