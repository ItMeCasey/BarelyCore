package com.itmecasey.barelycore.fabric.mixin;

import com.itmecasey.barelycore.api.client.Themes;
import com.itmecasey.barelycore.api.compat.BarelyCoreMods;
import com.itmecasey.barelycore.api.theme.Theme;
import com.itmecasey.barelycore.internal.AppearanceStore;
import com.itmecasey.barelycore.internal.tooltip.DividerComponent;
import com.itmecasey.barelycore.internal.tooltip.IconTitleComponent;
import com.itmecasey.barelycore.internal.tooltip.TooltipStyle;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.gui.screens.inventory.tooltip.DefaultTooltipPositioner;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Injects BarelyCore's icon header, auto-width divider, and light-mode text contrast into Fabric 26.x tooltips. */
@Mixin(GuiGraphicsExtractor.class)
public abstract class FabricTooltipMixin {
    @Shadow
    public abstract void setTooltipForNextFrame(Font font, List<ClientTooltipComponent> components, int x, int y,
            net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipPositioner positioner,
            net.minecraft.resources.Identifier style);

    @Unique
    private static boolean barelycore$active() {
        var look = AppearanceStore.get();
        return TooltipStyle.shouldStyleFrame(look.restyleVanilla(), look.vanilla(), BarelyCoreMods::isLoaded);
    }

    @Unique
    private static Component barelycore$recolor(Component c, int panel, int text, int muted) {
        var style = c.getStyle();
        Integer srcRgb = style.getColor() == null ? null : style.getColor().getValue();
        int fixed = TooltipStyle.readableTextColor(panel, text, muted, srcRgb);
        var copy = c.plainCopy().setStyle(style.withColor(fixed & 0xFFFFFF).withShadowColor(0));
        for (var sibling : c.getSiblings()) {
            copy.append(barelycore$recolor(sibling, panel, text, muted));
        }
        return copy;
    }

    @Inject(method = "setTooltipForNextFrame(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;II)V",
            at = @At("HEAD"), cancellable = true, require = 0)
    private void barelycore$styleItemTooltip(Font font, ItemStack stack, int mouseX, int mouseY, CallbackInfo ci) {
        if (!barelycore$active() || stack == null || stack.isEmpty()) {
            return;
        }
        List<Component> lines = new ArrayList<>(Screen.getTooltipFromItem(Minecraft.getInstance(), stack));
        if (lines.isEmpty()) {
            return;
        }
        Theme theme = Themes.current();
        int panel = theme.color(Theme.Color.PANEL);
        int text = theme.color(Theme.Color.TEXT);
        int muted = theme.color(Theme.Color.TEXT_MUTED);
        boolean light = TooltipStyle.isLightColor(panel);
        Integer rarity = stack.getRarity() == Rarity.COMMON ? null
                : (stack.getHoverName().getStyle().getColor() == null ? null : stack.getHoverName().getStyle().getColor().getValue());
        Component title = light ? barelycore$recolor(lines.get(0), panel, text, muted) : lines.get(0);
        int titleColor = rarity != null ? (0xFF000000 | rarity) : text;
        if (light) {
            titleColor = TooltipStyle.readableTextColor(panel, text, muted, rarity);
        }
        List<ClientTooltipComponent> components = new ArrayList<>();
        components.add(new IconTitleComponent(stack, title, titleColor, !light));
        int start = 1;
        while (start < lines.size() && lines.get(start).getString().isEmpty()) {
            start++;
        }
        var image = stack.getTooltipImage();
        if (start < lines.size() || image.isPresent()) {
            int border = TooltipStyle.borderColor(theme.color(Theme.Color.BORDER), rarity);
            components.add(new DividerComponent(TooltipStyle.dividerColor(border)));
        }
        for (int i = start; i < lines.size(); i++) {
            Component line = light ? barelycore$recolor(lines.get(i), panel, text, muted) : lines.get(i);
            components.add(ClientTooltipComponent.create(line.getVisualOrderText()));
        }
        image.ifPresent(tc -> {
            ClientTooltipComponent extra = net.fabricmc.fabric.api.client.rendering.v1.ClientTooltipComponentCallback.EVENT
                    .invoker().getClientComponent(tc);
            if (extra == null) {
                extra = ClientTooltipComponent.create(tc);
            }
            if (extra != null) {
                components.add(extra);
            }
        });
        setTooltipForNextFrame(font, components, mouseX, mouseY, DefaultTooltipPositioner.INSTANCE, null);
        ci.cancel();
    }
}
