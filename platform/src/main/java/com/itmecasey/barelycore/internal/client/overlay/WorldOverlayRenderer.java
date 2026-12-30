package com.itmecasey.barelycore.internal.client.overlay;

import com.itmecasey.barelycore.internal.compat.ClientCompat;
import com.itmecasey.barelycore.api.client.overlay.BlockOverlays;
import net.minecraft.client.multiplayer.ClientLevel;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import java.util.stream.Collectors;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.AABB;
import org.joml.Quaternionf;

/** Draws block overlay elements in the world from the level renderer's submit collector. */
public final class WorldOverlayRenderer {
    private static final Identifier WHITE = Identifier.fromNamespaceAndPath("barelycore", "textures/misc/overlay_white.png");
    private static final int FULL_BRIGHT = 15728880;
    /** Distance between layered quads of one element; smaller steps z-fight at a distance. */
    private static final float Z_STEP = 0.002f;
    /** Merged outlines by block set, so an unchanged group is not traced again every frame. */
    private static final java.util.Map<java.util.Set<BlockPos>, java.util.List<BlockEdges.Edge>> SILHOUETTES =
            new java.util.LinkedHashMap<>(16, .75f, true) {
                @Override
                protected boolean removeEldestEntry(java.util.Map.Entry<java.util.Set<BlockPos>, java.util.List<BlockEdges.Edge>> eldest) {
                    return size() > 64;
                }
            };

    private WorldOverlayRenderer() {
    }

