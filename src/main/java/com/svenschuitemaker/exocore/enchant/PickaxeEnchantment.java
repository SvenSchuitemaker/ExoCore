package com.svenschuitemaker.exocore.enchant;

import org.bukkit.Material;
import java.util.Arrays;
import java.util.List;

public enum PickaxeEnchantment implements CustomEnchantment {
    EFFICIENCY("efficiency", "Efficiency", Material.SUGAR, 5, EnchantmentRarity.SIMPLE, "Increases mining speed."),
    HEAVY_EFFICIENCY("heavy-efficiency", "Heavy Efficiency", Material.GOLDEN_PICKAXE, 5, EnchantmentRarity.UNCOMMON, "Adds mining speed.", "efficiency"),
    ABSOLUTE_EFFICIENCY("absolute-efficiency", "Absolute Efficiency", Material.DIAMOND_PICKAXE, 6, EnchantmentRarity.ELITE, "Adds further mining speed.", "heavy-efficiency"),
    MOMENTOUS_EFFICIENCY("momentous-efficiency", "Momentous Efficiency", Material.NETHERITE_PICKAXE, 6, EnchantmentRarity.ULTIMATE, "Increases mining speed further.", "absolute-efficiency"),
    MOMENTUM("momentum", "Momentum", Material.LIGHTNING_ROD, 5, EnchantmentRarity.LEGENDARY, "Sometimes grants a temporary Haste boost while mining.", "momentous-efficiency"),
    BLOCKBREAKER("blockbreaker", "Blockbreaker", Material.IRON_PICKAXE, 5, EnchantmentRarity.SIMPLE, "Can break a short line of mine nodes."),
    FRACTURE("fracture", "Fracture", Material.PISTON, 6, EnchantmentRarity.UNCOMMON, "Can break a vertical column of mine nodes.", "blockbreaker"),
    SHATTER("shatter", "Shatter", Material.TNT, 6, EnchantmentRarity.ELITE, "Can break nearby mine nodes.", "fracture"),
    POWERBALL("powerball", "Powerball", Material.FIRE_CHARGE, 5, EnchantmentRarity.ULTIMATE, "Can mine a tunnel in the direction you face.", "shatter"),
    EXPERIENCE("experience", "Experience", Material.EXPERIENCE_BOTTLE, 5, EnchantmentRarity.SIMPLE, "Increases player Mining XP."),
    KNOWLEDGE_SURGE("knowledge-surge", "Knowledge Surge", Material.BOOK, 5, EnchantmentRarity.UNCOMMON, "Adds a bonus to player Mining XP.", "experience"),
    STELLAR_INSIGHT("stellar-insight", "Stellar Insight", Material.NETHER_STAR, 5, EnchantmentRarity.LEGENDARY, "Adds a larger bonus to player Mining XP.", "energy-flow"),
    ENERGY_FLOW("energy-flow", "Energy Flow", Material.GLOWSTONE_DUST, 5, EnchantmentRarity.ELITE, "Increases XP stored on the pickaxe for the Forge.", "knowledge-surge"),
    LUCKY("lucky", "Lucky", Material.RABBIT_FOOT, 3, EnchantmentRarity.SIMPLE, "Sometimes grants extra ore drops."),
    ORE_HARVEST("ore-harvest", "Ore Harvest", Material.EMERALD, 5, EnchantmentRarity.UNCOMMON, "Increases ore drops.", "lucky"),
    CRYSTAL_SEEKER("crystal-seeker", "Crystal Seeker", Material.AMETHYST_SHARD, 5, EnchantmentRarity.ELITE, "Can discover unrefined gems.", "ore-harvest"),
    CREDIT_PULSE("credit-pulse", "Credit Pulse", Material.SUNFLOWER, 5, EnchantmentRarity.ULTIMATE, "Can discover bonus Credits.", "crystal-seeker"),
    COSMIC_LUCK("cosmic-luck", "Cosmic Luck", Material.CHEST, 6, EnchantmentRarity.LEGENDARY, "Can discover Ancient Fragments.", "credit-pulse"),
    FORGE_HEART("forge-heart", "Forge Heart", Material.BLAST_FURNACE, 5, EnchantmentRarity.GODLY, "Can automatically smelt mined ore.", "cosmic-luck", "momentum");

    private final String key, displayName, description;
    private final Material icon;
    private final int defaultMaxLevel;
    private final EnchantmentRarity tier;
    private final List<String> prerequisites;
    PickaxeEnchantment(String key, String displayName, Material icon, int defaultMaxLevel,
                       EnchantmentRarity tier, String description, String... prerequisites) {
        this.key = key; this.displayName = displayName; this.icon = icon;
        this.defaultMaxLevel = defaultMaxLevel; this.tier = tier; this.description = description;
        this.prerequisites = List.of(prerequisites);
    }
    public String key() { return key; }
    public String displayName() { return displayName; }
    public Material icon() { return icon; }
    public int defaultMaxLevel() { return defaultMaxLevel; }
    public EnchantmentRarity tier() { return tier; }
    public String description() { return description; }
    public List<String> prerequisites() { return prerequisites; }
    public static PickaxeEnchantment parse(String value) {
        if (value == null) return null;
        return Arrays.stream(values())
                .filter(e -> e.key.equalsIgnoreCase(value) || e.name().equalsIgnoreCase(value))
                .findFirst().orElse(null);
    }
}
