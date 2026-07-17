package com.svenschuitemaker.exocore.player;

import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

public final class LevelRewardGuiHolder implements InventoryHolder {

    public enum View {
        LEVELS,
        EDITOR
    }

    private final View view;
    private final int page;
    private final int level;

    public LevelRewardGuiHolder(View view, int page, int level) {
        this.view = view;
        this.page = Math.max(0, page);
        this.level = level;
    }

    public View view() {
        return view;
    }

    public int page() {
        return page;
    }

    public int level() {
        return level;
    }

    @Override
    public Inventory getInventory() {
        return null;
    }
}
