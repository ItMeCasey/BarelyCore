package com.itmecasey.barelycore.api.pipe;

/**
 * An axis-aligned box in block pixel space, where one block is 16 by 16 by 16 pixels.
 *
 * @param minX west edge
 * @param minY bottom edge
 * @param minZ north edge
 * @param maxX east edge
 * @param maxY top edge
 * @param maxZ south edge
 */
public record PipeBox(double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {

    /** Straight-line distance from a point to the nearest point of the box; 0 if inside. */
    public double distanceTo(double x, double y, double z) {
        double dx = Math.max(Math.max(minX - x, 0.0), x - maxX);
        double dy = Math.max(Math.max(minY - y, 0.0), y - maxY);
        double dz = Math.max(Math.max(minZ - z, 0.0), z - maxZ);
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    /** Whether the two boxes share volume; boxes that only touch do not count. */
    public boolean overlaps(PipeBox other) {
        return minX < other.maxX && maxX > other.minX
                && minY < other.maxY && maxY > other.minY
                && minZ < other.maxZ && maxZ > other.minZ;
    }

    /**
     * Where a ray first enters the box.
     *
     * @return the distance along the ray in multiples of the direction, or {@code NaN} if it misses
     *         (or the box lies behind the origin)
     */
    public double rayEntry(double ox, double oy, double oz, double dx, double dy, double dz) {
        double near = 0.0;
        double far = Double.POSITIVE_INFINITY;
        double[] origin = {ox, oy, oz};
        double[] dir = {dx, dy, dz};
        double[] lo = {minX, minY, minZ};
        double[] hi = {maxX, maxY, maxZ};
        for (int i = 0; i < 3; i++) {
            if (Math.abs(dir[i]) < 1.0e-12) {
                if (origin[i] < lo[i] || origin[i] > hi[i]) {
                    return Double.NaN;
                }
                continue;
            }
            double t1 = (lo[i] - origin[i]) / dir[i];
            double t2 = (hi[i] - origin[i]) / dir[i];
            near = Math.max(near, Math.min(t1, t2));
            far = Math.min(far, Math.max(t1, t2));
            if (near > far) {
                return Double.NaN;
            }
        }
        return near;
    }

    /** Whether the box has any volume; a flat or inside-out one is not drawn. */
    public boolean hasVolume() {
        return maxX > minX && maxY > minY && maxZ > minZ;
    }

    /** This box, drawn for the bottom of a block, turned to sit the same way on {@code side}. */
    public PipeBox turnedTo(PipeFace side) {
        return switch (side) {
            case DOWN -> this;
            case UP -> new PipeBox(minX, 16 - maxY, 16 - maxZ, maxX, 16 - minY, 16 - minZ);
            case NORTH -> new PipeBox(minX, 16 - maxZ, minY, maxX, 16 - minZ, maxY);
            case SOUTH -> new PipeBox(16 - maxX, 16 - maxZ, 16 - maxY, 16 - minX, 16 - minZ, 16 - minY);
            case WEST -> new PipeBox(minY, 16 - maxZ, 16 - maxX, maxY, 16 - minZ, 16 - minX);
            case EAST -> new PipeBox(16 - maxY, 16 - maxZ, minX, 16 - minY, 16 - minZ, maxX);
        };
    }
}
