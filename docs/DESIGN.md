# Barely Core: design

Status: approved by Casey on 2026-12-12.

## 1. What it is

A required library mod that holds the GUI code Casey's mods share: drawing, widgets, side panels, theming and recipe-viewer
screen integration. It adds no blocks, items, recipes or menus of its own.

| | |
|---|---|
| Name / mod id / folder | Barely Core / `barelycore` / `BarelyCore` |
| Package | `com.itmecasey.barelycore` |
| Builds | Fabric, Forge and NeoForge on 1.20.1, 1.21.1, 26.1.2, 26.2, 26.3 (fifteen) |
| Side | Both (loads on dedicated servers; GUI classes are client only) |
| License | MIT |
| Distribution | Separate CurseForge project, required dependency. No jar-in-jar. |
| Version | `YYYY.M.increment` |

Not covered: 1.19.x (TechLights and BarelySorts keep their own GUI code there). Fabric was added on 2026-12-12 at Casey's
request; Fabric files need Fabric API.

## 2. Layout

```
common/            plain Java: layouts, theme data, gauge and arrow math, unit tests
gui/               Minecraft code identical on every version (widgets, REI and EMI plugins)
version-26/        adapter shared by the 26.x versions (Canvas, widget bases, screens)
version-1/         adapter shared by 1.20.1 and 1.21.1
platform-1.20/     looks, side parts and pipe networks, shared by 1.20.1 and 1.21.1
version-<mc>/      only what one version needs
<loader>-<mc>/     entry point, metadata, Gradle build
scripts/           glyph atlas, API check, local Maven, client tour
```

## 3. Public API

Everything under `com.itmecasey.barelycore.api` is public. Everything else is `internal` and may change at any time.

### 3.1 Canvas and base screen

Minecraft renamed most of the drawing and input API in 26.x. Consumers should not have to care.

- `Canvas`: a wrapper around `GuiGraphics` / `GuiGraphicsExtractor` with one set of names on every version:
  `fill`, `outline`, `text`, `item`, `fakeItem`, `texture` (tinted), `fluid`, `scissor`, `tooltip`, `theme()`, `raw()`.
- `CoreContainerScreen<M>`: base container screen. Consumers override `drawBackground(Canvas, ...)`,
  `drawLabels(Canvas, ...)`, `initWidgets()` and `onClick(x, y, button)` instead of the version-specific methods.
  It draws `HoverInfo` tooltips, handles side panels (including the click-outside rule, so a click on a panel does not drop
  the carried stack) and registers the areas recipe viewers must avoid.

Widgets are still real vanilla `AbstractWidget` subclasses (focus and narration work), and each can be added to any
screen, so the base screen is optional.

### 3.2 Widgets

The list is in [USING.md](USING.md). No hint text. Tooltips are a name, or a name and a value. A mod's own glyph is any
`Glyph` with its own namespace.

Look: square corners; no outline around a screen, only a 2 px accent bar on top; buttons are flat, 12 px, with a 1 px
border (accent when selected). Side configuration buttons show their state in the border (import blue, export orange,
both split, blocked red, unset gray) around the neighboring block.

### 3.3 Recipe viewers

One integration in the core covers every dependent mod. A screen implementing `SidePanelHost` (both base screens do)
reports its extra areas and ghost drag targets; the core's JEI, REI and EMI plugins register them, all optional. BEI runs
JEI plugins, so the JEI one covers it.

| Build | JEI | REI | EMI |
|---|---|---|---|
| 1.20.1 (both loaders), NeoForge 1.21.1 | yes | yes | yes |
| NeoForge 26.x | yes | yes | no build |
| Forge 1.21.1, Forge 26.x | yes | no build | no build |
| Fabric 1.20.1, 1.21.1 | yes | yes | yes |
| Fabric 26.x | yes | yes | no build |

BEI has no Fabric build.

## 4. Theming

