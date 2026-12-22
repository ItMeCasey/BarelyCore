package com.itmecasey.barelycore.forge.platform;

import net.minecraftforge.eventbus.api.IEventBus;
import com.itmecasey.barelycore.api.config.BarelyCoreConfigs;
import com.itmecasey.barelycore.internal.config.ConfigRecorder;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraftforge.fml.javafmlmod.FMLModContainer;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.config.ModConfigEvent;
import net.minecraftforge.common.ForgeConfigSpec;

/** A BarelyCore config backed by a Forge {@code ForgeConfigSpec}. */
final class ForgeConfigBuilder implements BarelyCoreConfigs.Builder {
    private final ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();
    private final List<Runnable> listeners = new ArrayList<>();
    private final FMLModContainer container;
    private final BarelyCoreConfigs.Side side;
    private final String fileName;
    private final ConfigRecorder recorder;
    private boolean registered;

    ForgeConfigBuilder(FMLModContainer container, BarelyCoreConfigs.Side side, String fileName) {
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
        var value = builder.<String>defineListAllowEmpty(java.util.List.of(name), () -> defaultValue, raw -> raw instanceof String);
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
        if (side == BarelyCoreConfigs.Side.SYNCED) recorder.synced(false, () -> {});
        var bus = ((net.minecraftforge.fml.javafmlmod.FMLModContainer) container).getEventBus();
        bus.addListener((ModConfigEvent.Loading event) -> changed(spec, event.getConfig()));
        bus.addListener((ModConfigEvent.Reloading event) -> changed(spec, event.getConfig()));
        ModConfig.Type type = switch (side) {
            case LOCAL -> ModConfig.Type.COMMON;
            case CLIENT -> ModConfig.Type.CLIENT;
            case SYNCED -> ModConfig.Type.SERVER;
        };
        container.addConfig(new ModConfig(type, spec, container, fileName));
    }

    private void changed(ForgeConfigSpec spec, ModConfig config) {
        if (config.getSpec() == spec) listeners.forEach(Runnable::run);
    }
}
