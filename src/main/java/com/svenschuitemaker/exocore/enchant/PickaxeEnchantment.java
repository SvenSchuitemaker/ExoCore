package com.svenschuitemaker.exocore.enchant;

import org.bukkit.Material;

import java.util.Arrays;

public enum PickaxeEnchantment implements CustomEnchantment {

    FORTUNE(
            "fortune",
            "Fortune",
            Material.EMERALD,
            10
    ),

    EFFICIENCY(
            "efficiency",
            "Efficiency",
            Material.SUGAR,
            10
    ),

    GEM_FINDER(
            "gem-finder",
            "Gem Finder",
            Material.AMETHYST_SHARD,
            8
    ),

    AUTO_SMELT(
            "auto-smelt",
            "Auto Smelt",
            Material.BLAST_FURNACE,
            5
    ),

    EXPERIENCE_BOOST(
            "experience-boost",
            "Experience Boost",
            Material.EXPERIENCE_BOTTLE,
            10
    ),

    CREDIT_FINDER(
            "credit-finder",
            "Credit Finder",
            Material.SUNFLOWER,
            5
    ),

    EXPLOSIVE(
            "explosive",
            "Explosive",
            Material.TNT,
            5
    ),

    LASER(
            "laser",
            "Laser",
            Material.END_ROD,
            5
    ),

    JACKHAMMER(
            "jackhammer",
            "Jackhammer",
            Material.PISTON,
            5
    ),

    DRILL(
            "drill",
            "Drill",
            Material.DRIPSTONE_BLOCK,
            5
    ),

    LUCKY_MINER(
            "lucky-miner",
            "Lucky Miner",
            Material.RABBIT_FOOT,
            8
    ),

    ENERGY_SURGE(
            "energy-surge",
            "Energy Surge",
            Material.LIGHTNING_ROD,
            5
    ),

    TREASURE_HUNTER(
            "treasure-hunter",
            "Treasure Hunter",
            Material.CHEST,
            5
    );

    private final String key;
    private final String displayName;
    private final Material icon;
    private final int defaultMaxLevel;

    PickaxeEnchantment(
            String key,
            String displayName,
            Material icon,
            int defaultMaxLevel
    ) {
        this.key = key;
        this.displayName = displayName;
        this.icon = icon;
        this.defaultMaxLevel = defaultMaxLevel;
    }

    public String key() {
        return key;
    }

    public String displayName() {
        return displayName;
    }

    public Material icon() {
        return icon;
    }

    public int defaultMaxLevel() {
        return defaultMaxLevel;
    }

    public static PickaxeEnchantment parse(String value) {
        if (value == null) {
            return null;
        }

        /*
         * Backwards compatibility:
         * Old commands or stored references using token-finder
         * are interpreted as Credit Finder.
         */
        if (value.equalsIgnoreCase("token-finder")
                || value.equalsIgnoreCase("TOKEN_FINDER")) {
            return CREDIT_FINDER;
        }

        return Arrays.stream(values())
                .filter(enchantment ->
                        enchantment.key.equalsIgnoreCase(value)
                                || enchantment.name().equalsIgnoreCase(value)
                )
                .findFirst()
                .orElse(null);
    }
}