# Barely Core v2: NeoForge 26.3

Barely Core v2 on NeoForge 26.3 adds opt-in material asset generation, tooltip composition, inventory range helpers, and loader-neutral APIs for registration, fluids, configs, payloads and storage while preserving the v1 API baseline.

## Material assets

`MaterialItem` describes one item with a namespace, resource ID, display name, sprite form, and 24-bit RGB tint. `MaterialAssets.create(item)` explicitly creates four static resource files for the Minecraft 26.3 format: a PNG (16×16 for most forms, 32×32 for the supplied plate and fabric roll), item model JSON, item definition JSON, and the standard `assets/<namespace>/lang/en_us.json` locale file. `createAll(...)` puts all item names for each namespace in one locale file. `MaterialAssets.install(...)` writes these files to disk during asset preparation and merges names into an existing locale file while preserving its other keys. `install(resourcesRoot, items, true)` regenerates files written by an earlier run and updates their names. Commit/package the resulting files as ordinary mod resources; nothing hooks generation into mod startup or gameplay.

```java
MaterialItem tin = new MaterialItem("examplemod", "tin_ingot", "Tin Ingot", MaterialForm.INGOT, 0xAABBCC);
MaterialAssets.install(resourcesRoot, List.of(tin));
```

The storage block, ore, sand, gravel, log and planks forms are blocks (`MaterialForm.isBlock()`): they get a block texture, a `cube_all` block model, a blockstate with one variant for every state, an item definition that points at the block model, and a `block.<namespace>.<id>` name. A log made this way shows bark on all six faces. The mod registers the Block and its BlockItem itself; `MaterialItems` refuses block forms. The caller remains responsible for recipes and tags. The form set includes ingot, nugget, raw material, gem, dust, small dust, dirty dust, plate, foil, gear, rod, wire, ring, crushed material, clump, shard, coin, fabric roll, storage block, ore, sand, gravel, oak log, and oak planks. The standard forms follow ModJS's `UnifyMaterials`/`ArtStyle` source map, five-tone luminance recoloring, and shape masks. Asset generation requires the mapped Minecraft textures to be on the class path and reports a missing texture by path. Small dust scales the regular dust sprite. Foil and ring use Core shapes, and the plate and fabric roll use the supplied grayscale PNGs. `MaterialSprites.sampleColor(BufferedImage)` follows ModJS's middle-luminance-quartile material color sampler.

For ordinary materials, `MaterialItems` creates Minecraft items with their 26.3 registry keys and registers a batch through a callback. Supply a fresh `Item.Properties` from its factory overload to set stack size or other standard item properties. Use the normal mod registration path for custom item subclasses.

```java
event.register(Registries.ITEM, helper -> MaterialItems.registerAll(materials,
    (id, item) -> helper.register(id, item)));
```

The grayscale fabric roll uses `0x808080`. It has an isometric stepped cloth body, spiral cross-section, and trailing flap. Other colors are shaded using the same five-tone ramp.

## Tooltip lines

`com.itmecasey.barelycore.api.client.tooltip.TooltipLines` builds immutable tooltip component lists using `detail`, `value`, and `add` helpers.

```java
List<Component> lines = TooltipLines.build(tip -> tip
    .value(Component.translatable("tooltip.example.energy"), Component.literal("2,000 FE"))
    .detail(Component.translatable("tooltip.example.hold_shift")));
```

Pass the returned lines to the tooltip consumer from the item's version-specific tooltip hook.

## Scope

The APIs in common, gui and platform can be shared across loaders; only `neoforge-26.3` implements and compiles them so far. Custom item behavior, recipes, and tags remain the consuming mod's responsibility.

For a batch, pass material entries to `MaterialAssets.install(resourcesRoot, items)`. It checks generated paths and translation-key conflicts before writing, refuses to replace existing textures, models, and item definitions, merges compatible locale keys, and rolls back files written by the call if a later write fails.

