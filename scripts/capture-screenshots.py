#!/usr/bin/env python3
"""Capture the screenshots used by the README and the website.

.github/workflows/screenshots.yml boots an emulator, installs the release APK,
seeds a small music library and runs this script. Shots are written to the
directory given as the first argument (default: screenshots/), together with the
accessibility dump taken right before each shot, so a run that misses a screen
shows exactly what was on it.

Navigation reads the accessibility tree: a shot is only taken when the screen it
belongs to was actually reached, and a step that cannot find its target is
reported and skipped instead of producing a wrong picture.
"""

import re
import subprocess
import sys
import time
import xml.etree.ElementTree as ET
from pathlib import Path

PKG = "com.abdullah4xx.sawt"
ACTIVITY = "com.example.MainActivity"
OUT = Path(sys.argv[1] if len(sys.argv) > 1 else "screenshots")
OUT.mkdir(parents=True, exist_ok=True)

captured, skipped = [], []


def adb(*args, binary=False):
    return subprocess.run(["adb", *args], capture_output=True, text=not binary)


def tree():
    for _ in range(3):
        adb("shell", "uiautomator", "dump", "/sdcard/ui.xml")
        raw = adb("shell", "cat", "/sdcard/ui.xml").stdout.strip()
        if raw.startswith("<?xml"):
            try:
                return ET.fromstring(raw)
            except ET.ParseError:
                pass
        time.sleep(1)
    return None


def label(node):
    parts = ((node.get("text") or ""), (node.get("content-desc") or ""))
    return " ".join(p for p in parts if p).strip()


def centre(node):
    match = re.match(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]", node.get("bounds") or "")
    if not match:
        return None
    x1, y1, x2, y2 = (int(v) for v in match.groups())
    return (x1 + x2) // 2, (y1 + y2) // 2


def clickable_centre(root, node):
    """Tap the nearest clickable ancestor: Compose keeps the label on a child."""
    parent = {child: par for par in root.iter() for child in par}
    current = node
    while current is not None:
        if current.get("clickable") == "true" and centre(current):
            return centre(current)
        current = parent.get(current)
    return centre(node)


def find(root, wanted, exact=False):
    if root is None:
        return None
    needle = wanted.lower()
    for node in root.iter("node"):
        text = label(node).lower()
        if not text:
            continue
        if (text == needle) if exact else (needle in text):
            if centre(node):
                return node
    return None


def tap(wanted, exact=False, scrolls=2, settle=1.4):
    for attempt in range(scrolls + 1):
        root = tree()
        node = find(root, wanted, exact)
        if node:
            x, y = clickable_centre(root, node)
            adb("shell", "input", "tap", str(x), str(y))
            time.sleep(settle)
            return True
        if attempt < scrolls:
            adb("shell", "input", "swipe", "540", "1700", "540", "900", "250")
            time.sleep(0.8)
    return False


def shot(name, root=None):
    if root is not None:
        (OUT / (name + ".xml")).write_text(ET.tostring(root, encoding="unicode"), encoding="utf-8")
    (OUT / (name + ".png")).write_bytes(adb("exec-out", "screencap", "-p", binary=True).stdout)
    captured.append(name)
    print("captured " + name)


def step(name, reached, root=None):
    if reached:
        shot(name, root if root is not None else tree())
    else:
        skipped.append(name)
        print("skipped " + name)


def open_dock():
    for description in ("Open menu", "open menu", "Menu"):
        if tap(description, scrolls=0):
            return True
    return False


def main():
    adb("shell", "am", "force-stop", PKG)
    adb("shell", "pm", "grant", PKG, "android.permission.READ_MEDIA_AUDIO")
    adb("shell", "pm", "grant", PKG, "android.permission.POST_NOTIFICATIONS")
    started = adb("shell", "am", "start", "-W", "-n", PKG + "/" + ACTIVITY)
    print("am start:", started.stdout.strip() or started.stderr.strip())
    time.sleep(8)
    first = tree()
    if first is not None:
        (OUT / "00-launch.xml").write_text(ET.tostring(first, encoding="unicode"), encoding="utf-8")
        labels = []
        for node in first.iter("node"):
            text = label(node)
            if text and text not in labels:
                labels.append(text)
        print("on screen:", " | ".join(labels[:25]))

    # Onboarding: walk the pages with "Next"; the last page finishes it.
    for _ in range(7):
        if not tap("Next", scrolls=0, settle=1.8):
            break
    tap("Done", scrolls=0, settle=1.5)
    tap("Get started", scrolls=0, settle=1.5)

    root = tree()
    if root is not None:
        labels = []
        for node in root.iter("node"):
            text = label(node)
            if text and text not in labels:
                labels.append(text)
        print("after onboarding:", " | ".join(labels[:25]))

    root = tree()
    on_library = any(find(root, word) is not None for word in ("Songs", "Albums", "Library", "Playlists"))
    step("01-library", on_library, root)

    root = tree()
    played = False
    if root is not None:
        for node in root.iter("node"):
            if node.get("clickable") == "true" and label(node) and centre(node):
                x, y = centre(node)
                adb("shell", "input", "tap", str(x), str(y))
                time.sleep(2.5)
                played = True
                break
    root = tree()
    reached = played and (find(root, "Queue") is not None or find(root, "Now") is not None)
    step("02-now-playing", reached, root)

    step("03-queue", tap("Queue", scrolls=0) and find(tree(), "Queue") is not None)

    adb("shell", "input", "keyevent", "4")
    time.sleep(1.2)
    adb("shell", "input", "keyevent", "4")
    time.sleep(1.2)

    opened = open_dock() and tap("Settings", scrolls=1)
    root = tree()
    step("04-settings", opened and find(root, "Settings") is not None, root)

    step("05-about-en", tap("About", scrolls=2))

    switched = tap("Language", scrolls=2) and tap("العربية", scrolls=1)
    if switched:
        adb("shell", "input", "keyevent", "4")
        time.sleep(1.5)
        switched = tap("حول", scrolls=2)
    root = tree()
    step("06-about-ar", switched and root is not None and find(root, "الرخصة") is not None, root)

    print("")
    print("captured: " + str(len(captured)) + " -> " + ", ".join(captured))
    if skipped:
        print("skipped: " + ", ".join(skipped))


if __name__ == "__main__":
    main()
