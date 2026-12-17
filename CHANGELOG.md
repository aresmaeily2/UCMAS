# CHANGELOG

قالب بر پایه [Keep a Changelog](https://keepachangelog.com/)؛ نسخه‌گذاری SemVer پس از نخستین انتشار عمومی (هنوز هیچ Release رسمی منتشر نشده است).



## [Unreleased] — دستور مالک 5d15f8ba (۲۰۲۶-۱۲-۱۷)
- واژهٔ «کودک» در همهٔ متن‌های خطاب و گزارش‌های اپ با «هانا» جایگزین شد (strings.xml، نام پیش‌فرض پروفایل، گزارش دوره‌ای).
- چرتکه (پیش‌نمایش ea01ea5b): مهرهٔ دوکی باریک مثل مرجع هانا، چوب و مهرهٔ قهوه‌ای سوخته براق، قاب باریک‌تر؛ لمس با ناحیهٔ کل میله و انتخاب نزدیک‌ترین مهره.
- چرتکه: هندسه و رنگ از چرتکهٔ فیلم‌های تأییدشده؛ چهار مهرهٔ زمینی در حالت استراحت کاملاً به هم چسبیده‌اند؛ اسلات لمس هر مهره هم‌ارتفاع مهره (کف ۴۸dp) و همراه آن حرکت می‌کند، بدون هم‌پوشانی.

## [Unreleased] — 2026-12-16 (branch feat/studio-presets-docs-sync)
### Fixed
- Abacus Studio preset buttons no longer wrap «۳ +» and «۴» onto two lines on 320–393 dp screens: compact one-line chips with the same expression format as lessons («۱۲ + ۹») and a TalkBack reading with words («۱۲ به‌علاوهٔ ۹»). StudioPresetLabelTest.
### Changed
- G11: first golden baseline (8 Roborazzi images) committed from the CI render with app/src/test/golden/REQUIRED; CI now verifies with zero tolerance.
- Reports synced to main 630c699 (FINAL-ACCEPTANCE, RELEASE-REPORT, GAP-MATRIX: G10 → IMPLEMENTED_NOT_VERIFIED, G14 → IMPLEMENTED_NOT_VERIFIED with bundled voice).

## [Unreleased] — 2026-12-16 (branch feat/films-approved-pronunciation)
### Changed
- Owner a8e6615e / de0ce2dc / 11406df2: all eight lesson films (L0–L7) re-rendered from the owner-approved word list (239 words with full اعراب from Dehkhoda/Moein/Amid, 26 numerals) and the reviewed sentence list (120 sentences); operators are spoken «به‌علاوهٔ» / «منهای», symbols only appear in on-screen equations, ezafe kasra written into the narration. Bundled as 480p (854×480 H.264 Main CRF 26 + AAC) encoded from the 1080p masters; media-manifest.json and ASSET-CATALOG.json carry the new SHA-256 and `derivedFrom`. docs/content/NARRATION-PRONUNCIATION.md, the approved xlsx and the STT check are in docs/content/.
- 219 of 624 bundled Dilara clips re-voiced with the same rules (written ezafe, «۱ یعنی درست» instead of a spoken «=»); keys unchanged.

## [Unreleased] — 2026-12-16 (branch feat/lessons-l6-l7)
### Added
- Owner directive b4826a3d item 5: lessons L6 «مرور جمع و تفریق» (lesson_l6_v1) and L7 «چرتکه در ذهن من» (lesson_l7_v1) — objective, worked example, five exercises (guided + independent) and two CPA concepts each, so every station of the path now opens a real lesson instead of «not yet published». Answer keys and bead states follow the curriculum validator rules; content status stays PILOT_READY_PENDING_FINAL_SME_SIGN_OFF.
- Lesson films for L6 and L7 rendered with the same factory (Dilara voice, owner lexicon, procedural abacus, Persian WebVTT), bundled as 480p with SHA-256 in media-manifest.json and ASSET-CATALOG.json (approval: PENDING_OWNER_REVIEW). Hana reuses the approved L4/L2 looks; no new character art.
- 33 new bundled Dilara clips for the L6/L7 lesson texts (624 total); SME-REVIEW-PACK regenerated. Media, Ws4 t02 and HomeMenu m02 tests now cover all eight lessons.

## [Unreleased] — 2026-12-16 (branch chore/g41-g40-lint-locks)
### Changed
- G40: Gradle dependency locking for every configuration of app and core-domain (dependencyLocking { lockAllConfigurations() }). CI writes lockfiles only when none are committed and uploads them with the resolved dependency trees (artifact gradle-locks); once committed, any version drift fails resolution. docs/reports/DEPENDENCY-LOCKING.md.
- G41: lint fixes (primitive state holders, modifier parameter order, localeConfig targetApi, seven unused strings removed) and tools/ci/lint_gate.py in Android CI: any lint error, any warning not in governance/LINT-ALLOWLIST.json (each entry with severity, reason, owner, removal condition) and any stale entry fail the build.

## [Unreleased] — 2026-12-16 (branch feat/home-menu-films-mode)
### Added
- Owner directive b4826a3d items 1, 2, 6: redesigned Home menu. «با کدام چرتکه تمرین می‌کنی؟» offers a clear choice between the virtual (on-screen) and the physical abacus, each with its own start button; the choice is saved on the device (AbacusModePrefs) and announced as selected to TalkBack. «همهٔ بخش‌ها» is a six-tile grid (lessons/adventure path, educational films, abacus studio, my progress, settings, parent area), each tile a real button ≥ 96 dp tall.
- New «فیلم‌های آموزشی» screen (AppScreen.Films): every bundled lesson film with thumbnail and duration, played offline in the same SHA-256-verified player with Persian subtitles; back returns to the list, then Home.
- New «پیشرفت من» screen (AppScreen.Progress): stats, growth path and badges from Room.
- HomeMenuInstrumentedTest (m01 every tile opens its screen and back returns home, m02 films list all six lessons and L0 plays, m03 abacus choice persists across recreate); AppNavViewModelTest covers the new screens.

## [Unreleased] — 2026-12-16 (branch feat/films-480p-bundled)
### Changed
- Owner directive b4826a3d item 3: the six bundled lesson films are now 480p (854×480, H.264 Main + AAC, durations unchanged) transcodes of the approved 720p renders; bundled video drops from ≈ 30 MB to ≈ 12 MB. media-manifest.json and governance/ASSET-CATALOG.json carry the new SHA-256 plus `derivedFrom` (720p source SHA-256). Playback stays offline from assets with SHA-256 verification; Ws4FeatureInstrumentedTest t06 now asserts the 480p file is the one played. No INTERNET permission.

## [Unreleased] — 2026-12-15 (branch feat/g11-golden-roborazzi)
### Added
- G11 ADR-18: Roborazzi 1.11.0 golden pixel-diff on the JVM (Robolectric native graphics), Paparazzi rejected with reasons. GoldenScreensTest covers RTL text, abacus, lesson panel with Hana hint, CPA card and the five picture models, studio, High Contrast light and dark. CI verifies with zero tolerance once a reviewed baseline is committed; records for review when none is; tools/ci/golden_guard.py stops silent baseline removal.

## [Unreleased] — 2026-12-15 (branch feat/g33-g38-g10-ui-tests)
### Added
- G33 FaultInjectionInstrumentedTest: Room failures injected behind a DAO proxy for root profile load, Home summary, Journey (real navigation), parent dashboard, period report and lesson; Persian error + retry, never fake onboarding, never a delete call, lesson retry recovers.
- G38 VideoLifecycleInstrumentedTest (real ExoPlayer, bundled media): play/pause, rotation via state restoration keeps position and does not autoplay, background pauses, leaving releases the player, exactly one live player, Persian subtitles selected and toggled, Persian error without a player. LessonVideoScreen now keeps the playback position across recreation (rememberSaveable) and counts live players (LessonPlayerRegistry). Playback speed untouched (D8).
- G10 TalkBackSemanticsInstrumentedTest: logical reading order for Persian, mixed Persian/Latin, math and digits; every bead has place, value and state; studio controls named and clickable with play state; CPA stage bar → concept → prompt, no answer spoken before the child responds; High Contrast switch is one Switch with title and state.

## [Unreleased] — 2026-12-15 (branch feat/g26-g34-cpa-help)
### Added
- G26: PlacementPolicy (low-anxiety placement, used by LessonViewModel with unchanged behaviour), AdaptiveExplainer (why the next item was chosen), AdaptiveLearnerProfilesTest (weak/medium/strong children over six sessions), PlacementPolicyTest.
- G34: governance/ASSET-CATALOG.json (28 assets) and tools/ci/asset_qa.py + test_asset_qa.py in Quality Gates.
- G23: respectful help after two wrong CPA answers (no digits, never the answer); CpaHelpAndAnswerKeyTest.

## [Unreleased] — 2026-12-15 (main b259837)
### Changed
- PRs #14 → #18 merged in the required order with merge commits (ed16edd, ed12382, f4720cc, 07711af, b259837); Android CI and Quality Gates green on every resulting main SHA.
- Docs synced to main b259837: FINAL-ACCEPTANCE (G23/G55/G57 no longer NOT_STARTED; G22/G27/FR-14 evidence and limits), REAL-DEVICE-VALIDATION (target APK from main b259837; rows 20–23 added), RELEASE-REPORT (no signed APK/AAB exists), SECURITY-REVIEW (OSV is not a substitute for Dependency Review; MASVS map is internal only; G51 review table), MASVS-L1-MAPPING baseline, ADR-17 status split, GAP G24 (asset approval only) / G26 (162 domain tests re-run) / G55 (five parts).
- No signed artifact, no release, no tag.


## [Unreleased] — 2026-12-14 (branch feat/cpa-pictorial, stacked on PR #17)
### Added
- G23 Concrete → Pictorial → Abstract: curriculum schemaVersion 2 with 12 concepts (2 per lesson), five Compose-drawn picture models, validated at app load and in tests; lesson card with a visible 3-stage bar; the answer is never shown before the child responds; skip after two wrong tries.
- docs/education/CPA-CONTENT-MAP.md; SME pack now includes the CPA content.

## [Unreleased] — 2026-12-14 (branch feat/abacus-studio, stacked on PR #16)
### Added
- G55 Abacus Studio (ADR-17): step-by-step bead moves from AbacusEngine with before/after values, play/pause, replay, reset, tilt/rotate and zoom within bounds, simple 2D view, TalkBack description; opened from Home.
- AbacusStudioTest (JVM) and AbacusStudioInstrumentedTest (emulator, 4 widths).

## [Unreleased] — 2026-12-14 (branch feat/high-contrast-mode, stacked on PR #15)
### Added
- High Contrast mode: parent-only switch in the dashboard; overrides the child's theme on every screen; light palette, plus a new dark palette when the phone is in dark mode; persisted on the device.
- HighContrastThemeTest (WCAG ratios for every important pair) and HighContrastInstrumentedTest (2 palettes × 4 widths × 2 font scales, 16 renders).

## [Unreleased] — 2026-12-14 (branch feat/owner-decision-packs, stacked on PR #14)
### Added
- docs/reports/OWNER-DECISIONS-2026-12.md: D1 targetSdk 36 compatibility, D2 DB encryption, D3 L1 READ items, D4 Issue #3, D5 English UCMAS, D6 Download Manager (bundle vs PAD vs CDN), D7 media size, D8 playback speed, D9 version.
- docs/security/MASVS-L1-MAPPING.md (internal mapping, not an independent audit), docs/education/SME-REVIEW-PACK.md (generated by tools/content/gen_sme_pack.py), docs/education/CHILD-PILOT-PROTOCOL.md, docs/testing/REAL-DEVICE-TEST-PACK.md.
- Issue3OptionsGalleryTest: renders Issue #3 option A (LRI/PDI) and option B (current) to PNG for the owner; app behaviour unchanged.

## [Unreleased] — 2026-12-14 (branch feat/p1-hint-reminder-report)
### Added
- G22 Hana hint ladder by error type: 9 categories × 4 levels (short → detailed → worked isomorphic example → similar item); the answer is never shown at levels 1–2.
- G27 weekly and monthly parent reports from real attempts (minutes, sessions, active days, streak, accuracy, independent rate, change vs previous period, per-skill mastery) with text sharing.
- FR-14 daily practice reminder, parent-only (behind PIN): WorkManager unique work, one notification per day, POST_NOTIFICATIONS on Android 13+, no child name on the lock screen.
- FR-10: the parent dashboard states that cloud sync is off and data stays on the phone.
- RtlGalleryInstrumentedTest: 8 RTL renders (4 widths × 2 font scales) with overflow and touch-target checks.
### Fixed (audit 2026-12-14)
- SHA256SUMS.txt regenerated over every tracked file; the SHA-256 gate now runs on every push/PR in Quality Gates (it ran only in release.yml) with a 5-case negative self-test.
- Reminder window is one rule (07:00 and 20:30 allowed, 06:59 and 20:31 rejected); stored out-of-window values are clamped on load; timezone/clock changes reschedule; DST-aware delay.
- Hana hint level 3 never solves the child's own item when no isomorphic example exists; isomorphic search covers 3-digit items.
### Fixed
- Accessibility: switch rows (settings, reminder) are a single toggleable control with a ≥48dp target (the bare Switch was 52×32dp).
- A level-1 hint for "build 5" mentioned "5"; hints now fall back to number-free wording whenever the answer digit would appear.

## [Unreleased] — 2026-12-13
### Fixed
- Curriculum P0: ex_l1_1 now builds 7 as upper bead + 2 lower beads (5 + 2 = 7); L5 worked example (11 − 4) rewritten step by step; L2 step 1 wording (PR #12).
- Screen states: loading/error/retry on root, Journey, Parent dashboard, Home, Lesson; no fallback to onboarding on a DB read error (PR #8).
- Guava forced to 33.8.0-android (GHSA-xxph-c9ww-hj94) (PR #9).
### Added
- CurriculumValidator executes structured bead states on AbacusEngine and checks written equations and bead claims (PR #12).
- Quality Gates workflow (gitleaks, OSV, RTL guard, media manifest, release APK/AAB, aapt2, bundletool) and draft-only release.yml signed from GitHub Secrets (PR #10).
- Explicit artifact-upload outcome reporting in Android CI (PR #13).
- Reports: FINAL-ACCEPTANCE-REPORT, CURRICULUM-CONTENT-AUDIT, REAL-DEVICE-VALIDATION, RELEASE-REPORT, SECURITY-REVIEW §6; GAP-MATRIX 56 rows.

## [Unreleased] — `main` @ `8f675eb` (۲۰۲۶-۱۲-۱۳)

### Merged (با تأیید صریح مالک)
- PR #4 `fix/ci-exit-dialog-tests` → merge commit `8630ece`: آزمون‌های instrumentation دیالوگ تأیید خروج درس را صریحاً تأیید می‌کنند (`SessionTestSupport`)، `failWithTreeDump` هر Throwable را می‌گیرد، concurrency و نگهداری ۳روزهٔ آرتیفکت در workflow.
- PR #5 `feat/hana-media-abacus` → merge commit `8f675eb`: پخش آفلاین Media3 با مانیفست رسانهٔ SHA-256، شش ویدئوی درس L0–L5 (720p، زیرنویس WebVTT فارسی، تلفظ تأییدشدهٔ مالک)، ظاهر چرتکهٔ چوبی، ماسکات هانا، پیام نوشتاری هنگام نبود گویندهٔ فارسی؛ ۲۴ آزمون instrumentation.

### Docs / hygiene (شاخهٔ `chore/docs-hygiene`)
- بازتولید `SHA256SUMS.txt` ریشه روی همهٔ فایل‌های ردیابی‌شده (به‌جز خودش) — پیش‌تر ۲۵ مدخل FAILED و ۸۸ فایل ردیابی‌شده در مانیفست نبود.
- به‌روزرسانی STATUS / FINAL-ACCEPTANCE / FINAL-CLOSEOUT: main دیگر `83342ff` نیست.
- `baseline/GAP-MATRIX.csv` (وضعیت‌های VERIFIED / IMPLEMENTED_NOT_VERIFIED / BLOCKED پس از PR #4/#5) و `baseline/SECURITY-SCAN.md` (gitleaks: صفر یافته؛ OSV: یک advisory زمان‌اجرا با بهره‌پذیری پایین + ۱۷ مورد فقط زنجیرهٔ build).

## [Pre-merge history] — شاخه `feat/ucmas-abacus-mvp` (PR #2)

### اعتبارسنجی نهایی مأموریت اصلاح/اعتبارسنجی (۲۰۲۶-۱۱-۱۲)

#### Verified
- رفع و راستی‌آزمایی خطای کامپایل `#275` (`P0R2InstrumentedTest.kt:247:50 Returns are not allowed…`) در `100aacd` — کامپایل androidTest و کل مجموعهٔ ۱۸تایی از `#279` به بعد در **پنج اجرای متوالی سبز attempt 1** (#279 `02ab1a6` · #281 `565a17d` · #283 `900b0c5` · #285 `c2aa8f2` · #287 `861f593` — SHA نهایی)؛ راستی‌آزمایی مستقل گیت‌ها با grep روی لاگ خام هر اجرا در [`docs/reports/evidence/final-validation-2026-11-12/`](docs/reports/evidence/final-validation-2026-11-12/README.md).
- اثبات «تست‌ها رفتار واقعی اپ را می‌سنجند»: SUBMIT-TRACE `received==stateTyped` (#273) ناهم‌خوانی بازخورد/ورودی را به اسنپ‌شات کهنهٔ UiAutomator و کلیک مضاعفِ تست نسبت داد؛ رفع در تست (`85a9d7d`/`100aacd` خواندن تازهٔ semantics + پاک‌کردن/تایپ مجدد یکتا)، بدون حذف/تضعیف assertion (۶۸→۶۸ ثابت، صفر @Ignore).
- README/STATUS/گزارش مأموریت به‌روز شد: [`docs/reports/MISSION-VALIDATION-REPORT-2026-11-12.md`](docs/reports/MISSION-VALIDATION-REPORT-2026-11-12.md) — تفکیک سه‌گانهٔ تست/CI/artifact و معیارهای پذیرش ۱۳گانه.

#### Known issues (صادقانه)
- آرتیفکت‌های #279…#287 ذخیره نشدند — در هر اجرا ۵ گام آپلود با پیام صریح `Artifact storage quota has been hit` شکست خوردند؛ `continue-on-error` فقط روی گام‌های آپلود است و step-conclusion «success» آن گام‌ها «موفقیت آپلود» نیست (شفاف‌سازی در گزارش مأموریت §۱۱). شواهد تست در لاگ‌ها و بستهٔ متعهدشدهٔ بالا با هش نگه‌داری می‌شود.
- تگ `v0.1.0-mvp-audit` و Release هم‌نام (مورخ ۲۰۲۶-۱۰-۲۹) میراث پیش از این مأموریت‌اند؛ در این مأموریت هیچ Release/Tag جدیدی ساخته نشد و آن‌ها دست‌نخورده ماندند.

### UCMAS-P1-CLOSEOUT (۲۰۲۶-۱۱-۱۲)

#### Added
- شواهد متنی متعهدشدهٔ CI: بستهٔ `docs/reports/evidence/run-265-closeout/` — لاگ کامل attempt 1 (قرمز flaky) و attempt 2 (سبز `OK (18 tests)`) از Run #265 روی `2fef487` + لاگ build-and-test Run #266 + لاگ Run #263 (شواهد flaky خانوادهٔ P0R2) + ۴ گزیدهٔ متمرکز + هش SHA256؛ انطباق بایت‌به‌بایت با دانلود تازهٔ API گیت‌هاب تأیید شد.
- `docs/testing/FINAL-CI-EVIDENCE.md` — حکم ۱۸/۱۸ از لاگ اصلی، وضعیت مستقل هر دو Job، ۷ رخداد خطای صریح quota، اثر `continue-on-error`، و تفکیک سه‌گانهٔ الزامی (تست موفق ≠ CI موفق ≠ artifact ذخیره‌شده).
- `docs/testing/FLAKY-TEST-REGISTER.md` — ثبت‌نام flaky با قاعدهٔ «کد یکسان، سبز و قرمز»: F-1 (t05 تک‌رخداد)، F-2 (خانوادهٔ a01/a02/d01/e01)، F-3 (t01/t02 هندسی — FIXED)؛ به‌همراه رخدادهای غیر-flaky (#251 کرش تک‌رخداد، #253 رگرسیون کامپایل).
- `docs/quality/OPEN-ITEMS-REGISTER.md` — تعیین تکلیف موارد باز: Room `4.json` (BLOCKED — تولید نیازمند build واقعی؛ پوشش زمان‌اجرا با تست مهاجرت CI)، یادداشت‌های کالیبراسیون (ACCEPTED RISK — L-13/PILOT-01)، flaky (ACCEPTED RISK/FIXED)، خلاصهٔ موارد مالکیتی.
- `governance/STATUS/FINAL-CLOSEOUT.md` + `governance/AUDIT/FINAL-REPOSITORY-AUDIT.md` — بستن مأموریت با پذیرش مستقل.

#### Verified
- CI نهایی: Run #265 (push، `2fef487`) — هر دو Job موفق؛ instrumentation ۱۸/۱۸ + ۴۲ اسکرین‌شات واقعی بدون تکرار md5 + گزارش کارایی + پروب صوت اطلاعاتی. Run #266 (pull_request، همان SHA) — build-and-test موفق (`:core-domain:test`، `:app:testDebugUnitTest`، `:app:lintDebug`، `:app:assembleDebug`).
- ساختار: ممیزی ماشینی ۵۴ فایل Markdown / ۶۲ لینک نسبی — صفر شکسته؛ ۲۴۳ فایل ردیابی‌شده — صفر فایل حساس (کلید/keystore/.env/APK)؛ مانیفست `SHA256SUMS.txt` بازتولید و self-verify شد.

#### Known issues (صادقانه)
- آرتیفکت‌های Runهای #265/#266 ذخیره نشدند (۵ گام آپلود با پیام صریح `Artifact storage quota has been hit` شکست خوردند)؛ جبران: لاگ‌ها و گزیده‌های حکم متعهدشده در ریپو با هش.
- Room schema export نسخهٔ ۴ (`app/schemas/.../4.json`) هنوز تولید/کامیت نشده — مهاجرت‌های ۱→۴ زمان‌اجرا در CI با Robolectric سبز هستند.

### بلوک اول P1 — P1-BLOCK-01 (۲۰۲۶-۱۱-۱۰ تا ۲۰۲۶-۱۱-۱۱)

#### Added
- لایه لمس مستقل مهره‌ها با کف ۴۸dp (تفکیک اندازه بصری/تعاملی، بدون هم‌پوشانی، حالت غیرتعاملی بدون هدف مرده) — `6dac25e`.
- مجموعه آزمون هدف لمس: هندسه ۴۸dp/هم‌پوشانی/درون‌دید در ۴ اندازه واقعی صفحه + درستی مقدار + تاب‌آوری تپ سریع + قرارداد غیرتعاملی + گزارش ماشین‌خوان مرزها — `8f3892b`.
- مستندات آموزشی/کیفی بلوک: ماتریس اعتبارسنجی ۸ محوری ۶ درس، ممیزی تنوع تمرین، طراحی ژنراتور، ممیزی هدف لمس، حسابرسی ازسرگیری.
- بازسازی مخزن: دسته‌بندی اسناد بر اساس معنا (audit/security/testing/product/curriculum/quality/release/adr/reports)، دارایی‌های طراحی به `assets/`، README/CONTRIBUTING/SECURITY/CHANGELOG و قالب‌های issue/PR.

#### Changed
- ژنراتور بانک تمرین (P1-2): ۱۴۵ `variantId` متمایز (کمینه ۴ به‌ازای هر قالب×مهارت)، تکرار یکسان سراسری ۳۳٫۲٪ → ۷٫۴٪ (درون‌درس ≤۸٫۳٪)، دشواری ۵سطحی واقعی از پارامترهای تمرین (جایگزین `index%3` تزئینی)، ۴ واریانت معنایی شنیداری/سرعتی/تشخیص‌خطا/مستقیم برای هر مهارت — `14dd54a`.
- نگهبان شواهد دستگاه: چاپ نام فایل‌های هم‌md5 در شکست تکرار اسکرین‌شات؛ خطوط شناسه‌دار آزمون‌های شکسته در لاگ؛ آرشیو کامل stdout در device-capture — `b515d1a`، `95186a7`، `8f3892b`.
- نگهداری artifactهای CI به ۱۴ روز محدود شد (پاسخ به پرشدن سهمیه ذخیره‌سازی حساب؛ شواهد موجود حذف نشد).

#### Known issues (صادقانه)
- CI روی تازه‌ترین SHAها قرمز است: سهمیه artifact حساب پر شده (خطای زیرساختی) + ۳ شکست flaky instrumentation در حال ریشه‌یابی با تشخیص ارتقایافته.
- کیفیت گوینده فارسی TTS روی دستگاه فیزیکی سنجیده نشده (شبیه‌ساز CI سرویس TTS ندارد).

### P0-R2 — گیت کیفیت P0 (۲۰۲۶-۱۱-۰۷، `cc4f5e2`)

- CI سبز کامل: runs #193/#194 (روی `51b86ac`) و #195/#196 (روی `cc4f5e2`) — ۱۳/۱۳ instrumentation + ۳۸ اسکرین‌شات واقعی بدون تکرار md5 + تست‌های واحد سبز.
- ریشه‌یابی و رفع فروپاشی هدف لمسی در ۴۸۰×۸۰۰ (AbacusFitArea v2)، کلیک‌های خاموشِ نود زیر فولد (fix8m)، گاردهای صداقت شواهد.
- پین والد با PBKDF2 و مهاجرت شفاف؛ خروجی JSON و حذف تراکنشی کامل (FR-12).
- بازطراحی هویت بصری P0: ۶ تم، Design System توکن‌محور، ماسکات «مهره»، فونت‌های Vazirmatn/Lalezar.
