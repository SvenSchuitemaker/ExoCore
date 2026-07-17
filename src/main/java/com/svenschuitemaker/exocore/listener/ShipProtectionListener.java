package com.svenschuitemaker.exocore.listener;

import com.svenschuitemaker.exocore.ship.ShipService;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.plugin.java.JavaPlugin;

public final class ShipProtectionListener implements Listener {
    private final JavaPlugin plugin;
    private final ShipService shipService;

    public ShipProtectionListener(JavaPlugin plugin, ShipService shipService) {
        this.plugin = plugin;
        this.shipService = shipService;
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        protect(event.getPlayer(), event.getBlock().getLocation(), event);
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        protect(event.getPlayer(), event.getBlock().getLocation(), event);
    }

    private void protect(Player player, org.bukkit.Location location, org.bukkit.event.Cancellable event) {
        String shipWorld = plugin.getConfig().getString("worlds.ship-world", "exocore_ships");
        if (location.getWorld() == null || !location.getWorld().getName().equals(shipWorld)) return;
        if (player.hasPermission("exocore.admin")) return;
        if (!shipService.isInsideOwnShip(player, location)) {
            event.setCancelled(true);
            player.sendMessage(ChatColor.RED + "You cannot build outside your own ship sector.");
        }
    }
}
