package me.lotusfx.hyperfactions.api.model;

import java.util.Objects;

/**
 * Identifies one chunk in one world. The world string is the platform's stable world
 * identifier (Bukkit world name, Sponge world key, or Minecraft dimension key).
 */
public final class ChunkKey implements Comparable<ChunkKey> {
    private final String world;
    private final int x;
    private final int z;

    public ChunkKey(final String world, final int x, final int z) {
        this.world = Objects.requireNonNull(world, "world");
        this.x = x;
        this.z = z;
    }

    public static ChunkKey ofBlock(final String world, final double blockX, final double blockZ) {
        return new ChunkKey(world, Math.floorDiv((int) Math.floor(blockX), 16),
                Math.floorDiv((int) Math.floor(blockZ), 16));
    }

    public static ChunkKey parse(final String value) {
        if (value == null) {
            throw new IllegalArgumentException("chunk key is null");
        }
        final String trimmed = value.trim();
        final int first = trimmed.indexOf(':');
        final int second = trimmed.indexOf(':', first + 1);
        if (first <= 0 || second <= first) {
            throw new IllegalArgumentException("invalid chunk key: " + value);
        }
        return new ChunkKey(trimmed.substring(0, first),
                Integer.parseInt(trimmed.substring(first + 1, second)),
                Integer.parseInt(trimmed.substring(second + 1)));
    }

    public String getWorld() {
        return world;
    }

    public int getX() {
        return x;
    }

    public int getZ() {
        return z;
    }

    public int getBlockX() {
        return x << 4;
    }

    public int getBlockZ() {
        return z << 4;
    }

    public ChunkKey relative(final int deltaX, final int deltaZ) {
        return new ChunkKey(world, x + deltaX, z + deltaZ);
    }

    @Override
    public int compareTo(final ChunkKey other) {
        int result = world.compareTo(other.world);
        if (result == 0) {
            result = Integer.compare(x, other.x);
        }
        if (result == 0) {
            result = Integer.compare(z, other.z);
        }
        return result;
    }

    @Override
    public boolean equals(final Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof ChunkKey)) {
            return false;
        }
        final ChunkKey that = (ChunkKey) other;
        return x == that.x && z == that.z && world.equals(that.world);
    }

    @Override
    public int hashCode() {
        return Objects.hash(world, x, z);
    }

    @Override
    public String toString() {
        return world + ':' + x + ':' + z;
    }
}
