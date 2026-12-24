package com.itmecasey.barelycore.selftest;

import com.google.gson.JsonParser;
import com.itmecasey.barelycore.internal.Ids;
import com.itmecasey.barelycore.internal.SelfTest;
import io.netty.buffer.Unpooled;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;

/** The barelycore:shaped_sided recipe type: one orientation only, at any offset. */
final class SidedCraftingSelfTest {
    private SidedCraftingSelfTest() {}

    static void run(MinecraftServer server) {
        var right = read("barelycore:shaped_sided", "[\"Y \", \" Y\"]", "minecraft:gold_ingot");
        var left = read("barelycore:shaped_sided", "[\" Y\", \"Y \"]", "minecraft:iron_ingot");
        boolean offsets = true;
        for (int size = 2; size <= 3; size++) {
            for (int y = 0; y <= size - 2; y++) for (int x = 0; x <= size - 2; x++) {
                int first = x + y * size;
                var a = grid(size, first, first + size + 1);
                var b = grid(size, first + 1, first + size);
                offsets &= right.matches(a, null) && !right.matches(b, null)
                        && left.matches(b, null) && !left.matches(a, null)
                        && right.getResultItem(null).is(Items.GOLD_INGOT) && left.getResultItem(null).is(Items.IRON_INGOT);
            }
        }
        SelfTest.check("sided_crafting_2x2_and_offsets", offsets);
        var vanilla = read("minecraft:crafting_shaped", "[\"Y \", \" Y\"]", "minecraft:gold_ingot");
        SelfTest.check("vanilla_crafting_still_mirrors", vanilla.matches(grid(2, 1, 2), null));
        var buffer = new FriendlyByteBuf(Unpooled.buffer());
        try {
            @SuppressWarnings("unchecked")
            var serializer = (net.minecraft.world.item.crafting.RecipeSerializer<ShapedRecipe>) right.getSerializer();
            serializer.toNetwork(buffer, right);
            var decoded = serializer.fromNetwork(right.getId(), buffer);
            SelfTest.check("sided_crafting_network_codec", decoded.matches(grid(2, 0, 3), null)
                    && !decoded.matches(grid(2, 1, 2), null));
        } finally {
            buffer.release();
        }
        if (Boolean.getBoolean("barelycore.dev")) {
            var a = grid(2, Items.ECHO_SHARD, 0, 3);
            var b = grid(2, Items.ECHO_SHARD, 1, 2);
            SelfTest.check("sided_crafting_datapack_manager",
                    hasOutput(server, a, Items.GOLD_INGOT) && hasOutput(server, b, Items.IRON_INGOT));
        }
    }

    private static boolean hasOutput(MinecraftServer server, CraftingContainer input, net.minecraft.world.item.Item output) {
        return server.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, server.overworld())
                .map(recipe -> recipe.assemble(input, server.registryAccess()).is(output)).orElse(false);
    }

    @SuppressWarnings("deprecation") // Forge's replacement does not exist on Fabric, and this class is shared
    private static ShapedRecipe read(String type, String pattern, String output) {
        String json = """
                {"type":"%s","pattern":%s,"key":{"Y":{"item":"minecraft:stick"}},"result":{"item":"%s"}}
                """.formatted(type, pattern, output);
        return (ShapedRecipe) RecipeManager.fromJson(Ids.of("barelycore", "selftest_" + Math.abs(json.hashCode())),
                JsonParser.parseString(json).getAsJsonObject());
    }

    private static CraftingContainer grid(int size, int... filled) {
        return grid(size, Items.STICK, filled);
    }

    private static CraftingContainer grid(int size, net.minecraft.world.item.Item item, int... filled) {
        var menu = new AbstractContainerMenu(null, 0) {
            @Override
            public ItemStack quickMoveStack(Player player, int index) {
                return ItemStack.EMPTY;
            }

            @Override
            public boolean stillValid(Player player) {
                return true;
            }
        };
        var grid = new TransientCraftingContainer(menu, size, size);
        for (int slot : filled) grid.setItem(slot, new ItemStack(item));
        return grid;
    }
}
