# Changelog

## 2027.1.2 (every build)

- Fabric: mods that depend on Barely Core now get the matching Team Reborn Energy library from it, so an old version declared by a mod no longer crashes the game at startup.

## 2027.1.1 (every build)

- The config screen is as tall as the screen allows, has a list of sections on the left and a search box, and keeps each section on one page unless it is longer than a page.
- `/config <mod>` (or `/modconfig <mod>`) opens the config screen of any mod that has one (on Fabric: Barely mods, and every mod Mod Menu has a screen for).
- `CoreScreen.setPanelSize` for screens sized to the window.

## 2026.12.39 (every build)

- Fixed NeoForge client startup `NullPointerException` with `-PdevTools` by moving `PlacementPreviews.installClient()` out of `NeoForgeClientPlatform` static initializers into the `BarelyCore` mod constructors behind `Dist.CLIENT` (`neoforge-26.1.2`–`26.4` and `neoforge-1.21.1`).
- Restored swapped intermediary/Mojmap lines in `docs/api/fabric-1.20.1-v2.txt`, `fabric-1.21.1-v2.txt`, `forge-1.19.2-v2.txt`, and `forge-1.19.4-v2.txt` so `api_check.py` passes cleanly.
- Replaced deprecated `TextureAtlas.LOCATION_BLOCKS` with `InventoryMenu.BLOCK_ATLAS` and isolated the shared 5-arg `renderSingleBlock` overload in `PlacementPreviewRenderer` across `1.19.2`–`1.21.1`.

## 2026.12.38 (every build)

- Completed full Minecraft adapter coverage for the Wavefront `.obj` loader (`ObjResourceLoader`) and Ghost Placement Preview + Rotation API (`PlacementPreviews`, `PlacementRotationPayload`, `PlacementPreviewRenderer`, `WorldOverlayRenderer` hook, and loader init hooks) on **1.19.4** and **1.19.2** (Forge & Fabric). Every one of BarelyCore's 22 builds now ships both APIs end-to-end.
- Updated `docs/api/*-v2.txt` for all 22 builds (+224 new public API lines each) so CI `api_check.py` passes cleanly.

## 2026.12.37 (every build)

- Added lightweight, self-contained Wavefront `.obj` + `.mtl` model loader in `common/` (`com.itmecasey.barelycore.api.model.*`) with `ObjLoaderDetection` auto-fallback (defers to `neoforge:obj`, `forge:obj`, and Fabric external loaders such as Special Model Loader), `#slot` and direct texture resolution (including chained `#a -> #b` with cycle detection), `flip_v`, smooth area-weighted vertex normals, automatic culling hints, and zero-allocation flat-array `ObjMesh`. Added `ObjResourceLoader` `ResourceManager` adapter in `platform/` (26.x `Identifier`), `platform-1.21.1/` (`ResourceLocation`), and `platform-1.20.1/` (`ResourceLocation`).
- Added reusable Ghost Placement Preview + Rotation API across `common/`, `platform/` (26.x), `platform-1.21.1/`, and `platform-1.20.1/`:
  - `TRANSLUCENT_GHOST` mode renders an actual dimmed/translucent version of the rotated textured `BlockState` model (falling back to boxes only when `state == null`).
  - `OUTLINE` mode renders a connected-sides-only outer silhouette via `ModelOutlineEdges.silhouette(...)` with collinear edge merging and a 64-entry LRU cache.
  - Customizable/removable directional arrow (`arrowDirection` / `arrowDirectionProvider`, `style.withoutArrow()`, `style.withShowArrow(false)`).
  - Changeable keybinds (`R` / `Shift+R` rotate CW/CCW, optional unbound CCW & preview-mode toggle keys) and server-synced `PlacementRotationPayload` with disconnect cleanup on `BarelyCoreEvents.playerLeave`.
  - Uses native `SubmitNodeCollector` on 26.x (zero per-frame allocations) and `MultiBufferSource` on 1.21.1/1.20.1.

