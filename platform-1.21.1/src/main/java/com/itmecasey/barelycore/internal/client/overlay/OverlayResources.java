package com.itmecasey.barelycore.internal.client.overlay;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.itmecasey.barelycore.api.client.overlay.BlockOverlays;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.PriorityQueue;
import java.util.function.Predicate;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.tags.TagKey;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import org.slf4j.LoggerFactory;

/** Resource-pack overlays and an index of matching positions in nearby loaded chunks. */
public final class OverlayResources {
    private static final FileToIdConverter FILES = FileToIdConverter.json("barelycore/block_overlays");
    private static final int MAX_DEFINITIONS = 256;
    private static final int MAX_VISIBLE = 128;
    private static final int MAX_MATCHES_PER_CHUNK = 512;
    private static final int REFRESH_TICKS = 80;
    private static final int SIGHT_TICKS = 4;
    private static final int MAX_SIGHT_CHECKS = 256;
    private static final int MAX_SIGHT_ENTRIES = 4096;
    private static final Map<BlockPos, Sight> SIGHT = new HashMap<>();
    private static long clock;
    private static int sightChecks;
    private static final Map<ChunkPos, IndexedChunk> INDEX = new HashMap<>();
    private static List<Template> templates = List.of();
    private static List<ChunkPos> searchOrder = List.of();
    private static ChunkPos searchCenter;
    private static ClientLevel indexedLevel;
    private static int cursor;

    private OverlayResources() {}

    private record Template(ResourceLocation dimension, BlockPos position, Predicate<BlockState> selector, Direction face,
                            Vec3 offset, double range, List<BlockOverlays.Element> elements) {
        boolean appliesIn(ClientLevel level) {
            return dimension == null || dimension.equals(level.dimension().location());
        }
    }

    private record Candidate(double distance, BlockOverlays.Visible entry) {}
    private record Match(BlockPos position, Template template) {}
    private record IndexedChunk(LevelChunk chunk, long tick, List<Match> matches) {}
    private record Sight(long tick, BlockPos eye, boolean visible) {}

    /** The resource reload listener each loader registers under barelycore:block_overlays. */
    public static PreparableReloadListener listener() {
        return new SimplePreparableReloadListener<List<Template>>() {
                    @Override
                    protected List<Template> prepare(ResourceManager resources, ProfilerFiller profiler) {
                        var entries = FILES.listMatchingResources(resources).entrySet().stream()
                                .sorted(Map.Entry.comparingByKey()).limit(MAX_DEFINITIONS).toList();
                        List<Template> loaded = new ArrayList<>();
                        for (var entry : entries) {
                            try (var reader = entry.getValue().openAsReader()) {
                                loaded.add(parse(JsonParser.parseReader(reader).getAsJsonObject()));
                            } catch (RuntimeException | java.io.IOException exception) {
                                LoggerFactory.getLogger("barelycore").warn("Invalid overlay definition {}", entry.getKey(), exception);
                            }
                        }
                        return List.copyOf(loaded);
                    }

                    @Override
                    protected void apply(List<Template> loaded, ResourceManager resources, ProfilerFiller profiler) {
                        templates = loaded;
                        reset(null);
                        com.itmecasey.barelycore.internal.ThemeStore.invalidate();
                        com.itmecasey.barelycore.internal.Events.CLIENT_RELOAD.forEach(listener -> listener.accept(resources));
                        LoggerFactory.getLogger("barelycore").debug("Loaded {} block overlay definitions", loaded.size());
                    }
        };
    }

    public static void chunkUnloaded(LevelAccessor unloaded, ChunkPos position) {
        if (indexedLevel != null && unloaded == indexedLevel) INDEX.remove(position);
    }

    /** Called at the end of every client tick. */
    public static void tick() {
        var client = Minecraft.getInstance();
        ClientLevel level = client.level;
        clock++;
        if (level != indexedLevel) reset(level);
        if (level == null || client.player == null || templates.isEmpty()) return;
        var center = client.player.chunkPosition();
        if (!center.equals(searchCenter)) {
            searchCenter = center;
            rebuildSearchOrder(center);
        }
        if (searchOrder.isEmpty()) return;
        // Limit scans per tick and revisit loaded chunks to pick up block changes.
        int scanned = 0;
        for (int checked = 0; checked < searchOrder.size() && scanned < 2; checked++) {
            var pos = searchOrder.get(cursor++ % searchOrder.size());
            cursor %= searchOrder.size();
            var chunk = level.getChunkSource().getChunk(pos.x, pos.z, ChunkStatus.FULL, false);
            if (chunk == null) {
                INDEX.remove(pos);
                continue;
            }
            var cached = INDEX.get(pos);
            long tick = clock;
            if (cached != null && cached.chunk() == chunk && tick - cached.tick() < REFRESH_TICKS) continue;
            INDEX.put(pos, new IndexedChunk(chunk, tick, scan(level, chunk)));
            scanned++;
        }
    }

