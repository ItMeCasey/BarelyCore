"""Runs the dev screenshot tour on a real game client for one layer and collects the screenshots.

Usage: python scripts/client_tour.py <layer> [<layer> ...]     e.g. neoforge-1.21.1 forge-26.2

Starts `gradlew runClient` with BARELYCORE_SHOTS set through the studio's isolated launcher (launch-isolated.ps1 in the
user's .claude\\tools folder), which runs the game on a hidden Windows desktop so its window, focus and cursor cannot reach the
person using the PC, and mutes it. Waits for the tour to finish (it quits the game itself), stops anything left over, and
prints the screenshot names. Screenshots land in <layer>/run/screenshots. The game output is read from the launcher's log.
"""
import os
import re
import shutil
import subprocess
import sys
import time
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
ISOLATED = (__import__("os").path.expanduser("~") + '\\.claude\\tools\\launch-isolated.ps1')
TIMEOUT = int(os.environ.get("BARELYCORE_TOUR_TIMEOUT", "240"))  # counted from when the build holds a Gradle slot
OPTIONS = (
    "soundCategory_master:0.0\nmusic:0.0\npauseOnLostFocus:false\nonboardAccessibility:false\n"
    "skipMultiplayerWarning:true\njoinedFirstServer:true\ntutorialStep:none\nfullscreen:false\nguiScale:3\nlang:en_us\n"
)


DESKTOP = os.environ.get("BARELYCORE_DESKTOP", "BCoreTest")
STATE = Path(os.environ.get("LOCALAPPDATA", "")) / "launch-isolated"
GAME_LOG = STATE / f"{DESKTOP}.log"


def leftovers(folder):
    """Process ids of a client still running for this build. Never a server: the loopback check's runs beside it."""
    query = ("Get-CimInstance Win32_Process -Filter \"Name='java.exe'\" | Where-Object { $_.CommandLine -and "
             "($_.CommandLine.Replace('/', '\\') -like ('*' + $env:BC_LAYER + '\\*'))  -and ($_.CommandLine -notmatch 'runServer|runIntegrationServer|userdev_server|serverRun|KnotServer|dli.env=server') } | ForEach-Object { $_.ProcessId }")
    found = subprocess.run(["powershell", "-NoProfile", "-Command", query], capture_output=True, text=True,
                           env={**os.environ, "BC_LAYER": str(Path(folder))})
    return [int(line) for line in found.stdout.split() if line.isdigit()]


def clean_up(folder):
    """Stops the hidden desktop's run and every process left over from this build, and checks they are gone."""
    subprocess.run(["powershell", "-NoProfile", "-File", ISOLATED, "-Kill", "-Desktop", DESKTOP, "-WorkDir", str(ROOT)],
                   capture_output=True)
    for attempt in range(5):
        running = leftovers(folder)
        if not running:
            return
        for pid in running:
            subprocess.run(["taskkill", "/F", "/T", "/PID", str(pid)], capture_output=True)
        time.sleep(2)
    raise RuntimeError(f"Could not stop processes {leftovers(folder)} of {folder}")


def run_isolated(folder, gradle_args, extra_env, done_marker, timeout=TIMEOUT, wait_minutes=60):
    """Runs `gradlew <gradle_args>` in folder on the hidden desktop; returns (output lines, timed_out).

    The launcher is started with the project root as its work folder, waits for a client
    slot inside the launcher for up to wait_minutes, and the run itself is limited to `timeout` seconds from the moment it starts.
    extra_env is set in the command itself (the launcher runs it with cmd.exe /c), the marker ends the wait, and the launcher's scoped
    -Kill removes whatever is still running afterwards.
    """
    state_file = STATE / f"{DESKTOP}.json"
    if state_file.exists():
        state_file.unlink()
    clean_up(folder)
    # A log left by the previous run must never be read as this one.
    if GAME_LOG.exists():
        GAME_LOG.unlink()
    start = GAME_LOG.stat().st_size if GAME_LOG.exists() else 0
    sets = "".join(f'set "{k}={v}"&& ' for k, v in extra_env.items())
    # One Gradle build at a time on this PC: the slot wrapper (Git bash, not WSL bash) waits for its turn before the client builds.
    gradle = ('"C:\\Program Files\\Git\\usr\\bin\\bash.exe" ' + __import__("os").path.expanduser("~").replace("\\", "/") + '/.claude/tools/gradle-slot.sh ./gradlew')
    if re.search(r"-1\.(19|2[01])", Path(folder).name):
        # The Gradle versions of the 1.x builds cannot run on the PC's Java 25.
        sets += f'set "JAVA_HOME={Path.home() / "tools" / "jdk-21"}"&& '
    command = f'cd /d "{folder}" && {sets}{gradle} {gradle_args}'
    launcher = subprocess.Popen(["powershell", "-NoProfile", "-File", ISOLATED, "-Run", "-Desktop", DESKTOP, "-WorkDir", str(ROOT),
                                 "-RunDir", str(Path(folder) / "run"), "-Command", command, "-WaitMinutes", str(wait_minutes)],
                                stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)

    def lines():
        if not GAME_LOG.exists():
            return []
        data = GAME_LOG.read_bytes()
        offset = start if len(data) >= start else 0
        return data[offset:].decode("utf-8", errors="replace").splitlines()

    waited = time.time()
    while not state_file.exists() and launcher.poll() is None and time.time() - waited < wait_minutes * 60 + 60:
        time.sleep(5)
    start = 0  # the launcher truncates the desktop's log when the run starts
    began = time.time()
    done = False
    while time.time() - began < timeout:
        time.sleep(2)
        current = lines()
        if current and "slots busy" in current[-1]:
            began = time.time()
        if any(done_marker in line for line in current):
            done = True
            break
        # A failed build or a crashed game never prints the marker; waiting out the timeout only wastes the slot.
        if any(line.startswith("BUILD FAILED") or "Mixin apply failed" in line or "ModLoadingException: Loading errors" in line for line in current):
            time.sleep(5)
            break
    if done:
        time.sleep(15)  # the tour quits the game itself; give it a moment before anything is stopped
    out = lines()
    if launcher.poll() is None:
        launcher.kill()
    clean_up(folder)
    return out, not done


