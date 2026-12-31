package com.itmecasey.barelycore.internal.client.placement;

import com.itmecasey.barelycore.api.client.placement.PlacementPreviews;
import com.itmecasey.barelycore.api.placement.ModelOutlineEdges;
import com.itmecasey.barelycore.api.placement.PlacementPreviewMode;
import com.itmecasey.barelycore.api.placement.PlacementPreviewStyle;
import com.itmecasey.barelycore.api.placement.PlacementRotationState;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/** Renders the active {@link PlacementPreviews} spec through MC 1.20.1's {@link MultiBufferSource}. */
public final class PlacementPreviewRenderer {
    private static final java.util.Map<List<AABB>, List<ModelOutlineEdges.Edge>> SILHOUETTE_CACHE =
            new java.util.LinkedHashMap<>(16, 0.75f, true) {
                @Override
                protected boolean removeEldestEntry(java.util.Map.Entry<List<AABB>, List<ModelOutlineEdges.Edge>> eldest) {
                    return size() > 64;
                }
            };

    private PlacementPreviewRenderer() {}

    private static List<ModelOutlineEdges.Edge> computeSilhouette(List<AABB> aabbs) {
        List<ModelOutlineEdges.Edge> cached = SILHOUETTE_CACHE.get(aabbs);
        if (cached != null) return cached;
        List<ModelOutlineEdges.Box> boxes = new ArrayList<>(aabbs.size());
        for (AABB box : aabbs) {
            boxes.add(new ModelOutlineEdges.Box(box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ));
        }
        List<ModelOutlineEdges.Edge> edges = ModelOutlineEdges.silhouette(boxes);
        SILHOUETTE_CACHE.put(aabbs, edges);
        return edges;
    }

