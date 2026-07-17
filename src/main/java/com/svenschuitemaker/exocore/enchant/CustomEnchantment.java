package com.svenschuitemaker.exocore.enchant;

import org.bukkit.Material;

public interface CustomEnchantment {
    String key();
    String displayName();
    Material icon();
    int defaultMaxLevel();
}
