package com.itmecasey.barelycore.api.client.placement;

import com.itmecasey.barelycore.api.client.BarelyCoreClient;
import com.itmecasey.barelycore.api.network.BarelyCorePayloads;
import com.itmecasey.barelycore.api.placement.PlacementPreviewMode;
import com.itmecasey.barelycore.api.placement.PlacementPreviewStyle;
import com.itmecasey.barelycore.api.placement.PlacementRotationPayload;
import com.itmecasey.barelycore.api.placement.PlacementRotationState;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.CollisionContext;

/**
 * Reusable block placement preview and rotation API for MC 1.20.1.
 */
public final class PlacementPreviews {
    private static final Map<Supplier<? extends Block>, Provider> SUPPLIERS = new ConcurrentHashMap<>();
    private static final Map<Block, Provider> RESOLVED = new ConcurrentHashMap<>();
    private static final AtomicBoolean INSTALLED = new AtomicBoolean();

    private PlacementPreviews() {}

    public record Context(Level level, Player player, ItemStack stack, BlockPos pos, Direction clickedFace,
                          int rotationTurns) {}

    public record Spec(BlockPos pos, BlockState state, List<AABB> boxes, Direction facing,
                       Direction arrowDirection, PlacementPreviewStyle style) {
        public Spec {
            pos = Objects.requireNonNull(pos, "pos").immutable();
            boxes = List.copyOf(Objects.requireNonNull(boxes, "boxes"));
            facing = Objects.requireNonNull(facing, "facing");
            style = Objects.requireNonNull(style, "style");
        }

        public Spec(BlockPos pos, BlockState state, List<AABB> boxes, Direction facing, PlacementPreviewStyle style) {
            this(pos, state, boxes, facing, facing, style);
        }

        public Spec(BlockPos pos, List<AABB> boxes, Direction facing, PlacementPreviewStyle style) {
            this(pos, null, boxes, facing, facing, style);
        }
    }

    @FunctionalInterface
    public interface Provider {
        Spec resolve(Context context);
    }

    public static void registerBlock(Supplier<? extends Block> block, Provider provider) {
        SUPPLIERS.put(Objects.requireNonNull(block, "block"), Objects.requireNonNull(provider, "provider"));
    }

    public static void registerHorizontal(Supplier<? extends Block> block, PlacementPreviewStyle style,
                                          BiFunction<BlockState, Direction, BlockState> withFacing) {
        registerHorizontal(block, style, withFacing, Function.identity());
    }

    public static void registerHorizontal(Supplier<? extends Block> block, PlacementPreviewStyle style,
                                          BiFunction<BlockState, Direction, BlockState> withFacing,
                                          Function<Direction, Direction> arrowDirectionProvider) {
        Objects.requireNonNull(block, "block");
        Objects.requireNonNull(style, "style");
        Objects.requireNonNull(withFacing, "withFacing");
        Objects.requireNonNull(arrowDirectionProvider, "arrowDirectionProvider");
        registerBlock(block, ctx -> {
            Direction base = ctx.clickedFace().getAxis().isHorizontal()
                    ? ctx.clickedFace()
                    : ctx.player().getDirection().getOpposite();
            Direction facing = applyRotation(base, ctx.rotationTurns());
            BlockState state = withFacing.apply(block.get().defaultBlockState(), facing);
            if (state == null) {
                return null;
            }
            List<AABB> boxes = state.getShape(ctx.level(), ctx.pos(), CollisionContext.of(ctx.player())).toAabbs();
            return boxes.isEmpty() ? null : new Spec(ctx.pos(), state, boxes, facing,
                    arrowDirectionProvider.apply(facing), style);
        });
    }

    public static void unregister(Block block) {
        if (block != null) {
            RESOLVED.remove(block);
            SUPPLIERS.entrySet().removeIf(e -> e.getKey().get() == block);
        }
    }

    public static Direction applyRotation(Direction base, int turns) {
        if (base == null || !base.getAxis().isHorizontal()) {
            return base;
        }
        return Direction.from2DDataValue(PlacementRotationState.rotateHorizontalIndex(base.get2DDataValue(), turns));
    }

    public static void installClient() {
        if (!INSTALLED.compareAndSet(false, true)) {
            return;
        }
        KeyMapping rotateCw = new KeyMapping("key.barelycore.placement_rotate_cw", InputConstants.KEY_R, KeyMapping.CATEGORY_MISC);
        KeyMapping rotateCcw = new KeyMapping("key.barelycore.placement_rotate_ccw", InputConstants.UNKNOWN.getValue(), KeyMapping.CATEGORY_MISC);
        KeyMapping toggleMode = new KeyMapping("key.barelycore.placement_preview_mode", InputConstants.UNKNOWN.getValue(), KeyMapping.CATEGORY_MISC);

        BarelyCoreClient.keyMapping(rotateCw, mc -> {
            if (mc.player != null && findHeldProvider(mc.player) != null) {
                stepAndSync(mc.player.isShiftKeyDown() ? 3 : 1);
            }
        });
        BarelyCoreClient.keyMapping(rotateCcw, mc -> {
            if (mc.player != null && findHeldProvider(mc.player) != null) {
                stepAndSync(3);
            }
        });
        BarelyCoreClient.keyMapping(toggleMode, mc -> {
            PlacementPreviewMode cur = PlacementRotationState.globalModeOverride();
            PlacementRotationState.setGlobalModeOverride(cur == PlacementPreviewMode.OUTLINE
                    ? PlacementPreviewMode.TRANSLUCENT_GHOST : PlacementPreviewMode.OUTLINE);
        });
    }

    public static int stepAndSync(int delta) {
        int next = PlacementRotationState.stepClient(delta);
        if (Minecraft.getInstance().getConnection() != null) {
            BarelyCorePayloads.sendToServer(new PlacementRotationPayload(next));
        }
        return next;
    }

    public static Spec capture() {
        if (SUPPLIERS.isEmpty() && RESOLVED.isEmpty()) {
            return null;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.player.isSpectator()
                || !mc.isWindowActive() || !mc.mouseHandler.isMouseGrabbed()) {
            return null;
        }
        HeldEntry held = findHeldProvider(mc.player);
        if (held == null || !(mc.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) {
            return null;
        }
        Direction face = hit.getDirection();
        BlockPos pos = hit.getBlockPos().relative(face);
        if (!mc.player.mayUseItemAt(pos, face, held.stack())) {
            return null;
        }
        return held.provider().resolve(new Context(mc.level, mc.player, held.stack(), pos, face,
                PlacementRotationState.clientRotation()));
    }

    private static HeldEntry findHeldProvider(Player player) {
        ItemStack main = player.getMainHandItem();
        if (main.getItem() instanceof BlockItem bi) {
            Provider p = lookup(bi.getBlock());
            if (p != null) return new HeldEntry(main, p);
        }
        if (main.isEmpty()) {
            ItemStack off = player.getOffhandItem();
            if (off.getItem() instanceof BlockItem bi) {
                Provider p = lookup(bi.getBlock());
                if (p != null) return new HeldEntry(off, p);
            }
        }
        return null;
    }

    private static Provider lookup(Block block) {
        if (RESOLVED.size() != SUPPLIERS.size()) {
            SUPPLIERS.forEach((sup, prov) -> {
                Block b = sup.get();
                if (b != null) RESOLVED.putIfAbsent(b, prov);
            });
        }
        return RESOLVED.get(block);
    }

    private record HeldEntry(ItemStack stack, Provider provider) {}
}