## 2026.12.36 (every build)

- Added `BarelyCoreFlora.fuel(item, ticks)` (`platform/`); applied at runtime via `DataComponents.COOKING_FUEL` in `ItemComponentsMixin` on `26.3` and `26.4` (where Fabric removed `FuelRegistryEvents`). Not yet wired on `26.1.2`/`26.2` or `1.20.1`/`1.21.1`.
- Added loader-neutral `BarelyCoreViewers` and `ViewerInfo` registry API in `common/` (shared across all 22 builds); `BarelyCoreJeiPlugin` automatically registers them with JEI and BEI across all versions.
- Added `scripts/build_javadoc.py` to generate browsable HTML Javadoc for `com.itmecasey.barelycore.api.*`.

## 2026.12.35 (every build)

- Added `KeyCodes`: version-safe keyboard checks (`isEscape`, `isEnter`, `isBackspace`, `isDelete`, `isTab`, `isSpace`, arrow/navigation keys, `isKey`, `codeOf`, `isDown`) and runtime GLFW ↔ SDL scancode translation (`isSdl`, `toLegacyGlfw`, `fromLegacyGlfw`) across all 22 builds.
- Expanded `ResourceIds` with `parse`, `namespaceOf`, `pathOf`, `withPath`, and `withPrefix`.
- Added `docs/API_POLICY.md`, `docs/CORE_LINTER.md`, and a migration quick-reference table in `docs/USING.md`.
- Suppressed `1.19.2`-only `Registry.BLOCK`/`FLUID`/`ITEM` deprecation warnings in `platform-1.19.2` (where `BuiltInRegistries` does not exist yet).

## 2026.12.34 (every build)

- Expanded `MouseKey` with `MIDDLE` and `MouseKeys` with version-safe helpers: `leftButton()`, `rightButton()`, `middleButton()`, `isLeft(int)`, `isRight(int)`, `isMiddle(int)`, `isLeftDown()`, `isRightDown()`, `toLegacy(int)`, and `fromLegacy(int)`.
- `MouseKeys` now resolves button numbers at runtime (`key.mouse.*`) so combined jars built against one Minecraft version work across versions, and `isLeftDown()` / `isRightDown()` read `MouseHandler.activeButton` on 26.3+ (where `isLeftPressed()` stays false while a screen is open, and 26.4 removed `isLeftPressed()` / `isRightPressed()`).
- Tightened `GhostSlot`, `GhostFluidSlot`, `ItemGrid`, and `SideConfig` to ignore middle-clicks instead of treating only `MouseKey.OTHER` as unused.

## 2026.12.33 (Fabric 1.21.1, 26.1.2, 26.2, 26.3 and 26.4)

- Fixed: joining a server disconnected the player when a mod's server settings file was longer than 32,767 characters.

## 2026.12.32 (every build)

- Fixed: `BarelyCoreFlora.compostable` had no effect on NeoForge for Minecraft 1.21.1, 26.1.2 and 26.2, and on any loader for 26.3 and 26.4.
- Fixed: on Fabric for Minecraft 26.1.2, pipes ignored a slot's limit for an item (`Container.getMaxStackSize(ItemStack)`) in a container exposed with `BarelyCoreStorages.exposeItems`.
- Fixed: on Fabric for Minecraft 1.19.2 to 1.20.1, a block entity that is itself a container was open on every side, whatever `BarelyCoreStorages.exposeItems` said.
- Fixed: on Fabric, a container was still open on a side for which `exposeItems` returned null.
- Fixed: on Fabric, exposing one storage of a block could push out a provider a mod registered itself for the same block.
- Fixed: players on a server saw the wrong prediction when they used a mod's compostable item on a composter.
- Fixed: `BarelyCoreFlora.flammable` had no effect on Forge and NeoForge, so mods' wood, leaves and plants never burned there.
- Fixed: players in adventure mode could strip logs registered with `BarelyCoreFlora.strippable`.
- Fixed: joining a server could hang for 30 seconds and then disconnect on Fabric for Minecraft 1.19.2 to 1.20.1 and on Forge for Minecraft 1.19.2 and 1.19.4. Forge and NeoForge for 1.20.1 got this fix in 2026.12.9.
- Fixed: a mixin configuration error in the log at startup.
- Replaced calls that Minecraft has deprecated.

