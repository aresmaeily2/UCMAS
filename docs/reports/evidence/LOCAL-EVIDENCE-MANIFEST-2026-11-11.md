# LOCAL EVIDENCE MANIFEST — 2026-11-11

Purpose: preserve checksums of evidence that exists **only locally** (heavy binaries not suited for git),
so it can be verified/reproduced later even after GitHub Actions artifact cleanup freed storage quota.

## 1. Transferred to the repository in this commit (text evidence)

```
?? docs/reports/FINAL-STABILIZATION-REPORT-2026-10-31.md
?? docs/reports/UCMAS-FINAL-REPORT.md
?? docs/reports/evidence/rtl-math-owner-review-2026-11-01/
?? docs/reports/evidence/run-107-package-meta/
?? docs/reports/evidence/run-157-capture-reports/
```

## 2. Local-only evidence (SHA256, kept on the work machine, NOT pushed as binaries)

### Artifact backup (GitHub Actions, runs #193-196 @cc4f5e2-era, downloaded before quota cleanup)
Root: `/home/z/my-project/work/ci-evidence/artifact-backup-2026-11-11`

| SHA256 | size | path |
|---|---|---|
| `2b7bac5e1570a457…` | 18596 | `raw/13584639907_test-results.zip` |
| `0753b0147bf4d7ef…` | 9156535 | `raw/13584659916_app-debug-apk.zip` |
| `c0d6c28015704846…` | 9894218 | `raw/13584723821_device-capture.zip` |
| `2ed19538d8a6d880…` | 538 | `raw/13584803508_instrumentation-results.zip` |
| `dd6a54f8b032bd98…` | 28870 | `raw/13584958268_lint-report.zip` |
| `d24488223ed8d3c7…` | 28870 | `raw/13585088188_lint-report.zip` |
| `fc79692dc17b29d3…` | 9156374 | `raw/13585088193_app-debug-apk.zip` |
| `68e9f7b835a2cdbd…` | 18612 | `raw/13585217721_test-results.zip` |
| `7784614179115224…` | 9156450 | `raw/13585466110_app-debug-apk.zip` |
| `ad43b715602f8997…` | 539 | `raw/13585489841_instrumentation-results.zip` |
| `ac8a8fceb97bb1e6…` | 28870 | `raw/13585706507_lint-report.zip` |
| `9a9c10a9d939a339…` | 18612 | `raw/13585766267_test-results.zip` |
| `07e47e06f7cf8b38…` | 9864534 | `raw/13586021934_device-capture.zip` |
| `dd1b3ec8086d8fc5…` | 9156635 | `raw/13586295277_app-debug-apk.zip` |
| `c9253dd20fc6121a…` | 18631 | `raw/13586330150_test-results.zip` |
| `bd06450a7a5015fd…` | 28870 | `raw/13586375093_lint-report.zip` |
| `790e5d8f7ddbeef7…` | 143520 | `extracted/13584958268_lint-report/lint-results-debug.html` |
| `3420981e71e06c3f…` | 28256 | `extracted/13584958268_lint-report/lint-results-debug.xml` |
| `ac1037d2d9121630…` | 80 | `extracted/13586021934_device-capture/device-capture-audio-probe-stdout.txt` |
| `d6d8e8432a38a033…` | 171 | `extracted/13586021934_device-capture/device-metadata.txt` |
| `c04627e8c7387a37…` | 4698516 | `extracted/13586021934_device-capture/logcat-full.txt` |
| `0860e1f7cafee13f…` | 408 | `extracted/13586021934_device-capture/reports/abacus_touch_path_emulator.txt` |
| `5311e383b5352e96…` | 271 | `extracted/13586021934_device-capture/reports/tts_availability.txt` |
| `2bfdb64c83c45554…` | 315998 | `extracted/13586021934_device-capture/screenshots/01-onboarding.png` |
| `f8785582181b1244…` | 325648 | `extracted/13586021934_device-capture/screenshots/02-onboarding-filled.png` |
| `714ce65336b7dee0…` | 210656 | `extracted/13586021934_device-capture/screenshots/03-home.png` |
| `99573205348f32d8…` | 319904 | `extracted/13586021934_device-capture/screenshots/04-lesson-diagnostic.png` |
| `992546c265b0571b…` | 296309 | `extracted/13586021934_device-capture/screenshots/05-lesson-error-feedback.png` |
| `61c47e69e82f79a6…` | 208377 | `extracted/13586021934_device-capture/screenshots/06-theme-picker.png` |
| `c3faa43ce0711f1c…` | 213232 | `extracted/13586021934_device-capture/screenshots/07-home-magical-universe.png` |
| `91552104a67d2f68…` | 247802 | `extracted/13586021934_device-capture/screenshots/08-settings.png` |
| `4fee006974311437…` | 185238 | `extracted/13586021934_device-capture/screenshots/09-parent-gate.png` |
| `55e216b47352954e…` | 315848 | `extracted/13586021934_device-capture/screenshots/10-parent-dashboard-report.png` |
| `d9ad11cf1496aa5c…` | 316096 | `extracted/13586021934_device-capture/screenshots/11-parent-dashboard-data.png` |
| `ae836b4787de9ad0…` | 280395 | `extracted/13586021934_device-capture/screenshots/12-export-json-result.png` |
| `caff3add7d027c3b…` | 191590 | `extracted/13586021934_device-capture/screenshots/13-parent-gate-wrong-pin.png` |
| `21e12aaba911acbf…` | 232054 | `extracted/13586021934_device-capture/screenshots/14-delete-confirm-dialog.png` |
| `d214dc1d9ae1c9b9…` | 315727 | `extracted/13586021934_device-capture/screenshots/15-after-delete-onboarding.png` |
| `d40275113679f68f…` | 210197 | `extracted/13586021934_device-capture/screenshots/16-home-with-first-badge.png` |
| `0d791e5ea7d0f08b…` | 210231 | `extracted/13586021934_device-capture/screenshots/17-home-physical-card.png` |
| `9469039b03edd45d…` | 217968 | `extracted/13586021934_device-capture/screenshots/19-physical-question-big.png` |
| `474da8e807ba0ef6…` | 210050 | `extracted/13586021934_device-capture/screenshots/20-celebration-frame-1.png` |
| `1c57ae6c5239f8f8…` | 217462 | `extracted/13586021934_device-capture/screenshots/21-celebration-settled-1.png` |
| `75f05ad334b9e66b…` | 212239 | `extracted/13586021934_device-capture/screenshots/22-physical-wrong-feedback.png` |
| `4e4738750c0283fa…` | 208516 | `extracted/13586021934_device-capture/screenshots/23-physical-retry-same-question.png` |
| `c5786e4aa08fd22a…` | 195569 | `extracted/13586021934_device-capture/screenshots/24-physical-paused-overlay.png` |
| `fc4bed69f12545f9…` | 200768 | `extracted/13586021934_device-capture/screenshots/25-physical-summary.png` |
| `082cd5cd9ed60cb9…` | 188561 | `extracted/13586021934_device-capture/screenshots/26-physical-early-exit-summary.png` |
| `201e4657c63c9ded…` | 279506 | `extracted/13586021934_device-capture/screenshots/27-covis-base-1080x2340.png` |
| `d5830fe869483850…` | 140734 | `extracted/13586021934_device-capture/screenshots/28-covis-small-720x1280.png` |
| `a74039237ca6d0ed…` | 78026 | `extracted/13586021934_device-capture/screenshots/29-covis-tiny-480x800.png` |
| `a0f90f0d5a8feda0…` | 320786 | `extracted/13586021934_device-capture/screenshots/30-covis-large-1600x2560.png` |
| `bd608534ee647830…` | 314215 | `extracted/13586021934_device-capture/screenshots/31-beadmove-frame-1.png` |
| `7ea6b1e543df6f2f…` | 317255 | `extracted/13586021934_device-capture/screenshots/31-beadmove-frame-2.png` |
| `8efa0ea1f44ca7b3…` | 319346 | `extracted/13586021934_device-capture/screenshots/32-beadmove-settled-1.png` |
| `0488ea5ae1732954…` | 273352 | `extracted/13586021934_device-capture/screenshots/33-adventure-path.png` |
| `51a5bbde5274fad0…` | 278625 | `extracted/13586021934_device-capture/screenshots/34-adventure-path-starts-lesson.png` |
| `9bb8eefa98dbaad5…` | 282682 | `extracted/13586021934_device-capture/screenshots/35-journey-before-mastery.png` |
| `2c4eb5238100fd15…` | 281854 | `extracted/13586021934_device-capture/screenshots/36-lesson-advanced-to-stage1.png` |
| `d788f0c71a1d8505…` | 203168 | `extracted/13586021934_device-capture/screenshots/37-home-real-badges.png` |
| `9686748e97c5e36f…` | 274841 | `extracted/13586021934_device-capture/screenshots/38-journey-after-mastery.png` |
| `fe295c48f8f58155…` | 9252961 | `extracted/13584659916_app-debug-apk/app-debug.apk` |
| `da42aa1f1adb605d…` | 2449 | `extracted/13584639907_test-results/core-domain/build/test-results/test/TEST-ir.abacus.kids.domain.abacus.AbacusBoundaryTest.xml` |
| `6508d1d1eb881fd3…` | 1737 | `extracted/13584639907_test-results/core-domain/build/test-results/test/TEST-ir.abacus.kids.domain.abacus.AbacusEngineTest.xml` |
| `a20d3c2c8b511c1a…` | 1814 | `extracted/13584639907_test-results/core-domain/build/test-results/test/TEST-ir.abacus.kids.domain.adaptive.AdaptiveEngineTest.xml` |
| `0919e86a75133ede…` | 2201 | `extracted/13584639907_test-results/core-domain/build/test-results/test/TEST-ir.abacus.kids.domain.adaptive.AdaptivePerformanceTest.xml` |
| `19dab4422adee05e…` | 499 | `extracted/13584639907_test-results/core-domain/build/test-results/test/TEST-ir.abacus.kids.domain.adaptive.AdaptiveScenarioEvidenceTest.xml` |
| `eeab5b66eb769d9b…` | 1569 | `extracted/13584639907_test-results/core-domain/build/test-results/test/TEST-ir.abacus.kids.domain.adaptive.ErrorClassifierTest.xml` |
| `8043fabab5e91929…` | 1304 | `extracted/13584639907_test-results/core-domain/build/test-results/test/TEST-ir.abacus.kids.domain.curriculum.CurriculumValidatorTest.xml` |
| `1687a5371be23f6f…` | 998 | `extracted/13584639907_test-results/core-domain/build/test-results/test/TEST-ir.abacus.kids.domain.exercises.ExerciseBankDiversityTest.xml` |
| `97af7a4951422c78…` | 805 | `extracted/13584639907_test-results/core-domain/build/test-results/test/TEST-ir.abacus.kids.domain.exercises.ExerciseBankEvidenceTest.xml` |
| `2d9e401e3567169e…` | 2387 | `extracted/13584639907_test-results/core-domain/build/test-results/test/TEST-ir.abacus.kids.domain.exercises.ExerciseBankGeneratorTest.xml` |
| `3f3705def53964c0…` | 826 | `extracted/13584639907_test-results/core-domain/build/test-results/test/TEST-ir.abacus.kids.domain.practice.PhysicalGuidedSequenceGuardTest.xml` |
| `b794587f75da98d0…` | 1732 | `extracted/13584639907_test-results/core-domain/build/test-results/test/TEST-ir.abacus.kids.domain.practice.PhysicalPracticeEngineTest.xml` |
| `cff5a5617ebd10a5…` | 1500 | `extracted/13584639907_test-results/core-domain/build/test-results/test/TEST-ir.abacus.kids.domain.progress.ProgressSummaryBuilderTest.xml` |
| `0005262992d9cf04…` | 1102 | `extracted/13584639907_test-results/core-domain/build/test-results/test/TEST-ir.abacus.kids.domain.report.ParentReportBuilderTest.xml` |
| `a74d067caa20226a…` | 1055 | `extracted/13584639907_test-results/core-domain/build/test-results/test/TEST-ir.abacus.kids.domain.sync.SyncConflictResolverTest.xml` |
| `c579ad89a1f169d3…` | 936 | `extracted/13584639907_test-results/app/build/test-results/testDebugUnitTest/TEST-ir.abacus.kids.audio.LessonAudioTest.xml` |
| `a3b5da2f6875afd8…` | 757 | `extracted/13584639907_test-results/app/build/test-results/testDebugUnitTest/TEST-ir.abacus.kids.data.AppDatabaseMigrationTest.xml` |
| `78d33a30eacbf73e…` | 1225 | `extracted/13584639907_test-results/app/build/test-results/testDebugUnitTest/TEST-ir.abacus.kids.data.AppDatabaseTest.xml` |
| `c5221d5e0eaf3e37…` | 466 | `extracted/13584639907_test-results/app/build/test-results/testDebugUnitTest/TEST-ir.abacus.kids.data.CurriculumAssetPresenceTest.xml` |
| `b0f04d225ae9e01a…` | 497 | `extracted/13584639907_test-results/app/build/test-results/testDebugUnitTest/TEST-ir.abacus.kids.data.EntitySerializationRegressionTest.xml` |
| `eb713e5e52145d14…` | 1012 | `extracted/13584639907_test-results/app/build/test-results/testDebugUnitTest/TEST-ir.abacus.kids.data.LearningRepositoryPrivacyTest.xml` |
| `f7b1cf2947137dcf…` | 2318 | `extracted/13584639907_test-results/app/build/test-results/testDebugUnitTest/TEST-ir.abacus.kids.data.ParentCredentialStoreTest.xml` |
| `ef2ecddabef6d27b…` | 617 | `extracted/13584639907_test-results/app/build/test-results/testDebugUnitTest/TEST-ir.abacus.kids.data.ProcessDeathRecoveryTest.xml` |
| `0e2bfb09d9e194f5…` | 1278 | `extracted/13584639907_test-results/app/build/test-results/testDebugUnitTest/TEST-ir.abacus.kids.data.sync.SyncManagerOutboxTest.xml` |
| `c647ff512eec7f33…` | 1053 | `extracted/13584639907_test-results/app/build/test-results/testDebugUnitTest/TEST-ir.abacus.kids.ui.theme.ThemeSpecTest.xml` |
| `b0b16ecef1237822…` | 80 | `extracted/13584803508_instrumentation-results/device-capture-audio-probe-stdout.txt` |
| `b03ee46fcff87f8e…` | 163 | `extracted/13584803508_instrumentation-results/device-capture-instrument-stdout.txt` |
| `9c6ee8bf841bb15e…` | 143520 | `extracted/13586375093_lint-report/lint-results-debug.html` |
| `3420981e71e06c3f…` | 28256 | `extracted/13586375093_lint-report/lint-results-debug.xml` |
| `dd4fa624128e97a5…` | 9252877 | `extracted/13585466110_app-debug-apk/app-debug.apk` |
| `ac1037d2d9121630…` | 80 | `extracted/13585489841_instrumentation-results/device-capture-audio-probe-stdout.txt` |
| `7a9d7a44464e4aab…` | 163 | `extracted/13585489841_instrumentation-results/device-capture-instrument-stdout.txt` |
| `0ad8d7c1fe04cc83…` | 9252953 | `extracted/13586295277_app-debug-apk/app-debug.apk` |
| `b0b16ecef1237822…` | 80 | `extracted/13584723821_device-capture/device-capture-audio-probe-stdout.txt` |
| `d6d8e8432a38a033…` | 171 | `extracted/13584723821_device-capture/device-metadata.txt` |
| `1289462c32dbc837…` | 4755087 | `extracted/13584723821_device-capture/logcat-full.txt` |
| `407095dd2af0697d…` | 408 | `extracted/13584723821_device-capture/reports/abacus_touch_path_emulator.txt` |
| `5311e383b5352e96…` | 271 | `extracted/13584723821_device-capture/reports/tts_availability.txt` |
| `ca0573cb428297e4…` | 315809 | `extracted/13584723821_device-capture/screenshots/01-onboarding.png` |
| `3aebfb73df5e86a9…` | 323226 | `extracted/13584723821_device-capture/screenshots/02-onboarding-filled.png` |
| `c7b0572085c47bb8…` | 210201 | `extracted/13584723821_device-capture/screenshots/03-home.png` |
| `a5e8294033804522…` | 312862 | `extracted/13584723821_device-capture/screenshots/04-lesson-diagnostic.png` |
| `245c8db304aea771…` | 319935 | `extracted/13584723821_device-capture/screenshots/05-lesson-error-feedback.png` |
| `b07aef687c913253…` | 208381 | `extracted/13584723821_device-capture/screenshots/06-theme-picker.png` |
| `c8e0e4c6bef7b105…` | 213298 | `extracted/13584723821_device-capture/screenshots/07-home-magical-universe.png` |
| `d4702c5a3b0cc240…` | 247819 | `extracted/13584723821_device-capture/screenshots/08-settings.png` |
| `19c9c96bd5c17117…` | 184558 | `extracted/13584723821_device-capture/screenshots/09-parent-gate.png` |
| `3390667b495e0eed…` | 316217 | `extracted/13584723821_device-capture/screenshots/10-parent-dashboard-report.png` |
| `66599a3540a56b6b…` | 315776 | `extracted/13584723821_device-capture/screenshots/11-parent-dashboard-data.png` |
| `c18ade59e25b5207…` | 279753 | `extracted/13584723821_device-capture/screenshots/12-export-json-result.png` |
| `784fd71b19ddc98b…` | 193149 | `extracted/13584723821_device-capture/screenshots/13-parent-gate-wrong-pin.png` |
| `d59808d4878c7dda…` | 231530 | `extracted/13584723821_device-capture/screenshots/14-delete-confirm-dialog.png` |
| `73aa32a588be97a5…` | 315391 | `extracted/13584723821_device-capture/screenshots/15-after-delete-onboarding.png` |
| `c38be53d03c4bbc5…` | 224198 | `extracted/13584723821_device-capture/screenshots/16-home-with-first-badge.png` |
| `a05bcdfbbbc957c8…` | 209834 | `extracted/13584723821_device-capture/screenshots/17-home-physical-card.png` |
| `78971ebcd7bc0db1…` | 217493 | `extracted/13584723821_device-capture/screenshots/19-physical-question-big.png` |
| `b8f8182e56237b67…` | 209546 | `extracted/13584723821_device-capture/screenshots/20-celebration-frame-1.png` |
| `5adb41afdf191c4c…` | 217015 | `extracted/13584723821_device-capture/screenshots/21-celebration-settled-1.png` |
| `fe3ba43fd4f287aa…` | 211782 | `extracted/13584723821_device-capture/screenshots/22-physical-wrong-feedback.png` |
| `3bee5c6d79b3b201…` | 208022 | `extracted/13584723821_device-capture/screenshots/23-physical-retry-same-question.png` |
| `e4d85ab1fa2a4a07…` | 194714 | `extracted/13584723821_device-capture/screenshots/24-physical-paused-overlay.png` |
| `828e9a7712d8cca1…` | 199215 | `extracted/13584723821_device-capture/screenshots/25-physical-summary.png` |
| `404e8269ac838366…` | 187213 | `extracted/13584723821_device-capture/screenshots/26-physical-early-exit-summary.png` |
| `5800495844a5fa6c…` | 278507 | `extracted/13584723821_device-capture/screenshots/27-covis-base-1080x2340.png` |
| `e3622ab95ae11c11…` | 140150 | `extracted/13584723821_device-capture/screenshots/28-covis-small-720x1280.png` |
| `e555d850fc1ba718…` | 77943 | `extracted/13584723821_device-capture/screenshots/29-covis-tiny-480x800.png` |
| `42d8b3535024aa59…` | 320655 | `extracted/13584723821_device-capture/screenshots/30-covis-large-1600x2560.png` |
| `e2af5ff8eb09551f…` | 314136 | `extracted/13584723821_device-capture/screenshots/31-beadmove-frame-1.png` |
| `84af883388a81dfd…` | 317171 | `extracted/13584723821_device-capture/screenshots/31-beadmove-frame-2.png` |
| `141f69ea354b735b…` | 319241 | `extracted/13584723821_device-capture/screenshots/32-beadmove-settled-1.png` |
| `f0737ebab61ca006…` | 273225 | `extracted/13584723821_device-capture/screenshots/33-adventure-path.png` |
| `918c4e7d5eb5b546…` | 278502 | `extracted/13584723821_device-capture/screenshots/34-adventure-path-starts-lesson.png` |
| `e01539d797de901d…` | 282205 | `extracted/13584723821_device-capture/screenshots/35-journey-before-mastery.png` |
| `995f0aa538142405…` | 281376 | `extracted/13584723821_device-capture/screenshots/36-lesson-advanced-to-stage1.png` |
| `df149d5dd32c220d…` | 203119 | `extracted/13584723821_device-capture/screenshots/37-home-real-badges.png` |
| `f594fa5b8d212c91…` | 274808 | `extracted/13584723821_device-capture/screenshots/38-journey-after-mastery.png` |
| `1fb5188fd804fd13…` | 9252897 | `extracted/13585088193_app-debug-apk/app-debug.apk` |
| `6aad570d84921857…` | 143520 | `extracted/13585088188_lint-report/lint-results-debug.html` |
| `3420981e71e06c3f…` | 28256 | `extracted/13585088188_lint-report/lint-results-debug.xml` |
| `bd65a2a1265b4562…` | 2448 | `extracted/13585217721_test-results/core-domain/build/test-results/test/TEST-ir.abacus.kids.domain.abacus.AbacusBoundaryTest.xml` |
| `6058fc2164e30e98…` | 1736 | `extracted/13585217721_test-results/core-domain/build/test-results/test/TEST-ir.abacus.kids.domain.abacus.AbacusEngineTest.xml` |
| `0433bc468c18fc06…` | 1812 | `extracted/13585217721_test-results/core-domain/build/test-results/test/TEST-ir.abacus.kids.domain.adaptive.AdaptiveEngineTest.xml` |
| `3db8a080fa536ff1…` | 2204 | `extracted/13585217721_test-results/core-domain/build/test-results/test/TEST-ir.abacus.kids.domain.adaptive.AdaptivePerformanceTest.xml` |
| `52f671021fbcae50…` | 501 | `extracted/13585217721_test-results/core-domain/build/test-results/test/TEST-ir.abacus.kids.domain.adaptive.AdaptiveScenarioEvidenceTest.xml` |
| `7e58762b1ec242cd…` | 1567 | `extracted/13585217721_test-results/core-domain/build/test-results/test/TEST-ir.abacus.kids.domain.adaptive.ErrorClassifierTest.xml` |
| `020777306cae4bb8…` | 1303 | `extracted/13585217721_test-results/core-domain/build/test-results/test/TEST-ir.abacus.kids.domain.curriculum.CurriculumValidatorTest.xml` |
| `a9e45f78909a846e…` | 999 | `extracted/13585217721_test-results/core-domain/build/test-results/test/TEST-ir.abacus.kids.domain.exercises.ExerciseBankDiversityTest.xml` |
| `f78cb828aa398c24…` | 805 | `extracted/13585217721_test-results/core-domain/build/test-results/test/TEST-ir.abacus.kids.domain.exercises.ExerciseBankEvidenceTest.xml` |
| `d7fca730b65c191b…` | 2387 | `extracted/13585217721_test-results/core-domain/build/test-results/test/TEST-ir.abacus.kids.domain.exercises.ExerciseBankGeneratorTest.xml` |
| `9dd039e563718da3…` | 826 | `extracted/13585217721_test-results/core-domain/build/test-results/test/TEST-ir.abacus.kids.domain.practice.PhysicalGuidedSequenceGuardTest.xml` |
| `213c788f037dda77…` | 1732 | `extracted/13585217721_test-results/core-domain/build/test-results/test/TEST-ir.abacus.kids.domain.practice.PhysicalPracticeEngineTest.xml` |
| `74dfae42937e3f96…` | 1500 | `extracted/13585217721_test-results/core-domain/build/test-results/test/TEST-ir.abacus.kids.domain.progress.ProgressSummaryBuilderTest.xml` |
| `4545d1fdda0afb10…` | 1104 | `extracted/13585217721_test-results/core-domain/build/test-results/test/TEST-ir.abacus.kids.domain.report.ParentReportBuilderTest.xml` |
| `d2013b7f3852c5f3…` | 1061 | `extracted/13585217721_test-results/core-domain/build/test-results/test/TEST-ir.abacus.kids.domain.sync.SyncConflictResolverTest.xml` |
| `cccecae334778b26…` | 937 | `extracted/13585217721_test-results/app/build/test-results/testDebugUnitTest/TEST-ir.abacus.kids.audio.LessonAudioTest.xml` |
| `43a1f03b863d865f…` | 756 | `extracted/13585217721_test-results/app/build/test-results/testDebugUnitTest/TEST-ir.abacus.kids.data.AppDatabaseMigrationTest.xml` |
| `a310bca1a92ec023…` | 1224 | `extracted/13585217721_test-results/app/build/test-results/testDebugUnitTest/TEST-ir.abacus.kids.data.AppDatabaseTest.xml` |
| `07e8692a8a64c85a…` | 466 | `extracted/13585217721_test-results/app/build/test-results/testDebugUnitTest/TEST-ir.abacus.kids.data.CurriculumAssetPresenceTest.xml` |
| `c02933b7f3c63ac3…` | 497 | `extracted/13585217721_test-results/app/build/test-results/testDebugUnitTest/TEST-ir.abacus.kids.data.EntitySerializationRegressionTest.xml` |
| `2fa6ae114397b21d…` | 1013 | `extracted/13585217721_test-results/app/build/test-results/testDebugUnitTest/TEST-ir.abacus.kids.data.LearningRepositoryPrivacyTest.xml` |
| `2e6846421345e169…` | 2317 | `extracted/13585217721_test-results/app/build/test-results/testDebugUnitTest/TEST-ir.abacus.kids.data.ParentCredentialStoreTest.xml` |
| `5be60e12f837ad2c…` | 615 | `extracted/13585217721_test-results/app/build/test-results/testDebugUnitTest/TEST-ir.abacus.kids.data.ProcessDeathRecoveryTest.xml` |
| `3440cceebe38f353…` | 1279 | `extracted/13585217721_test-results/app/build/test-results/testDebugUnitTest/TEST-ir.abacus.kids.data.sync.SyncManagerOutboxTest.xml` |
| `c38c2c820100ddbc…` | 1055 | `extracted/13585217721_test-results/app/build/test-results/testDebugUnitTest/TEST-ir.abacus.kids.ui.theme.ThemeSpecTest.xml` |
| `ffeb9b4c234eb919…` | 2446 | `extracted/13586330150_test-results/core-domain/build/test-results/test/TEST-ir.abacus.kids.domain.abacus.AbacusBoundaryTest.xml` |
| `63c1488081973a71…` | 1740 | `extracted/13586330150_test-results/core-domain/build/test-results/test/TEST-ir.abacus.kids.domain.abacus.AbacusEngineTest.xml` |
| `1365b0e59bd829eb…` | 1808 | `extracted/13586330150_test-results/core-domain/build/test-results/test/TEST-ir.abacus.kids.domain.adaptive.AdaptiveEngineTest.xml` |
| `09971dd7b0c116bc…` | 2202 | `extracted/13586330150_test-results/core-domain/build/test-results/test/TEST-ir.abacus.kids.domain.adaptive.AdaptivePerformanceTest.xml` |
| `a077340d13185a5a…` | 501 | `extracted/13586330150_test-results/core-domain/build/test-results/test/TEST-ir.abacus.kids.domain.adaptive.AdaptiveScenarioEvidenceTest.xml` |
| `3265e5488d0c7b9e…` | 1567 | `extracted/13586330150_test-results/core-domain/build/test-results/test/TEST-ir.abacus.kids.domain.adaptive.ErrorClassifierTest.xml` |
| `4324f9799144fcc6…` | 1303 | `extracted/13586330150_test-results/core-domain/build/test-results/test/TEST-ir.abacus.kids.domain.curriculum.CurriculumValidatorTest.xml` |
| `862f593f916231bc…` | 999 | `extracted/13586330150_test-results/core-domain/build/test-results/test/TEST-ir.abacus.kids.domain.exercises.ExerciseBankDiversityTest.xml` |
| `9ef5cd78055054ce…` | 805 | `extracted/13586330150_test-results/core-domain/build/test-results/test/TEST-ir.abacus.kids.domain.exercises.ExerciseBankEvidenceTest.xml` |
| `0c4dcd3b1f22c569…` | 2386 | `extracted/13586330150_test-results/core-domain/build/test-results/test/TEST-ir.abacus.kids.domain.exercises.ExerciseBankGeneratorTest.xml` |
| `eab3056a471a7ed0…` | 827 | `extracted/13586330150_test-results/core-domain/build/test-results/test/TEST-ir.abacus.kids.domain.practice.PhysicalGuidedSequenceGuardTest.xml` |
| `25f0feec9a4df20f…` | 1734 | `extracted/13586330150_test-results/core-domain/build/test-results/test/TEST-ir.abacus.kids.domain.practice.PhysicalPracticeEngineTest.xml` |
| `c67d10b80c9796d8…` | 1497 | `extracted/13586330150_test-results/core-domain/build/test-results/test/TEST-ir.abacus.kids.domain.progress.ProgressSummaryBuilderTest.xml` |
| `cfed0e9503e6ef79…` | 1105 | `extracted/13586330150_test-results/core-domain/build/test-results/test/TEST-ir.abacus.kids.domain.report.ParentReportBuilderTest.xml` |
| `75c55e13fcf68d74…` | 1057 | `extracted/13586330150_test-results/core-domain/build/test-results/test/TEST-ir.abacus.kids.domain.sync.SyncConflictResolverTest.xml` |
| `4f375960c60b335a…` | 939 | `extracted/13586330150_test-results/app/build/test-results/testDebugUnitTest/TEST-ir.abacus.kids.audio.LessonAudioTest.xml` |
| `f851ac365a36386c…` | 757 | `extracted/13586330150_test-results/app/build/test-results/testDebugUnitTest/TEST-ir.abacus.kids.data.AppDatabaseMigrationTest.xml` |
| `f29281066ec2fd7d…` | 1225 | `extracted/13586330150_test-results/app/build/test-results/testDebugUnitTest/TEST-ir.abacus.kids.data.AppDatabaseTest.xml` |
| `d85a3a9e5e4c0898…` | 466 | `extracted/13586330150_test-results/app/build/test-results/testDebugUnitTest/TEST-ir.abacus.kids.data.CurriculumAssetPresenceTest.xml` |
| `de7c3432b289a70b…` | 497 | `extracted/13586330150_test-results/app/build/test-results/testDebugUnitTest/TEST-ir.abacus.kids.data.EntitySerializationRegressionTest.xml` |
| `30858298534ba67a…` | 1013 | `extracted/13586330150_test-results/app/build/test-results/testDebugUnitTest/TEST-ir.abacus.kids.data.LearningRepositoryPrivacyTest.xml` |
| `d08ca888c037a198…` | 2318 | `extracted/13586330150_test-results/app/build/test-results/testDebugUnitTest/TEST-ir.abacus.kids.data.ParentCredentialStoreTest.xml` |
| `dc36f816c4cb1f2b…` | 617 | `extracted/13586330150_test-results/app/build/test-results/testDebugUnitTest/TEST-ir.abacus.kids.data.ProcessDeathRecoveryTest.xml` |
| `0f75a0ed8dd0c0c4…` | 1278 | `extracted/13586330150_test-results/app/build/test-results/testDebugUnitTest/TEST-ir.abacus.kids.data.sync.SyncManagerOutboxTest.xml` |
| `a13c860e0c927321…` | 1053 | `extracted/13586330150_test-results/app/build/test-results/testDebugUnitTest/TEST-ir.abacus.kids.ui.theme.ThemeSpecTest.xml` |
| `9c963c0c9bbcd5f1…` | 2444 | `extracted/13585766267_test-results/core-domain/build/test-results/test/TEST-ir.abacus.kids.domain.abacus.AbacusBoundaryTest.xml` |
| `03acb189dacce619…` | 1740 | `extracted/13585766267_test-results/core-domain/build/test-results/test/TEST-ir.abacus.kids.domain.abacus.AbacusEngineTest.xml` |
| `ed4ce8e777b0cccc…` | 1812 | `extracted/13585766267_test-results/core-domain/build/test-results/test/TEST-ir.abacus.kids.domain.adaptive.AdaptiveEngineTest.xml` |
| `7253eae33645e2d3…` | 2201 | `extracted/13585766267_test-results/core-domain/build/test-results/test/TEST-ir.abacus.kids.domain.adaptive.AdaptivePerformanceTest.xml` |
| `fc2fd81541dbe489…` | 501 | `extracted/13585766267_test-results/core-domain/build/test-results/test/TEST-ir.abacus.kids.domain.adaptive.AdaptiveScenarioEvidenceTest.xml` |
| `0dc43cd3a6e19241…` | 1569 | `extracted/13585766267_test-results/core-domain/build/test-results/test/TEST-ir.abacus.kids.domain.adaptive.ErrorClassifierTest.xml` |
| `fb5ab6e5fc5ec57a…` | 1304 | `extracted/13585766267_test-results/core-domain/build/test-results/test/TEST-ir.abacus.kids.domain.curriculum.CurriculumValidatorTest.xml` |
| `9b9c790095f58497…` | 998 | `extracted/13585766267_test-results/core-domain/build/test-results/test/TEST-ir.abacus.kids.domain.exercises.ExerciseBankDiversityTest.xml` |
| `421b7c18b081a412…` | 805 | `extracted/13585766267_test-results/core-domain/build/test-results/test/TEST-ir.abacus.kids.domain.exercises.ExerciseBankEvidenceTest.xml` |
| `a28bff29f582cfbf…` | 2388 | `extracted/13585766267_test-results/core-domain/build/test-results/test/TEST-ir.abacus.kids.domain.exercises.ExerciseBankGeneratorTest.xml` |
| `d3505c71f2408fce…` | 826 | `extracted/13585766267_test-results/core-domain/build/test-results/test/TEST-ir.abacus.kids.domain.practice.PhysicalGuidedSequenceGuardTest.xml` |
| `47344dddb6cc0387…` | 1734 | `extracted/13585766267_test-results/core-domain/build/test-results/test/TEST-ir.abacus.kids.domain.practice.PhysicalPracticeEngineTest.xml` |
| `ee59ac35bf05c725…` | 1500 | `extracted/13585766267_test-results/core-domain/build/test-results/test/TEST-ir.abacus.kids.domain.progress.ProgressSummaryBuilderTest.xml` |
| `4cd246d96df148d9…` | 1102 | `extracted/13585766267_test-results/core-domain/build/test-results/test/TEST-ir.abacus.kids.domain.report.ParentReportBuilderTest.xml` |
| `ad944c57f0b49477…` | 1057 | `extracted/13585766267_test-results/core-domain/build/test-results/test/TEST-ir.abacus.kids.domain.sync.SyncConflictResolverTest.xml` |
| `465537768408e9bf…` | 937 | `extracted/13585766267_test-results/app/build/test-results/testDebugUnitTest/TEST-ir.abacus.kids.audio.LessonAudioTest.xml` |
| `f97a7f9251796d2f…` | 756 | `extracted/13585766267_test-results/app/build/test-results/testDebugUnitTest/TEST-ir.abacus.kids.data.AppDatabaseMigrationTest.xml` |
| `aef9945a71806c8b…` | 1225 | `extracted/13585766267_test-results/app/build/test-results/testDebugUnitTest/TEST-ir.abacus.kids.data.AppDatabaseTest.xml` |
| `85a0d768bab18b9c…` | 466 | `extracted/13585766267_test-results/app/build/test-results/testDebugUnitTest/TEST-ir.abacus.kids.data.CurriculumAssetPresenceTest.xml` |
| `d49114cf50087a27…` | 497 | `extracted/13585766267_test-results/app/build/test-results/testDebugUnitTest/TEST-ir.abacus.kids.data.EntitySerializationRegressionTest.xml` |
| `764e20b059033cec…` | 1012 | `extracted/13585766267_test-results/app/build/test-results/testDebugUnitTest/TEST-ir.abacus.kids.data.LearningRepositoryPrivacyTest.xml` |
| `93e8ddbc71a0a8ae…` | 2320 | `extracted/13585766267_test-results/app/build/test-results/testDebugUnitTest/TEST-ir.abacus.kids.data.ParentCredentialStoreTest.xml` |
| `7ceeb67dbf05eb7f…` | 617 | `extracted/13585766267_test-results/app/build/test-results/testDebugUnitTest/TEST-ir.abacus.kids.data.ProcessDeathRecoveryTest.xml` |
| `e32423f2d91a8adf…` | 1279 | `extracted/13585766267_test-results/app/build/test-results/testDebugUnitTest/TEST-ir.abacus.kids.data.sync.SyncManagerOutboxTest.xml` |
| `ac2d6368de2c9ae5…` | 1051 | `extracted/13585766267_test-results/app/build/test-results/testDebugUnitTest/TEST-ir.abacus.kids.ui.theme.ThemeSpecTest.xml` |
| `97427d051e8b4f35…` | 143520 | `extracted/13585706507_lint-report/lint-results-debug.html` |
| `3420981e71e06c3f…` | 28256 | `extracted/13585706507_lint-report/lint-results-debug.xml` |

