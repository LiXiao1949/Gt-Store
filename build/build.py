#!/usr/bin/env python3
"""Sumi Store APK build driver: javac -> d8 -> zip -> apksig.

Usage: python3 build/build.py [--version-name 1.9.4] [--version-code 194]
"""
import os
import shutil
import struct
import subprocess
import sys
import zipfile

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(HERE)
sys.path.insert(0, HERE)

from binres import ResourceTable, build_axml  # noqa: E402
from fwattrs import FW  # noqa: E402

JAVA_HOME = "/usr/lib/jvm/java-17-openjdk-arm64"
JAVA = os.path.join(JAVA_HOME, "bin", "java")
JAVAC = os.path.join(JAVA_HOME, "bin", "javac")
JAR = os.path.join(JAVA_HOME, "bin", "jar")
KEYTOOL = os.path.join(JAVA_HOME, "bin", "keytool")
TOOLS = "/root/tools"
ANDROID_JAR = os.path.join(TOOLS, "android-35", "android.jar")
R8 = os.path.join(TOOLS, "r8.jar")
APKSIG = os.path.join(TOOLS, "apksig.jar")

OUT = os.path.join(ROOT, "build", "out")
CLASSES = os.path.join(ROOT, "build", "classes")
DEXDIR = os.path.join(ROOT, "build", "dex")
KS = os.path.join(ROOT, "build", "sumi.keystore")
ALIAS = "sumi"
STOREPASS = "sumistore"

PACKAGE = "app.sumi.store"
VERSION_NAME = "1.9.4"
VERSION_CODE = "194"


def sh(cmd, **kw):
    print("+", " ".join(cmd) if isinstance(cmd, list) else cmd)
    r = subprocess.run(cmd, shell=isinstance(cmd, str), **kw)
    if r.returncode != 0:
        raise SystemExit("command failed: %s" % cmd)


def make_icon(size, out_path, pad_ratio=0.0, bgless=False):
    from PIL import Image, ImageDraw
    S = size * 4
    img = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    if not bgless:
        # vertical gradient violet -> blue in rounded square
        for y in range(S):
            t = y / max(1, S - 1)
            r = int(0x67 + (0x3D - 0x67) * t)
            g = int(0x50 + (0x5B - 0x50) * t)
            b = int(0xA4 + (0xD9 - 0xA4) * t)
            d.line([(0, y), (S, y)], fill=(r, g, b, 255))
        # rounded mask
        mask = Image.new("L", (S, S), 0)
        ImageDraw.Draw(mask).rounded_rectangle([0, 0, S - 1, S - 1], radius=int(S * 0.22), fill=255)
        img.putalpha(mask)
    # glyph: a stack of three rounded bars forming an "S"-like store shelf + down arrow
    c = int(S * 0.5)
    white = (255, 255, 255, 255)
    lw = int(S * 0.085)
    if bgless:
        s = int(S * (1 - 2 * pad_ratio))
        off = (S - s) // 2
        d.rounded_rectangle([off + s * 0.22, off + s * 0.22, off + s * 0.78, off + s * 0.44],
                            radius=int(s * 0.06), fill=white)
    else:
        d.rounded_rectangle([c - S * 0.24, S * 0.30, c + S * 0.24, S * 0.40],
                            radius=int(S * 0.035), fill=white)
        d.rounded_rectangle([c - S * 0.24, S * 0.45, c + S * 0.24, S * 0.55],
                            radius=int(S * 0.035), fill=(255, 255, 255, 210))
        # arrow down
        aw = lw
        d.line([(c, S * 0.60), (c, S * 0.80)], fill=white, width=aw)
        d.line([(c - S * 0.10, S * 0.705), (c, S * 0.80)], fill=white, width=aw)
        d.line([(c + S * 0.10, S * 0.705), (c, S * 0.80)], fill=white, width=aw)
    img = img.resize((size, size), Image.LANCZOS)
    os.makedirs(os.path.dirname(out_path), exist_ok=True)
    img.save(out_path)


