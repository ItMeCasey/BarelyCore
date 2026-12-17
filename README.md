# Barely Core

[![Discord](https://img.shields.io/badge/Discord-Join-5865F2?logo=discord&logoColor=white)](https://discord.gg/EnAZDF2xdd)

Shared GUI library for Barely mods: drawing that is the same on every Minecraft version, widgets, side panels and themes.
It adds no blocks, items or recipes. Design: [docs/DESIGN.md](docs/DESIGN.md). Using it in a mod: [docs/USING.md](docs/USING.md).

Each `<loader>-<mc>` folder is its own Gradle build.

| Folder | Holds |
|---|---|
| `common/` | plain Java: layouts, themes, pixel math, unit tests |
| `gui/` | Minecraft code that is identical on every version |
| `version-*/` | the version's `Canvas`, widget base classes and base screens |
| `<loader>-<mc>/` | entry point, metadata, build |

`python scripts/api_check.py <layer>` checks the public API only grew. `python scripts/client_tour.py <layer>` screenshots
the development showcase screen.
