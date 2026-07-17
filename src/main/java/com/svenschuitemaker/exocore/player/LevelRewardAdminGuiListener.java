package com.svenschuitemaker.exocore.player;

import com.svenschuitemaker.exocore.enchant.gui.EnchantmentAdminGuiHolder;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;

public final class LevelRewardAdminGuiListener implements Listener {

    private static final int MAIN_MENU_SLOT = 28;
    private static final int PAGE_SIZE = 45;
    private static final int BACK_SLOT = 45;
    private static final int PREVIOUS_SLOT = 48;
    private static final int CLOSE_SLOT = 49;
    private static final int NEXT_SLOT = 50;

    private final LevelRewardService rewardService;

    public LevelRewardAdminGuiListener(LevelRewardService rewardService) {
        this.rewardService = rewardService;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onAdminMenuOpen(InventoryOpenEvent event) {
        if (!(event.getPlayer() instanceof Player)) {
            return;
        }
        if (!(event.getInventory().getHolder() instanceof EnchantmentAdminGuiHolder holder)) {
            return;
        }
        if (holder.view() != EnchantmentAdminGuiHolder.View.MAIN) {
            return;
        }

        event.getInventory().setItem(
                MAIN_MENU_SLOT,
                item(
                        Material.EXPERIENCE_BOTTLE,
                        "&a&lPlayer Level Rewards",
                        List.of(
                                "&7Configure rewards for levels",
                                "&72, 3, 4, 5 and every 5 levels.",
                                "",
                                "&eClick to open"
                        )
                )
        );
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }

        Inventory top = event.getView().getTopInventory();
        if (top.getHolder() instanceof EnchantmentAdminGuiHolder holder
                && holder.view() == EnchantmentAdminGuiHolder.View.MAIN
                && event.getRawSlot() == MAIN_MENU_SLOT) {
            event.setCancelled(true);
            openLevels(player, 0);
            return;
        }

        if (!(top.getHolder() instanceof LevelRewardGuiHolder holder)) {
            return;
        }

        if (holder.view() == LevelRewardGuiHolder.View.EDITOR) {
            handleEditorClick(event, player, holder);
            return;
        }

        event.setCancelled(true);
        if (event.getRawSlot() < 0 || event.getRawSlot() >= top.getSize()) {
            return;
        }

        if (event.getRawSlot() == BACK_SLOT) {
            player.performCommand("exocoreadmin");
            return;
        }
        if (event.getRawSlot() == CLOSE_SLOT) {
            player.closeInventory();
            return;
        }
        if (event.getRawSlot() == PREVIOUS_SLOT && holder.page() > 0) {
            openLevels(player, holder.page() - 1);
            return;
        }

        List<Integer> levels = rewardService.configurableLevels();
        int maxPage = Math.max(0, (levels.size() - 1) / PAGE_SIZE);
        if (event.getRawSlot() == NEXT_SLOT && holder.page() < maxPage) {
            openLevels(player, holder.page() + 1);
            return;
        }

        if (event.getRawSlot() >= PAGE_SIZE) {
            return;
        }

        int index = holder.page() * PAGE_SIZE + event.getRawSlot();
        if (index < levels.size()) {
            openEditor(player, levels.get(index));
        }
    }

    private void handleEditorClick(
            InventoryClickEvent event,
            Player player,
            LevelRewardGuiHolder holder
    ) {
        int rawSlot = event.getRawSlot();
        int topSize = event.getView().getTopInventory().getSize();

        if (rawSlot >= 0 && rawSlot < PAGE_SIZE) {
            return;
        }

        if (rawSlot >= topSize) {
            if (event.isShiftClick()) {
                event.setCancelled(true);
            }
            return;
        }

        event.setCancelled(true);
        if (rawSlot == BACK_SLOT) {
            saveEditor(event.getView().getTopInventory(), holder.level());
            openLevels(player, pageForLevel(holder.level()));
        } else if (rawSlot == CLOSE_SLOT) {
            saveEditor(event.getView().getTopInventory(), holder.level());
            player.closeInventory();
        }
    }

