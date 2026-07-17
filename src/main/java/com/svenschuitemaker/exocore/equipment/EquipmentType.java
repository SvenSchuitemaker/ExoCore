package com.svenschuitemaker.exocore.equipment;

import org.bukkit.Material;

public enum EquipmentType {
    WEAPON("weapon", "Weapon", Material.NETHERITE_SWORD),
    HELMET("helmet", "Helmet", Material.NETHERITE_HELMET),
    CHESTPLATE("chestplate", "Chestplate", Material.NETHERITE_CHESTPLATE),
    LEGGINGS("leggings", "Leggings", Material.NETHERITE_LEGGINGS),
    BOOTS("boots", "Boots", Material.NETHERITE_BOOTS);

    private final String key;
    private final String displayName;
    private final Material fallbackMaterial;

    EquipmentType(String key, String displayName, Material fallbackMaterial) {
        this.key = key;
        this.displayName = displayName;
        this.fallbackMaterial = fallbackMaterial;
    }

    public String key() {
        return key;
    }

    public String displayName() {
        return displayName;
    }

    public Material fallbackMaterial() {
        return fallbackMaterial;
    }

    public boolean isArmor() {
        return this != WEAPON;
    }

    public static EquipmentType parse(String value) {
        if (value == null) {
            return null;
        }

        for (EquipmentType type : values()) {
            if (type.key.equalsIgnoreCase(value)
                    || type.name().equalsIgnoreCase(value)) {
                return type;
            }
        }

        if (value.equalsIgnoreCase("sword")
                || value.equalsIgnoreCase("blade")) {
            return WEAPON;
        }

        return null;
    }
}
