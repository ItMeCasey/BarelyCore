# Core 2 builds and version differences

Core 2 is built for these 22 targets. The API under `com.itmecasey.barelycore.api` has the same class and method names on
all of them; the differences below come from Minecraft itself.

| Minecraft | NeoForge | Fabric | Forge | Java |
|---|---|---|---|---|
| 26.4 | yes | yes | yes | 25 |
| 26.1.2, 26.2, 26.3 | yes | yes | yes | 25 |
| 1.21.1 | yes | yes | yes | 21 |
| 1.20.1 | yes | yes | yes | 17 |
| 1.19.2, 1.19.4 | no | yes | yes | 17 |

## Differences a mod has to know

| Where | 26.x | 1.21.1 | 1.20.1 and 1.19.x |
|---|---|---|---|
| Ids | `Identifier` | `ResourceLocation` | `ResourceLocation` |
| Payloads | `CustomPacketPayload`, `StreamCodec` | same | Core's `BarelyCorePayload`, `PayloadType`, `PayloadCodec` |
| Menu opening data | `StreamCodec` | `StreamCodec` | `PayloadCodec` |
| `BarelyCoreFluidStack` extra data | `DataComponentPatch components()` | same | `CompoundTag tag()` |
| Tank and battery saving | `ValueOutput` / `ValueInput` | `CompoundTag` (tank also takes the registry lookup) | `CompoundTag` |
| Transfer transactions on Forge and NeoForge | NeoForge yes, Forge no | no | no |

- **26.4:** one `FlowingFluid` object is both the source and the flowing fluid, so `BarelyCoreFluid.source()` and
  `flowing()` supply the same object. Container slots are widgets; a screen that draws over slots does it from
  `extractSlots`. `addRenderableOnly` is gone.
- **1.19.x:** creative tabs are made through each loader's own call. On 1.19.2 `BarelyCoreTabs.addTo` does not exist
  (the game cannot add items to another tab there) and the tab output type is Core's `TabOutput`.
- **Block overlays** (`BlockOverlays` and resource pack definitions) work on every build. On 1.x they draw after
  translucent blocks.
- **Recipe viewer plugins** are compiled against each version's own JEI, REI and EMI where one exists.

## Checks each build runs

- `SELFTEST` on a dedicated or game test server (`-PdevTools` adds the datapack recipe checks).
- `scripts/client_tour.py <build>`: screens, overlays and, on 26.x, the consumer test mod, in a real client.
- `scripts/neoforge_26_3_loopback.py <build>`: a separate server and client, 26.x only. 1.x builds have no consumer
  test mod.
