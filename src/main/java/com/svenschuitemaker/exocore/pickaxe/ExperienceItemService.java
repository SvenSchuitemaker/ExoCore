package com.svenschuitemaker.exocore.pickaxe;

import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class ExperienceItemService {

    private static final String PICKAXE_XP_ID = "pickaxe_xp_item";
    private static final String PLAYER_XP_ID = "player_xp_bottle";

    private final JavaPlugin plugin;
    private final NamespacedKey itemIdKey;
    private final NamespacedKey experienceAmountKey;
    private final NumberFormat numberFormat = NumberFormat.getIntegerInstance(Locale.US);

    public ExperienceItemService(JavaPlugin plugin) {
        this.plugin = plugin;
        this.itemIdKey = new NamespacedKey(plugin, "item_id");
        this.experienceAmountKey = new NamespacedKey(plugin, "experience_amount");
    }

    public ItemStack createPickaxeExperienceItem(long amount) {
        Material material = material(
                "experience-items.pickaxe-xp.material",
                Material.LIME_DYE
        );

        ItemStack item = new ItemStack(material, 1);
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return item;
        }

        writeData(meta, PICKAXE_XP_ID, amount);
        meta.setDisplayName(color(plugin.getConfig().getString(
                "experience-items.pickaxe-xp.name",
                "&a&lEquipment Energy"
        )));

        List<String> lore = new ArrayList<>();
        lore.add(color("&7Contains: &b" + format(amount) + " Equipment Energy"));
        lore.add("");
        lore.add(color("&7Click this item onto an &bExo Pickaxe, Weapon or Armor"));
        lore.add(color("&7to transfer its stored experience."));
        lore.add("");
        lore.add(color("&8Click two Equipment Energy items"));
        lore.add(color("&8together to combine them."));
        meta.setLore(lore);

        item.setItemMeta(meta);
        return item;
    }

    public ItemStack createPlayerExperienceBottle(long amount) {
        Material material = material(
                "experience-items.player-xp.material",
                Material.HONEY_BOTTLE
        );

        ItemStack item = new ItemStack(material, 1);
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return item;
        }

        writeData(meta, PLAYER_XP_ID, amount);
        meta.setDisplayName(color(plugin.getConfig().getString(
                "experience-items.player-xp.name",
                "&a&lPlayer XP Bottle"
        )));

        List<String> lore = new ArrayList<>();
        lore.add(color("&7Contains: &a" + format(amount) + " Mining XP"));
        lore.add("");
        lore.add(color("&7Drink this bottle to receive"));
        lore.add(color("&7all stored player Mining XP."));
        meta.setLore(lore);

        item.setItemMeta(meta);
        return item;
    }

    public boolean isPickaxeExperienceItem(ItemStack item) {
        return PICKAXE_XP_ID.equals(itemId(item));
    }

    public boolean isPlayerExperienceBottle(ItemStack item) {
        return PLAYER_XP_ID.equals(itemId(item));
    }

    public long experienceAmount(ItemStack item) {
        if (item == null || !item.hasItemMeta()) {
            return 0L;
        }

        return Math.max(
                0L,
                item.getItemMeta().getPersistentDataContainer().getOrDefault(
                        experienceAmountKey,
                        PersistentDataType.LONG,
                        0L
                )
        );
    }

    public long safeAdd(long first, long second) {
        if (first < 0L || second < 0L) {
            return Math.max(0L, first) + Math.max(0L, second);
        }

        if (Long.MAX_VALUE - first < second) {
            return Long.MAX_VALUE;
        }

        return first + second;
    }

    private void writeData(ItemMeta meta, String id, long amount) {
        PersistentDataContainer data = meta.getPersistentDataContainer();
        data.set(itemIdKey, PersistentDataType.STRING, id);
        data.set(
                experienceAmountKey,
                PersistentDataType.LONG,
                Math.max(1L, amount)
        );
    }

    private String itemId(ItemStack item) {
        if (item == null || !item.hasItemMeta()) {
            return null;
        }

        return item.getItemMeta().getPersistentDataContainer().get(
                itemIdKey,
                PersistentDataType.STRING
        );
    }

    private Material material(String path, Material fallback) {
        String configured = plugin.getConfig().getString(path, fallback.name());
        Material material = configured == null ? null : Material.matchMaterial(configured);
        return material == null ? fallback : material;
    }

    private String format(long value) {
        return numberFormat.format(Math.max(0L, value));
    }

    private String color(String text) {
        return ChatColor.translateAlternateColorCodes('&', text == null ? "" : text);
    }
}