    /** Each loader calls this while the level collects its draw submissions. */
    public static void render(PoseStack stack, SubmitNodeCollector collector, LevelRenderState levelState) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || mc.player == null) return;
        var camera = levelState.cameraRenderState;
        com.itmecasey.barelycore.internal.client.placement.PlacementPreviewRenderer.render(stack, collector, camera.pos);
        Canvas canvas = new Canvas(stack, collector, camera.pos, camera.orientation);
        var entries = new java.util.ArrayList<>(BlockOverlays.visible(level, camera.pos));
        entries.addAll(OverlayResources.visible(level, camera.pos));
        entries.sort(java.util.Comparator.comparingDouble(entry -> camera.pos.distanceToSqr(Vec3.atCenterOf(entry.pos()))));
        int remaining = 128;
        for (var entry : entries) {
            var pos = entry.pos();
            int layer = 0;
            for (var element : entry.elements()) {
                if (remaining == 0) return;
                int cost = element instanceof BlockOverlays.OutlineGroup group ? Math.max(1, group.positions().size()) : 1;
                if (cost > remaining) continue;
                if (element instanceof BlockOverlays.OutlineGroup group) {
                    outlineGroup(level, stack, collector, camera.pos, group);
                    remaining -= cost;
                    continue;
                }
                if (element instanceof BlockOverlays.Outline outline) {
                    if (camera.cullFrustum != null && !camera.cullFrustum.isVisible(new AABB(pos).inflate(.01))) continue;
                    OutlineBoxes.box(stack, collector, camera.pos, pos.getX() - .002, pos.getY() - .002,
                            pos.getZ() - .002, pos.getX() + 1.002, pos.getY() + 1.002, pos.getZ() + 1.002,
                            outline.line(), 1.0f, outline.fill());
                    remaining--;
                    continue;
                }
                if (element instanceof BlockOverlays.Model model) {
                    var middle = Vec3.atCenterOf(pos).add(entry.offset()).add(model.offset());
                    if (camera.cullFrustum != null && !camera.cullFrustum.isVisible(
                            AABB.ofSize(middle, 2 * model.size(), 2 * model.size(), 2 * model.size()))) continue;
                    model(level, stack, collector, camera.pos, middle, model);
                    remaining--;
                    continue;
                }
                var face = entry.face();
                var anchor = Vec3.atCenterOf(pos).add(entry.offset());
                if (face != null) {
                    var normal = face.getUnitVec3();
                    anchor = anchor.add(normal.scale(.502));
                    if (camera.pos.subtract(anchor).dot(normal) <= 0) continue;
                }
                double size = extent(canvas, element);
                if (camera.cullFrustum != null && !camera.cullFrustum.isVisible(AABB.ofSize(anchor, size, size, size))) continue;
                canvas.push(anchor.x, anchor.y, anchor.z, face == null ? "billboard" : face.getName());
                canvas.layer = layer;
                remaining--;
                try {
                    switch (element) {
                        case BlockOverlays.Text text -> canvas.text(text.value(), text.height(), text.color(), true, 0);
                        case BlockOverlays.Item item -> canvas.item(item.id().toString(), item.size(), item.displayContext(), item.localOffset(), item.upright());
                        case BlockOverlays.Texture texture -> canvas.texture(texture.id().toString(), texture.width(), texture.height(), texture.color());
                        case BlockOverlays.Bar bar -> {
                            var width = bar.width();
                            var height = bar.height();
                            canvas.quad(-width / 2, -height / 2, width, height, bar.background());
                            if (bar.fraction() > 0) {
                                canvas.quad(-width / 2, -height / 2, width * bar.fraction(), height, bar.color());
                            }
                        }
                        case BlockOverlays.Model ignored -> throw new AssertionError();
                        case BlockOverlays.Outline ignored -> throw new AssertionError();
                        case BlockOverlays.OutlineGroup ignored -> throw new AssertionError();
                    }
                } finally {
                    layer = canvas.layer;
                    canvas.pop();
                }
            }
        }
    }

    /** The model with its axes on the world's. A plain stack carries the model id, so it needs no item of its own. */
    private static void model(ClientLevel level, PoseStack stack, SubmitNodeCollector collector, Vec3 camera,
                              Vec3 middle, BlockOverlays.Model model) {
        ItemStack carrier = new ItemStack(net.minecraft.world.item.Items.STONE);
        carrier.set(net.minecraft.core.component.DataComponents.ITEM_MODEL, model.id());
        ItemStackRenderState state = new ItemStackRenderState();
        Minecraft.getInstance().getItemModelResolver().updateForTopItem(state, carrier, ItemDisplayContext.NONE, level, null, 0);
        int light = model.fullBright() ? FULL_BRIGHT : ClientCompat.light(level, BlockPos.containing(middle));
        float size = (float) model.size();
        stack.pushPose();
        stack.translate(middle.x - camera.x, middle.y - camera.y, middle.z - camera.z);
        stack.scale(size, size, size);
        state.submit(stack, collector, light, OverlayTexture.NO_OVERLAY, 0);
        stack.popPose();
    }

    private static double extent(Canvas canvas, BlockOverlays.Element element) {
        return 2 * switch (element) {
            case BlockOverlays.Text text -> Math.max(canvas.textWidth(text.value(), text.height()), text.height());
            case BlockOverlays.Item item -> item.size();
            case BlockOverlays.Texture texture -> Math.max(texture.width(), texture.height());
            case BlockOverlays.Bar bar -> Math.max(bar.width(), bar.height());
            default -> 1;
        };
    }

    private static void outlineGroup(ClientLevel level, PoseStack stack, SubmitNodeCollector collector,
                                     Vec3 camera, BlockOverlays.OutlineGroup group) {
        var visible = group.positions().stream()
                .filter(pos -> camera.distanceToSqr(Vec3.atCenterOf(pos)) <= 128 * 128 && level.getChunkSource().hasChunk(pos.getX() >> 4, pos.getZ() >> 4))
                .collect(Collectors.toSet());
        Direction[] faces = {Direction.NORTH, Direction.SOUTH, Direction.DOWN, Direction.UP, Direction.WEST, Direction.EAST};
        for (var pos : visible) {
            int mask = 63;
            if (group.connected()) {
                for (int i = 0; i < faces.length; i++) {
                    if (visible.contains(pos.relative(faces[i]))) mask &= ~(1 << i);
                }
            }
            double x = pos.getX(), y = pos.getY(), z = pos.getZ();
            double pad = group.connected() ? 0 : .002;
            OutlineBoxes.box(stack, collector, camera, x - pad, y - pad, z - pad, x + 1 + pad, y + 1 + pad, z + 1 + pad,
                    group.connected() ? 0 : group.line(), 1, group.fill(), mask);
        }
        if (group.connected() && (group.line() >>> 24) != 0) {
            var edges = SILHOUETTES.computeIfAbsent(visible, set -> BlockEdges.silhouette(
                    set.stream().map(p -> new int[] {p.getX(), p.getY(), p.getZ()}).toList()));
            for (var edge : edges) {
                OutlineBoxes.segment(stack, collector, camera, edge.x0(), edge.y0(), edge.z0(),
                        edge.x1(), edge.y1(), edge.z1(), group.line(), 1);
            }
        }
    }

    /** One adapter for the 26.x submit-collector API. */
    static final class Canvas {
        private final PoseStack stack;
        private final SubmitNodeCollector collector;
        private final Vec3 camera;
        private final Quaternionf orientation;
        private final Font font = Minecraft.getInstance().font;
        private int layer;
        /** The rotation push applied for the current face, so an upright item can undo it. */
        private final Quaternionf faceRotation = new Quaternionf();

        Canvas(PoseStack stack, SubmitNodeCollector collector, Vec3 camera, Quaternionf orientation) {
            this.stack = stack;
            this.collector = collector;
            this.camera = camera;
            this.orientation = orientation;
        }


        public void push(double x, double y, double z, String face) {
            stack.pushPose();
            stack.translate(x - camera.x, y - camera.y, z - camera.z);
            switch (face) {
                case "up" -> faceRotation.set(Axis.XP.rotationDegrees(-90.0f));
                case "down" -> faceRotation.set(Axis.XP.rotationDegrees(90.0f));
                case "north" -> faceRotation.set(Axis.YP.rotationDegrees(180.0f));
                case "east" -> faceRotation.set(Axis.YP.rotationDegrees(90.0f));
                case "west" -> faceRotation.set(Axis.YP.rotationDegrees(-90.0f));
                case "south" -> faceRotation.identity();
                default -> faceRotation.set(orientation);
            }
            ClientCompat.rotate(stack, faceRotation);
            layer = 0;
        }


        public void pop() {
            stack.popPose();
        }


        public void text(String text, double lineHeight, int argb, boolean shadow, int backgroundArgb) {
            if ((backgroundArgb >>> 24) != 0) {
                // the font's own background sits a hair behind the glyphs and z-fights with them, so it is a separate quad
                double width = textWidth(text, lineHeight);
                double pad = lineHeight * 0.25;
                rect(WHITE, (float) (-width / 2 - pad), (float) (-lineHeight / 2 - pad * 0.6), (float) (width + pad * 2), (float) (lineHeight + pad * 1.2), backgroundArgb);
            }
            float s = (float) (lineHeight / font.lineHeight);
            stack.pushPose();
            stack.translate(0.0f, 0.0f, layer++ * Z_STEP);
            stack.scale(s, -s, s);
            float x = -font.width(text) / 2.0f;
            collector.submitText(stack, x, -font.lineHeight / 2.0f, Component.literal(text).getVisualOrderText(), shadow, Font.DisplayMode.NORMAL,
                FULL_BRIGHT, argb, 0, 0);
            stack.popPose();
        }


        public double textWidth(String text, double lineHeight) {
            return font.width(text) * lineHeight / font.lineHeight;
        }


        public void item(String itemId, double size, ItemDisplayContext displayContext, Vec3 localOffset, boolean upright) {
            Identifier id = Identifier.tryParse(itemId);
            if (id == null) {
                return;
            }
            Minecraft mc = Minecraft.getInstance();
            ItemStack item = new ItemStack(BuiltInRegistries.ITEM.getValue(id));
            ItemStackRenderState state = new ItemStackRenderState();
            mc.getItemModelResolver().updateForTopItem(state, item, displayContext, mc.level, null, 0);
            stack.pushPose();
            stack.translate((float) localOffset.x, (float) localOffset.y, (float) localOffset.z);
            stack.translate(0.0f, 0.0f, layer++ * Z_STEP);
            if (upright) {
                ClientCompat.rotate(stack, new Quaternionf(faceRotation).conjugate());
            } else {
                ClientCompat.rotate(stack, Axis.YP.rotationDegrees(180.0f));
            }
            stack.scale((float) size, (float) size, (float) size);
            state.submit(stack, collector, FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0);
            stack.popPose();
        }

        private void rect(Identifier texture, float left, float bottom, float width, float height, int argb) {
            float z = layer++ * Z_STEP;
            float right = left + width;
            float top = bottom + height;
            int a = (argb >>> 24) & 0xFF;
            int r = (argb >> 16) & 0xFF;
            int g = (argb >> 8) & 0xFF;
            int b = argb & 0xFF;
            collector.submitCustomGeometry(stack, RenderTypes.entityTranslucent(texture), (pose, consumer) -> {
                consumer.addVertex(pose, left, bottom, z).setColor(r, g, b, a).setUv(0, 1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(FULL_BRIGHT).setNormal(pose, 0, 0, 1);
                consumer.addVertex(pose, right, bottom, z).setColor(r, g, b, a).setUv(1, 1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(FULL_BRIGHT).setNormal(pose, 0, 0, 1);
                consumer.addVertex(pose, right, top, z).setColor(r, g, b, a).setUv(1, 0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(FULL_BRIGHT).setNormal(pose, 0, 0, 1);
                consumer.addVertex(pose, left, top, z).setColor(r, g, b, a).setUv(0, 0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(FULL_BRIGHT).setNormal(pose, 0, 0, 1);
            });
        }


        public void quad(double left, double bottom, double width, double height, int argb) {
            rect(WHITE, (float) left, (float) bottom, (float) width, (float) height, argb);
        }


        public void texture(String texture, double width, double height, int argb) {
            Identifier id = Identifier.tryParse(texture);
            if (id == null) {
                return;
            }
            rect(id, (float) (-width / 2), (float) (-height / 2), (float) width, (float) height, argb);
        }
    }
}
