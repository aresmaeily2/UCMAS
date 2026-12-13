#!/usr/bin/env python3
"""Gate 9b/15: inspect the merged manifest of a built APK with aapt2 and enforce the child-data policy:
no INTERNET / location / contacts / camera / mic / storage / ad-id permissions, allowBackup=false,
only the launcher activity exported. Prints package, versions, SDKs and permission list.
usage: check_apk_manifest.py <aapt2> <apk> [--expect-release]"""
import re, subprocess, sys
aapt2, apk = sys.argv[1], sys.argv[2]
badging = subprocess.run([aapt2, "dump", "badging", apk], capture_output=True, text=True, check=True).stdout
xmltree = subprocess.run([aapt2, "dump", "xmltree", "--file", "AndroidManifest.xml", apk], capture_output=True, text=True, check=True).stdout
def field(pattern):
    m = re.search(pattern, badging)
    return m.group(1) if m else None
pkg_name = field(r"package: name='([^']+)'")
version_code = field(r"versionCode='([^']+)'")
version_name = field(r"versionName='([^']*)'")
min_sdk = field(r"(?:minSdkVersion|sdkVersion):'(\d+)'")
target_sdk = field(r"targetSdkVersion:'(\d+)'")
perms = sorted(set(re.findall(r"uses-permission(?:-sdk-23)?: name='([^']+)'", badging)))
print(f"package={pkg_name} versionCode={version_code} versionName={version_name} minSdk={min_sdk} targetSdk={target_sdk}")
if None in (pkg_name, version_code, min_sdk, target_sdk):
    print("could not parse badging; first lines:\n" + "\n".join(badging.splitlines()[:6])); sys.exit(1)
print("permissions:", perms)
FORBIDDEN = ["android.permission.INTERNET", "android.permission.ACCESS_FINE_LOCATION", "android.permission.ACCESS_COARSE_LOCATION",
             "android.permission.READ_CONTACTS", "android.permission.CAMERA", "android.permission.RECORD_AUDIO",
             "android.permission.READ_EXTERNAL_STORAGE", "android.permission.WRITE_EXTERNAL_STORAGE",
             "com.google.android.gms.permission.AD_ID", "android.permission.READ_PHONE_STATE", "android.permission.GET_ACCOUNTS"]
errs = [f"forbidden permission {p}" for p in perms if p in FORBIDDEN]
if pkg_name != "ir.abacus.kids": errs.append("unexpected package id")
if re.search(r"allowBackup\(0x[0-9a-f]+\)=\(type 0x12\)0xffffffff", xmltree): errs.append("allowBackup must be false")
# exported components: every element with exported=true must be the launcher activity
blocks = re.split(r"\n\s*E: ", xmltree)
for b in blocks:
    name = re.search(r'android:name\(0x[0-9a-f]+\)="([^"]+)"', b)
    if re.match(r"(activity|service|receiver|provider|activity-alias)", b) and re.search(r"exported\(0x[0-9a-f]+\)=\(type 0x12\)0xffffffff", b):
        n = name.group(1) if name else "?"
        if not n.endswith("MainActivity") and "androidx.profileinstaller" not in n:
            errs.append(f"exported component {n}")
if "--expect-release" in sys.argv and "application-debuggable" in badging: errs.append("release APK is debuggable")
print(f"manifest check: {len(errs)} problems")
for e in errs: print(e)
sys.exit(1 if errs else 0)
