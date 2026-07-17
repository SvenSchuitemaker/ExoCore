package com.svenschuitemaker.exocore.equipment;

import com.svenschuitemaker.exocore.enchant.CustomEnchantment;
import org.bukkit.Material;

import java.util.EnumSet;
import java.util.Set;

public enum EquipmentEnchantment implements CustomEnchantment {
    CRITICAL_STRIKE("critical-strike", "Critical Strike", Material.NETHER_STAR, 5, EquipmentType.WEAPON),
    EXECUTE("execute", "Execute", Material.IRON_AXE, 5, EquipmentType.WEAPON),
    RAMPAGE("rampage", "Rampage", Material.BLAZE_POWDER, 5, EquipmentType.WEAPON),
    BERSERKER("berserker", "Berserker", Material.REDSTONE, 5, EquipmentType.WEAPON),
    PLASMA_EDGE("plasma-edge", "Plasma Edge", Material.END_CRYSTAL, 5, EquipmentType.WEAPON),
    ARMOR_PIERCING("armor-piercing", "Armor Piercing", Material.SPECTRAL_ARROW, 5, EquipmentType.WEAPON),
    CHAIN_LIGHTNING("chain-lightning", "Chain Lightning", Material.LIGHTNING_ROD, 5, EquipmentType.WEAPON),
    SHOCKWAVE("shockwave", "Shockwave", Material.WIND_CHARGE, 5, EquipmentType.WEAPON),
    CLEAVE("cleave", "Cleave", Material.NETHERITE_AXE, 5, EquipmentType.WEAPON),
    METEOR_STRIKE("meteor-strike", "Meteor Strike", Material.FIRE_CHARGE, 5, EquipmentType.WEAPON),
    VOID_PULSE("void-pulse", "Void Pulse", Material.ENDER_EYE, 5, EquipmentType.WEAPON),
    LIFE_STEAL("life-steal", "Life Steal", Material.GLISTERING_MELON_SLICE, 5, EquipmentType.WEAPON),
    SOUL_HARVEST("soul-harvest", "Soul Harvest", Material.SOUL_LANTERN, 5, EquipmentType.WEAPON),
    HUNTER("hunter", "Hunter", Material.BOW, 5, EquipmentType.WEAPON),
    DUELIST("duelist", "Duelist", Material.IRON_SWORD, 5, EquipmentType.WEAPON),
    FROSTBITE("frostbite", "Frostbite", Material.PACKED_ICE, 5, EquipmentType.WEAPON),
    VENOM("venom", "Venom", Material.SPIDER_EYE, 5, EquipmentType.WEAPON),
    DISARM("disarm", "Disarm", Material.TRIPWIRE_HOOK, 5, EquipmentType.WEAPON),
    FINAL_BLOW("final-blow", "Final Blow", Material.TOTEM_OF_UNDYING, 5, EquipmentType.WEAPON),

    REINFORCED("reinforced", "Reinforced", Material.IRON_BLOCK, 5, allArmor()),
    ENERGY_SHIELD("energy-shield", "Energy Shield", Material.AMETHYST_SHARD, 5, allArmor()),
    LAST_STAND("last-stand", "Last Stand", Material.TOTEM_OF_UNDYING, 5, allArmor()),
    PLASMA_RESISTANCE("plasma-resistance", "Plasma Resistance", Material.CRYING_OBSIDIAN, 5, allArmor()),
    EARTHQUAKE("earthquake", "Earthquake", Material.MAGMA_BLOCK, 5, allArmor()),
    THORNS_PULSE("thorns-pulse", "Thorns Pulse", Material.POINTED_DRIPSTONE, 5, allArmor()),
    REGENERATION_CORE("regeneration-core", "Regeneration Core", Material.GHAST_TEAR, 5, allArmor()),
    GUARDIAN("guardian", "Guardian", Material.PRISMARINE_CRYSTALS, 5, allArmor()),
    EMERGENCY_BARRIER("emergency-barrier", "Emergency Barrier", Material.SHIELD, 5, allArmor()),
    UNBREAKABLE_WILL("unbreakable-will", "Unbreakable Will", Material.HEART_OF_THE_SEA, 5, allArmor()),

    NIGHT_VISION("night-vision", "Night Vision", Material.ENDER_EYE, 1, EquipmentType.HELMET),
    TARGET_SCANNER("target-scanner", "Target Scanner", Material.SPYGLASS, 5, EquipmentType.HELMET),
    THREAT_DETECTION("threat-detection", "Threat Detection", Material.SCULK_SENSOR, 5, EquipmentType.HELMET),
    EXPERIENCE_SENSOR("experience-sensor", "Experience Sensor", Material.EXPERIENCE_BOTTLE, 5, EquipmentType.HELMET),
    OXYGEN_RECYCLER("oxygen-recycler", "Oxygen Recycler", Material.TURTLE_HELMET, 5, EquipmentType.HELMET),
    MIND_SHIELD("mind-shield", "Mind Shield", Material.ECHO_SHARD, 5, EquipmentType.HELMET),
    TREASURE_VISION("treasure-vision", "Treasure Vision", Material.ENDER_CHEST, 5, EquipmentType.HELMET),