### Owner review RTL package (2026-11-01) — binaries only, text+images were transferred to repo
Root: `/home/z/my-project/download/UCMAS-Owner-Review-RTL-Math-2026-11-01`

| SHA256 | size | path |
|---|---|---|
| `5eae02b8d9a7f80b…` | 13648 | `REPORT.md` |
| `643ba91c5db6dd7f…` | 2272 | `bidi-analysis.txt` |
| `336ed8ddabd392f2…` | 1229 | `twoway-results.txt` |
| `c18bc2b9c4914b00…` | 2919 | `git-state/dump.txt` |
| `a5d88451c02cc981…` | 27045 | `images/context-q19-question-line1-zoom.jpg` |
| `9aee9af1d1109749…` | 50342 | `images/context-q22-feedback-card.jpg` |
| `af2333ea9e5fb1ae…` | 46645 | `images/context-q27-lesson-covis-question.jpg` |
| `8609e346f349ad1a…` | 41846 | `images/control-q19-line1_no-final-punct_match.jpg` |
| `94b0f2e94822ddc2…` | 53118 | `images/proof1-q19-line2_app-vs-rtl-vs-ltr.jpg` |
| `ca669e204990d35c…` | 35381 | `images/proof2-q27-question_app-vs-rtl-vs-ltr.jpg` |
| `207667cf71b616cc…` | 217214 | `images/source-19-physical-question-big.png` |
| `7ae6fa3c71318567…` | 211536 | `images/source-22-physical-wrong-feedback.png` |
| `a03ee51eb6fb2f26…` | 287382 | `images/source-27-covis-base-1080x2340.png` |