```java
MaterialAssets.install(resourcesRoot, List.of(
    new MaterialItem("examplemod", "tin_ingot", "Tin Ingot", MaterialForm.INGOT, 0xAABBCC),
    new MaterialItem("examplemod", "tin_plate", "Tin Plate", MaterialForm.PLATE, 0xAABBCC)));
```

## Inventory range helpers

`SlotRange` represents a validated half-open menu slot range. `PlayerInventorySlots` describes the standard 27 inventory slots followed by 9 hotbar slots. `MenuTransfers` accepts a method reference to the consuming menu's existing protected vanilla transfer method, so adopting menus keep their current superclass and merge rules.

```java
PlayerInventorySlots playerSlots = new PlayerInventorySlots(
    new SlotRange(machineSlotCount, machineSlotCount + 27),
    new SlotRange(machineSlotCount + 27, machineSlotCount + 36));
SlotRange machineSlots = new SlotRange(0, machineSlotCount);
MenuTransfers.moveBetweenMachineAndPlayer(this::moveItemStackTo, stack, machineSlots, playerSlots, index);
```

Use the returned boolean to preserve the menu's existing quick-move bookkeeping and return behavior. The helper only selects source/destination ranges and reverse direction. Item filters, output-slot handling, and slot callbacks remain menu-specific.

## Loader-neutral APIs

The `BarelyCore*` classes below take only Minecraft and Java types, so a mod's shared code can call them without knowing the loader. They live in `platform/`; each loader supplies one `Platform` implementation through `META-INF/services`. NeoForge 26.3 and Fabric 26.3 have one. Call every registration from the mod's constructor.

| Class | Does |
| --- | --- |
| `BarelyCoreMods` | `isLoaded(modId)` |
| `BarelyCoreRegistrations` | registers content and returns a supplier |
| `BarelyCoreFluids` | registers a tinted water-like fluid with its block and bucket |
| `BarelyCoreConfigs` | defines and registers a config file |
| `BarelyCorePayloads` | registers and sends custom payloads |
| `BarelyCoreTransfers` | finds a block's or held item's item, fluid or energy storage |
| `BarelyCoreTank`, `BarelyCoreBattery`, `BarelyCoreStorages`, `BarelyCoreHeld` | a mod's own storage, exposed to other blocks and items |
| `BarelyCoreMenu`, `BarelyCoreClient` | menus that carry data; screens, renderers, keys, client tick |
| `BarelyCoreEvents`, `BarelyCoreTabs` | server events, commands, creative tabs |
| `MaterialItems`, `MaterialAssets`, `MaterialData` | material items, their assets, and loot, tags and recipes |

### Storage

```java
BarelyCoreItemStorage items = BarelyCoreTransfers.items(level, pos, side);
if (items != null) {
    ItemStack remainder = items.insert(stack, false);
    ItemStack preview = items.extract(slot, amount, true);
}

BarelyCoreFluidStorage fluids = BarelyCoreTransfers.fluids(level, pos, side);
if (fluids != null) {
    int accepted = fluids.insert(new BarelyCoreFluidStack(Fluids.WATER, 1000), false);
}
```

Fluid amounts are millibuckets. The storage behind a view decides which slots accept what, their limits and what may be taken out. On NeoForge a transfer made while the caller has a transaction open takes effect only if that transaction commits. A NeoForge mod can view its own `ResourceHandler` with `BarelyCoreNeoForge.items(...)` or `fluids(...)`; that class is NeoForge only. Per-slot insertion is `insertSlot(slot, stack, simulate)`. A Fabric mod views its own transfer storage with `BarelyCoreFabric`. To expose a mod's own storage:

```java
BarelyCoreStorages.exposeItems(() -> MACHINE, (machine, side) -> machine.inventory());   // any Container
BarelyCoreStorages.exposeFluids(() -> MACHINE, (machine, side) -> machine.tank());       // BarelyCoreTank
BarelyCoreStorages.exposeEnergy(() -> MACHINE, (machine, side) -> machine.battery());    // BarelyCoreBattery
```

