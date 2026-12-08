package me.lotusfx.hyperfactions.api.model;

import java.util.Objects;

/**
 * Platform-neutral location. The world is stored as a string so it can be persisted and
 * moved between platform implementations.
 */
public final class Location {
    private final String world;
    private final double x;
    private final double y;
    private final double z;
    private final float yaw;
    private final float pitch;

    public Location(final String world, final double x, final double y, final double z,
                    final float yaw, final float pitch) {
        this.world = Objects.requireNonNull(world, "world");
        if (!Double.isFinite(x) || !Double.isFinite(y) || !Double.isFinite(z)) {
            throw new IllegalArgumentException("location coordinates must be finite");
        }
        this.x = x;
        this.y = y;
        this.z = z;
        this.yaw = yaw;
        this.pitch = pitch;
    }

    public static Location of(final String world, final double x, final double y, final double z) {
        return new Location(world, x, y, z, 0.0F, 0.0F);
    }

    public String getWorld() {
        return world;
    }

    public double getX() {
        return x;
    }

    public double getY() {
        return y;
    }

    public double getZ() {
        return z;
    }

    public float getYaw() {
        return yaw;
    }

    public float getPitch() {
        return pitch;
    }

    public ChunkKey toChunkKey() {
        return ChunkKey.ofBlock(world, x, z);
    }

    public double distanceSquared(final Location other) {
        if (!world.equals(other.world)) {
            return Double.POSITIVE_INFINITY;
        }
        final double dx = x - other.x;
        final double dy = y - other.y;
        final double dz = z - other.z;
        return dx * dx + dy * dy + dz * dz;
    }

    public Location withWorld(final String newWorld) {
        return new Location(newWorld, x, y, z, yaw, pitch);
    }

    public Location withRotation(final float newYaw, final float newPitch) {
        return new Location(world, x, y, z, newYaw, newPitch);
    }

    @Override
    public boolean equals(final Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof Location)) {
            return false;
        }
        final Location that = (Location) other;
        return Double.compare(that.x, x) == 0
                && Double.compare(that.y, y) == 0
                && Double.compare(that.z, z) == 0
                && Float.compare(that.yaw, yaw) == 0
                && Float.compare(that.pitch, pitch) == 0
                && world.equals(that.world);
    }

    @Override
    public int hashCode() {
        return Objects.hash(world, x, y, z, yaw, pitch);
    }

    @Override
    public String toString() {
        return world + " " + x + ", " + y + ", " + z + " (" + yaw + ", " + pitch + ')';
    }
}
