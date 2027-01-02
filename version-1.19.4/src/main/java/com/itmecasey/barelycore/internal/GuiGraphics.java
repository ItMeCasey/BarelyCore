package com.itmecasey.barelycore.internal;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiComponent;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/** 1.20's drawing object, for the versions that draw straight through a PoseStack. */
public final class GuiGraphics {
    private final PoseStack pose;

    public GuiGraphics(PoseStack pose) {
        this.pose = pose;
    }

    public PoseStack pose() {
        return pose;
    }

    public void fill(int x0, int y0, int x1, int y1, int color) {
        GuiComponent.fill(pose, x0, y0, x1, y1, color);
    }

    public void renderOutline(int x, int y, int width, int height, int color) {
        fill(x, y, x + width, y + 1, color);
        fill(x, y + height - 1, x + width, y + height, color);
        fill(x, y + 1, x + 1, y + height - 1, color);
        fill(x + width - 1, y + 1, x + width, y + height - 1, color);
    }

    public void drawString(Font font, Component text, int x, int y, int color, boolean shadow) {
        if (shadow) font.drawShadow(pose, text, x, y, color);
        else font.draw(pose, text, x, y, color);
    }

    public void drawString(Font font, String text, int x, int y, int color, boolean shadow) {
        drawString(font, Component.literal(text), x, y, color, shadow);
    }

    public void renderItem(ItemStack stack, int x, int y) {
        Minecraft.getInstance().getItemRenderer().renderAndDecorateItem(pose, stack, x, y);
    }

    public void renderFakeItem(ItemStack stack, int x, int y) {
        Minecraft.getInstance().getItemRenderer().renderAndDecorateFakeItem(pose, stack, x, y);
    }

    public void renderItemDecorations(Font font, ItemStack stack, int x, int y) {
        Minecraft.getInstance().getItemRenderer().renderGuiItemDecorations(pose, font, stack, x, y);
    }

    public void blit(ResourceLocation texture, int x, int y, float u, float v, int width, int height, int textureWidth,
            int textureHeight) {
        RenderSystem.setShaderTexture(0, texture);
        GuiComponent.blit(pose, x, y, u, v, width, height, textureWidth, textureHeight);
    }

    public void blit(ResourceLocation texture, int x, int y, int width, int height, float u, float v, int regionWidth,
            int regionHeight, int textureWidth, int textureHeight) {
        RenderSystem.setShaderTexture(0, texture);
        GuiComponent.blit(pose, x, y, width, height, u, v, regionWidth, regionHeight, textureWidth, textureHeight);
    }

    public void blit(int x, int y, int z, int width, int height, TextureAtlasSprite sprite, float red, float green,
            float blue, float alpha) {
        RenderSystem.setShaderTexture(0, sprite.atlasLocation());
        setColor(red, green, blue, alpha);
        GuiComponent.blit(pose, x, y, z, width, height, sprite);
        setColor(1, 1, 1, 1);
    }

    public void setColor(float red, float green, float blue, float alpha) {
        RenderSystem.setShaderColor(red, green, blue, alpha);
    }

    public void enableScissor(int x0, int y0, int x1, int y1) {
        GuiComponent.enableScissor(x0, y0, x1, y1);
    }

    public void disableScissor() {
        GuiComponent.disableScissor();
    }

    /** Drawing is immediate here, so there is nothing held back. */
    public void flush() {
    }

    public void renderComponentTooltip(Font font, List<Component> lines, int x, int y) {
        Screen screen = Minecraft.getInstance().screen;
        if (screen != null) screen.renderTooltip(pose, lines, Optional.empty(), x, y);
    }

    public void renderTooltip(Font font, List<Component> lines, Optional<net.minecraft.world.inventory.tooltip.TooltipComponent> image, int x, int y) {
        Screen screen = Minecraft.getInstance().screen;
        if (screen != null) screen.renderTooltip(pose, lines, image, x, y);
    }

    public void renderTooltip(Font font, ItemStack stack, int x, int y) {
        Screen screen = Minecraft.getInstance().screen;
        if (screen != null) screen.renderTooltip(pose, screen.getTooltipFromItem(stack), stack.getTooltipImage(), x, y);
    }
}
