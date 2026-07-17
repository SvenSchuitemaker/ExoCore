package com.svenschuitemaker.exocore.enchant.gui;

import com.svenschuitemaker.exocore.enchant.PickaxeEnchantment;
import org.bukkit.Material;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

public final class EnchantmentRegistry {

    private final JavaPlugin plugin;
    private final List<EnchantmentDefinition> definitions;

    public EnchantmentRegistry(JavaPlugin plugin) {
        this.plugin = plugin;
        this.definitions = createDefinitions();
    }

    public List<EnchantmentDefinition> forCategory(
            EnchantmentCategory category
    ) {
        return definitions.stream()
                .filter(definition ->
                        definition.appliesTo(category)
                )
                .toList();
    }

    private List<EnchantmentDefinition> createDefinitions() {
        List<EnchantmentDefinition> result =
                new ArrayList<>();

        addPickaxeEnchantments(result);
        addWeaponEnchantments(result);
        addArmorEnchantments(result);

        return Collections.unmodifiableList(result);
    }

    private void addPickaxeEnchantments(
            List<EnchantmentDefinition> result
    ) {
        for (PickaxeEnchantment enchantment
                : PickaxeEnchantment.values()) {

            int maxLevel =
                    plugin.getConfig().getInt(
                            "pickaxe-enchantments."
                                    + enchantment.key()
                                    + ".max-level",
                            enchantment.defaultMaxLevel()
                    );

            result.add(
                    new EnchantmentDefinition(
                            enchantment.key(),
                            enchantment.displayName(),
                            enchantment.icon(),
                            maxLevel,
                            pickaxeDescription(enchantment),
                            EnumSet.of(
                                    EnchantmentCategory.PICKAXE
                            )
                    )
            );
        }
    }

    private void addWeaponEnchantments(
            List<EnchantmentDefinition> result
    ) {
        add(
                result,
                "critical-strike",
                "Critical Strike",
                Material.NETHER_STAR,
                10,
                "Gives attacks a chance to deal powerful critical damage.",
                EnchantmentCategory.WEAPON
        );

        add(
                result,
                "execute",
                "Execute",
                Material.IRON_AXE,
                10,
                "Deals additional damage to enemies with low health.",
                EnchantmentCategory.WEAPON
        );

        add(
                result,
                "rampage",
                "Rampage",
                Material.BLAZE_POWDER,
                10,
                "Consecutive hits temporarily increase your damage.",
                EnchantmentCategory.WEAPON
        );

        add(
                result,
                "berserker",
                "Berserker",
                Material.REDSTONE,
                10,
                "Increases your damage while your own health is low.",
                EnchantmentCategory.WEAPON
        );

        add(
                result,
                "plasma-edge",
                "Plasma Edge",
                Material.END_CRYSTAL,
                10,
                "Adds a chance to deal extra plasma energy damage.",
                EnchantmentCategory.WEAPON
        );

        add(
                result,
                "armor-piercing",
                "Armor Piercing",
                Material.SPECTRAL_ARROW,
                10,
                "Ignores part of the target's armor protection.",
                EnchantmentCategory.WEAPON
        );

        add(
                result,
                "chain-lightning",
                "Chain Lightning",
                Material.LIGHTNING_ROD,
                10,
                "Lightning damage can jump to nearby enemies.",
                EnchantmentCategory.WEAPON
        );

        add(
                result,
                "shockwave",
                "Shockwave",
                Material.WIND_CHARGE,
                10,
                "Creates a knockback wave around the struck enemy.",
                EnchantmentCategory.WEAPON
        );

        add(
                result,
                "cleave",
                "Cleave",
                Material.NETHERITE_AXE,
                10,
                "Deals part of your damage to enemies near the target.",
                EnchantmentCategory.WEAPON
        );

        add(
                result,
                "meteor-strike",
                "Meteor Strike",
                Material.FIRE_CHARGE,
                10,
                "Rarely calls down an explosive strike on the target.",
                EnchantmentCategory.WEAPON
        );

        add(
                result,
                "void-pulse",
                "Void Pulse",
                Material.ENDER_EYE,
                10,
                "Applies temporary Slowness and Weakness to nearby enemies.",
                EnchantmentCategory.WEAPON
        );

        add(
                result,
                "life-steal",
                "Life Steal",
                Material.GLISTERING_MELON_SLICE,
                10,
                "Restores health based on a portion of damage dealt.",
                EnchantmentCategory.WEAPON
        );

        add(
                result,
                "soul-harvest",
                "Soul Harvest",
                Material.SOUL_LANTERN,
                10,
                "Defeated enemies grant a temporary damage bonus.",
                EnchantmentCategory.WEAPON
        );

        add(
                result,
                "hunter",
                "Hunter",
                Material.BOW,
                10,
                "Deals additional damage against hostile mobs.",
                EnchantmentCategory.WEAPON
        );

        add(
                result,
                "duelist",
                "Duelist",
                Material.IRON_SWORD,
                10,
                "Deals more damage when only one enemy is nearby.",
                EnchantmentCategory.WEAPON
        );

        add(
                result,
                "frostbite",
                "Frostbite",
                Material.PACKED_ICE,
                10,
                "Attacks can heavily slow the target.",
                EnchantmentCategory.WEAPON
        );

        add(
                result,
                "venom",
                "Venom",
                Material.SPIDER_EYE,
                10,
                "Attacks can apply poison damage over time.",
                EnchantmentCategory.WEAPON
        );

        add(
                result,
                "disarm",
                "Disarm",
                Material.TRIPWIRE_HOOK,
                10,
                "Temporarily reduces the target's combat effectiveness.",
                EnchantmentCategory.WEAPON
        );

        add(
                result,
                "final-blow",
                "Final Blow",
                Material.TOTEM_OF_UNDYING,
                10,
                "Finishing hits deal bonus damage with a special effect.",
                EnchantmentCategory.WEAPON
        );
    }

