package com.itmecasey.barelycore.fabric.platform;

import com.itmecasey.barelycore.api.network.PayloadCodec;
import com.itmecasey.barelycore.api.network.PayloadType;
import com.itmecasey.barelycore.internal.Ids;
import com.itmecasey.barelycore.internal.platform.Platform;
import com.itmecasey.barelycore.api.network.BarelyCorePayload;
import com.itmecasey.barelycore.api.config.BarelyCoreConfigs;
import com.itmecasey.barelycore.internal.config.ConfigRecorder;
import com.itmecasey.barelycore.internal.config.ConfigViews;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;
import com.itmecasey.barelycore.internal.Events;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.LoggerFactory;

/**
 * A config backed by a TOML file in the config folder. It loads during {@code register}, is re-read when the file
 * changes, and for {@code SYNCED} configs the server's values are used by clients while they are connected. In single
 * player a world can have its own copy of a synced file, in its {@code serverconfig} folder.
 */
final class FabricConfigs implements BarelyCoreConfigs.Builder {
    record Sync(String file, String text) implements BarelyCorePayload {
        static final PayloadType<Sync> TYPE = new PayloadType<>(Ids.of("barelycore", "config_sync"));
        static final PayloadCodec<Sync> CODEC = PayloadCodec.of((buffer, sync) -> {
            buffer.writeUtf(sync.file());
            buffer.writeUtf(sync.text(), 262144);
        }, buffer -> new Sync(buffer.readUtf(), buffer.readUtf(262144)));

        @Override
        public PayloadType<Sync> type() {
            return TYPE;
        }
    }

    private static final class Value<T> implements Supplier<T> {
        private final String section;
        private final String name;
        private final String comment;
        private final T fallback;
        private final Function<String, T> parse;
        private volatile T current;

        private Value(String section, String name, String comment, T fallback, Function<String, T> parse) {
            this.section = section;
            this.name = name;
            this.comment = comment;
            this.fallback = fallback;
            this.parse = parse;
            this.current = fallback;
        }

        @Override
        public T get() {
            return current;
        }

        private void set(T value) {
            current = value;
        }

        private String path() {
            return section.isEmpty() ? name : section + "." + name;
        }

        /** Takes the file's text; false when it is missing or not allowed and the default is used instead. */
        private boolean load(String raw) {
            T parsed = null;
            if (raw != null) {
                try {
                    parsed = parse.apply(raw);
                } catch (IllegalArgumentException invalid) {
                    parsed = null;
                }
            }
            current = parsed == null ? fallback : parsed;
            return parsed != null;
        }
    }

    private static final List<FabricConfigs> REGISTERED = new CopyOnWriteArrayList<>();
    private static int ticks;
    /** The single player server that is running, or null. */
    private static volatile MinecraftServer running;

    private final ConfigRecorder recorder;
    private final BarelyCoreConfigs.Side side;
    private final String fileName;
    private final Path shared;
    private volatile Path file;
    private final List<Value<?>> values = new ArrayList<>();
    private final List<Runnable> listeners = new ArrayList<>();
    private final List<String> sections = new ArrayList<>();
    private String comment;
    private FileTime seen;
    private boolean registered;

    FabricConfigs(String modId, BarelyCoreConfigs.Side side, String fileName) {
        this.recorder = new ConfigRecorder(modId, fileName);
        this.side = side;
        this.fileName = fileName;
        this.shared = FabricLoader.getInstance().getConfigDir().resolve(fileName);
        this.file = shared;
    }

