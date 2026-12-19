package com.itmecasey.barelycore.api.material;

/** A reusable material form: an item sprite, or a block form (cube, ore, leaves, sapling, log, planks, bricks). */
public enum MaterialForm {
    INGOT("item/iron_ingot"), NUGGET("item/iron_nugget"), RAW("item/raw_iron"), GEM("item/diamond"),
    DUST("item/gunpowder"), SMALL_DUST(null), DIRTY_DUST("item/gunpowder"), PLATE(null), FOIL(null),
    GEAR(null), ROD(null), WIRE(null), RING(null), CRUSHED("item/raw_copper"),
    CLUMP("item/raw_gold"), SHARD("item/amethyst_shard"), COIN(null), FABRIC_ROLL(null),
    CRYSTAL(null), PRISM(null), ESSENCE(null), BOLT(null), SPRING(null), FIBERS(null),
    SEED(null),
    STORAGE_BLOCK("block/iron_block"), ORE("block/iron_ore"),
    DEEPSLATE_ORE("block/deepslate_iron_ore"), NETHER_ORE("block/netherrack"), END_ORE("block/end_stone"),
    RAW_BLOCK("block/raw_iron_block"), CRYSTAL_BLOCK("block/amethyst_block"), BRICKS("block/stone_bricks"),
    SAND("block/sand"), GRAVEL("block/gravel"), LOG("block/oak_log"), STRIPPED_LOG("block/stripped_oak_log"),
    PLANKS("block/oak_planks"), LEAVES("block/oak_leaves"), SAPLING("block/oak_sapling");

    private final String vanillaTexture;
    MaterialForm(String vanillaTexture) { this.vanillaTexture = vanillaTexture; }
    /** The vanilla texture this form is recolored from, or null for a drawn or supplied shape. */
    String vanillaTexture() { return vanillaTexture; }

    /** Whether this form is a block: its assets include a block texture, block model, blockstate and item definition. */
    public boolean isBlock() { return vanillaTexture != null && vanillaTexture.startsWith("block/"); }

    /** Whether this block form renders as a crossed sprite ({@code minecraft:block/cross}) instead of a cube. */
    public boolean isCrossBlock() { return this == SAPLING; }

    /** Whether this block form uses distinct end and side textures ({@code minecraft:block/cube_column}). */
    public boolean isColumnBlock() { return this == LOG || this == STRIPPED_LOG; }
}
