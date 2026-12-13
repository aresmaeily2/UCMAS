#!/usr/bin/env python3
"""Gate 12: every tracked file is listed in SHA256SUMS.txt and every hash matches.
Fails on a wrong hash, a listed file that is missing, or a tracked file that is not listed."""
import hashlib, subprocess, sys
listed = {}
for line in open("SHA256SUMS.txt", encoding="utf-8"):
    line = line.rstrip("\n")
    if not line.strip():
        continue
    h, p = line.split(None, 1)
    listed[p.lstrip("*").strip()] = h
tracked = set(subprocess.run(["git", "ls-files"], capture_output=True, text=True, check=True).stdout.splitlines())
tracked = {t for t in tracked if not t.endswith("SHA256SUMS.txt")}
bad = []
for p, h in sorted(listed.items()):
    try:
        if hashlib.sha256(open(p, "rb").read()).hexdigest() != h:
            bad.append(f"MISMATCH {p}")
    except FileNotFoundError:
        bad.append(f"LISTED_BUT_MISSING {p}")
for p in sorted(tracked - set(listed)):
    bad.append(f"TRACKED_NOT_LISTED {p}")
print(f"SHA256SUMS: {len(listed)} listed, {len(tracked)} tracked, {len(bad)} problems")
for b in bad:
    print(b)
sys.exit(1 if bad else 0)
