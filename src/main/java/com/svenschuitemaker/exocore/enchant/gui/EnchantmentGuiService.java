package com.svenschuitemaker.exocore.enchant.gui;

import com.svenschuitemaker.exocore.enchant.EnchantmentRarity;
import com.svenschuitemaker.exocore.enchant.PickaxeEnchantment;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public final class EnchantmentGuiService {

    private static final int PAGE_SIZE = 45;

    private final JavaPlugin plugin;
    private final EnchantmentRegistry registry;

    public EnchantmentGuiService(JavaPlugin plugin) {
        this.plugin = plugin;
        this.registry = new EnchantmentRegistry(plugin);
    }

    public void openCategories(Player player) {
        EnchantmentGuiHolder holder = new EnchantmentGuiHolder(
                EnchantmentGuiHolder.View.CATEGORIES,
                null,
                0
        );

        Inventory inventory = plugin.getServer().createInventory(
                holder,
                27,
                color("&8ExoCore Enchantments")
        );

        fill(inventory, Material.GRAY_STAINED_GLASS_PANE);

        setCategory(inventory, 10, EnchantmentCategory.PICKAXE);
        setCategory(inventory, 11, EnchantmentCategory.WEAPON);
        setCategory(inventory, 12, EnchantmentCategory.HELMET);
        setCategory(inventory, 14, EnchantmentCategory.CHESTPLATE);
        setCategory(inventory, 15, EnchantmentCategory.LEGGINGS);
        setCategory(inventory, 16, EnchantmentCategory.BOOTS);

        inventory.setItem(
                22,
                item(
                        Material.BARRIER,
                        "&c&lClose",
                        List.of("&7Close this menu.")
                )
        );

        player.openInventory(inventory);
        player.playSound(
                player.getLocation(),
                Sound.BLOCK_ENDER_CHEST_OPEN,
                0.8F,
                1.2F
        );
    }

    public void openCategory(
            Player player,
            EnchantmentCategory category,
            int requestedPage
    ) {
        List<EnchantmentDefinition> enchantments = new ArrayList<>(
                registry.forCategory(category)
        );

        enchantments.sort(
                Comparator
                        .comparingInt(
                                (EnchantmentDefinition definition) ->
                                        rarity(definition, category).ordinal()
                        )
                        .reversed()
                        .thenComparing(
                                EnchantmentDefinition::displayName,
                                String.CASE_INSENSITIVE_ORDER
                        )
        );

        int maximumPage = Math.max(
                0,
                (enchantments.size() - 1) / PAGE_SIZE
        );

        int page = Math.max(
                0,
                Math.min(requestedPage, maximumPage)
        );

        EnchantmentGuiHolder holder = new EnchantmentGuiHolder(
                EnchantmentGuiHolder.View.ENCHANTMENTS,
                category,
                page
        );

        Inventory inventory = plugin.getServer().createInventory(
                holder,
                54,
                color("&8" + category.displayName() + " Enchantments")
        );

        int startIndex = page * PAGE_SIZE;
        int endIndex = Math.min(
                startIndex + PAGE_SIZE,
                enchantments.size()
        );

        for (int index = startIndex; index < endIndex; index++) {
            EnchantmentDefinition definition = enchantments.get(index);
            inventory.setItem(
                    index - startIndex,
                    enchantmentItem(definition, category)
            );
        }

        for (int slot = 45; slot < 54; slot++) {
            inventory.setItem(
                    slot,
                    item(Material.BLACK_STAINED_GLASS_PANE, " ", List.of())
            );
        }

        inventory.setItem(
                45,
                item(
                        Material.ARROW,
                        "&e&lBack",
                        List.of("&7Return to the category menu.")
                )
        );

        if (page > 0) {
            inventory.setItem(
                    48,
                    item(
                            Material.SPECTRAL_ARROW,
                            "&e&lPrevious Page",
                            List.of("&7Open page &f" + page + "&7.")
                    )
            );
        }

        inventory.setItem(
                49,
                item(
                        Material.BARRIER,
                        "&c&lClose",
                        List.of("&7Close this menu.")
                )
        );

        if (page < maximumPage) {
            inventory.setItem(
                    50,
                    item(
                            Material.SPECTRAL_ARROW,
                            "&e&lNext Page",
                            List.of("&7Open page &f" + (page + 2) + "&7.")
                    )
            );
        }

        player.openInventory(inventory);
        player.playSound(
                player.getLocation(),
                Sound.UI_BUTTON_CLICK,
                0.7F,
                1.1F
        );
    }

    private void setCategory(
            Inventory inventory,
            int slot,
            EnchantmentCategory category
    ) {
        int count = registry.forCategory(category).size();

        inventory.setItem(
                slot,
                item(
                        category.icon(),
                        "&b&l" + category.displayName(),
                        List.of(
                                "&7" + category.description(),
                                " ",
                                "&fAvailable enchantments: &b" + count,
                                " ",
                                "&eClick to view"
                        )
                )
        );
    }

    private ItemStack enchantmentItem(
            EnchantmentDefinition definition,
            EnchantmentCategory viewedCategory
    ) {
        EnchantmentRarity rarity = rarity(definition, viewedCategory);
        List<String> conflicts = conflicts(definition, viewedCategory);

        List<String> lore = new ArrayList<>();
        lore.add("&7Applicable to: &f" + viewedCategory.displayName());
        lore.add("&7Maximum Level: &b" + (viewedCategory == EnchantmentCategory.PICKAXE ? plugin.getConfig().getInt("pickaxe-enchantments." + definition.key() + ".max-level", definition.maxLevel()) : definition.maxLevel()));
        lore.add("&7Rarity: " + rarity.color() + formatRarity(rarity));
        lore.add(" ");
        lore.add("&fEffect:");
        lore.addAll(wrap(definition.description(), 34).stream()
                .map(line -> "&7" + line)
                .toList());

        if (viewedCategory == EnchantmentCategory.PICKAXE) {
            PickaxeEnchantment node = PickaxeEnchantment.parse(definition.key());
            String path = "pickaxe-enchantments." + node.key() + ".prerequisites";
            List<String> parents = plugin.getConfig().contains(path) ? plugin.getConfig().getStringList(path) : node.prerequisites();
            lore.add(" ");
            lore.add("&eUnlock requirements:");
            if (parents.isEmpty()) lore.add(node.tier() == EnchantmentRarity.SIMPLE ? "&7Available from the start" : "&cInvalid tree configuration");
            for (String parentKey : parents) {
                PickaxeEnchantment parent = PickaxeEnchantment.parse(parentKey);
                if (parent == null) lore.add("&cInvalid prerequisite: " + parentKey);
                else lore.add("&7" + parent.displayName() + " &b" + plugin.getConfig().getInt("pickaxe-enchantments." + parent.key() + ".max-level", parent.defaultMaxLevel()) + " (max)");
            }
        }
        if (!conflicts.isEmpty()) {
            lore.add(" ");
            lore.add("&c&lCannot combine with:");
            for (String conflict : conflicts) {
                lore.add("&8• &c" + conflict);
            }
        }

        lore.add(" ");
        lore.add("&8Custom ExoCore enchantment");

        return item(
                definition.icon(),
                rarity.color() + "&l" + definition.displayName(),
                lore
        );
    }

    private EnchantmentRarity rarity(
            EnchantmentDefinition definition,
            EnchantmentCategory category
    ) {
        if (category == EnchantmentCategory.PICKAXE) return PickaxeEnchantment.parse(definition.key()).tier();
        String section = category == EnchantmentCategory.PICKAXE
                ? "pickaxe-enchantments."
                : "equipment-enchantments.";

        return EnchantmentRarity.parse(
                plugin.getConfig().getString(
                        section + definition.key() + ".rarity",
                        "common"
                )
        );
    }

    private List<String> conflicts(
            EnchantmentDefinition definition,
            EnchantmentCategory category
    ) {
        if (category == EnchantmentCategory.PICKAXE) {
            return List.of();
        }

        List<String> sections = new ArrayList<>();
        switch (category) {
            case WEAPON -> sections.add("weapon");
            case HELMET -> {
                sections.add("armor");
                sections.add("helmet");
            }
            case CHESTPLATE -> {
                sections.add("armor");
                sections.add("chestplate");
            }
            case LEGGINGS -> {
                sections.add("armor");
                sections.add("leggings");
            }
            case BOOTS -> {
                sections.add("armor");
                sections.add("boots");
            }
            default -> {
                return List.of();
            }
        }

        Set<String> conflicts = new LinkedHashSet<>();

        for (String section : sections) {
            List<?> groups = plugin.getConfig().getList(
                    "equipment-enchantment-conflicts." + section,
                    List.of()
            );

            for (Object configuredGroup : groups) {
                if (!(configuredGroup instanceof List<?> group)) {
                    continue;
                }

                boolean containsCurrent = group.stream()
                        .map(String::valueOf)
                        .anyMatch(value -> value.equalsIgnoreCase(definition.key()));

                if (!containsCurrent) {
                    continue;
                }

                for (Object value : group) {
                    String key = String.valueOf(value);
                    if (!key.equalsIgnoreCase(definition.key())) {
                        conflicts.add(displayNameForKey(key));
                    }
                }
            }
        }

        return List.copyOf(conflicts);
    }

    private String displayNameForKey(String key) {
        return registry.forCategory(EnchantmentCategory.WEAPON).stream()
                .filter(definition -> definition.key().equalsIgnoreCase(key))
                .map(EnchantmentDefinition::displayName)
                .findFirst()
                .orElseGet(() -> Arrays.stream(key.split("-"))
                        .filter(part -> !part.isBlank())
                        .map(part -> part.substring(0, 1).toUpperCase(Locale.ROOT)
                                + part.substring(1).toLowerCase(Locale.ROOT))
                        .reduce((left, right) -> left + " " + right)
                        .orElse(key));
    }

    private String formatRarity(EnchantmentRarity rarity) {
        String lower = rarity.name().toLowerCase(Locale.ROOT);
        return lower.substring(0, 1).toUpperCase(Locale.ROOT)
                + lower.substring(1);
    }

    private ItemStack item(
            Material material,
            String name,
            List<String> lore
    ) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();

        if (meta == null) {
            return item;
        }

        meta.setDisplayName(color(name));
        meta.setLore(lore.stream().map(this::color).toList());
        meta.addItemFlags(
                ItemFlag.HIDE_ATTRIBUTES,
                ItemFlag.HIDE_ENCHANTS,
                ItemFlag.HIDE_UNBREAKABLE
        );

        item.setItemMeta(meta);
        return item;
    }

    private void fill(
            Inventory inventory,
            Material material
    ) {
        ItemStack filler = item(material, " ", List.of());

        for (int slot = 0; slot < inventory.getSize(); slot++) {
            inventory.setItem(slot, filler);
        }
    }

    private List<String> wrap(
            String value,
            int maximumLength
    ) {
        List<String> lines = new ArrayList<>();
        StringBuilder current = new StringBuilder();

        for (String word : Arrays.asList(value.split("\\s+"))) {
            if (!current.isEmpty()
                    && current.length() + word.length() + 1 > maximumLength) {
                lines.add(current.toString());
                current.setLength(0);
            }

            if (!current.isEmpty()) {
                current.append(' ');
            }

            current.append(word);
        }

        if (!current.isEmpty()) {
            lines.add(current.toString());
        }

        return lines;
    }

    private String color(String value) {
        return ChatColor.translateAlternateColorCodes(
                '&',
                value == null ? "" : value
        );
    }
}
