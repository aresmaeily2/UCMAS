# WS4 Report: Media3 lesson video, wooden abacus, Hana mascot, TTS fallback

- Generated: 2026-12-13, about 09:20 IRST.
- Branch: `feat/hana-media-abacus` (draft PR into `main`, not merged).
- Workflow: Android CI (id 399997494).
- Nothing was pushed to `main`, nothing was merged and no release was made.
- The two RTL ambiguities from issue #3 were not touched.

## Status per item

| Item | Status | Evidence |
|---|---|---|
| Media3 lesson video (offline, SHA-256-verified manifest, Persian WebVTT, honest "coming soon" state, corrupt-file refusal) | **VERIFIED** (emulator, API 30) | t01–t03 and t06 in `Ws4FeatureInstrumentedTest` pass in run #311. In t06 the real L0 720p video plays from `asset:///media/L0/...`: STATE_READY, isPlaying, first frame rendered to a real Surface, 54 decoded frames, position 3233 ms, no PlaybackException. The `fa` text track is selected and the first Persian cue arrives («سلام! من هانا هستم. ببین، این چرتکهٔ چوبی من است!»). See logcat line `WS4-PLAYBACK-REPORT` in the run #311 device-capture. JVM tests `MediaManifestTest` pass in build-and-test. |
| Wooden abacus look (walnut frame, bicone beads, light beam) | **VERIFIED** (emulator render plus the existing abacus touch, perf and target tests) | Run #311 screenshots `04-lesson-diagnostic.png` and `32-beadmove-settled-1.png` show the wooden soroban. AbacusTouchPathPerfTest, AbacusTouchTargetTest and AbacusTouchNonInteractiveTest are green. A visual sign-off by the owner or SME is still open. |
| Hana mascot (home, lesson intro, feedback, video empty state) | **VERIFIED** (emulator) | t04 renders every expression with a Persian content description starting «هانا». t01 shows Hana in the "coming soon" state. Run #311 screenshots `03-home.png`, `04-lesson-diagnostic.png` and `32-beadmove-settled-1.png` show Hana in place. |
| TTS fallback (visible Persian text when no Persian voice exists) | **VERIFIED** at component level (t05); end to end it is **IMPLEMENTED_NOT_VERIFIED** | t05 shows the existing fallback string, the gentle notice and the written form. The CI emulator has no TTS engine (`tts_availability.txt`: status=-1, engines=[]), so the voice is never available there. The full in-lesson flow on a physical phone without a Persian voice has not been watched by a person. |
| Tests | **VERIFIED** | Run #311: build-and-test passed (core-domain JVM, Android unit tests, lintDebug, assembleDebug). Instrumentation reported `OK (24 tests)` (23 before plus the new t06), with INSTRUMENTATION_TESTS_OK, SCREENSHOTS_OK (>=10), NO_DUPLICATE_SCREENSHOTS, PERF_REPORT_OK and AUDIO_PROBE_REPORT_OK. No existing test was changed and no `continue-on-error` was added. |
| Bundled lesson videos L0–L5 (720p, Persian VTT, thumbnail) | **VERIFIED** | 18 files under `app/src/main/assets/media/L0..L5/`. The manifest copy replaces the 107-byte placeholder. Every SHA-256 was re-verified against the bundled bytes. The run #311 APK lists each `.mp4` as `Stored` (0% compression), so `noCompress` works. No 1080p masters were bundled. |

## What WS4-final changed (commit `42384e83d7ccf50098288da1711d47a790af1d38`)

- **`app/src/main/assets/media/`**
  - Contains the L0–L5 `*_720p.mp4` (4.45–5.99 MB each), `*.fa.vtt` and `*_thumb.webp` files, taken from `video-factory/out/`.
  - `media-manifest.json` is a derived copy of `video-factory/media-manifest.json` (assetVersion 1.0.0):
    - paths are rewritten from `out/Lx/...` to `Lx/...`;
    - each lesson keeps only the `mobile` variant, the Persian WebVTT track and the thumbnail;
    - `master`, SRT and transcript entries are dropped because those files are not bundled;
    - the SHA-256 values are unchanged from the factory.
  - A `bundledFrom` key records the provenance.
- **`app/build.gradle.kts`:** `androidResources { noCompress += listOf("mp4") }`.
- **`LessonVideoScreen.kt`:** the MediaItem and track-preference setup moved into `lessonMediaItem()` and `applyLessonTrackPreferences()`. Behaviour is unchanged. The device test uses these functions so it plays the screen's exact configuration.
- **`Ws4FeatureInstrumentedTest.t06_bundledL0Video_playsOfflineFromAssets_withPersianSubtitles`:**
  - Resolves L0 through `LessonMediaRepository`, so the checksum is verified.
  - Plays with ExoPlayer into an `ImageReader` surface, with audio on and volume 0.
  - Asserts all of the following:
    - READY and isPlaying;
    - the first frame is rendered and frames are decoded;
    - playback passes 2 s or more;
    - a supported AAC audio track and a selected video track;
    - a selected `fa` text track and Persian cues;
    - no error.
  - It is added to the class that CI already runs, so the workflow file is unchanged.
- **`docs/MEDIA-MANIFEST.md`:** updated for the bundled layout.

## Commits on `feat/hana-media-abacus` (WS4)

