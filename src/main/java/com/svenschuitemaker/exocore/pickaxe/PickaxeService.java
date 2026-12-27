package com.svenschuitemaker.exocore.pickaxe;

import com.svenschuitemaker.exocore.enchant.PickaxeEnchantment;
import com.svenschuitemaker.exocore.enchant.PickaxeTreeRules;
import java.util.Arrays;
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

public final class PickaxeService {

    private static final String PICKAXE_ID = "exo_pickaxe";

    private final JavaPlugin plugin;
    private final NamespacedKey itemIdKey;
    private final NamespacedKey levelKey;
    private final NamespacedKey experienceKey;
    private final NamespacedKey blocksMinedKey;
    private final Map<PickaxeEnchantment, NamespacedKey> enchantmentKeys =
            new EnumMap<>(PickaxeEnchantment.class);
    private final NumberFormat numberFormat =
            NumberFormat.getIntegerInstance(Locale.US);

    public PickaxeService(JavaPlugin plugin) {
        this.plugin = plugin;
        this.itemIdKey = new NamespacedKey(plugin, "item_id");
        this.levelKey = new NamespacedKey(plugin, "pickaxe_level");
        this.experienceKey = new NamespacedKey(plugin, "pickaxe_experience");
        this.blocksMinedKey = new NamespacedKey(plugin, "pickaxe_blocks_mined");

        for (PickaxeEnchantment enchantment : PickaxeEnchantment.values()) {
            enchantmentKeys.put(
                    enchantment,
                    new NamespacedKey(
                            plugin,
                            "tree_enchant_" + enchantment.key().replace('-', '_')
                    )
            );
        }
    }

    public ItemStack createStarterPickaxe() {
        Material material = Material.matchMaterial(
                plugin.getConfig().getString(
                        "pickaxe.material",
                        "IRON_PICKAXE"
                )
        );

        if (material == null || !material.name().endsWith("_PICKAXE")) {
            material = Material.IRON_PICKAXE;
        }

        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();

        if (meta == null) {
            return item;
        }

        PersistentDataContainer data = meta.getPersistentDataContainer();
        data.set(itemIdKey, PersistentDataType.STRING, PICKAXE_ID);
        data.set(levelKey, PersistentDataType.INTEGER, 1);
        data.set(experienceKey, PersistentDataType.LONG, 0L);
        data.set(blocksMinedKey, PersistentDataType.LONG, 0L);

        meta.setUnbreakable(
                plugin.getConfig().getBoolean(
                        "pickaxe.unbreakable",
                        true
                )
        );

        item.setItemMeta(meta);
        updateLore(item);
        return item;
    }

    public boolean isExoPickaxe(ItemStack item) {
        if (item == null || item.getType().isAir()) {
            return false;
        }

        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return false;
        }

        String itemId = meta.getPersistentDataContainer().get(
                itemIdKey,
                PersistentDataType.STRING
        );

