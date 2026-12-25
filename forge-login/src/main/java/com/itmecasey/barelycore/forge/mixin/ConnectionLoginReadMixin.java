package com.itmecasey.barelycore.forge.mixin;

import com.itmecasey.barelycore.forge.LoginReadFix;
import net.minecraft.network.Connection;
import net.minecraft.network.ConnectionProtocol;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Hook for {@link LoginReadFix}. There is no refmap: the method is named both ways, official for a development game and
 * SRG for a real one, and everything else is ordinary code that reobfJar renames.
 */
@Mixin(Connection.class)
public abstract class ConnectionLoginReadMixin {
    @Inject(method = {
            "setProtocol(Lnet/minecraft/network/ConnectionProtocol;)V",
            "m_129498_(Lnet/minecraft/network/ConnectionProtocol;)V"
    }, at = @At("TAIL"), remap = false, require = 0)
    private void barelycore$readAfterLoginSwitch(ConnectionProtocol protocol, CallbackInfo ci) {
        LoginReadFix.afterSetProtocol((Connection) (Object) this, protocol);
    }
}
