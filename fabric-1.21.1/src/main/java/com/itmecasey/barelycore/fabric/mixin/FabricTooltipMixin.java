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
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipPositioner;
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

/** Injects BarelyCore's icon header, divider, and light-mode text contrast into Fabric 1.21.1 tooltips. */
@Mixin(GuiGraphics.class)
public abstract class FabricTooltipMixin {
    @Shadow
    private void renderTooltipInternal(Font font, List<ClientTooltipComponent> components, int x, int y, ClientTooltipPositioner positioner) {
    }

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
        var copy = c.plainCopy().setStyle(style.withColor(fixed & 0xFFFFFF));
        for (var sibling : c.getSiblings()) {
            copy.append(barelycore$recolor(sibling, panel, text, muted));
        }
        return copy;
    }

    @Inject(method = "renderTooltip(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;II)V",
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
        IconTitleComponent header = new IconTitleComponent(stack, title, titleColor, !light);
        int start = 1;
        while (start < lines.size() && lines.get(start).getString().isEmpty()) {
            start++;
        }
        int maxWidth = header.getWidth(font);
        for (int i = start; i < lines.size(); i++) {
            maxWidth = Math.max(maxWidth, font.width(lines.get(i)));
        }
        List<ClientTooltipComponent> components = new ArrayList<>();
        components.add(header);
        var image = stack.getTooltipImage();
        if (start < lines.size() || image.isPresent()) {
            int border = TooltipStyle.borderColor(theme.color(Theme.Color.BORDER), rarity);
            components.add(new DividerComponent(TooltipStyle.dividerColor(border), maxWidth));
        }
        for (int i = start; i < lines.size(); i++) {
            Component line = light ? barelycore$recolor(lines.get(i), panel, text, muted) : lines.get(i);
            components.add(ClientTooltipComponent.create(line.getVisualOrderText()));
        }
        image.ifPresent(tc -> {
            ClientTooltipComponent extra = net.fabricmc.fabric.api.client.rendering.v1.TooltipComponentCallback.EVENT
                    .invoker().getComponent(tc);
            if (extra == null) {
                extra = ClientTooltipComponent.create(tc);
            }
            if (extra != null) {
                components.add(extra);
            }
        });
        renderTooltipInternal(font, components, mouseX, mouseY, DefaultTooltipPositioner.INSTANCE);
        ci.cancel();
    }
}
