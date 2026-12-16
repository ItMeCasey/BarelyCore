package com.itmecasey.barelycore.internal;

import com.itmecasey.barelycore.api.client.Canvas;
import com.itmecasey.barelycore.api.client.CoreWidget;
import com.itmecasey.barelycore.api.client.TextField;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.function.Consumer;
import net.minecraft.network.chat.Component;
import net.minecraft.client.gui.GuiGraphics;

/** A widget with one text box of its own, which gets the clicks, keys and focus that belong to it. */
public abstract class FieldWidget extends CoreWidget {
    private TextField field;
    private Consumer<String> changed = text -> { };
    private boolean writing;
    private boolean inField;
    private int fieldWidth;

    protected FieldWidget(int x, int y, int width, int height, Component name) {
        super(x, y, width, height, name);
    }

    /** Screen position of the left edge of the box's frame. */
    protected abstract int fieldLeft();

    /** Screen position of the top edge of the box's frame. */
    protected abstract int fieldTop();

    protected final void makeField(int width, Component name, Consumer<String> typed) {
        fieldWidth = width;
        changed = typed;
        field = new TextField(fieldLeft(), fieldTop(), width, name, text -> {
            if (!writing) {
                changed.accept(text);
            }
        });
    }

    /** The text box. */
    public final TextField field() {
        return field;
    }

    /** Puts text in the box without it counting as typed. */
    protected final void setFieldText(String text) {
        writing = true;
        field.setValue(text);
        writing = false;
    }

    private void place() {
        field.setX(fieldLeft() + 5);
        field.setY(fieldTop() + 3);
    }

    private boolean overField(double x, double y) {
        return x >= fieldLeft() && x < fieldLeft() + fieldWidth && y >= fieldTop() && y < fieldTop() + 14;
    }

    @Override
    protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderWidget(graphics, mouseX, mouseY, partialTick);
        place();
        field.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        inField = active && visible && overField(mouseX, mouseY);
        field.setFocused(inField);
        if (inField) {
            place();
            field.mouseClicked(mouseX, mouseY, button);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dx, double dy) {
        return inField ? field.mouseDragged(mouseX, mouseY, button, dx, dy)
                : super.mouseDragged(mouseX, mouseY, button, dx, dy);
    }

    @Override
    public void setFocused(boolean focused) {
        super.setFocused(focused);
        // A screen can take the focus away and give it back within one click, so the box follows both ways.
        field.setFocused(focused && inField);
    }

    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        if (field.isFocused() && key != InputConstants.KEY_ESCAPE) {
            field.keyPressed(key, scanCode, modifiers);
            return true;
        }
        return super.keyPressed(key, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(char typed, int modifiers) {
        return field.isFocused() ? field.charTyped(typed, modifiers) : super.charTyped(typed, modifiers);
    }
}
