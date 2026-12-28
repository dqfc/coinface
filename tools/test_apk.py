#!/usr/bin/env python3
"""Installs Mr.CoinFace on a phone or emulator, checks each screen and leaves it open to play.

  tools/test_apk.py                 newest GitHub build of main
  tools/test_apk.py MrCoinFace.apk  a file you already have
  tools/test_apk.py --open          just install and open it, no checks
  tools/test_apk.py --stop          shut the emulator down

Uses a phone if one is plugged in with USB debugging on, otherwise starts the emulator.
Needs the Android SDK in ~/Android/Sdk (or ANDROID_HOME).
"""
import argparse
import json
import os
import re
import subprocess
import sys
import tempfile
import time
import xml.etree.ElementTree as ET
from pathlib import Path

SDK = Path(os.environ.get("ANDROID_HOME") or Path.home() / "Android/Sdk")
ADB = SDK / "platform-tools/adb"
EMULATOR = SDK / "emulator/emulator"
AVD = "coinface"
IMAGE = "system-images;android-30;google_apis;x86_64"
REPO = "dqfc/coinface"
APP = "com.coinface.app"
ICONS = 11
OUT = Path.home() / "Android/test-results"

serial = None
results = []


def run(*cmd, check=True, timeout=60, **kw):
    done = subprocess.run([str(c) for c in cmd], capture_output=True, text=True, errors="replace", timeout=timeout, **kw)
    if check and done.returncode:
        sys.exit(f"Failed: {' '.join(map(str, cmd))}\n{done.stdout}{done.stderr}")
    return done.stdout


def adb(*args, **kw):
    return run(ADB, "-s", serial, *args, **kw)


def shell(command, **kw):
    return adb("shell", command, **kw)


def wait_for(test, seconds, every=0.5):
    end = time.time() + seconds
    while True:
        value = test()
        if value or time.time() > end:
            return value
        time.sleep(every)


# --- Device -----------------------------------------------------------------

def devices():
    rows = [line.split() for line in run(ADB, "devices").splitlines()[1:] if line.strip()]
    if any(row[1] == "unauthorized" for row in rows):
        print("A phone is plugged in but not authorized: unlock it and accept the USB debugging prompt.")
    return [row[0] for row in rows if row[1] == "device"]


def emulator_serial():
    for name in devices():
        if name.startswith("emulator-") and AVD in run(ADB, "-s", name, "emu", "avd", "name", check=False).split():
            return name
    return None


def create_avd():
    if AVD in run(EMULATOR, "-list-avds").split():
        return
    print("Creating the emulator (first time only)...")
    env = dict(os.environ, ANDROID_HOME=str(SDK))
    jdk = SDK.parent / "jdk"
    if jdk.exists():
        env["JAVA_HOME"] = str(jdk)
    run(SDK / "cmdline-tools/latest/bin/avdmanager", "create", "avd", "-n", AVD, "-k", IMAGE,
        input="no\n", env=env, timeout=120)
    home = Path(os.environ.get("ANDROID_AVD_HOME") or Path.home() / ".android/avd")
    config = home / f"{AVD}.avd/config.ini"
    # A small screen and modest memory, so it runs on a low-end computer.
    settings = {"hw.lcd.width": "720", "hw.lcd.height": "1280", "hw.lcd.density": "320", "hw.ramSize": "2048",
                "hw.cpu.ncore": "2", "hw.keyboard": "yes", "hw.gpu.enabled": "yes", "hw.gpu.mode": "host"}
    kept = [l for l in config.read_text().splitlines() if l.split("=")[0].strip() not in settings]
    config.write_text("\n".join(kept + [f"{k}={v}" for k, v in settings.items()]) + "\n")


def start_emulator(headless):
    global serial
    serial = emulator_serial()
    if serial:
        return
    create_avd()
    print("Starting the emulator. The first start can take several minutes...")
    OUT.mkdir(parents=True, exist_ok=True)
    command = [str(EMULATOR), "-avd", AVD, "-no-boot-anim", "-no-metrics"]
    # The real graphics chip: with software graphics, ads are too slow to open and time out.
    command += ["-no-window"] if headless else ["-gpu", "host"]
    with open(OUT / "emulator.log", "w") as log:
        process = subprocess.Popen(command, stdout=log, stderr=log, stdin=subprocess.DEVNULL, start_new_session=True)

    def booted():
        global serial
        if process.poll() is not None:
            sys.exit(f"The emulator stopped. See {OUT / 'emulator.log'}")
        serial = emulator_serial()
        return serial and shell("getprop sys.boot_completed", check=False).strip() == "1"

    if not wait_for(booted, 600, 2):
        sys.exit(f"The emulator did not finish starting. See {OUT / 'emulator.log'}")
    wait_for(lambda: "package:" in shell("pm path android", check=False), 60, 2)