### Run-107 evidence package (2026-10-31) — text metadata transferred, binaries stay local
Root: `/home/z/my-project/download/UCMAS-Evidence-Package-2026-10-31`

| SHA256 | size | path |
|---|---|---|
| `a63de04e5660fb6c…` | 5313 | `README.md` |
| `4ac09934b2b6bc5e…` | 13071 | `run-107/parsed-summary.json` |
| `988006bf5635dbc9…` | 80 | `run-107/artifacts/device-capture/device-capture-audio-probe-stdout.txt` |
| `d6d8e8432a38a033…` | 171 | `run-107/artifacts/device-capture/device-metadata.txt` |
| `8f8a615a0f905bec…` | 4615949 | `run-107/artifacts/device-capture/logcat-full.txt` |
| `4240e6c255694b82…` | 406 | `run-107/artifacts/device-capture/reports/abacus_touch_path_emulator.txt` |
| `5311e383b5352e96…` | 271 | `run-107/artifacts/device-capture/reports/tts_availability.txt` |
| `2f0d343535346fdf…` | 166436 | `run-107/artifacts/device-capture/screenshots/01-onboarding.png` |
| `5df7f664bfcac0eb…` | 166880 | `run-107/artifacts/device-capture/screenshots/02-onboarding-filled.png` |
| `36312defa0304508…` | 87644 | `run-107/artifacts/device-capture/screenshots/03-home.png` |
| `fe7ce49d96220014…` | 135163 | `run-107/artifacts/device-capture/screenshots/04-lesson-diagnostic.png` |
| `baf6679ef21c0d8c…` | 134910 | `run-107/artifacts/device-capture/screenshots/05-lesson-error-feedback.png` |
| `e7cd10ed84c587af…` | 173411 | `run-107/artifacts/device-capture/screenshots/08-settings.png` |
| `4d1aee3c9d3e5e9e…` | 72551 | `run-107/artifacts/device-capture/screenshots/09-parent-gate.png` |
| `bac016d550f8aca9…` | 218484 | `run-107/artifacts/device-capture/screenshots/10-parent-dashboard-report.png` |
| `31485e1200921f94…` | 219391 | `run-107/artifacts/device-capture/screenshots/11-parent-dashboard-data.png` |
| `1864522a8331d162…` | 248211 | `run-107/artifacts/device-capture/screenshots/12-export-json-result.png` |
| `bc12407a3152a757…` | 107255 | `run-107/artifacts/device-capture/screenshots/13-parent-gate-wrong-pin.png` |
| `da322a7c2ff41c01…` | 176957 | `run-107/artifacts/device-capture/screenshots/14-delete-confirm-dialog.png` |
| `1b6d6170ec84e594…` | 167156 | `run-107/artifacts/device-capture/screenshots/15-after-delete-onboarding.png` |
| `bef0f71cc71299d4…` | 8395863 | `run-107/artifacts/raw-zips/app-debug-apk.zip` |
| `fde8982b6021b30e…` | 2577665 | `run-107/artifacts/raw-zips/device-capture.zip` |
| `6cb595ec94c7e530…` | 530 | `run-107/artifacts/raw-zips/instrumentation-results.zip` |
| `7342075eb5c35e6e…` | 25621 | `run-107/artifacts/raw-zips/lint-report.zip` |
| `d3f474252a8b1735…` | 11835 | `run-107/artifacts/raw-zips/test-results.zip` |
| `c891a7218ed319ab…` | 121799 | `run-107/artifacts/lint-report/lint-results-debug.html` |
| `5dde91aba5a498a4…` | 16730 | `run-107/artifacts/lint-report/lint-results-debug.xml` |
| `092df533785d9c17…` | 8486390 | `run-107/artifacts/app-debug-apk/app-debug.apk` |
| `988006bf5635dbc9…` | 80 | `run-107/artifacts/instrumentation-results/device-capture-audio-probe-stdout.txt` |
| `3d91af3a64b06cb2…` | 119 | `run-107/artifacts/instrumentation-results/device-capture-instrument-stdout.txt` |
| `2fd4cee8dd00b08e…` | 2447 | `run-107/artifacts/test-results/core-domain/build/test-results/test/TEST-ir.abacus.kids.domain.abacus.AbacusBoundaryTest.xml` |
| `cb4d03394b96b603…` | 1731 | `run-107/artifacts/test-results/core-domain/build/test-results/test/TEST-ir.abacus.kids.domain.abacus.AbacusEngineTest.xml` |
| `02e3570f9c3f2045…` | 1813 | `run-107/artifacts/test-results/core-domain/build/test-results/test/TEST-ir.abacus.kids.domain.adaptive.AdaptiveEngineTest.xml` |
| `9e41bbc9d3d6bff1…` | 1569 | `run-107/artifacts/test-results/core-domain/build/test-results/test/TEST-ir.abacus.kids.domain.adaptive.ErrorClassifierTest.xml` |
| `993b27707abb1a00…` | 1304 | `run-107/artifacts/test-results/core-domain/build/test-results/test/TEST-ir.abacus.kids.domain.curriculum.CurriculumValidatorTest.xml` |
| `e33190204a2d787e…` | 1106 | `run-107/artifacts/test-results/core-domain/build/test-results/test/TEST-ir.abacus.kids.domain.report.ParentReportBuilderTest.xml` |
| `1889fae050922979…` | 1055 | `run-107/artifacts/test-results/core-domain/build/test-results/test/TEST-ir.abacus.kids.domain.sync.SyncConflictResolverTest.xml` |
| `b1b06d9b9c64739a…` | 939 | `run-107/artifacts/test-results/app/build/test-results/testDebugUnitTest/TEST-ir.abacus.kids.audio.LessonAudioTest.xml` |
| `e5dddd63bc4968c2…` | 473 | `run-107/artifacts/test-results/app/build/test-results/testDebugUnitTest/TEST-ir.abacus.kids.data.AppDatabaseMigrationTest.xml` |
| `fff10ead16b8bb0c…` | 1225 | `run-107/artifacts/test-results/app/build/test-results/testDebugUnitTest/TEST-ir.abacus.kids.data.AppDatabaseTest.xml` |
| `24d4dd6b1f54d415…` | 466 | `run-107/artifacts/test-results/app/build/test-results/testDebugUnitTest/TEST-ir.abacus.kids.data.CurriculumAssetPresenceTest.xml` |
| `2271368ae2c8f3c8…` | 497 | `run-107/artifacts/test-results/app/build/test-results/testDebugUnitTest/TEST-ir.abacus.kids.data.EntitySerializationRegressionTest.xml` |
| `002eab47d7b38f17…` | 1013 | `run-107/artifacts/test-results/app/build/test-results/testDebugUnitTest/TEST-ir.abacus.kids.data.LearningRepositoryPrivacyTest.xml` |
| `f6b2a8c1c0605207…` | 2319 | `run-107/artifacts/test-results/app/build/test-results/testDebugUnitTest/TEST-ir.abacus.kids.data.ParentCredentialStoreTest.xml` |
| `4d967643068359e6…` | 617 | `run-107/artifacts/test-results/app/build/test-results/testDebugUnitTest/TEST-ir.abacus.kids.data.ProcessDeathRecoveryTest.xml` |
| `3278b02fb4ce4b31…` | 1278 | `run-107/artifacts/test-results/app/build/test-results/testDebugUnitTest/TEST-ir.abacus.kids.data.sync.SyncManagerOutboxTest.xml` |
| `06d074261981c506…` | 4329 | `run-107/metadata/artifacts.json` |
| `cbda7e4b326cc3e4…` | 59016 | `run-107/metadata/build-and-test-job-107.log` |
| `ea7fbd6f7e60b339…` | 6191 | `run-107/metadata/jobs-108.json` |
| `1f67e892f818a8c3…` | 9579 | `run-107/metadata/jobs.json` |
| `6fbb90326dba8f74…` | 14220 | `run-107/metadata/run-108.json` |
| `18adc6c7f4ff2ae3…` | 14156 | `run-107/metadata/run.json` |

