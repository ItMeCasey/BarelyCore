package com.itmecasey.barelycore.compat.emi;

import com.itmecasey.barelycore.api.client.screen.GhostTarget;
import com.itmecasey.barelycore.api.layout.Rect;
import com.itmecasey.barelycore.internal.ViewerDrops;
import dev.emi.emi.api.EmiDragDropHandler;
import dev.emi.emi.api.EmiEntrypoint;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.Bounds;
import net.minecraft.client.gui.screens.Screen;

/** Keeps EMI clear of side panels and lets it drag into filter slots. */
@EmiEntrypoint
public class BarelyCoreEmiPlugin implements EmiPlugin {
    @Override
    public void register(EmiRegistry registry) {
        registry.addGenericExclusionArea((screen, area) -> {
            for (Rect box : ViewerDrops.areas(screen)) {
                area.accept(new Bounds(box.x(), box.y(), box.width(), box.height()));
            }
        });
        registry.addGenericDragDropHandler(new EmiDragDropHandler<Screen>() {
            @Override
            public boolean dropStack(Screen screen, EmiIngredient ingredient, int x, int y) {
                if (ingredient.getEmiStacks().isEmpty()) {
                    return false;
                }
                EmiStack stack = ingredient.getEmiStacks().get(0);
                Object value = stack.getItemStack().isEmpty() ? stack.getKey() : stack.getItemStack();
                for (GhostTarget target : ViewerDrops.targets(screen, value)) {
                    if (target.ghostArea().contains(x, y)) {
                        ViewerDrops.drop(target, value);
                        return true;
                    }
                }
                return false;
            }
        });
    }
}
