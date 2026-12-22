package com.itmecasey.barelycore.fixture;

import com.itmecasey.barelycore.internal.compat.ClientCompat;
import com.itmecasey.barelycore.api.client.tooltip.TooltipLines;
import java.nio.file.Files;
import java.io.IOException;
import com.itmecasey.barelycore.api.network.BarelyCorePayloads;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.DisconnectedScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import org.slf4j.LoggerFactory;

public final class FixtureClient {
    private static final int NONCE = 263;
    private static int ticks;
    private static boolean done;
    private static boolean connecting;
    private static String originalConfig;

    private FixtureClient() {}

    public static void tooltip(ItemStack stack, java.util.function.Consumer<Component> lines) {
        if (stack.is(FixtureMod.material.get())) {
            TooltipLines.detail(lines, Component.literal("A material from the consumer mod"));
        }
    }

    public static void tick(Minecraft minecraft) {
        connect(minecraft);
        if (done || System.getenv("BARELYCORE_SHOTS") == null) return;
        var client = minecraft;
        if (client.player == null || client.level == null) return;
        // A menu opened while the join screen is still up is closed along with it.
        if (ticks == 0 && ClientCompat.screen(client) != null) return;
        if (++ticks == 1) {
            var stack = new ItemStack(FixtureMod.material.get());
            var state = new ItemStackRenderState();
            client.getItemModelResolver().updateForTopItem(state, stack, ItemDisplayContext.GUI, client.level, null, 0);
            var texture = Identifier.fromNamespaceAndPath(FixtureMod.ID, "textures/item/copper_fabric.png");
            check("consumer item asset and model", !state.isEmpty() && client.getResourceManager().getResource(texture).isPresent());
            var tooltip = stack.getTooltipLines(Item.TooltipContext.EMPTY, client.player, TooltipFlag.NORMAL);
            check("consumer item localization and tooltip", stack.getHoverName().getString().equals("Copper Fabric")
                    && tooltip.stream().anyMatch(line -> line.getString().equals("A material from the consumer mod")));
            editConfig();
            BarelyCorePayloads.sendToServer(new FixtureMod.Request(NONCE));
        }
        // Pressed once the menu is up: opening a screen clears clicks that are still waiting.
        if (ClientCompat.screen(client) instanceof FixtureDataScreen && !FixtureClientSetup.keyPressed) {
            net.minecraft.client.KeyMapping.click(ClientCompat.keyboardKey(
                    com.mojang.blaze3d.platform.InputConstants.KEY_F13));
        }
        if (FixtureState.reply != null && FixtureState.tracked && FixtureClientSetup.keyPressed && FixtureNative.instance.reloaded
                && ClientCompat.screen(client) instanceof FixtureDataScreen screen
                && client.level.getFluidState(FixtureState.reply.fluidPos()).is(FixtureNative.instance.fluid.source().get())) {
            check("consumer client server payload round trip", FixtureState.reply.nonce() == NONCE);
            check("consumer menu quick move both directions", FixtureState.reply.quickMovePassed());
            check("consumer recipe book places the written orientation in both grids", FixtureState.reply.recipeBookPassed());
            check("consumer sided crafting consumes ingredients and keeps container remainder", FixtureState.reply.remainderPassed());
            checkFluid(client, FixtureState.reply.fluidPos());
            check("consumer menu opens its screen with the server's data", screen.getMenu().value == 77);
            check("consumer key mapping and tracking payload", FixtureClientSetup.keyPressed && FixtureState.tracked);
            check("consumer material recipes, loot and tags load", FixtureState.reply.materialPassed());
            restoreConfig();
            check("consumer native config file reload", FixtureNative.instance.reloaded);
            done = true;
            // The screenshot tour waits until no screen is open.
            client.player.closeContainer();
            if (System.getenv("BARELYCORE_CONNECT") != null) {
                check("consumer joined separate dedicated server", client.getSingleplayerServer() == null);
                LoggerFactory.getLogger("barelycore").info("BARELYCORE-SHOTS DONE");
                client.stop();
            }
        } else if (ticks > 300) {
            restoreConfig();
            done = true;
            var log = LoggerFactory.getLogger("barelycore");
            log.error("BARELYCORE-SHOTS FAIL consumer checks timed out: reply={} tracked={} key={} reloaded={} screen={}",
                    FixtureState.reply != null, FixtureState.tracked, FixtureClientSetup.keyPressed,
                    FixtureNative.instance.reloaded, ClientCompat.screen(client));
            log.info("BARELYCORE-SHOTS DONE");
            client.stop();
        }
    }

    /** Joins the server the check started, once the title screen is up. */
    private static void connect(Minecraft client) {
        String port = System.getenv("BARELYCORE_CONNECT");
        if (port == null) return;
        if (!connecting && ClientCompat.onTitleScreen(client) && ClientCompat.screen(client) instanceof TitleScreen title) {
            connecting = true;
            String address = "127.0.0.1:" + port;
            ConnectScreen.startConnecting(title, client, ServerAddress.parseString(address),
                    new ServerData("Barely Core test", address, ServerData.Type.OTHER), false, null);
        } else if (connecting && !done && ClientCompat.screen(client) instanceof DisconnectedScreen) {
            done = true;
            var log = LoggerFactory.getLogger("barelycore");
            log.error("BARELYCORE-SHOTS FAIL dedicated fixture connection closed");
            log.info("BARELYCORE-SHOTS DONE");
            client.stop();
        }
    }

    private static void checkFluid(Minecraft client, net.minecraft.core.BlockPos pos) {
        var models = client.getModelManager().getFluidStateModelSet();
        var state = client.level.getFluidState(pos);
        var still = models.get(state);
        var flowingState = FixtureCompat.flowing(FixtureNative.instance.fluid.flowing().get());
        var flowing = models.get(flowingState);
        int expected = 0xFF000000 | FixtureNative.TINT;
        check("consumer placed fluid uses vanilla still and flowing sprites",
                still.stillMaterial().sprite().contents().name().equals(Identifier.withDefaultNamespace("block/water_still"))
                && flowing.flowingMaterial().sprite().contents().name().equals(Identifier.withDefaultNamespace("block/water_flow")));
        check("consumer placed fluid uses tint in world", still.tintSource().colorInWorld(client.level.getBlockState(pos), client.level, pos) == expected
                && flowing.tintSource().color(flowingState.createLegacyBlock()) == expected);
    }

    private static void editConfig() {
        try {
            var file = FixtureNative.instance.configFile;
            originalConfig = Files.readString(file);
            Files.writeString(file, "fixtureFlag = false" + System.lineSeparator());
        } catch (IOException exception) {
            throw new IllegalStateException("Could not edit the development fixture config", exception);
        }
    }

    private static void restoreConfig() {
        if (originalConfig == null) return;
        try {
            Files.writeString(FixtureNative.instance.configFile, originalConfig);
            originalConfig = null;
        } catch (IOException exception) {
            throw new IllegalStateException("Could not restore the development fixture config", exception);
        }
    }

    private static void check(String label, boolean passed) {
        LoggerFactory.getLogger("barelycore").info("BARELYCORE-SHOTS {} {}", passed ? "PASS" : "FAIL", label);
        if (!passed) throw new AssertionError(label);
    }
}
