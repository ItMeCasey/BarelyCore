package com.itmecasey.barelycore.api.material;

import java.awt.image.BufferedImage;
import com.itmecasey.barelycore.internal.material.MaterialEffects;
import com.itmecasey.barelycore.internal.material.ModJsMaterialTemplates;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Locale;
import java.util.Objects;
import javax.imageio.ImageIO;

/** Generates material sprites by recoloring vanilla art, two-tone wood/seed art, and bundled 32x32 pixel-art forms. */
public final class MaterialSprites {
    private static final int DEFAULT_SAPLING_LOG_COLOR = 0x6B4A2E;
    private static final int DEFAULT_SEED_HUSK_COLOR = 0x6B4A2E;
    private static final int DEFAULT_SEED_LEAF_COLOR = 0x46C458;

    private static final String[] CRYSTAL_VARIANTS = {"crystal", "crystal_1", "crystal_2"};
    private static final String[] PRISM_VARIANTS = {"prism", "prism_1", "prism_2"};
    private static final String[] ESSENCE_VARIANTS = {"essence", "essence_1", "essence_2"};
    private static final String[] SEED_VARIANTS = {"seed", "seed_1", "seed_2", "seed_3"};
    private static final String[] SAPLING_VARIANTS = {"oak", "birch", "spruce", "jungle", "acacia", "cherry"};
    private static final String[] WOOD_VARIANTS = {"oak", "spruce", "birch", "acacia"};
    private static final String[] ORE_VARIANTS = {"iron", "copper", "gold", "diamond", "emerald"};
    private static final String[] GEM_VARIANTS = {"item/diamond", "item/emerald", "item/quartz"};

    private MaterialSprites() { }

    /** Returns the number of silhouette/texture variants supported by the given form. */
    public static int variantCount(MaterialForm form) {
        if (form == null) throw new NullPointerException("form");
        return switch (form) {
            case CRYSTAL, PRISM, ESSENCE, GEM -> 3;
            case SEED, LEAVES, LOG, STRIPPED_LOG, PLANKS -> 4;
            case ORE, DEEPSLATE_ORE, NETHER_ORE, END_ORE -> 5;
            case SAPLING -> 6;
            default -> 1;
        };
    }

    /** Returns PNG bytes for a form tinted with a 24-bit RGB color. */
    public static byte[] png(MaterialForm form, int rgb) {
        return png(form, rgb, MaterialItem.NO_SECONDARY_COLOR, MaterialEffect.NONE, 0);
    }

    /** Returns PNG bytes for a form tinted with a 24-bit RGB color and an optional animated {@link MaterialEffect}. */
    public static byte[] png(MaterialForm form, int rgb, MaterialEffect effect) {
        return png(form, rgb, MaterialItem.NO_SECONDARY_COLOR, effect, 0);
    }

    /** Returns PNG bytes for a form with optional secondary color (e.g. sapling log color) and animated {@link MaterialEffect}. */
    public static byte[] png(MaterialForm form, int rgb, int secondaryRgb, MaterialEffect effect) {
        return png(form, rgb, secondaryRgb, effect, 0);
    }

    /** Returns PNG bytes for a form with optional secondary color, animated {@link MaterialEffect}, and wrapped variant index. */
    public static byte[] png(MaterialForm form, int rgb, int secondaryRgb, MaterialEffect effect, int variant) {
        validateArgs(form, rgb, secondaryRgb, effect);
        BufferedImage image = switch (form) {
            case SMALL_DUST -> smallDust(rgb);
            case CRYSTAL -> ModJsMaterialTemplates.asset(pick(CRYSTAL_VARIANTS, variant), rgb);
            case PRISM -> ModJsMaterialTemplates.asset(pick(PRISM_VARIANTS, variant), rgb);
            case ESSENCE -> ModJsMaterialTemplates.asset(pick(ESSENCE_VARIANTS, variant), rgb);
            case SEED -> {
                int vi = Math.floorMod(variant, SEED_VARIANTS.length);
                int sec = secondaryRgb >= 0 ? secondaryRgb : (vi == 3 ? DEFAULT_SEED_LEAF_COLOR : DEFAULT_SEED_HUSK_COLOR);
                yield ModJsMaterialTemplates.seedAsset(SEED_VARIANTS[vi], vi, rgb, sec);
            }
            case FABRIC_ROLL, PLATE, FIBERS, BOLT, SPRING, ROD, WIRE, GEAR, RING, FOIL, COIN ->
                    ModJsMaterialTemplates.asset(form.name().toLowerCase(Locale.ROOT), rgb);
            case SAPLING -> {
                String sap = pick(SAPLING_VARIANTS, variant);
                yield ModJsMaterialTemplates.recolorSapling("block/" + sap + "_sapling", sap, rgb,
                        secondaryRgb >= 0 ? secondaryRgb : DEFAULT_SAPLING_LOG_COLOR);
            }
            case LEAVES -> {
                String wood = pick(WOOD_VARIANTS, variant);
                yield ModJsMaterialTemplates.recolored("block/" + wood + "_leaves", rgb, false, false);
            }
            case GEM -> ModJsMaterialTemplates.recolored(pick(GEM_VARIANTS, variant), rgb, false, false);
            case LOG -> {
                String wood = pick(WOOD_VARIANTS, variant);
                yield ModJsMaterialTemplates.woodLog("block/" + wood + "_log", rgb, wood);
            }
            case STRIPPED_LOG -> {
                String wood = pick(WOOD_VARIANTS, variant);
                yield ModJsMaterialTemplates.woodStripped("block/stripped_" + wood + "_log", rgb, false);
            }
            case PLANKS -> {
                String wood = pick(WOOD_VARIANTS, variant);
                yield ModJsMaterialTemplates.woodPlanks("block/" + wood + "_planks", rgb);
            }
            case ORE -> {
                int vi = Math.floorMod(variant, ORE_VARIANTS.length);
                yield vi == 0
                        ? ModJsMaterialTemplates.recolored(form.vanillaTexture(), rgb, true, false)
                        : ModJsMaterialTemplates.compositeOre("block/stone", "block/" + ORE_VARIANTS[vi] + "_ore", rgb);
            }
            case DEEPSLATE_ORE -> {
                int vi = Math.floorMod(variant, ORE_VARIANTS.length);
                yield vi == 0
                        ? ModJsMaterialTemplates.recolored(form.vanillaTexture(), rgb, true, false)
                        : ModJsMaterialTemplates.compositeOre("block/deepslate", "block/" + ORE_VARIANTS[vi] + "_ore", rgb);
            }
            case NETHER_ORE, END_ORE -> {
                String ore = pick(ORE_VARIANTS, variant);
                yield ModJsMaterialTemplates.compositeOre(form.vanillaTexture(), "block/" + ore + "_ore", rgb);
            }
            default -> ModJsMaterialTemplates.recolored(form.vanillaTexture(), rgb, false, form == MaterialForm.DIRTY_DUST);
        };
        return encode(image, rgb, effect);
    }

