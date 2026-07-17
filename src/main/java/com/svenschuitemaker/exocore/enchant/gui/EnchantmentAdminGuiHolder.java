package com.svenschuitemaker.exocore.enchant.gui;

import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

public final class EnchantmentAdminGuiHolder implements InventoryHolder {

    public enum View {
        MAIN,
        ITEMS,
        EVENTS,
        MINING_EVENTS,
        SETTINGS_CATEGORIES,
        ENCHANTMENTS,
        ENCHANTMENT_EDITOR,
        FORGE_EVENT_EDITOR,
        MINING_EVENT_EDITOR,
        EVENT_HISTORY,
        GLOBAL_MODIFIERS,
        CONFIRM_EVENT_REPLACE
    }

    private final View view;
    private final EnchantmentCategory category;
    private final int page;
    private final String enchantmentKey;

    public EnchantmentAdminGuiHolder(
            View view,
            EnchantmentCategory category,
            int page,
            String enchantmentKey
    ) {
        this.view = view;
        this.category = category;
        this.page = Math.max(0, page);
        this.enchantmentKey = enchantmentKey;
    }

    public View view() {
        return view;
    }

    public EnchantmentCategory category() {
        return category;
    }

    public int page() {
        return page;
    }

    public String enchantmentKey() {
        return enchantmentKey;
    }

    @Override
    public Inventory getInventory() {
        return null;
    }
}
