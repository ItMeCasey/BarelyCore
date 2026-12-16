package com.itmecasey.barelycore.internal;

import com.itmecasey.barelycore.api.client.Canvas;
import com.itmecasey.barelycore.api.client.CoreWidget;
import com.itmecasey.barelycore.api.client.TextField;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.function.Consumer;
import net.minecraft.network.chat.Component;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;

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
    protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractWidgetRenderState(graphics, mouseX, mouseY, partialTick);
        place();
        field.extractRenderState(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        inField = isActive() && overField(event.x(), event.y());
        field.setFocused(inField);
        if (inField) {
            place();
            field.mouseClicked(event, doubleClick);
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        return inField ? field.mouseDragged(event, dx, dy) : super.mouseDragged(event, dx, dy);
    }

    @Override
    public void setFocused(boolean focused) {
        super.setFocused(focused);
        // A screen can take the focus away and give it back within one click, so the box follows both ways.
        field.setFocused(focused && inField);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (field.isFocused() && !event.isEscape()) {
            field.keyPressed(event);
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        return field.isFocused() ? field.charTyped(event) : super.charTyped(event);
    }
}
