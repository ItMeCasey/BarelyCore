# Using Barely Core in a mod

## 1. Depend on it

It is on our Maven (`https://itmecasey.com/maven`, public read-only for `com.itmecasey` — no credentials needed). In the mod's `<loader>-<mc>/build.gradle`:

```gradle
repositories {
    maven {
        name = 'ItMeCasey Maven'
        url = 'https://itmecasey.com/maven'
        content { includeGroup 'com.itmecasey' }
    }
}
dependencies {
    implementation "com.itmecasey:barelycore:26.3-neoforge-2026.12.15"
}
```

The version is `<mc>-<loader>-<mod version>`.

| Build | Line |
|---|---|
| Fabric 1.19.2 to 1.21.1 | `modImplementation "com.itmecasey:barelycore:<mc>-fabric-<version>"` |
| NeoForge 1.21.1 and 26.x, Forge 1.21.1 and 26.x, Fabric 26.x | `implementation "com.itmecasey:barelycore:<mc>-<loader>-<version>"` |
| Forge 1.19.x and 1.20.1, NeoForge 1.20.1 (built with ForgeGradle) | `implementation fg.deobf("com.itmecasey:barelycore:1.20.1-<loader>-<version>")` |

If a mod needs a new Core API, implement and test it in Barely Core, bump Core's version, release it to the private Maven first, and then depend on the new version. Never use a `local-maven` folder or reuse an already-published version number.

And in its `mods.toml` or `neoforge.mods.toml` (NeoForge 1.21.1 and 26.x write `type = "required"`, the others
`mandatory = true`):

```toml
[[dependencies.yourmod]]
modId = "barelycore"
type = "required"
versionRange = "[2026.12.15,)"
ordering = "AFTER"
side = "BOTH"
```

No Maven credentials are required to resolve `com.itmecasey:barelycore` (the `IMC_MAVEN_USER` / `IMC_MAVEN_PASSWORD` secrets are only needed if the build also pulls mirrored third-party jars such as `curse.maven`). Players need Barely Core from CurseForge.

On Fabric, add instead to `fabric.mod.json`: `"depends": { "barelycore": ">=2026.12.15" }`.

## Which Core class for what (use these, do not rewrite them against the loader)