## 2026.12.31 (Fabric 1.21.1)

- Fabric: `BarelyCoreStorages.exposeItems` on a container block entity (anything that extends `BaseContainerBlockEntity`) is answered by Core again, not by Fabric API's own unsided inventory view. Since 2026.12.30 Fabric API's container fallback was asked first, so a slot that limits an item with `Container.getMaxStackSize(ItemStack)` took a whole stack. Core now registers its provider for each block of an exposed type, still picking by block entity type, so two types on one block keep working.

## 2026.12.30 (every Fabric and Forge build, and NeoForge 1.20.1)

- Fabric: `BarelyCoreStorages.exposeItems`, `exposeFluids`, `exposeEnergy`, `exposeFluidStorage` and `exposeEnergyStorage` now work when two block entity types share one block, such as the two halves of a tall station. Only the first type's storage was found before. A mod's own provider for the same block keeps working.
- Forge: `exposeItems` now applies on a container block entity (anything that extends `BaseContainerBlockEntity`). Forge answered with an unsided handler first, so every face reached every slot. Other block entities are unchanged.

## 2026.12.29 (every 26.1.2, 26.2, 26.3 and 26.4 build)

- `BarelyCoreLoot.addTable` adds a mod's loot table to a table it does not own, such as grass or village chests.
- `BarelyCoreEntities`: data kept on an entity (`data`), and listeners for an entity joining a world, a player using something on an entity, breeding and death drops.
- `BarelyCoreEntities.naturalSpawn`: a mod adds its mob's natural spawns on Fabric.
- On Forge, a machine is now told when a pipe puts an item in or takes one out.

## 2026.12.28 (every Fabric 1.20.1 to 26.4 build, Forge 1.21.1 and 26.x, NeoForge 1.21.1)

- Pipes keep to a machine's own limit for an item (`Container.getMaxStackSize(stack)`), as hoppers do. On Forge, on NeoForge 1.21.1 and on Fabric 26.1.2 they could overfill a slot.
- `BarelyCoreFlora.addBiomeFeature`: a mod adds its own placed feature to biomes on Fabric. Forge and NeoForge take a biome modifier file.

## 2026.12.27 (26.4 builds)

- A mod can give several menus one screen factory again. On 26.4 this crashed the client while it loaded.

## 2026.12.26 (every 1.20.1, 1.21.1, 26.1.2, 26.2, 26.3 and 26.4 build)

- `SearchBox` has a search icon in front of its text.
- `CoreContainerScreen.drawOver` draws over the items in the slots.
- `ItemGrid` can scroll to a row, says which item is under the pointer, and lets a mod draw over an item or change its tooltip.
- `ItemDrawing.replace` draws an item as another one wherever items are drawn; `ItemDrawing.held` tells whether a key is down while a screen is open.
- `PipeLayout`: where a pipe or a bundle of pipes is drawn and clicked, shared by Barely Pipes and Barely Storage. A straight pipe has no node; corners, splits, ends and lone pipes have one.
- `LookBlockEntity`: a block that is drawn from boxes, textures and block models its block entity picks, with nothing to write for a loader. Register it with `BarelyCoreClient.blockLook`. A model can be moved, so one model fills every bay of a machine.
- Side parts. `SidePart` is a machine or screen on one side of a pipe, with its own contents, screen and drops. `SidePartHost` and `SideParts` let a pipe hold one on every side, `SidePartItem` places them, and breaking one leaves the pipe and the others. A part can offer items to the block it faces, hoppers and pipes (`SidePart.container`).
- `NetworkPipe` and `PipeNetworks`: the pipes of one mod can carry the network of another without either needing the other.
- `BarelyCoreEvents.chunkLoaded`.
- 1.21.1 and 1.20.1: an item of a block overlay shows inside glass and other see-through blocks.
- Fabric 1.21.1 and 1.20.1: a model element glows in a block with a look when it has `neoforge_data.block_light`, as on the other loaders.
- 1.20.1: `SyncedBlockEntity` saves and loads with the same method names and arguments as on 1.21.1.

