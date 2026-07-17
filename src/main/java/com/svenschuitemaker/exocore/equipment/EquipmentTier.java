package com.svenschuitemaker.exocore.equipment;

import org.bukkit.Material;

import java.util.Locale;

public enum EquipmentTier {

    LEATHER("leather", "Leather", 10),
    CHAIN("chain", "Chain", 30),
    GOLD("gold", "Gold", 45),
    DIAMOND("diamond", "Diamond", 70),
    NETHERITE("netherite", "Netherite", 90);

    private final String key;
    private final String displayName;
    private final int defaultRequiredMiningLevel;

    EquipmentTier(
            String key,
            String displayName,
            int defaultRequiredMiningLevel
    ) {
        this.key = key;
        this.displayName = displayName;
        this.defaultRequiredMiningLevel = defaultRequiredMiningLevel;
    }

    public String key() {
        return key;
    }

    public String displayName() {
        return displayName;
    }

    public int defaultRequiredMiningLevel() {
        return defaultRequiredMiningLevel;
    }

    public Material materialFor(EquipmentType type) {
        return switch (type) {
            case WEAPON -> switch (this) {
                case LEATHER -> Material.WOODEN_SWORD;
                case CHAIN -> Material.STONE_SWORD;
                case GOLD -> Material.GOLDEN_SWORD;
                case DIAMOND -> Material.DIAMOND_SWORD;
                case NETHERITE -> Material.NETHERITE_SWORD;
            };
            case HELMET -> switch (this) {
                case LEATHER -> Material.LEATHER_HELMET;
                case CHAIN -> Material.CHAINMAIL_HELMET;
                case GOLD -> Material.GOLDEN_HELMET;
                case DIAMOND -> Material.DIAMOND_HELMET;
                case NETHERITE -> Material.NETHERITE_HELMET;
            };
            case CHESTPLATE -> switch (this) {
                case LEATHER -> Material.LEATHER_CHESTPLATE;
                case CHAIN -> Material.CHAINMAIL_CHESTPLATE;
                case GOLD -> Material.GOLDEN_CHESTPLATE;
                case DIAMOND -> Material.DIAMOND_CHESTPLATE;
                case NETHERITE -> Material.NETHERITE_CHESTPLATE;
            };
            case LEGGINGS -> switch (this) {
                case LEATHER -> Material.LEATHER_LEGGINGS;
                case CHAIN -> Material.CHAINMAIL_LEGGINGS;
                case GOLD -> Material.GOLDEN_LEGGINGS;
                case DIAMOND -> Material.DIAMOND_LEGGINGS;
                case NETHERITE -> Material.NETHERITE_LEGGINGS;
            };
            case BOOTS -> switch (this) {
                case LEATHER -> Material.LEATHER_BOOTS;
                case CHAIN -> Material.CHAINMAIL_BOOTS;
                case GOLD -> Material.GOLDEN_BOOTS;
                case DIAMOND -> Material.DIAMOND_BOOTS;
                case NETHERITE -> Material.NETHERITE_BOOTS;
            };
        };
    }

    public static EquipmentTier parse(String value) {
        if (value == null) {
            return null;
        }

        for (EquipmentTier tier : values()) {
            if (tier.key.equalsIgnoreCase(value)
                    || tier.name().equalsIgnoreCase(value)) {
                return tier;
            }
        }

        if (value.equalsIgnoreCase("chainmail")) {
            return CHAIN;
        }
        if (value.equalsIgnoreCase("golden")) {
            return GOLD;
        }
        if (value.equalsIgnoreCase("netherrite")) {
            return NETHERITE;
        }

        return null;
    }

    public static EquipmentTier highestUnlocked(int miningLevel) {
        EquipmentTier highest = null;

        for (EquipmentTier tier : values()) {
            if (miningLevel >= tier.defaultRequiredMiningLevel) {
                highest = tier;
            }
        }

        return highest;
    }
}
