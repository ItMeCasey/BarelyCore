"""Checks that the public API only grows.

Usage: python scripts/api_check.py <layer> [...]          fails if a line of docs/api/<layer>.txt is gone
       python scripts/api_check.py --update <layer> [...]  rewrites the list after a build

Also fails when the jar names a mixin it does not contain: such a jar compiles, passes server tests and stops every client.

Reads the built jar in <layer>/build/libs with javap (from JAVA_HOME or PATH) and lists every public and protected
member of every class under com.itmecasey.barelycore.api.

When docs/api/<layer>-v2.txt exists it lists the unreleased API of that layer: the check also fails if it differs from
the jar in either direction, and --update rewrites it and leaves the released list alone.
"""
import json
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


def split_types(text):
    """Splits a list of types at the commas that are not inside <>."""
    parts, depth, start = [], 0, 0
    for i, c in enumerate(text):
        depth += (c == "<") - (c == ">")
        if c == "," and depth == 0:
            parts.append(text[start:i].strip())
            start = i + 1
    return {p for p in parts + [text[start:].strip()] if p}


def header(owner):
    """A class header as (declaration, superclass, interfaces); "extends" inside a type parameter does not count."""
    depth, words, word = 0, [], ""
    for c in owner + " ":
        if c == " " and depth == 0:
            words.append(word)
            word = ""
        else:
            depth += (c == "<") - (c == ">")
            word += c
    parts = {"": [], "extends": [], "implements": []}
    at = ""
    for w in words:
        if w in ("extends", "implements"):
            at = w
        else:
            parts[at].append(w)
    declaration, extends, implements = (" ".join(parts[k]) for k in ("", "extends", "implements"))
    if "interface" in parts[""]:
        return declaration, "", split_types(extends)
    return declaration, extends, split_types(implements)


def lost(released, current):
    """The released lines that are gone. A class may gain an interface; an interface may gain one only when that adds no
    abstract method that its implementers in other mods would lack."""
    now, headers, abstract = set(current), {}, {}
    for line in current:
        owner, _, member = line.partition(" :: ")
        headers[header(owner)[0]] = owner
        if " abstract " in member:
            abstract.setdefault(header(owner)[0].split()[-1].split("<")[0], set()).add(member)
    old_members = {}
    for line in released:
        owner, _, member = line.partition(" :: ")
        old_members.setdefault(owner, set()).add(member)
    renamed = {}
    for owner, members in old_members.items():
        declaration, parent, interfaces = header(owner)
        new = headers.get(declaration)
        if new is None or new == owner:
            continue
        _, new_parent, new_interfaces = header(new)
        gained = new_interfaces - interfaces
        safe = parent == new_parent and interfaces <= new_interfaces
        if " interface " in f" {declaration} " or " abstract " in f" {declaration} ":
            # Only interfaces of this API can be looked into.
            safe = safe and all(g.split("<")[0].startswith(PREFIX.replace("/", ".")) and
                                abstract.get(g.split("<")[0], set()) <= members for g in gained)
        if safe:
            renamed[owner] = new
    gone = []
    for line in released:
        owner, sep, member = line.partition(" :: ")
        if renamed.get(owner, owner) + sep + member not in now:
            gone.append(line)
    return sorted(gone)


def built(layer):
    properties = dict(line.split("=", 1) for line in (ROOT / layer / "gradle.properties").read_text().splitlines()
                      if "=" in line and not line.startswith("#"))
    loader, mc = layer.split("-", 1)
    return ROOT / layer / "build" / "libs" / f"barelycore-{loader}-mc{mc}-{properties['mod_version']}.jar"


def absent_mixins(layer):
    with zipfile.ZipFile(built(layer)) as z:
        names, gone = set(z.namelist()), []
        for config in (n for n in names if n.endswith(".mixins.json")):
            data = json.loads(z.read(config))
            for name in data.get("mixins", []) + data.get("client", []) + data.get("server", []):
                path = f"{data['package']}.{name}".replace(".", "/") + ".class"
                if path not in names:
                    gone.append(f"{config}: {name}")
    return sorted(gone)


def signatures(layer):
    jar = built(layer)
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
        for mixin in absent_mixins(layer):
            failed = True
            print(f"API FAIL {layer}: the jar has no class for the mixin {mixin}")
        current = signatures(layer)
        if update:
            target = pending if pending.exists() else listing
            target.parent.mkdir(parents=True, exist_ok=True)
            target.write_text("\n".join(current) + "\n", encoding="utf-8", newline="\n")
            print(f"API LIST {target.stem}: {len(current)} lines")
            continue
        # A build that has never been released has no released list.
        released = [l for l in listing.read_text(encoding="utf-8").splitlines() if keep(l)] if listing.exists() else []
        gone = lost(released, current)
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
