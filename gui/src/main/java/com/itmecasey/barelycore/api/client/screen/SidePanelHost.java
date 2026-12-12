package com.itmecasey.barelycore.api.client.screen;

import com.itmecasey.barelycore.api.layout.Rect;
import java.util.List;

/** A screen with things outside its main panel. Recipe viewers ask it what to keep clear of and where to drop. */
public interface SidePanelHost {
    /** Areas outside the main panel, in screen pixels. */
    List<Rect> extraAreas();

    default List<GhostTarget> ghostTargets() {
        return List.of();
    }
}