    private static void reset(ClientLevel level) {
        INDEX.clear();
        SIGHT.clear();
        indexedLevel = level;
        searchCenter = null;
        searchOrder = List.of();
        cursor = 0;
    }

    private static void rebuildSearchOrder(ChunkPos center) {
        double range = templates.stream().filter(template -> template.position() == null)
                .mapToDouble(Template::range).max().orElse(0);
        if (range == 0) return;
        int radius = (int) Math.ceil(range / 16) + 1;
        List<ChunkPos> positions = new ArrayList<>();
        for (int z = -radius; z <= radius; z++) {
            for (int x = -radius; x <= radius; x++) positions.add(new ChunkPos(center.x + x, center.z + z));
        }
        positions.sort(Comparator.comparingInt(pos -> Math.abs(pos.x - center.x) + Math.abs(pos.z - center.z)));
        INDEX.keySet().retainAll(positions);
        searchOrder = List.copyOf(positions);
        cursor = 0;
    }

    private static List<Match> scan(ClientLevel level, LevelChunk chunk) {
        var local = templates.stream().filter(t -> t.position() == null && t.appliesIn(level)).toList();
        var base = chunk.getPos();
        List<Match> matches = new ArrayList<>();
        var sections = chunk.getSections();
        for (int i = 0; i < sections.length; i++) {
            var section = sections[i];
            if (section.hasOnlyAir()) continue;
            var candidates = local.stream().filter(t -> section.maybeHas(t.selector())).toList();
            if (candidates.isEmpty()) continue;
            for (int y = 0; y < 16; y++) for (int z = 0; z < 16; z++) for (int x = 0; x < 16; x++) {
                var state = section.getBlockState(x, y, z);
                if (state.isAir()) continue;
                for (var template : candidates) {
                    if (!template.selector().test(state)) continue;
                    matches.add(new Match(new BlockPos(base.getMinBlockX() + x, chunk.getMinBuildHeight() + i * 16 + y,
                            base.getMinBlockZ() + z), template));
                    if (matches.size() >= MAX_MATCHES_PER_CHUNK) return List.copyOf(matches);
                }
            }
        }
        return List.copyOf(matches);
    }

    public static List<BlockOverlays.Visible> visible(ClientLevel level, Vec3 camera) {
        if (level != indexedLevel) return List.of();
        sightChecks = 0;
        var visible = new PriorityQueue<Candidate>(Comparator.comparingDouble(Candidate::distance).reversed());
        for (var template : templates) {
            if (template.position() != null && template.appliesIn(level)) {
                add(level, camera, visible, new Match(template.position(), template));
            }
        }
        var center = new ChunkPos(BlockPos.containing(camera));
        for (var entry : INDEX.entrySet()) {
            int dx = entry.getKey().x - center.x;
            int dz = entry.getKey().z - center.z;
            if (dx * dx + dz * dz > 20 * 20) continue;
            for (var match : entry.getValue().matches()) add(level, camera, visible, match);
        }
        return visible.stream().map(Candidate::entry).toList();
    }

    private static void add(ClientLevel level, Vec3 camera, PriorityQueue<Candidate> visible, Match match) {
        var pos = match.position();
        var t = match.template();
        var anchor = Vec3.atCenterOf(pos).add(t.offset());
        double distance = camera.distanceToSqr(anchor);
        if (distance > t.range() * t.range() || (visible.size() >= MAX_VISIBLE && distance >= visible.element().distance())
                || !level.getChunkSource().hasChunk(pos.getX() >> 4, pos.getZ() >> 4) || !t.selector().test(level.getBlockState(pos))) return;
        // A definition that finds blocks by ID or tag only marks blocks the player can already see, so a resource
        // pack cannot use it to reveal ores or other hidden blocks. A fixed position is named by the pack itself.
        if (t.position() == null && !inSight(level, camera, pos)) return;
        var elements = t.elements();
        if (t.face() != null && camera.subtract(anchor).dot(Vec3.atLowerCornerOf(t.face().getNormal())) <= .502) {
            elements = elements.stream().filter(element -> element instanceof BlockOverlays.Outline
                    || element instanceof BlockOverlays.OutlineGroup).toList();
            if (elements.isEmpty()) return;
        }
        if (visible.size() >= MAX_VISIBLE) visible.remove();
        visible.add(new Candidate(distance, new BlockOverlays.Visible(pos, t.face(), t.offset(), elements)));
    }

    /** Whether an unobstructed line runs from the camera to the block's center or to one of its faces. */
    private static boolean inSight(ClientLevel level, Vec3 camera, BlockPos pos) {
        BlockPos eye = BlockPos.containing(camera);
        Sight cached = SIGHT.get(pos);
        if (cached != null && cached.eye().equals(eye) && clock - cached.tick() < SIGHT_TICKS) return cached.visible();
        // Past the per-frame budget a block keeps its last answer, or stays hidden until it gets its turn.
        if (sightChecks >= MAX_SIGHT_CHECKS) return cached != null && cached.visible();
        sightChecks++;
        Vec3 center = Vec3.atCenterOf(pos);
        boolean visible = reaches(level, camera, center, pos);
        for (Direction face : Direction.values()) {
            if (visible) break;
            Vec3 normal = Vec3.atLowerCornerOf(face.getNormal());
            if (camera.subtract(center).dot(normal) > .5) visible = reaches(level, camera, center.add(normal.scale(.5)), pos);
        }
        if (SIGHT.size() >= MAX_SIGHT_ENTRIES) SIGHT.clear();
        SIGHT.put(pos.immutable(), new Sight(clock, eye, visible));
        return visible;
    }

