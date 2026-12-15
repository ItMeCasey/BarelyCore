package com.itmecasey.barelycore.dev;

import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** Opens the disposable review world and puts the fixture's items within reach. */
public final class LivePreview {
    private static boolean opening;
    private static boolean stocked;

    private LivePreview() {}

    public static void tick() {
        if (System.getenv("BARELYCORE_LIVE_PREVIEW") == null) return;
        var client = Minecraft.getInstance();
        if (!opening && com.itmecasey.barelycore.internal.compat.ClientCompat.onTitleScreen(client)) {
            opening = true;
            Mc.createFlatWorld(client, "barelycore_live_preview");
        }
        var server = client.getSingleplayerServer();
        if (stocked || client.player == null || client.level == null || server == null) return;
        stocked = true;
        var id = client.player.getUUID();
        server.execute(() -> {
            var player = server.getPlayerList().getPlayer(id);
            if (player == null) return;
            var inventory = player.getInventory();
            var items = BuiltInRegistries.ITEM;
            inventory.setItem(0, new ItemStack(items.getValue(Identifier.parse("barelycore_fixture:copper_fabric"))));
            inventory.setItem(1, new ItemStack(Items.ECHO_SHARD, 16));
            inventory.setItem(2, new ItemStack(Items.CRAFTING_TABLE));
            inventory.setItem(3, new ItemStack(items.getValue(Identifier.parse("barelycore_fixture:tinted_water_bucket"))));
            inventory.setItem(4, new ItemStack(Items.DIAMOND_BLOCK, 8));
            var stationItem = items.getValue(Identifier.parse("barelycrafting:crafting_station"));
            if (stationItem instanceof net.minecraft.world.item.BlockItem station) {
                inventory.setItem(5, new ItemStack(stationItem));
                var stationPos = player.blockPosition().relative(player.getDirection(), 4);
                server.overworld().setBlock(stationPos, station.getBlock().defaultBlockState(), Block.UPDATE_ALL);
                // Seed one real input cell so the Barely Crafting tabletop overlay is visible on first launch.
                var stationEntity = server.overworld().getBlockEntity(stationPos);
                if (stationEntity != null) {
                    try {
                        Object grid = stationEntity.getClass().getField("grid").get(stationEntity);
                        if (grid instanceof net.minecraft.world.Container input) {
                            input.setItem(4, new ItemStack(Items.DIAMOND_BLOCK, 8));
                        }
                    } catch (ReflectiveOperationException exception) {
                        throw new IllegalStateException("Could not seed the Barely Crafting preview input", exception);
                    }
                }
                var chestPos = stationPos.relative(player.getDirection().getClockWise());
                server.overworld().setBlock(chestPos, Blocks.CHEST.defaultBlockState(), Block.UPDATE_ALL);
                if (server.overworld().getBlockEntity(chestPos) instanceof net.minecraft.world.Container chest) {
                    chest.setItem(0, new ItemStack(Items.OAK_PLANKS, 16));
                    chest.setItem(1, new ItemStack(Items.COBBLESTONE, 16));
                    chest.setItem(2, new ItemStack(Items.DIAMOND_BLOCK, 8));
                }
            }
            var marker = player.blockPosition().relative(player.getDirection(), 5).east(2);
            server.overworld().setBlock(marker, Blocks.DIAMOND_BLOCK.defaultBlockState(), Block.UPDATE_ALL);
        });
    }
}
