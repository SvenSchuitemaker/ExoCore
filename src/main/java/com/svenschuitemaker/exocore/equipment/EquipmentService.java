package com.svenschuitemaker.exocore.equipment;

import com.svenschuitemaker.exocore.enchant.CustomEnchantment;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class EquipmentService {

    private static final String EQUIPMENT_ID_PREFIX = "exo_equipment_";

    private final JavaPlugin plugin;
    private final NamespacedKey itemIdKey;
    private final NamespacedKey equipmentTypeKey;
    private final NamespacedKey equipmentTierKey;
    private final NamespacedKey levelKey;
    private final NamespacedKey experienceKey;
    private final Map<EquipmentEnchantment, NamespacedKey> enchantmentKeys =
            new EnumMap<>(EquipmentEnchantment.class);
    private final NumberFormat numberFormat =
            NumberFormat.getIntegerInstance(Locale.US);

    public EquipmentService(JavaPlugin plugin) {
        this.plugin = plugin;
        this.itemIdKey = new NamespacedKey(plugin, "item_id");
        this.equipmentTypeKey = new NamespacedKey(plugin, "equipment_type");
        this.equipmentTierKey = new NamespacedKey(plugin, "equipment_tier");
        this.levelKey = new NamespacedKey(plugin, "equipment_level");
        this.experienceKey = new NamespacedKey(plugin, "equipment_experience");

        for (EquipmentEnchantment enchantment : EquipmentEnchantment.values()) {
            enchantmentKeys.put(
                    enchantment,
                    new NamespacedKey(
                            plugin,
                            "equipment_enchant_"
                                    + enchantment.key().replace('-', '_')
                    )
            );
        }
    }

    /**
     * Backwards-compatible creator. New equipment should normally use the
     * overload that explicitly supplies an EquipmentTier.
     */
    public ItemStack createEquipment(EquipmentType type) {
        return createEquipment(type, EquipmentTier.NETHERITE);
    }

    public ItemStack createEquipment(
            EquipmentType type,
            EquipmentTier tier
    ) {
        if (type == null) {
            throw new IllegalArgumentException("Equipment type may not be null.");
        }
        if (tier == null) {
            throw new IllegalArgumentException("Equipment tier may not be null.");
        }

        Material fallback = tier.materialFor(type);
        String materialPath = "equipment.tiers."
                + tier.key()
                + ".materials."
                + type.key();

        Material material = Material.matchMaterial(
                plugin.getConfig().getString(
                        materialPath,
                        fallback.name()
                )
        );

        if (material == null) {
            material = fallback;
        }

        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();

        if (meta == null) {
            return item;
        }

        PersistentDataContainer data = meta.getPersistentDataContainer();
        data.set(
                itemIdKey,
                PersistentDataType.STRING,
                EQUIPMENT_ID_PREFIX + type.key()
        );
        data.set(
                equipmentTypeKey,
                PersistentDataType.STRING,
                type.key()
        );
        data.set(
                equipmentTierKey,
                PersistentDataType.STRING,
                tier.key()
        );
        data.set(levelKey, PersistentDataType.INTEGER, 1);
        data.set(experienceKey, PersistentDataType.LONG, 0L);

        meta.setUnbreakable(
                plugin.getConfig().getBoolean(
                        "equipment.unbreakable",
                        true
                )
        );

        item.setItemMeta(meta);
        updateLore(item);
        return item;
    }

    public boolean isExoEquipment(ItemStack item) {
        return type(item) != null;
    }

    public EquipmentType type(ItemStack item) {
        if (item == null
                || item.getType().isAir()
                || !item.hasItemMeta()) {
            return null;
        }

        String value = item.getItemMeta()
                .getPersistentDataContainer()
                .get(
                        equipmentTypeKey,
                        PersistentDataType.STRING
                );

        return EquipmentType.parse(value);
    }

    public EquipmentTier tier(ItemStack item) {
        if (!isExoEquipment(item)) {
            return null;
        }

        String value = item.getItemMeta()
                .getPersistentDataContainer()
                .get(
                        equipmentTierKey,
                        PersistentDataType.STRING
                );

        EquipmentTier parsed = EquipmentTier.parse(value);

        /*
         * Equipment created before tiers were introduced was Netherite.
         */
        return parsed == null
                ? EquipmentTier.NETHERITE
                : parsed;
    }

    public int requiredMiningLevel(EquipmentTier tier) {
        if (tier == null) {
            return Integer.MAX_VALUE;
        }

        return Math.max(
                1,
                plugin.getConfig().getInt(
                        "equipment.tiers."
                                + tier.key()
                                + ".required-mining-level",
                        tier.defaultRequiredMiningLevel()
                )
        );
    }

    public int requiredMiningLevel(ItemStack item) {
        return requiredMiningLevel(tier(item));
    }

    public boolean meetsMiningLevel(
            ItemStack item,
            int miningLevel
    ) {
        return isExoEquipment(item)
                && miningLevel >= requiredMiningLevel(item);
    }

    public int level(ItemStack item) {
        if (!isExoEquipment(item)) {
            return 0;
        }

        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return 0;
        }

        return Math.max(
                1,
                meta.getPersistentDataContainer().getOrDefault(
                        levelKey,
                        PersistentDataType.INTEGER,
                        1
                )
        );
    }

    public long experience(ItemStack item) {
        if (!isExoEquipment(item)) {
            return 0L;
        }

        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return 0L;
        }

        return Math.max(
                0L,
                meta.getPersistentDataContainer().getOrDefault(
                        experienceKey,
                        PersistentDataType.LONG,
                        0L
                )
        );
    }

    public long requiredExperience(int level) {
        long base = Math.max(
                1L,
                plugin.getConfig().getLong(
                        "equipment.experience.base",
                        50L
                )
        );
        long linear = Math.max(
                0L,
                plugin.getConfig().getLong(
                        "equipment.experience.linear",
                        35L
                )
        );
        long quadratic = Math.max(
                0L,
                plugin.getConfig().getLong(
                        "equipment.experience.quadratic",
                        15L
                )
        );
        long progression = Math.max(1, level) - 1L;

        return Math.max(
                1L,
                base
                        + linear * progression
                        + quadratic * progression * progression
        );
    }

    public boolean isReadyToEnchant(ItemStack item) {
        return isExoEquipment(item)
                && experience(item) >= requiredExperience(level(item));
    }

    public long addExperience(ItemStack item, long amount) {
        if (!isExoEquipment(item) || amount <= 0L) {
            return 0L;
        }

        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return 0L;
        }

        long current = experience(item);
        long updated = Long.MAX_VALUE - current < amount
                ? Long.MAX_VALUE
                : current + amount;

        meta.getPersistentDataContainer().set(
                experienceKey,
                PersistentDataType.LONG,
                updated
        );
        item.setItemMeta(meta);
        updateLore(item);
        return updated - current;
    }

    public boolean removeExperience(ItemStack item, long amount) {
        if (!isExoEquipment(item) || amount <= 0L) {
            return false;
        }

        long current = experience(item);
        if (current < amount) {
            return false;
        }

        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return false;
        }

        meta.getPersistentDataContainer().set(
                experienceKey,
                PersistentDataType.LONG,
                current - amount
        );

        item.setItemMeta(meta);
        updateLore(item);
        return true;
    }

    public int enchantmentLevel(
            ItemStack item,
            EquipmentEnchantment enchantment
    ) {
        if (!isExoEquipment(item) || enchantment == null) {
            return 0;
        }

        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return 0;
        }

        return Math.max(
                0,
                meta.getPersistentDataContainer().getOrDefault(
                        enchantmentKeys.get(enchantment),
                        PersistentDataType.INTEGER,
                        0
                )
        );
    }

    public int maxEnchantmentLevel(EquipmentEnchantment enchantment) {
        return Math.max(
                1,
                plugin.getConfig().getInt(
                        "equipment-enchantments."
                                + enchantment.key()
                                + ".max-level",
                        enchantment.defaultMaxLevel()
                )
        );
    }

    public boolean canUpgrade(
            ItemStack item,
            EquipmentEnchantment enchantment
    ) {
        EquipmentType type = type(item);

        return type != null
                && enchantment != null
                && enchantment.appliesTo(type)
                && enchantmentLevel(item, enchantment)
                < maxEnchantmentLevel(enchantment)
                && !hasConflictingEnchantment(item, enchantment);
    }

    /**
     * Returns true when the item already contains another enchantment from a
     * configured conflict group that also contains the supplied enchantment.
     *
     * Conflict groups are read from:
     * equipment-enchantment-conflicts.<weapon|armor|helmet|leggings|boots>
     */
    public boolean hasConflictingEnchantment(
            ItemStack item,
            EquipmentEnchantment enchantment
    ) {
        EquipmentType itemType = type(item);
        if (itemType == null || enchantment == null) {
            return false;
        }

        List<String> sections = new ArrayList<>();
        if (itemType == EquipmentType.WEAPON) {
            sections.add("weapon");
        } else if (itemType.isArmor()) {
            sections.add("armor");
            sections.add(itemType.key());
        }

        for (String section : sections) {
            List<?> configuredGroups = plugin.getConfig().getList(
                    "equipment-enchantment-conflicts." + section,
                    List.of()
            );

            for (Object configuredGroup : configuredGroups) {
                if (!(configuredGroup instanceof List<?> groupValues)) {
                    continue;
                }

                boolean containsCandidate = groupValues.stream()
                        .map(String::valueOf)
                        .anyMatch(value -> value.equalsIgnoreCase(enchantment.key()));

                if (!containsCandidate) {
                    continue;
                }

                for (Object value : groupValues) {
                    EquipmentEnchantment conflicting = parseEnchantment(
                            String.valueOf(value)
                    );

                    if (conflicting == null || conflicting == enchantment) {
                        continue;
                    }

                    if (enchantmentLevel(item, conflicting) > 0) {
                        return true;
                    }
                }
            }
        }

        return false;
    }

    private EquipmentEnchantment parseEnchantment(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }

        for (EquipmentEnchantment enchantment : EquipmentEnchantment.values()) {
            if (enchantment.key().equalsIgnoreCase(value)
                    || enchantment.name().equalsIgnoreCase(
                    value.replace('-', '_')
            )) {
                return enchantment;
            }
        }

        return null;
    }

    public List<EquipmentEnchantment> availableEnchantments(ItemStack item) {
        List<EquipmentEnchantment> result = new ArrayList<>();

        for (EquipmentEnchantment enchantment
                : EquipmentEnchantment.values()) {
            if (canUpgrade(item, enchantment)) {
                result.add(enchantment);
            }
        }

        return result;
    }

    public void completeEnchantmentAttempt(
            ItemStack item,
            EquipmentEnchantment enchantment,
            boolean success
    ) {
        if (!isExoEquipment(item)) {
            return;
        }

        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return;
        }

        PersistentDataContainer data = meta.getPersistentDataContainer();
        int currentLevel = level(item);
        long remaining = Math.max(
                0L,
                experience(item) - requiredExperience(currentLevel)
        );

        data.set(
                levelKey,
                PersistentDataType.INTEGER,
                currentLevel + 1
        );
        data.set(
                experienceKey,
                PersistentDataType.LONG,
                remaining
        );

        if (success
                && enchantment != null
                && canUpgrade(item, enchantment)) {
            data.set(
                    enchantmentKeys.get(enchantment),
                    PersistentDataType.INTEGER,
                    enchantmentLevel(item, enchantment) + 1
            );
        }

        item.setItemMeta(meta);
        updateLore(item);
    }

    public boolean consumeEnchantmentAttempt(ItemStack item) {
        if (!isExoEquipment(item) || !isReadyToEnchant(item)) {
            return false;
        }

        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return false;
        }

        PersistentDataContainer data = meta.getPersistentDataContainer();
        int currentLevel = level(item);
        long remainingExperience = Math.max(
                0L,
                experience(item) - requiredExperience(currentLevel)
        );

        data.set(levelKey, PersistentDataType.INTEGER, currentLevel + 1);
        data.set(experienceKey, PersistentDataType.LONG, remainingExperience);
        item.setItemMeta(meta);
        updateLore(item);
        return true;
    }

    public int upgradeEnchantment(
            ItemStack item,
            EquipmentEnchantment enchantment,
            int levels
    ) {
        if (!isExoEquipment(item)
                || enchantment == null
                || levels <= 0
                || hasConflictingEnchantment(item, enchantment)) {
            return 0;
        }

        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return 0;
        }

        int current = enchantmentLevel(item, enchantment);
        int maximum = maxEnchantmentLevel(enchantment);
        int updated = Math.min(maximum, current + levels);
        int added = updated - current;

        if (added <= 0) {
            return 0;
        }

        meta.getPersistentDataContainer().set(
                enchantmentKeys.get(enchantment),
                PersistentDataType.INTEGER,
                updated
        );
        item.setItemMeta(meta);
        updateLore(item);
        return added;
    }

    public void showReadyTitle(Player player, ItemStack item) {
        EquipmentType type = type(item);
        String name = type == null
                ? "EQUIPMENT"
                : type.displayName().toUpperCase(Locale.ROOT);

        player.sendTitle(
                color("&b&l" + name + " READY"),
                color("&7Drop it into the Enchantment Pit!"),
                5,
                40,
                10
        );
    }

    public String displayName(ItemStack item) {
        EquipmentType type = type(item);
        EquipmentTier tier = tier(item);

        if (type == null || tier == null) {
            return "Exo Equipment";
        }

        return tier.displayName() + " Exo " + type.displayName();
    }

    public void updateLore(ItemStack item) {
        EquipmentType type = type(item);
        EquipmentTier tier = tier(item);

        if (type == null || tier == null) {
            return;
        }

        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return;
        }

        String configuredName = plugin.getConfig().getString(
                "equipment.tiers."
                        + tier.key()
                        + ".names."
                        + type.key(),
                defaultName(type, tier)
        );

        meta.setDisplayName(color(configuredName));

        int currentLevel = level(item);
        long currentXp = experience(item);
        long required = requiredExperience(currentLevel);

        List<String> lore = new ArrayList<>();
        lore.add(color("&7Equipment Type: &b" + type.displayName()));
        lore.add(color("&7Armor Tier: &b" + tier.displayName()));
        lore.add(
                color(
                        "&7Required Mining Level: &b"
                                + requiredMiningLevel(tier)
                )
        );
        lore.add(color("&7Equipment Level: &b" + currentLevel));
        lore.add("");
        lore.add(color("&aEquipment Energy:"));
        lore.add(
                color(
                        "&f"
                                + numberFormat.format(currentXp)
                                + "&7/&f"
                                + numberFormat.format(required)
                )
        );

        List<String> enchants = new ArrayList<>();
        for (EquipmentEnchantment enchantment
                : EquipmentEnchantment.values()) {
            int enchantLevel = enchantmentLevel(item, enchantment);
            if (enchantLevel > 0) {
                enchants.add(
                        color(
                                "&7"
                                        + enchantment.displayName()
                                        + ": &b"
                                        + enchantLevel
                        )
                );
            }
        }

        if (!enchants.isEmpty()) {
            lore.add("");
            lore.add(color("&dEnchantments:"));
            lore.addAll(enchants);
        }

        if (currentXp >= required) {
            lore.add("");
            lore.add(color("&a&lREADY TO ENCHANT"));
            lore.add(
                    color(
                            "&7Drop this item into an Enchantment Pit."
                    )
            );
        }

        meta.setLore(lore);
        meta.setUnbreakable(
                plugin.getConfig().getBoolean(
                        "equipment.unbreakable",
                        true
                )
        );
        item.setItemMeta(meta);
    }

    public CustomEnchantment asCustom(
            EquipmentEnchantment enchantment
    ) {
        return enchantment;
    }

    private String defaultName(
            EquipmentType type,
            EquipmentTier tier
    ) {
        String typeName = type == EquipmentType.WEAPON
                ? "BLADE"
                : type.displayName().toUpperCase(Locale.ROOT);

        String color = switch (tier) {
            case LEATHER -> "&6";
            case CHAIN -> "&7";
            case GOLD -> "&e";
            case DIAMOND -> "&b";
            case NETHERITE -> "&5";
        };

        return color
                + "&l"
                + tier.displayName().toUpperCase(Locale.ROOT)
                + " EXO "
                + typeName;
    }

    public void setEnchantmentLevel(ItemStack item, EquipmentEnchantment enchantment, int level) {
        if (item == null || enchantment == null || !isExoEquipment(item)) return;
        ItemMeta meta = item.getItemMeta(); if (meta == null) return;
        if (level <= 0) meta.getPersistentDataContainer().remove(enchantmentKeys.get(enchantment));
        else meta.getPersistentDataContainer().set(enchantmentKeys.get(enchantment), PersistentDataType.INTEGER, Math.min(maxEnchantmentLevel(enchantment), level));
        item.setItemMeta(meta); updateLore(item);
    }

    public int pity(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return 0;
        return item.getItemMeta().getPersistentDataContainer().getOrDefault(new NamespacedKey(plugin, "equipment_enchant_pity"), PersistentDataType.INTEGER, 0);
    }

    public void setPity(ItemStack item, int value) {
        if (item == null || !item.hasItemMeta()) return; ItemMeta meta=item.getItemMeta();
        meta.getPersistentDataContainer().set(new NamespacedKey(plugin, "equipment_enchant_pity"), PersistentDataType.INTEGER, Math.max(0,value)); item.setItemMeta(meta); updateLore(item);
    }

    private String color(String text) {
        return ChatColor.translateAlternateColorCodes(
                '&',
                text == null ? "" : text
        );
    }
}
