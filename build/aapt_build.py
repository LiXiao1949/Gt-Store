#!/usr/bin/env python3
"""Builds the APK with Google's official aapt2 (run through qemu-user) so the
manifest and resources.arsc are byte-for-byte what Android expects.

Pipeline: aapt2 compile -> aapt2 link -> javac -> d8 -> add classes.dex -> apksig
"""
import os
import subprocess
import sys
import zipfile

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(HERE)
sys.path.insert(0, HERE)

import build as B  # reuse javac/d8/signing helpers

SYS = "/root/tools/x64sys"
LOADER = os.path.join(SYS, "usr/lib/x86_64-linux-gnu/ld-linux-x86-64.so.2")
LIBS = os.path.join(SYS, "usr/lib/x86_64-linux-gnu")
AAPT2 = "/root/tools/bt35/android-15/aapt2"
QEMU = "qemu-x86_64-static"

SRC = os.path.join(ROOT, "build", "src")
RES = os.path.join(SRC, "res")
MANIFEST = os.path.join(SRC, "AndroidManifest.xml")
OUT = os.path.join(ROOT, "build", "out")
def read_version():
    import re
    src = open(MANIFEST, encoding="utf-8").read()
    code = re.search(r'android:versionCode="(\d+)"', src).group(1)
    name = re.search(r'android:versionName="([^"]+)"', src).group(1)
    return name, code


def aapt2(*args):
    cmd = [QEMU, LOADER, "--library-path", LIBS, AAPT2] + list(args)
    print("+ aapt2", " ".join(args))
    r = subprocess.run(cmd, capture_output=True, text=True)
    if r.stdout.strip():
        print(r.stdout.strip())
    if r.stderr.strip():
        print(r.stderr.strip())
    if r.returncode != 0:
        raise SystemExit("aapt2 failed (%d): %s" % (r.returncode, r.stderr.strip()[:400]))
    return r


ICON_SRC = os.path.join(ROOT, "assets", "app_icon_cut.webp")


def _square(img):
    w, h = img.size
    side = min(w, h)
    left, top = (w - side) // 2, (h - side) // 2
    return img.crop((left, top, left + side, top + side))


def icons():
    """Copies the icon set extracted from the user's reference APK verbatim.

    assets/icon_from_user/ holds the exact mipmap PNGs (5 densities + adaptive
    foreground/background) taken from "Gt Store_1.0.0.apk" in MT2/apks; when it
    exists it always wins so the launcher icon matches that build pixel for pixel.
    """
    import shutil
    user_icons = os.path.join(ROOT, "assets", "icon_from_user")
    if os.path.isdir(user_icons):
        for base, _, files in os.walk(user_icons):
            for f in files:
                src = os.path.join(base, f)
                rel = os.path.relpath(src, user_icons)
                dst = os.path.join(RES, rel)
                os.makedirs(os.path.dirname(dst), exist_ok=True)
                shutil.copyfile(src, dst)
        print("icons: copied user icon set")
        return
    """Launcher icons from the transparent cut-out artwork (assets/app_icon_cut.webp).

    The artwork already has clean transparent corners, so nothing is cropped or
    shrunk: legacy icons keep the alpha as-is and the adaptive icon pairs the full
    artwork with a flat background sampled from its own edge colour.
    """
    if not os.path.exists(ICON_SRC):
        B.make_icon(192, os.path.join(RES, "mipmap-xxxhdpi", "ic_launcher.png"))
        B.make_icon(48, os.path.join(RES, "mipmap-mdpi", "ic_launcher.png"))
        B.make_icon(432, os.path.join(RES, "mipmap-xxxhdpi", "ic_launcher_foreground.png"),
                    pad_ratio=0.22, bgless=True)
        return
    from PIL import Image

    src = _square(Image.open(ICON_SRC).convert("RGBA"))

    for folder, size in (("mdpi", 48), ("hdpi", 72), ("xhdpi", 96),
                         ("xxhdpi", 144), ("xxxhdpi", 192)):
        out = os.path.join(RES, "mipmap-" + folder, "ic_launcher.png")
        os.makedirs(os.path.dirname(out), exist_ok=True)
        src.resize((size, size), Image.LANCZOS).save(out)

    canvas = 432
    background = Image.new("RGB", (canvas, canvas), (21, 21, 25))
    background.save(os.path.join(RES, "mipmap-xxxhdpi", "ic_launcher_background.png"))
    src.resize((canvas, canvas), Image.LANCZOS).save(
        os.path.join(RES, "mipmap-xxxhdpi", "ic_launcher_foreground.png"))


def main():
    VERSION_NAME, VERSION_CODE = read_version()
    os.makedirs(OUT, exist_ok=True)
    icons()
    compiled = os.path.join(ROOT, "build", "resc.zip")
    if os.path.exists(compiled):
        os.remove(compiled)
    aapt2("compile", "--dir", RES, "-o", compiled)

    base = os.path.join(OUT, "base.apk")
    if os.path.exists(base):
        os.remove(base)
    aapt2("link", "-o", base, "-I", B.ANDROID_JAR, "--manifest", MANIFEST,
          "-R", compiled, "--auto-add-overlay",
          "--min-sdk-version", "23", "--target-sdk-version", "35",
          "--version-code", VERSION_CODE, "--version-name", VERSION_NAME)

    B.compile_java()
    B.dex()
    dex_bytes = open(os.path.join(ROOT, "build", "dex", "classes.dex"), "rb").read()

    unsigned = os.path.join(OUT, "sumi-aapt-unsigned.apk")
    with zipfile.ZipFile(base, "a") as z:
        zi = zipfile.ZipInfo("classes.dex", date_time=(2026, 1, 1, 0, 0, 0))
        zi.compress_type = zipfile.ZIP_DEFLATED
        zi.external_attr = 0o644 << 16
        z.writestr(zi, dex_bytes)
    os.replace(base, unsigned)

    # canonical 4-byte alignment pass with the official zipalign
    aligned = os.path.join(OUT, "sumi-aligned.apk")
    cmd = [QEMU, LOADER, "--library-path", LIBS, "/root/tools/bt35/android-15/zipalign",
           "-f", "-p", "4", unsigned, aligned]
    r = subprocess.run(cmd, capture_output=True, text=True)
    if r.returncode == 0 and os.path.exists(aligned):
        os.replace(aligned, unsigned)
        print("+ zipalign ok")
    else:
        print("! zipalign skipped:", r.stderr.strip()[:200])

    B.ensure_keystore()
    B.compile_signer()
    B.sign(unsigned, VERSION_NAME)
    print("APK -> %s/GtStore-%s.apk" % (OUT, VERSION_NAME))


if __name__ == "__main__":
    main()
