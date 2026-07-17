package com.svenschuitemaker.exocore.enchant.gui;

import org.bukkit.Material;

public enum EnchantmentCategory {

    PICKAXE("Pickaxe", Material.DIAMOND_PICKAXE, "Mining and resource abilities"),
    WEAPON("Weapon", Material.NETHERITE_SWORD, "Combat and offensive abilities"),
    HELMET("Helmet", Material.DIAMOND_HELMET, "Vision and defensive abilities"),
    CHESTPLATE("Chestplate", Material.DIAMOND_CHESTPLATE, "Core defensive abilities"),
    LEGGINGS("Leggings", Material.DIAMOND_LEGGINGS, "Movement and energy abilities"),
    BOOTS("Boots", Material.DIAMOND_BOOTS, "Mobility and landing abilities");

    private final String displayName;
    private final Material icon;
    private final String description;

    EnchantmentCategory(
            String displayName,
            Material icon,
            String description
    ) {
        this.displayName = displayName;
        this.icon = icon;
        this.description = description;
    }

    public String displayName() {
        return displayName;
    }

    public Material icon() {
        return icon;
    }

    public String description() {
        return description;
    }
}
