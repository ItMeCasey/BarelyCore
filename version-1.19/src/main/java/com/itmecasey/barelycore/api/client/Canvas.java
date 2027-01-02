package com.itmecasey.barelycore.api.client;

import com.itmecasey.barelycore.api.gui.Glyph;
import com.itmecasey.barelycore.api.theme.Theme;
import com.itmecasey.barelycore.internal.GlyphStore;
import com.itmecasey.barelycore.internal.theme.GlyphArt;
import com.itmecasey.barelycore.internal.FluidLooks;
import com.itmecasey.barelycore.internal.Ids;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.AbstractWidget;
import com.itmecasey.barelycore.internal.GuiGraphics;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;

/** GUI drawing with the same names on every Minecraft version. Colors are ARGB. */
public final class Canvas {
    private static final int TILE = 16;
    private static final Map<String, ResourceLocation> TEXTURES = new HashMap<>();

    private final GuiGraphics graphics;
    private final Theme theme;
    private int layers;

    private Canvas(GuiGraphics graphics, Theme theme) {
        this.graphics = graphics;
        this.theme = theme;
    }

    /** A canvas over this version's drawing object, in the player's theme. */
    public static Canvas of(GuiGraphics graphics) {
        return new Canvas(graphics, Themes.current());
    }

    /** This version's own drawing object, for anything the canvas does not cover. */
    public GuiGraphics raw() {
        return graphics;
    }

    public Theme theme() {
        return theme;
    }

    public int color(Theme.Color color) {
        return theme.color(color);
    }

    public Font font() {
        return Minecraft.getInstance().font;
    }

    public void fill(int x0, int y0, int x1, int y1, int color) {
        graphics.fill(x0, y0, x1, y1, color);
    }

    public void outline(int x, int y, int width, int height, int color) {
        graphics.renderOutline(x, y, width, height, color);
    }

    public void text(Component text, int x, int y, int color) {
        graphics.drawString(font(), text, x, y, color, false);
    }

    public void shadowText(Component text, int x, int y, int color) {
        graphics.drawString(font(), text, x, y, color, true);
    }

    public int textWidth(Component text) {
        return font().width(text);
    }

    public void item(ItemStack stack, int x, int y) {
        graphics.renderItem(stack, x, y);
    }

    /** An item that is not really there: no animation from holding it. */
    public void fakeItem(ItemStack stack, int x, int y) {
        graphics.renderFakeItem(stack, x, y);
    }

    /** An item scaled into a square, such as a block shown small on a button. */
    public void itemIn(ItemStack stack, int x, int y, int size) {
        graphics.pose().pushPose();
        graphics.pose().translate(x, y, 0);
        graphics.pose().scale(size / 16.0F, size / 16.0F, 1);
        graphics.renderFakeItem(stack, 0, 0);
        graphics.pose().popPose();
    }

    /** Half size text with a shadow, its bottom right corner on the given pixel; for counts over items. */
    public void smallText(Component text, int right, int bottom, int color) {
        graphics.pose().pushPose();
        graphics.pose().translate(right, bottom, 0);
        graphics.pose().scale(0.5F, 0.5F, 1);
        graphics.drawString(font(), text, -textWidth(text), -8, color, true);
        graphics.pose().popPose();
    }

    /** The count and durability bar over an item. */
    public void itemDecorations(ItemStack stack, int x, int y) {
        graphics.renderItemDecorations(font(), stack, x, y);
    }

    /** A region of a texture, tinted. */
    public void texture(String namespace, String path, int x, int y, int u, int v, int width, int height,
                        int textureWidth, int textureHeight, int tint) {
        tint(tint);
        graphics.blit(Ids.of(namespace, path), x, y, u, v, width, height, textureWidth, textureHeight);
        tint(0xFFFFFFFF);
    }

    private void tint(int argb) {
        RenderSystem.enableBlend();
        graphics.setColor((argb >> 16 & 0xFF) / 255F, (argb >> 8 & 0xFF) / 255F, (argb & 0xFF) / 255F, (argb >>> 24) / 255F);
    }