- `Theme`: a set of named colors (panel, edges, slot, text, muted text, accent, gauge backgrounds).
- Built in: `light` (today's vanilla gray, the default), `dark`, `medium`.
- One player setting for all mods, saved in `config/barelycore-gui.txt`. A `ThemeButton` widget lets a mod's screen change
  it; its tooltip is the theme name.
- Resource packs override colors with `assets/barelycore/themes/<name>.json` and glyphs with the PNGs.
- Panels stay fill-drawn (no background textures), so any size works.

## 5. Compatibility rules

Version numbers carry no meaning about compatibility, so the rule is simple: **the API only grows.**

1. Never remove, rename or change the signature of a public `api` member. Deprecate it and keep it working.
2. New methods on interfaces that consumers implement need a `default` body.
3. Same class and method names on all ten builds. Only Minecraft types in signatures differ.
4. Each build commits its API signature list (`docs/api/<loader>-<mc>.txt`). `scripts/api_check.py` (run in CI) fails if a line disappears.
5. A consumer declares `[<version it was built against>,)` in its `mods.toml`.
6. If a break ever cannot be avoided, it needs Casey's OK, and every dependent mod is updated and released with it.
7. Only builds whose code changed get a new version (and a CurseForge upload).

## 6. How mods depend on it

**Dev builds** (private Maven, `Mod-Playbook\maven`): `com.itmecasey:barelycore:<mc>-<loader>-<version>`, the whole mod
jar, published with `publish_api.py --artifact barelycore`. See [USING.md](USING.md).

**Players** (CurseForge): each dependent file is uploaded with a `requiredDependency` relation to `barelycore`
(`publish_curseforge.py` change in that mod), and its `mods.toml` lists `barelycore` as required on both sides. Barely
Core must be approved on CurseForge before any dependent release goes out.

## 7. Scripting and in-world info

No ModJS, KubeJS or SMWTI/Jade integration: the mod has no content, events or blocks for them to reach.

## 8. Testing

- Unit tests in `common/`: layouts, theme parsing, gauge and arrow math.
- Headless self test per build: the mod loads on a dedicated server, no client class is touched, the API list is complete;
  ends with `SELFTEST DONE failures=0`.
- Client check: a dev-only showcase screen with every widget in every theme, framed by an in-game tour through
  `launch-isolated.ps1`. Never in release jars.

## 9. Milestones

1. NeoForge and Forge 26.3: scaffold, Canvas, base screen, widgets, themes, showcase, tests.
2. The other eight builds, CI.
3. Recipe-viewer exclusion areas and ghost targets.
4. Publish to the private Maven (ask first), then GitHub and CurseForge (ask first).

## 10. Retrofit order (not part of this work)

1. **BarelyPipes**: smallest change, same ten builds, and fixes the `neoforge-26.3` glyph centering drift.
2. **AeroFlux**: brings `SideConfigPanel`, `UpgradeSlots`, `RedstoneButton`.
3. **BarelyStorage**: brings scrolling and search widgets; its dark and light switch maps onto the shared theme.
4. **BarelyTinkered**: brings tabs and side drawers; `GuiTheme` maps onto `Theme`. No 1.20.1 build.
5. Others (BarelyCrafting, BarelyPowered, BarelyQuesting) when their screens are next worked on.

New mods with screens use Barely Core from the start.

## Glyph rules

- Import is always the down arrow into the line, in blue. Export is always the up arrow out of the line, in orange.
  `Glyph.fixedColor()` enforces both colors.

## Button placement

Every window, on every version:

- The close button is in the top right corner of the title bar and the color mode button is directly left of it.
- A window with a settings menu has the hamburger button at the left end of the title bar, and the title after it. Side configuration is part of that menu and has no button of its own.
- Buttons a mod adds sit in a column left of the window, 2 px from it, starting level with its top, with 2 px between them.
- It is dragged by its title bar and opens where it was left. This includes a window over another one (`PopupWindow`).
- An upgrade strip or other side window starts level with the top of its window and stands 2 px from it. Hovering an upgrade slot lists what fits in it, the item in the slot first.

## Moving screens

- The player drags a screen by the top 16 px of its panel, and double clicks there to put it back.
- The offset from the middle is remembered per screen class in `config/barelycore-gui-positions.txt`.
- A screen is kept on screen. Widgets move with `setX` and `setY`; one that keeps its own coordinates overrides them.
- Slots, side windows and extra areas are computed from the panel's position, so recipe viewer exclusion areas follow.
