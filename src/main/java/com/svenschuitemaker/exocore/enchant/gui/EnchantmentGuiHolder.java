package com.svenschuitemaker.exocore.enchant.gui;

import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

public final class EnchantmentGuiHolder implements InventoryHolder {

    public enum View {
        CATEGORIES,
        ENCHANTMENTS
    }

    private final View view;
    private final EnchantmentCategory category;
    private final int page;

    public EnchantmentGuiHolder(
            View view,
            EnchantmentCategory category,
            int page
    ) {
        this.view = view;
        this.category = category;
        this.page = page;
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

    @Override
    public Inventory getInventory() {
        return null;
    }
}
