package com.svenschuitemaker.exocore.enchant.gui;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;

public final class EnchantmentAdminGuiListener implements Listener {

    private final EnchantmentAdminGuiService guiService;

    public EnchantmentAdminGuiListener(
            EnchantmentAdminGuiService guiService
    ) {
        this.guiService = guiService;
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder()
                instanceof EnchantmentAdminGuiHolder holder)) {
            return;
        }

        event.setCancelled(true);

        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }

        if (event.getRawSlot() < 0
                || event.getRawSlot() >= event.getInventory().getSize()) {
            return;
        }

        guiService.handleClick(
                player,
                holder,
                event.getRawSlot(),
                event.getClick()
        );
    }

    @EventHandler
    public void onInventoryDrag(InventoryDragEvent event) {
        if (event.getInventory().getHolder()
                instanceof EnchantmentAdminGuiHolder) {
            event.setCancelled(true);
        }
    }
}
