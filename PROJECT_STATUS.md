# Project Status
<!-- status-format: 1 -->
Updated: 2027-01-02
Summary: 2026.12.2 is released with the Core 2 API on 22 builds; 2026.12.3 adds 16 glyphs; 2026.12.4 adds the config screen hook; 2026.12.6 adds 3 glyphs; 2026.12.7 adds the ColorWheel widget; 2026.12.8 adds player GUI appearance settings and fixes synced values in the config screen; 2026.12.9 fixes the 1.20.1 login stall; 2026.12.10 fixes the NeoForge 26.x iconFile warning and ships the mod list icon on all remaining builds; 2026.12.11 adds ItemStack fluid probing, custom storage capability views, and the shared tinted bucket model; 2026.12.12 adds upgraded material art/variants/effects, flora and ore worldgen builders, BarelyCoreEntities, and new gameplay/client events across 1.20.1, 1.21.1, and 26.x.
Spend: none

## Design
- [x] Survey of existing GUI code (w:2)
- [x] Design spec approved (w:2)

## Library
- [x] Canvas and base screens (w:4)
- [x] Widgets and side panels (w:5)
- [x] Form controls, storage widgets, movable screens (w:3)
- [x] Themes (w:3)

## Builds
- [x] Forge and NeoForge, five Minecraft versions, load-checked on a server (w:4)
- [x] Fabric, five Minecraft versions, load-checked on a server (w:4)
- [~] Recipe viewer plugins, compiled; not tried in a client with a viewer installed (w:4)
- [~] Screens seen in a client: Forge and NeoForge 1.20.1 and 1.21.1 and NeoForge 26.3; Fabric and the other 26.x builds unseen (w:2)

## Release
- [x] API lists committed for all fifteen builds (w:1)
- [x] Published to the private Maven; a mod compiles against it (NeoForge 26.3) (w:1)
- [x] Branding and CurseForge page text (w:2)
- [x] CurseForge project created, id 1870508 (w:1)
- [x] Public GitHub repository, ItMeCasey/BarelyCore (w:1)
- [x] CI build and release workflows; all fifteen build in CI, release dry run passed (w:2)
- [x] First CurseForge release, 2026.12.1, fifteen files uploaded (w:2)
- [~] CurseForge files approved and page text, logo and gallery on the project page (w:1)

## Core 2
- [x] Loader-neutral API: storage, energy, menus, client registration, events, tabs, materials, glyphs (w:5)
- [x] NeoForge, Fabric and Forge 26.1.2, 26.2, 26.3 and 26.4 (w:5)
- [x] 1.21.1 and 1.20.1 (w:4)
- [x] 1.19.2 and 1.19.4, Fabric and Forge (w:3)
- [x] Block overlays on every build (w:2)
- [x] Server self-test and client screenshot tour pass on all 22 builds; separate server and client check on the 26.1 to 26.3 builds and 26.4 (w:3)
- [x] API lists written; released lists unchanged (w:1)
- [x] Barely Crafting on the API, eight builds, self-test and tour pass (w:2)
- [x] CI matrix for 22 builds, run on GitHub (w:1)
- [ ] Consumer test mod on the 1.x builds (w:2)
- [x] Committed, tagged, on CurseForge (beta) and the private Maven as 2026.12.2 (w:2)
- [x] Released as 2026.12.28: pipes keep to per-item slot limits, mods can add world features on Fabric; GitHub, our Maven, 12 CurseForge files (w:2)

## Config screen
- [x] Config values listed with comment, translation key, range and setter on every loader (w:3)
- [x] CoreConfigScreen from Core's widgets (w:3)
- [x] `/config <mod>` command on all 22 builds, released as 2027.1.1 (w:2)
- [x] Larger config screen with section list, search and whole-section pages: seen and approved by Casey on NeoForge 26.3, released as 2027.1.1 (w:3)
- [x] Config button in the mod list: NeoForge, Forge, Mod Menu on Fabric (w:3)
- [x] Self-test and API lists on all 22 builds; client screenshots on one build per loader and version family (w:3)
- [x] Released as 2026.12.4 (w:1)
- [~] Leggings, boots and battery glyphs, released as 2026.12.6 (w:1)
- [ ] Render bounded INT and DOUBLE entries as sliders in CoreConfigScreen (w:2)

