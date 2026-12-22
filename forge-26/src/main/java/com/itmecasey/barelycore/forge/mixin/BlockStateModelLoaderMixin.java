package com.itmecasey.barelycore.forge.mixin;

import com.itmecasey.barelycore.forge.platform.ForgeLooks;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import net.minecraft.client.resources.model.BlockStateModelLoader;
import net.minecraft.server.packs.resources.ResourceManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Forge 26.x has no way to load extra block models or a custom block state model, so block looks join here. */
@Mixin(BlockStateModelLoader.class)
public class BlockStateModelLoaderMixin {
    @Inject(method = "loadBlockStates", at = @At("RETURN"), cancellable = true)
    private static void barelycore$addLooks(ResourceManager resources, Executor executor,
            CallbackInfoReturnable<CompletableFuture<BlockStateModelLoader.LoadedModels>> cir) {
        cir.setReturnValue(cir.getReturnValue().thenApply(ForgeLooks::add));
    }
}