def pick_device(headless):
    global serial
    phones = [name for name in devices() if not name.startswith("emulator-")]
    if len(phones) > 1:
        sys.exit("More than one phone is plugged in. Unplug all but one.")
    if phones:
        serial = phones[0]
        print("Using the plugged-in phone.")
    else:
        start_emulator(headless)


# --- App --------------------------------------------------------------------

def download():
    print("Downloading the newest build from GitHub...")
    runs = json.loads(run("gh", "run", "list", "-R", REPO, "--workflow", "build.yml", "--branch", "main",
                          "--limit", "20", "--json", "databaseId,conclusion"))
    good = [r["databaseId"] for r in runs if r["conclusion"] == "success"]
    if not good:
        sys.exit("No successful build of main found.")
    folder = tempfile.mkdtemp(prefix="coinface-")
    run("gh", "run", "download", good[0], "-R", REPO, "-n", "MrCoinFace-apk", "-D", folder, timeout=300)
    return Path(folder) / "MrCoinFace.apk"


def install(apk):
    print("Installing...")
    done = subprocess.run([str(ADB), "-s", serial, "install", "-r", str(apk)], capture_output=True, text=True, timeout=300)
    text = done.stdout + done.stderr
    if "INSTALL_FAILED_UPDATE_INCOMPATIBLE" in text:
        sys.exit("An older Mr.CoinFace with a different signature is installed. Uninstall it, then run this again.")
    if "Success" not in text:
        sys.exit(f"Install failed:\n{text}")


def launch():
    shell(f"am start -W -n {APP}/.MainActivity")


def screen():
    """The activity in front, such as com.coinface.app/.ShopActivity."""
    found = re.search(r"mResumedActivity.*? (\S+/\S+)|topResumedActivity.*? (\S+/\S+)",
                      shell("dumpsys activity activities", check=False))
    return (found.group(1) or found.group(2)) if found else ""


def on(name, seconds=15):
    return bool(wait_for(lambda: name in screen(), seconds))


