package com.itmecasey.barelycore.neoforge.platform;

import com.itmecasey.barelycore.api.config.BarelyCoreConfigs;
import com.itmecasey.barelycore.internal.config.ConfigRecorder;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.common.ModConfigSpec;

/** A BarelyCore config backed by a NeoForge {@code ModConfigSpec}. */
final class NeoForgeConfigBuilder implements BarelyCoreConfigs.Builder {
    private final ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
    private final List<Runnable> listeners = new ArrayList<>();
    private final ModContainer container;
    private final BarelyCoreConfigs.Side side;
    private final String fileName;
    private final ConfigRecorder recorder;
    private boolean registered;

    NeoForgeConfigBuilder(ModContainer container, BarelyCoreConfigs.Side side, String fileName) {
        this.container = container;
        this.side = side;
        this.fileName = fileName;
        this.recorder = new ConfigRecorder(container.getModId(), fileName);
    }

    @Override
    public BarelyCoreConfigs.Builder comment(String comment) {
        builder.comment(comment);
        recorder.comment(comment);
        return this;
    }

    @Override
    public BarelyCoreConfigs.Builder translation(String key) {
        builder.translation(key);
        recorder.translation(key);
        return this;
    }

    @Override
    public BarelyCoreConfigs.Builder push(String section) {
        builder.push(section);
        recorder.push(section);
        return this;
    }

    @Override
    public BarelyCoreConfigs.Builder pop() {
        builder.pop();
        recorder.pop();
        return this;
    }

    @Override
    public Supplier<Boolean> define(String name, boolean defaultValue) {
        var value = builder.define(name, defaultValue);
        recorder.define(name, defaultValue, value::get, value::set);
        return value::get;
    }

    @Override
    public Supplier<Integer> define(String name, int defaultValue, int min, int max) {
        var value = builder.defineInRange(name, defaultValue, min, max);
        recorder.define(name, defaultValue, min, max, value::get, value::set);
        return value::get;
    }

    @Override
    public Supplier<Double> define(String name, double defaultValue, double min, double max) {
        var value = builder.defineInRange(name, defaultValue, min, max);
        recorder.define(name, defaultValue, min, max, value::get, value::set);
        return value::get;
    }

    @Override
    public Supplier<String> define(String name, String defaultValue) {
        var value = builder.<String>define(name, defaultValue);
        recorder.define(name, defaultValue, text -> true, value::get, value::set);
        return value::get;
    }

    @Override
    public <E extends Enum<E>> Supplier<E> define(String name, E defaultValue) {
        var value = builder.defineEnum(name, defaultValue);
        recorder.define(name, defaultValue, value::get, value::set);
        return value::get;
    }

    @Override
    public Supplier<String> define(String name, String defaultValue, java.util.function.Predicate<String> valid) {
        var value = builder.define(name, defaultValue, raw -> raw instanceof String text && valid.test(text));
        Supplier<String> read = () -> (String) value.get();
        recorder.define(name, defaultValue, valid, read, text -> value.set(text));
        return read;
    }

    @Override
    public Supplier<java.util.List<String>> define(String name, java.util.List<String> defaultValue) {
        var value = builder.<String>defineListAllowEmpty(name, defaultValue, () -> "", raw -> raw instanceof String);
        Supplier<java.util.List<String>> read = () -> java.util.List.copyOf(value.get());
        recorder.define(name, defaultValue, read, list -> value.set(new java.util.ArrayList<>(list)));
        return read;
    }

    @Override
    public BarelyCoreConfigs.Builder onChange(Runnable listener) {
        listeners.add(java.util.Objects.requireNonNull(listener, "listener"));
        return this;
    }

    @Override
    public void register() {
        if (registered) throw new IllegalStateException("Config " + fileName + " is already registered");
        registered = true;
        var spec = builder.build();
        recorder.finish(spec::isLoaded, spec::save);
        if (side == BarelyCoreConfigs.Side.SYNCED) {
            WorldConfigs.add(fileName);
            recorder.synced(true, () -> WorldConfigs.own(fileName));
        }
        var bus = java.util.Objects.requireNonNull(container.getEventBus(), "mod event bus");
        bus.addListener((ModConfigEvent.Loading event) -> changed(spec, event));
        bus.addListener((ModConfigEvent.Reloading event) -> changed(spec, event));
        container.registerConfig(ConfigTypes.of(side), spec, fileName);
    }

    private void changed(ModConfigSpec spec, ModConfigEvent event) {
        if (event.getConfig().getSpec() == spec) listeners.forEach(Runnable::run);
    }
}
