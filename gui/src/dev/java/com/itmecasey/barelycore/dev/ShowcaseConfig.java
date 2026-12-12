package com.itmecasey.barelycore.dev;

import com.itmecasey.barelycore.api.client.screen.CoreScreen;
import com.itmecasey.barelycore.api.client.widget.CheckBox;
import com.itmecasey.barelycore.api.client.widget.Divider;
import com.itmecasey.barelycore.api.client.widget.SectionHeader;
import com.itmecasey.barelycore.api.client.widget.SlideSwitch;
import com.itmecasey.barelycore.api.client.widget.TextButton;
import com.itmecasey.barelycore.api.client.widget.ValueSlider;
import net.minecraft.network.chat.Component;

/** Development-only settings screen with no inventory. */
final class ShowcaseConfig extends CoreScreen {
    boolean sounds = true;
    boolean particles;
    int range = 8;
    int done;

    CheckBox box;
    TextButton button;

    ShowcaseConfig() {
        super(Component.literal("Barely Core"), 150, 112);
    }

    @Override
    protected void initWidgets() {
        int x = panelLeft() + 8;
        int y = panelTop() + 20;
        addRenderableWidget(new SectionHeader(x, y, 134, Component.literal("General")));
        box = addRenderableWidget(new CheckBox(x, y + 12, () -> sounds, () -> sounds = !sounds,
                Component.literal("Sounds")));
        addRenderableWidget(new SlideSwitch(x, y + 27, () -> particles, () -> particles = !particles,
                Component.literal("Particles")));
        addRenderableWidget(new Divider(x, y + 45, 134));
        addRenderableWidget(new ValueSlider(x, y + 52, 134, 1, 16, () -> range, v -> range = v,
                Component.literal("Range")));
        button = addRenderableWidget(new TextButton(x + 41, y + 72, 52, Component.literal("Done"), () -> done++));
    }
}
