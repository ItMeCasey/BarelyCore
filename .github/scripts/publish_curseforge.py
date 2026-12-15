#!/usr/bin/env python3
"""Uploads Barely Core's jars to CurseForge, one file per loader and Minecraft version.

  publish_curseforge.py --jars DIR --version 2026.12.1 --changelog-file notes.md [--release-type beta] [--dry-run]

DIR holds barelycore-<loader>-mc<minecraft>-<version>.jar files. The token is read from CURSEFORGE_TOKEN and is never
printed. Only the Python standard library is used.
"""
import argparse
import json
import os
import re
import sys
import urllib.error
import urllib.request
import uuid
from pathlib import Path

PROJECT_ID = 1870508
API = "https://minecraft.curseforge.com/api"
LOADERS = {"fabric": "Fabric", "forge": "Forge", "neoforge": "NeoForge"}
JAVA = {"1.19.2": "Java 17", "1.19.4": "Java 17", "1.20.1": "Java 17", "1.21.1": "Java 21", "26.1.2": "Java 25", "26.2": "Java 25",
        "26.3": "Java 25", "26.4": "Java 25"}


def request(url, data=None, headers=None):
    token = os.environ.get("CURSEFORGE_TOKEN", "")
    if not token:
        sys.exit("CURSEFORGE_TOKEN is not set")
    req = urllib.request.Request(url, data=data, headers={"X-Api-Token": token, **(headers or {})})
    try:
        with urllib.request.urlopen(req, timeout=120) as response:
            return json.loads(response.read().decode("utf-8"))
    except urllib.error.HTTPError as error:
        sys.exit(f"CurseForge answered {error.code} for {url}: {error.read().decode('utf-8', 'replace')[:500]}")


def resolve(versions, name, types=None):
    """The id of a game version. A Minecraft version name can also exist under "Addons" and others; the Minecraft one wins."""
    matches = [v for v in versions if v["name"] == name]
    if types:
        minecraft = [v for v in matches if types.get(v["gameVersionTypeID"], "").startswith("minecraft")]
        matches = minecraft or matches
    if not matches:
        sys.exit(f"CurseForge has no game version named '{name}'")
    return matches[0]["id"]


def multipart(metadata, path):
    boundary = uuid.uuid4().hex
    head = (f"--{boundary}\r\nContent-Disposition: form-data; name=\"metadata\"\r\n"
            f"Content-Type: application/json\r\n\r\n{metadata}\r\n"
            f"--{boundary}\r\nContent-Disposition: form-data; name=\"file\"; filename=\"{path.name}\"\r\n"
            "Content-Type: application/java-archive\r\n\r\n").encode("utf-8")
    body = head + path.read_bytes() + f"\r\n--{boundary}--\r\n".encode("utf-8")
    return body, f"multipart/form-data; boundary={boundary}"


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--jars", type=Path, required=True)
    parser.add_argument("--version", required=True)
    parser.add_argument("--changelog-file", type=Path, required=True)
    parser.add_argument("--release-type", default="beta", choices=["alpha", "beta", "release"])
    parser.add_argument("--dry-run", action="store_true", help="resolve everything and show the plan, upload nothing")
    args = parser.parse_args()

    name = re.compile(rf"barelycore-(fabric|forge|neoforge)-mc([\d.]+)-{re.escape(args.version)}\.jar")
    jars = sorted((m.group(2), m.group(1), path) for path in args.jars.rglob("*.jar") if (m := name.fullmatch(path.name)))
    if not jars:
        sys.exit(f"No jar of version {args.version} in {args.jars}")

    versions = request(f"{API}/game/versions")
    types = {t["id"]: t["slug"] for t in request(f"{API}/game/version-types")}
    changelog = args.changelog_file.read_text(encoding="utf-8")
    for minecraft, loader, path in jars:
        ids = [resolve(versions, minecraft, types)] + [resolve(versions, n) for n in (LOADERS[loader], "Client", "Server", JAVA[minecraft])]
        metadata = {"changelog": changelog, "changelogType": "markdown", "gameVersions": ids,
                    "releaseType": args.release_type,
                    "displayName": f"Barely Core {args.version} ({LOADERS[loader]} {minecraft})"}
        if loader == "fabric":
            metadata["relations"] = {"projects": [{"slug": "fabric-api", "type": "requiredDependency"}]}
        print(f"{metadata['displayName']}: {path.name} ({path.stat().st_size // 1024} KiB) ids {ids}")
        if not args.dry_run:
            body, content_type = multipart(json.dumps(metadata), path)
            result = request(f"{API}/projects/{PROJECT_ID}/upload-file", data=body, headers={"Content-Type": content_type})
            print(f"uploaded {path.name} as file id {result.get('id')}")
    if args.dry_run:
        print(f"dry run: {len(jars)} files, nothing uploaded")


if __name__ == "__main__":
    main()