| You need | Use (package `com.itmecasey.barelycore.api...`) |
|---|---|
| Packets, client and server | `network.BarelyCorePayloads` |
| Item, fluid and energy storage, moving between them | `storage.BarelyCoreStorages` (`exposeItems`, `exposeFluids`, `exposeEnergy`, `exposeFluidStorage`, `exposeEnergyStorage`; `changed` when a side starts or stops offering something), `BarelyCoreTank`, `BarelyCoreBattery`, `BarelyCoreEnergyCapabilities`, `BarelyCoreHeld`; `compat.BarelyCoreItemStorage`, `BarelyCoreFluidStorage`, `BarelyCoreEnergyStorage`, `BarelyCoreTransfers` (`fluids(ItemStack)` for non-mutating stack inspection/simulation), `BarelyCoreFluidStack` |
| Register blocks, items, block entities, anything | `registration.BarelyCoreRegistrations`, `registration.ResourceIds` |
| Creative tab | `registration.BarelyCoreTabs` |
| A fluid and how it looks | `fluid.BarelyCoreFluids`, `fluid.BarelyCoreFluid` (Forge and NeoForge 26.x supply a shared tinted bucket model automatically unless the mod defines `items/<name>_bucket.json`) |
| Config values (true or false, numbers, text, choices, lists of text) | `config.BarelyCoreConfigs` |
| The screen where players edit them (the Config button in the mod list) | `client.BarelyCoreClient.configScreen`, `client.screen.CoreConfigScreen` |
| Menu with extra data, opening it | `menu.BarelyCoreMenu`, `inventory.MenuTransfers`, `PlayerInventorySlots`, `SlotRange` |
| A screen | `client.screen.CoreContainerScreen`, `CoreScreen` |
| Buttons, text fields, sliders, dropdowns, lists, gauges, tabs | the classes in `client.widget` and `client` (`CoreButton`, `TextField`, `SearchBox`, ...) |
| Register a screen, a key mapping, a client tick, entity renderer, model layer, block tint, HUD layer, client join and leave, resource reload, item tooltip | `client.BarelyCoreClient` (`screen`, `keyMapping`, `clientTick`, `entityRenderer`, `modelLayer`, `blockTint` on `26.x` / `blockColor` on `1.20.1`–`1.21.1`, `hudLayer`, `clientJoin`, `clientLeave`, `resourceReload`, `itemTooltip`) |
| Register entities (attributes, spawn placements, spawn eggs) | `entity.BarelyCoreEntities` (`attributes`, `spawnPlacement`, `spawnEgg`); 26.x: data on an entity (`data`) and `onJoin`, `onInteract`, `onBred`, `onDrops` |
| Add a loot table to another mod's or vanilla's table (26.x) | `loot.BarelyCoreLoot.addTable` |
| Server and gameplay events (commands, server start/stop/tick, player join/leave/respawn/dimension change, datapack sync, reload listener, fall damage, right-click block/item, block break, block break after other mods (`blockBreakLate`), item picked up, crafted or smelted, advancement earned, living death) | `event.BarelyCoreEvents` |
| Asking whether a player may break, place or use a block (claim and protection mods) | `event.BarelyCorePermissions` |
| A block drawn from what its block entity holds (1.20.1 and newer) | `look.LookBlockEntity`, `look.BlockLook`, `client.BarelyCoreClient.blockLook` |
| Pipes, parts on their sides, networks through them (parts and networks: 1.20.1 and newer) | `pipe.PipeLayout`, `PipeSkin`, `SidePart`, `SideParts`, `SidePartHost`, `NetworkPipe`, `PipeNetworks` |
| Overlays on blocks | `client.overlay.BlockOverlays` |
| Material items, variants, animated effects, textures, tags, and ore worldgen | `material.MaterialItems`, `MaterialItem` (`withVariant`), `MaterialEffect`, `MaterialSprites` (`variantCount`, `png`, `pngTop`), `MaterialAssets`, `MaterialData`, `OreWorldgen` |
| Custom trees, crops, plants, flowers (assets, data, worldgen, runtime blocks & spawning) | `flora.TreeBuilder`, `CropBuilder`, `PlantBuilder`, `FlowerBuilder`, `TextureSource`, `FloraAssets`, `FloraData`, `FloraWorldgen`, `BarelyCoreFlora` (`register`, `strippable`, `compostable`, `flammable`, `fuel` on `26.3+`, `registerOreSpawn`, `addBiomeFeature`), `FloraBlocks` |
| Loader-neutral recipe viewer info page registry (displayed automatically in JEI and BEI) | `viewer.BarelyCoreViewers`, `viewer.ViewerInfo` |
| An item drawn as another item, and whether a key is held while a screen is open | `client.ItemDrawing` |
| Version-safe mouse buttons (26.3+ renumbered L/M/R to 1/2/3, and `isLeftPressed()` stays false while a screen is open) | `client.MouseKeys`, `client.MouseKey` (`of`, `isLeft`, `isRight`, `isMiddle`, `leftButton`, `rightButton`, `middleButton`, `isLeftDown`, `isRightDown`, `toLegacy`, `fromLegacy`) |
| Version-safe keyboard keys & GLFW/SDL translation (26.3+ switched to SDL scancodes) | `client.KeyCodes` (`isSdl`, `codeOf`, `isKey`, `isEscape`, `isEnter`, `isBackspace`, `isDelete`, `isTab`, `isSpace`, `isLeft`/`Right`/`Up`/`Down`, `isHome`/`End`/`PageUp`/`PageDown`, `isDown(name)`, `toLegacyGlfw`, `fromLegacyGlfw`) |
| Resource id parsing and transform helpers | `registration.ResourceIds` (`resource`, `parse`, `namespaceOf`, `pathOf`, `withPath`, `withPrefix`) |
| Theme, icons | `theme.Theme`, `gui.Glyph` (see `docs/GLYPHS.md`) |
| Which other mods are loaded and the game directory | `compat.BarelyCoreMods` (`isLoaded`, `gameDir`) |

The exact methods per build are in `docs/api/<loader>-<mc>-v2.txt`. Core is only for functionality shared across loaders and versions, not a dumping ground. What pertains to just one mod goes in
that mod. Only what several mods share is added to Core (all builds, API lists updated, Core release, then raise the mod's required
Core version). A mod's CI runs
`scripts/check_core_usage.py` (source: `Mod-Playbook\core-usage`) to catch the rewrites.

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