### Run-157 CI evidence (device capture + instrumentation)
Root: `/home/z/my-project/work/ci-evidence/run-157`

| SHA256 | size | path |
|---|---|---|
| `3b90318dbf91ca5b…` | 9459764 | `device-capture.zip` |
| `76a9ca65a6548273…` | 1729 | `instrumentation-results.zip` |
| `b2532ce0d11f8e3f…` | 79 | `inst/device-capture-audio-probe-stdout.txt` |
| `b12b2cb05fcf5edc…` | 10711 | `inst/device-capture-instrument-stdout.txt` |
| `b2532ce0d11f8e3f…` | 79 | `capture/device-capture-audio-probe-stdout.txt` |
| `d6d8e8432a38a033…` | 171 | `capture/device-metadata.txt` |
| `9b2544425f386b93…` | 4713430 | `capture/logcat-full.txt` |
| `5235e25ccfe3033d…` | 408 | `capture/reports/abacus_touch_path_emulator.txt` |
| `5311e383b5352e96…` | 271 | `capture/reports/tts_availability.txt` |
| `bf52892bbacf94fd…` | 316072 | `capture/screenshots/01-onboarding.png` |
| `f99f0d6994db57c4…` | 325734 | `capture/screenshots/02-onboarding-filled.png` |
| `5b25624fe8e9cac3…` | 210262 | `capture/screenshots/03-home.png` |
| `257bbd2b9c8b6c0b…` | 321812 | `capture/screenshots/04-lesson-diagnostic.png` |
| `098a0ba28dd0175a…` | 299899 | `capture/screenshots/05-lesson-error-feedback.png` |
| `2aa0b0ef5f6dd4c2…` | 207746 | `capture/screenshots/06-theme-picker.png` |
| `46eef6e35c592be5…` | 212658 | `capture/screenshots/07-home-magical-universe.png` |
| `a0b7cf69871aff26…` | 247750 | `capture/screenshots/08-settings.png` |
| `793cbb945a2f7624…` | 183132 | `capture/screenshots/09-parent-gate.png` |
| `9ee5236dc8df72ad…` | 315294 | `capture/screenshots/10-parent-dashboard-report.png` |
| `3758e9c800ee9b06…` | 315594 | `capture/screenshots/11-parent-dashboard-data.png` |
| `9d2497baeef6142f…` | 278672 | `capture/screenshots/12-export-json-result.png` |
| `c82770cc290002c2…` | 193382 | `capture/screenshots/13-parent-gate-wrong-pin.png` |
| `3a4cdcd41bb9c53b…` | 231209 | `capture/screenshots/14-delete-confirm-dialog.png` |
| `d28ba795f2eeb342…` | 315175 | `capture/screenshots/15-after-delete-onboarding.png` |
| `98a6a7f1346a8c53…` | 224139 | `capture/screenshots/16-home-with-first-badge.png` |
| `ea2e93cd2930604d…` | 209628 | `capture/screenshots/17-home-physical-card.png` |
| `207667cf71b616cc…` | 217214 | `capture/screenshots/19-physical-question-big.png` |
| `aeeb735ab1005c65…` | 209265 | `capture/screenshots/20-celebration-frame-1.png` |
| `7af67f87f6711d8a…` | 216754 | `capture/screenshots/21-celebration-settled-1.png` |
| `7ae6fa3c71318567…` | 211536 | `capture/screenshots/22-physical-wrong-feedback.png` |
| `e9fd3067ec417803…` | 207823 | `capture/screenshots/23-physical-retry-same-question.png` |
| `fe525eaec50aeec7…` | 194777 | `capture/screenshots/24-physical-paused-overlay.png` |
| `c92724ff6acfecee…` | 198990 | `capture/screenshots/25-physical-summary.png` |
| `cfd8fa20d6f0bfd9…` | 187166 | `capture/screenshots/26-physical-early-exit-summary.png` |
| `a03ee51eb6fb2f26…` | 287382 | `capture/screenshots/27-covis-base-1080x2340.png` |
| `bff8a7f4d3ac5770…` | 127845 | `capture/screenshots/28-covis-small-720x1280.png` |
| `e1d9304b9ed1e789…` | 321565 | `capture/screenshots/31-beadmove-frame-1.png` |
| `e1d9304b9ed1e789…` | 321565 | `capture/screenshots/31-beadmove-frame-2.png` |
| `e1d9304b9ed1e789…` | 321565 | `capture/screenshots/32-beadmove-settled-1.png` |
| `17f204ec1f9df7f9…` | 262244 | `capture/screenshots/33-adventure-path.png` |
| `fd896d21f58bcdbc…` | 287302 | `capture/screenshots/34-adventure-path-starts-lesson.png` |
| `be724d5bcf478bd8…` | 261801 | `capture/screenshots/35-journey-before-mastery.png` |
| `647fa9711c2103c0…` | 281508 | `capture/screenshots/36-lesson-advanced-to-stage1.png` |
| `cbd0c8300c973023…` | 202643 | `capture/screenshots/37-home-real-badges.png` |
| `be724d5bcf478bd8…` | 261801 | `capture/screenshots/38-journey-after-mastery.png` |

