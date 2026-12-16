#!/usr/bin/env python3
"""G41: Android Lint gate. Fails on any lint error, and on any warning/information that is not in
governance/LINT-ALLOWLIST.json (matched by issue id + file + a stable key from the message).
Each allowlist entry carries severity, reason, owner and the condition under which it is removed,
so nothing hides behind an opaque baseline. Usage: lint_gate.py <lint-results.xml> [allowlist]"""
import json, re, sys
import xml.etree.ElementTree as ET
xmlp = sys.argv[1]
allow = json.load(open(sys.argv[2] if len(sys.argv) > 2 else "governance/LINT-ALLOWLIST.json", encoding="utf-8"))
entries = allow["entries"]
for e in entries:
    for k in ("id", "file", "key", "severity", "reason", "owner", "removeWhen"):
        assert str(e.get(k, "")).strip(), f"allowlist entry missing {k}: {e}"
issues = ET.parse(xmlp).getroot().findall("issue")
used = set(); bad = []
for i in issues:
    loc = i.find("location")
    f = (loc.get("file") if loc is not None else "") or ""
    f = re.sub(r"^.*?/(app|core-domain)/", r"\1/", f)
    sev, iid, msg = i.get("severity"), i.get("id"), i.get("message", "")
    if sev in ("Error", "Fatal"):
        bad.append(f"ERROR {iid} {f}: {msg}"); continue
    hit = next((n for n, e in enumerate(entries) if e["id"] == iid and e["file"] == f and e["key"] in msg), None)
    if hit is None:
        bad.append(f"NEW {sev} {iid} {f}:{loc.get('line') if loc is not None else ''} {msg}")
    else:
        used.add(hit)
stale = [entries[n] for n in range(len(entries)) if n not in used]
print(f"lint gate: {len(issues)} issues, {len(used)} allowlisted, {len(bad)} not allowed, {len(stale)} stale allowlist entries")
for b in bad: print(b)
for s in stale: print(f"STALE (fixed? remove from allowlist): {s['id']} {s['file']} {s['key']}")
sys.exit(1 if bad or stale else 0)