    // Shared across Fabric/Forge/NeoForge 1.20.1; Forge deprecates the 5-arg vanilla overload.
    @SuppressWarnings("deprecation")
    private static void renderBlock(BlockState state, PoseStack poses, VertexConsumer tinted) {
        Minecraft.getInstance().getBlockRenderer().renderSingleBlock(
                state, poses, type -> tinted, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
    }

    public static void render(PoseStack poses, MultiBufferSource.BufferSource buffers, Vec3 camPos) {
        PlacementPreviews.Spec spec = PlacementPreviews.capture();
        if (spec == null || spec.boxes().isEmpty()) {
            return;
        }
        PlacementPreviewStyle style = spec.style();
        PlacementPreviewMode mode = PlacementRotationState.effectiveMode(style.mode());
        BlockPos pos = spec.pos();
        double maxY = 0.0;
        for (AABB b : spec.boxes()) {
            if (b.maxY > maxY) maxY = b.maxY;
        }
        float arrowY = (float) maxY + 0.03f;
        Direction arrowDir = spec.arrowDirection();

        poses.pushPose();
        poses.translate(pos.getX() - camPos.x, pos.getY() - camPos.y, pos.getZ() - camPos.z);
        Matrix4f mat = poses.last().pose();

        if (mode == PlacementPreviewMode.TRANSLUCENT_GHOST) {
            BlockState state = spec.state();
            if (state != null) {
                int tint = style.fillColorArgb();
                VertexConsumer base = buffers.getBuffer(RenderType.entityTranslucent(InventoryMenu.BLOCK_ATLAS));
                VertexConsumer tinted = new DimmedVertexConsumer(base, tint);
                renderBlock(state, poses, tinted);
            } else {
                VertexConsumer vc = buffers.getBuffer(RenderType.debugQuads());
                int fill = style.fillColorArgb();
                int fa = (fill >>> 24) & 0xFF, fr = (fill >>> 16) & 0xFF, fg = (fill >>> 8) & 0xFF, fb = fill & 0xFF;
                for (AABB box : spec.boxes()) {
                    drawBox(vc, mat, box, fr, fg, fb, fa);
                }
            }
        } else {
            VertexConsumer lines = buffers.getBuffer(RenderType.lines());
            Matrix3f normalMat = poses.last().normal();
            int line = style.lineColorArgb();
            int la = (line >>> 24) & 0xFF, lr = (line >>> 16) & 0xFF, lg = (line >>> 8) & 0xFF, lb = line & 0xFF;
            for (ModelOutlineEdges.Edge e : computeSilhouette(spec.boxes())) {
                float nx = e.x1() - e.x0(), ny = e.y1() - e.y0(), nz = e.z1() - e.z0();
                float len = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
                if (len > 1.0e-6f) { nx /= len; ny /= len; nz /= len; }
                lines.vertex(mat, e.x0(), e.y0(), e.z0()).color(lr, lg, lb, la).normal(normalMat, nx, ny, nz).endVertex();
                lines.vertex(mat, e.x1(), e.y1(), e.z1()).color(lr, lg, lb, la).normal(normalMat, nx, ny, nz).endVertex();
            }
        }

        if (style.showArrow() && arrowDir != null) {
            VertexConsumer quads = buffers.getBuffer(RenderType.debugQuads());
            drawArrow(quads, mat, arrowDir, arrowY, style.arrowColorArgb());
        }
        poses.popPose();
    }

    private static final class DimmedVertexConsumer implements VertexConsumer {
        private final VertexConsumer delegate;
        private final int tr, tg, tb, ta;

        DimmedVertexConsumer(VertexConsumer delegate, int argb) {
            this.delegate = delegate;
            this.ta = (argb >>> 24) & 0xFF;
            this.tr = (argb >>> 16) & 0xFF;
            this.tg = (argb >>> 8) & 0xFF;
            this.tb = argb & 0xFF;
        }

        @Override public VertexConsumer vertex(double x, double y, double z) { delegate.vertex(x, y, z); return this; }
        @Override public VertexConsumer color(int r, int g, int b, int a) {
            delegate.color((r * tr) / 255, (g * tg) / 255, (b * tb) / 255, (a * ta) / 255);
            return this;
        }
        @Override public VertexConsumer uv(float u, float v) { delegate.uv(u, v); return this; }
        @Override public VertexConsumer overlayCoords(int u, int v) { delegate.overlayCoords(u, v); return this; }
        @Override public VertexConsumer uv2(int u, int v) { delegate.uv2(u, v); return this; }
        @Override public VertexConsumer normal(float x, float y, float z) { delegate.normal(x, y, z); return this; }
        @Override public void endVertex() { delegate.endVertex(); }
        @Override public void defaultColor(int r, int g, int b, int a) { delegate.defaultColor(r, g, b, a); }
        @Override public void unsetDefaultColor() { delegate.unsetDefaultColor(); }
    }

    private static void drawArrow(VertexConsumer vc, Matrix4f mat, Direction forward, float y, int argb) {
        int a = (argb >>> 24) & 0xFF, r = (argb >>> 16) & 0xFF, g = (argb >>> 8) & 0xFF, b = argb & 0xFF;
        Direction side = forward.getAxis().isHorizontal() ? forward.getClockWise() : Direction.EAST;
        arrowQuad(vc, mat, forward, side, y, -0.32f, 0.06f, 0.06f, 0.06f, r, g, b, a);
        arrowQuad(vc, mat, forward, side, y, 0.06f, 0.18f, 0.36f, 0.0f, r, g, b, a);
    }

    private static void arrowQuad(VertexConsumer vc, Matrix4f mat, Direction forward, Direction side, float y,
                                  float from, float fromHalf, float to, float toHalf, int r, int g, int b, int a) {
        float[][] corners = {{from, -fromHalf}, {to, -toHalf}, {to, toHalf}, {from, fromHalf}};
        for (float[] c : corners) {
            vc.vertex(mat, 0.5f + forward.getStepX() * c[0] + side.getStepX() * c[1], y,
                    0.5f + forward.getStepZ() * c[0] + side.getStepZ() * c[1]).color(r, g, b, a).endVertex();
        }
        for (int i = corners.length - 1; i >= 0; i--) {
            float[] c = corners[i];
            vc.vertex(mat, 0.5f + forward.getStepX() * c[0] + side.getStepX() * c[1], y,
                    0.5f + forward.getStepZ() * c[0] + side.getStepZ() * c[1]).color(r, g, b, a).endVertex();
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

    private static void quad(VertexConsumer vc, Matrix4f mat,
                             float x0, float y0, float z0, float x1, float y1, float z1,
                             float x2, float y2, float z2, float x3, float y3, float z3,
                             int r, int g, int b, int a) {
        vc.vertex(mat, x0, y0, z0).color(r, g, b, a).endVertex();
        vc.vertex(mat, x1, y1, z1).color(r, g, b, a).endVertex();
        vc.vertex(mat, x2, y2, z2).color(r, g, b, a).endVertex();
        vc.vertex(mat, x3, y3, z3).color(r, g, b, a).endVertex();
    }
}
