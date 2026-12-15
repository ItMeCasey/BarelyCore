package com.itmecasey.barelycore.api.material;

import java.util.List;
import net.minecraft.core.registries.Registries;
import net.neoforged.neoforge.registries.RegisterEvent;

/** Compile-time fixture for the documented NeoForge material registration pattern. */
final class MaterialItemsRegistrationCompileCheck {
    private MaterialItemsRegistrationCompileCheck() {}

    static void register(RegisterEvent event, List<MaterialItem> materials) {
        event.register(Registries.ITEM, helper -> MaterialItems.registerAll(materials,
                (id, item) -> helper.register(id, item)));
    }
}
