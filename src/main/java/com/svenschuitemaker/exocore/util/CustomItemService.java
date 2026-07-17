package com.svenschuitemaker.exocore.util;

import com.svenschuitemaker.exocore.mine.MineType;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.List;

public final class CustomItemService {

    private final NamespacedKey itemIdKey;

    public CustomItemService(JavaPlugin plugin) {
        this.itemIdKey = new NamespacedKey(plugin, "item_id");
    }

    public ItemStack createMineDrop(MineType type, int amount) {
        Material material = switch (type) {
            case COAL -> Material.COAL;
            case IRON -> Material.RAW_IRON;
            case LAPIS -> Material.LAPIS_LAZULI;
            case REDSTONE -> Material.REDSTONE;
            case GOLD -> Material.RAW_GOLD;
            case DIAMOND -> Material.DIAMOND;
        };

        String name = switch (type) {
            case COAL -> "Coal Chunk";
            case IRON -> "Unrefined Iron";
            case LAPIS -> "Lapis Fragment";
            case REDSTONE -> "Redstone Component";
            case GOLD -> "Unrefined Gold";
            case DIAMOND -> "Diamond Fragment";
        };

        return create(
                material,
                amount,
                type.itemId(),
                type.color() + name,
                List.of(ChatColor.DARK_GRAY + "ExoCore mining material")
        );
    }

    public ItemStack createAutoSmeltDrop(MineType type, int amount) {
        return switch (type) {
            case IRON -> create(
                    Material.IRON_INGOT,
                    amount,
                    "refined_iron",
                    ChatColor.WHITE + "Refined Iron",
                    List.of(ChatColor.DARK_GRAY + "Automatically refined by Auto Smelt")
            );
            case GOLD -> create(
                    Material.GOLD_INGOT,
                    amount,
                    "refined_gold",
                    ChatColor.GOLD + "Refined Gold",
                    List.of(ChatColor.DARK_GRAY + "Automatically refined by Auto Smelt")
            );
            default -> createMineDrop(type, amount);
        };
    }

    public ItemStack createUnrefinedGem(int amount) {
        return create(
                Material.AMETHYST_SHARD,
                amount,
                "unrefined_gem",
                ChatColor.LIGHT_PURPLE + "Unrefined Gem",
                List.of(ChatColor.GRAY + "Can be refined into a valuable gem later.")
        );
    }

    public ItemStack createToken(int amount) {
        return create(
                Material.SUNFLOWER,
                amount,
                "mining_token",
                ChatColor.GOLD + "Mining Token",
                List.of(ChatColor.GRAY + "A rare token found while mining.")
        );
    }

    public ItemStack createTreasure(int amount) {
        return create(
                Material.PRISMARINE_CRYSTALS,
                amount,
                "ancient_fragment",
                ChatColor.AQUA + "Ancient Fragment",
                List.of(ChatColor.GRAY + "A mysterious treasure from deep underground.")
        );
    }

    public ItemStack createSpecialMaterial(String id, int amount) {
        return switch (id.toLowerCase()) {
            case "lead" -> create(
                    Material.IRON_NUGGET,
                    amount,
                    "lead",
                    ChatColor.DARK_GRAY + "Lead",
                    List.of(ChatColor.GRAY + "A rare expedition material.")
            );
            case "zinc" -> create(
                    Material.QUARTZ,
                    amount,
                    "zinc",
                    ChatColor.WHITE + "Zinc",
                    List.of(ChatColor.GRAY + "A rare expedition material.")
            );
            case "plasma" -> create(
                    Material.ECHO_SHARD,
                    amount,
                    "plasma",
                    ChatColor.LIGHT_PURPLE + "Plasma",
                    List.of(ChatColor.GRAY + "Unstable energy from special events.")
            );
            default -> null;
        };
    }

    public String getItemId(ItemStack itemStack) {
        if (itemStack == null || !itemStack.hasItemMeta()) {
            return null;
        }

        return itemStack.getItemMeta()
                .getPersistentDataContainer()
                .get(itemIdKey, PersistentDataType.STRING);
    }

    private ItemStack create(
            Material material,
            int amount,
            String id,
            String name,
            List<String> lore
    ) {
        ItemStack item = new ItemStack(material, Math.max(1, amount));
        ItemMeta meta = item.getItemMeta();

        if (meta == null) {
            return item;
        }

        meta.setDisplayName(name);
        meta.setLore(lore);
        meta.getPersistentDataContainer().set(
                itemIdKey,
                PersistentDataType.STRING,
                id
        );
        item.setItemMeta(meta);
        return item;
    }
}
