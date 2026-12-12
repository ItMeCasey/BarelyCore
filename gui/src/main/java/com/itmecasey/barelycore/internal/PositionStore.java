package com.itmecasey.barelycore.internal;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import net.minecraft.client.Minecraft;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * How far the player has moved each screen from the middle, kept in {@code config/barelycore-gui-positions.txt}. An
 * offset rather than a position, so a screen stays sensible when the window changes size.
 */
public final class PositionStore {
    private static final Logger LOGGER = LoggerFactory.getLogger("barelycore");
    private static Properties positions;

    private PositionStore() {
    }

    /** The saved offset as {x, y}; {0, 0} for a screen never moved. */
    public static int[] offset(String screen) {
        String[] parts = load().getProperty(screen, "0,0").split(",");
        try {
            return new int[] {Integer.parseInt(parts[0].trim()), Integer.parseInt(parts[1].trim())};
        } catch (RuntimeException e) {
            return new int[] {0, 0};
        }
    }

    public static void save(String screen, int x, int y) {
        if (x == 0 && y == 0) {
            load().remove(screen);
        } else {
            load().setProperty(screen, x + "," + y);
        }
        try (Writer writer = Files.newBufferedWriter(file(), StandardCharsets.UTF_8)) {
            load().store(writer, null);
        } catch (IOException e) {
            LOGGER.warn("Could not save GUI positions", e);
        }
    }

    private static Path file() throws IOException {
        Path folder = Minecraft.getInstance().gameDirectory.toPath().resolve("config");
        Files.createDirectories(folder);
        return folder.resolve("barelycore-gui-positions.txt");
    }

    private static Properties load() {
        if (positions == null) {
            positions = new Properties();
            try {
                Path file = file();
                if (Files.exists(file)) {
                    try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                        positions.load(reader);
                    }
                }
            } catch (IOException | IllegalArgumentException e) {
                LOGGER.warn("Could not read GUI positions", e);
            }
        }
        return positions;
    }
}
