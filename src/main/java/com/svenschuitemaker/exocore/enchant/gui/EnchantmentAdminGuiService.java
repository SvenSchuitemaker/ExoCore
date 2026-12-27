package com.svenschuitemaker.exocore.enchant.gui;

import com.svenschuitemaker.exocore.ExoCorePlugin;
import com.svenschuitemaker.exocore.config.ConfigManager;
import com.svenschuitemaker.exocore.enchant.EnchantmentDustService;
import com.svenschuitemaker.exocore.enchant.EnchantmentItemService;
import com.svenschuitemaker.exocore.enchant.EnchantmentRarity;
import com.svenschuitemaker.exocore.enchant.PickaxeEnchantment;
import com.svenschuitemaker.exocore.enchant.ForgeEventService;
import com.svenschuitemaker.exocore.mine.MiningEventService;
import com.svenschuitemaker.exocore.event.EventDataService;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public final class EnchantmentAdminGuiService {

    private static final int PAGE_SIZE = 45;

    private static final int BACK_SLOT = 45;
    private static final int PREVIOUS_SLOT = 48;
    private static final int CLOSE_SLOT = 49;
    private static final int NEXT_SLOT = 50;

    private final ExoCorePlugin plugin;
    private final EnchantmentDustService dustService;
    private final EnchantmentItemService itemService;
    private final ForgeEventService forgeEventService;
    private final MiningEventService miningEventService;
    private final EventDataService eventDataService;
    private final EnchantmentRegistry registry;
    private final DecimalFormat decimalFormat = new DecimalFormat("0.###");

    public EnchantmentAdminGuiService(
            ExoCorePlugin plugin,
            EnchantmentDustService dustService,
            EnchantmentItemService itemService,
            ForgeEventService forgeEventService,
            MiningEventService miningEventService,
            EventDataService eventDataService
    ) {
        this.plugin = plugin;
        this.dustService = dustService;
        this.itemService = itemService;
        this.forgeEventService = forgeEventService;
        this.miningEventService = miningEventService;
        this.eventDataService = eventDataService;
        this.registry = new EnchantmentRegistry(plugin);
    }

    public void open(Player player) {
        openMain(player);
    }

    public void handleClick(
            Player player,
            EnchantmentAdminGuiHolder holder,
            int rawSlot,
            ClickType click
    ) {
        if (rawSlot < 0) {
            return;
        }

        switch (holder.view()) {
            case MAIN -> handleMainClick(player, rawSlot);
            case ITEMS -> handleItemsClick(player, rawSlot);
            case EVENTS -> handleEventsClick(player, rawSlot, click);
            case MINING_EVENTS -> handleMiningEventsClick(player, rawSlot, click);
            case SETTINGS_CATEGORIES -> handleCategoryClick(player, rawSlot);
            case ENCHANTMENTS -> handleEnchantmentListClick(
                    player,
                    holder,
                    rawSlot
            );
            case ENCHANTMENT_EDITOR -> handleEditorClick(
                    player,
                    holder,
                    rawSlot,
                    click
            );
            case FORGE_EVENT_EDITOR -> handleForgeEventEditorClick(player, holder, rawSlot, click);
            case MINING_EVENT_EDITOR -> handleMiningEventEditorClick(player, holder, rawSlot, click);
            case EVENT_HISTORY -> handleHistoryClick(player, rawSlot);
            case GLOBAL_MODIFIERS -> handleGlobalModifiersClick(player, rawSlot, click);
            case CONFIRM_EVENT_REPLACE -> handleConfirmReplaceClick(player, holder, rawSlot);
        }
    }

    private void openMain(Player player) {
        Inventory inventory = createInventory(
                new EnchantmentAdminGuiHolder(
                        EnchantmentAdminGuiHolder.View.MAIN,
                        null,
                        0,
                        null
                ),
                36,
                "&5&lExoCore Admin"
        );

        inventory.setItem(
                10,
                simpleItem(
                        Material.BEACON,
                        "&d&lForge Events",
                        List.of(
                                "&7Start, stop and inspect",
                                "&7all Enchantment Forge Events.",
                                "",
                                "&eClick to open"
                        )
                )
        );

        inventory.setItem(
                12,
                simpleItem(
                        Material.DIAMOND_PICKAXE,
                        "&6&lMining Events",
                        List.of(
                                "&7Manage Mining XP, Player XP,",
                                "&7loot and treasure bonus events.",
                                "",
                                "&eClick to open"
                        )
                )
        );

        inventory.setItem(
                14,
                simpleItem(
                        Material.ENDER_CHEST,
                        "&b&lEnchanting Items",
                        List.of(
                                "&7Receive Protection Runes,",
                                "&7Purification Crystals, Extractors",
                                "&7and Enchantment Dust.",
                                "",
                                "&eClick to open"
                        )
                )
        );

        inventory.setItem(
                16,
                simpleItem(
                        Material.ENCHANTED_BOOK,
                        "&6&lEnchantment Settings",
                        List.of(
                                "&7Edit rarity, base success rates",
                                "&7and configured proc rates.",
                                "",
                                "&eClick to open"
                        )
                )
        );

        inventory.setItem(
                19,
                simpleItem(
                        Material.WRITABLE_BOOK,
                        "&e&lEvent History",
                        List.of(
                                "&7View recently started, stopped",
                                "&7and completed server events.",
                                "",
                                "&eClick to open"
                        )
                )
        );

        inventory.setItem(
                25,
                simpleItem(
                        Material.COMPARATOR,
                        "&a&lGlobal Modifiers",
                        List.of(
                                "&7Configure permanent global",
                                "&7mining and forge bonuses.",
                                "",
                                "&eClick to edit"
                        )
                )
        );

        inventory.setItem(
                22,
                simpleItem(
                        Material.CLOCK,
                        "&b&lActive Event Stack",
                        List.of(
                                forgeEventService.active() == null
                                        ? "&7Forge: &8None"
                                        : "&7Forge: &d"
                                                + formatKey(
                                                        forgeEventService
                                                                .active()
                                                                .key()
                                                ),
                                miningEventService.active() == null
                                        ? "&7Mining: &8None"
                                        : "&7Mining: &6"
                                                + formatKey(
                                                        miningEventService
                                                                .active()
                                                                .key()
                                                ),
                                "",
                                "&7One Forge Event and one",
                                "&7Mining Event can run together."
                        )
                )
        );

        inventory.setItem(
                31,
                simpleItem(
                        Material.BARRIER,
                        "&c&lClose",
                        List.of("&7Close this menu.")
                )
        );

        openInventory(player, inventory);
    }

    private void openItems(Player player) {
        Inventory inventory = createInventory(
                new EnchantmentAdminGuiHolder(
                        EnchantmentAdminGuiHolder.View.ITEMS,
                        null,
                        0,
                        null
                ),
                54,
                "&5&lEnchanting Items"
        );

        inventory.setItem(
                2,
                withAdminLore(
                        itemService.createUtility(
                                EnchantmentItemService.UtilityItem.PROTECTION_RUNE,
                                1
                        )
                )
        );

        inventory.setItem(
                4,
                withAdminLore(
                        itemService.createUtility(
                                EnchantmentItemService.UtilityItem.PURIFICATION_CRYSTAL,
                                1
                        )
                )
        );

        inventory.setItem(
                6,
                withAdminLore(
                        itemService.createUtility(
                                EnchantmentItemService.UtilityItem.EXTRACTOR,
                                1
                        )
                )
        );

        int percentage = dustService.minimumPercentage();

        for (int slot = 9;
             slot <= 35 && percentage <= dustService.maximumPercentage();
             slot++) {

            inventory.setItem(
                    slot,
                    withAdminLore(
                            dustService.createDust(percentage)
                    )
            );

            percentage++;
        }

        addFooter(inventory, true, false, false);
        openInventory(player, inventory);
    }

    private void openEvents(Player player) {
        Inventory inventory = createInventory(
                new EnchantmentAdminGuiHolder(
                        EnchantmentAdminGuiHolder.View.EVENTS,
                        null,
                        0,
                        null
                ),
                36,
                "&5&lForge Events"
        );

        setEventItem(
                inventory,
                10,
                ForgeEventService.ForgeEventType.ENCHANTMENT_SURGE,
                Material.ENCHANTED_GOLDEN_APPLE,
                "&d"
        );

        setEventItem(
                inventory,
                12,
                ForgeEventService.ForgeEventType.POWERUP_RUSH,
                Material.NETHER_STAR,
                "&b"
        );

        setEventItem(
                inventory,
                14,
                ForgeEventService.ForgeEventType.DUST_STORM,
                Material.GLOWSTONE_DUST,
                "&e"
        );

        setEventItem(
                inventory,
                16,
                ForgeEventService.ForgeEventType.MYTHIC_WINDOW,
                Material.DRAGON_BREATH,
                "&5"
        );

        ForgeEventService.ForgeEventType active = forgeEventService.active();

        inventory.setItem(
                22,
                simpleItem(
                        active == null ? Material.CLOCK : Material.RECOVERY_COMPASS,
                        active == null
                                ? "&7&lNo Active Event"
                                : "&a&lActive: " + formatKey(active.key()),
                        active == null
                                ? List.of("&7No Forge Event is currently active.")
                                : List.of(
                                        "&7Remaining:",
                                        "&f" + forgeEventService.formattedRemainingTime()
                                )
                )
        );

        inventory.setItem(
                31,
                simpleItem(
                        Material.BARRIER,
                        "&c&lStop Active Event",
                        List.of(
                                active == null
                                        ? "&7There is no active event."
                                        : "&eClick to stop " + formatKey(active.key()) + "."
                        )
                )
        );

        inventory.setItem(
                27,
                simpleItem(
                        Material.ARROW,
                        "&e&lBack",
                        List.of("&7Return to the control center.")
                )
        );

        openInventory(player, inventory);
    }

    private void openMiningEvents(Player player) {
        Inventory inventory = createInventory(
                new EnchantmentAdminGuiHolder(
                        EnchantmentAdminGuiHolder.View.MINING_EVENTS,
                        null,
                        0,
                        null
                ),
                45,
                "&6&lMining Events"
        );

        setMiningEventItem(
                inventory,
                10,
                MiningEventService.MiningEventType.MINING_RUSH,
                Material.EXPERIENCE_BOTTLE,
                "&a",
                "&7Extra Mining XP from mine nodes."
        );

        setMiningEventItem(
                inventory,
                12,
                MiningEventService.MiningEventType.EXPERIENCE_FRENZY,
                Material.SCULK,
                "&b",
                "&7Extra vanilla Player XP."
        );

        setMiningEventItem(
                inventory,
                14,
                MiningEventService.MiningEventType.LOOT_SURGE,
                Material.CHEST,
                "&e",
                "&7More normal mine loot."
        );

        setMiningEventItem(
                inventory,
                16,
                MiningEventService.MiningEventType.TREASURE_HUNT,
                Material.ENDER_CHEST,
                "&5",
                "&7Higher treasure discovery chance."
        );

        setMiningEventItem(
                inventory,
                22,
                MiningEventService.MiningEventType.FORTUNE_FESTIVAL,
                Material.NETHER_STAR,
                "&d",
                "&7A combined bonus to every mining reward."
        );

        MiningEventService.MiningEventType active =
                miningEventService.active();

        inventory.setItem(
                30,
                simpleItem(
                        active == null
                                ? Material.CLOCK
                                : Material.RECOVERY_COMPASS,
                        active == null
                                ? "&7&lNo Active Mining Event"
                                : "&a&lActive: " + formatKey(active.key()),
                        active == null
                                ? List.of(
                                        "&7No Mining Event is currently active."
                                )
                                : List.of(
                                        "&7Remaining:",
                                        "&f"
                                                + miningEventService
                                                        .formattedRemainingTime()
                                )
                )
        );

        inventory.setItem(
                32,
                simpleItem(
                        Material.BARRIER,
                        "&c&lStop Active Mining Event",
                        List.of(
                                active == null
                                        ? "&7There is no active event."
                                        : "&eClick to stop "
                                                + formatKey(active.key())
                                                + "."
                        )
                )
        );

        inventory.setItem(
                36,
                simpleItem(
                        Material.ARROW,
                        "&e&lBack",
                        List.of("&7Return to the ExoCore admin menu.")
                )
        );

        openInventory(player, inventory);
    }

    private void openSettingsCategories(Player player) {
        Inventory inventory = createInventory(
                new EnchantmentAdminGuiHolder(
                        EnchantmentAdminGuiHolder.View.SETTINGS_CATEGORIES,
                        null,
                        0,
                        null
                ),
                36,
                "&6&lEnchantment Settings"
        );

        setCategoryItem(inventory, 10, EnchantmentCategory.PICKAXE);
        setCategoryItem(inventory, 11, EnchantmentCategory.WEAPON);
        setCategoryItem(inventory, 12, EnchantmentCategory.HELMET);
        setCategoryItem(inventory, 14, EnchantmentCategory.CHESTPLATE);
        setCategoryItem(inventory, 15, EnchantmentCategory.LEGGINGS);
        setCategoryItem(inventory, 16, EnchantmentCategory.BOOTS);

        inventory.setItem(
                31,
                simpleItem(
                        Material.ARROW,
                        "&e&lBack",
                        List.of("&7Return to the control center.")
                )
        );

        openInventory(player, inventory);
    }

    private void openEnchantments(
            Player player,
            EnchantmentCategory category,
            int requestedPage
    ) {
        List<EnchantmentDefinition> definitions =
                sortedDefinitions(category);

        int maximumPage = Math.max(
                0,
                (definitions.size() - 1) / PAGE_SIZE
        );

        int page = Math.max(
                0,
                Math.min(requestedPage, maximumPage)
        );

        Inventory inventory = createInventory(
                new EnchantmentAdminGuiHolder(
                        EnchantmentAdminGuiHolder.View.ENCHANTMENTS,
                        category,
                        page,
                        null
                ),
                54,
                "&6&lEdit " + category.displayName()
        );

        int start = page * PAGE_SIZE;
        int end = Math.min(
                start + PAGE_SIZE,
                definitions.size()
        );

        for (int index = start; index < end; index++) {
            EnchantmentDefinition definition = definitions.get(index);

            inventory.setItem(
                    index - start,
                    enchantmentListItem(
                            definition,
                            category
                    )
            );
        }

        addFooter(
                inventory,
                true,
                page > 0,
                page < maximumPage
        );

        openInventory(player, inventory);
    }

    private void openEditor(
            Player player,
            EnchantmentCategory category,
            String enchantmentKey
    ) {
        EnchantmentDefinition definition = findDefinition(
                category,
                enchantmentKey
        );

        if (definition == null) {
            openEnchantments(player, category, 0);
            return;
        }

        Inventory inventory = createInventory(
                new EnchantmentAdminGuiHolder(
                        EnchantmentAdminGuiHolder.View.ENCHANTMENT_EDITOR,
                        category,
                        0,
                        definition.key()
                ),
                27,
                "&6&lEdit " + definition.displayName()
        );

        EnchantmentRarity rarity = rarity(
                definition,
                category
        );

        inventory.setItem(
                4,
                simpleItem(
                        definition.icon(),
                        rarity.color()
                                + "&l"
                                + definition.displayName(),
                        List.of(
                                "&7Category: &f" + category.displayName(),
                                "&7Maximum Level: &f" + definition.maxLevel()
                        )
                )
        );

        inventory.setItem(
                10,
                simpleItem(
                        Material.NETHER_STAR,
                        rarity.color() + "&lRarity: " + formatRarity(rarity),
                        List.of(
                                category == EnchantmentCategory.PICKAXE ? "&7Tier is fixed by the enchantment tree" : "&7Left click: next rarity",
                                category == EnchantmentCategory.PICKAXE ? "&7Edit prerequisites in pickaxe-tree.yml" : "&7Right click: previous rarity",
                                "",
                                category == EnchantmentCategory.PICKAXE ? "&8Simple → Uncommon → Elite" : "&8Common → Rare → Epic",
                                "&8→ Legendary → Mythic"
                        )
                )
        );

        double baseRate = baseSuccessRate(
                definition,
                category
        );

        inventory.setItem(
                13,
                simpleItem(
                        Material.LIME_DYE,
                        "&a&lBase Success Rate",
                        List.of(
                                "&7Current: &a"
                                        + decimalFormat.format(baseRate)
                                        + "%",
                                "",
                                "&eLeft click: &a+1%",
                                "&eRight click: &c-1%",
                                "&eShift + left: &a+5%",
                                "&eShift + right: &c-5%"
                        )
                )
        );

        ProcSetting proc = procSetting(
                definition,
                category
        );

        inventory.setItem(
                16,
                simpleItem(
                        proc == null
                                ? Material.GRAY_DYE
                                : Material.REDSTONE,
                        proc == null
                                ? "&7&lNo Proc Rate Setting"
                                : "&c&lProc Rate",
                        proc == null
                                ? List.of(
                                        "&7This enchantment has no",
                                        "&7configurable proc chance.",
                                        "",
                                        "&8Passive effects may use",
                                        "&8damage, speed or reduction values."
                                )
                                : List.of(
                                        "&7Setting: &f" + proc.displayPath(),
                                        "&7Current: &c"
                                                + decimalFormat.format(
                                                        proc.value() * 100.0D
                                                )
                                                + "%",
                                        "",
                                        "&eLeft click: &a+0.1%",
                                        "&eRight click: &c-0.1%",
                                        "&eShift + left: &a+1%",
                                        "&eShift + right: &c-1%"
                                )
                )
        );

        inventory.setItem(
                22,
                simpleItem(
                        Material.ARROW,
                        "&e&lBack",
                        List.of("&7Return to the enchantment list.")
                )
        );

        openInventory(player, inventory);
    }

    private void handleMainClick(Player player, int slot) {
        switch (slot) {
            case 10 -> openEvents(player);
            case 12 -> openMiningEvents(player);
            case 14 -> openItems(player);
            case 16 -> openSettingsCategories(player);
            case 19 -> openEventHistory(player);
            case 25 -> openGlobalModifiers(player);
            case 31 -> player.closeInventory();
            default -> {
            }
        }
    }

    private void handleItemsClick(Player player, int slot) {
        if (slot == BACK_SLOT) {
            openMain(player);
            return;
        }

        if (slot == CLOSE_SLOT) {
            player.closeInventory();
            return;
        }

        ItemStack reward = createRewardForSlot(slot);
        give(player, reward);
    }

    private void handleEventsClick(
            Player player,
            int slot,
            ClickType click
    ) {
        if (slot == 27) {
            openMain(player);
            return;
        }

        if (slot == 31) {
            forgeEventService.stop(true);
            openEvents(player);
            return;
        }

        ForgeEventService.ForgeEventType type = switch (slot) {
            case 10 -> ForgeEventService.ForgeEventType.ENCHANTMENT_SURGE;
            case 12 -> ForgeEventService.ForgeEventType.POWERUP_RUSH;
            case 14 -> ForgeEventService.ForgeEventType.DUST_STORM;
            case 16 -> ForgeEventService.ForgeEventType.MYTHIC_WINDOW;
            default -> null;
        };

        if (type == null) {
            return;
        }

        if (click == ClickType.MIDDLE) {
            openForgeEventEditor(player, type);
            return;
        }

        long durationTicks;

        if (click.isShiftClick()) {
            durationTicks = 20L * 60L * 30L;
        } else if (click.isRightClick()) {
            durationTicks = 20L * 60L * 60L;
        } else {
            durationTicks = 20L * 60L * 15L;
        }

        ForgeEventService.ForgeEventType current = forgeEventService.active();

        if (current != null && current != type) {
            openReplaceConfirmation(
                    player,
                    "forge|" + type.key() + "|" + durationTicks
            );
            return;
        }

        forgeEventService.start(
                type,
                durationTicks,
                player.getName()
        );
        openEvents(player);
    }

    private void handleMiningEventsClick(
            Player player,
            int slot,
            ClickType click
    ) {
        if (slot == 36) {
            openMain(player);
            return;
        }

        if (slot == 32) {
            miningEventService.stop(true);
            openMiningEvents(player);
            return;
        }

        MiningEventService.MiningEventType type = switch (slot) {
            case 10 -> MiningEventService.MiningEventType.MINING_RUSH;
            case 12 -> MiningEventService.MiningEventType.EXPERIENCE_FRENZY;
            case 14 -> MiningEventService.MiningEventType.LOOT_SURGE;
            case 16 -> MiningEventService.MiningEventType.TREASURE_HUNT;
            case 22 -> MiningEventService.MiningEventType.FORTUNE_FESTIVAL;
            default -> null;
        };

        if (type == null) {
            return;
        }

        if (click == ClickType.MIDDLE) {
            openMiningEventEditor(player, type);
            return;
        }

        long durationTicks;

        if (click.isShiftClick()) {
            durationTicks = 20L * 60L * 30L;
        } else if (click.isRightClick()) {
            durationTicks = 20L * 60L * 60L;
        } else {
            durationTicks = 20L * 60L * 15L;
        }

        MiningEventService.MiningEventType current = miningEventService.active();

        if (current != null && current != type) {
            openReplaceConfirmation(
                    player,
                    "mining|" + type.key() + "|" + durationTicks
            );
            return;
        }

        miningEventService.start(
                type,
                durationTicks,
                player.getName()
        );
        openMiningEvents(player);
    }

    private void handleCategoryClick(Player player, int slot) {
        if (slot == 31) {
            openMain(player);
            return;
        }

        EnchantmentCategory category = switch (slot) {
            case 10 -> EnchantmentCategory.PICKAXE;
            case 11 -> EnchantmentCategory.WEAPON;
            case 12 -> EnchantmentCategory.HELMET;
            case 14 -> EnchantmentCategory.CHESTPLATE;
            case 15 -> EnchantmentCategory.LEGGINGS;
            case 16 -> EnchantmentCategory.BOOTS;
            default -> null;
        };

        if (category != null) {
            openEnchantments(player, category, 0);
        }
    }

    private void handleEnchantmentListClick(
            Player player,
            EnchantmentAdminGuiHolder holder,
            int slot
    ) {
        if (slot == BACK_SLOT) {
            openSettingsCategories(player);
            return;
        }

        if (slot == CLOSE_SLOT) {
            player.closeInventory();
            return;
        }

        if (slot == PREVIOUS_SLOT) {
            openEnchantments(
                    player,
                    holder.category(),
                    holder.page() - 1
            );
            return;
        }

        if (slot == NEXT_SLOT) {
            openEnchantments(
                    player,
                    holder.category(),
                    holder.page() + 1
            );
            return;
        }

        if (slot < 0 || slot >= PAGE_SIZE) {
            return;
        }

        List<EnchantmentDefinition> definitions =
                sortedDefinitions(holder.category());

        int index = holder.page() * PAGE_SIZE + slot;

        if (index < 0 || index >= definitions.size()) {
            return;
        }

        openEditor(
                player,
                holder.category(),
                definitions.get(index).key()
        );
    }

    private void handleEditorClick(
            Player player,
            EnchantmentAdminGuiHolder holder,
            int slot,
            ClickType click
    ) {
        EnchantmentDefinition definition = findDefinition(
                holder.category(),
                holder.enchantmentKey()
        );

        if (definition == null) {
            openEnchantments(player, holder.category(), 0);
            return;
        }

        if (slot == 22) {
            openEnchantments(player, holder.category(), 0);
            return;
        }

        if (slot == 10) {
            changeRarity(
                    definition,
                    holder.category(),
                    click.isRightClick() ? -1 : 1
            );
            openEditor(
                    player,
                    holder.category(),
                    definition.key()
            );
            return;
        }

        if (slot == 13) {
            double change = click.isShiftClick() ? 5.0D : 1.0D;
            if (click.isRightClick()) {
                change = -change;
            }

            changeBaseRate(
                    definition,
                    holder.category(),
                    change
            );

            openEditor(
                    player,
                    holder.category(),
                    definition.key()
            );
            return;
        }

        if (slot == 16) {
            ProcSetting proc = procSetting(
                    definition,
                    holder.category()
            );

            if (proc == null) {
                return;
            }

            double change = click.isShiftClick()
                    ? 0.01D
                    : 0.001D;

            if (click.isRightClick()) {
                change = -change;
            }

            double updated = Math.max(
                    0.0D,
                    Math.min(
                            1.0D,
                            proc.value() + change
                    )
            );

            plugin.getConfigManager().setAndSave(
                    proc.fileName(),
                    proc.path(),
                    updated
            );

            playChangeSound(player);

            openEditor(
                    player,
                    holder.category(),
                    definition.key()
            );
        }
    }

    private void changeRarity(
            EnchantmentDefinition definition,
            EnchantmentCategory category,
            int direction
    ) {
        if (category == EnchantmentCategory.PICKAXE) return; // tier is part of the tree definition
        EnchantmentRarity current = rarity(
                definition,
                category
        );

        EnchantmentRarity[] values = {EnchantmentRarity.COMMON, EnchantmentRarity.RARE, EnchantmentRarity.EPIC, EnchantmentRarity.LEGENDARY, EnchantmentRarity.MYTHIC};
        int index = java.util.Arrays.asList(values).indexOf(current) + direction;

        if (index < 0) {
            index = values.length - 1;
        } else if (index >= values.length) {
            index = 0;
        }

        String base = enchantmentBasePath(
                definition,
                category
        );

        plugin.getConfigManager().setAndSave(
                configFile(category),
                base + ".rarity",
                values[index].key()
        );
    }

    private void changeBaseRate(
            EnchantmentDefinition definition,
            EnchantmentCategory category,
            double change
    ) {
        String path = enchantmentBasePath(
                definition,
                category
        ) + ".base-success-rate";

        double current = plugin.getConfig().getDouble(
                path,
                75.0D
        );

        double updated = Math.max(
                0.0D,
                Math.min(100.0D, current + change)
        );

        plugin.getConfigManager().setAndSave(
                configFile(category),
                path,
                updated
        );
    }

    private void setEventItem(
            Inventory inventory,
            int slot,
            ForgeEventService.ForgeEventType type,
            Material material,
            String color
    ) {
        boolean active = forgeEventService.is(type);

        List<String> lore = new ArrayList<>();
        lore.addAll(forgeEventDescription(type));
        lore.add("");
        lore.add(active ? "&aCurrently active" : "&7Currently inactive");

        if (active) {
            lore.add(
                    "&7Remaining: &f"
                            + forgeEventService.formattedRemainingTime()
            );
        }

        lore.add("");
        lore.add("&eLeft click: &f15 minutes");
        lore.add("&eShift click: &f30 minutes");
        lore.add("&eRight click: &f1 hour");
        lore.add("&eMiddle click: &fEdit event values");

        inventory.setItem(
                slot,
                simpleItem(
                        material,
                        color + "&l" + formatKey(type.key()),
                        lore
                )
        );
    }

    private List<String> forgeEventDescription(
            ForgeEventService.ForgeEventType type
    ) {
        return switch (type) {
            case ENCHANTMENT_SURGE -> List.of(
                    "&7Increases every forge",
                    "&7enchantment success chance.",
                    "",
                    "&7Success bonus: &a+"
                            + decimalFormat.format(
                                    plugin.getConfig().getDouble(
                                            "forge-events."
                                                    + "enchantment-surge."
                                                    + "success-bonus",
                                            10.0D
                                    )
                            )
                            + "%"
            );

            case POWERUP_RUSH -> List.of(
                    "&7Makes forge powerups",
                    "&7appear more frequently.",
                    "",
                    "&7Powerup chance: &b"
                            + decimalFormat.format(
                                    plugin.getConfig().getDouble(
                                            "forge-events."
                                                    + "powerup-rush."
                                                    + "chance-multiplier",
                                            2.0D
                                    )
                            )
                            + "x"
            );

            case DUST_STORM -> List.of(
                    "&7Makes Enchantment Dust",
                    "&7give a larger success bonus.",
                    "",
                    "&7Dust strength: &e"
                            + decimalFormat.format(
                                    plugin.getConfig().getDouble(
                                            "forge-events."
                                                    + "dust-storm."
                                                    + "bonus-multiplier",
                                            1.5D
                                    )
                            )
                            + "x"
            );

            case MYTHIC_WINDOW -> List.of(
                    "&7Makes Epic, Legendary and",
                    "&7Mythic enchants appear more often.",
                    "",
                    "&7High-rarity weight: &d"
                            + decimalFormat.format(
                                    plugin.getConfig().getDouble(
                                            "forge-events."
                                                    + "mythic-window."
                                                    + "high-rarity-weight-multiplier",
                                            3.0D
                                    )
                            )
                            + "x"
            );
        };
    }

    private void setMiningEventItem(
            Inventory inventory,
            int slot,
            MiningEventService.MiningEventType type,
            Material material,
            String color,
            String description
    ) {
        boolean active = miningEventService.is(type);

        List<String> lore = new ArrayList<>();
        lore.add(description);
        lore.add("");
        lore.add(
                "&7Mining XP: &f"
                        + decimalFormat.format(
                                miningEventMultiplier(
                                        type,
                                        "mining-xp-multiplier",
                                        1.0D
                                )
                        )
                        + "x"
        );
        lore.add(
                "&7Player XP: &f"
                        + decimalFormat.format(
                                miningEventMultiplier(
                                        type,
                                        "player-xp-multiplier",
                                        1.0D
                                )
                        )
                        + "x"
        );
        lore.add(
                "&7Loot: &f"
                        + decimalFormat.format(
                                miningEventMultiplier(
                                        type,
                                        "loot-multiplier",
                                        1.0D
                                )
                        )
                        + "x"
        );
        lore.add(
                "&7Treasure chance: &f"
                        + decimalFormat.format(
                                miningEventMultiplier(
                                        type,
                                        "treasure-chance-multiplier",
                                        1.0D
                                )
                        )
                        + "x"
        );
        lore.add("");
        lore.add(active ? "&aCurrently active" : "&7Currently inactive");
        lore.add("");
        lore.add("&eLeft click: &f15 minutes");
        lore.add("&eShift click: &f30 minutes");
        lore.add("&eRight click: &f1 hour");
        lore.add("&eMiddle click: &fEdit event values");

        inventory.setItem(
                slot,
                simpleItem(
                        material,
                        color + "&l" + formatKey(type.key()),
                        lore
                )
        );
    }

    private double miningEventMultiplier(
            MiningEventService.MiningEventType type,
            String setting,
            double fallback
    ) {
        return plugin.getConfig().getDouble(
                "mining-events."
                        + type.key()
                        + "."
                        + setting,
                fallback
        );
    }

    private void setCategoryItem(
            Inventory inventory,
            int slot,
            EnchantmentCategory category
    ) {
        inventory.setItem(
                slot,
                simpleItem(
                        category.icon(),
                        "&b&l" + category.displayName(),
                        List.of(
                                "&7" + category.description(),
                                "",
                                "&fEnchantments: &b"
                                        + registry.forCategory(category).size(),
                                "",
                                "&eClick to edit"
                        )
                )
        );
    }

    private ItemStack enchantmentListItem(
            EnchantmentDefinition definition,
            EnchantmentCategory category
    ) {
        EnchantmentRarity rarity = rarity(
                definition,
                category
        );

        ProcSetting proc = procSetting(
                definition,
                category
        );

        List<String> lore = new ArrayList<>();

        lore.add(
                "&7Rarity: "
                        + rarity.color()
                        + formatRarity(rarity)
        );

        lore.add(
                "&7Base success rate: &a"
                        + decimalFormat.format(
                                baseSuccessRate(
                                        definition,
                                        category
                                )
                        )
                        + "%"
        );

        lore.add(
                proc == null
                        ? "&7Proc rate: &8Not configured"
                        : "&7Proc rate: &c"
                        + decimalFormat.format(proc.value() * 100.0D)
                        + "%"
        );

        lore.add("");
        lore.add("&eClick to edit");

        return simpleItem(
                definition.icon(),
                rarity.color()
                        + "&l"
                        + definition.displayName(),
                lore
        );
    }

    private List<EnchantmentDefinition> sortedDefinitions(
            EnchantmentCategory category
    ) {
        List<EnchantmentDefinition> definitions =
                new ArrayList<>(
                        registry.forCategory(category)
                );

        definitions.sort(
                Comparator
                        .comparingInt(
                                (EnchantmentDefinition definition) ->
                                        rarity(
                                                definition,
                                                category
                                        ).ordinal()
                        )
                        .thenComparing(
                                EnchantmentDefinition::displayName,
                                String.CASE_INSENSITIVE_ORDER
                        )
        );

        return definitions;
    }

    private EnchantmentDefinition findDefinition(
            EnchantmentCategory category,
            String key
    ) {
        if (category == null || key == null) {
            return null;
        }

        return registry.forCategory(category)
                .stream()
                .filter(
                        definition ->
                                definition.key().equalsIgnoreCase(key)
                )
                .findFirst()
                .orElse(null);
    }

    private EnchantmentRarity rarity(
            EnchantmentDefinition definition,
            EnchantmentCategory category
    ) {
        if (category == EnchantmentCategory.PICKAXE) return PickaxeEnchantment.parse(definition.key()).tier();
        return EnchantmentRarity.parse(
                plugin.getConfig().getString(
                        enchantmentBasePath(
                                definition,
                                category
                        ) + ".rarity",
                        "common"
                )
        );
    }

    private double baseSuccessRate(
            EnchantmentDefinition definition,
            EnchantmentCategory category
    ) {
        return plugin.getConfig().getDouble(
                enchantmentBasePath(
                        definition,
                        category
                ) + ".base-success-rate",
                75.0D
        );
    }

    private ProcSetting procSetting(
            EnchantmentDefinition definition,
            EnchantmentCategory category
    ) {
        if (category == EnchantmentCategory.PICKAXE) {
            String base = enchantmentBasePath(
                    definition,
                    category
            );

            for (String key : List.of(
                    "chance-per-level",
                    "activation-chance-base",
                    "bonus-chance-per-level"
            )) {
                String path = base + "." + key;

                if (plugin.getConfig().contains(path)) {
                    return new ProcSetting(
                            ConfigManager.PICKAXE_TREE,
                            path,
                            key,
                            plugin.getConfig().getDouble(path)
                    );
                }
            }

            return null;
        }

        ConfigurationSection effects =
                plugin.getConfig().getConfigurationSection(
                        "equipment-effects"
                );

        if (effects == null) {
            return null;
        }

        String path = findProcPath(
                effects,
                "equipment-effects",
                definition.key()
        );

        if (path == null) {
            return null;
        }

        return new ProcSetting(
                ConfigManager.EQUIPMENT,
                path,
                path.substring(path.lastIndexOf('.') + 1),
                plugin.getConfig().getDouble(path)
        );
    }

    private String findProcPath(
            ConfigurationSection section,
            String currentPath,
            String enchantmentKey
    ) {
        for (String key : section.getKeys(false)) {
            Object value = section.get(key);
            String childPath = currentPath + "." + key;

            if (value instanceof ConfigurationSection child) {
                if (key.equalsIgnoreCase(enchantmentKey)) {
                    for (String candidate : List.of(
                            "chance-per-level",
                            "activation-chance-base"
                    )) {
                        if (child.contains(candidate)) {
                            return childPath + "." + candidate;
                        }
                    }
                }

                String nested = findProcPath(
                        child,
                        childPath,
                        enchantmentKey
                );

                if (nested != null) {
                    return nested;
                }
            }
        }

        return null;
    }

    private String enchantmentBasePath(
            EnchantmentDefinition definition,
            EnchantmentCategory category
    ) {
        return category == EnchantmentCategory.PICKAXE
                ? "pickaxe-enchantments." + definition.key()
                : "equipment-enchantments." + definition.key();
    }

    private String configFile(EnchantmentCategory category) {
        return category == EnchantmentCategory.PICKAXE
                ? ConfigManager.PICKAXE_TREE
                : ConfigManager.EQUIPMENT;
    }

    private ItemStack createRewardForSlot(int slot) {
        return switch (slot) {
            case 2 -> itemService.createUtility(
                    EnchantmentItemService.UtilityItem.PROTECTION_RUNE,
                    1
            );
            case 4 -> itemService.createUtility(
                    EnchantmentItemService.UtilityItem.PURIFICATION_CRYSTAL,
                    1
            );
            case 6 -> itemService.createUtility(
                    EnchantmentItemService.UtilityItem.EXTRACTOR,
                    1
            );
            default -> createDustForSlot(slot);
        };
    }

    private ItemStack createDustForSlot(int slot) {
        if (slot < 9 || slot > 35) {
            return null;
        }

        int percentage =
                dustService.minimumPercentage()
                        + (slot - 9);

        if (percentage > dustService.maximumPercentage()) {
            return null;
        }

        return dustService.createDust(percentage);
    }

    private void give(Player player, ItemStack item) {
        if (item == null || item.getType().isAir()) {
            return;
        }

        Map<Integer, ItemStack> leftovers =
                player.getInventory().addItem(item);

        for (ItemStack leftover : leftovers.values()) {
            player.getWorld().dropItemNaturally(
                    player.getLocation(),
                    leftover
            );
        }

        player.playSound(
                player.getLocation(),
                Sound.ENTITY_ITEM_PICKUP,
                0.8F,
                1.25F
        );
    }

    private ItemStack withAdminLore(ItemStack original) {
        ItemStack item = original.clone();
        ItemMeta meta = item.getItemMeta();

        if (meta == null) {
            return item;
        }

        List<String> lore =
                meta.hasLore() && meta.getLore() != null
                        ? new ArrayList<>(meta.getLore())
                        : new ArrayList<>();

        lore.add("");
        lore.add(color("&eClick to receive &f1x&e."));

        meta.setLore(lore);
        item.setItemMeta(meta);

        return item;
    }

    private void addFooter(
            Inventory inventory,
            boolean back,
            boolean previous,
            boolean next
    ) {
        for (int slot = 45; slot < 54; slot++) {
            inventory.setItem(
                    slot,
                    simpleItem(
                            Material.BLACK_STAINED_GLASS_PANE,
                            " ",
                            List.of()
                    )
            );
        }

        if (back) {
            inventory.setItem(
                    BACK_SLOT,
                    simpleItem(
                            Material.ARROW,
                            "&e&lBack",
                            List.of("&7Return to the previous menu.")
                    )
            );
        }

        if (previous) {
            inventory.setItem(
                    PREVIOUS_SLOT,
                    simpleItem(
                            Material.SPECTRAL_ARROW,
                            "&e&lPrevious Page",
                            List.of("&7Open the previous page.")
                    )
            );
        }

        inventory.setItem(
                CLOSE_SLOT,
                simpleItem(
                        Material.BARRIER,
                        "&c&lClose",
                        List.of("&7Close this menu.")
                )
        );

        if (next) {
            inventory.setItem(
                    NEXT_SLOT,
                    simpleItem(
                            Material.SPECTRAL_ARROW,
                            "&e&lNext Page",
                            List.of("&7Open the next page.")
                    )
            );
        }
    }

    private Inventory createInventory(
            EnchantmentAdminGuiHolder holder,
            int size,
            String title
    ) {
        Inventory inventory = plugin.getServer().createInventory(
                holder,
                size,
                color(title)
        );

        fill(inventory);
        return inventory;
    }

    private void openInventory(
            Player player,
            Inventory inventory
    ) {
        player.openInventory(inventory);

        player.playSound(
                player.getLocation(),
                Sound.UI_BUTTON_CLICK,
                0.7F,
                1.1F
        );
    }

    private void openForgeEventEditor(
            Player player,
            ForgeEventService.ForgeEventType type
    ) {
        Inventory inventory = createInventory(
                new EnchantmentAdminGuiHolder(
                        EnchantmentAdminGuiHolder.View.FORGE_EVENT_EDITOR,
                        null,
                        0,
                        type.key()
                ),
                27,
                "&d&lEdit " + formatKey(type.key())
        );

        String base = "forge-events." + type.key() + ".";

        switch (type) {
            case ENCHANTMENT_SURGE -> inventory.setItem(
                    13,
                    editableValueItem(
                            Material.LIME_DYE,
                            "&a&lSuccess Bonus",
                            base + "success-bonus",
                            "%",
                            10.0D
                    )
            );
            case POWERUP_RUSH -> inventory.setItem(
                    13,
                    editableValueItem(
                            Material.NETHER_STAR,
                            "&b&lPowerup Chance Multiplier",
                            base + "chance-multiplier",
                            "x",
                            2.0D
                    )
            );
            case DUST_STORM -> inventory.setItem(
                    13,
                    editableValueItem(
                            Material.GLOWSTONE_DUST,
                            "&e&lDust Bonus Multiplier",
                            base + "bonus-multiplier",
                            "x",
                            1.5D
                    )
            );
            case MYTHIC_WINDOW -> inventory.setItem(
                    13,
                    editableValueItem(
                            Material.DRAGON_BREATH,
                            "&d&lHigh-Rarity Weight",
                            base + "high-rarity-weight-multiplier",
                            "x",
                            3.0D
                    )
            );
        }

        inventory.setItem(
                22,
                simpleItem(
                        Material.ARROW,
                        "&e&lBack",
                        List.of("&7Return to Forge Events.")
                )
        );

        openInventory(player, inventory);
    }

    private void openMiningEventEditor(
            Player player,
            MiningEventService.MiningEventType type
    ) {
        Inventory inventory = createInventory(
                new EnchantmentAdminGuiHolder(
                        EnchantmentAdminGuiHolder.View.MINING_EVENT_EDITOR,
                        null,
                        0,
                        type.key()
                ),
                36,
                "&6&lEdit " + formatKey(type.key())
        );

        String base = "mining-events." + type.key() + ".";

        inventory.setItem(
                10,
                editableValueItem(
                        Material.EXPERIENCE_BOTTLE,
                        "&a&lMining XP",
                        base + "mining-xp-multiplier",
                        "x",
                        1.0D
                )
        );

        inventory.setItem(
                12,
                editableValueItem(
                        Material.SCULK,
                        "&b&lPlayer XP",
                        base + "player-xp-multiplier",
                        "x",
                        1.0D
                )
        );

        inventory.setItem(
                14,
                editableValueItem(
                        Material.CHEST,
                        "&e&lLoot",
                        base + "loot-multiplier",
                        "x",
                        1.0D
                )
        );

        inventory.setItem(
                16,
                editableValueItem(
                        Material.ENDER_CHEST,
                        "&d&lTreasure Chance",
                        base + "treasure-chance-multiplier",
                        "x",
                        1.0D
                )
        );

        inventory.setItem(
                31,
                simpleItem(
                        Material.ARROW,
                        "&e&lBack",
                        List.of("&7Return to Mining Events.")
                )
        );

        openInventory(player, inventory);
    }

    private void openEventHistory(Player player) {
        Inventory inventory = createInventory(
                new EnchantmentAdminGuiHolder(
                        EnchantmentAdminGuiHolder.View.EVENT_HISTORY,
                        null,
                        0,
                        null
                ),
                54,
                "&e&lEvent History"
        );

        List<EventDataService.HistoryEntry> entries =
                eventDataService.history();

        int maximum = Math.min(45, entries.size());

        for (int index = 0; index < maximum; index++) {
            EventDataService.HistoryEntry entry = entries.get(index);

            inventory.setItem(
                    index,
                    simpleItem(
                            entry.family().equalsIgnoreCase("forge")
                                    ? Material.ENCHANTED_BOOK
                                    : Material.DIAMOND_PICKAXE,
                            entry.family().equalsIgnoreCase("forge")
                                    ? "&d&l" + formatKey(entry.type())
                                    : "&6&l" + formatKey(entry.type()),
                            List.of(
                                    "&7Family: &f"
                                            + formatKey(entry.family()),
                                    "&7Action: &f"
                                            + formatKey(
                                                    entry.action()
                                                            .toLowerCase(
                                                                    Locale.ROOT
                                                            )
                                            ),
                                    "&7Actor: &f" + entry.actor(),
                                    "&7Time: &f"
                                            + entry.formattedTimestamp(),
                                    entry.durationSeconds() > 0L
                                            ? "&7Duration: &f"
                                                    + formatHistoryDuration(
                                                            entry.durationSeconds()
                                                    )
                                            : "&7Duration: &8N/A"
                            )
                    )
            );
        }

        addFooter(inventory, true, false, false);
        openInventory(player, inventory);
    }

    private void openGlobalModifiers(Player player) {
        Inventory inventory = createInventory(
                new EnchantmentAdminGuiHolder(
                        EnchantmentAdminGuiHolder.View.GLOBAL_MODIFIERS,
                        null,
                        0,
                        null
                ),
                36,
                "&a&lGlobal Modifiers"
        );

        inventory.setItem(
                10,
                editableValueItem(
                        Material.EXPERIENCE_BOTTLE,
                        "&a&lMining XP Multiplier",
                        "global-modifiers.mining-xp-multiplier",
                        "x",
                        1.0D
                )
        );

        inventory.setItem(
                12,
                editableValueItem(
                        Material.SCULK,
                        "&b&lPlayer XP Multiplier",
                        "global-modifiers.player-xp-multiplier",
                        "x",
                        1.0D
                )
        );

        inventory.setItem(
                14,
                editableValueItem(
                        Material.CHEST,
                        "&e&lLoot Multiplier",
                        "global-modifiers.loot-multiplier",
                        "x",
                        1.0D
                )
        );

        inventory.setItem(
                16,
                editableValueItem(
                        Material.ENDER_CHEST,
                        "&d&lTreasure Chance Multiplier",
                        "global-modifiers.treasure-chance-multiplier",
                        "x",
                        1.0D
                )
        );

        inventory.setItem(
                22,
                editableValueItem(
                        Material.ENCHANTED_BOOK,
                        "&5&lForge Success Bonus",
                        "global-modifiers.forge-success-bonus",
                        "%",
                        0.0D
                )
        );

        inventory.setItem(
                31,
                simpleItem(
                        Material.ARROW,
                        "&e&lBack",
                        List.of("&7Return to ExoCore Admin.")
                )
        );

        openInventory(player, inventory);
    }

    private void openReplaceConfirmation(
            Player player,
            String context
    ) {
        String[] parts = context.split("\\|", 3);
        String family = parts[0];
        String target = parts.length > 1 ? parts[1] : "event";

        Inventory inventory = createInventory(
                new EnchantmentAdminGuiHolder(
                        EnchantmentAdminGuiHolder.View.CONFIRM_EVENT_REPLACE,
                        null,
                        0,
                        context
                ),
                27,
                "&c&lReplace Active Event?"
        );

        inventory.setItem(
                11,
                simpleItem(
                        Material.LIME_CONCRETE,
                        "&a&lConfirm",
                        List.of(
                                "&7Replace the current "
                                        + formatKey(family)
                                        + " event with:",
                                "&f" + formatKey(target)
                        )
                )
        );

        inventory.setItem(
                15,
                simpleItem(
                        Material.RED_CONCRETE,
                        "&c&lCancel",
                        List.of("&7Keep the current event active.")
                )
        );

        openInventory(player, inventory);
    }

    private void handleForgeEventEditorClick(
            Player player,
            EnchantmentAdminGuiHolder holder,
            int slot,
            ClickType click
    ) {
        if (slot == 22) {
            openEvents(player);
            return;
        }

        if (slot != 13) {
            return;
        }

        ForgeEventService.ForgeEventType type =
                ForgeEventService.ForgeEventType.parse(
                        holder.enchantmentKey()
                );

        if (type == null) {
            openEvents(player);
            return;
        }

        String path = switch (type) {
            case ENCHANTMENT_SURGE ->
                    "forge-events.enchantment-surge.success-bonus";
            case POWERUP_RUSH ->
                    "forge-events.powerup-rush.chance-multiplier";
            case DUST_STORM ->
                    "forge-events.dust-storm.bonus-multiplier";
            case MYTHIC_WINDOW ->
                    "forge-events.mythic-window.high-rarity-weight-multiplier";
        };

        adjustSetting(
                ConfigManager.ENCHANTING,
                path,
                click,
                type == ForgeEventService.ForgeEventType.ENCHANTMENT_SURGE
                        ? 1.0D
                        : 0.1D,
                0.0D,
                type == ForgeEventService.ForgeEventType.ENCHANTMENT_SURGE
                        ? 100.0D
                        : 10.0D
        );

        openForgeEventEditor(player, type);
    }

    private void handleMiningEventEditorClick(
            Player player,
            EnchantmentAdminGuiHolder holder,
            int slot,
            ClickType click
    ) {
        if (slot == 31) {
            openMiningEvents(player);
            return;
        }

        String setting = switch (slot) {
            case 10 -> "mining-xp-multiplier";
            case 12 -> "player-xp-multiplier";
            case 14 -> "loot-multiplier";
            case 16 -> "treasure-chance-multiplier";
            default -> null;
        };

        MiningEventService.MiningEventType type =
                MiningEventService.MiningEventType.parse(
                        holder.enchantmentKey()
                );

        if (setting == null || type == null) {
            return;
        }

        adjustSetting(
                ConfigManager.MINING_EVENTS,
                "mining-events."
                        + type.key()
                        + "."
                        + setting,
                click,
                0.1D,
                0.0D,
                10.0D
        );

        openMiningEventEditor(player, type);
    }

    private void handleHistoryClick(Player player, int slot) {
        if (slot == BACK_SLOT) {
            openMain(player);
        } else if (slot == CLOSE_SLOT) {
            player.closeInventory();
        }
    }

    private void handleGlobalModifiersClick(
            Player player,
            int slot,
            ClickType click
    ) {
        if (slot == 31) {
            openMain(player);
            return;
        }

        String setting = switch (slot) {
            case 10 -> "mining-xp-multiplier";
            case 12 -> "player-xp-multiplier";
            case 14 -> "loot-multiplier";
            case 16 -> "treasure-chance-multiplier";
            case 22 -> "forge-success-bonus";
            default -> null;
        };

        if (setting == null) {
            return;
        }

        adjustSetting(
                ConfigManager.GLOBAL_MODIFIERS,
                "global-modifiers." + setting,
                click,
                setting.equals("forge-success-bonus")
                        ? 1.0D
                        : 0.1D,
                0.0D,
                setting.equals("forge-success-bonus")
                        ? 100.0D
                        : 10.0D
        );

        openGlobalModifiers(player);
    }

    private void handleConfirmReplaceClick(
            Player player,
            EnchantmentAdminGuiHolder holder,
            int slot
    ) {
        String context = holder.enchantmentKey();

        if (context == null) {
            openMain(player);
            return;
        }

        String[] parts = context.split("\\|", 3);

        if (parts.length != 3) {
            openMain(player);
            return;
        }

        if (slot == 15) {
            if (parts[0].equalsIgnoreCase("forge")) {
                openEvents(player);
            } else {
                openMiningEvents(player);
            }
            return;
        }

        if (slot != 11) {
            return;
        }

        long ticks;

        try {
            ticks = Long.parseLong(parts[2]);
        } catch (NumberFormatException exception) {
            openMain(player);
            return;
        }

        if (parts[0].equalsIgnoreCase("forge")) {
            ForgeEventService.ForgeEventType type =
                    ForgeEventService.ForgeEventType.parse(parts[1]);

            if (type != null) {
                forgeEventService.start(
                        type,
                        ticks,
                        player.getName()
                );
            }

            openEvents(player);
            return;
        }

        MiningEventService.MiningEventType type =
                MiningEventService.MiningEventType.parse(parts[1]);

        if (type != null) {
            miningEventService.start(
                    type,
                    ticks,
                    player.getName()
            );
        }

        openMiningEvents(player);
    }

    private ItemStack editableValueItem(
            Material material,
            String name,
            String path,
            String suffix,
            double fallback
    ) {
        return simpleItem(
                material,
                name,
                List.of(
                        "&7Current: &f"
                                + decimalFormat.format(
                                        plugin.getConfig().getDouble(
                                                path,
                                                fallback
                                        )
                                )
                                + suffix,
                        "",
                        "&eLeft click: &a+small",
                        "&eRight click: &c-small",
                        "&eShift + left: &a+large",
                        "&eShift + right: &c-large"
                )
        );
    }

    private void adjustSetting(
            String fileName,
            String path,
            ClickType click,
            double smallStep,
            double minimum,
            double maximum
    ) {
        double step = click.isShiftClick()
                ? smallStep * 5.0D
                : smallStep;

        if (click.isRightClick()) {
            step = -step;
        }

        double current = plugin.getConfig().getDouble(path);
        double updated = Math.max(
                minimum,
                Math.min(maximum, current + step)
        );

        plugin.getConfigManager().setAndSave(
                fileName,
                path,
                updated
        );
    }

    private String formatHistoryDuration(long seconds) {
        long hours = seconds / 3600L;
        long minutes = (seconds % 3600L) / 60L;
        long remainder = seconds % 60L;

        return String.format(
                Locale.ROOT,
                "%02dh %02dm %02ds",
                hours,
                minutes,
                remainder
        );
    }

    private ItemStack simpleItem(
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

        meta.setLore(
                lore.stream()
                        .map(this::color)
                        .toList()
        );

        meta.addItemFlags(
                ItemFlag.HIDE_ATTRIBUTES,
                ItemFlag.HIDE_ENCHANTS,
                ItemFlag.HIDE_UNBREAKABLE
        );

        item.setItemMeta(meta);
        return item;
    }

    private void fill(Inventory inventory) {
        ItemStack filler = simpleItem(
                Material.BLACK_STAINED_GLASS_PANE,
                " ",
                List.of()
        );

        for (int slot = 0;
             slot < inventory.getSize();
             slot++) {

            inventory.setItem(slot, filler);
        }
    }

    private String formatRarity(EnchantmentRarity rarity) {
        return formatKey(rarity.key());
    }

    private String formatKey(String key) {
        String[] parts = key.split("-");
        StringBuilder result = new StringBuilder();

        for (String part : parts) {
            if (part.isBlank()) {
                continue;
            }

            if (!result.isEmpty()) {
                result.append(' ');
            }

            result.append(
                    Character.toUpperCase(part.charAt(0))
            );

            if (part.length() > 1) {
                result.append(part.substring(1));
            }
        }

        return result.toString();
    }

    private void playChangeSound(Player player) {
        player.playSound(
                player.getLocation(),
                Sound.UI_BUTTON_CLICK,
                0.8F,
                1.35F
        );
    }

    private String color(String text) {
        return ChatColor.translateAlternateColorCodes(
                '&',
                text == null ? "" : text
        );
    }

    private record ProcSetting(
            String fileName,
            String path,
            String displayPath,
            double value
    ) {
    }
}
