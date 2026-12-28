# BarelyCore Starter Template Guide

Copy these minimal files to start a new multi-loader mod on **BarelyCore** (`2026.12.36+`) with zero local jars and zero Maven credentials required.

## 1. `build.gradle`
```gradle
repositories {
    maven {
        name = 'ItMeCasey Maven'
        url = 'https://itmecasey.com/maven'
        content { includeGroup 'com.itmecasey' }
    }
}

dependencies {
    // Replace <mc> and <loader> (e.g. 26.3-neoforge, 26.4-fabric, 1.21.1-forge)
    implementation "com.itmecasey:barelycore:<mc>-<loader>-2026.12.36"
}
```
> On Fabric `1.19.2`–`1.21.1`, use `modImplementation`. On Forge `1.19.x`–`1.20.1` and NeoForge `1.20.1`, use `implementation fg.deobf(...)`.

## 2. Mod Metadata
- **NeoForge `26.x` (`META-INF/neoforge.mods.toml`)** — use `iconFile`, never `logoFile`:
```toml
[[dependencies.examplemod]]
modId = "barelycore"
type = "required"
versionRange = "[2026.12.36,)"
ordering = "AFTER"
side = "BOTH"
```
- **Forge / NeoForge `1.21.1` (`mods.toml` / `neoforge.mods.toml`)**:
  Use `mandatory = true` on Forge/`1.20.1` and `type = "required"` on NeoForge `1.21.1`.
- **Fabric (`fabric.mod.json`)**:
```json
"depends": { "barelycore": ">=2026.12.36" }
```

## 3. Common Entry Point
```java
package com.example.examplemod;

import com.itmecasey.barelycore.api.config.BarelyCoreConfigs;
import com.itmecasey.barelycore.api.viewer.BarelyCoreViewers;

public final class ExampleMod {
    public static final String MOD_ID = "examplemod";

    public static void init() {
        var cfg = BarelyCoreConfigs.builder(MOD_ID, BarelyCoreConfigs.Side.SYNCED, MOD_ID + "-server.toml");
        cfg.comment("Example integer setting").define("maxRange", 8, 1, 64);
        cfg.register();
        BarelyCoreViewers.itemInfo(MOD_ID + ":example_block", "info." + MOD_ID + ".example_block");
    }
}
```

## 4. Client Entry Point
```java
package com.example.examplemod.client;

import com.example.examplemod.ExampleMod;
import com.itmecasey.barelycore.api.client.BarelyCoreClient;

public final class ExampleClient {
    public static void init() {
        // Automatic Config button in mod list (NeoForge, Forge, Fabric w/ Mod Menu)
        BarelyCoreClient.configScreen(ExampleMod.MOD_ID);
    }
}
```

## 5. Safe Input Handling (`1.19.2` – `26.4`)
- Mouse buttons: always use `MouseKeys.of(event.button())`, `MouseKeys.isLeft(event.button())`, `MouseKeys.isLeftDown()`.
- Keyboard keys: always use `KeyCodes.isEscape(key)`, `KeyCodes.isEnter(key)`, `KeyCodes.toLegacyGlfw(key)`.
- Screens: extend `CoreContainerScreen<M>` or `CoreScreen` for automatic theming, popups, dragging, and viewer exclusion areas.

## 6. Recommended CI Check
Copy `Mod-Playbook/core-usage/check_core_usage.py` into `scripts/` and run:
```bash
python scripts/check_core_usage.py --strict
```
See [CORE_LINTER.md](CORE_LINTER.md) and [API_POLICY.md](API_POLICY.md).
