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
 * Reusable block placement preview and rotation API (supports both translucent ghost boxes and crisp wireframe
 * outlines, bright directional facing arrow, changeable Minecraft keybinds, and server-synced rotation offset).
 */
public final class PlacementPreviews {
    private static final Map<Supplier<? extends Block>, Provider> SUPPLIERS = new ConcurrentHashMap<>();
    private static final Map<Block, Provider> RESOLVED = new ConcurrentHashMap<>();
    private static final AtomicBoolean INSTALLED = new AtomicBoolean();

    private static KeyMapping rotateCwKey;
    private static KeyMapping rotateCcwKey;
    private static KeyMapping toggleModeKey;

    private PlacementPreviews() {}

    /** Input context passed to a mod's {@link Provider} when computing a placement preview. */
    public record Context(Level level, Player player, ItemStack stack, BlockPos pos, Direction clickedFace,
                          int rotationTurns) {}

    /**
     * Computed preview geometry and visual styling for one frame.
     *
     * @param pos            world position where the preview renders
     * @param state          optional {@link BlockState} whose actual textured model renders dimmed/translucent in
     *                       {@link PlacementPreviewMode#TRANSLUCENT_GHOST} mode (falls back to {@code boxes} if null)
     * @param boxes          outline / fallback boxes (typically from the state's {@code VoxelShape})
     * @param facing         resolved placement facing direction
     * @param arrowDirection direction the preview arrow points (defaults to {@code facing}; {@code null} hides arrow)
     * @param style          visual mode and colors
     */
    public record Spec(BlockPos pos, BlockState state, List<AABB> boxes, Direction facing,
                       Direction arrowDirection, PlacementPreviewStyle style) {
        public Spec {
            pos = Objects.requireNonNull(pos, "pos").immutable();
            boxes = List.copyOf(Objects.requireNonNull(boxes, "boxes"));
            facing = Objects.requireNonNull(facing, "facing");
            style = Objects.requireNonNull(style, "style");
        }

        /** Convenience constructor that defaults {@code arrowDirection} to {@code facing}. */
        public Spec(BlockPos pos, BlockState state, List<AABB> boxes, Direction facing, PlacementPreviewStyle style) {
            this(pos, state, boxes, facing, facing, style);
        }

        /** Convenience constructor for box-only custom previews (no {@link BlockState} model). */
        public Spec(BlockPos pos, List<AABB> boxes, Direction facing, PlacementPreviewStyle style) {
            this(pos, null, boxes, facing, facing, style);
        }
    }

    /** Supplies the placement preview spec (or {@code null} to hide) for a held block. */
    @FunctionalInterface
    public interface Provider {
        Spec resolve(Context context);
    }

    /** Registers a custom preview provider for a block. */
    public static void registerBlock(Supplier<? extends Block> block, Provider provider) {
        Objects.requireNonNull(block, "block");
        Objects.requireNonNull(provider, "provider");
        SUPPLIERS.put(block, provider);
    }

    /**
     * Registers a horizontal-facing block with real textured model ghost rendering, automatic {@code VoxelShape}
     * outline extraction, rotation offset, and the arrow pointing toward {@code facing}.
     */
    public static void registerHorizontal(Supplier<? extends Block> block, PlacementPreviewStyle style,
                                          BiFunction<BlockState, Direction, BlockState> withFacing) {
        registerHorizontal(block, style, withFacing, Function.identity());
    }

    /**
     * Registers a horizontal-facing block with a customizable arrow direction provider.
     * Return {@code null} from {@code arrowDirectionProvider} to hide the arrow.
     */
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
            Direction arrowDir = arrowDirectionProvider.apply(facing);
            return boxes.isEmpty() ? null : new Spec(ctx.pos(), state, boxes, facing, arrowDir, style);
        });
    }

    /** Removes a previously registered block preview. */
    public static void unregister(Block block) {
        if (block != null) {
            RESOLVED.remove(block);
            SUPPLIERS.entrySet().removeIf(e -> e.getKey().get() == block);
        }
    }

    /** Applies a quarter-turn clockwise offset ({@code 0..3}) to a horizontal direction. */
    public static Direction applyRotation(Direction base, int turns) {
        if (base == null || !base.getAxis().isHorizontal()) {
            return base;
        }
        return Direction.from2DDataValue(PlacementRotationState.rotateHorizontalIndex(base.get2DDataValue(), turns));
    }

    /** Registers the changeable rotation and preview-mode keybinds once. Safe to call repeatedly. */
    public static void installClient() {
        if (!INSTALLED.compareAndSet(false, true)) {
            return;
        }
        rotateCwKey = new KeyMapping("key.barelycore.placement_rotate_cw", InputConstants.KEY_R, KeyMapping.Category.MISC);
        rotateCcwKey = new KeyMapping("key.barelycore.placement_rotate_ccw", InputConstants.UNKNOWN.getValue(), KeyMapping.Category.MISC);
        toggleModeKey = new KeyMapping("key.barelycore.placement_preview_mode", InputConstants.UNKNOWN.getValue(), KeyMapping.Category.MISC);

        BarelyCoreClient.keyMapping(rotateCwKey, mc -> {
            if (mc.player == null || findHeldProvider(mc.player) == null) {
                return;
            }
            stepAndSync(mc.player.isShiftKeyDown() ? 3 : 1);
        });
        BarelyCoreClient.keyMapping(rotateCcwKey, mc -> {
            if (mc.player == null || findHeldProvider(mc.player) == null) {
                return;
            }
            stepAndSync(3);
        });
        BarelyCoreClient.keyMapping(toggleModeKey, mc -> {
            PlacementPreviewMode cur = PlacementRotationState.globalModeOverride();
            PlacementPreviewMode next = (cur == PlacementPreviewMode.OUTLINE)
                    ? PlacementPreviewMode.TRANSLUCENT_GHOST
                    : PlacementPreviewMode.OUTLINE;
            PlacementRotationState.setGlobalModeOverride(next);
        });
    }

    /** Advances the client rotation offset and syncs it to the connected server. */
    public static int stepAndSync(int delta) {
        int next = PlacementRotationState.stepClient(delta);
        if (Minecraft.getInstance().getConnection() != null) {
            BarelyCorePayloads.sendToServer(new PlacementRotationPayload(next));
        }
        return next;
    }

    /** Captures the active placement preview spec for the current frame, or {@code null} if none should draw. */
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
        if (held == null) {
            return null;
        }
        if (!(mc.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) {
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
            if (p != null) {
                return new HeldEntry(main, p);
            }
        }
        if (main.isEmpty()) {
            ItemStack off = player.getOffhandItem();
            if (off.getItem() instanceof BlockItem bi) {
                Provider p = lookup(bi.getBlock());
                if (p != null) {
                    return new HeldEntry(off, p);
                }
            }
        }
        return null;
    }

    private static Provider lookup(Block block) {
        if (RESOLVED.size() != SUPPLIERS.size()) {
            SUPPLIERS.forEach((sup, prov) -> {
                Block b = sup.get();
                if (b != null) {
                    RESOLVED.putIfAbsent(b, prov);
                }
            });
        }
        return RESOLVED.get(block);
    }

    private record HeldEntry(ItemStack stack, Provider provider) {}
}
