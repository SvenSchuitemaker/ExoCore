package com.svenschuitemaker.exocore.listener;

import com.svenschuitemaker.exocore.enchant.EnchantmentPitService;
import com.svenschuitemaker.exocore.enchant.EnchantmentDustService;
import com.svenschuitemaker.exocore.enchant.EnchantmentItemService;
import com.svenschuitemaker.exocore.equipment.EquipmentService;
import com.svenschuitemaker.exocore.pickaxe.PickaxeService;
import com.svenschuitemaker.exocore.player.ProfileService;
import org.bukkit.ChatColor;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.ItemStack;

public final class EnchantmentPitListener implements Listener {

    private final EnchantmentPitService enchantmentPitService;
    private final PickaxeService pickaxeService;
    private final EquipmentService equipmentService;
    private final ProfileService profileService;
    private final EnchantmentDustService enchantmentDustService;
    private final EnchantmentItemService enchantmentItemService;

    public EnchantmentPitListener(
            EnchantmentPitService enchantmentPitService,
            PickaxeService pickaxeService,
            EquipmentService equipmentService,
            ProfileService profileService,
            EnchantmentDustService enchantmentDustService,
            EnchantmentItemService enchantmentItemService
    ) {
        this.enchantmentPitService = enchantmentPitService;
        this.pickaxeService = pickaxeService;
        this.equipmentService = equipmentService;
        this.profileService = profileService;
        this.enchantmentDustService = enchantmentDustService;
        this.enchantmentItemService = enchantmentItemService;
    }

    @EventHandler(
            priority = EventPriority.HIGHEST,
            ignoreCancelled = true
    )
    public void onPlayerDropItem(PlayerDropItemEvent event) {
        Player player = event.getPlayer();
        Item droppedItem = event.getItemDrop();
        ItemStack droppedStack = droppedItem.getItemStack();

        EnchantmentItemService.UtilityItem utilityItem = enchantmentItemService.utilityType(droppedStack);
        if (utilityItem != null) {
            if (enchantmentPitService.hasActiveSession(player) && enchantmentPitService.isInsideSessionForge(player, droppedItem.getLocation())) {
                if (!enchantmentPitService.tryApplyUtilityItem(player, droppedItem, utilityItem)) event.setCancelled(true);
            }
            return;
        }

        if (enchantmentDustService.isDust(droppedStack)) {
            handleEnchantmentDustDrop(event, player, droppedItem, droppedStack);
            return;
        }

        boolean pickaxe = pickaxeService.isExoPickaxe(droppedStack);
        boolean equipment = equipmentService.isExoEquipment(droppedStack);

        if (!pickaxe && !equipment) {
            return;
        }

        if (!enchantmentPitService.isConfigured()) {
            return;
        }

        if (!enchantmentPitService.isInsideActivationRadius(
                player.getLocation()
        )) {
            return;
        }

        if (equipment) {
            int miningLevel = profileService.get(player).miningLevel();
            int requiredLevel = equipmentService.requiredMiningLevel(
                    droppedStack
            );

            if (!equipmentService.meetsMiningLevel(
                    droppedStack,
                    miningLevel
            )) {
                event.setCancelled(true);
                player.sendTitle(
                        color("&c&lLEVEL TOO LOW"),
                        color(
                                "&7Required Mining Level: &c"
                                        + requiredLevel
                        ),
                        5,
                        40,
                        10
                );
                return;
            }
        }

        boolean ready = pickaxe
                ? pickaxeService.isReadyToEnchant(droppedStack)
                : equipmentService.isReadyToEnchant(droppedStack);

        if (!ready) {
            event.setCancelled(true);

            player.sendTitle(
                    color("&c&lNOT ENOUGH XP"),
                    color("&7Fill the Equipment Energy bar first."),
                    5,
                    40,
                    10
            );
            return;
        }

        if (enchantmentPitService.hasActiveSession(player)) {
            event.setCancelled(true);
            return;
        }

        boolean accepted =
                enchantmentPitService.tryAcceptDroppedPickaxe(
                        player,
                        droppedItem
                );

        if (!accepted && droppedItem.isValid()) {
            event.setCancelled(true);
        }
    }

    private void handleEnchantmentDustDrop(
            PlayerDropItemEvent event,
            Player player,
            Item droppedItem,
            ItemStack droppedStack
    ) {
        if (!enchantmentPitService.isConfigured()
                || !enchantmentPitService.isInsideActivationRadius(
                droppedItem.getLocation()
        )) {
            return;
        }

        if (!enchantmentPitService.hasActiveSession(player)) {
            event.setCancelled(true);
            return;
        }

        if (!enchantmentPitService.isInsideSessionForge(
                player,
                droppedItem.getLocation()
        )) {
            event.setCancelled(true);
            return;
        }

        int percentage = enchantmentDustService.percentage(droppedStack);
        int amount = Math.max(1, droppedStack.getAmount());

        if (!enchantmentPitService.tryApplyEnchantmentDust(
                player,
                droppedItem,
                percentage,
                amount
        )) {
            event.setCancelled(true);
        }
    }

    @EventHandler(
            priority = EventPriority.HIGHEST,
            ignoreCancelled = true
    )
    public void onOptionHit(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof Player player)) {
            return;
        }

        Entity hitEntity = event.getEntity();

        if (enchantmentPitService.handleOptionHit(player, hitEntity)) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        enchantmentPitService.hideOtherPlayersSessions(event.getPlayer());
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        enchantmentPitService.cancelSession(
                event.getPlayer(),
                true
        );
    }

    private String color(String value) {
        return ChatColor.translateAlternateColorCodes(
                '&',
                value == null ? "" : value
        );
    }
}
