package com.itmecasey.barelycore.api.material;

/** A reusable material form: an item sprite, or a full block for the storage block, ore, sand, gravel, log and planks. */
public enum MaterialForm {
    INGOT("item/iron_ingot"), NUGGET("item/iron_nugget"), RAW("item/raw_iron"), GEM("item/diamond"),
    DUST("item/gunpowder"), SMALL_DUST(null), DIRTY_DUST("item/gunpowder"), PLATE(null), FOIL(null),
    GEAR(null), ROD("item/stick"), WIRE("item/string"), RING(null), CRUSHED("item/raw_copper"),
    CLUMP("item/raw_gold"), SHARD("item/amethyst_shard"), COIN(null), FABRIC_ROLL(null),
    STORAGE_BLOCK("block/iron_block"), ORE("block/iron_ore"),
    SAND("block/sand"), GRAVEL("block/gravel"), LOG("block/oak_log"), PLANKS("block/oak_planks");

    private final String vanillaTexture;
    MaterialForm(String vanillaTexture) { this.vanillaTexture = vanillaTexture; }
    /** The vanilla texture this form is recolored from, or null for a drawn or supplied shape. */
    String vanillaTexture() { return vanillaTexture; }

    /** Whether this form is a full block: its assets are a block texture, cube model and blockstate. */
    public boolean isBlock() { return vanillaTexture != null && vanillaTexture.startsWith("block/"); }
}
