package com.itmecasey.barelycore.internal;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * The client commands {@code /config <mod>} and {@code /modconfig <mod>}: open the config screen of any mod that has
 * one, by its ID or its name. The loader says which mods those are and registers the commands.
 */
public final class ConfigCommand {
    /** A mod with a config screen; {@code screen} makes it from the screen to go back to. */
    public record Target(String id, String name, Function<Screen, Screen> screen) {}

    private ConfigCommand() {}

    public static <S> void register(CommandDispatcher<S> dispatcher, Supplier<List<Target>> targets,
            BiConsumer<S, Component> failure) {
        for (String command : List.of("config", "modconfig")) {
            dispatcher.register(LiteralArgumentBuilder.<S>literal(command).then(RequiredArgumentBuilder
                    .<S, String>argument("mod", StringArgumentType.greedyString())
                    .suggests((context, builder) -> {
                        targets.get().stream().map(Target::id)
                                .filter(id -> id.startsWith(builder.getRemaining().toLowerCase(Locale.ROOT)))
                                .sorted().forEach(builder::suggest);
                        return builder.buildFuture();
                    })
                    .executes(context -> {
                        String typed = StringArgumentType.getString(context, "mod");
                        Optional<Target> found = targets.get().stream()
                                .filter(target -> plain(target.id()).equals(plain(typed))
                                        || plain(target.name()).equals(plain(typed)))
                                .findFirst();
                        if (found.isEmpty()) {
                            failure.accept(context.getSource(),
                                    Component.translatable("commands.barelycore.config.none", typed));
                            return 0;
                        }
                        open(found.get());
                        return 1;
                    })));
        }
    }

    /** Opens it on the next frame, after the chat the command was typed in has closed. */
    private static void open(Target target) {
        CompletableFuture.runAsync(() -> Minecraft.getInstance()
                .execute(() -> Screens.open(target.screen().apply(null))));
    }

    private static String plain(String name) {
        return name.toLowerCase(Locale.ROOT).replace(" ", "").replace("_", "").replace("-", "");
    }
}
