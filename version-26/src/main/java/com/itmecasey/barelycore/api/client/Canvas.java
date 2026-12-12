package com.itmecasey.barelycore.api.client;

import com.itmecasey.barelycore.api.gui.Glyph;
import com.itmecasey.barelycore.api.gui.GuiMath;
import com.itmecasey.barelycore.api.theme.Theme;
import com.itmecasey.barelycore.internal.FluidLooks;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;

/** GUI drawing with the same names on every Minecraft version. Colors are ARGB. */
public final class Canvas {
    private static final int GLYPH = 16;
    private static final Map<Glyph, Identifier> GLYPHS = new HashMap<>();

    private final GuiGraphicsExtractor graphics;
    private final Theme theme;

    private Canvas(GuiGraphicsExtractor graphics, Theme theme) {
        this.graphics = graphics;
        this.theme = theme;
    }

    /** A canvas over this version's drawing object, in the player's theme. */
    public static Canvas of(GuiGraphicsExtractor graphics) {
        return new Canvas(graphics, Themes.current());
    }

    /** This version's own drawing object, for anything the canvas does not cover. */
    public GuiGraphicsExtractor raw() {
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
        graphics.outline(x, y, width, height, color);
    }

    public void text(Component text, int x, int y, int color) {
        graphics.text(font(), text, x, y, color, false);
    }

    public void shadowText(Component text, int x, int y, int color) {
        graphics.text(font(), text, x, y, color, true);
    }

    public int textWidth(Component text) {
        return font().width(text);
    }

    public void item(ItemStack stack, int x, int y) {
        graphics.item(stack, x, y);
    }

    /** An item that is not really there: no animation from holding it. */
    public void fakeItem(ItemStack stack, int x, int y) {
        graphics.fakeItem(stack, x, y);
    }

    /** The count and durability bar over an item. */
    public void itemDecorations(ItemStack stack, int x, int y) {
        graphics.itemDecorations(font(), stack, x, y);
    }

    /** A region of a texture, tinted. */
    public void texture(String namespace, String path, int x, int y, int u, int v, int width, int height,
                        int textureWidth, int textureHeight, int tint) {
        graphics.blit(RenderPipelines.GUI_TEXTURED, Identifier.fromNamespaceAndPath(namespace, path), x, y, u, v,
                width, height, textureWidth, textureHeight, tint);
    }

    /** A glyph with its picture's middle pixel on the given pixel. */
    public void glyph(Glyph glyph, int centerX, int centerY, int color) {
        Identifier texture = GLYPHS.computeIfAbsent(glyph, key -> Identifier.fromNamespaceAndPath(key.namespace(),
                "textures/gui/glyph/" + key.name() + ".png"));
        graphics.blit(RenderPipelines.GUI_TEXTURED, texture, centerX - GuiMath.GLYPH_MIDDLE,
                centerY - GuiMath.GLYPH_MIDDLE, 0, 0, GLYPH, GLYPH, GLYPH, GLYPH, color);
    }

    /** A glyph in the middle of a box; exact when both sizes are odd. */
    public void glyphIn(Glyph glyph, int x, int y, int width, int height, int color) {
        glyph(glyph, GuiMath.middle(x, width), GuiMath.middle(y, height), color);
    }

    /** A rectangle filled with a fluid's still sprite and tint, tiled from the bottom. */
    public void fluid(Fluid fluid, int x, int y, int width, int height) {
        if (width <= 0 || height <= 0) {
            return;
        }
        TextureAtlasSprite sprite = FluidLooks.stillSprite(fluid);
        int tint = FluidLooks.tint(fluid);
        graphics.enableScissor(x, y, x + width, y + height);
        for (int tileY = y + height - GLYPH; tileY > y - GLYPH; tileY -= GLYPH) {
            for (int tileX = x; tileX < x + width; tileX += GLYPH) {
                graphics.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, tileX, tileY, GLYPH, GLYPH, tint);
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
        graphics.nextStratum();
    }

    /** Shows a tooltip after everything else is drawn. */
    public void tooltip(List<Component> lines, int mouseX, int mouseY) {
        if (!lines.isEmpty()) {
            graphics.setComponentTooltipForNextFrame(font(), lines, mouseX, mouseY);
        }
    }
}
