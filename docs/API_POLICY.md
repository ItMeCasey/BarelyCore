# BarelyCore API Stability & Compatibility Policy

## 1. Public vs Internal Packages
- **Public contract:** Everything under `com.itmecasey.barelycore.api.*` is supported for downstream mods.
- **Internal implementation:** Everything under `com.itmecasey.barelycore.internal.*` and `com.itmecasey.barelycore.mixin.*` may change or be removed without notice. Do not depend on it.

## 2. Additive-Only Evolution
- Released API signatures are tracked in `docs/api/<loader>-<mc>.txt`.
- Unreleased additions are tracked in `docs/api/<loader>-<mc>-v2.txt`.
- CI runs `python scripts/api_check.py <layer>` on every build to guarantee:
  - No public/protected class, field, or method in a released API list is removed or broken.
  - Every mixin listed in a jar's `.mixins.json` is actually present in that jar.

## 3. Deprecation Window
- When a public API needs replacement, it is marked `@Deprecated` with a Javadoc link to the replacement first.
- Deprecated APIs stay intact across minor `YYYY.M.n` releases until the next major Minecraft version cycle (or explicit migration release).

## 4. Versioning
- BarelyCore uses calendar-increment versions: `YYYY.M.<increment>` (e.g. `2026.12.34`).
- Maven coordinates follow `com.itmecasey:barelycore:<mc>-<loader>-<version>` from `https://itmecasey.com/maven` (public read-only, no credentials required).

## 5. Supported Matrix (22 Builds)
| Minecraft | Loaders |
|---|---|
| `26.4` | NeoForge, Forge, Fabric |
| `26.3` | NeoForge, Forge, Fabric |
| `26.2` | NeoForge, Forge, Fabric |
| `26.1.2` | NeoForge, Forge, Fabric |
| `1.21.1` | NeoForge, Forge, Fabric |
| `1.20.1` | NeoForge, Forge, Fabric |
| `1.19.4` | Forge, Fabric |
| `1.19.2` | Forge, Fabric |

## 6. Release Maturity
- New versions publish as CurseForge **Beta** and GitHub prereleases first.
- After full CI, clean client/server/join gate checks, and real-world use in downstream mods with zero regressions, versions may be promoted to **Release**.
