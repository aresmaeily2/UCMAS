# Media Manifest (schema v1)

Status: **defined by WS4** (2026-12-12). When this was written, `video-factory/` had no `media-manifest.json`, so the app defines the contract here. The video factory (WS3) should emit exactly this shape.

Code: `app/src/main/kotlin/ir/abacus/kids/media/MediaManifest.kt` (parser and validator, no Android dependency) and `LessonMediaRepository.kt` (lookup, checksum, URIs).
Tests: `app/src/test/kotlin/ir/abacus/kids/media/MediaManifestTest.kt`.

## Where the app looks

| Order | Location | Purpose |
|---|---|---|
| 1 | `filesDir/media/media-manifest.json` (app-internal storage) | A future download or update pack. If present, it wins. |
| 2 | `app/src/main/assets/media/media-manifest.json` (bundled) | Ships with the APK. It is currently `{"schemaVersion":1,"manifestVersion":"0-empty","videos":[]}`, so no lesson has a video yet. |

Every `file`, `subtitles` and `thumbnail` path is **relative to the media root**. Each is resolved first against `filesDir/media/<path>`, then against `assets/media/<path>`. Playback is fully offline, and the app has no INTERNET permission.

## Shape

```json
{
  "schemaVersion": 1,
  "manifestVersion": "2026-12-12.1",
  "videos": [
    {
      "lessonId": "lesson_l0_v1",
      "version": 1,
      "file": "lessons/L0/lesson_l0_v1-720p.mp4",
      "sha256": "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855",
      "durationMs": 184000,
      "subtitles": "lessons/L0/lesson_l0_v1.fa.vtt",
      "subtitleLanguage": "fa",
      "thumbnail": "lessons/L0/lesson_l0_v1.webp"
    }
  ]
}
```

| Field | Type | Required | Rule |
|---|---|---|---|
| `schemaVersion` | int | yes | Must be `1`. Any other value is rejected. |
| `manifestVersion` | string | no | Free-form label of the pack, for diagnostics. |
| `videos[].lessonId` | string | yes | The lesson `id` from `assets/curriculum/mvp_curriculum_v1.json` (`lesson_l0_v1` … `lesson_l5_v1`). Must be unique in the manifest. |
| `videos[].version` | int | yes | ≥ 1. Raise it whenever the video is re-rendered. |
| `videos[].file` | string | yes | A relative path ending in `.mp4` or `.webm`. No leading `/`, no `..`, no `\`, no `scheme://`, no empty segments. |
| `videos[].sha256` | string | yes | SHA-256 of the video file, 64 hex characters, compared case-insensitively. |
| `videos[].durationMs` | long | yes | > 0. Used for the timeline before the player reports the real duration. |
| `videos[].subtitles` | string | **yes** | A relative path to a **WebVTT** (`.vtt`) Persian subtitle file. A video without subtitles is rejected. |
| `videos[].subtitleLanguage` | string | no | BCP-47, default `fa`. |
| `videos[].thumbnail` | string | no | A relative path, image. |

Unknown keys are ignored, so the factory may add fields such as `codec`, `width`, `height`, `sizeBytes` or `renditions`. The parser is strict on everything above. One bad entry invalidates the whole manifest, and the app then shows "فهرست ویدئوهای درس نامعتبر است" instead of playing anything.

## Behaviour in the app

1. The lesson screen shows a «ویدئوی آموزشی درس» button (≥48dp) below the action row whenever a lesson (not the diagnostic) is open. Tapping it opens a full-screen overlay. The lesson session is kept, and Back or close returns to the same exercise.
2. The app runs `LessonMediaRepository.resolve(lessonId)` on the IO dispatcher:
   - If there is no manifest or no entry, it returns `NoVideo` and shows the honest state **«ویدئوی این درس به‌زودی»** (with Hana). It never plays a placeholder video.
   - If the manifest is invalid, it returns `ManifestInvalid` and shows a Persian error.
   - If the video or subtitle file is missing, it returns `FileMissing` and shows a Persian error.
   - If the SHA-256 does not match, it returns `ChecksumMismatch`, shows a Persian error and **does not play**.
   - If everything checks out, it returns `Ready` and plays with Media3 ExoPlayer, with the VTT side-loaded as the default text track (`fa`).
3. The controls are custom Compose buttons, each ≥48dp (play/pause 64dp), with Persian content descriptions: play/pause, ±10 s, a subtitle on/off toggle and a seek slider with a Persian state description. The page layout is RTL. Following Material's bidi guidance for media, the time axis (slider and transport buttons) stays LTR.
4. Playback pauses on `ON_PAUSE`, and the player is released when the overlay closes.

## For the video factory (WS3)

- Write `media-manifest.json` with paths relative to the folder that will become `media/` (in assets or in the download pack).
- Compute `sha256` over the **final encoded file** that ships, after any remux.
- Ship the `.vtt` (not only `.srt`) next to each video.
- Do not commit large video binaries to the app repo until the size and delivery decision (bundled vs download) is made. The empty bundled manifest is deliberate.
