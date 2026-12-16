#!/usr/bin/env python3
"""G11 (ADR-18): once app/src/test/golden/REQUIRED exists, every golden image named in
GoldenScreensTest must be committed (no silent baseline deletion), and no stray image may sit
in the golden directory. Before the first reviewed baseline the guard only lists the expected names."""
import os, re, sys
test = "app/src/test/kotlin/ir/abacus/kids/ui/golden/GoldenScreensTest.kt"
gdir = "app/src/test/golden"
names = sorted(set(re.findall(r'golden\("(g\d\d_[a-z0-9_]+)"', open(test, encoding="utf-8").read())))
have = sorted(f[:-4] for f in os.listdir(gdir) if f.endswith(".png")) if os.path.isdir(gdir) else []
required = os.path.isfile(os.path.join(gdir, "REQUIRED"))
errs = []
if required:
    errs += [f"missing golden {n}.png" for n in names if n not in have]
errs += [f"stray golden {h}.png (not produced by GoldenScreensTest)" for h in have if h not in names]
print(f"golden guard: {len(names)} expected, {len(have)} committed, required={required}, {len(errs)} problems")
for e in errs: print(e)
sys.exit(1 if errs else 0)
