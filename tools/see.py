#!/usr/bin/env python3
"""Look at the running app and use it from a terminal. The device is $EDITY_DEVICE, else emulator-5580.

  tools/see.py shot out.png          a picture of the screen
  tools/see.py list                  what TalkBack would find: text, label, kind, place
  tools/see.py tap "เข้าสู่ระบบ"         taps the first thing with that text or label
  tools/see.py link edity://jobs/1   opens an address in the app (edity://gallery: every component)
  tools/see.py errors                crashes since the last call
"""
import os
import re
import subprocess
import sys

SDK = os.environ.get("ANDROID_HOME", os.path.expanduser("~/Library/Android/sdk"))
DEVICE = os.environ.get("EDITY_DEVICE", "emulator-5580")


def adb(*args):
    return subprocess.run([f"{SDK}/platform-tools/adb", "-s", DEVICE, *args], capture_output=True).stdout


def nodes():
    adb("shell", "uiautomator", "dump", "/sdcard/see.xml")
    for tag in re.findall(r"<node ([^>]*)>", adb("exec-out", "cat", "/sdcard/see.xml").decode("utf8", "replace")):
        a = dict(re.findall(r'([\w-]+)="([^"]*)"', tag))
        if a.get("package") == "com.edity.app" and (a["text"] or a["content-desc"]):
            yield a["text"], a["content-desc"], a["class"].split(".")[-1], [int(n) for n in re.findall(r"\d+", a["bounds"])]


def main():
    what, *rest = sys.argv[1:] or ["help"]
    if what == "shot":
        open(rest[0], "wb").write(adb("exec-out", "screencap", "-p"))
    elif what == "list":
        for n in nodes():
            print(*n, sep=" | ")
    elif what == "tap":
        found = list(nodes())
        hit = [n for n in found if rest[0] in n[:2]] or [n for n in found if rest[0] in n[0] or rest[0] in n[1]]
        if not hit:
            sys.exit("not on screen: " + rest[0])
        x1, y1, x2, y2 = hit[0][3]
        adb("shell", "input", "tap", str((x1 + x2) // 2), str((y1 + y2) // 2))
    elif what == "link":
        adb("shell", f"am start -n com.edity.app/.MainActivity -a android.intent.action.VIEW -d '{rest[0]}'")
    elif what == "errors":
        print(adb("logcat", "-d", "AndroidRuntime:E", "*:S").decode("utf8", "replace"))
        adb("logcat", "-c")
    else:
        print(__doc__)


main()