    private void addArmorEnchantments(
            List<EnchantmentDefinition> result
    ) {
        Set<EnchantmentCategory> allArmor =
                EnumSet.of(
                        EnchantmentCategory.HELMET,
                        EnchantmentCategory.CHESTPLATE,
                        EnchantmentCategory.LEGGINGS,
                        EnchantmentCategory.BOOTS
                );

        add(
                result,
                "reinforced",
                "Reinforced",
                Material.IRON_BLOCK,
                10,
                "Reduces incoming damage.",
                allArmor
        );

        add(
                result,
                "energy-shield",
                "Energy Shield",
                Material.AMETHYST_SHARD,
                10,
                "Temporarily grants absorption hearts after taking damage.",
                allArmor
        );

        add(
                result,
                "last-stand",
                "Last Stand",
                Material.TOTEM_OF_UNDYING,
                10,
                "Temporarily increases protection when health becomes low.",
                allArmor
        );

        add(
                result,
                "plasma-resistance",
                "Plasma Resistance",
                Material.CRYING_OBSIDIAN,
                10,
                "Reduces damage from plasma and energy attacks.",
                allArmor
        );

        add(
                result,
                "earthquake",
                "Earthquake",
                Material.MAGMA_BLOCK,
                10,
                "Taking damage can knock back nearby enemies.",
                allArmor
        );

        add(
                result,
                "thorns-pulse",
                "Thorns Pulse",
                Material.POINTED_DRIPSTONE,
                10,
                "Can return part of incoming damage as an energy pulse.",
                allArmor
        );

        add(
                result,
                "regeneration-core",
                "Regeneration Core",
                Material.GHAST_TEAR,
                10,
                "Taking damage can briefly activate Regeneration.",
                allArmor
        );

        add(
                result,
                "guardian",
                "Guardian",
                Material.PRISMARINE_CRYSTALS,
                10,
                "Provides additional defense when several enemies are nearby.",
                allArmor
        );

        add(
                result,
                "emergency-barrier",
                "Emergency Barrier",
                Material.SHIELD,
                10,
                "Periodically blocks one heavy incoming attack.",
                allArmor
        );

        add(
                result,
                "unbreakable-will",
                "Unbreakable Will",
                Material.HEART_OF_THE_SEA,
                10,
                "Can prevent lethal damage and leave the player at half a heart.",
                allArmor
        );

        add(
                result,
                "night-vision",
                "Night Vision",
                Material.ENDER_EYE,
                5,
                "Provides Night Vision while the helmet is equipped.",
                EnchantmentCategory.HELMET
        );

        add(
                result,
                "target-scanner",
                "Target Scanner",
                Material.SPYGLASS,
                10,
                "Improves damage against targets that are already wounded.",
                EnchantmentCategory.HELMET
        );

        add(
                result,
                "threat-detection",
                "Threat Detection",
                Material.SCULK_SENSOR,
                10,
                "Warns the player when hostile enemies are nearby.",
                EnchantmentCategory.HELMET
        );

        add(
                result,
                "experience-sensor",
                "Experience Sensor",
                Material.EXPERIENCE_BOTTLE,
                10,
                "Provides a small bonus to Mining XP gains.",
                EnchantmentCategory.HELMET
        );

        add(
                result,
                "oxygen-recycler",
                "Oxygen Recycler",
                Material.TURTLE_HELMET,
                10,
                "Extends underwater breathing time.",
                EnchantmentCategory.HELMET
        );

        add(
                result,
                "mind-shield",
                "Mind Shield",
                Material.ECHO_SHARD,
                10,
                "Reduces the duration of disorienting negative effects.",
                EnchantmentCategory.HELMET
        );

        add(
                result,
                "treasure-vision",
                "Treasure Vision",
                Material.ENDER_CHEST,
                10,
                "Can briefly reveal valuable drops and containers.",
                EnchantmentCategory.HELMET
        );

        add(
                result,
                "reactive-armor",
                "Reactive Armor",
                Material.OBSERVER,
                10,
                "Temporarily increases defense after several rapid hits.",
                EnchantmentCategory.CHESTPLATE
        );

        add(
                result,
                "core-overload",
                "Core Overload",
                Material.RESPAWN_ANCHOR,
                10,
                "At low health, briefly grants Strength and Resistance.",
                EnchantmentCategory.CHESTPLATE
        );

        add(
                result,
                "damage-converter",
                "Damage Converter",
                Material.REDSTONE_LAMP,
                10,
                "Can convert part of incoming damage into absorption.",
                EnchantmentCategory.CHESTPLATE
        );

        add(
                result,
                "guardian-pulse",
                "Guardian Pulse",
                Material.BEACON,
                10,
                "Can grant temporary Resistance to nearby allies.",
                EnchantmentCategory.CHESTPLATE
        );

        add(
                result,
                "speed-boost",
                "Speed Boost",
                Material.SUGAR,
                10,
                "Increases movement speed while the leggings are equipped.",
                EnchantmentCategory.LEGGINGS
        );

        add(
                result,
                "mining-aura",
                "Mining Aura",
                Material.GOLDEN_PICKAXE,
                10,
                "Provides a small mining speed bonus.",
                EnchantmentCategory.LEGGINGS
        );

        add(
                result,
                "kinetic-charge",
                "Kinetic Charge",
                Material.PISTON,
                10,
                "Moving builds energy for the next attack.",
                EnchantmentCategory.LEGGINGS
        );

        add(
                result,
                "adrenaline",
                "Adrenaline",
                Material.RABBIT_FOOT,
                10,
                "Taking damage can temporarily grant Speed.",
                EnchantmentCategory.LEGGINGS
        );

        add(
                result,
                "phase-step",
                "Phase Step",
                Material.CHORUS_FRUIT,
                10,
                "Can completely ignore incoming knockback.",
                EnchantmentCategory.LEGGINGS
        );

        add(
                result,
                "momentum",
                "Momentum",
                Material.MINECART,
                10,
                "Continuous movement gradually grants temporary speed.",
                EnchantmentCategory.LEGGINGS
        );

        add(
                result,
                "stability",
                "Stability",
                Material.ANVIL,
                10,
                "Reduces incoming knockback.",
                EnchantmentCategory.LEGGINGS
        );

        add(
                result,
                "energy-reserve",
                "Energy Reserve",
                Material.REDSTONE_BLOCK,
                10,
                "Extends the duration of temporary armor abilities.",
                EnchantmentCategory.LEGGINGS
        );

        add(
                result,
                "feather-core",
                "Feather Core",
                Material.FEATHER,
                10,
                "Reduces fall damage.",
                EnchantmentCategory.BOOTS
        );

        add(
                result,
                "double-jump",
                "Double Jump",
                Material.FIREWORK_ROCKET,
                10,
                "Periodically allows an additional jump in mid-air.",
                EnchantmentCategory.BOOTS
        );

        add(
                result,
                "rocket-jump",
                "Rocket Jump",
                Material.FIREWORK_STAR,
                10,
                "Sneaking and jumping launches the player upward.",
                EnchantmentCategory.BOOTS
        );

        add(
                result,
                "shock-landing",
                "Shock Landing",
                Material.HEAVY_CORE,
                10,
                "Hard landings create a damaging knockback wave.",
                EnchantmentCategory.BOOTS
        );

        add(
                result,
                "magnet",
                "Magnet",
                Material.HOPPER,
                10,
                "Pulls nearby dropped items toward the player.",
                EnchantmentCategory.BOOTS
        );

        add(
                result,
                "trailblazer",
                "Trailblazer",
                Material.BLAZE_POWDER,
                10,
                "Grants speed after sustained sprinting or on special blocks.",
                EnchantmentCategory.BOOTS
        );

        add(
                result,
                "lava-walker",
                "Lava Walker",
                Material.MAGMA_CREAM,
                10,
                "Reduces lava and fire damage.",
                EnchantmentCategory.BOOTS
        );

        add(
                result,
                "gravity-control",
                "Gravity Control",
                Material.SHULKER_SHELL,
                10,
                "Reduces falling speed and improves aerial control.",
                EnchantmentCategory.BOOTS
        );

        add(
                result,
                "dash",
                "Dash",
                Material.BREEZE_ROD,
                10,
                "Double sneaking activates a short forward dash.",
                EnchantmentCategory.BOOTS
        );

        add(
                result,
                "void-step",
                "Void Step",
                Material.ENDER_PEARL,
                10,
                "A dangerous fall can teleport the player forward and reduce damage.",
                EnchantmentCategory.BOOTS
        );
    }

