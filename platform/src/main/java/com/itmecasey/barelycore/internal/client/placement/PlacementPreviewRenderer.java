package com.itmecasey.barelycore.internal.client.placement;

import com.itmecasey.barelycore.api.client.placement.PlacementPreviews;
import com.itmecasey.barelycore.api.placement.ModelOutlineEdges;
import com.itmecasey.barelycore.api.placement.PlacementPreviewMode;
import com.itmecasey.barelycore.api.placement.PlacementPreviewStyle;
import com.itmecasey.barelycore.api.placement.PlacementRotationState;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.QuadInstance;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/**
 * Renders the active {@link PlacementPreviews} spec through MC 26.x's {@link SubmitNodeCollector}
 * (invoked by NeoForge {@code SubmitCustomGeometryEvent}, Fabric {@code LevelRenderEvents.COLLECT_SUBMITS},
 * and Forge {@code LevelRendererMixin}).
 *
 * <p>In {@link PlacementPreviewMode#TRANSLUCENT_GHOST} mode, renders an actual dimmed/translucent version of
 * the rotated textured {@link BlockState} model (falling back to boxes only when no state is supplied).
 * In {@link PlacementPreviewMode#OUTLINE} mode, renders crisp wireframe outlines of the model shape.
 * Draws the directional arrow along {@code spec.arrowDirection()} when non-null.</p>
 */
public final class PlacementPreviewRenderer {
    private static final int FULL_BRIGHT = 0x00F000F0;
    private static final Direction[] CULL_DIRECTIONS = {
            Direction.DOWN, Direction.UP, Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST, null
    };
    private static final java.util.Map<List<AABB>, List<ModelOutlineEdges.Edge>> SILHOUETTE_CACHE =
            new java.util.LinkedHashMap<>(16, 0.75f, true) {
                @Override
                protected boolean removeEldestEntry(java.util.Map.Entry<List<AABB>, List<ModelOutlineEdges.Edge>> eldest) {
                    return size() > 64;
                }
            };
    private static final List<BlockStateModelPart> SCRATCH_PARTS = new ArrayList<>();
    private static final RandomSource SCRATCH_RANDOM = RandomSource.create(42L);
    private static final QuadInstance SCRATCH_QUAD = new QuadInstance();

    private PlacementPreviewRenderer() {}

    public static void render(PoseStack poses, SubmitNodeCollector collector, Vec3 camPos) {
        PlacementPreviews.Spec spec = PlacementPreviews.capture();
        if (spec == null || spec.boxes().isEmpty()) {
            return;
        }
        PlacementPreviewStyle style = spec.style();
        PlacementPreviewMode mode = PlacementRotationState.effectiveMode(style.mode());
        BlockPos pos = spec.pos();
        double maxY = 0.0;
        for (AABB b : spec.boxes()) {
            if (b.maxY > maxY) {
                maxY = b.maxY;
            }
        }
        float arrowY = (float) maxY + 0.03f;
        Direction arrowDir = spec.arrowDirection();

        poses.pushPose();
        poses.translate(pos.getX() - camPos.x, pos.getY() - camPos.y, pos.getZ() - camPos.z);

        if (mode == PlacementPreviewMode.TRANSLUCENT_GHOST) {
            BlockState state = spec.state();
            if (state != null) {
                renderGhostBlockModel(poses, collector, state, style.fillColorArgb());
            } else {
                int fill = style.fillColorArgb();
                collector.submitCustomGeometry(poses, RenderTypes.lightning(), (pose, vc) -> {
                    Matrix4f mat = pose.pose();
                    int fa = (fill >>> 24) & 0xFF;
                    int fr = (fill >>> 16) & 0xFF;
                    int fg = (fill >>> 8) & 0xFF;
                    int fb = fill & 0xFF;
                    for (AABB box : spec.boxes()) {
                        drawBox(vc, mat, box, fr, fg, fb, fa);
                    }
                });
            }
        } else {
            int line = style.lineColorArgb();
            float width = style.lineWidth();
            List<ModelOutlineEdges.Edge> edges = computeSilhouette(spec.boxes());
            collector.submitCustomGeometry(poses, RenderTypes.lines(), (pose, vc) -> {
                int la = (line >>> 24) & 0xFF;
                int lr = (line >>> 16) & 0xFF;
                int lg = (line >>> 8) & 0xFF;
                int lb = line & 0xFF;
                drawEdges(vc, pose, edges, lr, lg, lb, la, width);
            });
        }

        if (style.showArrow() && arrowDir != null) {
            int arrow = style.arrowColorArgb();
            collector.submitCustomGeometry(poses, RenderTypes.lightning(), (pose, vc) ->
                    drawArrow(vc, pose.pose(), arrowDir, arrowY, arrow));
        }

        poses.popPose();
    }

    private static List<ModelOutlineEdges.Edge> computeSilhouette(List<AABB> aabbs) {
        List<ModelOutlineEdges.Edge> cached = SILHOUETTE_CACHE.get(aabbs);
        if (cached != null) {
            return cached;
        }
        List<ModelOutlineEdges.Box> boxes = new ArrayList<>(aabbs.size());
        for (AABB b : aabbs) {
            boxes.add(new ModelOutlineEdges.Box(b.minX, b.minY, b.minZ, b.maxX, b.maxY, b.maxZ));
        }
        List<ModelOutlineEdges.Edge> edges = ModelOutlineEdges.silhouette(boxes);
        SILHOUETTE_CACHE.put(aabbs, edges);
        return edges;
    }

