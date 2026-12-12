"""Copies the built jars into local-maven/, so another mod on this PC can depend on them before anything is published.

    python scripts/local_maven.py                 every build that has a jar
    python scripts/local_maven.py neoforge-26.3   only the named ones

Coordinates: com.itmecasey:barelycore:<mc>-<loader>-<mod_version> (the same as on the private Maven)
"""
import shutil
import sys
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent

POM = """<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0">
  <modelVersion>4.0.0</modelVersion>
  <groupId>com.itmecasey</groupId>
  <artifactId>barelycore</artifactId>
  <version>{version}</version>
</project>
"""


def publish(layer: str) -> bool:
    props = dict(line.split("=", 1) for line in (ROOT / layer / "gradle.properties").read_text(encoding="utf-8").splitlines()
                 if "=" in line and not line.startswith("#"))
    loader, mc = layer.split("-", 1)
    version = props["mod_version"]
    jar = ROOT / layer / "build" / "libs" / f"barelycore-{loader}-mc{mc}-{version}.jar"
    if not jar.exists():
        print(f"{layer}: no jar, build it first")
        return False
    with zipfile.ZipFile(jar) as contents:
        if any("/dev/" in name for name in contents.namelist()):
            print(f"{layer}: the jar holds the development tools; rebuild without -PdevTools")
            return False
    version = f"{mc}-{loader}-{version}"
    folder = ROOT / "local-maven" / "com" / "itmecasey" / "barelycore" / version
    folder.mkdir(parents=True, exist_ok=True)
    shutil.copy(jar, folder / f"barelycore-{version}.jar")
    (folder / f"barelycore-{version}.pom").write_text(POM.format(version=version), encoding="utf-8")
    print(f"{layer}: com.itmecasey:barelycore:{version}")
    return True


if __name__ == "__main__":
    layers = sys.argv[1:] or sorted(p.name for p in ROOT.glob("*-[0-9]*") if (p / "gradle.properties").exists() and not p.name.startswith("version-"))
    results = [publish(layer) for layer in layers]
    sys.exit(0 if all(results) else 1)