## How it looks

Players pick the style (Barely or Vanilla), color mode, accent, panel opacity, noise and gradient under Video Settings,
Barely GUI. A mod gets all of it by drawing through Core: take colors from `canvas.color(...)`, draw panels with
`Panels.panel`, slots with `Panels.slot` and buttons with `Panels.button`. A screen that fills its own background with
`Color.PANEL` will not follow the style, opacity, noise or gradient.

## Widgets

| Class | What it is |
|---|---|
| `GlyphButton`, `ToggleGlyphButton`, `TextButton` | flat 12 px buttons |
| `ThemeButton`, `RedstoneButton` | color mode; redstone control |
| `CheckBox`, `RadioButton`, `SlideSwitch` | square form controls with a label |
| `ValueSlider`, `NumberStepper`, `Dropdown`, `ColorPicker`, `TextField`, `SearchBox` | input |
| `ColorWheel` | any color as `0xRRGGBB`: hue and saturation wheel, brightness slider, hex field; `onPick` fires on release or a typed code, not while dragging, so it can send a packet |
| `ProgressArrow`, `ProgressBar`, `Gauge` | progress, energy and fluid |
| `GhostSlot`, `GhostFluidSlot`, `ItemGrid` | filters and storage |
| `ScrollList`, `ScrollArea`, `ScrollBar` | scrolling |
| `SidePanel`, `SideConfig`, `TabBar`, `UpgradeStrip` | things beside the panel |
| `ConfirmBox`, `Popup`, `SectionHeader`, `Divider` | layout and questions |
| `PopupWindow` | a window over the screen with widgets of its own; title, close, color mode and dragging are built in |

All are in `com.itmecasey.barelycore.api.client.widget`. Recipe viewers keep clear of anything outside the panel, and can drag
into ghost slots that set `onDrop`.

An upgrade strip: give the strip and the menu's slot the same list of what fits.

```java
// menu
public static final UpgradeStripLayout STRIP = UpgradeStripLayout.beside(176, 4);
// screen, with rightExtra() returning STRIP.right() - 176
addRenderableWidget(new UpgradeStrip(panelLeft(), panelTop(), STRIP, i -> menu.upgrade(i), i -> CrusherMenu.FITS));
```

`new UpgradeStripLayout(176, 4)` still gives the older place, 1 px away and 6 px down, for mods that were built with it.

A settings window with only the six sides: return `new SideConfig(sides)` from `settings()`, where `sides` is a
`SideConfig.Sides`. With a `SideConfig.Model` it has the resource tabs, buttons and auto switches too.

## Models in the world

On 26.x a block overlay can draw an item model that belongs to no item, for a part of a block that moves:

```java
// assets/mymod/items/orb.json is an ordinary item model definition
new BlockOverlays.Model(id("orb"), 1.0, new Vec3(0, 0.05 * Math.sin(time), 0), false)
```

The last value is `true` to draw it at full brightness. At most 128 overlay elements are drawn at once, nearest first.

## Blocks that change their look, and pipes (1.20.1 and newer)

A block entity can say what its block looks like: extend `look.LookBlockEntity`, return a `BlockLook` made of textured boxes
and block models from `look()`, and call `lookChanged()` when it changes. On the client, name what it may use:

```java
BarelyCoreClient.blockLook(MyContent.VAT, id("block/vat"), List.of(id("block/vat_level_1")), List.of(id("block/vat_lid")));
```

The block still needs a block state file; its model only supplies the break particles. Override `saveForClients` to keep what
players should not see out of what clients get.

**Pipes.** `pipe.PipeLayout` works out the boxes of a pipe or a bundle and what a click hits; `PipeSkin` gives them textures.
Do not write another layout. Pipes of all our mods look the same because they share this one.

**Side parts.** A bus or terminal on a pipe is a `SidePart`: register its kind with `SidePartType.register`, place it with a
`SidePartItem`, and name its models with `BarelyCoreClient.sidePartLook`. A pipe takes parts when its block entity implements
`SidePartHost`; it then passes on use, ticks, drops, saves and removal to its `SideParts` and registers with
`BarelyCoreClient.pipeLook` and `SideParts.exposeItems`. Barely Storage's `StoragePipeBlock` and Barely Pipes' `ConduitBundleBlock` are the examples.

