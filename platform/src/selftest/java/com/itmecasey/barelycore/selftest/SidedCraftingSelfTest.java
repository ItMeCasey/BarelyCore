package com.itmecasey.barelycore.selftest;

import com.google.gson.JsonParser;
import com.itmecasey.barelycore.internal.SelfTest;
import com.mojang.serialization.JsonOps;
import io.netty.buffer.Unpooled;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.core.RegistryAccess;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.ShapedRecipe;

final class SidedCraftingSelfTest {
    private SidedCraftingSelfTest() {}

    @SuppressWarnings("deprecation") // NeoForge's replacement does not exist on the other loaders, and this class is shared
    static void run(MinecraftServer server) {
        var registries = server.registryAccess();
        var right = read(registries, "barelycore:shaped_sided", "[\"Y \", \" Y\"]", "minecraft:gold_ingot");
        var left = read(registries, "barelycore:shaped_sided", "[\" Y\", \"Y \"]", "minecraft:iron_ingot");
        var downRight = read(registries, "barelycore:shaped_sided", "[\"Y  \", \" Y \", \"  Y\"]", "minecraft:gold_ingot");
        var downLeft = read(registries, "barelycore:shaped_sided", "[\"  Y\", \" Y \", \"Y  \"]", "minecraft:iron_ingot");
        var vertical = read(registries, "barelycore:shaped_sided", "[\" Y \", \" Y \", \" Y \"]", "minecraft:copper_ingot");
        boolean offsets = true;
        for (int size = 2; size <= 3; size++) {
            for (int y = 0; y <= size - 2; y++) for (int x = 0; x <= size - 2; x++) {
                int first = x + y * size;
                var a = grid(size, first, first + size + 1);
                var b = grid(size, first + 1, first + size);
                offsets &= right.matches(a, null) && !right.matches(b, null)
                        && left.matches(b, null) && !left.matches(a, null)
                        && right.assemble(a).is(Items.GOLD_INGOT) && left.assemble(b).is(Items.IRON_INGOT);
            }
        }
        SelfTest.check("sided_crafting_2x2_and_offsets", offsets);
        var a = grid(3, 0, 4, 8);
        var b = grid(3, 2, 4, 6);
        boolean tall = downRight.matches(a, null) && downLeft.matches(b, null)
                && !downRight.matches(b, null) && !downLeft.matches(a, null)
                && !downRight.matches(grid(2, 0, 3), null) && !vertical.matches(grid(2, 0, 2), null)
                && !right.matches(grid(3, 0, 1, 4), null) && !right.matches(grid(3, 0, 4, 8), null);
        for (int x = 0; x < 3; x++) tall &= vertical.matches(grid(3, x, x + 3, x + 6), null);
        SelfTest.check("sided_crafting_3x3_and_empty_slots", tall);
        var asymmetric = read(registries, "barelycore:shaped_sided", "[\"Y \", \"Y \", \"YY\"]", "minecraft:gold_ingot");
        SelfTest.check("sided_crafting_rejects_rotation", asymmetric.matches(grid(3, 0, 3, 6, 7), null)
                && !asymmetric.matches(grid(3, 0, 1, 2, 3), null));
        boolean rejected;
        try {
            read(registries, "barelycore:shaped_sided", "[\"YY\", \"Y\"]", "minecraft:gold_ingot");
            rejected = false;
        } catch (IllegalStateException invalid) {
            rejected = invalid.getMessage().toLowerCase(java.util.Locale.ROOT).contains("pattern");
        }
        SelfTest.check("sided_crafting_rejects_ragged_pattern", rejected);
        var vanilla = read(registries, "minecraft:crafting_shaped", "[\"Y \", \" Y\"]", "minecraft:gold_ingot");
        SelfTest.check("vanilla_crafting_still_mirrors", vanilla.matches(grid(2, 1, 2), null));
        var buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), registries);
        try {
            Recipe.STREAM_CODEC.encode(buffer, right);
            var decoded = (ShapedRecipe) Recipe.STREAM_CODEC.decode(buffer);
            SelfTest.check("sided_crafting_network_codec", decoded.matches(grid(2, 0, 3), null)
                    && !decoded.matches(grid(2, 1, 2), null) && decoded.placementInfo() != null);
        } finally {
            buffer.release();
        }
        if (Boolean.getBoolean("barelycore.dev")) testRecipeManager(server);
    }

    private static void testRecipeManager(MinecraftServer server) {
        var a = CraftingInput.of(2, 2, List.of(new ItemStack(Items.ECHO_SHARD), ItemStack.EMPTY,
                ItemStack.EMPTY, new ItemStack(Items.ECHO_SHARD)));
        var b = CraftingInput.of(2, 2, List.of(ItemStack.EMPTY, new ItemStack(Items.ECHO_SHARD),
                new ItemStack(Items.ECHO_SHARD), ItemStack.EMPTY));
        SelfTest.check("sided_crafting_datapack_manager", hasOutput(server, a, Items.GOLD_INGOT)
                && hasOutput(server, b, Items.IRON_INGOT));
        var reload = server.reloadResources(server.getPackRepository().getSelectedIds());
        reload.join();
        SelfTest.check("sided_crafting_datapack_reload", hasOutput(server, a, Items.GOLD_INGOT)
                && hasOutput(server, b, Items.IRON_INGOT));
    }

    private static boolean hasOutput(MinecraftServer server, CraftingInput input, net.minecraft.world.item.Item output) {
        return server.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, server.overworld())
                .map(recipe -> recipe.value().assemble(input).is(output)).orElse(false);
    }

    private static ShapedRecipe read(RegistryAccess registries, String type, String pattern, String output) {
        String json = """
                {"type":"%s","pattern":%s,"key":{"Y":"minecraft:stick"},"result":{"id":"%s"}}
                """.formatted(type, pattern, output);
        return (ShapedRecipe) com.itmecasey.barelycore.internal.compat.RecipeCompat.codec().parse(registries.createSerializationContext(JsonOps.INSTANCE),
                JsonParser.parseString(json)).getOrThrow();
    }

    private static CraftingInput grid(int width, int... occupied) {
        var items = new ArrayList<>(Collections.nCopies(width * width, ItemStack.EMPTY));
        for (int slot : occupied) items.set(slot, new ItemStack(Items.STICK));
        return CraftingInput.of(width, width, items);
    }
}
