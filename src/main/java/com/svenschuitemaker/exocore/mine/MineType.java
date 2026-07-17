package com.svenschuitemaker.exocore.mine;

import org.bukkit.ChatColor;
import org.bukkit.Material;

import java.util.Locale;

public enum MineType {
    COAL("Coal", ChatColor.DARK_GRAY, Material.COAL_ORE, "coal_chunk"),
    IRON("Iron", ChatColor.GRAY, Material.IRON_ORE, "unrefined_iron"),
    LAPIS("Lapis", ChatColor.BLUE, Material.LAPIS_ORE, "lapis_fragment"),
    REDSTONE("Redstone", ChatColor.RED, Material.REDSTONE_ORE, "redstone_component"),
    GOLD("Gold", ChatColor.GOLD, Material.GOLD_ORE, "unrefined_gold"),
    DIAMOND("Diamond", ChatColor.AQUA, Material.DIAMOND_ORE, "diamond_fragment");

    private final String displayName;
    private final ChatColor color;
    private final Material oreMaterial;
    private final String itemId;

    MineType(String displayName, ChatColor color, Material oreMaterial, String itemId) {
        this.displayName = displayName;
        this.color = color;
        this.oreMaterial = oreMaterial;
        this.itemId = itemId;
    }

    public String displayName() { return displayName; }
    public ChatColor color() { return color; }
    public Material oreMaterial() { return oreMaterial; }
    public String itemId() { return itemId; }
    public String key() { return name().toLowerCase(Locale.ROOT); }

    public static MineType parse(String value) {
        if (value == null) return null;
        try {
            return valueOf(value.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }
}