    /** Returns PNG bytes for the end-grain ({@code *_top}) texture of a column block form ({@link MaterialForm#LOG} or {@link MaterialForm#STRIPPED_LOG}). */
    public static byte[] pngTop(MaterialForm form, int rgb, int secondaryRgb, MaterialEffect effect, int variant) {
        validateArgs(form, rgb, secondaryRgb, effect);
        if (!form.isColumnBlock()) {
            throw new IllegalArgumentException("Form does not have a separate top texture: " + form);
        }
        String wood = pick(WOOD_VARIANTS, variant);
        BufferedImage image = switch (form) {
            case LOG -> {
                int heart = secondaryRgb >= 0 ? secondaryRgb : ModJsMaterialTemplates.deriveHeartwood(rgb);
                yield ModJsMaterialTemplates.woodLogTop("block/" + wood + "_log_top", rgb, heart, wood);
            }
            case STRIPPED_LOG -> ModJsMaterialTemplates.woodStripped("block/stripped_" + wood + "_log_top", rgb, true);
            default -> throw new IllegalArgumentException("Form does not have a separate top texture: " + form);
        };
        return encode(image, rgb, effect);
    }

    private static void validateArgs(MaterialForm form, int rgb, int secondaryRgb, MaterialEffect effect) {
        if (form == null) throw new NullPointerException("form");
        Objects.requireNonNull(effect, "effect");
        if ((rgb & 0xFF000000) != 0) throw new IllegalArgumentException("Material color must be 24-bit RGB");
        if (secondaryRgb != MaterialItem.NO_SECONDARY_COLOR && (secondaryRgb & 0xFF000000) != 0) {
            throw new IllegalArgumentException("Secondary material color must be 24-bit RGB or NO_SECONDARY_COLOR");
        }
    }

    private static String pick(String[] table, int variant) {
        return table[Math.floorMod(variant, table.length)];
    }

    private static byte[] encode(BufferedImage image, int rgb, MaterialEffect effect) {
        if (effect.isAnimated()) {
            image = MaterialEffects.animate(image, rgb, effect);
        }
        try (ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            ImageIO.write(image, "png", output);
            return output.toByteArray();
        } catch (IOException exception) {
            throw new IllegalStateException("Could not encode material sprite", exception);
        }
    }

    /** Returns the companion {@code .png.mcmeta} JSON for an animated effect, or {@code null} for {@link MaterialEffect#NONE}. */
    public static String mcmeta(MaterialEffect effect) {
        Objects.requireNonNull(effect, "effect");
        if (!effect.isAnimated()) return null;
        if (effect.interpolate()) {
            return "{\"animation\":{\"frametime\":" + effect.frameTime() + ",\"interpolate\":true}}";
        }
        return "{\"animation\":{\"frametime\":" + effect.frameTime() + "}}";
    }

    private static BufferedImage smallDust(int rgb) {
        BufferedImage dust = ModJsMaterialTemplates.recolored(MaterialForm.DUST.vanillaTexture(), rgb, false, false);
        int width = dust.getWidth();
        int height = dust.getHeight();
        int scaledWidth = Math.max(1, width * 2 / 3);
        int scaledHeight = Math.max(1, height * 2 / 3);
        BufferedImage sprite = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        var graphics = sprite.createGraphics();
        try {
            graphics.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION,
                    java.awt.RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            graphics.drawImage(dust, (width - scaledWidth) / 2, (height - scaledHeight) / 2,
                    scaledWidth, scaledHeight, null);
        } finally {
            graphics.dispose();
        }
        return sprite;
    }

    /** Samples the average RGB color from a texture's middle two luminance quartiles. */
    public static int sampleColor(BufferedImage image) {
        if (image == null) throw new NullPointerException("image");
        Integer color = ModJsMaterialTemplates.baseTone(image);
        return color == null ? 0x808080 : color;
    }
}
