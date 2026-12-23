package com.itmecasey.barelycore.api.pipe;

import com.itmecasey.barelycore.api.look.BlockLook;
import com.itmecasey.barelycore.internal.Ids;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;

/**
 * Which textures a pipe draws with. A pipe has the parts {@code arm_v}, {@code arm_h}, {@code arm_end}, {@code core_v},
 * {@code core_h}, {@code core_end}, {@code plug_v}, {@code plug_h} and {@code plug}: V files run down the texture, H files
 * across it, and nothing is turned or tinted.
 */
public interface PipeSkin {
    /** The parts every pipe has. */
    List<String> PARTS = List.of("arm_v", "arm_h", "arm_end", "core_v", "core_h", "core_end", "plug_v", "plug_h", "plug");
    /** The dark box that joins pipes in a bundle, and the plate against a machine. */
    ResourceLocation CONNECTOR = Ids.of("barelycore", "block/pipe/connector");
    /** The start of the Storage Pipe's texture names; it is in Barely Core because Barely Pipes and Barely Storage share it. */
    ResourceLocation STORAGE_TEXTURES = Ids.of("barelycore", "block/pipe/storage");
    PipeSkin STORAGE = named(STORAGE_TEXTURES);
    /** The length an arm texture covers, in pixels. */
    double ARM_LENGTH = 6.5;

    /** The texture of one part of the pipe in a lane. */
    ResourceLocation part(int lane, String part);

    /** The texture for a side face of an arm, by default {@code plain}, which is {@code arm_v} or {@code arm_h}. */
    default ResourceLocation arm(int lane, PipeFace arm, PipeFace side, String plain) {
        return part(lane, plain);
    }

    /** The texture for a side face of the middle of a straight pipe along {@code axis}, by default {@code plain} as for an arm. */
    default ResourceLocation middle(int lane, int axis, PipeFace side, String plain) {
        return part(lane, plain);
    }

    /** What is laid over a side face of a plug, by default the plug's glyph. */
    default ResourceLocation plugSide(int lane, PipeFace plug, PipeFace side) {
        return part(lane, "plug");
    }

    /** A skin whose textures are {@code <base>_<part>}, the same for every lane. */
    static PipeSkin named(ResourceLocation base) {
        return (lane, part) -> base.withSuffix("_" + part);
    }

    /** Every texture a {@link #named} skin uses, the connector included. */
    static Collection<ResourceLocation> textures(ResourceLocation base) {
        List<ResourceLocation> all = new ArrayList<>();
        PARTS.forEach(part -> all.add(base.withSuffix("_" + part)));
        all.add(CONNECTOR);
        return all;
    }

    /** The boxes that draw a pipe block. */
    default List<BlockLook.Piece> pieces(PipeLayout layout) {
        List<BlockLook.Piece> pieces = new ArrayList<>();
        for (PipeLayout.Piece piece : layout.pieces()) {
            PipeBox box = piece.box();
            int lane = piece.lane();
            List<BlockLook.Face> faces = new ArrayList<>(6);
            for (Direction direction : Direction.values()) {
                PipeFace face = PipeFace.byIndex(direction.get3DDataValue());
                boolean end = PipeLayout.axisOf(face) == piece.axis();
                boolean vertical = vertical(piece.axis(), face);
                switch (piece.kind()) {
                    case CORE -> faces.add(new BlockLook.Face(direction,
                            part(lane, piece.axis() < 0 || end ? "core_end" : vertical ? "core_v" : "core_h")));
                    case ARM, MIDDLE -> {
                        boolean arm = piece.kind() == PipeLayout.Kind.ARM;
                        if (!end) {
                            String plain = vertical ? "arm_v" : "arm_h";
                            float length = (float) (16 * Math.min(1, length(box, piece.axis()) / ARM_LENGTH));
                            faces.add(new BlockLook.Face(direction, arm ? arm(lane, piece.face(), face, plain) : middle(lane, piece.axis(), face, plain),
                                    0, 0, vertical ? 16 : length, vertical ? length : 16));
                        } else if (arm) {
                            faces.add(new BlockLook.Face(direction, part(lane, "arm_end")));
                        }
                    }
                    case PLUG -> {
                        if (end) {
                            faces.add(new BlockLook.Face(direction, face == piece.face() ? CONNECTOR : part(lane, "plug")));
                        } else {
                            faces.add(new BlockLook.Face(direction, part(lane, vertical ? "plug_v" : "plug_h")));
                            pieces.add(new BlockLook.Cuboid(PipeLayout.plugOverlayBox(box, piece.face(), face),
                                    List.of(new BlockLook.Face(direction, plugSide(lane, piece.face(), face)))));
                        }
                    }
                    case JUNCTION, PLATE -> faces.add(connector(box, direction));
                }
            }
            pieces.add(new BlockLook.Cuboid(box, faces));
        }
        return pieces;
    }

    /** Whether a side face of a pipe along {@code axis} takes the V file. */
    static boolean vertical(int axis, PipeFace face) {
        return axis == 1 || axis == 2 && (face == PipeFace.UP || face == PipeFace.DOWN);
    }

    private static double length(PipeBox box, int axis) {
        return switch (axis) {
            case 0 -> box.maxX() - box.minX();
            case 1 -> box.maxY() - box.minY();
            default -> box.maxZ() - box.minZ();
        };
    }

    /** A connector face shows the part of the texture where the face is in the block, as a plain block model does. */
    private static BlockLook.Face connector(PipeBox box, Direction side) {
        float x1 = (float) box.minX();
        float y1 = (float) box.minY();
        float z1 = (float) box.minZ();
        float x2 = (float) box.maxX();
        float y2 = (float) box.maxY();
        float z2 = (float) box.maxZ();
        return switch (side) {
            case DOWN -> new BlockLook.Face(side, CONNECTOR, x1, 16 - z2, x2, 16 - z1);
            case UP -> new BlockLook.Face(side, CONNECTOR, x1, z1, x2, z2);
            case NORTH -> new BlockLook.Face(side, CONNECTOR, 16 - x2, 16 - y2, 16 - x1, 16 - y1);
            case SOUTH -> new BlockLook.Face(side, CONNECTOR, x1, 16 - y2, x2, 16 - y1);
            case WEST -> new BlockLook.Face(side, CONNECTOR, z1, 16 - y2, z2, 16 - y1);
            case EAST -> new BlockLook.Face(side, CONNECTOR, 16 - z2, 16 - y2, 16 - z1, 16 - y1);
        };
    }
}