def nodes():
    """Everything visible, as (id, text, enabled, x, y)."""
    for _ in range(4):
        shell("rm -f /sdcard/ui.xml; uiautomator dump /sdcard/ui.xml", check=False)
        try:
            root = ET.fromstring(shell("cat /sdcard/ui.xml", check=False))
        except ET.ParseError:
            time.sleep(1)
            continue
        found = []
        for node in root.iter("node"):
            left, top, right, bottom = map(int, re.findall(r"-?\d+", node.get("bounds")))
            found.append((node.get("resource-id").split("/")[-1], node.get("text"), node.get("enabled") == "true",
                          (left + right) // 2, (top + bottom) // 2))
        return found
    return []


def tap(x, y):
    shell(f"input tap {x} {y}")


def press(button):
    for name, _, _, x, y in nodes():
        if name == button:
            tap(x, y)
            return True
    return False


def back_to_menu():
    for _ in range(4):
        if ".MainActivity" in screen():
            return True
        shell("input keyevent BACK")
        time.sleep(1.5)
    launch()
    return on(".MainActivity")


def size():
    width, height = re.findall(r"(\d+)x(\d+)", shell("wm size"))[-1]
    return int(width), int(height)


def picture(name):
    data = subprocess.run([str(ADB), "-s", serial, "exec-out", "screencap", "-p"], capture_output=True, timeout=60).stdout
    (OUT / f"{name}.png").write_bytes(data)


def app_log():
    return adb("logcat", "-d", "-s", "Ads:*", "AndroidRuntime:E", check=False)


def music_playing():
    found = re.search(r"userId=(\d+)", shell(f"dumpsys package {APP}"))
    return bool(found and re.search(rf"u/pid:{found.group(1)}/.*state:started", shell("dumpsys audio")))


def report(name, ok, note=""):
    results.append(ok)
    print(f"  {'PASS' if ok else 'FAIL'}  {name}{'  - ' + note if note and not ok else ''}", flush=True)


# --- Checks -----------------------------------------------------------------

def check_menu():
    launch()
    report("App opens", on(".MainActivity"))
    names = [node[0] for node in nodes()]
    report("Menu has Play, Badog, Shop and Privacy policy",
           all(b in names for b in ("playButton", "badogButton", "shopButton", "privacyButton")))
    report("Menu music plays", bool(wait_for(music_playing, 5)))
    picture("1-menu")


def check_badog():
    press("badogButton")
    report("Badog opens", on(".GameActivity"))
    report("Badog music plays", bool(wait_for(music_playing, 5)))
    before = [node[3:] for node in nodes() if node[0] == "coinFace"]
    press("coinFace")
    time.sleep(1)
    after = [node[3:] for node in nodes() if node[0] == "coinFace"]
    report("Badog face jumps when tapped", bool(before and after and before != after))
    picture("2-badog")
    back_to_menu()


def check_shop():
    press("shopButton")
    report("Shop opens", on(".ShopActivity"))
    report("Shop music plays", bool(wait_for(music_playing, 5)))
    picture("3-shop")
    width, height = size()
    seen = set()
    for _ in range(6):
        names = {node[1] for node in nodes() if node[0] == "iconName"}
        if names <= seen:
            break
        seen |= names
        shell(f"input swipe {width // 2} {height * 3 // 4} {width // 2} {height // 3} 500")
        time.sleep(1)
    report(f"Shop lists all {ICONS} icons", len(seen) == ICONS, f"found {len(seen)}: {', '.join(sorted(seen))}")
    picture("4-shop-bottom")
    back_to_menu()


def check_game():
    press("playButton")
    report("Flying game opens", on(".FlyActivity"))
    report("Game music plays", bool(wait_for(music_playing, 5)))
    width, height = size()
    tap(width // 2, height // 2)
    time.sleep(0.4)
    picture("5-game")
    # With no more taps the player falls. The score screen then opens the share menu on top.
    ended = wait_for(lambda: ".FlyActivity" not in screen() and ".ScoreActivity" in
                     shell("dumpsys activity activities"), 20)
    report("Crashing shows the score", bool(ended))
    time.sleep(2)
    picture("6-score")
    back_to_menu()


def check_ad():
    """Opens a shop ad. Counting it needs a person to watch it, so that part is left to you."""
    press("shopButton")
    on(".ShopActivity")
    opened = False
    end = time.time() + 90
    while not opened and time.time() < end:
        offers = [n for n in nodes() if n[0] == "iconButton" and re.search(r"\d+/\d+", n[1])]
        if not offers:
            report("Shop ad opens", False, "every visible icon is already unlocked")
            return
        if offers[0][2]:
            tap(*offers[0][3:])
            opened = bool(wait_for(lambda: "Started showing ad" in
                                   adb("logcat", "-d", "-s", "UnityAds:I", check=False), 15))
        else:
            time.sleep(2)  # still loading
    problems = [l.split("Ads", 1)[1].lstrip(" :") for l in app_log().splitlines() if re.search(r"\bAds\b.*(Init|load|Show) failed", l)]
    report("Shop ad opens", opened, problems[-1] if problems else "no ad started within 90 seconds")
    if opened:
        time.sleep(2)
        picture("7-ad")
    # Close the app rather than tapping around inside an ad.
    shell(f"am force-stop {APP}")


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("apk", nargs="?", type=Path)
    parser.add_argument("--open", action="store_true", help="install and open only")
    parser.add_argument("--headless", action="store_true", help="run the emulator without a window")
    parser.add_argument("--stop", action="store_true", help="shut the emulator down")
    args = parser.parse_args()

    if not ADB.exists():
        sys.exit(f"Android tools not found in {SDK}")
    if args.stop:
        name = emulator_serial()
        print(run(ADB, "-s", name, "emu", "kill") if name else "The emulator is not running.")
        return
    if args.apk and not args.apk.is_file():
        sys.exit(f"No such file: {args.apk}")

    apk = args.apk or download()
    OUT.mkdir(parents=True, exist_ok=True)
    pick_device(args.headless)
    shell("input keyevent WAKEUP; wm dismiss-keyguard", check=False)
    install(apk)
    if args.open:
        launch()
        print("Mr.CoinFace is open.")
        return

    for old in OUT.glob("[0-9]-*.png"):
        old.unlink()
    shell(f"am force-stop {APP}")
    adb("logcat", "-c", check=False)
    print("Checking (please don't touch the device until this is done):")
    for check in (check_menu, check_badog, check_shop, check_game, check_ad):
        check()
    log = app_log()
    (OUT / "app.log").write_text(log)
    report("No crashes", f"Process: {APP}" not in log, f"see {OUT / 'app.log'}")

    launch()
    print(f"\n{sum(results)} of {len(results)} checks passed. Screenshots: {OUT}")
    print("The app is open, so you can try it yourself.")
    sys.exit(0 if all(results) else 1)


if __name__ == "__main__":
    main()
