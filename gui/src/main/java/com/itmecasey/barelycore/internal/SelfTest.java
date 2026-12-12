package com.itmecasey.barelycore.internal;

import com.itmecasey.barelycore.api.layout.Dock;
import com.itmecasey.barelycore.api.layout.GlyphSidePanelLayout;
import com.itmecasey.barelycore.api.theme.Theme;
import net.minecraft.server.MinecraftServer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Headless check, run with {@code -Dbarelycore.selftest=true}: the mod loads on a server, which proves no client class
 * is touched there, the shared code answers and the assets are in the jar.
 */
public final class SelfTest {
    private static final Logger LOGGER = LoggerFactory.getLogger("barelycore");
    private static int failures;

    private SelfTest() {
    }

    public static void run(MinecraftServer server) {
        check("layout", new GlyphSidePanelLayout(3).clickable().size() == 14);
        check("dock", Dock.beside(300, 176, 0, 96, 16).left());
        check("theme", Theme.DARK.color(Theme.Color.TEXT) != Theme.LIGHT.color(Theme.Color.TEXT));
        check("lang", resource("assets/barelycore/lang/en_us.json"));
        check("glyph", resource("assets/barelycore/textures/gui/glyph/energy.png"));
        LOGGER.info("SELFTEST DONE failures={}", failures);
        server.halt(false);
    }

    private static boolean resource(String path) {
        return SelfTest.class.getClassLoader().getResource(path) != null;
    }

    private static void check(String name, boolean ok) {
        if (!ok) {
            failures++;
        }
        LOGGER.info("SELFTEST {} {}", ok ? "PASS" : "FAIL", name);
    }
}
