package com.itmecasey.barelycore.forge.platform;

import net.minecraftforge.eventbus.api.IEventBus;
import com.itmecasey.barelycore.api.config.BarelyCoreConfigs;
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
    private boolean registered;

    ForgeConfigBuilder(FMLModContainer container, BarelyCoreConfigs.Side side, String fileName) {
        this.container = container;
        this.side = side;
        this.fileName = fileName;
    }

    @Override
    public BarelyCoreConfigs.Builder comment(String comment) {
        builder.comment(comment);
        return this;
    }

    @Override
    public BarelyCoreConfigs.Builder translation(String key) {
        builder.translation(key);
        return this;
    }

    @Override
    public BarelyCoreConfigs.Builder push(String section) {
        builder.push(section);
        return this;
    }

    @Override
    public BarelyCoreConfigs.Builder pop() {
        builder.pop();
        return this;
    }

    @Override
    public Supplier<Boolean> define(String name, boolean defaultValue) {
        var value = builder.define(name, defaultValue);
        return value::get;
    }

    @Override
    public Supplier<Integer> define(String name, int defaultValue, int min, int max) {
        var value = builder.defineInRange(name, defaultValue, min, max);
        return value::get;
    }

    @Override
    public Supplier<Double> define(String name, double defaultValue, double min, double max) {
        var value = builder.defineInRange(name, defaultValue, min, max);
        return value::get;
    }

    @Override
    public Supplier<String> define(String name, String defaultValue) {
        var value = builder.<String>define(name, defaultValue);
        return value::get;
    }

    @Override
    public <E extends Enum<E>> Supplier<E> define(String name, E defaultValue) {
        var value = builder.defineEnum(name, defaultValue);
        return value::get;
    }

    @Override
    public Supplier<String> define(String name, String defaultValue, java.util.function.Predicate<String> valid) {
        var value = builder.define(name, defaultValue, raw -> raw instanceof String text && valid.test(text));
        return () -> (String) value.get();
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
