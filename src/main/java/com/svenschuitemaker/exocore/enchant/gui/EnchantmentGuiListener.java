package com.svenschuitemaker.exocore.enchant.gui;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;

public final class EnchantmentGuiListener implements Listener {

    private final EnchantmentGuiService guiService;

    public EnchantmentGuiListener(
            EnchantmentGuiService guiService
    ) {
        this.guiService = guiService;
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onInventoryClick(InventoryClickEvent event) {
        Inventory topInventory = event.getView().getTopInventory();

        if (!(topInventory.getHolder()
                instanceof EnchantmentGuiHolder holder)) {
            return;
        }

        event.setCancelled(true);

        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }

        int slot = event.getRawSlot();
        if (slot < 0 || slot >= topInventory.getSize()) {
            return;
        }

        if (holder.view() == EnchantmentGuiHolder.View.CATEGORIES) {
            handleCategoryMenu(player, slot);
            return;
        }

        handleEnchantmentMenu(player, holder, slot);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onInventoryDrag(InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder()
                instanceof EnchantmentGuiHolder) {
            event.setCancelled(true);
        }
    }

    private void handleCategoryMenu(
            Player player,
            int slot
    ) {
        EnchantmentCategory category = switch (slot) {
            case 10 -> EnchantmentCategory.PICKAXE;
            case 11 -> EnchantmentCategory.WEAPON;
            case 12 -> EnchantmentCategory.HELMET;
            case 14 -> EnchantmentCategory.CHESTPLATE;
            case 15 -> EnchantmentCategory.LEGGINGS;
            case 16 -> EnchantmentCategory.BOOTS;
            default -> null;
        };

        if (category != null) {
            guiService.openCategory(player, category, 0);
            return;
        }

        if (slot == 22) {
            player.closeInventory();
        }
    }

    private void handleEnchantmentMenu(
            Player player,
            EnchantmentGuiHolder holder,
            int slot
    ) {
        if (slot == 45) {
            guiService.openCategories(player);
            return;
        }

        if (slot == 48 && holder.page() > 0) {
            guiService.openCategory(
                    player,
                    holder.category(),
                    holder.page() - 1
            );
            return;
        }

        if (slot == 49) {
            player.closeInventory();
            return;
        }

        if (slot == 50) {
            guiService.openCategory(
                    player,
                    holder.category(),
                    holder.page() + 1
            );
        }
    }
}