    REACTIVE_ARMOR("reactive-armor", "Reactive Armor", Material.OBSERVER, 5, EquipmentType.CHESTPLATE),
    CORE_OVERLOAD("core-overload", "Core Overload", Material.RESPAWN_ANCHOR, 5, EquipmentType.CHESTPLATE),
    DAMAGE_CONVERTER("damage-converter", "Damage Converter", Material.REDSTONE_LAMP, 5, EquipmentType.CHESTPLATE),
    GUARDIAN_PULSE("guardian-pulse", "Guardian Pulse", Material.BEACON, 5, EquipmentType.CHESTPLATE),

    SPEED_BOOST("speed-boost", "Speed Boost", Material.SUGAR, 5, EquipmentType.LEGGINGS),
    MINING_AURA("mining-aura", "Mining Aura", Material.GOLDEN_PICKAXE, 5, EquipmentType.LEGGINGS),
    KINETIC_CHARGE("kinetic-charge", "Kinetic Charge", Material.PISTON, 5, EquipmentType.LEGGINGS),
    ADRENALINE("adrenaline", "Adrenaline", Material.RABBIT_FOOT, 5, EquipmentType.LEGGINGS),
    PHASE_STEP("phase-step", "Phase Step", Material.CHORUS_FRUIT, 5, EquipmentType.LEGGINGS),
    MOMENTUM("momentum", "Momentum", Material.MINECART, 5, EquipmentType.LEGGINGS),
    STABILITY("stability", "Stability", Material.ANVIL, 5, EquipmentType.LEGGINGS),
    ENERGY_RESERVE("energy-reserve", "Energy Reserve", Material.REDSTONE_BLOCK, 5, EquipmentType.LEGGINGS),

    FEATHER_CORE("feather-core", "Feather Core", Material.FEATHER, 5, EquipmentType.BOOTS),
    DOUBLE_JUMP("double-jump", "Double Jump", Material.FIREWORK_ROCKET, 5, EquipmentType.BOOTS),
    ROCKET_JUMP("rocket-jump", "Rocket Jump", Material.FIREWORK_STAR, 5, EquipmentType.BOOTS),
    SHOCK_LANDING("shock-landing", "Shock Landing", Material.HEAVY_CORE, 5, EquipmentType.BOOTS),
    MAGNET("magnet", "Magnet", Material.HOPPER, 5, EquipmentType.BOOTS),
    TRAILBLAZER("trailblazer", "Trailblazer", Material.BLAZE_POWDER, 5, EquipmentType.BOOTS),
    LAVA_WALKER("lava-walker", "Lava Walker", Material.MAGMA_CREAM, 5, EquipmentType.BOOTS),
    GRAVITY_CONTROL("gravity-control", "Gravity Control", Material.SHULKER_SHELL, 5, EquipmentType.BOOTS),
    DASH("dash", "Dash", Material.BREEZE_ROD, 5, EquipmentType.BOOTS),
    VOID_STEP("void-step", "Void Step", Material.ENDER_PEARL, 5, EquipmentType.BOOTS);

    private final String key;
    private final String displayName;
    private final Material icon;
    private final int defaultMaxLevel;
    private final Set<EquipmentType> types;

    EquipmentEnchantment(String key, String displayName, Material icon, int defaultMaxLevel, EquipmentType type) {
        this(key, displayName, icon, defaultMaxLevel, EnumSet.of(type));
    }

    EquipmentEnchantment(String key, String displayName, Material icon, int defaultMaxLevel, Set<EquipmentType> types) {
        this.key = key;
        this.displayName = displayName;
        this.icon = icon;
        this.defaultMaxLevel = defaultMaxLevel;
        this.types = Set.copyOf(types);
    }

    private static Set<EquipmentType> allArmor() {
        return EnumSet.of(EquipmentType.HELMET, EquipmentType.CHESTPLATE, EquipmentType.LEGGINGS, EquipmentType.BOOTS);
    }

    public boolean appliesTo(EquipmentType type) { return types.contains(type); }
    public String key() { return key; }
    public String displayName() { return displayName; }
    public Material icon() { return icon; }
    public int defaultMaxLevel() { return defaultMaxLevel; }
}
