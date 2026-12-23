package com.itmecasey.barelycore.fabric.mixin;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.itmecasey.barelycore.fabric.GlowingElement;
import java.lang.reflect.Type;
import net.minecraft.client.renderer.block.model.BlockElement;
import net.minecraft.util.GsonHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Reads the light of an element as the other loaders do: {@code neoforge_data.block_light}, or {@code light_emission} as on 26.x. */
@Mixin(targets = "net.minecraft.client.renderer.block.model.BlockElement$Deserializer")
public abstract class BlockElementReaderMixin {
    @Inject(method = "deserialize(Lcom/google/gson/JsonElement;Ljava/lang/reflect/Type;Lcom/google/gson/JsonDeserializationContext;)"
            + "Lnet/minecraft/client/renderer/block/model/BlockElement;", at = @At("RETURN"))
    private void barelycore$light(JsonElement json, Type type, JsonDeserializationContext context, CallbackInfoReturnable<BlockElement> cir) {
        JsonObject element = json.getAsJsonObject();
        int light = GsonHelper.getAsInt(element, "light_emission", 0);
        for (String loader : new String[] {"neoforge_data", "forge_data"}) {
            if (element.has(loader)) {
                light = Math.max(light, GsonHelper.getAsInt(element.getAsJsonObject(loader), "block_light", 0));
            }
        }
        ((GlowingElement) (Object) cir.getReturnValue()).barelycore$glow(Math.max(0, Math.min(15, light)));
    }
}