    static void install() {
        Platform.get().playToClient(Sync.TYPE, Sync.CODEC, (payload, player) -> apply(payload), true);
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            for (FabricConfigs config : REGISTERED) {
                if (config.side == BarelyCoreConfigs.Side.SYNCED && ServerPlayNetworking.canSend(handler.getPlayer(), Sync.TYPE.id())) {
                    Platform.get().sendToPlayer(handler.getPlayer(), new Sync(config.fileName, config.text()));
                }
            }
        });
        ServerLifecycleEvents.SERVER_STARTING.register(FabricConfigs::worldStarting);
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> worldStopped());
        Events.SERVER_TICK.add(server -> poll());
        Events.CLIENT_TICK.add(client -> poll());
    }

    private static synchronized void worldStarting(MinecraftServer server) {
        if (server.isDedicatedServer()) return;
        running = server;
        boolean fresh = !server.getWorldData().overworldData().isInitialized();
        for (FabricConfigs config : REGISTERED) {
            if (config.side != BarelyCoreConfigs.Side.SYNCED) continue;
            Path own = config.worldFile(server);
            Path defaults = ConfigViews.defaultsFolder(FabricLoader.getInstance().getGameDir()).resolve(config.fileName);
            if (fresh && !Files.exists(own) && Files.isRegularFile(defaults)) {
                try {
                    Files.createDirectories(own.getParent());
                    Files.copy(defaults, own);
                } catch (IOException exception) {
                    LoggerFactory.getLogger("barelycore").warn("Could not give the world its own config {}", own, exception);
                }
            }
            if (Files.exists(own)) {
                config.file = own;
                config.reload();
            }
        }
    }

    private static synchronized void worldStopped() {
        if (running == null) return;
        running = null;
        for (FabricConfigs config : REGISTERED) {
            if (!config.file.equals(config.shared)) {
                config.file = config.shared;
                config.reload();
            }
        }
    }

    private Path worldFile(MinecraftServer server) {
        return server.getWorldPath(LevelResource.ROOT).resolve("serverconfig").resolve(fileName);
    }

    /** Before a synced value is changed in a single player world: what is saved from now on is that world's file. */
    private void own() {
        MinecraftServer server = running;
        if (server != null && file.equals(shared)) file = worldFile(server);
    }

    static void apply(Sync sync) {
        for (FabricConfigs config : REGISTERED) {
            if (config.side == BarelyCoreConfigs.Side.SYNCED && config.fileName.equals(sync.file())) {
                config.take(TomlText.read(sync.text()));
            }
        }
    }

    /** Back to this install's own values after leaving a server. */
    static void restore() {
        for (FabricConfigs config : REGISTERED) {
            if (config.side == BarelyCoreConfigs.Side.SYNCED) config.reload();
        }
    }

    private static synchronized void poll() {
        if (++ticks % 40 != 0) return;
        for (FabricConfigs config : REGISTERED) {
            try {
                if (Files.exists(config.file) && !Files.getLastModifiedTime(config.file).equals(config.seen)) config.reload();
            } catch (IOException exception) {
                LoggerFactory.getLogger("barelycore").warn("Could not check config {}", config.file, exception);
            }
        }
    }

    @Override
    public BarelyCoreConfigs.Builder comment(String text) {
        comment = Objects.requireNonNull(text, "comment");
        recorder.comment(text);
        return this;
    }

    @Override
    public BarelyCoreConfigs.Builder translation(String key) {
        recorder.translation(key);
        return this;
    }

    @Override
    public BarelyCoreConfigs.Builder push(String section) {
        sections.add(Objects.requireNonNull(section, "section"));
        recorder.push(section);
        comment = null;
        return this;
    }

    @Override
    public BarelyCoreConfigs.Builder pop() {
        sections.remove(sections.size() - 1);
        recorder.pop();
        return this;
    }

    private <T> Value<T> value(String name, T fallback, Function<String, T> parse) {
        var value = new Value<>(String.join(".", sections), Objects.requireNonNull(name, "name"), comment,
                Objects.requireNonNull(fallback, "defaultValue"), parse);
        comment = null;
        values.add(value);
        return value;
    }

    @Override
    public Supplier<Boolean> define(String name, boolean defaultValue) {
        var value = value(name, defaultValue, raw -> raw.equals("true") ? Boolean.TRUE : raw.equals("false") ? Boolean.FALSE : null);
        recorder.define(name, defaultValue, value, value::set);
        return value;
    }

    @Override
    public Supplier<Integer> define(String name, int defaultValue, int min, int max) {
        var value = value(name, defaultValue, raw -> {
            int parsed = Integer.parseInt(raw);
            return parsed < min || parsed > max ? null : parsed;
        });
        recorder.define(name, defaultValue, min, max, value, value::set);
        return value;
    }

    @Override
    public Supplier<Double> define(String name, double defaultValue, double min, double max) {
        var value = value(name, defaultValue, raw -> {
            double parsed = Double.parseDouble(raw);
            return parsed >= min && parsed <= max ? parsed : null;
        });
        recorder.define(name, defaultValue, min, max, value, value::set);
        return value;
    }

    @Override
    public Supplier<String> define(String name, String defaultValue) {
        var value = value(name, defaultValue, Function.identity());
        recorder.define(name, defaultValue, text -> true, value, value::set);
        return value;
    }

    @Override
    public <E extends Enum<E>> Supplier<E> define(String name, E defaultValue) {
        Class<E> type = defaultValue.getDeclaringClass();
        var value = value(name, defaultValue, raw -> Enum.valueOf(type, raw));
        recorder.define(name, defaultValue, value, value::set);
        return value;
    }

    @Override
    public Supplier<String> define(String name, String defaultValue, Predicate<String> valid) {
        var value = value(name, defaultValue, raw -> valid.test(raw) ? raw : null);
        recorder.define(name, defaultValue, valid, value, value::set);
        return value;
    }

    @Override
    public Supplier<List<String>> define(String name, List<String> defaultValue) {
        var value = value(name, List.copyOf(defaultValue), com.itmecasey.barelycore.internal.config.TomlLists::read);
        recorder.define(name, defaultValue, value, value::set);
        return value;
    }

    @Override
    public BarelyCoreConfigs.Builder onChange(Runnable listener) {
        listeners.add(Objects.requireNonNull(listener, "listener"));
        return this;
    }

    @Override
    public void register() {
        if (registered) throw new IllegalStateException("Config " + fileName + " is already registered");
        registered = true;
        REGISTERED.add(this);
        reload();
        recorder.finish(() -> true, this::write);
        if (side == BarelyCoreConfigs.Side.SYNCED) recorder.synced(true, this::own);
    }

    private String text() {
        List<TomlText.Entry> entries = new ArrayList<>(values.size());
        for (Value<?> value : values) {
            entries.add(new TomlText.Entry(value.section, value.name, value.comment, value.current));
        }
        return TomlText.write(entries);
    }

    private boolean set(Map<String, String> raw) {
        boolean complete = true;
        for (Value<?> value : values) complete &= value.load(raw.get(value.path()));
        return complete;
    }

    private void take(Map<String, String> raw) {
        set(raw);
        listeners.forEach(Runnable::run);
    }

    /** Writes the current values, as when a config screen changes one. */
    private void write() {
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(file, text());
            seen = Files.getLastModifiedTime(file);
        } catch (IOException exception) {
            LoggerFactory.getLogger("barelycore").warn("Could not save config {}", file, exception);
        }
        listeners.forEach(Runnable::run);
    }

    /** Reads the file, writing it anew when it is missing or has values that had to be replaced. */
    private void reload() {
        try {
            boolean complete = Files.exists(file) && set(TomlText.read(Files.readString(file)));
            if (!complete) {
                if (!Files.exists(file)) set(Map.of());
                Files.createDirectories(file.getParent());
                Files.writeString(file, text());
            }
            seen = Files.getLastModifiedTime(file);
        } catch (IOException exception) {
            LoggerFactory.getLogger("barelycore").warn("Could not load config {}; using defaults", file, exception);
        }
        listeners.forEach(Runnable::run);
    }
}
