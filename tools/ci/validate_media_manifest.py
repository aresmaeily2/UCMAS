#!/usr/bin/env python3
"""Gate 11: bundled media manifest is consistent with the files in assets/media.
Each lesson must have an MP4 (sha256 + size match), a Persian WebVTT (sha256 match, WEBVTT header,
monotonic cues inside the video) and a WebP thumbnail (sha256 match, RIFF/WEBP header).
No placeholder: every file must be non-trivial in size."""
import hashlib, json, os, re, sys
root = "app/src/main/assets/media"
m = json.load(open(os.path.join(root, "media-manifest.json"), encoding="utf-8"))
errs = []
def sha(p): return hashlib.sha256(open(p, "rb").read()).hexdigest()
def t(x):
    parts = [float(y) for y in x.split(":")]
    return sum(v * 60 ** i for i, v in enumerate(reversed(parts)))
lessons = m.get("lessons", [])
if not lessons:
    errs.append("manifest has no lessons")
for L in lessons:
    lid = L.get("lessonId", "?")
    if "independent" not in L.get("contentLabel", ""):
        errs.append(f"{lid}: contentLabel must mark content as independent (no official UCMAS content)")
    v = L["variants"]["mobile"]; f = os.path.join(root, v["file"])
    if not os.path.isfile(f): errs.append(f"{lid}: missing {f}"); continue
    if os.path.getsize(f) != v["sizeBytes"]: errs.append(f"{lid}: size mismatch {f}")
    if os.path.getsize(f) < 500_000: errs.append(f"{lid}: video suspiciously small (placeholder?)")
    if sha(f) != v["sha256"]: errs.append(f"{lid}: sha256 mismatch {f}")
    for s in L.get("subtitles", []):
        sp = os.path.join(root, s["file"])
        if not os.path.isfile(sp): errs.append(f"{lid}: missing {sp}"); continue
        if sha(sp) != s["sha256"]: errs.append(f"{lid}: sha256 mismatch {sp}")
        txt = open(sp, encoding="utf-8").read()
        if not txt.startswith("WEBVTT"): errs.append(f"{lid}: {sp} not WebVTT")
        if s.get("lang") != "fa" or not re.search("[\u0600-\u06FF]", txt): errs.append(f"{lid}: subtitle not Persian")
        cues = [(t(a), t(b)) for a, b in re.findall(r"([\d:]+\.\d{3}) --> ([\d:]+\.\d{3})", txt)]
        if not cues: errs.append(f"{lid}: no cues")
        for i, (a, b) in enumerate(cues):
            if a >= b: errs.append(f"{lid}: cue {i} non-positive")
            if i and a < cues[i - 1][1] - 0.001: errs.append(f"{lid}: cue {i} overlaps previous")
        if cues and cues[-1][1] > v["durationSec"] + 0.05: errs.append(f"{lid}: cue beyond video end")
    if not L.get("subtitles"): errs.append(f"{lid}: no subtitles")
    th = L.get("thumbnail")
    if not th: errs.append(f"{lid}: no thumbnail"); continue
    tp = os.path.join(root, th["file"])
    if not os.path.isfile(tp): errs.append(f"{lid}: missing {tp}"); continue
    if sha(tp) != th["sha256"]: errs.append(f"{lid}: sha256 mismatch {tp}")
    head = open(tp, "rb").read(12)
    if head[:4] != b"RIFF" or head[8:12] != b"WEBP": errs.append(f"{lid}: thumbnail not WebP")
print(f"media manifest: {len(lessons)} lessons, {len(errs)} problems")
for e in errs: print(e)
sys.exit(1 if errs else 0)