| SHA | Subject |
|---|---|
| `7af04c766dd2874936ed3c9a5f0b8021fcbc45fb` | feat(media): Media3 offline lesson video with SHA-256 verified manifest |
| `d51398c60b12f928199c0a0248b0fbe92c7aeda6` | feat(abacus): wooden soroban look |
| `a2e27b8db03baf886009bdba69bbb39c18211fba` | feat(hana): Hana mascot in home, lesson intro, feedback and video empty state |
| `30b4a5a9e0ca29cfd778281cde22fa96f34a36c1` | feat(tts): visible Persian fallback when no Persian TTS voice is available |
| `98d8cd5e8c9f6d40baf979607ab6a2776e09c174` | test(ws4): manifest/checksum, voice status, Hana mapping + instrumentation |
| `95bee2968d223926b09dd81d707d858a9b8380bb` | fix(lesson): do not surface coroutine cancellation as a content-load error |
| `7b51c92a5e99929812b75c5378b61d2cfb220561` | feat(media): align manifest schema with video-factory/media-manifest.json |
| `42384e83d7ccf50098288da1711d47a790af1d38` | feat(media): bundle real L0-L5 lesson videos for fully offline playback |
| (this report) | docs(ws4): WS4 report |

The branch is based on `dc631c5288c27757025c8db383bebb5672a0b0a2`, the head of PR #4 (`fix/ci-exit-dialog-tests`, not merged yet). Until PR #4 merges, the WS4 PR into `main` also shows PR #4's two commits.

## CI runs

| Run | id | Event | Head | build-and-test | instrumentation |
|---|---|---|---|---|---|
| #308 | 48977351656 | push | `98d8cd5` | success | **failure**: 23 tests, 1 failure, `P0R2InstrumentedTest.a01` (known pre-existing keyboard flake) |
| #309 | 48978994501 | workflow_dispatch (re-run) | `98d8cd5` | success | success, `OK (23 tests)` |
| #310 | 48980736165 | push | `7b51c92` | success | success |
| #311 | 49071551595 | push | `42384e8` | success | success, `OK (24 tests)` |

The report commit itself triggers one more push run. Its result is given in the PR.

## APK size (debug APK from the CI artifact)

| | Bytes | MB |
|---|---|---|
| Before (run #310, `7b51c92`, placeholder manifest) | 12,682,905 | 12.1 MiB |
| After (run #311, `42384e8`, 6 × 720p bundled) | 43,694,113 | 41.7 MiB |
| Delta | +31,011,208 | +29.6 MiB (videos 30.6 MB stored uncompressed, plus thumbnails and VTT) |

## Risks and open decisions

1. **Keyboard flake (pre-existing).** `P0R2InstrumentedTest.a01` failed once in #308 and passed on re-run in #309. It did not appear in #310 or #311. It is not caused by WS4 and is not fixed here.
2. **APK size.** Bundling the videos puts the debug APK at about 42 MiB, and every new lesson adds about 5 MB. Later options are Play Asset Delivery (install-time or fast-follow pack) or a CDN plus download manager writing to `filesDir/media/`. The repository already prefers `filesDir/media` over assets, so the code path exists. The app has no INTERNET permission today, so a download option changes the privacy posture. **Owner decision.**
3. **Release build is not minified** (`isMinifyEnabled = false`). This was true before WS4 and is unchanged.
4. **Hana images are app-only**, per parent consent. They must not be reused outside the app (store listing, marketing, social) without new consent.
5. **Narration is TTS** (Microsoft Edge neural `fa-IR-DilaraNeural`, rate -6%). It still needs a listen by a native speaker or SME before release.
6. **Disclaimer line contains the Latin word "UCMAS".** The on-screen disclaimer in every video frame and in the transcripts reads «محتوای آموزشی مستقل — غیررسمی و غیروابسته به UCMAS». The bundled manifest's `contentLabel` also says "not official UCMAS content". Whether to keep it in Latin or write it in Persian script is an **owner decision**. Changing it means re-rendering all six lessons and refreshing the bundled files and checksums.
7. Playback coverage gap:
   - t06 proves decode, A/V track selection and Persian cue delivery from the bundled assets.
   - It renders into an `ImageReader`, not `PlayerView`.
   - On-screen subtitle drawing inside `LessonVideoScreen`, and playback on a physical phone, have not been checked by a person.
8. `SHA256SUMS.txt` at the repo root was not regenerated for the files changed in WS4. Earlier WS4 commits did not regenerate it either, and no test checks it. Regenerate it before release if the owner relies on it.

## Rollback

- Revert `42384e8` to remove the bundled videos. The revert also restores the empty placeholder manifest (`"assetVersion":"0-empty","lessons":[]`), so every lesson goes back to the honest «ویدئوی این درس به‌زودی» state. No code depends on the bundled files.
- To drop all of WS4, close the draft PR. Nothing is on `main`.

## Media update 2026-12-13 (owner pronunciation pass)

- All six bundled 720p lessons, their VTT files and their thumbnails were re-voiced and refreshed from the video factory, along with the app manifest (sha256 recomputed) and the test copy of the manifest.
- **Owner corrections now in the narration:**
  - «چرتکه» and «مهره» use the owner's pick, sample 4.
  - «ده‌تایی» is read as dah-tāyi.
  - «عدد» and its forms are read 'adad, with a clear final d. The plural is no longer heard as «عطا».
- Every narration token is sent to TTS exactly as in the owner-approved 233-word list. The video-factory audit passes, with 0 mismatches.
- Factory QC: 126/126 checks pass, loudness is −16 ± 0.1 LUFS, and all 12 files decode cleanly. Whisper STT over 95 sentences scored a mean similarity of 0.989.
- Subtitles use normal orthography: no vowel marks and no extra ZWNJ.
