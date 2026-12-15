# Using Barely Core in a mod

## 1. Depend on it

It is on the private Maven (`Mod-Playbook\maven`). In the mod's `<loader>-<mc>/build.gradle`:

```gradle
repositories {
    def imcUser = System.getenv('IMC_MAVEN_USER') ?: project.findProperty('imcMavenUser')
    def imcPass = System.getenv('IMC_MAVEN_PASSWORD') ?: project.findProperty('imcMavenPassword')
    if (imcUser && imcPass) {
        maven {
            url = 'https://itmecasey.com/maven'
            credentials { username = imcUser; password = imcPass }
            content { includeGroup 'com.itmecasey' }
        }
    }
}
dependencies {
    implementation "com.itmecasey:barelycore:26.3-neoforge-2026.12.3"
}
```

The version is `<mc>-<loader>-<mod version>`.

| Build | Line |
|---|---|
| Fabric 1.19.2 to 1.21.1 | `modImplementation "com.itmecasey:barelycore:<mc>-fabric-<version>"` |
| NeoForge 1.21.1 and 26.x, Forge 1.21.1 and 26.x, Fabric 26.x | `implementation "com.itmecasey:barelycore:<mc>-<loader>-<version>"` |
| Forge 1.19.x and 1.20.1, NeoForge 1.20.1 (built with ForgeGradle) | `implementation fg.deobf("com.itmecasey:barelycore:1.20.1-<loader>-<version>")` |

To try a change before publishing it, build here without `-PdevTools`, run `python scripts/local_maven.py`, and add
`maven { url = file('../../BarelyCore/local-maven') }` to the mod.

And in its `mods.toml` or `neoforge.mods.toml` (NeoForge 1.21.1 and 26.x write `type = "required"`, the others
`mandatory = true`):

```toml
[[dependencies.yourmod]]
modId = "barelycore"
type = "required"
versionRange = "[2026.12.3,)"
ordering = "AFTER"
side = "BOTH"
```

The mod's CI needs the `IMC_MAVEN_USER` and `IMC_MAVEN_PASSWORD` secrets. Players need Barely Core from CurseForge.

On Fabric, add instead to `fabric.mod.json`: `"depends": { "barelycore": ">=2026.12.3" }`.

## Which Core class for what (use these, do not rewrite them against the loader)

| You need | Use (package `com.itmecasey.barelycore.api...`) |
|---|---|
| Packets, client and server | `network.BarelyCorePayloads` |
| Item, fluid and energy storage, moving between them | `storage.BarelyCoreStorages`, `BarelyCoreTank`, `BarelyCoreBattery`, `BarelyCoreHeld`; `compat.BarelyCoreItemStorage`, `BarelyCoreFluidStorage`, `BarelyCoreEnergyStorage`, `BarelyCoreTransfers`, `BarelyCoreFluidStack` |
| Register blocks, items, block entities, anything | `registration.BarelyCoreRegistrations`, `registration.ResourceIds` |
| Creative tab | `registration.BarelyCoreTabs` |
| A fluid and how it looks | `fluid.BarelyCoreFluids`, `fluid.BarelyCoreFluid` |
| Config values | `config.BarelyCoreConfigs` |
| Menu with extra data, opening it | `menu.BarelyCoreMenu`, `inventory.MenuTransfers`, `PlayerInventorySlots`, `SlotRange` |
| A screen | `client.screen.CoreContainerScreen`, `CoreScreen` |
| Buttons, text fields, sliders, dropdowns, lists, gauges, tabs | the classes in `client.widget` and `client` (`CoreButton`, `TextField`, `SearchBox`, ...) |
| Register a screen, a key mapping, a client tick | `client.BarelyCoreClient` |
| Server events (commands, player join, server start and stop, tick) | `event.BarelyCoreEvents` |
| Overlays on blocks | `client.overlay.BlockOverlays` |
| Material items and their textures | `material.MaterialItems`, `MaterialAssets`, `MaterialSprites` |
| Theme, icons | `theme.Theme`, `gui.Glyph` (see `docs/GLYPHS.md`) |
| Which other mods are loaded | `compat.BarelyCoreMods` |

The exact methods per build are in `docs/api/<loader>-<mc>-v2.txt`. If something is missing, add it to Core (all builds, API lists
updated), release Core, and raise the mod's required Core version. Do not write a private copy in the mod. A mod's CI runs
`scripts/check_core_usage.py` (source: `Mod-Playbook\\core-usage`) to catch the rewrites.

## 2. Write a screen

Extend `CoreContainerScreen<YourMenu>` (or `CoreScreen` for a screen without an inventory). It draws the panel and the
frames of the menu's slots. The same source compiles on all 22 builds.

```java
public class CrusherScreen extends CoreContainerScreen<CrusherMenu> {
    private ProgressArrow arrow;

    public CrusherScreen(CrusherMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 176, 166);
    }

    @Override
    protected void initWidgets() {
        // 0 is the theme's accent color.
        arrow = addRenderableWidget(new ProgressArrow(panelLeft() + 79, panelTop() + 35, 24, 16, 0));
    }

    @Override
    protected void updateWidgets() {
        arrow.update(menu.progress(), menu.total());
    }
}
```

The showcase screen (`gui/src/dev/java/com/itmecasey/barelycore/dev/Showcase*.java`) uses every widget; copy from it.

## Widgets

| Class | What it is |
|---|---|
| `GlyphButton`, `ToggleGlyphButton`, `TextButton` | flat 12 px buttons |
| `ThemeButton`, `RedstoneButton` | color mode; redstone control |
| `CheckBox`, `RadioButton`, `SlideSwitch` | square form controls with a label |
| `ValueSlider`, `NumberStepper`, `Dropdown`, `ColorPicker`, `TextField`, `SearchBox` | input |
| `ProgressArrow`, `ProgressBar`, `Gauge` | progress, energy and fluid |
| `GhostSlot`, `GhostFluidSlot`, `ItemGrid` | filters and storage |
| `ScrollList`, `ScrollArea`, `ScrollBar` | scrolling |
| `SidePanel`, `SideConfig`, `TabBar`, `UpgradeStrip` | things beside the panel |
| `ConfirmBox`, `Popup`, `SectionHeader`, `Divider` | layout and questions |

All are in `com.itmecasey.barelycore.api.client.widget`. Recipe viewers keep clear of anything outside the panel, and can drag
into ghost slots that set `onDrop`.
