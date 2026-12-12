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
    implementation "com.itmecasey:barelycore:26.3-neoforge-2026.12.1"
}
```

The version is `<mc>-<loader>-<mod version>`.

| Build | Line |
|---|---|
| Fabric 1.20.1 and 1.21.1 | `modImplementation "com.itmecasey:barelycore:<mc>-fabric-<version>"` |
| NeoForge 1.21.1 and 26.x, Forge 1.21.1 and 26.x, Fabric 26.x | `implementation "com.itmecasey:barelycore:<mc>-<loader>-<version>"` |
| Forge 1.20.1 and NeoForge 1.20.1 (built with ForgeGradle) | `implementation fg.deobf("com.itmecasey:barelycore:1.20.1-<loader>-<version>")` |

To try a change before publishing it, build here without `-PdevTools`, run `python scripts/local_maven.py`, and add
`maven { url = file('../../BarelyCore/local-maven') }` to the mod.

And in its `mods.toml` or `neoforge.mods.toml` (NeoForge 1.21.1 and 26.x write `type = "required"`, the others
`mandatory = true`):

```toml
[[dependencies.yourmod]]
modId = "barelycore"
type = "required"
versionRange = "[2026.12.1,)"
ordering = "AFTER"
side = "BOTH"
```

The mod's CI needs the `IMC_MAVEN_USER` and `IMC_MAVEN_PASSWORD` secrets. Players need Barely Core on CurseForge, which it is
not yet.

On Fabric, add instead to `fabric.mod.json`: `"depends": { "barelycore": ">=2026.12.1" }`.

## 2. Write a screen

Extend `CoreContainerScreen<YourMenu>` (or `CoreScreen` for a screen without an inventory). It draws the panel and the
frames of the menu's slots. The same source compiles on all fifteen builds.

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
