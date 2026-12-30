#!/usr/bin/env python3
"""Capture each design style's Now Playing screen, twice, plus a background photo in use.

The updater proof workflow runs this after installing the new build. For every style it opens
Settings > Appearance, picks the style, opens a track's Now Playing screen and takes two frames
about half a second apart; ffmpeg's PSNR between the frames says whether the screen is actually
moving, which a single still cannot show. Then it sets a photo as the app background and shoots
the result.

Usage: capture-themes.py <output dir>
"""

import re
import subprocess
import sys
import time
import xml.etree.ElementTree as ET
from pathlib import Path

PKG = "com.abdullah4xx.sawt"
ACTIVITY = "com.example.MainActivity"
OUT = Path(sys.argv[1] if len(sys.argv) > 1 else "themes")
OUT.mkdir(parents=True, exist_ok=True)

LOG = []
# Liquid Glass is last on purpose: its refraction is very heavy for the emulator's software
# renderer and it can stall the app there, which would hide every style after it.
STYLES = [
    ("Ink & paper", "ink"),
    ("Material 3", "m3"),
    ("Blur Theme", "blur"),
    ("Nothing OS", "nothing"),
    ("Liquid Glass", "liquid"),
]


def log(message):
    line = time.strftime("%H:%M:%S ") + message
    print(line, flush=True)
    LOG.append(line)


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


def label(node):
    return " ".join(p for p in ((node.get("text") or ""), (node.get("content-desc") or "")) if p).strip()


def labels(root):
    seen = []
    if root is None:
        return seen
    for node in root.iter("node"):
        text = label(node)
        if text and text not in seen:
            seen.append(text)
    return seen


def sig(root):
    return "|".join(labels(root))


def bounds(node):
    match = re.match(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]", node.get("bounds") or "")
    return tuple(int(v) for v in match.groups()) if match else None


def centre(node):
    box = bounds(node)
    if not box:
        return None
    x1, y1, x2, y2 = box
    return (x1 + x2) // 2, (y1 + y2) // 2


def clickable_centre(root, node):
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


def find_last(root, wanted):
    needle = wanted.lower()
    hit = None
    if root is None:
        return None
    for node in root.iter("node"):
        if needle in label(node).lower() and centre(node):
            hit = node
    return hit


def tap_at(x, y):
    adb("shell", "input", "tap", str(x), str(y))


def tap(wanted, exact=False, scrolls=2, settle=1.6, tries=3):
    for attempt in range(scrolls + 1):
        root = tree()
        node = find(root, wanted, exact)
        if node is None:
            if attempt < scrolls:
                adb("shell", "input", "swipe", "540", "1600", "540", "900", "250")
                time.sleep(0.9)
            continue
        before = sig(root)
        own = centre(node)
        ancestor = clickable_centre(root, node)
        points = [own] + ([ancestor] if ancestor and ancestor != own else []) + [own]
        for x, y in points * tries:
            tap_at(x, y)
            time.sleep(settle)
            now = tree()
            if now is not None and sig(now) != before:
                return True
        return False
    return False


def tap_once(wanted, scrolls=3, settle=2.4):
    """Tap a labelled control once. Picking a design style only changes a highlight, not any
    label, so the change-detecting tap() can never confirm it."""
    for attempt in range(scrolls + 1):
        root = tree()
        node = find(root, wanted)
        if node is not None:
            # The title sits under the tile, so the tap has to land on the tile itself.
            point = clickable_centre(root, node) or centre(node)
            if point is not None:
                tap_at(*point)
                time.sleep(settle)
                return True
        if attempt < scrolls:
            adb("shell", "input", "swipe", "540", "1500", "540", "900", "250")
            time.sleep(0.9)
    return False


def shot(name, root=None):
    root = root if root is not None else tree()
    if root is not None:
        (OUT / (name + ".xml")).write_text(ET.tostring(root, encoding="unicode"), encoding="utf-8")
    (OUT / (name + ".png")).write_bytes(adb("exec-out", "screencap", "-p", binary=True).stdout)
    log("shot " + name + " :: " + " | ".join(labels(root)[:14]))


def psnr(a, b):
    """How different two frames are, ignoring the status bar and the navigation area."""
    result = subprocess.run(
        [
            "ffmpeg", "-hide_banner", "-i", str(a), "-i", str(b),
            "-filter_complex",
            "[0:v]crop=iw:ih-300:0:220[x];[1:v]crop=iw:ih-300:0:220[y];[x][y]psnr",
            "-f", "null", "-",
        ],
        capture_output=True,
        text=True,
    )
    match = re.search(r"average:([0-9.]+|inf)", result.stderr)
    return match.group(1) if match else "unknown"


def on_tour(root):
    return root is not None and any("Welcome to Sawt" in text for text in labels(root))


def dismiss_tour():
    root = tree()
    if not on_tour(root):
        return root
    tap("Skip", scrolls=0, settle=2.0)
    root = tree()
    if on_tour(root):
        adb("shell", "input", "keyevent", "4")
        time.sleep(2.0)
        root = tree()
    return root


def on_settings_screen(root):
    if root is None:
        return False
    return (find(root, "Customize") is not None or find(root, "About") is not None) and find(root, "Close menu") is None


