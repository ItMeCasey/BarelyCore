package com.itmecasey.barelycore.internal;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

/**
 * The client commands {@code /config <mod>} and {@code /modconfig <mod>}: open the config screen of any mod that has
 * one, by its ID or its name. The loader says which mods those are and registers the commands.
 */
public final class ConfigCommand {
    /** A mod with a config screen; {@code screen} makes it from the screen to go back to. */
    public record Target(String id, String name, Function<Screen, Screen> screen) {}

    private ConfigCommand() {}

    public static <S> void register(CommandDispatcher<S> dispatcher, Supplier<List<Target>> targets) {
        for (String command : List.of("config", "modconfig")) {
            dispatcher.register(LiteralArgumentBuilder.<S>literal(command).then(RequiredArgumentBuilder
                    .<S, Target>argument("mod", new Mod(targets))
                    .executes(context -> {
                        open(context.getArgument("mod", Target.class));
                        return 1;
                    })));
        }
    }

    /**
     * The rest of the line, if it names a mod with a config screen. Anything else is not our command, so the loader
     * sends it to the server: its own {@code /config showfile} keeps working.
     */
    private record Mod(Supplier<List<Target>> targets) implements ArgumentType<Target> {
        @Override
        public Target parse(StringReader reader) throws CommandSyntaxException {
            String typed = plain(reader.getRemaining());
            Optional<Target> found = targets.get().stream()
                    .filter(target -> plain(target.id()).equals(typed) || plain(target.name()).equals(typed))
                    .findFirst();
            if (found.isEmpty()) {
                throw CommandSyntaxException.BUILT_IN_EXCEPTIONS.dispatcherUnknownCommand().createWithContext(reader);
            }
            reader.setCursor(reader.getTotalLength());
            return found.get();
        }

        // Here and not in suggests(): NeoForge 26.4 fails the login on a client command with its own provider.
        @Override
        public <C> CompletableFuture<Suggestions> listSuggestions(CommandContext<C> context, SuggestionsBuilder builder) {
            targets.get().stream().map(Target::id)
                    .filter(id -> id.startsWith(builder.getRemaining().toLowerCase(Locale.ROOT)))
                    .sorted().forEach(builder::suggest);
            return builder.buildFuture();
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
