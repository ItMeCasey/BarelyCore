package com.itmecasey.barelycore.forge.platform;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.client.color.item.Constant;
import net.minecraft.client.renderer.item.ClientItem;
import net.minecraft.client.renderer.item.CuboidItemModelWrapper;
import net.minecraft.client.resources.model.ClientItemInfoLoader;
import net.minecraft.resources.Identifier;

/** Gives every BarelyCore fluid bucket without its own item definition the shared tinted bucket model. */
public final class ForgeBucketAppearance {
    private static final Identifier TINTED_BUCKET_MODEL =
            Identifier.fromNamespaceAndPath("barelycore", "item/tinted_bucket");

    private ForgeBucketAppearance() {}

    public static ClientItemInfoLoader.LoadedClientInfos addTintedBucketModels(
            ClientItemInfoLoader.LoadedClientInfos loaded) {
        var buckets = ForgePlatform.tintedBuckets();
        if (buckets.isEmpty()) return loaded;
        Map<Identifier, ClientItem> merged = new HashMap<>(loaded.contents());
        for (var entry : buckets.entrySet()) {
            merged.putIfAbsent(entry.getKey(), new ClientItem(
                    new CuboidItemModelWrapper.Unbaked(
                            TINTED_BUCKET_MODEL,
                            Optional.empty(),
                            List.of(new Constant(-1), new Constant(0xFF000000 | entry.getValue()))),
                    ClientItem.Properties.DEFAULT));
        }
        return new ClientItemInfoLoader.LoadedClientInfos(merged);
    }
}