    @SuppressWarnings("deprecation") // Only cross-loader vanilla BlockStateModelPart.getQuads(Direction) method in 26.3
    private static void renderGhostBlockModel(PoseStack poses, SubmitNodeCollector collector,
                                              BlockState state, int tintArgb) {
        BlockStateModel model = Minecraft.getInstance().getModelManager().getBlockStateModelSet().get(state);
        if (model == null) {
            return;
        }
        SCRATCH_PARTS.clear();
        SCRATCH_RANDOM.setSeed(42L);
        model.collectParts(SCRATCH_RANDOM, SCRATCH_PARTS);
        if (SCRATCH_PARTS.isEmpty()) {
            return;
        }
        final List<BlockStateModelPart> parts = SCRATCH_PARTS;
        SCRATCH_QUAD.setColor(tintArgb);
        SCRATCH_QUAD.setLightCoords(FULL_BRIGHT);
        SCRATCH_QUAD.setOverlayCoords(OverlayTexture.NO_OVERLAY);

        collector.submitCustomGeometry(poses, RenderTypes.entityTranslucent(TextureAtlas.LOCATION_BLOCKS), (pose, vc) -> {
            for (int p = 0; p < parts.size(); p++) {
                BlockStateModelPart part = parts.get(p);
                for (Direction dir : CULL_DIRECTIONS) {
                    List<BakedQuad> quads = part.getQuads(dir);
                    for (int i = 0; i < quads.size(); i++) {
                        vc.putBakedQuad(pose, quads.get(i), SCRATCH_QUAD);
                    }
                }
            }
        });
    }

    private static void drawArrow(VertexConsumer vc, Matrix4f mat, Direction forward, float y, int argb) {
        int a = (argb >>> 24) & 0xFF;
        int r = (argb >>> 16) & 0xFF;
        int g = (argb >>> 8) & 0xFF;
        int b = argb & 0xFF;
        Direction side = forward.getAxis().isHorizontal() ? forward.getClockWise() : Direction.EAST;
        arrowQuad(vc, mat, forward, side, y, -0.32f, 0.06f, 0.06f, 0.06f, r, g, b, a);
        arrowQuad(vc, mat, forward, side, y, 0.06f, 0.18f, 0.36f, 0.0f, r, g, b, a);
    }

    private static void arrowQuad(VertexConsumer vc, Matrix4f mat, Direction forward, Direction side, float y,
                                  float from, float fromHalf, float to, float toHalf,
                                  int r, int g, int b, int a) {
        float[][] corners = {{from, -fromHalf}, {to, -toHalf}, {to, toHalf}, {from, fromHalf}};
        for (float[] c : corners) {
            vc.addVertex(mat,
                    0.5f + forward.getStepX() * c[0] + side.getStepX() * c[1],
                    y,
                    0.5f + forward.getStepZ() * c[0] + side.getStepZ() * c[1])
                    .setColor(r, g, b, a);
        }
        for (int i = corners.length - 1; i >= 0; i--) {
            float[] c = corners[i];
            vc.addVertex(mat,
                    0.5f + forward.getStepX() * c[0] + side.getStepX() * c[1],
                    y,
                    0.5f + forward.getStepZ() * c[0] + side.getStepZ() * c[1])
                    .setColor(r, g, b, a);
        }
    }

    private static void drawBox(VertexConsumer vc, Matrix4f mat, AABB b, int r, int g, int bl, int a) {
        float x0 = (float) b.minX, y0 = (float) b.minY, z0 = (float) b.minZ;
        float x1 = (float) b.maxX, y1 = (float) b.maxY, z1 = (float) b.maxZ;
        quad(vc, mat, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, r, g, bl, a);
        quad(vc, mat, x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, r, g, bl, a);
        quad(vc, mat, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, r, g, bl, a);
        quad(vc, mat, x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, r, g, bl, a);
        quad(vc, mat, x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0, r, g, bl, a);
        quad(vc, mat, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, r, g, bl, a);
    }

    private static void drawEdges(VertexConsumer vc, PoseStack.Pose pose, List<ModelOutlineEdges.Edge> edges,
                                  int r, int g, int bl, int a, float width) {
        for (int i = 0; i < edges.size(); i++) {
            ModelOutlineEdges.Edge e = edges.get(i);
            float nx = e.x1() - e.x0();
            float ny = e.y1() - e.y0();
            float nz = e.z1() - e.z0();
            float len = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
            if (len > 1.0e-6f) {
                nx /= len;
                ny /= len;
                nz /= len;
            }
            vc.addVertex(pose, e.x0(), e.y0(), e.z0()).setColor(r, g, bl, a).setNormal(pose, nx, ny, nz).setLineWidth(width);
            vc.addVertex(pose, e.x1(), e.y1(), e.z1()).setColor(r, g, bl, a).setNormal(pose, nx, ny, nz).setLineWidth(width);
        }
    }

    private static void quad(VertexConsumer vc, Matrix4f mat,
                             float x0, float y0, float z0, float x1, float y1, float z1,
                             float x2, float y2, float z2, float x3, float y3, float z3,
                             int r, int g, int b, int a) {
        vc.addVertex(mat, x0, y0, z0).setColor(r, g, b, a);
        vc.addVertex(mat, x1, y1, z1).setColor(r, g, b, a);
        vc.addVertex(mat, x2, y2, z2).setColor(r, g, b, a);
        vc.addVertex(mat, x3, y3, z3).setColor(r, g, b, a);
    }
}