    private static boolean reaches(ClientLevel level, Vec3 from, Vec3 to, BlockPos target) {
        var hit = level.clip(new ClipContext(from, to, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, CollisionContext.empty()));
        return hit.getType() == HitResult.Type.MISS || hit.getBlockPos().equals(target);
    }

    private static Template parse(JsonObject json) {
        BlockPos position = null;
        if (json.has("position")) {
            JsonArray values = json.getAsJsonArray("position");
            if (values.size() != 3) throw new IllegalArgumentException("position requires x, y and z");
            position = new BlockPos(values.get(0).getAsInt(), values.get(1).getAsInt(), values.get(2).getAsInt());
        }
        String block = string(json, "block", "");
        if (block.isEmpty() == (position == null)) throw new IllegalArgumentException("use either block or position");
        ResourceLocation dimension = json.has("dimension") ? id(string(json, "dimension", "")) : null;
        if (position != null && dimension == null) throw new IllegalArgumentException("position requires a dimension");
        Predicate<BlockState> selector;
        if (position != null) selector = state -> true;
        else if (block.startsWith("#")) {
            var tag = TagKey.create(Registries.BLOCK, id(block.substring(1)));
            selector = state -> state.is(tag);
        } else {
            ResourceLocation blockId = id(block);
            selector = state -> blockId.equals(BuiltInRegistries.BLOCK.getKey(state.getBlock()));
        }
        String faceName = string(json, "face", "billboard");
        Direction face = faceName.equals("billboard") ? null : Objects.requireNonNull(Direction.byName(faceName), "invalid face");
        Vec3 offset = new Vec3(number(json, "x", 0, -16, 16), number(json, "y", 0, -16, 16),
                number(json, "z", 0, -16, 16));
        double range = number(json, "range", 24, 1, 128);
        var array = json.getAsJsonArray("elements");
        if (array == null || array.isEmpty() || array.size() > 16) throw new IllegalArgumentException("expected 1–16 elements");
        List<BlockOverlays.Element> elements = new ArrayList<>();
        array.forEach(value -> elements.add(element(value.getAsJsonObject())));
        return new Template(dimension, position, selector, face, offset, range, List.copyOf(elements));
    }

    private static BlockOverlays.Element element(JsonObject json) {
        int color = color(json, "color", 0xFFFFFFFF);
        return switch (string(json, "type", "")) {
            case "text" -> new BlockOverlays.Text(string(json, "text", ""),
                    number(json, "height", .18, .01, 16), color);
            case "item" -> new BlockOverlays.Item(id(string(json, "item", "")), number(json, "size", .35, .01, 16));
            case "texture" -> new BlockOverlays.Texture(id(string(json, "texture", "")),
                    number(json, "width", .5, .01, 16), number(json, "height", .5, .01, 16), color);
            case "bar" -> new BlockOverlays.Bar(number(json, "value", 0, 0, Double.MAX_VALUE),
                    number(json, "maximum", 1, 0, Double.MAX_VALUE), number(json, "width", .75, .01, 16),
                    number(json, "height", .08, .01, 16), color, color(json, "background", 0xFF202020));
            case "outline" -> new BlockOverlays.Outline(color, color(json, "fill", 0));
            default -> throw new IllegalArgumentException("unknown overlay element type");
        };
    }

    private static ResourceLocation id(String value) {
        if (value.isBlank()) throw new IllegalArgumentException("missing identifier");
        return ResourceLocation.parse(value);
    }

    private static String string(JsonObject json, String key, String fallback) {
        return json.has(key) ? json.get(key).getAsString() : fallback;
    }

    private static double number(JsonObject json, String key, double fallback, double min, double max) {
        double value = json.has(key) ? json.get(key).getAsDouble() : fallback;
        if (!Double.isFinite(value) || value < min || value > max) throw new IllegalArgumentException("invalid " + key);
        return value;
    }

    private static int color(JsonObject json, String key, int fallback) {
        if (!json.has(key)) return fallback;
        String value = json.get(key).getAsString();
        if (value.matches("#[0-9a-fA-F]{6}")) return 0xFF000000 | Integer.parseInt(value.substring(1), 16);
        if (value.matches("#[0-9a-fA-F]{8}")) return Integer.parseUnsignedInt(value.substring(1), 16);
        throw new IllegalArgumentException("invalid " + key + "; use #RRGGBB or #AARRGGBB");
    }
}
