package com.svenschuitemaker.exocore.listener;

import com.svenschuitemaker.exocore.equipment.EquipmentService;
import com.svenschuitemaker.exocore.equipment.EquipmentType;
import com.svenschuitemaker.exocore.player.ProfileService;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;

public final class EquipmentRequirementListener implements Listener {

    private final EquipmentService equipmentService;
    private final ProfileService profileService;

    public EquipmentRequirementListener(
            EquipmentService equipmentService,
            ProfileService profileService
    ) {
        this.equipmentService = equipmentService;
        this.profileService = profileService;
    }

    @EventHandler(
            priority = EventPriority.HIGHEST,
            ignoreCancelled = true
    )
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }

        ItemStack checked = null;

        if (event.getSlotType() == InventoryType.SlotType.ARMOR) {
            checked = event.getCursor();
        } else if (event.isShiftClick()) {
            ItemStack current = event.getCurrentItem();
            EquipmentType type = equipmentService.type(current);
            if (type != null && type.isArmor()) {
                checked = current;
            }
        }

        if (checked == null || !equipmentService.isExoEquipment(checked)) {
            return;
        }

        EquipmentType type = equipmentService.type(checked);
        if (type == null || !type.isArmor()) {
            return;
        }

        if (!canUse(player, checked)) {
            event.setCancelled(true);
            sendRequirementMessage(player, checked);
        }
    }

    @EventHandler(
            priority = EventPriority.HIGHEST,
            ignoreCancelled = true
    )
    public void onRightClickEquip(PlayerInteractEvent event) {
        Action action = event.getAction();

        if (action != Action.RIGHT_CLICK_AIR
                && action != Action.RIGHT_CLICK_BLOCK) {
            return;
        }

        ItemStack item = event.getItem();
        EquipmentType type = equipmentService.type(item);

        if (type == null || !type.isArmor()) {
            return;
        }

        Player player = event.getPlayer();
        if (!canUse(player, item)) {
            event.setCancelled(true);
            sendRequirementMessage(player, item);
        }
    }

    private boolean canUse(Player player, ItemStack item) {
        int miningLevel = profileService.get(player).miningLevel();
        return equipmentService.meetsMiningLevel(item, miningLevel);
    }

    private void sendRequirementMessage(Player player, ItemStack item) {
        int requiredLevel = equipmentService.requiredMiningLevel(item);

        player.sendMessage(
                ChatColor.RED
                        + "You need Mining Level "
                        + requiredLevel
                        + " to use this equipment."
        );
    }
}