def open_settings():
    for _ in range(3):
        root = tree()
        if find(root, "Close menu") is not None:
            tap("Close menu", scrolls=0, settle=1.2, tries=1)
        if not tap("Open menu", scrolls=0, settle=1.8, tries=1):
            continue
        if tap("Settings", exact=True, scrolls=0, settle=2.2, tries=1):
            if on_settings_screen(tree()):
                return True
        if tap("All settings", scrolls=0, settle=2.2, tries=1):
            if on_settings_screen(tree()):
                return True
        time.sleep(1.0)
    return False


def go_library():
    for _ in range(6):
        root = tree()
        if find(root, "Amber Light") is not None:
            return True
        adb("shell", "input", "keyevent", "4")
        time.sleep(1.6)
    return find(tree(), "Amber Light") is not None


def open_now_playing():
    for _ in range(3):
        if not go_library():
            time.sleep(2.0)
            continue
        tap("Amber Light", scrolls=1, settle=2.8)
        root = tree()
        bar = find_last(root, "Nour Ensemble")
        if bar is not None:
            point = clickable_centre(root, bar)
            if point is not None:
                tap_at(*point)
                time.sleep(2.6)
                root = tree()
                if find(root, "Queue") is not None or find(root, "Shuffle") is not None:
                    return True
        # still on the list: open the track again and look for the player bar once more
        time.sleep(1.5)
    return False


def restart_app():
    """A fresh process per style: walking back through the app between styles left it stuck."""
    adb("shell", "am", "force-stop", PKG)
    time.sleep(1.5)
    adb("shell", "am", "start", "-W", "-n", PKG + "/" + ACTIVITY)
    time.sleep(7.0)
    dismiss_tour()


def main():
    adb("wait-for-device")
    adb("shell", "pm", "grant", PKG, "android.permission.READ_MEDIA_AUDIO")
    adb("shell", "pm", "grant", PKG, "android.permission.POST_NOTIFICATIONS")
    path = adb("shell", "pm", "path", PKG).stdout.strip()
    log("package path: " + (path or "NOT INSTALLED"))
    adb("shell", "am", "force-stop", PKG)
    started = adb("shell", "am", "start", "-W", "-n", PKG + "/" + ACTIVITY)
    log("am start: " + (started.stdout.strip().replace("\n", " ") or started.stderr.strip()))
    time.sleep(8)
    root = tree()
    log("on screen after launch: " + " | ".join(labels(root)[:12]))
    dismiss_tour()

    # Settings > Appearance, then each style in turn.
    for index, (style_label, slug) in enumerate(STYLES, start=1):
        if index > 1:
            restart_app()
        if not open_settings():
            log("could not open Settings for " + style_label)
            continue
        if not tap("Appearance", exact=True, scrolls=2, settle=1.8):
            log("could not open the Appearance page for " + style_label)
            continue
        # The tile's label is the title with its description under it, so match by substring.
        if not tap_once(style_label, scrolls=3, settle=2.6):
            log("could not pick the style " + style_label)
            continue
        shot("%02d-%s-appearance" % (index, slug))
        if go_library():
            shot("%02d-%s-library" % (index, slug))
        if not open_now_playing():
            log("could not open Now Playing in " + style_label)
            continue
        # The idle motion only runs while the track is playing, so make sure it is.
        root = tree()
        if find(root, "Play", exact=True) is not None:
            tap("Play", exact=True, scrolls=0, settle=1.4, tries=1)
            time.sleep(1.2)
        first = OUT / ("%02d-%s-a.png" % (index, slug))
        first.write_bytes(adb("exec-out", "screencap", "-p", binary=True).stdout)
        time.sleep(0.7)
        second = OUT / ("%02d-%s-b.png" % (index, slug))
        second.write_bytes(adb("exec-out", "screencap", "-p", binary=True).stdout)
        log("%s: two frames captured, PSNR between them = %s dB" % (style_label, psnr(first, second)))
        shot("%02d-%s-now-playing" % (index, slug))
        adb("shell", "input", "keyevent", "4")
        time.sleep(1.4)

    # A photo as the app background, in the ink theme.
    if go_library():
        adb("shell", "input", "keyevent", "4")  # make sure no overlay is left
        time.sleep(1.0)
    if open_settings() and tap("Appearance", exact=True, scrolls=2, settle=1.8):
        shot("10-appearance-background-card")
        if tap("Choose photo", scrolls=2, settle=3.5):
            root = tree()
            picker = find(root, "sawt-bg") or find(root, "Images") or find(root, "Pictures")
            if picker is None:
                log("the file picker did not show the test photo: " + " | ".join(labels(root)[:14]))
                shot("11-picker-miss", root)
            else:
                point = clickable_centre(root, picker) or centre(picker)
                tap_at(*point)
                time.sleep(4.0)
                shot("11-background-chosen")
                if open_now_playing():
                    shot("12-background-now-playing")
                if go_library():
                    shot("13-background-library")
        else:
            log("could not reach the Choose photo button")

    (OUT / "log.txt").write_text("\n".join(LOG) + "\n", encoding="utf-8")
    return 0


if __name__ == "__main__":
    sys.exit(main())