def prepare_resources():
    res = os.path.join(ROOT, "res")
    if os.path.isdir(res):
        shutil.rmtree(res)
    table = ResourceTable(PACKAGE)
    # launcher icon (legacy PNG for pre-26)
    make_icon(192, os.path.join(res, "mipmap-xxxhdpi", "ic_launcher.png"))
    make_icon(48, os.path.join(res, "mipmap-mdpi", "ic_launcher.png"))
    # adaptive icon foreground (with padding) + background color
    make_icon(432, os.path.join(res, "mipmap-xxxhdpi", "ic_launcher_foreground.png"),
              pad_ratio=0.22, bgless=True)
    table.add("mipmap", "ic_launcher", ("file", "res/mipmap-xxxhdpi/ic_launcher.png"),
              {"density": 640})
    table.add("mipmap", "ic_launcher", ("file", "res/mipmap-mdpi/ic_launcher.png"),
              {"density": 160})
    table.add("mipmap", "ic_launcher_foreground",
              ("file", "res/mipmap-xxxhdpi/ic_launcher_foreground.png"), {"density": 640})
    table.add("color", "ic_launcher_background", ("color", "#FF6750A4"))

    # adaptive icon xml -> compiled below as binary xml
    adaptive_xml_path = os.path.join(res, "mipmap-anydpi-v26", "ic_launcher.xml")
    os.makedirs(os.path.dirname(adaptive_xml_path), exist_ok=True)
    adaptive_tree = {
        "tag": "adaptive-icon",
        "attrs": [("xmlns:android", "http://schemas.android.com/apk/res/android")],
        "children": [
            {"tag": "background", "attrs": [("android:drawable", "@color/ic_launcher_background")]},
            {"tag": "foreground", "attrs": [("android:drawable", "@mipmap/ic_launcher_foreground")]},
            {"tag": "monochrome", "attrs": [("android:drawable", "@mipmap/ic_launcher_foreground")]},
        ],
    }
    table.add("mipmap", "ic_launcher", ("file", "res/mipmap-anydpi-v26/ic_launcher.xml"),
              {"density": 0xFFFE, "sdk": 26})
    blob = build_axml(adaptive_tree, FW, lambda ref: table.id_of(ref))
    with open(adaptive_xml_path, "wb") as f:
        f.write(blob)
    return table, res


