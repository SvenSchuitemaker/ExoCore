package com.svenschuitemaker.exocore.enchant;

import org.bukkit.Material;

import java.util.Locale;

public enum EnchantmentPowerup {
    PERFECT_ROLL(
            "perfect-roll",
            "Perfect Roll",
            Material.NETHER_STAR,
            "All displayed enchantments become 100% success."
    ),
    ALL_IN(
            "all-in",
            "All In",
            Material.END_CRYSTAL,
            "Attempts every available enchantment once."
    ),
    DOUBLE_TAP(
            "double-tap",
            "Double Tap",
            Material.ECHO_SHARD,
            "The next successful enchantment gains 2 levels."
    ),
    REROLL(
            "reroll",
            "Reroll",
            Material.RECOVERY_COMPASS,
            "Replaces every current option without consuming energy."
    ),
    OVERDRIVE(
            "overdrive",
            "Overdrive",
            Material.NETHERITE_UPGRADE_SMITHING_TEMPLATE,
            "The next successful enchantment becomes max level."
    ),
    SLOPPY_SECONDS(
            "sloppy-seconds",
            "Sloppy Seconds",
            Material.RABBIT_FOOT,
            "Choose 2 different enchantments. Both are attempted."
    ),
    W(
            "w",
            "W",
            Material.TOTEM_OF_UNDYING,
            "The next selected enchantment is guaranteed to succeed."
    );

    private final String key;
    private final String displayName;
    private final Material defaultIcon;
    private final String description;

    EnchantmentPowerup(
            String key,
            String displayName,
            Material defaultIcon,
            String description
    ) {
        this.key = key;
        this.displayName = displayName;
        this.defaultIcon = defaultIcon;
        this.description = description;
    }

    public String key() { return key; }
    public String displayName() { return displayName; }
    public Material defaultIcon() { return defaultIcon; }
    public String description() { return description; }

    public static EnchantmentPowerup parse(String value) {
        if (value == null || value.isBlank()) return null;
        String normalized = value.trim().toLowerCase(Locale.ROOT).replace('_', '-');
        for (EnchantmentPowerup powerup : values()) {
            if (powerup.key.equals(normalized)) return powerup;
        }
        return null;
    }
}
