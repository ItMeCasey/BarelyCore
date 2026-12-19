package com.itmecasey.barelycore.neoforge.platform;

import java.util.List;
import net.minecraft.client.color.item.Constant;
import net.minecraft.client.renderer.block.dispatch.BlockModelRotation;
import net.minecraft.client.renderer.item.CuboidItemModelWrapper;
import net.minecraft.client.renderer.item.ModelRenderProperties;
import net.minecraft.client.resources.model.geometry.QuadCollection;
import net.minecraft.client.resources.model.sprite.TextureSlots;
import net.minecraft.resources.Identifier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.standalone.SimpleUnbakedStandaloneModel;
import net.neoforged.neoforge.client.model.standalone.StandaloneModelKey;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;

/** Gives every BarelyCore fluid bucket without its own item definition the shared tinted bucket model. */
@EventBusSubscriber(modid = "barelycore", value = Dist.CLIENT)
public final class NeoForgeBucketAppearance {
    private static final Identifier TINTED_BUCKET_MODEL =
            Identifier.fromNamespaceAndPath("barelycore", "item/tinted_bucket");
    private static final StandaloneModelKey<BakedBucketBase> TINTED_BUCKET_KEY =
            new StandaloneModelKey<>(() -> "barelycore:tinted_bucket");

    private record BakedBucketBase(QuadCollection quads, ModelRenderProperties properties) {}

    private NeoForgeBucketAppearance() {}

    @SubscribeEvent
    public static void registerStandalone(ModelEvent.RegisterStandalone event) {
        event.register(TINTED_BUCKET_KEY, new SimpleUnbakedStandaloneModel<>(
                TINTED_BUCKET_MODEL,
                (model, baker, name) -> {
                    TextureSlots textures = model.getTopTextureSlots();
                    QuadCollection quads = model.bakeTopGeometry(textures, baker, BlockModelRotation.IDENTITY);
                    ModelRenderProperties properties = ModelRenderProperties.fromResolvedModel(baker, model, textures);
                    return new BakedBucketBase(quads, properties);
                }));
    }

    @SubscribeEvent
    public static void modifyBakingResult(ModelEvent.ModifyBakingResult event) {
        BakedBucketBase base = event.getBakingResult().standaloneModels().get(TINTED_BUCKET_KEY);
        if (base == null) return;
        var itemModels = event.getBakingResult().itemStackModels();
        Matrix4fc identity = new Matrix4f();
        for (var entry : NeoForgePlatform.tintedBuckets().entrySet()) {
            itemModels.putIfAbsent(entry.getKey(), new CuboidItemModelWrapper(
                    List.of(new Constant(-1), new Constant(0xFF000000 | entry.getValue())),
                    base.quads(),
                    base.properties(),
                    identity));
        }
    }
}