def build_manifest(table, version_name, version_code, no_res=False):
    manifest = {
        "tag": "manifest",
        "attrs": [
            ("xmlns:android", "http://schemas.android.com/apk/res/android"),
            ("package", PACKAGE),
            ("android:versionCode", version_code),
            ("android:versionName", version_name),
        ],
        "children": [
            {"tag": "uses-sdk", "attrs": [("android:minSdkVersion", "23"),
                                          ("android:targetSdkVersion", "35")]},
            {"tag": "uses-permission", "attrs": [("android:name", "android.permission.INTERNET")]},
            {"tag": "uses-permission", "attrs": [("android:name", "android.permission.ACCESS_NETWORK_STATE")]},
            {"tag": "uses-permission", "attrs": [("android:name", "android.permission.POST_NOTIFICATIONS")]},
            {"tag": "uses-permission", "attrs": [("android:name", "android.permission.FOREGROUND_SERVICE")]},
            {"tag": "uses-permission", "attrs": [("android:name", "android.permission.FOREGROUND_SERVICE_DATA_SYNC")]},
            {"tag": "uses-permission", "attrs": [("android:name", "android.permission.REQUEST_INSTALL_PACKAGES")]},
            {"tag": "uses-permission", "attrs": [("android:name", "android.permission.QUERY_ALL_PACKAGES")]},
            {"tag": "uses-permission", "attrs": [("android:name", "android.permission.RECEIVE_BOOT_COMPLETED")]},
            {"tag": "uses-permission", "attrs": [("android:name", "android.permission.WAKE_LOCK")]},
            {"tag": "uses-permission", "attrs": [("android:name", "android.permission.DELETE_PACKAGES")]},
            {
                "tag": "application",
                "attrs": [
                    ("android:name", ".SumiApp"),
                    ("android:label", "Sumi Store"),
                    ("android:roundIcon", "@android:drawable/sym_def_app_icon"),
                    ("android:icon", "@android:drawable/sym_def_app_icon"),
                    ("android:theme", "@android:style/Theme.Material.NoActionBar"),
                    ("android:supportsRtl", "true"),
                    ("android:allowBackup", "false"),
                    ("android:hardwareAccelerated", "true"),
                    ("android:enableOnBackInvokedCallback", "true"),
                    ("android:usesCleartextTraffic", "true"),
                    ("android:networkSecurityConfig", "@xml/network_security_config"),
                ],
                "children": [
                    {
                        "tag": "activity",
                        "attrs": [
                            ("android:name", ".MainActivity"),
                            ("android:exported", "true"),
                            ("android:launchMode", "1"),
                            ("android:windowSoftInputMode", "16"),
                            ("android:configChanges", "15268"),
                        ],
                        "children": [
                            {
                                "tag": "intent-filter",
                                "attrs": [("android:label", "Sumi Store")],
                                "children": [
                                    {"tag": "action", "attrs": [("android:name", "android.intent.action.MAIN")]},
                                    {"tag": "category", "attrs": [("android:name", "android.intent.category.LAUNCHER")]},
                                ],
                            },
                            {
                                "tag": "intent-filter",
                                "attrs": [],
                                "children": [
                                    {"tag": "action", "attrs": [("android:name", "android.intent.action.VIEW")]},
                                    {"tag": "category", "attrs": [("android:name", "android.intent.category.DEFAULT")]},
                                    {"tag": "category", "attrs": [("android:name", "android.intent.category.BROWSABLE")]},
                                    {"tag": "data", "attrs": [("android:scheme", "sumi")]},
                                ],
                            },
                        ],
                    },
                    {
                        "tag": "service",
                        "attrs": [
                            ("android:name", ".DownloadService"),
                            ("android:exported", "false"),
                            ("android:foregroundServiceType", "1"),
                        ],
                    },
                    {
                        "tag": "receiver",
                        "attrs": [
                            ("android:name", ".InstallReceiver"),
                            ("android:exported", "false"),
                        ],
                    },
                    {
                        "tag": "receiver",
                        "attrs": [
                            ("android:name", ".BootReceiver"),
                            ("android:exported", "false"),
                        ],
                        "children": [
                            {
                                "tag": "intent-filter",
                                "attrs": [],
                                "children": [
                                    {"tag": "action", "attrs": [("android:name", "android.intent.action.BOOT_COMPLETED")]},
                                ],
                            }
                        ],
                    },
                ],
            },
        ],
    }
    if no_res:
        for child in manifest.get("children", []):
            child["attrs"] = [a for a in child.get("attrs", [])
                              if not str(a[1]).startswith("@xml/")]
        for child in manifest.get("children", []):
            for sub in child.get("children", []):
                sub["attrs"] = [a for a in sub.get("attrs", [])
                                if not str(a[1]).startswith("@xml/")]
        return build_axml(manifest, FW, lambda ref: 0)
    return build_axml(manifest, FW, lambda ref: table.id_of(ref))


def write_network_config(res):
    path = os.path.join(res, "xml", "network_security_config.xml")
    os.makedirs(os.path.dirname(path), exist_ok=True)
    tree = {
        "tag": "network-security-config",
        "attrs": [],
        "children": [
            {"tag": "base-config", "attrs": [("cleartextTrafficPermitted", "true")],
             "children": [
                 {"tag": "trust-anchors", "attrs": [],
                  "children": [{"tag": "certificates", "attrs": [("src", "system")]}]},
             ]},
        ],
    }
    with open(path, "wb") as f:
        f.write(build_axml(tree, FW, lambda ref: 0))
    # resource table entry for the xml file
    return "res/xml/network_security_config.xml"


def compile_java():
    if os.path.isdir(CLASSES):
        shutil.rmtree(CLASSES)
    os.makedirs(CLASSES, exist_ok=True)
    sources = []
    for base, _, files in os.walk(os.path.join(ROOT, "src")):
        for f in files:
            if f.endswith(".java"):
                sources.append(os.path.join(base, f))
    sources.sort()
    if not sources:
        raise SystemExit("no java sources")
    print("compiling %d sources" % len(sources))
    argfile = os.path.join(ROOT, "build", "sources.txt")
    with open(argfile, "w") as f:
        f.write("\n".join(sources))
    sh([JAVAC, "-nowarn", "-Xlint:none", "-encoding", "UTF-8",
        "-source", "8", "-target", "8", "-bootclasspath", ANDROID_JAR,
        "-d", CLASSES, "@" + argfile])