### Run-109 CI evidence (extracted)
Root: `/home/z/my-project/work/ci-evidence/run-109`

| SHA256 | size | path |
|---|---|---|
| `7c9451e5e6314667…` | 8396091 | `app-debug-apk.zip` |
| `f6e56f8c3fd0571e…` | 11831 | `test-results.zip` |
| `8aa5bd00c0ffe687…` | 8486346 | `extracted/apk/app-debug.apk` |
| `0f50616bd64aecf9…` | 2447 | `extracted/tr/core-domain/build/test-results/test/TEST-ir.abacus.kids.domain.abacus.AbacusBoundaryTest.xml` |
| `5af25bc764e3525a…` | 1736 | `extracted/tr/core-domain/build/test-results/test/TEST-ir.abacus.kids.domain.abacus.AbacusEngineTest.xml` |
| `17ee55bf0b809213…` | 1809 | `extracted/tr/core-domain/build/test-results/test/TEST-ir.abacus.kids.domain.adaptive.AdaptiveEngineTest.xml` |
| `518e8006ed3fc8a6…` | 1573 | `extracted/tr/core-domain/build/test-results/test/TEST-ir.abacus.kids.domain.adaptive.ErrorClassifierTest.xml` |
| `e4deb9e1c8dcb362…` | 1304 | `extracted/tr/core-domain/build/test-results/test/TEST-ir.abacus.kids.domain.curriculum.CurriculumValidatorTest.xml` |
| `9cdc0c04c980cd4c…` | 1106 | `extracted/tr/core-domain/build/test-results/test/TEST-ir.abacus.kids.domain.report.ParentReportBuilderTest.xml` |
| `0cca7d7ec6c7102a…` | 1057 | `extracted/tr/core-domain/build/test-results/test/TEST-ir.abacus.kids.domain.sync.SyncConflictResolverTest.xml` |
| `50782564a58ca2b1…` | 932 | `extracted/tr/app/build/test-results/testDebugUnitTest/TEST-ir.abacus.kids.audio.LessonAudioTest.xml` |
| `2d86cd896c5957f2…` | 473 | `extracted/tr/app/build/test-results/testDebugUnitTest/TEST-ir.abacus.kids.data.AppDatabaseMigrationTest.xml` |
| `2f4a8c812ef2b0aa…` | 1224 | `extracted/tr/app/build/test-results/testDebugUnitTest/TEST-ir.abacus.kids.data.AppDatabaseTest.xml` |
| `b07672aa93d0740f…` | 466 | `extracted/tr/app/build/test-results/testDebugUnitTest/TEST-ir.abacus.kids.data.CurriculumAssetPresenceTest.xml` |
| `21e8f567d5fc1dcb…` | 497 | `extracted/tr/app/build/test-results/testDebugUnitTest/TEST-ir.abacus.kids.data.EntitySerializationRegressionTest.xml` |
| `da7387d6fcb822ae…` | 1013 | `extracted/tr/app/build/test-results/testDebugUnitTest/TEST-ir.abacus.kids.data.LearningRepositoryPrivacyTest.xml` |
| `81a67db868154016…` | 2321 | `extracted/tr/app/build/test-results/testDebugUnitTest/TEST-ir.abacus.kids.data.ParentCredentialStoreTest.xml` |
| `8a06928d006771d3…` | 616 | `extracted/tr/app/build/test-results/testDebugUnitTest/TEST-ir.abacus.kids.data.ProcessDeathRecoveryTest.xml` |
| `2a97ee951d2be7f5…` | 1279 | `extracted/tr/app/build/test-results/testDebugUnitTest/TEST-ir.abacus.kids.data.sync.SyncManagerOutboxTest.xml` |