    @EventHandler
    public void onInventoryDrag(InventoryDragEvent event) {
        if (!(event.getView().getTopInventory().getHolder() instanceof LevelRewardGuiHolder holder)) {
            return;
        }

        if (holder.view() == LevelRewardGuiHolder.View.LEVELS) {
            event.setCancelled(true);
            return;
        }

        for (int slot : event.getRawSlots()) {
            if (slot >= PAGE_SIZE && slot < event.getView().getTopInventory().getSize()) {
                event.setCancelled(true);
                return;
            }
        }
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        if (!(event.getInventory().getHolder() instanceof LevelRewardGuiHolder holder)) {
            return;
        }
        if (holder.view() == LevelRewardGuiHolder.View.EDITOR) {
            saveEditor(event.getInventory(), holder.level());
        }
    }

    private void openLevels(Player player, int page) {
        List<Integer> levels = rewardService.configurableLevels();
        int maxPage = Math.max(0, (levels.size() - 1) / PAGE_SIZE);
        int safePage = Math.max(0, Math.min(page, maxPage));

        Inventory inventory = Bukkit.createInventory(
                new LevelRewardGuiHolder(LevelRewardGuiHolder.View.LEVELS, safePage, 0),
                54,
                color("&2&lPlayer Level Rewards")
        );

        int start = safePage * PAGE_SIZE;
        int end = Math.min(start + PAGE_SIZE, levels.size());
        for (int index = start; index < end; index++) {
            int level = levels.get(index);
            int rewardCount = rewardService.rewardCount(level);
            inventory.setItem(
                    index - start,
                    item(
                            rewardCount == 0 ? Material.GRAY_DYE : Material.LIME_DYE,
                            "&a&lLevel " + level,
                            List.of(
                                    "&7Configured items: &f" + rewardCount,
                                    "",
                                    rewardCount == 0
                                            ? "&cNo rewards configured"
                                            : "&aRewards configured",
                                    "",
                                    "&eClick to edit"
                            )
                    )
            );
        }

        inventory.setItem(BACK_SLOT, item(Material.ARROW, "&e&lBack", List.of("&7Return to ExoCore Admin.")));
        if (safePage > 0) {
            inventory.setItem(PREVIOUS_SLOT, item(Material.ARROW, "&e&lPrevious Page", List.of()));
        }
        inventory.setItem(CLOSE_SLOT, item(Material.BARRIER, "&c&lClose", List.of("&7Close this menu.")));
        if (safePage < maxPage) {
            inventory.setItem(NEXT_SLOT, item(Material.ARROW, "&e&lNext Page", List.of()));
        }

        player.openInventory(inventory);
    }

    private void openEditor(Player player, int level) {
        Inventory inventory = Bukkit.createInventory(
                new LevelRewardGuiHolder(LevelRewardGuiHolder.View.EDITOR, pageForLevel(level), level),
                54,
                color("&2&lLevel " + level + " Rewards")
        );

        List<ItemStack> rewards = rewardService.getRewards(level);
        for (int slot = 0; slot < Math.min(PAGE_SIZE, rewards.size()); slot++) {
            inventory.setItem(slot, rewards.get(slot).clone());
        }

        inventory.setItem(
                BACK_SLOT,
                item(Material.ARROW, "&e&lSave & Back", List.of("&7Save these rewards and return."))
        );
        inventory.setItem(
                CLOSE_SLOT,
                item(Material.LIME_DYE, "&a&lSave & Close", List.of("&7Save these rewards and close."))
        );
        inventory.setItem(
                53,
                item(
                        Material.BOOK,
                        "&b&lEditor Information",
                        List.of(
                                "&7Place reward items in the",
                                "&7top five rows of this menu.",
                                "",
                                "&7Stacks keep their exact amount,",
                                "&7name, lore and custom data."
                        )
                )
        );

        player.openInventory(inventory);
    }

    private void saveEditor(Inventory inventory, int level) {
        List<ItemStack> rewards = new ArrayList<>();
        for (int slot = 0; slot < PAGE_SIZE; slot++) {
            ItemStack itemStack = inventory.getItem(slot);
            if (itemStack != null && !itemStack.getType().isAir()) {
                rewards.add(itemStack.clone());
            }
        }
        rewardService.setRewards(level, rewards);
    }

    private int pageForLevel(int level) {
        int index = rewardService.configurableLevels().indexOf(level);
        return index < 0 ? 0 : index / PAGE_SIZE;
    }

    private ItemStack item(Material material, String name, List<String> lore) {
        ItemStack itemStack = new ItemStack(material);
        ItemMeta meta = itemStack.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(color(name));
            meta.setLore(lore.stream().map(this::color).toList());
            itemStack.setItemMeta(meta);
        }
        return itemStack;
    }

    private String color(String value) {
        return ChatColor.translateAlternateColorCodes('&', value);
    }
}
