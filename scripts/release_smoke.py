"""Exercise the installed optimized APK through Android UI, without app test hooks."""
import pathlib
import re
import subprocess
import time
import xml.etree.ElementTree as ET

OUT = pathlib.Path("build/release-smoke")
OUT.mkdir(parents=True, exist_ok=True)


def adb(*args):
    return subprocess.check_output(["adb", *args], text=True, timeout=35)


def nodes():
    try:
        adb("shell", "rm", "-f", "/sdcard/rubix-smoke.xml")
        adb("shell", "uiautomator", "dump", "/sdcard/rubix-smoke.xml")
        return list(ET.fromstring(adb("shell", "cat", "/sdcard/rubix-smoke.xml")).iter("node"))
    except (subprocess.CalledProcessError, subprocess.TimeoutExpired, ET.ParseError):
        # Android may briefly expose no accessibility root during cold launch.
        return []


def find(label, timeout=35):
    end = time.monotonic() + timeout
    while time.monotonic() < end:
        for node in nodes():
            if label in (node.get("text"), node.get("content-desc")):
                return node
        time.sleep(.5)
    raise AssertionError(f"UI element not found: {label}")


def tap(label):
    node = find(label)
    bounds = [int(value) for value in re.findall(r"\d+", node.get("bounds"))]
    adb("shell", "input", "tap", str((bounds[0]+bounds[2])//2), str((bounds[1]+bounds[3])//2))
    time.sleep(.7)


def screenshot(name):
    adb("shell", "screencap", "-p", "/sdcard/rubix-smoke.png")
    adb("pull", "/sdcard/rubix-smoke.png", str(OUT/f"{name}.png"))


def check():
    adb("logcat", "-c")
    adb("shell", "am", "force-stop", "com.cubeguide")
    adb("shell", "am", "start", "-n", "com.cubeguide/.MainActivity")
    find("Scan puzzle")
    screenshot("home")

    tap("Enter colors manually")
    tap("Solve cube")
    find("Already solved")
    screenshot("manual-solved")
    tap("Back")
    find("Scan puzzle")
    tap("Practice")
    tap("Virtual cube")
    tap("Free play")
    # Select the rightmost clockwise control among the two 90-degree actions.
    options = [node for node in nodes() if node.get("text")=="90°"]
    assert options, "No virtual turn controls"
    bounds = [int(value) for value in re.findall(r"\d+", options[-1].get("bounds"))]
    adb("shell", "input", "tap", str((bounds[0]+bounds[2])//2), str((bounds[1]+bounds[3])//2))
    find("1 moves · drag to inspect")
    tap("Undo")
    find("Solved · drag to inspect")
    screenshot("virtual-turn-undo")
    tap("Back")
    tap("Hint mode")
    tap("Scramble cube")
    assert not any(node.get("text")=="Preview" for node in nodes()), "Hints opened automatically"
    tap("Hint")
    find("Preview", timeout=90)
    screenshot("hint")
    tap("Hide hint")
    tap("Back")
    tap("Back")
    tap("Learn")
    tap("Rookie")
    find("How the cube moves")
    screenshot("learn")
    log = adb("logcat", "-d", "-s", "AndroidRuntime:E")
    (OUT/"runtime.log").write_text(log, encoding="utf-8")
    assert "FATAL EXCEPTION" not in log, log
    (OUT/"result.txt").write_text("PASS: release launch, manual solve, virtual turn/undo, hints, navigation, learning.\n", encoding="utf-8")
    print("Signed optimized APK smoke test passed.")


try:
    check()
except Exception:
    screenshot("failure")
    (OUT/"failure.log").write_text(adb("logcat", "-d", "-t", "500"), encoding="utf-8")
    raise
