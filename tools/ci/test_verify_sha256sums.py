#!/usr/bin/env python3
"""Negative tests for Gate 12 (verify_sha256sums.py), run in a throw-away git repo.
Proves the gate passes on a clean tree and FAILS on: an unlisted new file, a wrong hash, a deleted file."""
import hashlib, os, shutil, subprocess, sys, tempfile
HERE = os.path.dirname(os.path.abspath(__file__))
VERIFY = os.path.join(HERE, "verify_sha256sums.py")

def run(cwd, *cmd):
    return subprocess.run(list(cmd), cwd=cwd, capture_output=True, text=True)

def write_sums(d, files):
    with open(os.path.join(d, "SHA256SUMS.txt"), "w") as f:
        for p in files:
            f.write(f"{hashlib.sha256(open(os.path.join(d, p), 'rb').read()).hexdigest()}  {p}\n")

def fresh():
    d = tempfile.mkdtemp(prefix="sha_gate_")
    run(d, "git", "init", "-q")
    os.makedirs(os.path.join(d, "sub"))
    for p, c in [("a.txt", "alpha"), ("sub/b.kt", "class B")]:
        open(os.path.join(d, p), "w").write(c)
    write_sums(d, ["a.txt", "sub/b.kt"])
    run(d, "git", "add", "-A")
    return d

def gate(d):
    r = run(d, sys.executable, VERIFY)
    return r.returncode, r.stdout

failures = []
def expect(name, d, code, needle=None):
    rc, out = gate(d)
    ok = rc == code and (needle is None or needle in out)
    print(("PASS " if ok else "FAIL ") + f"{name}: exit={rc}" + ("" if ok else f"\n{out}"))
    if not ok:
        failures.append(name)
    shutil.rmtree(d, ignore_errors=True)

expect("clean tree passes", fresh(), 0)

d = fresh(); open(os.path.join(d, "new.kt"), "w").write("x"); run(d, "git", "add", "new.kt")
expect("unlisted tracked file fails", d, 1, "TRACKED_NOT_LISTED new.kt")

d = fresh(); open(os.path.join(d, "a.txt"), "w").write("tampered")
expect("wrong hash fails", d, 1, "MISMATCH a.txt")

d = fresh(); r = run(d, "git", "rm", "-q", "-f", "sub/b.kt"); assert r.returncode == 0, r.stderr
expect("file removed from git but still listed fails", d, 1, "LISTED_BUT_MISSING sub/b.kt")

d = fresh(); os.remove(os.path.join(d, "sub/b.kt"))
expect("file deleted from disk fails", d, 1, "LISTED_BUT_MISSING sub/b.kt")

TOTAL = 5
print(f"{TOTAL - len(failures)}/{TOTAL} gate self-tests passed")
sys.exit(1 if failures else 0)
