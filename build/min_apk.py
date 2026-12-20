#!/usr/bin/env python3
"""Builds a deliberately minimal APK (no resource table, tiny manifest) as a
fallback / diagnostic variant when a richer build is rejected by the installer."""
import os
import shutil
import struct
import subprocess
import sys
import zipfile

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(HERE)
sys.path.insert(0, HERE)

from binres import build_axml  # noqa: E402
from fwattrs import FW  # noqa: E402

JAVA_HOME = "/usr/lib/jvm/java-17-openjdk-arm64"
JAVA = os.path.join(JAVA_HOME, "bin", "java")
OUT = os.path.join(ROOT, "build", "out")
DEXDIR = os.path.join(ROOT, "build", "dex")
APKSIG = "/root/tools/apksig.jar"
KS = os.path.join(ROOT, "build", "sumi.keystore")
PACKAGE = "app.sumi.store"


def manifest_bytes():
    tree = {
        "tag": "manifest",
        "attrs": [
            ("xmlns:android", "http://schemas.android.com/apk/res/android"),
            ("package", PACKAGE),
            ("android:versionCode", "194"),
            ("android:versionName", "1.9.4"),
        ],
        "children": [
            {"tag": "uses-sdk", "attrs": [("android:minSdkVersion", "23"),
                                          ("android:targetSdkVersion", "33")]},
            {"tag": "uses-permission", "attrs": [("android:name", "android.permission.INTERNET")]},
            {
                "tag": "application",
                "attrs": [
                    ("android:label", "Sumi Store"),
                    ("android:icon", "@android:drawable/sym_def_app_icon"),
                    ("android:allowBackup", "false"),
                ],
                "children": [
                    {
                        "tag": "activity",
                        "attrs": [
                            ("android:name", ".MainActivity"),
                            ("android:exported", "true"),
                        ],
                        "children": [
                            {
                                "tag": "intent-filter",
                                "attrs": [],
                                "children": [
                                    {"tag": "action",
                                     "attrs": [("android:name", "android.intent.action.MAIN")]},
                                    {"tag": "category",
                                     "attrs": [("android:name", "android.intent.category.LAUNCHER")]},
                                ],
                            }
                        ],
                    }
                ],
            },
        ],
    }
    return build_axml(tree, FW, lambda ref: 0)


def main():
    dex = os.path.join(DEXDIR, "classes.dex")
    if not os.path.exists(dex):
        raise SystemExit("run build.py first so classes.dex exists")
    unsigned = os.path.join(OUT, "sumi-min.apk")
    with zipfile.ZipFile(unsigned, "w") as z:
        zi = zipfile.ZipInfo("AndroidManifest.xml", date_time=(2026, 1, 1, 0, 0, 0))
        zi.compress_type = zipfile.ZIP_DEFLATED
        z.writestr(zi, manifest_bytes())
        zi2 = zipfile.ZipInfo("classes.dex", date_time=(2026, 1, 1, 0, 0, 0))
        zi2.compress_type = zipfile.ZIP_DEFLATED
        z.writestr(zi2, open(dex, "rb").read())
    signed = os.path.join(OUT, "Sumi-1.9.4-min.apk")
    subprocess.run([JAVA, "-cp", APKSIG + ":" + os.path.join(ROOT, "build", "signer"),
                    "Sign", unsigned, signed, KS, "sumistore", "sumi"], check=True)
    print("min apk ->", signed)


if __name__ == "__main__":
    main()
