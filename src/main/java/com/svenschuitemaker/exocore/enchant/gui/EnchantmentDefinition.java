package com.svenschuitemaker.exocore.enchant.gui;

import org.bukkit.Material;

import java.util.Set;

public record EnchantmentDefinition(
        String key,
        String displayName,
        Material icon,
        int maxLevel,
        String description,
        Set<EnchantmentCategory> categories
) {
    public boolean appliesTo(EnchantmentCategory category) {
        return categories.contains(category);
    }
}