## Themed tooltips & vanilla container chrome (2027-01-02)
- [x] `TooltipStyle` pure-Java helper and unit tests in `common/` (yields automatically to `legendarytooltips`, `obscure_tooltips`, `tooltipoverhaul`, plus light-mode text contrast) (w:2)
- [x] `Canvas.tooltip(lines, image, x, y)` and `Canvas.itemTooltip(stack, x, y)` across all 22 builds (w:3)
- [x] `VanillaRestyle` theme panel tooltips (`tooltip/background` interior + 1px border, `tooltip/frame` cleared) across all `26.x` builds (safely skipped pre-`1.21.2`) (w:3)
- [x] `IconTitleComponent` + `DividerComponent` + recursive `recolorForLight` wired on NeoForge `26.x`, Forge `26.x`, NeoForge/Forge `1.21.1`, and Forge/NeoForge `1.20.1` (+ per-item `RenderTooltipEvent.Color` rarity frame on `1.21.1`/`1.20.1`); Fabric `26.x`/`1.21.1`/`1.20.1` register `ClientTooltipComponentCallback` / `TooltipComponentCallback` (w:4)
- [x] `VanillaContainerChrome` (Theme/Mode button, Close button, draggable title bar) + `ContainerChromeAccessor` across all 22 builds (w:4)
- [x] Live verified on NeoForge 26.3 with OrangePeel (from ItMeCasey Maven) and Legendary Tooltips + Iceberg + Prism (from Modrinth Maven) (w:2)
- [x] All 22 builds pass `modflow lint` with 0 problems; all 22 `docs/api/*-v2.txt` updated (w:3)

## Player appearance and synced configs
- [x] Config screen: synced values editable from the title screen (new worlds) and per world (w:4)
- [x] Barely GUI settings in Video Settings: style, color mode, accent, opacity, noise, gradient (w:4)
- [x] Both on all 22 builds: client checks on every loader and version family (w:4)
- [x] Self-tests and API lists on 2026.12.8 in CI (w:2)
- [ ] Read only synced values seen in a client joined to a separate server (w:1)
- [x] Released as 2026.12.8: GitHub prerelease, our Maven, 22 files uploaded to CurseForge as beta (w:1)
- [x] Wiki pages (Appearance, Config screen) live (w:1)
- [ ] CurseForge files approved (w:1)

## Color wheel
- [x] ColorWheel widget on all 22 builds, with showcase page and tour checks (w:3)
- [x] Released as 2026.12.7: GitHub prerelease, CurseForge beta, our Maven (w:1)

## 1.20.1 login stall fix
- [x] Client fix for the 30 second login hang on Forge and NeoForge 1.20.1 (w:3)
- [x] Forge 1.20.1 joins to a dedicated server, real 47.4.20 client with the reobfuscated jar: 40 of 40 with the fix (20 needed it), 4 of 20 stalled without it (w:2)
- [x] NeoForge 1.20.1 joins, 47.1.106 dev client with the same mixin sources: 25 of 25 with the fix (11 needed it), 6 of 20 stalled without it (w:1)
- [x] Merged and released for Forge and NeoForge 1.20.1 (w:1)
- [x] The same fix on Fabric 1.19.2, 1.19.4 and 1.20.1 and Forge 1.19.2 and 1.19.4: a copy of the connect sequence stalled in 168 of 1116 connects without it and 0 of 3000 with it (w:1)
- [ ] Those five builds joined a dedicated server in a real client (w:1)

## 2026.12.18
- [x] Attack-entity event built on all 22 builds and released: GitHub, droplet Maven, CurseForge Beta (w:2)
- [ ] Attack-entity event tried in game (w:1)

## 2026.12.19
- [x] Item pickup event: released; run in game on Forge and Fabric 26.3 (w:2)

## 2026.12.20
- [x] Block break event can be cancelled on Forge 26.x: released; checked in game on Forge 26.3 through Barely Sorts (w:1)

## 2026.12.21
- [x] Late block break event, permission checks, changed-storage notice and custom storage views on 1.20.1 and 1.21.1: built and self-tested on 18 builds (w:3)
- [x] 2026.12.21 released on CurseForge (w:1)

## 2026.12.22: GUI themes
- [x] Theme files in packs and mods load, with textures for every control, effects, intro and title (w:4)
- [x] Twelve themes made with `scripts/make_themes.py` (w:4)
- [x] All 22 builds compile and pass unit tests (w:2)
- [x] Themes seen in game: 1.19.2, 1.20.1, 1.21.1, 26.3 and 26.4 (w:2)
- [x] API lists updated on all 22 builds (w:1)
- [x] Wiki page on themes (w:1)
- [x] Wiki covers the whole API as of 2026.12.24: guides for every part, a full machine example and a generated API reference (w:3)
- [x] Released as 2026.12.22 on GitHub, Maven and CurseForge (all 22 files marked Release) (w:1)

## Restyle Vanilla
- [x] Vanilla containers, creative tabs, buttons, sliders and labels follow the theme (w:4)
- [x] Seen in game: 1.19.2, 1.20.1, 1.21.1, 26.3 and 26.4 (dev client) (w:2)
- [ ] Seen in a normal game with the built jar on Forge and Fabric 1.x, where method names are obfuscated (w:1)

## 2026.12.24: held buckets on the older Forge and NeoForge builds

- [x] Draining or filling a held bucket swaps the item in the hand, with a self test on every build (w:1)
- [x] Released on GitHub, Maven and CurseForge (w:1)

## 2026.12.23: what Barely Questing needs

- [x] 35 glyphs, and packs can replace one of them (w:2)
- [x] List settings, picked up, crafted, advancement, client join and resource reload hooks on every build (w:2)
- [x] Released on GitHub, Maven and CurseForge (w:1)

