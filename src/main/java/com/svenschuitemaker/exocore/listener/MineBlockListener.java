package com.svenschuitemaker.exocore.listener;

import com.svenschuitemaker.exocore.mine.MineRegion;
import com.svenschuitemaker.exocore.mine.MineService;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;

public final class MineBlockListener implements Listener {

    private final MineService mineService;

    public MineBlockListener(MineService mineService) {
        this.mineService = mineService;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        MineRegion mine = mineService.findMine(event.getBlock().getLocation());

        if (mine == null) {
            return;
        }

        Material material = event.getBlock().getType();
        boolean node = mineService.isNodeMaterial(mine.type(), material);

        /*
         * Admin bypass only allows editing normal blocks inside the mine.
         * Matching ore nodes still use the ExoCore node system, even for OPs.
         */
        if (!node) {
            if (event.getPlayer().hasPermission("exocore.admin.bypass")) {
                return;
            }

            event.setCancelled(true);
            event.getPlayer().sendMessage(
                    ChatColor.RED + "You can only mine ore nodes in this area."
            );
            return;
        }

        // Stop all vanilla drops, experience and normal block destruction.
        event.setCancelled(true);
        event.setDropItems(false);
        event.setExpToDrop(0);

        mineService.handleNodeBreak(
                event.getPlayer(),
                event.getBlock(),
                mine
        );
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        MineRegion mine = mineService.findMine(
                event.getBlockPlaced().getLocation()
        );

        if (mine == null) {
            return;
        }

        if (event.getPlayer().hasPermission("exocore.admin.bypass")) {
            return;
        }

        event.setCancelled(true);
        event.getPlayer().sendMessage(
                ChatColor.RED + "You cannot place blocks inside a mine area."
        );
    }
}