## 2026.12.25 (every 1.20.1, 1.21.1, 26.1.2, 26.2, 26.3 and 26.4 build)

- `PopupWindow`: a window over a screen with widgets of its own. It has the title, close and color mode buttons of every other window, is dragged by its title bar and opens where it was left.
- `UpgradeStripLayout.beside`: an upgrade strip level with the top of its window and 2 pixels from it. An `UpgradeStrip` made with the lists of what fits names those items in a tooltip on each slot. The older strip stays where it was.
- `SideConfig` made from `SideConfig.Sides` shows only the six sides.
- 1.20.1 and 1.21.1: the color mode button is now left of the close button and the settings button at the left end of the title bar, as on 26.x.
- 26.x: `BlockOverlays.Model` draws an item model that needs no item, at any place around a block, with the block's light or at full brightness.
- New glyph: `ANVIL`.

## 2026.12.24 (Forge 1.19.2, 1.19.4, 1.20.1 and 1.21.1, NeoForge 1.20.1 and 1.21.1)

- Fixed: `BarelyCoreTransfers.fluids(player, hand)` did not put the emptied or filled bucket back in the hand, so a full bucket stayed full after its fluid was taken. It now swaps the item, also when a stack of buckets is held.

## 2026.12.23 (every build)

- 35 new glyphs for quests, editors, teams and sound; see `docs/GLYPHS.md`.
- Resource packs can change one glyph with `assets/barelycore/textures/gui/glyph/<name>.png`. A pack with its own copy of the whole atlas keeps working when Core adds glyphs, and may draw it at a higher resolution.
- Settings can be lists of strings: `Builder.define(name, List.of(...))`, `ConfigEntry.Kind.LIST`. The config screen shows a list as text separated by commas.
- 1.20.1 and up: `BarelyCoreEvents.itemPickedUp`, `itemCrafted` and `advancementEarned`, `BarelyCoreClient.clientJoin` and `resourceReload`.

## 2026.12.22 (every build)

- Twelve new GUI themes: Blueprint, Copper Age, Deep Dark, Spellbook, Terminal, Circuit Board, Stained Glass, Cherry Grove, End Void, Blackstone Forge, 80's Neon and Green CRT. Each has its own panels, slots, buttons, checkboxes, radio buttons, switches, sliders, dropdowns, scroll bars, text fields, progress bars and movement.
- Fixed: new themes in resource packs were documented but never loaded; only the three color modes could be changed. Every `assets/barelycore/themes/<id>.json` in a pack or mod is now a theme, also after F3+T.
- Theme files can set textures for every control, pictures and moving effects on panels, how a panel opens, and the title. See `docs/THEMES.md`.
- **Barely GUI**: "Color Mode" is now "Theme", and a **Motion** box turns the movement off.
- Dropdowns longer than the room under them scroll, and the wheel no longer changes what is behind an open one.
- Fixed: **Restyle Vanilla** did nothing. It now puts your theme on Minecraft's own inventories, chests, furnaces and other containers, the recipe book, creative tabs, buttons and sliders, and changes at once without a resource reload.
- API: `Panels.field`, `Panels.popup` and `Popup.scrollPopup`.

## 2026.12.21 (every 1.20.1, 1.21.1, 26.1.2, 26.2, 26.3 and 26.4 build)

