#!/usr/bin/env python3
"""Prove the in-app updater end to end on an emulator.

.github/workflows/updater-proof.yml boots an emulator, installs a previously
released APK and runs this script. It then follows the path a user takes:

  1. the installed app checks GitHub by itself and downloads the newest release,
  2. the download finishes with the app in the background and a notification
     appears on its own,
  3. tapping that notification opens the app's updates screen,
  4. Install hands the file to Android's installer, and
  5. the app afterwards reports the new version itself.

Every step reads the accessibility tree before it takes a shot, so a run that
misses a screen shows exactly what was on it instead of a wrong picture. The
whole run writes proof/log.txt and exits non-zero when a step did not happen.

Usage: prove-updater.py <output dir> <previously released apk>
"""

import re
import subprocess
import sys
import time
import xml.etree.ElementTree as ET
from pathlib import Path

PKG = "com.abdullah4xx.sawt"
ACTIVITY = "com.example.MainActivity"
OUT = Path(sys.argv[1] if len(sys.argv) > 1 else "proof")
OLD_APK = Path(sys.argv[2] if len(sys.argv) > 2 else "old.apk")
OUT.mkdir(parents=True, exist_ok=True)

LOG = []
FAILURES = []
INSTALLED_NEW = [False]


def log(message):
    line = time.strftime("%H:%M:%S ") + message
    print(line, flush=True)
    LOG.append(line)


def fail(message):
    log("FAIL " + message)
    FAILURES.append(message)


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


def find_any(root, wanted):
    for wanted_text in wanted:
        node = find(root, wanted_text, exact=True)
        if node is not None:
            return node
    return None


def tap_at(x, y):
    adb("shell", "input", "tap", str(x), str(y))


def tap(wanted, exact=False, scrolls=2, settle=1.6, tries=3):
    """Tap a labelled control, retrying until the screen actually changes."""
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


def shot(name, root=None):
    root = root if root is not None else tree()
    if root is not None:
        (OUT / (name + ".xml")).write_text(ET.tostring(root, encoding="unicode"), encoding="utf-8")
    (OUT / (name + ".png")).write_bytes(adb("exec-out", "screencap", "-p", binary=True).stdout)
    log("shot " + name + " :: " + " | ".join(labels(root)[:18]))


def on_tour(root):
    return root is not None and any("Welcome to Sawt" in text for text in labels(root))


def dismiss_tour(attempts=4):
    """Gets past the first-run tour. A fresh install shows it, and it would otherwise cover the
    screen the notification is meant to open."""
    root = tree()
    for _ in range(attempts):
        if not on_tour(root):
            return root
        if not tap("Skip", scrolls=0, settle=2.2, tries=2):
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


def open_about():
    if not open_settings():
        return False
    if not tap("About", exact=True, scrolls=2, settle=1.8):
        return False
    root = tree()
    return find(root, "Check now") is not None or find(root, "Current version") is not None


def package_version():
    out = adb("shell", "dumpsys", "package", PKG).stdout
    name = re.search(r"versionName=(\S+)", out)
    code = re.search(r"versionCode=(\d+)", out)
    return (name.group(1) if name else None), (code.group(1) if code else None)


def grant_permissions():
    adb("shell", "pm", "grant", PKG, "android.permission.READ_MEDIA_AUDIO")
    adb("shell", "pm", "grant", PKG, "android.permission.POST_NOTIFICATIONS")
    # The install step is Android's own installer; allow this app to hand it a file.
    adb("shell", "appops", "set", PKG, "REQUEST_INSTALL_PACKAGES", "allow")
    adb("shell", "settings", "put", "global", "verifier_verify_adb_installs", "0")
    adb("shell", "settings", "put", "secure", "install_non_market_apps", "1")


def start_app():
    adb("shell", "am", "force-stop", PKG)
    time.sleep(1.0)
    started = adb("shell", "am", "start", "-W", "-n", PKG + "/" + ACTIVITY)
    log("am start: " + (started.stdout.strip() or started.stderr.strip()))
    time.sleep(7)


def fresh_install_state():
    """Clears app data so the launch check runs as it would on a first open."""
    adb("shell", "pm", "clear", PKG)
    time.sleep(1.5)
    grant_permissions()


def wait_for_text(words, timeout, poll=2.0):
    """Wait until any of these words is on screen; returns the tree and the word."""
    deadline = time.time() + timeout
    while time.time() < deadline:
        root = tree()
        for word in words:
            if find(root, word) is not None:
                return root, word
        time.sleep(poll)
    return tree(), None


def notifications_dump():
    return adb("shell", "dumpsys", "notification", "--noredact").stdout


def notification_line():
    for line in notifications_dump().splitlines():
        if "Update ready" in line or "is downloaded" in line:
            return line.strip()
    return None


