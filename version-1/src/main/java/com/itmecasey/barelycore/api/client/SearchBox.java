package com.itmecasey.barelycore.api.client;

import java.util.function.Consumer;
import net.minecraft.network.chat.Component;

/** The text field used to search. */
public class SearchBox extends TextField {
    public SearchBox(int x, int y, int width, Consumer<String> changed) {
        super(x, y, width, Component.translatable("gui.barelycore.search"), changed);
    }
}
