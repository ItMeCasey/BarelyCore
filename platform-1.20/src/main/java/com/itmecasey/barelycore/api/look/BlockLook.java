package com.itmecasey.barelycore.api.look;

import com.itmecasey.barelycore.api.pipe.PipeBox;
import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;

/**
 * What a block looks like right now, as a list of pieces: boxes with a texture on each face, and ordinary block models
 * turned to a side. A {@link LookBlockEntity} hands one to the chunk renderer. Two looks with the same pieces are equal,
 * and blocks that look the same share one set of quads, so make looks from values that only change when the block does.
 */
public record BlockLook(List<Piece> pieces) {
    public static final BlockLook EMPTY = new BlockLook(List.of());

    public BlockLook {
        pieces = List.copyOf(pieces);
    }

    /** One piece of a look. */
    public sealed interface Piece permits Cuboid, Model {
    }

    /** A box in block pixels. Faces left out are not drawn. */
    public record Cuboid(PipeBox box, List<Face> faces) implements Piece {
        public Cuboid {
            faces = List.copyOf(faces);
        }
    }

    /** One face of a box: its texture and the part of it to show, 0 to 16 across the whole texture whatever its size. */
    public record Face(Direction direction, ResourceLocation texture, float u1, float v1, float u2, float v2) {
        public Face(Direction direction, ResourceLocation texture) {
            this(direction, texture, 0, 0, 16, 16);
        }
    }

    /**
     * A block model, turned the way a block state file turns one.
     *
     * @param model the model, such as {@code mymod:block/part/import_bus}
     * @param x     quarter turns around x, 0 to 3
     * @param y     quarter turns around y, 0 to 3, after {@code x}
     * @param dx    how far it is moved before it is turned, in block pixels, so it moves along with the turn
     */
    public record Model(ResourceLocation model, int x, int y, float dx, float dy, float dz) implements Piece {
        public Model {
            x &= 3;
            y &= 3;
        }

        public Model(ResourceLocation model, int x, int y) {
            this(model, x, y, 0, 0, 0);
        }

        /** The same model moved by this many pixels, as seen before it is turned: one drive model fills every bay. */
        public Model moved(double dx, double dy, double dz) {
            return new Model(model, x, y, this.dx + (float) dx, this.dy + (float) dy, this.dz + (float) dz);
        }

        /** A model drawn at the bottom of the block, turned to sit the same way on {@code side}. */
        public static Model fromBottom(ResourceLocation model, Direction side) {
            return switch (side) {
                case DOWN -> new Model(model, 0, 0);
                case UP -> new Model(model, 2, 0);
                case NORTH -> new Model(model, 3, 0);
                case EAST -> new Model(model, 3, 1);
                case SOUTH -> new Model(model, 3, 2);
                case WEST -> new Model(model, 3, 3);
            };
        }

        /** A model drawn facing north, turned to face {@code side}. */
        public static Model fromNorth(ResourceLocation model, Direction side) {
            return switch (side) {
                case DOWN -> new Model(model, 1, 0);
                case UP -> new Model(model, 3, 0);
                case NORTH -> new Model(model, 0, 0);
                case EAST -> new Model(model, 0, 1);
                case SOUTH -> new Model(model, 0, 2);
                case WEST -> new Model(model, 0, 3);
            };
        }
    }
}