    private String pickaxeDescription(
            PickaxeEnchantment enchantment
    ) {
        return switch (enchantment) {
            case FORTUNE ->
                    "Provides a chance to receive additional ore drops.";

            case EFFICIENCY ->
                    "Improves mining speed while using the Exo Pickaxe.";

            case GEM_FINDER ->
                    "Provides a chance to discover valuable bonus gems.";

            case AUTO_SMELT ->
                    "Can automatically convert mined ores into smelted rewards.";

            case EXPERIENCE_BOOST ->
                    "Increases Mining XP gained from mine nodes.";

            case CREDIT_FINDER ->
                    "Provides a rare chance to find extra Credits while mining.";

            case EXPLOSIVE ->
                    "Can break multiple valid mine nodes around the target block.";

            case LASER ->
                    "Can mine a line of valid nodes in front of the player.";

            case JACKHAMMER ->
                    "Can mine a vertical column of valid nodes.";

            case DRILL ->
                    "Can mine a tunnel of valid nodes in the targeted direction.";

            case LUCKY_MINER ->
                    "Provides a chance to receive extra mining rewards.";

            case ENERGY_SURGE ->
                    "Can temporarily provide a powerful mining speed boost.";

            case TREASURE_HUNTER ->
                    "Provides a rare chance to discover valuable treasure.";
        };
    }

    private void add(
            List<EnchantmentDefinition> result,
            String key,
            String displayName,
            Material icon,
            int maxLevel,
            String description,
            EnchantmentCategory category
    ) {
        add(
                result,
                key,
                displayName,
                icon,
                maxLevel,
                description,
                EnumSet.of(category)
        );
    }

    private void add(
            List<EnchantmentDefinition> result,
            String key,
            String displayName,
            Material icon,
            int maxLevel,
            String description,
            Set<EnchantmentCategory> categories
    ) {
        result.add(
                new EnchantmentDefinition(
                        key,
                        displayName,
                        icon,
                        maxLevel,
                        description,
                        Set.copyOf(categories)
                )
        );
    }
}