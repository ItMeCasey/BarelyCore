package com.itmecasey.barelycore.forge.mixin;

import com.itmecasey.barelycore.forge.platform.ForgeBucketAppearance;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import net.minecraft.client.resources.model.ClientItemInfoLoader;
import net.minecraft.server.packs.resources.ResourceManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Forge 26.x has no event for item tint sources or missing client item definitions, so bucket defaults join here. */
@Mixin(ClientItemInfoLoader.class)
public class ClientItemInfoLoaderMixin {
    @Inject(method = "scheduleLoad", at = @At("RETURN"), cancellable = true)
    private static void barelycore$addTintedBuckets(ResourceManager resources, Executor executor,
            CallbackInfoReturnable<CompletableFuture<ClientItemInfoLoader.LoadedClientInfos>> cir) {
        cir.setReturnValue(cir.getReturnValue().thenApply(ForgeBucketAppearance::addTintedBucketModels));
    }
}
