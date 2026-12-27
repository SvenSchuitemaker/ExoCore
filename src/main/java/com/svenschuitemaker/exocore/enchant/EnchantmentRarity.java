package com.svenschuitemaker.exocore.enchant;

import org.bukkit.ChatColor;

public enum EnchantmentRarity {
    COMMON("common", ChatColor.WHITE, 100, 0.0D),
    SIMPLE("simple", ChatColor.WHITE, 100, 0.0D),
    UNCOMMON("uncommon", ChatColor.GREEN, 75, -3.0D),
    RARE("rare", ChatColor.BLUE, 60, -5.0D),
    ELITE("elite", ChatColor.BLUE, 45, -7.0D),
    EPIC("epic", ChatColor.DARK_PURPLE, 30, -10.0D),
    ULTIMATE("ultimate", ChatColor.YELLOW, 25, -10.0D),
    LEGENDARY("legendary", ChatColor.GOLD, 12, -15.0D),
    MYTHIC("mythic", ChatColor.LIGHT_PURPLE, 4, -20.0D),
    GODLY("godly", ChatColor.RED, 4, -20.0D);

    private final String key;
    private final ChatColor color;
    private final int defaultWeight;
    private final double defaultSuccessModifier;

    EnchantmentRarity(String key, ChatColor color, int defaultWeight, double defaultSuccessModifier) {
        this.key = key;
        this.color = color;
        this.defaultWeight = defaultWeight;
        this.defaultSuccessModifier = defaultSuccessModifier;
    }

    public String key() { return key; }
    public ChatColor color() { return color; }
    public int defaultWeight() { return defaultWeight; }
    public double defaultSuccessModifier() { return defaultSuccessModifier; }

    public static EnchantmentRarity parse(String value) {
        if (value == null) return COMMON;
        for (EnchantmentRarity rarity : values()) {
            if (rarity.key.equalsIgnoreCase(value) || rarity.name().equalsIgnoreCase(value)) return rarity;
        }
        return COMMON;
    }
}