def main():
    log("display: " + adb("shell", "wm", "size").stdout.strip() + " " + adb("shell", "wm", "density").stdout.strip())
    adb("wait-for-device")
    for _ in range(40):
        if adb("shell", "getprop", "sys.boot_completed").stdout.strip() == "1":
            break
        time.sleep(5)

    grant_permissions()

    log("installing the previously released build: " + OLD_APK.name + " (" + str(OLD_APK.stat().st_size) + " bytes)")
    installed = False
    for _ in range(6):
        result = adb("install", "-r", "-d", str(OLD_APK))
        if "Success" in (result.stdout or "") + (result.stderr or ""):
            installed = True
            break
        log("install retry: " + (result.stdout or result.stderr).strip())
        time.sleep(5)
    if not installed:
        fail("the previous build would not install")
        return 1

    old_name, old_code = package_version()
    log("installed build reports versionName=%s versionCode=%s" % (old_name, old_code))
    if not old_name:
        fail("could not read the installed version")
        return 1
    grant_permissions()

    # ---- Round 1: the download as it happens, in the app's own updates card ----
    fresh_install_state()
    start_app()
    dismiss_tour()
    if not open_about():
        fail("could not reach Settings > About")
    else:
        shot("01-about-before")
        root, word = wait_for_text(["Downloading v", "ready to install"], timeout=120, poll=1.0)
        if word == "Downloading v":
            log("updates card during the download: " + " | ".join(labels(root))[:200])
            shot("02-downloading", root)
            root, word = wait_for_text(["ready to install"], timeout=240, poll=2.0)
        if word == "ready to install":
            log("updates card when the file is ready: " + " | ".join(labels(root))[:200])
            shot("03-ready-to-install", root)
        else:
            fail("the updates card never said the new version was ready")

    # ---- Round 2: background download, notification, install ----
    fresh_install_state()
    start_app()
    dismiss_tour()
    time.sleep(2.0)
    adb("shell", "input", "keyevent", "3")  # HOME: the app leaves the screen, the check keeps going
    log("app sent to the background; waiting for its own notification")
    appeared_after = None
    started = time.time()
    while time.time() - started < 420:
        line = notification_line()
        if line:
            appeared_after = time.time() - started
            log("notification present after %.0fs in the background: %s" % (appeared_after, line))
            break
        time.sleep(5)
    if appeared_after is None:
        fail("no update notification appeared while the app was in the background")
    else:
        adb("shell", "cmd", "statusbar", "expand-notifications")
        time.sleep(2.5)
        root = tree()
        node = find(root, "Update ready") or find(root, "is downloaded")
        if node is None:
            shot("04-notification-shade-miss", root)
            fail("the notification was posted but not visible in the shade")
        else:
            shot("04-notification", root)
            adb("shell", "cmd", "statusbar", "collapse")
            time.sleep(1.0)
            adb("shell", "cmd", "statusbar", "expand-notifications")
            time.sleep(2.0)
            root = tree()
            node = find(root, "Update ready") or find(root, "is downloaded")
            if node is None:
                fail("the notification disappeared before it could be tapped")
            else:
                x, y = clickable_centre(root, node) or centre(node)
                tap_at(x, y)
                log("tapped the notification at %d,%d" % (x, y))
                time.sleep(4.0)
                adb("shell", "cmd", "statusbar", "collapse")
                time.sleep(3.0)
                if on_tour(tree()):
                    log("a first-run tour was covering the app after the tap; dismissing it")
                    dismiss_tour()
                root, word = wait_for_text(["ready to install"], timeout=60, poll=2.0)
                if word:
                    log("the notification opened the updates screen: " + " | ".join(labels(root))[:200])
                    shot("05-opened-from-notification", root)
                else:
                    shot("05-notification-opened-wrong-screen", root)
                    fail("the notification did not open the updates screen")

                # Install: the app hands the file to Android's installer.
                root = tree()
                install_node = find(root, "Install v")
                if install_node is None:
                    fail("no Install button on the updates screen")
                else:
                    x, y = clickable_centre(root, install_node) or centre(install_node)
                    tap_at(x, y)
                    log("tapped Install v on the updates screen")
                    time.sleep(6.0)
                    root = tree()
                    shot("06-installer", root)
                    confirm = find_any(root, ["Update", "Install", "تحديث", "تثبيت"])
                    if confirm is None:
                        fail("the system installer did not show its confirm button")
                    else:
                        x, y = centre(confirm)
                        tap_at(x, y)
                        log("confirmed the install in Android's installer")
                        deadline = time.time() + 240
                        new_name = None
                        while time.time() < deadline:
                            new_name, new_code = package_version()
                            if new_name and new_name != old_name:
                                break
                            time.sleep(4)
                        if new_name and new_name != old_name:
                            INSTALLED_NEW[0] = True
                            log("installed version is now versionName=%s versionCode=%s" % (new_name, new_code))
                            shot("07-installed")
                        else:
                            fail("the app still reports " + str(new_name) + " after the install")

    # ---- Round 3: the app reports the new version itself ----
    if not INSTALLED_NEW[0]:
        log("skipping the final version check because the install did not happen")
    else:
        new_name, _ = package_version()
        start_app()
        if not open_about():
            fail("could not reach Settings > About after the update")
        else:
            root, word = wait_for_text(["latest version"], timeout=60, poll=2.0)
            text = " | ".join(labels(root))
            log("About after the update: " + text[:260])
            shot("08-after-update", root)
            if new_name and ("v" + new_name) in text:
                log("the app reports v" + new_name + " on its own")
            else:
                fail("the About screen does not show the new version " + str(new_name))

    (OUT / "log.txt").write_text("\n".join(LOG) + "\n", encoding="utf-8")
    (OUT / "dumpsys-package.txt").write_text(adb("shell", "dumpsys", "package", PKG).stdout, encoding="utf-8")
    (OUT / "dumpsys-notification.txt").write_text(notifications_dump(), encoding="utf-8")
    if FAILURES:
        log("proof FAILED: " + "; ".join(FAILURES))
        return 1
    log("proof PASSED")
    return 0


if __name__ == "__main__":
    sys.exit(main())
