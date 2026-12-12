package com.itmecasey.barelycore.dev;

import com.itmecasey.barelycore.api.client.TextField;
import com.itmecasey.barelycore.api.client.widget.ColorPicker;
import com.itmecasey.barelycore.api.client.widget.ConfirmBox;
import com.itmecasey.barelycore.api.client.widget.Dropdown;
import com.itmecasey.barelycore.api.client.widget.NumberStepper;
import com.itmecasey.barelycore.api.client.widget.ProgressBar;
import com.itmecasey.barelycore.api.client.widget.TextButton;
import com.itmecasey.barelycore.api.client.widget.ValueSlider;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/** Development-only page with the form controls. */
final class ShowcaseControls extends ShowcaseBase {
    int amount = 65;
    int count = 4;
    int option;
    int dye = 1;
    boolean deleted;

    TextButton delete;
    ValueSlider slider;
    NumberStepper stepper;
    Dropdown dropdown;
    ColorPicker colors;
    ConfirmBox confirm;
    private ProgressBar across;
    private ProgressBar up;

    ShowcaseControls(Inventory inventory) {
        super(new ShowcaseScreen.EmptyMenu(), inventory, Component.literal("Barely Core"), 176, 214);
    }

    @Override
    protected void initWidgets() {
        int x = panelLeft() + 7;
        int y = panelTop() + 18;
        addRenderableWidget(new TextButton(x, y, 52, Component.literal("Apply"), () -> { }));
        addRenderableWidget(new TextButton(x + 55, y, 52, Component.literal("Cancel"), () -> { }));
        delete = addRenderableWidget(new TextButton(x + 110, y, 52, Component.literal("Delete"),
                () -> confirm.ask(Component.literal("Delete?"), () -> deleted = true)));
        TextField name = addRenderableWidget(new TextField(x, y + 18, 162, Component.literal("Name"), text -> { }));
        name.setValue("Iron farm");
        slider = addRenderableWidget(new ValueSlider(x, y + 38, 162, 0, 100, () -> amount, v -> amount = v,
                Component.literal("Amount")));
        stepper = addRenderableWidget(new NumberStepper(x, y + 56, 60, 0, 64, () -> count, v -> count = v,
                Component.literal("Count")));
        across = addRenderableWidget(new ProgressBar(x, y + 118, 162, 6, Component.literal("Progress")));
        up = addRenderableWidget(new ProgressBar(x + 156, y + 130, 6, 42, Component.literal("Level")));
        colors = addRenderableWidget(new ColorPicker(x, y + 132, () -> dye, v -> dye = v,
                Component.literal("Color")));
        dropdown = addRenderableWidget(new Dropdown(x + 66, y + 56, 96, List.of(Component.literal("Items"),
                Component.literal("Fluids"), Component.literal("Energy")), () -> option, v -> option = v,
                Component.literal("Resource")));
        confirm = addRenderableWidget(new ConfirmBox(panelLeft() + panelWidth() / 2, panelTop() + 100));
    }

    @Override
    protected void updateWidgets() {
        across.update(130, 200);
        up.update(7, 10);
    }
}