    /** A whole square texture, {@code textureSize} pixels a side, scaled into a rectangle and tinted. */
    public void image(String namespace, String path, int x, int y, int width, int height, int textureSize, int tint) {
        tint(tint);
        graphics.blit(Ids.of(namespace, path), x, y, width, height, 0, 0, textureSize, textureSize, textureSize,
                textureSize);
        tint(0xFFFFFFFF);
    }

    /** A glyph, {@link Glyph#SIZE} pixels square, with its top left corner on the given pixel. */
    public void glyph(Glyph glyph, int left, int top, int color) {
        int size = Glyph.SIZE;
        if (glyph.fixedColor() != 0) {
            color = glyph.fixedColor();
        }
        GlyphArt art = GlyphStore.art(glyph);
        tint(color);
        graphics.blit(texture(art.texture()), left, top, size, size, art.u(), art.v(), art.width(), art.height(),
                art.textureWidth(), art.textureHeight());
        tint(0xFFFFFFFF);
    }

    private static ResourceLocation texture(String path) {
        return TEXTURES.computeIfAbsent(path, key -> Ids.of(key.substring(0, key.indexOf(':')),
                key.substring(key.indexOf(':') + 1)));
    }

    /** A glyph in the middle of a box. */
    public void glyphIn(Glyph glyph, int x, int y, int width, int height, int color) {
        glyph(glyph, x + (width - Glyph.SIZE) / 2, y + (height - Glyph.SIZE) / 2, color);
    }

    /** A rectangle filled with a fluid's still sprite and tint, tiled from the bottom. */
    public void fluid(Fluid fluid, int x, int y, int width, int height) {
        if (width <= 0 || height <= 0) {
            return;
        }
        TextureAtlasSprite sprite = FluidLooks.stillSprite(fluid);
        int tint = FluidLooks.tint(fluid);
        graphics.enableScissor(x, y, x + width, y + height);
        for (int tileY = y + height - TILE; tileY > y - TILE; tileY -= TILE) {
            for (int tileX = x; tileX < x + width; tileX += TILE) {
                graphics.blit(tileX, tileY, 0, TILE, TILE, sprite, (tint >> 16 & 0xFF) / 255F, (tint >> 8 & 0xFF) / 255F,
                        (tint & 0xFF) / 255F, (tint >>> 24) / 255F);
            }
        }
        graphics.disableScissor();
    }

    public void enableScissor(int x0, int y0, int x1, int y1) {
        graphics.enableScissor(x0, y0, x1, y1);
    }

    public void disableScissor() {
        graphics.disableScissor();
    }

    /** Draws what follows above everything drawn so far, items included. */
    public void nextLayer() {
        graphics.flush();
        graphics.pose().pushPose();
        graphics.pose().translate(0, 0, 200);
        layers++;
    }

    /** Draws a vanilla or library widget that is not on the screen itself, such as one in a window over it. */
    public void widget(AbstractWidget widget, int mouseX, int mouseY) {
        widget.render(graphics.pose(), mouseX, mouseY, 0);
    }

    /** Call when done drawing with a canvas you made with {@link #of}; widgets and screens do it for you. */
    public void finish() {
        while (layers > 0) {
            graphics.pose().popPose();
            layers--;
        }
    }

    /** Shows a tooltip; here it is drawn at once, so call it last. */
    public void tooltip(List<Component> lines, int mouseX, int mouseY) {
        if (!lines.isEmpty()) {
            graphics.renderComponentTooltip(font(), lines, mouseX, mouseY);
        }
    }

    /** Shows a tooltip with an optional graphic component (e.g. bundle contents or mod bars). */
    public void tooltip(List<Component> lines, Optional<TooltipComponent> image, int mouseX, int mouseY) {
        if (!lines.isEmpty()) {
            graphics.renderTooltip(font(), lines, image, mouseX, mouseY);
        }
    }

    /** Shows a full vanilla-parity item tooltip (lines, image, and mod components). */
    public void itemTooltip(ItemStack stack, int mouseX, int mouseY) {
        if (stack != null && !stack.isEmpty()) {
            graphics.renderTooltip(font(), stack, mouseX, mouseY);
        }
    }
}