**Networks through pipes.** The mod with the network calls `PipeNetworks.provide`; a pipe that carries it implements
`NetworkPipe` and calls `PipeNetworks.changed` when it joins something else than before.

**On 1.21.1 and 1.20.1** the names and behavior are the same, with these differences:

- `SidePart` and `SideParts` save, load, `saveLook` and `loadLook` with `(CompoundTag, HolderLookup.Provider)`, and so does
  `saveForClients`. Give each `SideParts` a tag of its own inside the block entity's tag.
- On 1.20.1 a `SyncedBlockEntity` or `LookBlockEntity` overrides `saveAdditional(CompoundTag, HolderLookup.Provider)` and
  `loadAdditional(CompoundTag, HolderLookup.Provider)`, as on 1.21.1. Core calls them from the game's own methods. Before the
  block entity is in a level the provider has the game's built-in registries only.
- There is no `preRemoveSideEffects`: call `SideParts.removeAll()` from the block's `onRemove` when the new state is another
  block, before `super.onRemove`.
- Do not set a render type for a block with a look, in its model or in code. As on 26.x each face is drawn solid, cutout or
  translucent by what its part of the texture holds.
- NeoForge decides smooth lighting for the whole block and turns it off only when no piece takes it; Forge always takes it. Fabric decides per piece.
- On Fabric the block needs a renderer that supports Fabric's renderer API: the one in Fabric API, Sodium for 1.21.1, or
  Sodium with Indium for 1.20.1.

## Config screen

Values defined through `BarelyCoreConfigs` get an in-game screen with one call. Do not write a `ConfigurationScreen`,
`ConfigScreenHandler`, `IConfigScreenFactory` or Mod Menu entry in the mod.

```java
// client entry point, after the mod's configs are registered
BarelyCoreClient.configScreen(MOD_ID);
```

The screen lists every value of every file the mod registered, in definition order, grouped by section (`push`), a page at a
time. It uses Core's own widgets and the current Core theme, and each change is written to the config file when it is made.

| Value | Control |
|---|---|
| `boolean` | `CheckBox` |
| `int` | `ValueSlider` for a range of 200 or less, otherwise a `TextField` |
| `double`, `String` | `TextField`; what is typed is taken once it is allowed (in range, passes the check) |
| enum | `Dropdown` |

The label of a value is its `translation(key)` text when the key exists in a language file, otherwise its name split into
words (`maxRange` becomes Max Range). Hovering the label shows `<key>.tooltip` when that exists, otherwise the value's
`comment`. A reset button shows beside a value that is not its default.

What a `SYNCED` value's control changes depends on where the screen is opened. `LOCAL` and `CLIENT` values are the same
everywhere.

| Opened | A `SYNCED` value |
|---|---|
| Title screen | The default for worlds created afterward, saved in `defaultconfigs/<file>` |
| Single player world | That world's value, saved in the world's folder. Other worlds and the default do not change |
| Someone else's server | The server's value, read only |

The world's file is `<world>/serverconfig/<file>`, or `<world>/syncedconfig/<file>` on NeoForge 26.3 and 26.4. On NeoForge
and Fabric a world that has no file of its own reads `config/<file>`; Core gives it one the first time a value is changed
in it. A dedicated server is not affected.

| Build | The Config button |
|---|---|
| NeoForge 26.x and 1.21.1 | in the mod list, through `IConfigScreenFactory` |
| Forge (all versions) and NeoForge 1.20.1 | in the mod list, through `ConfigScreenHandler.ConfigScreenFactory` |
| Fabric | in Mod Menu when it is installed (Core compiles against it and does not require it). Fabric has no mod list of its own, so without Mod Menu there is no button: open the screen from the mod's own button |

To open the screen from a button of your own, or on Fabric without Mod Menu:

```java
Minecraft.getInstance().setScreen(BarelyCoreClient.createConfigScreen(MOD_ID, parentScreen));
```

`BarelyCoreConfigs.entries(modId)` returns the same values as `ConfigEntry` objects (kind, section path, comment, translation
key, range, options, current value, `set`, `reset`) for a mod that wants its own layout.

## Materials, flora, ores & entities (`2026.12.15`)

