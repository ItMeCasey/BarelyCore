package com.itmecasey.barelycore.neoforge.dev;

import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.component.BundleContents;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.enchantment.Enchantments;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * Dev-only showcase setup (built only with -PdevTools, active only when BARELYCORE_TOOLTIP_DEMO=1):
 * sets the world to peaceful and fills the hotbar with varied tooltip items on join.
 */
final class TooltipDemo {
    private TooltipDemo() {
    }

    static void install() {
        if (!"1".equals(System.getenv("BARELYCORE_TOOLTIP_DEMO"))) {
            return;
        }
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent event) -> {
            if (!(event.getEntity() instanceof ServerPlayer player)) {
                return;
            }
            var server = player.level().getServer();
            if (server != null) {
                server.setDifficulty(Difficulty.PEACEFUL, true);
            }
            var inv = player.getInventory();
            inv.setItem(0, new ItemStack(Items.STONE, 16));
            inv.setItem(1, new ItemStack(Items.EXPERIENCE_BOTTLE, 8));
            inv.setItem(2, new ItemStack(Items.GOLDEN_APPLE, 4));
            inv.setItem(3, new ItemStack(Items.COOKED_BEEF, 16));

            ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
            sword.setDamageValue(420);
            var enchantments = player.level().registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
            sword.enchant(enchantments.getOrThrow(Enchantments.SHARPNESS), 5);
            sword.enchant(enchantments.getOrThrow(Enchantments.UNBREAKING), 3);
            sword.enchant(enchantments.getOrThrow(Enchantments.LOOTING), 3);
            inv.setItem(4, sword);

            ItemStack potion = new ItemStack(Items.POTION);
            potion.set(DataComponents.POTION_CONTENTS, new PotionContents(Potions.STRONG_REGENERATION));
            inv.setItem(5, potion);

            ItemStack bundle = new ItemStack(Items.BUNDLE);
            bundle.set(DataComponents.BUNDLE_CONTENTS, new BundleContents(List.of(
                    ItemStackTemplate.fromNonEmptyStack(new ItemStack(Items.DIAMOND, 12)),
                    ItemStackTemplate.fromNonEmptyStack(new ItemStack(Items.EMERALD, 8)),
                    ItemStackTemplate.fromNonEmptyStack(new ItemStack(Items.GOLDEN_APPLE, 3))
            )));
            inv.setItem(6, bundle);

            ItemStack pick = new ItemStack(Items.NETHERITE_PICKAXE);
            pick.set(DataComponents.CUSTOM_NAME, Component.literal("Tooltip Test Pick").withStyle(s -> s.withItalic(false)));
            pick.set(DataComponents.LORE, new ItemLore(List.of(
                    Component.literal("Tests icon header + divider"),
                    Component.literal("And multi-line wrap & spacing")
            )));
            inv.setItem(7, pick);
            player.inventoryMenu.broadcastChanges();
        });
    }
}
