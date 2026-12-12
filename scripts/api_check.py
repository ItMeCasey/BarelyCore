"""Checks that the public API only grows.

Usage: python scripts/api_check.py <layer> [...]          fails if a line of docs/api/<layer>.txt is gone
       python scripts/api_check.py --update <layer> [...]  rewrites the list after a build

Reads the built jar in <layer>/build/libs with javap (from JAVA_HOME or PATH) and lists every public and protected
member of every class under com.itmecasey.barelycore.api.
"""
import os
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
    return sorted(lines)


def main():
    update = "--update" in sys.argv
    failed = False
    for layer in (a for a in sys.argv[1:] if not a.startswith("--")):
        listing = ROOT / "docs" / "api" / f"{layer}.txt"
        current = signatures(layer)
        if update:
            listing.parent.mkdir(parents=True, exist_ok=True)
            listing.write_text("\n".join(current) + "\n", encoding="utf-8", newline="\n")
            print(f"API LIST {layer}: {len(current)} lines")
            continue
        gone = sorted(set(listing.read_text(encoding="utf-8").splitlines()) - set(current))
        failed = failed or bool(gone)
        print(f"API {'FAIL' if gone else 'PASS'} {layer}")
        for line in gone:
            print("  removed or changed:", line)
    sys.exit(1 if failed else 0)


if __name__ == "__main__":
    main()
