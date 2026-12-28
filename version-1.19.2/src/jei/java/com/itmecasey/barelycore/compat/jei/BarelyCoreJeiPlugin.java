package com.itmecasey.barelycore.compat.jei;

import com.itmecasey.barelycore.api.client.screen.CoreContainerScreen;
import com.itmecasey.barelycore.api.client.screen.CoreScreen;
import com.itmecasey.barelycore.api.client.screen.GhostTarget;
import com.itmecasey.barelycore.api.layout.Rect;
import com.itmecasey.barelycore.api.viewer.BarelyCoreViewers;
import com.itmecasey.barelycore.api.viewer.ViewerInfo;
import com.itmecasey.barelycore.internal.ViewerDrops;
import com.itmecasey.barelycore.internal.ViewerIds;
import java.util.ArrayList;
import java.util.List;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.handlers.IGhostIngredientHandler;
import mezz.jei.api.gui.handlers.IGuiContainerHandler;
import mezz.jei.api.ingredients.ITypedIngredient;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.core.Registry;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/** Keeps JEI (and BEI, which runs JEI plugins) clear of side panels and lets it drag into filter slots. */
@JeiPlugin
public class BarelyCoreJeiPlugin implements IModPlugin {
    @Override
    public net.minecraft.resources.ResourceLocation getPluginUid() {
        return ViewerIds.plugin();
    }

    @Override
    @SuppressWarnings({"unchecked", "rawtypes"})
    public void registerGuiHandlers(IGuiHandlerRegistration registration) {
        registration.addGenericGuiContainerHandler((Class) CoreContainerScreen.class, new IGuiContainerHandler() {
            @Override
            public List getGuiExtraAreas(net.minecraft.client.gui.screens.inventory.AbstractContainerScreen screen) {
                List<Rect2i> areas = new ArrayList<>();
                for (Rect area : ViewerDrops.areas(screen)) {
                    areas.add(box(area));
                }
                return areas;
            }
        });
        registration.addGhostIngredientHandler((Class) CoreContainerScreen.class, new Drag());
        registration.addGhostIngredientHandler((Class) CoreScreen.class, new Drag());
    }

    // BuiltInRegistries does not exist on 1.19.2; Registry is shared by Forge and Fabric here.
    @Override
    @SuppressWarnings("deprecation")
    public void registerRecipes(IRecipeRegistration registration) {
        for (ViewerInfo info : BarelyCoreViewers.infos()) {
            Component[] text = info.descriptionKeys().stream().map(Component::translatable).toArray(Component[]::new);
            for (String rawId : info.targetIds()) {
                ResourceLocation id = ResourceLocation.tryParse(rawId);
                if (id == null) {
                    continue;
                }
                Registry.ITEM.getOptional(id).ifPresent(item -> {
                    ItemStack stack = new ItemStack(item);
                    if (!stack.isEmpty()) {
                        registration.addIngredientInfo(stack, VanillaTypes.ITEM_STACK, text);
                    }
                });
            }
        }
    }

    private static Rect2i box(Rect area) {
        return new Rect2i(area.x(), area.y(), area.width(), area.height());
    }

    private static final class Drag implements IGhostIngredientHandler<Screen> {
        @Override
        public <I> List<Target<I>> getTargetsTyped(Screen screen, ITypedIngredient<I> ingredient, boolean doStart) {
            List<Target<I>> targets = new ArrayList<>();
            for (GhostTarget target : ViewerDrops.targets(screen, ingredient.getIngredient())) {
                targets.add(new Target<I>() {
                    @Override
                    public Rect2i getArea() {
                        return box(target.ghostArea());
                    }

                    @Override
                    public void accept(I dropped) {
                        ViewerDrops.drop(target, dropped);
                    }
                });
            }
            return targets;
        }

        /** The older form of the call, which JEI 11 still requires. */
        @Override @SuppressWarnings("deprecation")
        public <I> List<Target<I>> getTargets(Screen screen, I ingredient, boolean doStart) {
            List<Target<I>> targets = new ArrayList<>();
            for (GhostTarget target : ViewerDrops.targets(screen, ingredient)) {
                targets.add(new Target<I>() {
                    @Override
                    public Rect2i getArea() {
                        return box(target.ghostArea());
                    }

                    @Override
                    public void accept(I dropped) {
                        ViewerDrops.drop(target, dropped);
                    }
                });
            }
            return targets;
        }

        @Override
        public void onComplete() {
        }
    }
}