- **Feature parity**: `BarelyCoreEntities`, upgraded material art/variants/effects, `OreWorldgen`, and common flora builders (`TreeBuilder`, `CropBuilder`, `PlantBuilder`, `FlowerBuilder`, `FloraAssets`, `FloraData`, `FloraWorldgen`) exist on all 22 builds (`1.19.2`–`26.4`). Runtime `BarelyCoreFlora` / `FloraBlocks` and the new gameplay/client events & hooks exist on all 18 `1.20.1`, `1.21.1`, and `26.1.2`–`26.4` builds.
- **Materials & effects**: `MaterialItem.withVariant(int)` selects silhouette/texture variants (crystals, prisms, essences, two-tone seeds, two-tone column logs/tops, and 6 sapling styles; MC `1.19.2` falls back to `dark_oak_sapling` for the `cherry` variant). Pass a `MaterialEffect` to `MaterialSprites.png(...)` / `pngTop(...)` for animated vertical sprite strips and `.mcmeta`.
- **Flora builders**: build specs with `TreeBuilder`, `CropBuilder`, `PlantBuilder`, or `FlowerBuilder` (default 32x32 templates including 3-color flowers, or plug in custom art via `TextureSource.png`/`file`/`resource`/`existing`). Emit resources/data/worldgen via `FloraAssets`, `FloraData`, and `FloraWorldgen`, and register runtime blocks, items, axe stripping, composting, flammability, and Fabric biome spawns via `BarelyCoreFlora.register(spec)`.
- **Ores**: `OreWorldgen.create(spec)` emits stone/deepslate/nether/end targets, `placed_feature`, and NeoForge/Forge `underground_ores` biome modifiers; call `BarelyCoreFlora.registerOreSpawn(placedFeatureId, spawn)` for runtime Fabric registration.
- **Version notes**:
  - `BarelyCoreFlora.compostable` works on every loader from `1.20.1` on. On NeoForge `1.21.1`–`26.2` an entry in the `compostables` data map wins over it. On MC `26.3+` the game names five chances, and the closest one is used.
  - `FloraWorldgen` emits MC `26.3+` `worldgen/feature/` format (`below_trunk_provider`, string `would_survive`, `weighted_list` counts), which differs from `26.1.2`/`26.2` `configured_feature/`.
  - `fuel(item, ticks)` is not yet included (`FuelRegistryEvents` is absent on Fabric `26.3`).
  - `BarelyCoreClient.ItemTooltipListener` takes 3 args on `1.20.1` (no `Item.TooltipContext`) and 4 args on `1.21.1`+.

## Migrating from Architectury / Balm / Vanilla

| Common task | Vanilla / Loader / Other library | BarelyCore |
|---|---|---|
| Packets | `SimpleChannel`, `CustomPacketPayload`, `NetworkManager` | `network.BarelyCorePayloads` |
| Capabilities / transfer | `IItemHandler`, `IFluidHandler`, `IEnergyStorage`, Fabric Transfer | `storage.BarelyCoreStorages` + `compat.BarelyCoreTransfers` |
| Registration | `DeferredRegister`, `RegistryObject`, `DeferredSupplier` | `registration.BarelyCoreRegistrations` + `ResourceIds` |
| Configs & config UI | `ModConfigSpec`, `ForgeConfigSpec`, Cloth Config, Mod Menu | `config.BarelyCoreConfigs` + `BarelyCoreClient.configScreen` |
| Menus & screens | `AbstractContainerScreen`, `Screen`, `IMenuTypeExtension` | `menu.BarelyCoreMenu`, `CoreContainerScreen`, `CoreScreen` |
| Mouse input (26.3+) | `event.button() == 0/1`, `mouseHandler.isLeftPressed()` | `client.MouseKeys` (`of`, `isLeft`, `isRight`, `isLeftDown`, `toLegacy`) |
| Keyboard input (26.3+) | raw GLFW `256`/`257`, `GLFW.GLFW_KEY_*` | `client.KeyCodes` (`isEscape`, `isEnter`, `isDown`, `toLegacyGlfw`) |
| Events | `@SubscribeEvent`, `LifecycleEvent`, `CommandRegistrationCallback` | `event.BarelyCoreEvents` |

See also: [API_POLICY.md](API_POLICY.md) (stability & versioning) and [CORE_LINTER.md](CORE_LINTER.md) (`check_core_usage.py`).
