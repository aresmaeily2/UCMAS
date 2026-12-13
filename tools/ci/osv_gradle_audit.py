#!/usr/bin/env python3
"""Gate 10: dependency audit. Parses `gradlew dependencies` output for the given configuration
(e.g. releaseRuntimeClasspath = what ships in the APK), queries OSV (api.osv.dev querybatch)
for every resolved Maven coordinate and fails on any known vulnerability not listed in
tools/ci/osv-allowlist.txt (format: <GHSA/CVE id> <reason>). Network errors exit 2 (infra, not app).
usage: osv_gradle_audit.py <dependencies.txt>"""
import json, re, sys, urllib.request
txt = open(sys.argv[1], encoding="utf-8").read()
coords = set()
for m in re.finditer(r"[+\\]--- ([\w.\-]+):([\w.\-]+):([\w.\-]+)(?: -> ([\w.\-]+))?", txt):
    g, a, v, r = m.groups(); coords.add((g, a, r or v))
for m in re.finditer(r"[+\\]--- ([\w.\-]+):([\w.\-]+) -> ([\w.\-]+)", txt):
    coords.add(m.groups())
coords = sorted(c for c in coords if not c[2].startswith("{"))
allow = {}
try:
    for line in open("tools/ci/osv-allowlist.txt", encoding="utf-8"):
        if line.strip() and not line.startswith("#"):
            k, _, why = line.strip().partition(" "); allow[k] = why
except FileNotFoundError:
    pass
q = {"queries": [{"package": {"name": f"{g}:{a}", "ecosystem": "Maven"}, "version": v} for g, a, v in coords]}
try:
    req = urllib.request.Request("https://api.osv.dev/v1/querybatch", data=json.dumps(q).encode(), headers={"Content-Type": "application/json"})
    res = json.load(urllib.request.urlopen(req, timeout=60))["results"]
except Exception as e:
    print(f"INFRA: OSV unreachable: {e}"); sys.exit(2)
found = []
for (g, a, v), r in zip(coords, res):
    for vuln in r.get("vulns", []) or []:
        found.append((vuln["id"], f"{g}:{a}:{v}"))
print(f"OSV audit: {len(coords)} coordinates, {len(found)} findings")
bad = 0
for vid, c in found:
    tag = "ALLOWED" if vid in allow else "VULN"
    if tag == "VULN": bad += 1
    print(f"{tag} {vid} {c} {allow.get(vid, '')}")
sys.exit(1 if bad else 0)