def dex():
    if os.path.isdir(DEXDIR):
        shutil.rmtree(DEXDIR)
    os.makedirs(DEXDIR, exist_ok=True)
    classes_jar = os.path.join(ROOT, "build", "classes.jar")
    sh([JAR, "cf", classes_jar, "-C", CLASSES, "."])
    sh([JAVA, "-Xmx3g", "-cp", R8, "com.android.tools.r8.D8",
        "--release", "--min-api", "23", "--lib", ANDROID_JAR,
        "--output", DEXDIR, classes_jar])


def package_apk(manifest_bytes, table, res_dir):
    if os.path.isdir(OUT):
        shutil.rmtree(OUT)
    os.makedirs(OUT, exist_ok=True)
    unsigned = os.path.join(OUT, "sumi-unsigned.apk")
    arsc = None if table is None else table.build()
    dex_bytes = open(os.path.join(DEXDIR, "classes.dex"), "rb").read()

    def entry(name, data, stored=False):
        zi = zipfile.ZipInfo(name, date_time=(2026, 1, 1, 0, 0, 0))
        zi.compress_type = zipfile.ZIP_STORED if stored else zipfile.ZIP_DEFLATED
        zi.external_attr = 0o644 << 16
        # 4-byte aligned stored entry (first entry => header offset 0)
        pad = (4 - ((30 + len(name)) % 4)) % 4
        if stored and pad:
            zi.extra = struct.pack("<HH", 0xD935, pad - 4) + b"\x00" * (pad - 4)
        return zi, data

    with zipfile.ZipFile(unsigned, "w") as z:
        if arsc is not None:
            zi, data = entry("resources.arsc", arsc, stored=True)
            z.writestr(zi, data)
        z.writestr(*entry("AndroidManifest.xml", manifest_bytes))
        z.writestr(*entry("classes.dex", dex_bytes))
        if res_dir is not None:
            for base, _, files in os.walk(res_dir):
                for f in sorted(files):
                    full = os.path.join(base, f)
                    rel = os.path.relpath(full, ROOT).replace(os.sep, "/")
                    z.writestr(*entry(rel, open(full, "rb").read()))
    return unsigned


def ensure_keystore():
    if os.path.exists(KS):
        return
    sh([KEYTOOL, "-genkeypair", "-v", "-keystore", KS, "-alias", ALIAS,
        "-keyalg", "RSA", "-keysize", "2048", "-validity", "10000",
        "-storepass", STOREPASS, "-keypass", STOREPASS,
        "-dname", "CN=Sumi Store, OU=Apps, O=Sumi, L=Shanghai, C=CN"])


def compile_signer():
    src = os.path.join(HERE, "Sign.java")
    out = os.path.join(ROOT, "build", "signer")
    os.makedirs(out, exist_ok=True)
    sh([JAVAC, "-nowarn", "-cp", APKSIG, "-d", out, src])


def sign(unsigned_apk, version_name, suffix=""):
    signed = os.path.join(OUT, "GtStore-%s%s.apk" % (version_name, suffix))
    sh([JAVA, "-cp", APKSIG + ":" + os.path.join(ROOT, "build", "signer"),
        "Sign", unsigned_apk, signed, KS, STOREPASS, ALIAS])


def main():
    version_name = VERSION_NAME
    version_code = VERSION_CODE
    args = sys.argv[1:]
    if "--version-name" in args:
        version_name = args[args.index("--version-name") + 1]
    if "--version-code" in args:
        version_code = args[args.index("--version-code") + 1]
    no_res = '--no-res' in args
    if no_res:
        table, res_dir = None, None
        manifest = build_manifest(None, version_name, version_code, no_res=True)
    else:
        table, res_dir = prepare_resources()
        net_cfg = write_network_config(res_dir)
        table.add("xml", "network_security_config", ("file", net_cfg))
        manifest = build_manifest(table, version_name, version_code)
    compile_java()
    dex()
    unsigned = package_apk(manifest, table, res_dir)
    ensure_keystore()
    compile_signer()
    sign(unsigned, version_name, "-test" if no_res else "")
    print("APK ->", os.path.join(OUT, "GtStore-%s%s.apk" % (version_name, "-test" if no_res else "")))


if __name__ == "__main__":
    main()
