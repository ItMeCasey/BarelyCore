"""Run the consumer mod on a real client against a dedicated server on loopback.

Usage: python scripts/neoforge_26_3_loopback.py [<loader>-<version>], default neoforge-26.3
"""
from pathlib import Path
import shutil
import socket
import subprocess
import sys
import time

import client_tour as tour
from client_tour import ROOT, OPTIONS


# Registered for this check in the local port registry (the user's global CLAUDE.md).
PORT = 8766
# Every Gradle build on this PC goes through the slot wrapper; the client side does the same inside client_tour.
GIT_BASH = r"C:\Program Files\Git\usr\bin\bash.exe"
GRADLE_SLOT = (__import__("os").path.expanduser("~").replace("\\", "/") + '/.claude/tools/gradle-slot.sh')


def main():
    name = sys.argv[1] if len(sys.argv) > 1 else "neoforge-26.3"
    layer = ROOT / name
    client_task = "runIntegrationClient" if name.startswith("fabric") else "runClient"
    run = layer / "build" / "run-integration-server"
    run.mkdir(parents=True, exist_ok=True)
    port = PORT
    with socket.socket() as probe:
        if probe.connect_ex(("127.0.0.1", port)) == 0:
            raise RuntimeError(f"Port {port} is already in use; stop whatever holds it before running this check")
    (run / "server.properties").write_text(
        f"server-ip=127.0.0.1\nserver-port={port}\nonline-mode=false\nwhite-list=false\n"
        "gamemode=creative\nforce-gamemode=true\nlevel-type=minecraft:flat\n"
        "generate-structures=false\nview-distance=4\nsimulation-distance=4\n",
        encoding="utf-8",
    )
    (run / "eula.txt").write_text("eula=true\n", encoding="utf-8")
    (layer / "run").mkdir(exist_ok=True)
    if name.startswith("forge"):
        install_fixture(layer, run)
    logfile = run / "acceptance-server.log"
    with logfile.open("wb") as stream:
        server = subprocess.Popen(
            [GIT_BASH, GRADLE_SLOT, "./gradlew",
             *(["runServer", "-Pintegration"] if name.startswith("forge") else ["runIntegrationServer"]),
             "-PdevTools", *offline(name), "--no-daemon"],
            cwd=layer, stdin=subprocess.DEVNULL, stdout=stream, stderr=subprocess.STDOUT,
        )
        try:
            wait_for_server(server, logfile)
            (layer / "run" / "options.txt").write_text(OPTIONS, encoding="utf-8")
            tour.DESKTOP = "BCoreLoopback"
            tour.GAME_LOG = tour.STATE / "BCoreLoopback.log"
            log, timed_out = tour.run_isolated(
                layer, f"{client_task} --no-daemon {''.join(offline(name))} -q -PdevTools",
                {"BARELYCORE_SHOTS": "1", "BARELYCORE_CONNECT": str(port)},
                "BARELYCORE-SHOTS DONE", timeout=240,  # counted from when the build holds a Gradle slot
            )
            (run / "acceptance-client.log").write_text("\n".join(log), encoding="utf-8")
            checks = [line for line in log if "BARELYCORE-SHOTS PASS" in line or "BARELYCORE-SHOTS FAIL" in line]
            print("\n".join(checks), flush=True)
            if timed_out or any("SHOTS FAIL" in check for check in checks) or not any(
                "PASS consumer joined separate dedicated server" in check for check in checks
            ):
                raise RuntimeError(f"Loopback acceptance failed. See {run / 'acceptance-client.log'}")
            print(f"LOOPBACK PASS {name}", flush=True)
        finally:
            stop_server(server)


def offline(name: str):
    """ForgeGradle's version manifest expires and refuses to refresh offline."""
    return [] if name.startswith("forge") else ["--offline"]


def install_fixture(layer: Path, server_run: Path):
    """Forge loads the consumer mod as a jar from each run folder's mods."""
    subprocess.run([GIT_BASH, GRADLE_SLOT, "./gradlew", "integrationFixtureJar", "-PdevTools",
                    "--no-daemon", "-q"], cwd=layer, check=True)
    jar = next((layer / "build" / "libs").glob("*-integration-fixture.jar"))
    for folder in (layer / "run" / "mods", server_run / "mods"):
        folder.mkdir(parents=True, exist_ok=True)
        shutil.copy2(jar, folder / jar.name)


def stop_server(server):
    """Ends the server by the port it holds: the slot wrapper's shell breaks the process tree that taskkill follows.

    The port was free before this run started the server, so whatever listens on it now is that server. Gradle then
    finishes on its own and the wrapper releases its slot; the tree kill is only for a server that never listened.
    """
    subprocess.run(["powershell", "-NoProfile", "-Command",
                    f"Get-NetTCPConnection -State Listen -LocalPort {PORT} -ErrorAction SilentlyContinue | "
                    "ForEach-Object { Stop-Process -Id $_.OwningProcess -Force }"], capture_output=True)
    try:
        server.wait(timeout=60)
    except subprocess.TimeoutExpired:
        subprocess.run(["taskkill", "/PID", str(server.pid), "/T", "/F"], capture_output=True)
        server.wait(timeout=15)


def wait_for_server(server, logfile: Path):
    deadline = time.monotonic() + 120
    while time.monotonic() < deadline:
        if server.poll() is not None:
            break
        if 'For help, type "help"' in logfile.read_text(encoding="utf-8", errors="replace"):
            return
        time.sleep(1)
    raise RuntimeError(f"Dedicated server did not start. See {logfile}")


if __name__ == "__main__":
    main()
