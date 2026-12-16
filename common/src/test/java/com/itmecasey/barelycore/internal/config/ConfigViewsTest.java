package com.itmecasey.barelycore.internal.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.itmecasey.barelycore.internal.config.ConfigViews.Place;
import com.itmecasey.barelycore.internal.config.ConfigViews.Scope;
import com.itmecasey.barelycore.internal.config.ConfigViews.View;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ConfigViewsTest {
    enum Mode { SLOW, FAST }

    @TempDir
    Path game;

    private final boolean[] flag = {true};
    private final int[] range = {3};

    /** A synced file that has not loaded, as on the title screen. */
    private String define(String modId, boolean sharedFile) {
        ConfigRecorder recorder = new ConfigRecorder(modId, "farm.toml");
        recorder.synced(sharedFile, () -> {});
        recorder.push("farm");
        recorder.define("replant", true, () -> flag[0], value -> flag[0] = value);
        recorder.define("range", 3, 1, 9, () -> range[0], value -> range[0] = value);
        recorder.define("speed", 1.5, 0.1, 10.0, () -> 1.5, value -> {});
        recorder.define("crop", "wheat", text -> true, () -> "wheat", value -> {});
        recorder.define("mode", Mode.SLOW, () -> Mode.SLOW, value -> {});
        recorder.pop();
        recorder.finish(() -> false, () -> {
            throw new AssertionError("the world's file must not be written");
        });
        return modId;
    }

    private List<View> views(String modId, Place place) {
        return ConfigViews.of(modId, place, game, game.resolve("config"));
    }

    @Test
    void theTitleScreenEditsDefaultsForNewWorlds() throws Exception {
        String mod = define("views_menu", false);
        List<View> views = views(mod, Place.MENU);
        assertTrue(views.stream().allMatch(view -> view.scope() == Scope.NEW_WORLDS && view.entry().editable()));
        assertEquals(3, views.get(1).entry().value());
        views.get(0).entry().set(false);
        views.get(1).entry().set(7);
        views.get(2).entry().set(2.25);
        views.get(3).entry().set("carrot \"x\"");
        views.get(4).entry().set("FAST");
        assertTrue(flag[0]);
        assertEquals(3, range[0]);
        assertTrue(Files.isRegularFile(game.resolve("defaultconfigs/farm.toml")));
        assertFalse(Files.exists(game.resolve("config/farm.toml")));
        List<View> again = views(mod, Place.MENU);
        assertEquals(false, again.get(0).entry().value());
        assertEquals(7, again.get(1).entry().value());
        assertEquals(2.25, again.get(2).entry().value());
        assertEquals("carrot \"x\"", again.get(3).entry().value());
        assertEquals(Mode.FAST, again.get(4).entry().value());
    }

    @Test
    void aSharedFileIsCreatedWithTheModsDefaultsFirst() throws Exception {
        String mod = define("views_shared", true);
        views(mod, Place.MENU).get(1).entry().set(9);
        assertEquals("3", DefaultsToml.read(Files.readString(game.resolve("config/farm.toml"))).get("farm.range"));
        assertEquals("9", DefaultsToml.read(Files.readString(game.resolve("defaultconfigs/farm.toml"))).get("farm.range"));
    }

    @Test
    void anExistingSharedFileIsShownAndLeftAlone() throws Exception {
        String mod = define("views_existing", true);
        Files.createDirectories(game.resolve("config"));
        String text = "[farm]\n\t#Range: 1 ~ 9\n\trange = 5\n\tcrop = 'beet'\n";
        Files.writeString(game.resolve("config/farm.toml"), text);
        List<View> views = views(mod, Place.MENU);
        assertEquals(5, views.get(1).entry().value());
        assertEquals("beet", views.get(3).entry().value());
        views.get(1).entry().set(6);
        assertEquals(text, Files.readString(game.resolve("config/farm.toml")));
    }

    @Test
    void someoneElsesServerIsReadOnly() {
        String mod = define("views_server", false);
        range[0] = 8;
        List<View> views = views(mod, Place.SERVER);
        assertTrue(views.stream().allMatch(view -> view.scope() == Scope.SERVER && !view.entry().editable()));
        assertEquals(8, views.get(1).entry().value());
    }

    @Test
    void aWorldEditsItsOwnValues() {
        String mod = define("views_world", false);
        assertTrue(views(mod, Place.WORLD).stream().allMatch(view -> view.scope() == Scope.OWN));
    }
}
