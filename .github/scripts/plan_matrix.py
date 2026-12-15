#!/usr/bin/env python3
"""Picks the builds a workflow run needs, so unaffected Minecraft versions and loaders are never built.

  plan_matrix.py build   [--before SHA] [--sha SHA] [--files PATH...]   builds whose sources changed
  plan_matrix.py release --tag vYYYY.M.N                                builds whose own mod_version equals the tag

Which shared folders a build compiles is read from its build.gradle, so a new source folder needs no change here.
Writes matrix=<json> and any=true|false to $GITHUB_OUTPUT.
"""
import argparse
import json
import os
import re
import subprocess
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
JAVA = {"1.19.2": 17, "1.19.4": 17, "1.20.1": 17, "1.21.1": 21, "26.1.2": 25, "26.2": 25, "26.3": 25, "26.4": 25}
# Forge and NeoForge before 26.x run a real server for the load check: their game test server fails without game tests.
RUN_SERVER = {f"{loader}-{mc}" for loader in ("forge", "neoforge") for mc in ("1.19.2", "1.19.4", "1.20.1", "1.21.1")}
TEST_BUILD = "neoforge-26.3"  # the one build for a change to the unit tests alone
# Never part of a jar.
NOTHING = re.compile(r"^(docs|branding|curseforge|scripts|\.github)/|^[^/]*\.md$|^(LICENSE|\.gitignore)$"
                     r"|(^|/)src/(dev|devtest)/")


def builds(root=ROOT):
    found = [p.parent.name for p in root.glob("*/build.gradle")]
    return sorted(found, key=lambda m: ([int(n) for n in m.split("-", 1)[1].split(".")], m))


def sources(module, root=ROOT):
    """Folders outside the build's own that its build.gradle compiles."""
    mc = module.split("-", 1)[1]
    text = (root / module / "build.gradle").read_text(encoding="utf-8")
    return {path.replace("${minecraft_version}", mc).rstrip("/")
            for path in re.findall(r"""['"]\.\./([^'"]+)['"]""", text)}


def affected(files, root=ROOT):
    every = builds(root)
    if files is None:
        return every  # cannot tell what changed
    used = {module: sources(module, root) for module in every}
    picked = set()
    for path in files:
        if NOTHING.search(path):
            continue
        if path.startswith("common/src/test/"):
            picked.add(TEST_BUILD)
            continue
        top = path.split("/", 1)[0]
        if top in used:
            picked.add(top)
            continue
        users = [m for m in every if any(path.startswith(folder + "/") for folder in used[m])]
        picked.update(users or every)  # an unknown path builds everything
    return [m for m in every if m in picked]


def version_of(module, root=ROOT):
    text = (root / module / "gradle.properties").read_text(encoding="utf-8")
    return re.search(r"^mod_version=(\S+)", text, re.M).group(1)


def released(tag, root=ROOT):
    version = tag.removeprefix("v")
    return [m for m in builds(root) if version_of(m, root) == version]


def changed(before, sha):
    if not before or set(before) == {"0"}:
        before = sha + "^"
    out = subprocess.run(["git", "diff", "--name-only", "--no-renames", before, sha], capture_output=True, text=True,
                         cwd=ROOT)
    return out.stdout.splitlines() if out.returncode == 0 else None


def entry(module):
    loader, mc = module.split("-", 1)
    task = "runServer" if loader == "fabric" or module in RUN_SERVER else "runGameTestServer"
    return {"module": module, "java": JAVA[mc], "check": task}


def main(argv=None):
    parser = argparse.ArgumentParser()
    parser.add_argument("mode", choices=["build", "release"])
    parser.add_argument("--before")
    parser.add_argument("--sha", default="HEAD")
    parser.add_argument("--tag")
    parser.add_argument("--files", nargs="*", help="changed paths, instead of asking git")
    args = parser.parse_args(argv)
    if args.mode == "release":
        picked = released(args.tag)
    else:
        picked = affected(args.files if args.files is not None else changed(args.before, args.sha))
    lines = ["matrix=" + json.dumps({"include": [entry(m) for m in picked]}),
             "any=" + ("true" if picked else "false")]
    print("\n".join(lines))
    print("builds:", ", ".join(picked) or "none")
    if os.environ.get("GITHUB_OUTPUT"):
        with open(os.environ["GITHUB_OUTPUT"], "a", encoding="utf-8") as out:
            out.write("\n".join(lines) + "\n")


if __name__ == "__main__":
    main()
