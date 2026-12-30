package com.itmecasey.barelycore.internal.client.overlay;

import com.itmecasey.barelycore.api.client.overlay.BlockOverlays;
import com.itmecasey.barelycore.internal.Ids;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.stream.Collectors;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

/** Draws block overlay elements in the world. Each loader calls {@link #render} after the level's entities. */
public final class WorldOverlayRenderer {
    private static final ResourceLocation WHITE = Ids.of("barelycore", "textures/misc/overlay_white.png");
    private static final int FULL_BRIGHT = 15728880;
    private static final float Z_STEP = 0.002f;

    private WorldOverlayRenderer() {
    }

    /**
     * Items are drawn once before the see-through blocks, so one inside a glass block shows, and everything else once after them.
     * {@code stack} has the camera's rotation and no translation.
     */
    public static void render(PoseStack stack, MultiBufferSource.BufferSource buffers, Camera camera, boolean items) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || mc.player == null) return;
        Vec3 eye = camera.getPosition();
        if (!items) {
            com.itmecasey.barelycore.internal.client.placement.PlacementPreviewRenderer.render(stack, buffers, eye);
        }
        var entries = new ArrayList<>(BlockOverlays.visible(level, eye));
        entries.addAll(OverlayResources.visible(level, eye));
        if (entries.isEmpty()) return;
        entries.sort(Comparator.comparingDouble(entry -> eye.distanceToSqr(Vec3.atCenterOf(entry.pos()))));
        int remaining = 128;
        for (var entry : entries) {
            var pos = entry.pos();
            int layer = 0;
            for (var element : entry.elements()) {
                if (remaining <= 0) break;
                if (element instanceof BlockOverlays.OutlineGroup group) {
                    if (!items) outlineGroup(level, stack, buffers, eye, group);
                    remaining -= Math.max(1, group.positions().size());
                    continue;
                }
                remaining--;
                if (element instanceof BlockOverlays.Outline outline) {
                    if (!items) box(stack, buffers, eye, pos.getX() - .002, pos.getY() - .002, pos.getZ() - .002,
                            pos.getX() + 1.002, pos.getY() + 1.002, pos.getZ() + 1.002, outline.line(), outline.fill(), 63);
                    continue;
                }
                if (items != element instanceof BlockOverlays.Item) {
                    layer += element instanceof BlockOverlays.Bar bar && bar.fraction() > 0 ? 2 : 1;
                    continue;
                }
                Direction face = entry.face();
                Vec3 anchor = Vec3.atCenterOf(pos).add(entry.offset());
                if (face != null) {
                    Vec3 normal = Vec3.atLowerCornerOf(face.getNormal());
                    anchor = anchor.add(normal.scale(.502));
                    if (eye.subtract(anchor).dot(normal) <= 0) continue;
                }
                Quaternionf rotation = rotation(face, camera);
                stack.pushPose();
                stack.translate(anchor.x - eye.x, anchor.y - eye.y, anchor.z - eye.z);
                stack.mulPose(rotation);
                if (element instanceof BlockOverlays.Text text) {
                    text(stack, buffers, text, layer++);
                } else if (element instanceof BlockOverlays.Item item) {
                    item(stack, buffers, item, rotation, layer++);
                } else if (element instanceof BlockOverlays.Texture texture) {
                    ResourceLocation id = texture.id();
                    quad(stack, buffers, id, -texture.width() / 2, -texture.height() / 2, texture.width(), texture.height(),
                            texture.color(), layer++);
                } else if (element instanceof BlockOverlays.Bar bar) {
                    double width = bar.width();
                    double height = bar.height();
                    quad(stack, buffers, WHITE, -width / 2, -height / 2, width, height, bar.background(), layer++);
                    if (bar.fraction() > 0) {
                        quad(stack, buffers, WHITE, -width / 2, -height / 2, width * bar.fraction(), height, bar.color(), layer++);
                    }
                }
                stack.popPose();
            }
        }
        if (items) {
            // Block items share these with block entities, whose turn may be over, and the game would draw them after the glass.
            buffers.endBatch(Sheets.solidBlockSheet());
            buffers.endBatch(Sheets.cutoutBlockSheet());
            buffers.endBatch(Sheets.translucentCullBlockSheet());
        } else {
            buffers.endBatch();
        }
    }

    private static Quaternionf rotation(Direction face, Camera camera) {
        if (face == null) return new Quaternionf(camera.rotation()).rotateY((float) Math.PI * 1);
        return switch (face) {
            case UP -> new Quaternionf(Axis.XP.rotationDegrees(-90));
            case DOWN -> new Quaternionf(Axis.XP.rotationDegrees(90));
            case NORTH -> new Quaternionf(Axis.YP.rotationDegrees(180));
            case EAST -> new Quaternionf(Axis.YP.rotationDegrees(90));
            case WEST -> new Quaternionf(Axis.YP.rotationDegrees(-90));
            case SOUTH -> new Quaternionf();
        };
    }

    private static void text(PoseStack stack, MultiBufferSource buffers, BlockOverlays.Text text, int layer) {
        Font font = Minecraft.getInstance().font;
        float scale = (float) (text.height() / font.lineHeight);
        stack.pushPose();
        stack.translate(0, 0, layer * Z_STEP);
        stack.scale(scale, -scale, scale);
        font.drawInBatch(text.value(), -font.width(text.value()) / 2.0f, -font.lineHeight / 2.0f, text.color(), true,
                stack.last().pose(), buffers, Font.DisplayMode.NORMAL, 0, FULL_BRIGHT);
        stack.popPose();
    }

    private static void item(PoseStack stack, MultiBufferSource buffers, BlockOverlays.Item item, Quaternionf face, int layer) {
        Minecraft mc = Minecraft.getInstance();
        ItemStack shown = new ItemStack(BuiltInRegistries.ITEM.get(item.id()));
        stack.pushPose();
        stack.translate(item.localOffset().x, item.localOffset().y, item.localOffset().z + layer * Z_STEP);
        stack.mulPose(item.upright() ? new Quaternionf(face).conjugate() : new Quaternionf(Axis.YP.rotationDegrees(180)));
        float size = (float) item.size();
        stack.scale(size, size, size);
        ItemDisplayContext context = item.displayContext();
        mc.getItemRenderer().renderStatic(shown, context, FULL_BRIGHT, OverlayTexture.NO_OVERLAY, stack, buffers, mc.level, 0);
        stack.popPose();
    }

    private static void quad(PoseStack stack, MultiBufferSource buffers, ResourceLocation texture, double left, double bottom,
            double width, double height, int argb, int layer) {
        VertexConsumer consumer = buffers.getBuffer(RenderType.entityTranslucent(texture));
        var pose = stack.last();
        float z = layer * Z_STEP;
        float x0 = (float) left, x1 = (float) (left + width), y0 = (float) bottom, y1 = (float) (bottom + height);
        int a = argb >>> 24, r = argb >> 16 & 0xFF, g = argb >> 8 & 0xFF, b = argb & 0xFF;
        float[][] corners = {{x0, y0, 0, 1}, {x1, y0, 1, 1}, {x1, y1, 1, 0}, {x0, y1, 0, 0}};
        for (float[] corner : corners) {
            float x = corner[0], y = corner[1], u = corner[2], v = corner[3];
                consumer.vertex(pose.pose(), x, y, z).color(r, g, b, a).uv(u, v).overlayCoords(OverlayTexture.NO_OVERLAY)
                        .uv2(FULL_BRIGHT).normal(pose.normal(), 0, 0, 1).endVertex();
        }
    }

    private static void outlineGroup(ClientLevel level, PoseStack stack, MultiBufferSource buffers, Vec3 eye,
            BlockOverlays.OutlineGroup group) {
        var visible = group.positions().stream()
                .filter(pos -> eye.distanceToSqr(Vec3.atCenterOf(pos)) <= 128 * 128
                        && level.getChunkSource().hasChunk(pos.getX() >> 4, pos.getZ() >> 4))
                .collect(Collectors.toSet());
        Direction[] faces = {Direction.NORTH, Direction.SOUTH, Direction.DOWN, Direction.UP, Direction.WEST, Direction.EAST};
        for (var pos : visible) {
            int mask = 63;
            if (group.connected()) {
                for (int i = 0; i < faces.length; i++) {
                    if (visible.contains(pos.relative(faces[i]))) mask &= ~(1 << i);
                }
            }
            double pad = group.connected() ? 0 : .002;
            box(stack, buffers, eye, pos.getX() - pad, pos.getY() - pad, pos.getZ() - pad, pos.getX() + 1 + pad,
                    pos.getY() + 1 + pad, pos.getZ() + 1 + pad, group.connected() ? 0 : group.line(), group.fill(), mask);
        }
        if (group.connected() && group.line() >>> 24 != 0) {
            for (var edge : BlockEdges.silhouette(visible.stream().map(p -> new int[] {p.getX(), p.getY(), p.getZ()}).toList())) {
                line(stack, buffers, (float) (edge.x0() - eye.x), (float) (edge.y0() - eye.y), (float) (edge.z0() - eye.z),
                        (float) (edge.x1() - eye.x), (float) (edge.y1() - eye.y), (float) (edge.z1() - eye.z), group.line());
            }
        }
    }

    private static void box(PoseStack stack, MultiBufferSource buffers, Vec3 eye, double minX, double minY, double minZ,
            double maxX, double maxY, double maxZ, int line, int fill, int visibleFaces) {
        float x0 = (float) (minX - eye.x), y0 = (float) (minY - eye.y), z0 = (float) (minZ - eye.z);
        float x1 = (float) (maxX - eye.x), y1 = (float) (maxY - eye.y), z1 = (float) (maxZ - eye.z);
        float[][] corners = {{x0, y0, z0}, {x1, y0, z0}, {x1, y1, z0}, {x0, y1, z0}, {x0, y0, z1}, {x1, y0, z1},
                {x1, y1, z1}, {x0, y1, z1}};
        if (fill >>> 24 != 0) {
            // A tinted skin of white quads, one per visible side.
            VertexConsumer consumer = buffers.getBuffer(RenderType.entityTranslucent(WHITE));
            var pose = stack.last();
            int a = fill >>> 24, r = fill >> 16 & 0xFF, g = fill >> 8 & 0xFF, b = fill & 0xFF;
            int[][] faces = {{0, 3, 2, 1}, {4, 5, 6, 7}, {0, 4, 7, 3}, {1, 2, 6, 5}, {0, 1, 5, 4}, {3, 7, 6, 2}};
            for (int side = 0; side < faces.length; side++) {
                if ((visibleFaces & (1 << side)) == 0) continue;
                for (int index : faces[side]) {
                    float x = corners[index][0], y = corners[index][1], z = corners[index][2], u = 0, v = 0;
                consumer.vertex(pose.pose(), x, y, z).color(r, g, b, a).uv(u, v).overlayCoords(OverlayTexture.NO_OVERLAY)
                        .uv2(FULL_BRIGHT).normal(pose.normal(), 0, 0, 1).endVertex();
                }
            }
        }
        if (line >>> 24 != 0) {
            int[][] edges = {{0, 1}, {1, 2}, {2, 3}, {3, 0}, {4, 5}, {5, 6}, {6, 7}, {7, 4}, {0, 4}, {1, 5}, {2, 6}, {3, 7}};
            for (int[] edge : edges) {
                float[] p = corners[edge[0]];
                float[] q = corners[edge[1]];
                line(stack, buffers, p[0], p[1], p[2], q[0], q[1], q[2], line);
            }
        }
    }

    private static void line(PoseStack stack, MultiBufferSource buffers, float ax, float ay, float az, float bx, float by,
            float bz, int argb) {
        VertexConsumer consumer = buffers.getBuffer(RenderType.lines());
        var pose = stack.last();
        float length = (float) Math.sqrt((bx - ax) * (bx - ax) + (by - ay) * (by - ay) + (bz - az) * (bz - az));
        float nx = (bx - ax) / length, ny = (by - ay) / length, nz = (bz - az) / length;
        int a = argb >>> 24, r = argb >> 16 & 0xFF, g = argb >> 8 & 0xFF, b = argb & 0xFF;
        vertex(consumer, pose, ax, ay, az, nx, ny, nz, r, g, b, a);
        vertex(consumer, pose, bx, by, bz, nx, ny, nz, r, g, b, a);
    }

    private static void vertex(VertexConsumer consumer, PoseStack.Pose pose, float x, float y, float z, float nx, float ny,
            float nz, int r, int g, int b, int a) {
        consumer.vertex(pose.pose(), x, y, z).color(r, g, b, a).normal(pose.normal(), nx, ny, nz).endVertex();
    }
}
