package com.itmecasey.barelycore.api.client.widget;

import com.itmecasey.barelycore.api.client.Canvas;
import com.itmecasey.barelycore.api.client.CoreWidget;
import com.itmecasey.barelycore.api.client.MouseKey;
import com.itmecasey.barelycore.api.client.Panels;
import com.itmecasey.barelycore.api.layout.Rect;
import com.itmecasey.barelycore.api.theme.Theme.Color;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

/** A yes or no question over the screen. Add it last, then call {@link #ask}. */
public class ConfirmBox extends CoreWidget implements Popup {
    private static final int WIDTH = 120;
    private static final int HEIGHT = 40;
    private static final int BUTTON = 40;

    private int left;
    private int top;
    private Component question = Component.empty();
    private Runnable yes;

    public ConfirmBox(int centerX, int centerY) {
        super(centerX, centerY, 0, 0, Component.empty());
        this.left = centerX - WIDTH / 2;
        this.top = centerY - HEIGHT / 2;
    }

    @Override
    public void setX(int x) {
        left += x - getX();
        super.setX(x);
    }

    @Override
    public void setY(int y) {
        top += y - getY();
        super.setY(y);
    }

    public void ask(Component text, Runnable onYes) {
        question = text;
        yes = onYes;
        setMessage(text);
    }

    public Rect yesButton() {
        return new Rect(left + 16, top + 22, BUTTON, 12);
    }

    public Rect noButton() {
        return new Rect(left + WIDTH - 16 - BUTTON, top + 22, BUTTON, 12);
    }

    @Override
    public boolean isOpen() {
        return yes != null;
    }

    @Override
    public void close() {
        yes = null;
    }

    @Override
    protected void draw(Canvas canvas, int mouseX, int mouseY, float partialTick) {
        // Everything it shows is drawn as a popup.
    }

    @Override
    public void drawPopup(Canvas canvas, int mouseX, int mouseY) {
        canvas.fill(0, 0, 4096, 4096, 0x90000000);
        Panels.panel(canvas, left, top, WIDTH, HEIGHT);
        canvas.text(question, left + (WIDTH - canvas.textWidth(question) + 1) / 2, top + 8, canvas.color(Color.TEXT));
        button(canvas, yesButton(), CommonComponents.GUI_YES, mouseX, mouseY);
        button(canvas, noButton(), CommonComponents.GUI_NO, mouseX, mouseY);
    }

    private static void button(Canvas canvas, Rect box, Component name, int mouseX, int mouseY) {
        Panels.button(canvas, box.x(), box.y(), box.width(), box.height(), box.contains(mouseX, mouseY), false);
        canvas.text(name, box.x() + (box.width() - canvas.textWidth(name) + 1) / 2, box.y() + 2,
                canvas.color(Color.TEXT));
    }

    @Override
    public void clickPopup(double x, double y, MouseKey key) {
        if (key != MouseKey.LEFT) {
            return;
        }
        if (yesButton().contains(x, y)) {
            Runnable run = yes;
            close();
            run.run();
        } else if (noButton().contains(x, y)) {
            close();
        }
    }
}
