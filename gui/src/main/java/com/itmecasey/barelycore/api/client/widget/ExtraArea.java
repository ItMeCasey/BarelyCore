package com.itmecasey.barelycore.api.client.widget;

import com.itmecasey.barelycore.api.layout.Rect;
import java.util.List;

/** A widget that lies outside the screen's panel: recipe viewers keep clear of it and clicks in it stay in the screen. */
public interface ExtraArea {
    /** What it covers right now, in screen pixels. */
    List<Rect> areas();
}
