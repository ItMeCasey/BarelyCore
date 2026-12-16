package com.itmecasey.barelycore.neoforge.platform;

import com.itmecasey.barelycore.internal.config.ConfigViews;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.MinecraftServer;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import org.slf4j.LoggerFactory;

/**
 * Per world files for Core's synced configs in single player. NeoForge reads a synced config from the config folder
 * unless the world has a file of its own, so Core gives a new world its file from {@code defaultconfigs}, and an older
 * world its file the first time one of its values is changed. A dedicated server is left alone.
 */
final class WorldConfigs {
    private static final Set<String> FILES = ConcurrentHashMap.newKeySet();
    private static volatile MinecraftServer server;
    private static boolean listening;

    private WorldConfigs() {}

    static synchronized void add(String fileName) {
        FILES.add(fileName);
        if (!listening) {
            listening = true;
            NeoForge.EVENT_BUS.addListener((ServerAboutToStartEvent event) -> starting(event.getServer()));
            NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> server = null);
        }
    }

    private static Path folder(MinecraftServer target) {
        return target.getWorldPath(ConfigTypes.WORLD_FOLDER);
    }

    private static void starting(MinecraftServer starting) {
        if (starting.isDedicatedServer()) return;
        server = starting;
        if (starting.getWorldData().overworldData().isInitialized()) return;
        boolean copied = false;
        for (String file : FILES) {
            Path defaults = ConfigViews.defaultsFolder(FMLPaths.GAMEDIR.get()).resolve(file);
            if (Files.isRegularFile(defaults)) copied |= copy(defaults, folder(starting).resolve(file));
        }
        if (copied) reload(starting);
    }

    /** Called before a value of the file is changed: the running world gets its own copy, so only it changes. */
    static void own(String file) {
        MinecraftServer running = server;
        if (running == null || Files.exists(folder(running).resolve(file))) return;
        Runnable split = () -> {
            if (copy(FMLPaths.CONFIGDIR.get().resolve(file), folder(running).resolve(file))) reload(running);
        };
        // On the server thread, between ticks: the values are unreadable while the files are being swapped.
        if (running.isSameThread()) split.run();
        else running.submit(split).join();
    }

    private static boolean copy(Path from, Path to) {
        if (Files.exists(to) || !Files.isRegularFile(from)) return false;
        try {
            Files.createDirectories(to.getParent());
            Files.copy(from, to);
            return true;
        } catch (IOException exception) {
            LoggerFactory.getLogger("barelycore").warn("Could not give the world its own config {}", to, exception);
            return false;
        }
    }

    private static void reload(MinecraftServer target) {
        ConfigTypes.reload(FMLPaths.CONFIGDIR.get(), folder(target));
    }
}
