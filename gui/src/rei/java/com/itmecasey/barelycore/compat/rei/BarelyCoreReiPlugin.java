package com.itmecasey.barelycore.compat.rei;

import com.itmecasey.barelycore.api.client.screen.CoreContainerScreen;
import com.itmecasey.barelycore.api.client.screen.CoreScreen;
import com.itmecasey.barelycore.api.client.screen.GhostTarget;
import com.itmecasey.barelycore.api.client.screen.SidePanelHost;
import com.itmecasey.barelycore.api.layout.Rect;
import com.itmecasey.barelycore.internal.ViewerDrops;
import java.util.List;
import java.util.stream.Stream;
import me.shedaniel.math.Point;
import me.shedaniel.math.Rectangle;
import me.shedaniel.rei.api.client.gui.drag.DraggableStack;
import me.shedaniel.rei.api.client.gui.drag.DraggableStackVisitor;
import me.shedaniel.rei.api.client.gui.drag.DraggedAcceptorResult;
import me.shedaniel.rei.api.client.gui.drag.DraggingContext;
import me.shedaniel.rei.api.client.plugins.REIClientPlugin;
import me.shedaniel.rei.api.client.registry.screen.ExclusionZones;
import me.shedaniel.rei.api.client.registry.screen.ScreenRegistry;
import net.minecraft.client.gui.screens.Screen;

/** Keeps REI clear of side panels and lets it drag into filter slots. */
public class BarelyCoreReiPlugin implements REIClientPlugin {
    @Override
    @SuppressWarnings({"unchecked", "rawtypes"})
    public void registerExclusionZones(ExclusionZones zones) {
        zones.register((Class) CoreContainerScreen.class, screen -> boxes(screen));
        zones.register((Class) CoreScreen.class, screen -> boxes(screen));
    }

    @Override
    public void registerScreens(ScreenRegistry registry) {
        registry.registerDraggableStackVisitor(new DraggableStackVisitor<Screen>() {
            @Override
            public <R extends Screen> boolean isHandingScreen(R screen) {
                return screen instanceof SidePanelHost;
            }

            @Override
            public DraggedAcceptorResult acceptDraggedStack(DraggingContext<Screen> context, DraggableStack stack) {
                Point at = context.getCurrentPosition();
                if (at != null) {
                    Object value = stack.getStack().getValue();
                    for (GhostTarget target : ViewerDrops.targets(context.getScreen(), value)) {
                        if (target.ghostArea().contains(at.x, at.y)) {
                            ViewerDrops.drop(target, value);
                            return DraggedAcceptorResult.ACCEPTED;
                        }
                    }
                }
                return DraggedAcceptorResult.PASS;
            }

            @Override
            public Stream<BoundsProvider> getDraggableAcceptingBounds(DraggingContext<Screen> context,
                    DraggableStack stack) {
                return ViewerDrops.targets(context.getScreen(), stack.getStack().getValue()).stream()
                        .map(target -> BoundsProvider.ofRectangle(box(target.ghostArea())));
            }
        });
    }

    private static List<Rectangle> boxes(Object screen) {
        return ViewerDrops.areas(screen).stream().map(BarelyCoreReiPlugin::box).toList();
    }

    private static Rectangle box(Rect area) {
        return new Rectangle(area.x(), area.y(), area.width(), area.height());
    }
}