- Added `BarelyCoreEvents.blockBreakLate`: like `blockBreak`, but it runs after other mods had their say and never for a break one of them canceled. For code that acts on the break, such as replacing the drops.
- Added `BarelyCorePermissions` (`mayBreak`, `mayPlace`, `mayUse`): asks the loader's own events whether a player may change a block, so claim and protection mods are respected.
- Added `BarelyCoreStorages.changed(BlockEntity)`: tells other mods' pipes and cables to look again when a side opens, closes or gets another storage. On Forge, storages offered through Core are now also dropped when their block goes away.
- `BarelyCoreStorages.exposeFluidStorage` and `exposeEnergyStorage`, and `BarelyCoreTransfers.fluids(ItemStack)`, are now on 1.20.1 and 1.21.1 as well.
- Forge 1.21.1: held fluid lookups now see ordinary buckets.

## 2026.12.20 (Forge 26.1.2, 26.2, 26.3 and 26.4)

- Fixed: cancelling `BarelyCoreEvents.blockBreak` did nothing on Forge 26.x; the block still broke.

## 2026.12.19

- Added `BarelyCoreEvents.itemPickup` (return `true` to stop a player picking an item up) on every build that has the events API.

## 2026.12.18

- Added `BarelyCoreEvents.attackEntity` (return `true` to cancel a player's hit) on every build that has the events API.

## 2026.12.17

- Built-in Vanilla theme: rounded outer panel corners with a 1px border and inner 2px bevel matching vanilla container panels.
- Added the **Restyle Vanilla** checkbox (`restyleVanilla`, default off) to the **Barely GUI** appearance screen and `barelycore-appearance.properties`.

## 2026.12.16

- Custom GUI themes (#70): added `ThemePackParser` supporting the full theme JSON schema (`id`, `name`, `base`, `colors`, `sprites`) plus backwards compatibility with legacy flat color overrides. Updated `ThemeStore` and `Themes` to list, select, cycle, and display custom themes, with docs in `docs/THEMES.md` and an example in `docs/examples/midnight.json`.
- Vanilla GUI restyle sprites (#38): shipped Barely Core's flat indigo/gold widget sprites (`button`, `button_highlighted`, `button_disabled`, `slider`, `slider_handle`, `slider_handle_highlighted` + `.png.mcmeta`) under `assets/barelycore/textures/gui/vanilla/widget/` and as an optional resource pack layout under `resourcepacks/barelycore_vanilla_restyle/`.

## 2026.12.15

- Added `BarelyCoreFluidStorage.capacity(int tank)` on every version (default `-1`, unknown) so a storage can say how much a tank holds. `BarelyCoreTank` answers it, the Forge, NeoForge and Fabric wrappers of loader handlers pass on the loader's real capacity, and the `26.x` adapters that expose a custom storage use it instead of probing with `Integer.MAX_VALUE`. An empty tank no longer shows `2147483647 mB` in tooltips.

## 2026.12.12

- Upgraded 32x32 material templates, variants (crystals, prisms, essences, two-tone seeds, two-tone column logs/tops, and 6 sapling styles), and animated material effects (`MaterialEffect`).
- Loader-agnostic flora builders (`TreeBuilder`, `CropBuilder`, `PlantBuilder`, `FlowerBuilder`), 24 default 32x32 flora templates (including 3-color flowers), `TextureSource`, `FloraAssets`, `FloraData`, `FloraWorldgen`, and `OreWorldgen`.
- Runtime `BarelyCoreFlora` and `FloraBlocks` (`register`, `strippable`, `compostable`, `flammable`, `registerOreSpawn`) across `1.20.1`, `1.21.1`, and `26.1.2`–`26.4` (note: on MC `26.3+`, `compostable` is a runtime no-op because vanilla replaced `ComposterBlock.COMPOSTABLES` with data-driven `DataComponents.COMPOSTABLE`).
- `BarelyCoreEntities` (attributes, spawn placements, spawn eggs, entity renderers, and model layers) across all 22 builds.
- New loader-agnostic events and client hooks (`BarelyCoreMods.gameDir`, `playerLeave`, `datapackSync`, `reloadListener`, `fallDamage`, `rightClickBlock`, `rightClickItem`, `blockBreak`, `livingDeath`, `playerRespawn`, `playerChangeDimension`, `blockTint`/`blockColor`, `hudLayer`, `clientLeave`, `itemTooltip`) across `1.20.1`, `1.21.1`, and `26.1.2`–`26.4`.

## 2026.12.11

- `BarelyCoreTransfers.fluids(ItemStack)` for read-only inspection and simulation of fluid-holding item stacks without a player or hand.
- `BarelyCoreStorages.exposeFluidStorage(...)`, `exposeEnergyStorage(...)`, and `BarelyCoreEnergyCapabilities` for exposing custom or view-based fluid and energy storages.
- Shared tinted bucket model (`barelycore:item/tinted_bucket`) for `BarelyCoreFluids` buckets on Forge and NeoForge 26.x.

## 2026.12.10

- NeoForge 26.x: use `iconFile` instead of the deprecated `logoFile` property in `neoforge.mods.toml`, fixing the startup warning screen.
- Barely Core shows its icon in the in-game mod list across all remaining builds.

## 2026.12.9

- Forge and NeoForge 1.20.1: fixed joining a server sometimes hanging on "Connecting to the server..." for 30 seconds and then
  disconnecting. A bug in the loader could leave the client not reading from the server at the start of the login.
- Barely Core shows its icon in the in-game mod list.

## 2026.12.8

- Barely GUI, a button in Minecraft's Video Settings: players choose how every screen drawn through Core looks. Barely or
  Vanilla style, color mode, any accent color, panel opacity, noise (range, density, grain size) and a gradient (intensity
  and direction). Mods need no changes. Noise is off until a player turns it on.
- Config screen: `SYNCED` values have their controls on the title screen, where they set the defaults for new worlds. In a
  single player world they change that world only. On someone else's server they are read only.
- A world can have its own copy of a `SYNCED` file on Fabric, in its `serverconfig` folder.
- `ConfigEntry.Backing.beforeChange` runs before an entry's value is set.

## 2026.12.7

- `ColorWheel` widget: any color, from a hue and saturation wheel, a brightness slider and a hex field. It reports the
  color when the mouse is let go or six hex digits are typed, not while dragging.
- `Canvas.image` draws a whole square texture scaled into a rectangle, tinted.

## 2026.12.6

- 3 new glyphs: leggings, boots and battery.

## 2026.12.4

- Config screen: `BarelyCoreClient.configScreen(modId)` gives a mod a Config button in the mod list (NeoForge, Forge, and
  Mod Menu on Fabric) that opens a screen of the values it defined through `BarelyCoreConfigs`, built from Core's own
  widgets and saved through the loader's config. `BarelyCoreClient.createConfigScreen` returns the screen for a button of
  the mod's own, `BarelyCoreConfigs.entries` lists the values, and `CoreConfigScreen` is the screen itself.

## 2026.12.3

- 16 new glyphs: air, heat, pressure, depth, supply, eye_off, shirt, helmet, ring, necklace, backpack, belt, bracelet,
  charm, cape and accessory.

## 2026.12.2

- A loader-neutral API for storage, energy, fluids, menus, payloads, config, events, creative tabs, materials and block
  overlays, so one mod's code works on Fabric, Forge and NeoForge.
- New builds for Minecraft 1.19.2, 1.19.4 and 26.4.
- More glyphs.

## 2026.12.1

First release: the shared screen and widget library for Barely mods, for Fabric, Forge and NeoForge on Minecraft
1.20.1, 1.21.1, 26.1.2, 26.2 and 26.3.

- Screens with light, medium and dark color modes, movable by the top edge
- Buttons, check boxes, radio buttons, switches, sliders, number boxes, drop-downs, color pickers, text and search boxes
- Progress arrows and bars, energy and fluid gauges, filter slots, item grids, scrolling lists, tabs, upgrade slots,
  side setup and confirm boxes
- Recipe viewers keep clear of the parts beside a screen and can drag into filter slots
