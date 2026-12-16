#!/usr/bin/env python3
"""Negative tests for asset_qa.py: each mutation of a temp copy must make the gate fail."""
import json, os, shutil, subprocess, sys, tempfile

SRC = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
GATE = os.path.join(SRC, "tools", "ci", "asset_qa.py")
NEED = ["governance", "app/src/main/assets", "app/src/main/res/drawable-nodpi", "app/src/main/res/font"]

def copy():
    d = tempfile.mkdtemp()
    for n in NEED:
        shutil.copytree(os.path.join(SRC, n), os.path.join(d, n))
    return d

def run(d):
    return subprocess.run([sys.executable, GATE, d], capture_output=True, text=True)

def cat(d):
    p = os.path.join(d, "governance/ASSET-CATALOG.json")
    return p, json.load(open(p, encoding="utf-8"))

def save(p, c):
    json.dump(c, open(p, "w", encoding="utf-8"), ensure_ascii=False)

cases = {}
def case(f):
    cases[f.__name__] = f
    return f

@case
def orphan_file(d):
    open(os.path.join(d, "app/src/main/res/drawable-nodpi/hana_extra.webp"), "wb").write(b"RIFF\0\0\0\0WEBP" + b"x" * 6000)
@case
def record_without_file(d):
    os.remove(os.path.join(d, "app/src/main/res/drawable-nodpi/hana_happy.webp"))
@case
def wrong_hash(d):
    p, c = cat(d); c["assets"][0]["sha256"] = "0" * 64; save(p, c)
@case
def corrupt_video(d):
    p, c = cat(d)
    v = next(a for a in c["assets"] if a["kind"] == "video")
    fp = os.path.join(d, v["file"]); data = bytearray(open(fp, "rb").read()); data[4:8] = b"xxxx"
    open(fp, "wb").write(bytes(data))
@case
def invalid_subtitle(d):
    p, c = cat(d)
    s = next(a for a in c["assets"] if a["kind"] == "subtitle")
    open(os.path.join(d, s["file"]), "w").write("hello")
@case
def duplicate_file(d):
    p, c = cat(d)
    src = os.path.join(d, "app/src/main/res/drawable-nodpi/hana_happy.webp")
    shutil.copy(src, os.path.join(d, "app/src/main/res/drawable-nodpi/hana_copy.webp"))
    r = dict(c["assets"][[a["id"] for a in c["assets"]].index("hana_happy")]); r["id"] = "hana_copy"; r["file"] = "app/src/main/res/drawable-nodpi/hana_copy.webp"
    c["assets"].append(r); save(p, c)
@case
def missing_license(d):
    p, c = cat(d); c["assets"][0]["license"] = ""; save(p, c)
@case
def placeholder_asset(d):
    p, c = cat(d)
    shutil.copy(os.path.join(d, "app/src/main/res/drawable-nodpi/hana_happy.webp"), os.path.join(d, "app/src/main/res/drawable-nodpi/placeholder_hana.webp"))
    with open(os.path.join(d, "app/src/main/res/drawable-nodpi/placeholder_hana.webp"), "ab") as f: f.write(b"\0")
    import hashlib
    h = hashlib.sha256(open(os.path.join(d, "app/src/main/res/drawable-nodpi/placeholder_hana.webp"), "rb").read()).hexdigest()
    r = dict(c["assets"][0]); r.update(id="placeholder_hana", kind="character", file="app/src/main/res/drawable-nodpi/placeholder_hana.webp", sha256=h); r.pop("lessonId", None)
    c["assets"].append(r); save(p, c)
@case
def lesson_version_mismatch(d):
    p, c = cat(d)
    v = next(a for a in c["assets"] if a.get("lessonId"))
    v["lessonVersion"] = 99; save(p, c)

ok = run(copy_ := copy())
assert ok.returncode == 0, "baseline must pass:\n" + ok.stdout
print("baseline: PASS")
bad = 0
for name, mutate in cases.items():
    d = copy(); mutate(d); r = run(d)
    status = "FAIL as expected" if r.returncode != 0 else "UNEXPECTED PASS"
    if r.returncode == 0: bad += 1
    print(f"{name}: {status} — {r.stdout.strip().splitlines()[-1] if r.stdout.strip() else ''}")
    shutil.rmtree(d)
sys.exit(1 if bad else 0)
