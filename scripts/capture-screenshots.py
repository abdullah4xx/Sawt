#!/usr/bin/env python3
"""Capture the README screenshots from a running emulator.

The workflow .github/workflows/screenshots.yml boots an emulator, installs the
release APK, seeds a small library and runs this script. Every shot is written to
the directory given by the first argument (default: screenshots/).

Navigation reads the accessibility tree, so a shot is only taken when the screen
it belongs to was reached; a step that cannot find its target is reported and
skipped instead of producing a wrong picture.
"""

import re
import subprocess
import sys
import time
import xml.etree.ElementTree as ET
from pathlib import Path

PKG = "com.abdullah4xx.sawt"
OUT = Path(sys.argv[1] if len(sys.argv) > 1 else "screenshots")
OUT.mkdir(parents=True, exist_ok=True)
captured, skipped = [], []


def adb(*args, binary=False):
    return subprocess.run(["adb", *args], capture_output=True, text=not binary)


def tree():
    for _ in range(4):
        adb("shell", "uiautomator", "dump", "/sdcard/ui.xml")
        raw = adb("shell", "cat", "/sdcard/ui.xml").stdout.strip()
        if raw.startswith("<?xml"):
            try:
                return ET.fromstring(raw)
            except ET.ParseError:
                pass
        time.sleep(1)
    return None


def label_of(node):
    parts = [node.get("text") or "", node.get("content-desc") or ""]
    return " ".join(p for p in parts if p).strip()


def centre(node):
    m = re.match(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]", node.get("bounds") or "")
    if not m:
        return None
    x1, y1, x2, y2 = (int(v) for v in m.groups())
    return (x1 + x2) // 2, (y1 + y2) // 2


def find(root, wanted, exact=False):
    if root is None:
        return None
    needle = wanted.lower()
    for node in root.iter("node"):
        text = label_of(node).lower()
        if not text:
            continue
        if (text == needle) if exact else (needle in text):
            if centre(node):
                return node
    return None


def tap(root, wanted, exact=False, scrolls=2):
    for attempt in range(scrolls + 1):
        node = find(root, wanted, exact)
        if node:
            x, y = centre(node)
            adb("shell", "input", "tap", str(x), str(y))
            time.sleep(1.2)
            return True
        if attempt < scrolls:
            adb("shell", "input", "swipe", "540", "1800", "540", "900", "250")
            time.sleep(0.8)
            root = tree()
    return False


def shot(name):
    path = OUT / f"{name}.png"
    data = adb("exec-out", "screencap", "-p", binary=True).stdout
    path.write_bytes(data)
    captured.append(name)
    print(f"captured {path} ({len(data)} bytes)")


def step(name, action):
    if action():
        shot(name)
    else:
        skipped.append(name)
        print(f"skipped {name}")


def main():
    adb("shell", "am", "force-stop", PKG)
    adb("shell", "pm", "grant", PKG, "android.permission.READ_MEDIA_AUDIO")
    adb("shell", "pm", "grant", PKG, "android.permission.POST_NOTIFICATIONS")
    adb("shell", "am", "start", "-W", "-n", f"{PKG}/com.example.MainActivity")
    time.sleep(6)

    # Onboarding, if this build shows it.
    for _ in range(4):
        root = tree()
        for word in ("Skip", "Next", "Get started", "Done"):
            node = find(root, word)
            if node:
                x, y = centre(node)
                adb("shell", "input", "tap", str(x), str(y))
                time.sleep(1.2)
                break
        else:
            break

    root = tree()
    step("01-library", lambda: find(root, "Songs") is not None)
    step("02-albums", lambda: tap(tree(), "Albums"))
    step("03-artists", lambda: tap(tree(), "Artists"))
    step("04-playlists", lambda: tap(tree(), "Playlists"))

    def now_playing():
        tap(tree(), "Songs")
        root = tree()
        if root is None:
            return False
        for node in root.iter("node"):
            if node.get("clickable") == "true" and label_of(node):
                x, y = centre(node)
                adb("shell", "input", "tap", str(x), str(y))
                time.sleep(2.5)
                return True
        return False

    step("05-now-playing", now_playing)

    adb("shell", "input", "keyevent", "4")
    time.sleep(1)

    step("06-settings", lambda: tap(tree(), "Settings"))
    step("07-appearance", lambda: tap(tree(), "Appearance"))
    adb("shell", "input", "keyevent", "4")
    time.sleep(1)
    step("08-about", lambda: tap(tree(), "About"))

    print(f"\ncaptured: {len(captured)} -> {', '.join(captured)}")
    if skipped:
        print(f"skipped: {', '.join(skipped)}")


if __name__ == "__main__":
    main()
