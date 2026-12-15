#!/usr/bin/env python3
"""Gate 12 (G34): asset QA against governance/ASSET-CATALOG.json.
Fails on: file in a scanned root with no catalog record (orphan); record with no file; sha256 mismatch;
duplicate content (same sha256 under two paths); missing origin/licence/approval; placeholder or test
asset names or trivially small files; broken MP4 (no ftyp/moov); invalid WebVTT; non-WebP thumbnail;
lesson/curriculum version mismatch between curriculum, media manifest and catalog.
Usage: asset_qa.py [repo_root]"""
import hashlib, json, os, re, sys

root = sys.argv[1] if len(sys.argv) > 1 else "."
P = lambda *a: os.path.join(root, *a)
errs = []
cat = json.load(open(P("governance/ASSET-CATALOG.json"), encoding="utf-8"))
assets = cat.get("assets", [])
by_file = {}
for a in assets:
    for k in ("id", "kind", "file", "sha256", "version", "origin", "license", "approval"):
        if not str(a.get(k, "")).strip():
            errs.append(f"{a.get('id', '?')}: missing {k}")
    if a.get("file") in by_file:
        errs.append(f"{a['file']}: listed twice")
    by_file[a.get("file")] = a
ids = [a.get("id") for a in assets]
for i in set(x for x in ids if ids.count(x) > 1):
    errs.append(f"duplicate id {i}")

def sha(p):
    return hashlib.sha256(open(p, "rb").read()).hexdigest()

ignore = {"media-manifest.json"}
for sr in cat.get("scanRoots", []):
    for dp, _, fs in os.walk(P(sr)):
        for f in fs:
            rel = os.path.relpath(os.path.join(dp, f), root).replace(os.sep, "/")
            if f in ignore:
                continue
            if rel not in by_file:
                errs.append(f"orphan: {rel} has no catalog record")

seen = {}
for a in assets:
    f = a.get("file", "")
    fp = P(f)
    if not os.path.isfile(fp):
        errs.append(f"{a.get('id')}: file missing {f}")
        continue
    h = sha(fp)
    if h != a.get("sha256"):
        errs.append(f"{a.get('id')}: sha256 mismatch {f}")
    if h in seen:
        errs.append(f"duplicate content: {f} == {seen[h]}")
    seen[h] = f
    low = os.path.basename(f).lower()
    if re.search(r"placeholder|dummy|sample|test|todo|temp|lorem", low):
        errs.append(f"{a.get('id')}: placeholder/test asset name {f}")
    size = os.path.getsize(fp)
    minimum = {"video": 500_000, "character": 5_000, "thumbnail": 2_000, "font": 10_000, "subtitle": 200}.get(a.get("kind"), 1)
    if size < minimum:
        errs.append(f"{a.get('id')}: suspiciously small ({size} B) — placeholder?")
    data = open(fp, "rb").read(4096)
    kind = a.get("kind")
    if kind == "video":
        whole = open(fp, "rb").read()
        if whole[4:8] != b"ftyp" or b"moov" not in whole:
            errs.append(f"{a.get('id')}: broken MP4 (ftyp/moov missing)")
    elif kind == "subtitle":
        txt = open(fp, encoding="utf-8", errors="replace").read()
        if not txt.startswith("WEBVTT") or "-->" not in txt:
            errs.append(f"{a.get('id')}: invalid WebVTT")
    elif kind in ("thumbnail", "character"):
        if data[:4] != b"RIFF" or data[8:12] != b"WEBP":
            errs.append(f"{a.get('id')}: not a WebP image")
    elif kind == "font":
        if data[:4] not in (b"\x00\x01\x00\x00", b"OTTO", b"true"):
            errs.append(f"{a.get('id')}: not a TrueType/OpenType font")

# lesson / media / curriculum version consistency
cur = json.load(open(P("app/src/main/assets/curriculum/mvp_curriculum_v1.json"), encoding="utf-8"))
man = json.load(open(P("app/src/main/assets/media/media-manifest.json"), encoding="utf-8"))
mlessons = {L["lessonId"]: L for L in man.get("lessons", [])}
for L in cur.get("lessons", []):
    ml = mlessons.get(L["id"])
    if not ml:
        errs.append(f"{L['id']}: curriculum lesson has no media")
        continue
    if ml.get("skillId") != L.get("skillId"):
        errs.append(f"{L['id']}: media skillId {ml.get('skillId')} != curriculum {L.get('skillId')}")
    if ml.get("curriculumVersion") != cur.get("curriculumVersion"):
        errs.append(f"{L['id']}: media curriculumVersion {ml.get('curriculumVersion')} != {cur.get('curriculumVersion')}")
for lid, ml in mlessons.items():
    for a in assets:
        if a.get("lessonId") == lid:
            if a.get("version") != ml.get("assetVersion") or a.get("lessonVersion") != ml.get("lessonVersion"):
                errs.append(f"{a['id']}: catalog version != media manifest ({ml.get('assetVersion')}/{ml.get('lessonVersion')})")

print(f"asset QA: {len(assets)} catalog assets, {len(errs)} problems")
for e in errs:
    print(e)
sys.exit(1 if errs else 0)
