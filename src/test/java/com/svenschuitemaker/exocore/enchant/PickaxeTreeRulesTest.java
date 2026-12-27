package com.svenschuitemaker.exocore.enchant;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

public final class PickaxeTreeRulesTest {
    private static void check(boolean statement, String message) {
        if (!statement) throw new AssertionError(message);
    }

    public static void main(String[] args) {
        Map<PickaxeEnchantment,Integer> levels = new EnumMap<>(PickaxeEnchantment.class);
        Function<PickaxeEnchantment,List<String>> defaults = PickaxeEnchantment::prerequisites;
        for (PickaxeEnchantment e : PickaxeEnchantment.values())
            check(unlocked(e, defaults, levels) == (e.tier() == EnchantmentRarity.SIMPLE), "Starter eligibility: " + e);
        levels.put(PickaxeEnchantment.EFFICIENCY, 4);
        check(!unlocked(PickaxeEnchantment.HEAVY_EFFICIENCY, defaults, levels), "Partial parent stays locked");
        levels.put(PickaxeEnchantment.EFFICIENCY, 5);
        check(unlocked(PickaxeEnchantment.HEAVY_EFFICIENCY, defaults, levels), "Max parent unlocks Heavy Efficiency");
        check(!unlocked(PickaxeEnchantment.ABSOLUTE_EFFICIENCY, defaults, levels), "Grandchild stays locked");
        check(!PickaxeTreeRules.unlocked(PickaxeEnchantment.HEAVY_EFFICIENCY, defaults, e -> levels.getOrDefault(e,0), e -> e == PickaxeEnchantment.EFFICIENCY ? 6 : e.defaultMaxLevel()), "Configured maximum controls unlock");
        levels.put(PickaxeEnchantment.HEAVY_EFFICIENCY, 5);
        check(unlocked(PickaxeEnchantment.ABSOLUTE_EFFICIENCY, defaults, levels), "Heavy max unlocks Absolute");
        check(!PickaxeTreeRules.canRemove(PickaxeEnchantment.EFFICIENCY, defaults, e -> levels.getOrDefault(e,0)), "Cannot extract parent");
        check(PickaxeTreeRules.canRemove(PickaxeEnchantment.HEAVY_EFFICIENCY, defaults, e -> levels.getOrDefault(e,0)), "Can extract leaf");
        check(!unlocked(PickaxeEnchantment.HEAVY_EFFICIENCY, e -> e == PickaxeEnchantment.HEAVY_EFFICIENCY ? List.of("unknown") : defaults.apply(e), levels), "Unknown dependency fails closed");
        check(!unlocked(PickaxeEnchantment.HEAVY_EFFICIENCY, e -> List.of("heavy-efficiency"), levels), "Cycle fails closed");
        for (PickaxeEnchantment e : PickaxeEnchantment.values()) levels.put(e,e.defaultMaxLevel());
        for (PickaxeEnchantment e : PickaxeEnchantment.values()) check(unlocked(e, defaults, levels), "All nodes reachable: " + e);
        levels.remove(PickaxeEnchantment.COSMIC_LUCK);
        check(!unlocked(PickaxeEnchantment.FORGE_HEART, defaults, levels), "Godly requires both branches");
        levels.put(PickaxeEnchantment.COSMIC_LUCK, 6);
        levels.remove(PickaxeEnchantment.MOMENTUM);
        check(!unlocked(PickaxeEnchantment.FORGE_HEART, defaults, levels), "Godly requires second branch");
        System.out.println("Pickaxe tree rules: PASS");
    }
    private static boolean unlocked(PickaxeEnchantment e, Function<PickaxeEnchantment,List<String>> requirements, Map<PickaxeEnchantment,Integer> levels) {
        return PickaxeTreeRules.unlocked(e, requirements, n -> levels.getOrDefault(n,0), PickaxeEnchantment::defaultMaxLevel);
    }
}
