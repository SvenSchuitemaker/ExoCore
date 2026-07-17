package com.svenschuitemaker.exocore.enchant;

import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.List;

public final class EnchantmentDustService {

    private static final String ITEM_ID = "enchantment_dust";

    private final JavaPlugin plugin;
    private final NamespacedKey itemIdKey;
    private final NamespacedKey percentageKey;

    public EnchantmentDustService(JavaPlugin plugin) {
        this.plugin = plugin;
        this.itemIdKey = new NamespacedKey(plugin, "item_id");
        this.percentageKey = new NamespacedKey(plugin, "enchantment_dust_percent");
    }

    public ItemStack createDust(int percentage) {
        int clamped = clampPercentage(percentage);
        Material material = configuredMaterial();
        ItemStack item = new ItemStack(material, 1);
        ItemMeta meta = item.getItemMeta();

        if (meta == null) {
            return item;
        }

        PersistentDataContainer data = meta.getPersistentDataContainer();
        data.set(itemIdKey, PersistentDataType.STRING, ITEM_ID);
        data.set(percentageKey, PersistentDataType.INTEGER, clamped);

        String configuredName = plugin.getConfig().getString(
                "enchantment-dust.name",
                "&d&lEnchantment Dust &8[&a+{percent}%&8]"
        );
        meta.setDisplayName(color(replacePercent(configuredName, clamped)));

        List<String> configuredLore = plugin.getConfig().getStringList(
                "enchantment-dust.lore"
        );
        List<String> lore = new ArrayList<>();

        if (configuredLore.isEmpty()) {
            configuredLore = List.of(
                    "&7Adds &a+{percent}% &7success chance",
                    "&7to every visible enchantment.",
                    "",
                    "&7Throw this dust into an active",
                    "&dEnchantment Forge &7before choosing."
            );
        }

        for (String line : configuredLore) {
            lore.add(color(replacePercent(line, clamped)));
        }

        meta.setLore(lore);
        item.setItemMeta(meta);
        return item;
    }

    public boolean isDust(ItemStack item) {
        return ITEM_ID.equals(itemId(item));
    }

    public int percentage(ItemStack item) {
        if (!isDust(item) || item == null || !item.hasItemMeta()) {
            return 0;
        }

        Integer stored = item.getItemMeta()
                .getPersistentDataContainer()
                .get(percentageKey, PersistentDataType.INTEGER);

        return stored == null ? 0 : clampPercentage(stored);
    }

    public int minimumPercentage() {
        return Math.max(
                1,
                plugin.getConfig().getInt("enchantment-dust.minimum-percent", 1)
        );
    }

    public int maximumPercentage() {
        return Math.max(
                minimumPercentage(),
                plugin.getConfig().getInt("enchantment-dust.maximum-percent", 15)
        );
    }

    public int clampPercentage(int percentage) {
        return Math.max(
                minimumPercentage(),
                Math.min(maximumPercentage(), percentage)
        );
    }

    private String itemId(ItemStack item) {
        if (item == null || item.getType().isAir() || !item.hasItemMeta()) {
            return null;
        }

        return item.getItemMeta()
                .getPersistentDataContainer()
                .get(itemIdKey, PersistentDataType.STRING);
    }

    private Material configuredMaterial() {
        String configured = plugin.getConfig().getString(
                "enchantment-dust.material",
                Material.GLOWSTONE_DUST.name()
        );
        Material material = configured == null
                ? null
                : Material.matchMaterial(configured);
        return material == null ? Material.GLOWSTONE_DUST : material;
    }

    private String replacePercent(String text, int percentage) {
        return (text == null ? "" : text)
                .replace("{percent}", String.valueOf(percentage));
    }

    private String color(String text) {
        return ChatColor.translateAlternateColorCodes(
                '&',
                text == null ? "" : text
        );
    }
}
