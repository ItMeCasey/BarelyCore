# Using the BarelyCore Usage Linter

`check_core_usage.py` catches loader-specific rewrites and version-trap patterns (such as raw `event.button() == 0` mouse checks or raw GLFW key codes on `26.3+`) before runtime.

## What it checks
- **Errors (fail CI):**
  - `network` — direct NeoForge/Forge/Fabric networking instead of `BarelyCorePayloads`
  - `storage` — direct item/fluid/energy capability or transfer APIs instead of `BarelyCoreStorages`
  - `registry` — `DeferredRegister` / `RegistryObject` / `RegisterEvent` instead of `BarelyCoreRegistrations`
  - `tab` — loader creative tab events instead of `BarelyCoreTabs`
  - `fluid` — loader fluid type / client extension classes instead of `BarelyCoreFluids`
  - `config` — `ModConfigSpec` / `ForgeConfigSpec` / AutoConfig instead of `BarelyCoreConfigs`
  - `configscreen` — loader config screen registration instead of `BarelyCoreClient.configScreen`
  - `menu` — loader menu type extensions instead of `BarelyCoreMenu`
  - `screen` — extending vanilla `AbstractContainerScreen` / `Screen` / widgets directly instead of `CoreContainerScreen` / `CoreScreen`
  - `key` — direct `KeyMapping` registration instead of `BarelyCoreClient`
  - `mouse` — raw `.button() == 0/1/2` or `new MouseButtonInfo(0/1/2, ...)` instead of `MouseKeys` (26.3+ renumbered L/M/R to 1/2/3)
- **Warnings (non-failing):**
  - `mouse-held` — `mouseHandler.isLeftPressed()` / `isRightPressed()` instead of `MouseKeys.isLeftDown()` / `isRightDown()`
  - `keyboard` — raw GLFW key codes (`256`–`349`) compared against `.key()` instead of `KeyCodes`
  - `overlay` — loader GUI/world overlay events instead of `BarelyCoreClient` / `BlockOverlays`
  - `event` — loader event buses instead of `BarelyCoreEvents`

## Usage
From a mod's repo root:

```bash
python scripts/check_core_usage.py
```

Add `--strict` for mods that must use BarelyCore (fails if zero `com.itmecasey.barelycore` imports are found).

## Legitimate exceptions
Put a comment on the flagged line or the line above it:

```java
// core-bypass: <why Core cannot do this>
```

Or add an entry to `core-usage.allow` in the repo root:

```
<path glob> <rule id> <reason>
```
