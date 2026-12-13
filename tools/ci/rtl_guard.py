#!/usr/bin/env python3
"""Gate 13a (issue #3 regression guard, static part). Fails when RTL-unsafe patterns appear:
 - absolute left/right alignment or padding in Compose (TextAlign.Left/Right, Alignment.*Left/Right,
   AbsoluteAlignment, absolutePadding, Arrangement.Absolute, forced LayoutDirection.Ltr)
 - left/right gravity/margins in XML resources
 - android:supportsRtl missing or not true
 - Latin digits inside Persian user-facing strings (except format args and Latin codes like FR-12)
Intentional exceptions live in ALLOW with a reason. This guard does not change the two
owner-pending ambiguities of issue #3; it only blocks new regressions."""
import os, re, sys, xml.etree.ElementTree as ET
ALLOW = {
    # Material guidance: media transport (seek bar / time) stays LTR inside an RTL UI.
    ("app/src/main/kotlin/ir/abacus/kids/ui/video/LessonVideoScreen.kt", "LayoutDirection.Ltr"),
}
KT = re.compile(r"TextAlign\.(Left|Right)\b|Alignment\.(Top|Bottom|Center)?(Left|Right)\b|AbsoluteAlignment|absolutePadding|Arrangement\.Absolute|LayoutDirection\.Ltr")
XMLP = re.compile(r'gravity="[^"]*\b(left|right)\b|layout_margin(Left|Right)|padding(Left|Right)|layout_alignParent(Left|Right)|drawable(Left|Right)')
errs = []
for base in ("app/src/main/kotlin", "core-domain/src/main/kotlin"):
    for dp, _, fs in os.walk(base):
        for f in fs:
            if not f.endswith(".kt"): continue
            p = os.path.join(dp, f)
            for n, line in enumerate(open(p, encoding="utf-8"), 1):
                code = line.split("//", 1)[0]
                for mt in KT.finditer(code):
                    tok = mt.group(0)
                    if (p, tok) not in ALLOW:
                        errs.append(f"{p}:{n}: RTL-unsafe `{tok}`")
for dp, _, fs in os.walk("app/src/main/res"):
    for f in fs:
        if f.endswith(".xml"):
            p = os.path.join(dp, f)
            for n, line in enumerate(open(p, encoding="utf-8"), 1):
                if XMLP.search(line): errs.append(f"{p}:{n}: absolute left/right in XML")
man = open("app/src/main/AndroidManifest.xml", encoding="utf-8").read()
if 'android:supportsRtl="true"' not in man: errs.append("AndroidManifest: supportsRtl must be true")
for e in ET.parse("app/src/main/res/values/strings.xml").getroot():
    txt = "".join(e.itertext())
    if e.get("translatable") == "false" or not re.search("[\u0600-\u06FF]", txt): continue
    s = re.sub(r"%\d+\$[sdf]|%[sdf]", "", txt)
    s = re.sub(r"\b[A-Za-z]+[-_]?\d+\b", "", s)  # Latin requirement codes such as FR-12
    if re.search(r"[0-9]", s): errs.append(f"strings.xml {e.get('name')}: Latin digit in Persian text")
print(f"RTL guard: {len(errs)} problems")
for x in errs: print(x)
sys.exit(1 if errs else 0)
