package com.svenschuitemaker.exocore.mine;

import org.bukkit.Location;

public record MineRegion(
        MineType type,
        String worldName,
        int minX,
        int minY,
        int minZ,
        int maxX,
        int maxY,
        int maxZ
) {
    public boolean contains(Location location) {
        return location.getWorld() != null
                && location.getWorld().getName().equals(worldName)
                && location.getBlockX() >= minX && location.getBlockX() <= maxX
                && location.getBlockY() >= minY && location.getBlockY() <= maxY
                && location.getBlockZ() >= minZ && location.getBlockZ() <= maxZ;
    }
}
