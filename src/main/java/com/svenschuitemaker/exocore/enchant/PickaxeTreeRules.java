package com.svenschuitemaker.exocore.enchant;

import java.util.EnumSet;
import java.util.List;
import java.util.function.Function;
import java.util.function.ToIntFunction;

/** Item-independent tree rules. Invalid or cyclic definitions fail closed. */
public final class PickaxeTreeRules {
    private PickaxeTreeRules() {}

    public static boolean unlocked(PickaxeEnchantment node,
            Function<PickaxeEnchantment, List<String>> requirements,
            ToIntFunction<PickaxeEnchantment> level,
            ToIntFunction<PickaxeEnchantment> maximum) {
        return unlocked(node, requirements, level, maximum, EnumSet.noneOf(PickaxeEnchantment.class));
    }

    private static boolean unlocked(PickaxeEnchantment node,
            Function<PickaxeEnchantment, List<String>> requirements,
            ToIntFunction<PickaxeEnchantment> level,
            ToIntFunction<PickaxeEnchantment> maximum,
            EnumSet<PickaxeEnchantment> active) {
        if (node == null || !active.add(node)) return false;
        try {
            List<String> parents = requirements.apply(node);
            if (parents == null) return false;
            if (parents.isEmpty()) return node.tier() == EnchantmentRarity.SIMPLE;
            if (node.tier() == EnchantmentRarity.SIMPLE) return false;
            for (String key : parents) {
                PickaxeEnchantment parent = PickaxeEnchantment.parse(key);
                if (parent == null || parent.tier().ordinal() >= node.tier().ordinal()
                        || level.applyAsInt(parent) < maximum.applyAsInt(parent)
                        || !unlocked(parent, requirements, level, maximum, active)) return false;
            }
            return true;
        } finally {
            active.remove(node);
        }
    }

    public static boolean canRemove(PickaxeEnchantment node,
            Function<PickaxeEnchantment, List<String>> requirements,
            ToIntFunction<PickaxeEnchantment> level) {
        for (PickaxeEnchantment candidate : PickaxeEnchantment.values()) {
            if (level.applyAsInt(candidate) <= 0) continue;
            List<String> parents = requirements.apply(candidate);
            if (parents != null && parents.stream().anyMatch(key -> PickaxeEnchantment.parse(key) == node)) return false;
        }
        return true;
    }
}