        return PICKAXE_ID.equals(itemId);
    }

    public int level(ItemStack item) {
        if (!isExoPickaxe(item)) {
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
        if (!isExoPickaxe(item)) {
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

    public long blocksMined(ItemStack item) {
        if (!isExoPickaxe(item)) {
            return 0L;
        }

        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return 0L;
        }

        return Math.max(
                0L,
                meta.getPersistentDataContainer().getOrDefault(
                        blocksMinedKey,
                        PersistentDataType.LONG,
                        0L
                )
        );
    }

    public int enchantmentLevel(
            ItemStack item,
            PickaxeEnchantment enchantment
    ) {
        if (!isExoPickaxe(item) || enchantment == null) {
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

    public int maxEnchantmentLevel(PickaxeEnchantment enchantment) {
        return Math.max(
                1,
                plugin.getConfig().getInt(
                        "pickaxe-enchantments."
                                + enchantment.key()
                                + ".max-level",
                        enchantment.defaultMaxLevel()
                )
        );
    }

    public boolean canUpgrade(
            ItemStack item,
            PickaxeEnchantment enchantment
    ) {
        return isExoPickaxe(item) && enchantment != null
                && enchantmentLevel(item, enchantment) < maxEnchantmentLevel(enchantment)
                && isUnlocked(item, enchantment);
    }

    public List<String> prerequisites(PickaxeEnchantment enchantment) {
        String path = "pickaxe-enchantments." + enchantment.key() + ".prerequisites";
        if (!plugin.getConfig().contains(path)) return enchantment.prerequisites();
        if (!plugin.getConfig().isList(path)) return List.of("invalid-prerequisite");
        List<?> configured = plugin.getConfig().getList(path);
        if (configured == null || configured.stream().anyMatch(value -> !(value instanceof String)))
            return List.of("invalid-prerequisite");
        return plugin.getConfig().getStringList(path);
    }

    public boolean isUnlocked(ItemStack item, PickaxeEnchantment enchantment) {
        return isExoPickaxe(item) && PickaxeTreeRules.unlocked(enchantment, this::prerequisites,
                node -> enchantmentLevel(item, node), this::maxEnchantmentLevel);
    }

    public int activeEnchantmentLevel(ItemStack item, PickaxeEnchantment enchantment) {
        int current = enchantmentLevel(item, enchantment);
        return current > 0 && isUnlocked(item, enchantment) ? Math.min(current, maxEnchantmentLevel(enchantment)) : 0;
    }

    public boolean canRemoveEnchantment(ItemStack item, PickaxeEnchantment enchantment) {
        return isExoPickaxe(item) && enchantmentLevel(item, enchantment) > 0
                && PickaxeTreeRules.canRemove(enchantment, this::prerequisites, node -> enchantmentLevel(item, node));
    }

    public long requiredExperience(int level) {
        long base = Math.max(
                1L,
                plugin.getConfig().getLong(
                        "pickaxe.experience.base",
                        50L
                )
        );

        long linear = Math.max(
                0L,
                plugin.getConfig().getLong(
                        "pickaxe.experience.linear",
                        35L
                )
        );

        long quadratic = Math.max(
                0L,
                plugin.getConfig().getLong(
                        "pickaxe.experience.quadratic",
                        15L
                )
        );

        long progressionLevel = Math.max(1, level) - 1L;

        return Math.max(
                1L,
                base
                        + linear * progressionLevel
                        + quadratic * progressionLevel * progressionLevel
        );
    }

    public boolean isReadyToEnchant(ItemStack item) {
        return isExoPickaxe(item)
                && experience(item) >= requiredExperience(level(item))
                && Arrays.stream(PickaxeEnchantment.values()).anyMatch(e -> canUpgrade(item, e));
    }

    /**
     * Adds XP directly to a specific Exo Pickaxe.
     *
     * XP is intentionally not capped at the current level requirement. This
     * allows XP items to store several future enchantment levels on one
     * pickaxe. Each successful or failed pit attempt only consumes the XP
     * required for the level that was just completed.
     *
     * @return the amount that was added
     */
    public long addExperience(ItemStack item, long amount) {
        if (!isExoPickaxe(item) || amount <= 0L) {
            return 0L;
        }

        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return 0L;
        }

        long current = experience(item);
        long updated;

        if (Long.MAX_VALUE - current < amount) {
            updated = Long.MAX_VALUE;
        } else {
            updated = current + amount;
        }

        long applied = updated - current;
        if (applied <= 0L) {
            return 0L;
        }

        meta.getPersistentDataContainer().set(
                experienceKey,
                PersistentDataType.LONG,
                updated
        );
        item.setItemMeta(meta);
        updateLore(item);
        return applied;
    }

    /**
     * Removes an exact amount of stored XP from an Exo Pickaxe.
     */
    public boolean removeExperience(ItemStack item, long amount) {
        if (!isExoPickaxe(item) || amount <= 0L) {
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

    public void showReadyToEnchantTitle(Player player) {
        String title = plugin.getConfig().getString(
                "pickaxe.ready-title.title",
                "&b&lPICKAXE READY"
        );

        String subtitle = plugin.getConfig().getString(
                "pickaxe.ready-title.subtitle",
                "&7Go enchant your pickaxe first!"
        );

        player.sendTitle(
                color(title),
                color(subtitle),
                Math.max(
                        0,
                        plugin.getConfig().getInt(
                                "pickaxe.ready-title.fade-in-ticks",
                                5
                        )
                ),
                Math.max(
                        1,
                        plugin.getConfig().getInt(
                                "pickaxe.ready-title.stay-ticks",
                                40
                        )
                ),
                Math.max(
                        0,
                        plugin.getConfig().getInt(
                                "pickaxe.ready-title.fade-out-ticks",
                                10
                        )
                )
        );
    }

    public void addMiningProgress(
            Player player,
            long experienceAmount
    ) {
        ItemStack item = player.getInventory().getItemInMainHand();

        if (!isExoPickaxe(item)) {
            return;
        }

        if (isReadyToEnchant(item)) {
            showReadyToEnchantTitle(player);
            return;
        }

        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return;
        }

        PersistentDataContainer data = meta.getPersistentDataContainer();
        int currentLevel = Math.max(
                1,
                data.getOrDefault(
                        levelKey,
                        PersistentDataType.INTEGER,
                        1
                )
        );
        long required = requiredExperience(currentLevel);
        long currentExperience = Math.max(
                0L,
                data.getOrDefault(
                        experienceKey,
                        PersistentDataType.LONG,
                        0L
                )
        );
        long currentBlocks = Math.max(
                0L,
                data.getOrDefault(
                        blocksMinedKey,
                        PersistentDataType.LONG,
                        0L
                )
        );

        long updatedExperience = currentExperience >= required ? currentExperience : currentExperience
                + Math.min(required - currentExperience, Math.max(0L, experienceAmount));

        data.set(
                experienceKey,
                PersistentDataType.LONG,
                updatedExperience
        );
        data.set(
                blocksMinedKey,
                PersistentDataType.LONG,
                currentBlocks + 1L
        );

        item.setItemMeta(meta);
        updateLore(item);

        if (currentExperience < required && updatedExperience >= required && isReadyToEnchant(item)) {
            showReadyToEnchantTitle(player);
        }
    }

    /**
     * Completes one pit attempt. The pickaxe always gains one pickaxe level.
     * Only the XP required for the completed level is consumed; any remaining
     * XP stays on the pickaxe and may immediately make the next level ready.
     * The enchantment is only increased on success.
     */
    public void completeEnchantmentAttempt(
            ItemStack item,
            PickaxeEnchantment enchantment,
            boolean success
    ) {
        if (!isReadyToEnchant(item) || !canUpgrade(item, enchantment)) {
            return;
        }

        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return;
        }

        PersistentDataContainer data = meta.getPersistentDataContainer();
        int currentLevel = Math.max(
                1,
                data.getOrDefault(
                        levelKey,
                        PersistentDataType.INTEGER,
                        1
                )
        );

        long currentExperience = Math.max(
                0L,
                data.getOrDefault(
                        experienceKey,
                        PersistentDataType.LONG,
                        0L
                )
        );
        long levelCost = requiredExperience(currentLevel);
        long remainingExperience = Math.max(
                0L,
                currentExperience - levelCost
        );

        data.set(
                levelKey,
                PersistentDataType.INTEGER,
                currentLevel + 1
        );
        data.set(
                experienceKey,
                PersistentDataType.LONG,
                remainingExperience
        );

        if (success && enchantment != null && canUpgrade(item, enchantment)) {
            int currentEnchantLevel = enchantmentLevel(item, enchantment);
            data.set(
                    enchantmentKeys.get(enchantment),
                    PersistentDataType.INTEGER,
                    currentEnchantLevel + 1
            );
        }

        item.setItemMeta(meta);
        updateLore(item);
    }

    public boolean consumeEnchantmentAttempt(ItemStack item) {
        if (!isExoPickaxe(item) || !isReadyToEnchant(item)) {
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
            PickaxeEnchantment enchantment,
            int levels
    ) {
        if (levels <= 0 || !canUpgrade(item, enchantment)) {
            return 0;
        }

        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return 0;
        }

        int current = enchantmentLevel(item, enchantment);
        int maximum = maxEnchantmentLevel(enchantment);
        int updated = (int) Math.min(maximum, (long) current + levels);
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

    public void updateLore(ItemStack item) {
        if (!isExoPickaxe(item)) {
            return;
        }

        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return;
        }

        int currentLevel = level(item);
        long currentExperience = experience(item);
        long requiredExperience = requiredExperience(currentLevel);

        meta.setDisplayName(
                color(
                        plugin.getConfig().getString(
                                "pickaxe.name",
                                "&b&lEXO PICKAXE"
                        )
                )
        );

        List<String> lore = new ArrayList<>();
        lore.add(color("&7Pickaxe Level: &b" + currentLevel));
        lore.add(
                color(
                        "&7Blocks Mined: &f"
                                + numberFormat.format(blocksMined(item))
                )
        );
        lore.add("");
        lore.add(color("&bPickaxe XP:"));
        lore.add(createProgressBar(currentExperience, requiredExperience));
        lore.add(
                color(
                        "&f"
                                + numberFormat.format(currentExperience)
                                + "&7/&f"
                                + numberFormat.format(requiredExperience)
                )
        );

        List<String> enchantmentLore = new ArrayList<>();
        for (PickaxeEnchantment enchantment : PickaxeEnchantment.values()) {
            int enchantmentLevel = enchantmentLevel(item, enchantment);
            if (enchantmentLevel > 0) {
                enchantmentLore.add(
                        color(
                                enchantment.tier().color().toString()
                                        + enchantment.displayName()
                                        + ": &b"
                                        + enchantmentLevel
                        )
                );
            }
        }

        if (!enchantmentLore.isEmpty()) {
            lore.add("");
            lore.add(color("&dEnchantments:"));
            lore.addAll(enchantmentLore);
        }

        if (isReadyToEnchant(item)) {
            lore.add("");
            lore.add(color("&a&lREADY TO ENCHANT"));
            lore.add(
                    color(
                            "&7Drop this pickaxe into an Enchantment Pit."
                    )
            );
        }

        meta.setLore(lore);
        meta.setUnbreakable(
                plugin.getConfig().getBoolean(
                        "pickaxe.unbreakable",
                        true
                )
        );
        item.setItemMeta(meta);
    }

    private String createProgressBar(
            long current,
            long required
    ) {
        int length = Math.max(
                10,
                plugin.getConfig().getInt(
                        "pickaxe.lore-bar-length",
                        34
                )
        );

        double percentage = required <= 0L
                ? 1.0D
                : Math.min(
                        1.0D,
                        Math.max(0.0D, (double) current / (double) required)
                );

        int filled = (int) Math.round(percentage * length);
        String symbol = plugin.getConfig().getString(
                "pickaxe.lore-bar-symbol",
                ":"
        );

        if (symbol == null || symbol.isEmpty()) {
            symbol = ":";
        }

        return ChatColor.AQUA
                + symbol.repeat(filled)
                + ChatColor.DARK_GRAY
                + symbol.repeat(Math.max(0, length - filled));
    }

    public void setEnchantmentLevel(ItemStack item, PickaxeEnchantment enchantment, int level) {
        if (item == null || enchantment == null || !isExoPickaxe(item)) return;
        ItemMeta meta = item.getItemMeta(); if (meta == null) return;
        if (level <= 0) {
            if (!canRemoveEnchantment(item, enchantment)) return;
            meta.getPersistentDataContainer().remove(enchantmentKeys.get(enchantment));
        } else {
            int current = enchantmentLevel(item, enchantment);
            if (level <= current || !canUpgrade(item, enchantment)) return;
            meta.getPersistentDataContainer().set(enchantmentKeys.get(enchantment), PersistentDataType.INTEGER, Math.min(maxEnchantmentLevel(enchantment), level));
        }
        item.setItemMeta(meta); updateLore(item);
    }

    public int pity(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return 0;
        return item.getItemMeta().getPersistentDataContainer().getOrDefault(new NamespacedKey(plugin, "pickaxe_enchant_pity"), PersistentDataType.INTEGER, 0);
    }

    public void setPity(ItemStack item, int value) {
        if (item == null || !item.hasItemMeta()) return; ItemMeta meta=item.getItemMeta();
        meta.getPersistentDataContainer().set(new NamespacedKey(plugin, "pickaxe_enchant_pity"), PersistentDataType.INTEGER, Math.max(0,value)); item.setItemMeta(meta); updateLore(item);
    }

    private String color(String text) {
        return ChatColor.translateAlternateColorCodes(
                '&',
                text == null ? "" : text
        );
    }
}