## Windows for Barely Storage (2026.12.25)
- [x] PopupWindow: a window over a screen with its own widgets, title, close, color mode and dragging (w:3)
- [x] Upgrade strip level with its window and 2 px from it, with tooltips of what fits; the older strip unchanged for released mods (w:2)
- [x] Settings window with only the six sides (w:1)
- [x] 1.x title bar like 26.x: color mode beside close, settings at the left end (w:1)
- [x] BlockOverlays.Model on 26.x: item models that need no item, lit by the world or at full brightness (w:2)
- [x] Anvil glyph (w:1)
- [x] All 18 builds from 1.20.1 up compile, pass unit tests and lose no public API; seen in game on NeoForge 26.3 and Forge 1.20.1 (w:2)
- [x] API lists of the 1.19.2 and 1.19.4 builds; the API check accepts a gained interface and still fails on a real break (w:1)
- [ ] Wiki: PopupWindow, the new strip, sides only and overlay models (w:1)
- [x] Released as 2026.12.25 on GitHub (Latest), Maven and CurseForge (18 files marked Release) (w:1)

## Pipes shared by Barely Pipes and Barely Storage (2026.12.26)
- [x] PipeLayout on every build from 1.20.1 up, with unit tests; straight pipes without a node (w:3)
- [x] LookBlockEntity: blocks drawn from what their block entity picks, on NeoForge, Forge and Fabric 26.x (w:4)
- [x] Side parts and networks through pipes of other mods on 26.x, used by both mods (w:4)
- [x] All 18 builds from 1.20.1 up compile and pass unit tests, and no public API is lost (w:2)
- [x] Seen in game through Barely Storage on NeoForge, Forge and Fabric 1.20.1, 1.21.1, 26.1.2, 26.2, 26.3 and 26.4 (w:2)
- [x] Looks, side parts and pipe networks on NeoForge, Forge and Fabric 1.21.1 and 1.20.1, with server self tests (w:4)
- [x] Barely Storage builds for 1.21.1 and 1.20.1 on them (w:2)
- [ ] Wiki: looks, side parts and networks through pipes (w:1)
- [x] Released as 2026.12.26 on GitHub (Latest), Maven and CurseForge (w:1)

## Loot additions and entity data (26.x)
- [x] Loot additions, entity data and four entity listeners on NeoForge, Forge and Fabric 26.x, with server self test (w:3)
- [ ] Seen on a real client: entity data reaching players on Forge (w:1)
- [ ] The same on 1.21.1 and 1.20.1, when a mod needs it (w:3)
- [x] Released as 2026.12.29 on GitHub (Latest), Maven and CurseForge (w:1)

## Sided storage fixes (Fabric and Forge)
- [x] Fabric: two block entity types on one block; Forge: container block entities honor exposeItems sides; self test on 10 builds (w:2)
- [x] Released as 2026.12.30 on GitHub, Maven and CurseForge (w:1)
- [x] Fabric 1.21.1: container block entities keep their per-item limit; self test on 1.21.1 (w:1)
- [ ] Released as 2026.12.31 (Fabric 1.21.1) on GitHub, Maven and CurseForge (w:1)

## 2026.12.32: log and deprecation cleanup (on hold for the next grouped release)
- [x] No mixin configuration error at startup; deprecated calls replaced or noted; all 22 builds compile (w:3)
- [x] `BarelyCoreFlora.compostable` works on NeoForge and on 26.3 and 26.4; self test with a real composter on the 1.21.1 and 26.x builds (w:1)
- [x] Fabric 26.x: container block entities keep their per-item limit, a bug on 26.1.2; self test on the Fabric 26.x builds (w:1)
- [x] Self test on all 22 builds with a clean server log (w:2)
- [ ] Client start with a clean log on all 22 builds (w:2)
- [x] Released as 2026.12.32 on GitHub, Maven and CurseForge (w:1)
- [x] Released as 2026.12.33 (Fabric 1.21.1 and 26.x: long settings files reach joining players) on GitHub, Maven and CurseForge (w:1)
- [x] Released as 2026.12.34 (every build: expanded `MouseKey`/`MouseKeys` with runtime lookup and screen-open held-button checks) on GitHub, Maven and CurseForge (w:1)
- [x] Released as 2026.12.35 (every build: `KeyCodes`, `ResourceIds` helpers, `API_POLICY.md`, `CORE_LINTER.md`, `1.19.2` deprecations cleared) on GitHub, Maven and CurseForge (w:1)
- [x] Released as 2026.12.36 (every build: `BarelyCoreFlora.fuel` on 26.3+, `BarelyCoreViewers` wired into JEI/BEI, `-parameters` + `sourcesJar`, `build_javadoc.py`, `TEMPLATE.md`, wiki & CurseForge description updated) on GitHub, Maven and CurseForge (w:1)

## 26.4 screen factories
- [x] Menus can share one screen factory on NeoForge, Forge and Fabric 26.4; fixture registers two, client run on each (w:1)
- [x] Released as 2026.12.27 (26.4 builds) on GitHub, Maven and CurseForge (w:1)