On Fabric, energy uses Team Reborn Energy, bundled in Core's jar; fluid moves in whole millibuckets (81 droplets).

### Payloads

```java
BarelyCorePayloads.playToServer(SortPayload.TYPE, SortPayload.CODEC, (payload, player) -> sort(player));
BarelyCorePayloads.optionalPlayToClient(SyncPayload.TYPE, SyncPayload.CODEC, (payload, player) -> SyncPayload.apply(payload));

BarelyCorePayloads.sendToServer(new SortPayload(/* ... */));   // client only
BarelyCorePayloads.sendToPlayer(player, new SyncPayload(/* ... */));
```

`playToClient` is the required form of `optionalPlayToClient`. Handlers run on the main thread. `protocolVersion(namespace, version)` sets a version other than `1` on NeoForge; Fabric payloads carry none. `sendToTracking` and `sendToAll` reach more than one player.

### Fluids

```java
BarelyCoreFluid brine = BarelyCoreFluids.register("examplemod", "brine", 0x579C75);
```

This registers `brine`, `flowing_brine`, the `brine` liquid block and the `brine_bucket` item, and draws the fluid with the vanilla water textures in the tint. `registerWithoutBucket` leaves the bucket out. The mod supplies the names and the bucket's item model. A fluid that needs its own physics or textures is registered with the loader's API.

### Configs

```java
var config = BarelyCoreConfigs.builder("examplemod", BarelyCoreConfigs.Side.CLIENT, "examplemod-client.toml");
Supplier<Integer> range = config.comment("Scan range").define("range", 8, 1, 32);
config.onChange(() -> apply(range.get())).register();
```

