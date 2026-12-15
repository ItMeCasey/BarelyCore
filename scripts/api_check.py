"""Checks that the public API only grows.

Usage: python scripts/api_check.py <layer> [...]          fails if a line of docs/api/<layer>.txt is gone
       python scripts/api_check.py --update <layer> [...]  rewrites the list after a build

Reads the built jar in <layer>/build/libs with javap (from JAVA_HOME or PATH) and lists every public and protected
member of every class under com.itmecasey.barelycore.api.

When docs/api/<layer>-v2.txt exists it lists the unreleased API of that layer: the check also fails if it differs from
the jar in either direction, and --update rewrites it and leaves the released list alone.
"""
import os
import re
import shutil
import subprocess
import sys
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
PREFIX = "com/itmecasey/barelycore/api/"


def javap():
    home = os.environ.get("JAVA_HOME")
    if home:
        found = shutil.which("javap", path=str(Path(home) / "bin"))
        if found:
            return found
    found = shutil.which("javap")
    if not found:
        sys.exit("javap not found; set JAVA_HOME")
    return found


# Forge 1.19.x jars name the position setters of the widget shims either way depending on the reobfuscation step, so they
# are not part of what is compared. They only satisfy the stand-in LayoutElement interface.
SHIM = re.compile(r"public void (setX|setY|m_94214_|m_94215_)\(int\);")


def keep(line):
    return not SHIM.search(line)


def signatures(layer):
    properties = dict(line.split("=", 1) for line in (ROOT / layer / "gradle.properties").read_text().splitlines()
                      if "=" in line and not line.startswith("#"))
    loader, mc = layer.split("-", 1)
    jar = ROOT / layer / "build" / "libs" / f"barelycore-{loader}-mc{mc}-{properties['mod_version']}.jar"
    with zipfile.ZipFile(jar) as z:
        classes = sorted(n[:-6].replace("/", ".") for n in z.namelist() if n.startswith(PREFIX) and n.endswith(".class"))
    out = subprocess.run([javap(), "-protected", "-classpath", str(jar), *classes], capture_output=True, text=True,
                         check=True).stdout
    lines, owner = set(), None
    for raw in out.splitlines():
        line = raw.strip()
        if line.endswith("{"):
            owner = line[:-1].strip()
            lines.add(owner)
        elif owner and line.endswith(";") and line.startswith(("public", "protected")):
            lines.add(f"{owner} :: {line}")
    return sorted(line for line in lines if keep(line))


def main():
    update = "--update" in sys.argv
    failed = False
    for layer in (a for a in sys.argv[1:] if not a.startswith("--")):
        listing = ROOT / "docs" / "api" / f"{layer}.txt"
        # A layer with unreleased additions keeps them in <layer>-v2.txt; the released list stays frozen until release.
        pending = ROOT / "docs" / "api" / f"{layer}-v2.txt"
        current = signatures(layer)
        if update:
            target = pending if pending.exists() else listing
            target.parent.mkdir(parents=True, exist_ok=True)
            target.write_text("\n".join(current) + "\n", encoding="utf-8", newline="\n")
            print(f"API LIST {target.stem}: {len(current)} lines")
            continue
        # A build that has never been released has no released list.
        released = [l for l in listing.read_text(encoding="utf-8").splitlines() if keep(l)] if listing.exists() else []
        gone = sorted(set(released) - set(current))
        failed = failed or bool(gone)
        print(f"API {'FAIL' if gone else 'PASS'} {layer}")
        for line in gone:
            print("  removed or changed:", line)
        if pending.exists():
            listed = {l for l in pending.read_text(encoding="utf-8").splitlines() if keep(l)}
            stale = sorted(listed ^ set(current))
            failed = failed or bool(stale)
            print(f"API {'FAIL' if stale else 'PASS'} {pending.stem}" + (" (out of date; run with --update)" if stale else ""))
            for line in stale:
                print("  missing from the jar:" if line in listed else "  not in the list:", line)
    sys.exit(1 if failed else 0)


if __name__ == "__main__":
    main()