def glyph_pack(run):
    """A pack with a red atlas from when Core had 100 glyphs, and its own green SORT."""
    from PIL import Image
    pack = run / "resourcepacks" / "glyphtest"
    gui = pack / "assets/barelycore/textures/gui"
    (gui / "glyph").mkdir(parents=True, exist_ok=True)
    (pack / "pack.mcmeta").write_text('{"pack": {"description": "Glyph test", "pack_format": 15, "supported_formats": [1, 9999], '
                                      '"min_format": 1, "max_format": 9999}}')
    atlas = Image.open(ROOT / "common/src/main/resources/assets/barelycore/textures/gui/glyphs.png").convert("RGBA")
    old = Image.new("RGBA", (256, 13 * 32))
    for cell in range(100):
        at = (cell % 8 * 32, cell // 8 * 32)
        alpha = atlas.crop((*at, at[0] + 32, at[1] + 32)).getchannel("A")
        old.paste((255, 70, 70, 255), at, alpha)
    old.save(gui / "glyphs.png")
    Image.new("RGBA", (32, 32), (60, 220, 90, 255)).save(gui / "glyph/sort.png")
    with (run / "options.txt").open("a") as options:
        options.write('\nresourcePacks:["vanilla","mod_resources","fabric","file/glyphtest"]\n')


def tour(layer):
    folder = ROOT / layer
    run = folder / "run"
    run.mkdir(exist_ok=True)
    (run / "options.txt").write_text(OPTIONS + os.environ.get("BARELYCORE_OPTIONS", "").replace(",", "\n"))
    if os.environ.get("BARELYCORE_SHOTS") == "glyphs":
        glyph_pack(run)
    shots = run / "screenshots"
    if shots.exists():
        shutil.rmtree(shots)
    start = time.time()
    log, timed_out = run_isolated(folder, "runClient --no-daemon -q -PdevTools" + (f" -PdevMods={os.environ['BARELYCORE_MODS']}" if os.environ.get("BARELYCORE_MODS") else ""), {"BARELYCORE_SHOTS": os.environ.get("BARELYCORE_SHOTS", "1")},
                                  "BARELYCORE-SHOTS DONE")
    (run / "client_tour.log").write_text("\n".join(log), encoding="utf-8")
    names = sorted(p.name for p in shots.glob("*.png")) if shots.exists() else []
    done = any("BARELYCORE-SHOTS DONE" in line for line in log)
    checks = [l[l.index("BARELYCORE-SHOTS"):] for l in log if "BARELYCORE-SHOTS PASS" in l or "BARELYCORE-SHOTS FAIL" in l]
    print("\n".join(checks))
    errors = [l for l in log if re.search(r"barelycore.*(Exception|Error)|ModLoadingException|Crash report saved|SHOTS FAIL", l, re.I)]
    status = "TOUR PASS" if done and not timed_out and not errors else "TOUR FAIL"
    detail = "" if status == "TOUR PASS" else f": done={done} timed_out={timed_out} first_error={errors[:1]}"
    return f"{status} {layer} ({len(names)} screenshots, {int(time.time() - start)}s){detail}"


if __name__ == "__main__":
    bad = 0
    for layer in sys.argv[1:]:
        result = tour(layer)
        print(result, flush=True)
        bad += result.startswith("TOUR FAIL")
    sys.exit(1 if bad else 0)
