#!/usr/bin/env python3
"""Regenerate SHA256SUMS.txt from every tracked file (git ls-files), except SHA256SUMS.txt itself.
Usage: python3 tools/ci/gen_sha256sums.py   (run from the repo root, then commit the result)."""
import hashlib, subprocess
tracked = sorted(t for t in subprocess.run(["git", "ls-files"], capture_output=True, text=True, check=True).stdout.splitlines()
                 if not t.endswith("SHA256SUMS.txt"))
with open("SHA256SUMS.txt", "w", encoding="utf-8", newline="\n") as f:
    for p in tracked:
        f.write(f"{hashlib.sha256(open(p, 'rb').read()).hexdigest()}  {p}\n")
print(f"SHA256SUMS.txt: {len(tracked)} files")
