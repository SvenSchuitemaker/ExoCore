package com.svenschuitemaker.exocore.listener;

import com.svenschuitemaker.exocore.mine.MineRegion;
import com.svenschuitemaker.exocore.mine.MineService;
import com.svenschuitemaker.exocore.mine.MineType;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerTeleportEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class MineRegionListener implements Listener {

    private final MineService mineService;
    private final Map<UUID, MineType> currentMine = new HashMap<>();

    public MineRegionListener(MineService mineService) {
        this.mineService = mineService;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        updateMine(event.getPlayer(), event.getPlayer().getLocation(), false);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onMove(PlayerMoveEvent event) {
        if (event.getTo() == null || sameBlock(event.getFrom(), event.getTo())) {
            return;
        }
        updateMine(event.getPlayer(), event.getTo(), true);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onTeleport(PlayerTeleportEvent event) {
        if (event.getTo() != null) {
            updateMine(event.getPlayer(), event.getTo(), true);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        currentMine.remove(event.getPlayer().getUniqueId());
    }

    private void updateMine(Player player, Location location, boolean showTitle) {
        MineRegion region = mineService.findMine(location);
        MineType next = region == null ? null : region.type();
        MineType previous = currentMine.get(player.getUniqueId());

        if (next == previous) {
            return;
        }

        if (next == null) {
            currentMine.remove(player.getUniqueId());
            return;
        }

        currentMine.put(player.getUniqueId(), next);
        if (showTitle) {
            showMineTitle(player, next);
        }
    }

    private void showMineTitle(Player player, MineType type) {
        String title = ChatColor.translateAlternateColorCodes('&',
                "&l" + type.displayName().toUpperCase() + " MINE");
        String subtitle = ChatColor.translateAlternateColorCodes('&',
                "&7Mining Level " + mineService.requiredLevel(type) + " Area");
        player.sendTitle(type.color() + title, subtitle, 10, 50, 15);
    }

    private boolean sameBlock(Location from, Location to) {
        return from.getWorld() == to.getWorld()
                && from.getBlockX() == to.getBlockX()
                && from.getBlockY() == to.getBlockY()
                && from.getBlockZ() == to.getBlockZ();
    }
}