Sides are `LOCAL`, `CLIENT` and `SYNCED` (the server's values are sent to clients). `translation(key)` names the next value in NeoForge's config screen, and `define(name, default, valid)` checks a string. NeoForge uses its own config system; Fabric has none, so Core reads and writes a TOML file and re-reads it when it changes.

### Registration

```java
Supplier<Block> machine = BarelyCoreRegistrations.register("examplemod", Registries.BLOCK, "tin_machine", TinMachineBlock::new);
```

`registerAll(registry, entries)` registers a batch and rejects duplicate IDs first. `MaterialItems.create(...)` builds the item for a material entry. `ResourceIds` validates namespace and path pairs and produces the conventional translation keys.

### Menus, client and events

```java
BarelyCoreMenu<MyMenu, BlockPos> MENU = BarelyCoreMenu.register("examplemod", "machine", BlockPos.STREAM_CODEC, MyMenu::new);
MENU.open(player, title, pos, (id, inventory, opener) -> new MyMenu(id, inventory, pos));

BarelyCoreClient.screen(MENU, MyScreen::new);              // client code only
BarelyCoreClient.keyMapping(KEY, minecraft -> toggle());
BarelyCoreEvents.commands((dispatcher, context) -> register(dispatcher));
BarelyCoreTabs.register("examplemod", "main", title, icon, items);
```

### Glyphs

Use the shared atlas instead of drawing new icons: `Glyph.named("balance")` or the constants. `docs/GLYPHS.md` lists every name; `scripts/make_glyphs.py` adds one.

## Sided crafting

Use the normal shaped recipe JSON fields with `"type": "barelycore:shaped_sided"`. The written orientation determines the match. The occupied pattern can move to any fitting offset in a player or table grid, and slots written as spaces must be empty. The normal crafting type, ingredient remainders, and recipe-book display and placement data are preserved. When migrating a recipe, remove any older mirrored shaped recipe that would also match the input.

## Block overlays

`BlockOverlays.put` registers a namespaced overlay at a known client position. Use a block-state predicate for an ID, tag or state condition. The element provider can read values from existing client-side block entity synchronization. Text, items, bars and textures use a billboard or a fixed face. Outline groups can draw individual boxes or a merged silhouette with optional fill. The renderer skips unloaded positions and applies a nearest-first attachment budget.

Client resource packs can define overlays in `assets/<namespace>/barelycore/block_overlays/<id>.json`. Each definition selects a block ID, a block tag using `#namespace:tag`, or an absolute `position` with a required `dimension`. Type selectors can also specify a dimension. `face` is one of the six directions or `billboard`. The optional `x`, `y`, and `z` values are offsets in blocks. The default range is 24 blocks. Colors use `#RRGGBB` or `#AARRGGBB`.

```json
{
  "block": "minecraft:diamond_block",
  "range": 12,
  "y": 0.8,
  "elements": [
    {"type": "text", "text": "Resource generator", "color": "#40F0FE"},
    {"type": "outline", "color": "#40F0FE", "fill": "#3040F0FE"}
  ]
}
```

The other resource element types are `item` with an item ID and size, `texture` with a texture ID and dimensions, and `bar` with a value, maximum, dimensions and colors. Resource definitions carry literal values. Code-defined providers can read live data already synchronized by the mod. The index refreshes on resource reload, removes unloaded chunks and never loads chunks just to find overlays. Replaced blocks are checked against their selector before drawing.

A definition that selects by block ID or tag only draws on blocks the player can see: an unobstructed line must run from the camera to the block's center or to one of the faces turned toward the camera, through air or see-through blocks such as glass. A resource pack therefore cannot use overlays to reveal ores or other hidden blocks. Definitions with a fixed `position` and overlays registered from code through `BlockOverlays.put` are not filtered.

### Generator examples

The local Skyblock Resources NeoForge 26.3 implementation uses `resource_name` to choose the output shown by `ShowGeneratorResource`. A Core adapter can read that same synced field, resolve it to an item ID, and supply an `Item` element. Emit an empty list when the item is unset. A second definition above or below it can show status text or an output buffer bar.

`TreeGeneratorOverlay` uses tree growth progress to render a growing block model. For Core's shared overlay types, use a sapling item above the generator and a `Bar` with the synced growth value and maximum of 1. The actual growing tree model is a separate visual that remains in the consuming mod's renderer. Register both examples against the generator block or tag using the caller's synced data provider.

## Verification

- Production: `gradlew.bat clean test build --offline` in `neoforge-26.3`, then `python scripts/api_check.py neoforge-26.3` from the repo root. The v1 list `docs/api/neoforge-26.3.txt` stays frozen and must only grow; `docs/api/neoforge-26.3-v2.txt` must match the jar exactly, so after an API change run `python scripts/api_check.py --update neoforge-26.3`.
- Server acceptance: `gradlew.bat runGameTestServer -PdevTools --offline`. Check for `SELFTEST DONE failures=0`. This covers native transactions, config loading, bucket placement and pickup, sided recipe matching, network encoding, actual datapack lookup and recipe reload.
- Consumer and client acceptance: run `gradlew.bat integrationFixtureJar -PdevTools --offline`, then `python scripts/client_tour.py neoforge-26.3` from the repo root. The fixture is a separate mod with packaged Core-generated resources. It tests item localization and tooltips, a connected client/server payload exchange, real inventory stack movement, recipe-book placement, loaded fluid textures and tint, config reload, and block overlay discovery and refresh. The client acceptance also exercises tag selection, chunk unload and return, dimension changes, and resource reload.

Separate-process multiplayer: run `python scripts/neoforge_26_3_loopback.py` (NeoForge) or `python scripts/neoforge_26_3_loopback.py fabric-26.3`. It launches a development server on 127.0.0.1 port 8766 (registered in the local port registry) through the Gradle slot wrapper and connects the isolated client. The fixture checks the same consumer APIs against that dedicated server. The fixture mod is shared (`platform/src/fixture`) with a small entry class per loader. Fabric server self-test: `gradlew.bat runServer` in `fabric-26.3` (port 8767). The fixture mod, test recipes, and test overlay resources are included only with `-PdevTools`.

Source plans: [Sided Crafting](https://chatgpt.com/space/page_9108fe7d11f08191977428a7822f10cf) and [Block Overlays](https://chatgpt.com/space/page_666744102f7081919d2cb46e65618009).
