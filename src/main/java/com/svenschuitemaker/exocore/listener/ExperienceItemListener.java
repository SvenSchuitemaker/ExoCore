package com.svenschuitemaker.exocore.listener;

import com.svenschuitemaker.exocore.pickaxe.ExperienceItemService;
import com.svenschuitemaker.exocore.pickaxe.PickaxeService;
import com.svenschuitemaker.exocore.equipment.EquipmentService;
import com.svenschuitemaker.exocore.player.ProfileService;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

public final class ExperienceItemListener implements Listener {

    private final JavaPlugin plugin;
    private final PickaxeService pickaxeService;
    private final ExperienceItemService experienceItemService;
    private final EquipmentService equipmentService;
    private final ProfileService profileService;

    public ExperienceItemListener(
            JavaPlugin plugin,
            PickaxeService pickaxeService,
            ExperienceItemService experienceItemService,
            EquipmentService equipmentService,
            ProfileService profileService
    ) {
        this.plugin = plugin;
        this.pickaxeService = pickaxeService;
        this.experienceItemService = experienceItemService;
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

        ItemStack cursor = event.getCursor();
        ItemStack current = event.getCurrentItem();

        if (!experienceItemService.isPickaxeExperienceItem(cursor)) {
            return;
        }

        if (pickaxeService.isExoPickaxe(current)) {
            event.setCancelled(true);

            applyPickaxeExperience(
                    player,
                    current,
                    cursor,
                    event
            );

            return;
        }

        if (equipmentService.isExoEquipment(current)) {
            event.setCancelled(true);
            applyEquipmentExperience(player, current, cursor, event);
            return;
        }

        if (!experienceItemService.isPickaxeExperienceItem(current)) {
            return;
        }

        event.setCancelled(true);

        long currentAmount =
                experienceItemService.experienceAmount(current);

        long cursorAmount =
                experienceItemService.experienceAmount(cursor);

        long combined =
                experienceItemService.safeAdd(
                        currentAmount,
                        cursorAmount
                );

        event.setCurrentItem(
                experienceItemService.createPickaxeExperienceItem(
                        combined
                )
        );

        event.setCursor(null);

        player.playSound(
                player.getLocation(),
                Sound.ENTITY_EXPERIENCE_ORB_PICKUP,
                0.8F,
                1.35F
        );

        player.sendMessage(
                ChatColor.AQUA
                        + "Combined Equipment Energy items into "
                        + ChatColor.WHITE
                        + combined
                        + ChatColor.AQUA
                        + " Energy."
        );
    }

    private void applyPickaxeExperience(
            Player player,
            ItemStack pickaxe,
            ItemStack experienceItem,
            InventoryClickEvent event
    ) {
        long stored =
                experienceItemService.experienceAmount(
                        experienceItem
                );

        if (stored <= 0L) {
            player.sendMessage(
                    ChatColor.RED
                            + "This Pickaxe XP item contains no XP."
            );
            return;
        }

        long applied =
                pickaxeService.addExperience(
                        pickaxe,
                        stored
                );

        if (applied <= 0L) {
            player.sendMessage(
                    ChatColor.RED
                            + "No Pickaxe XP could be added."
            );
            return;
        }

        event.setCurrentItem(pickaxe);
        event.setCursor(null);

        player.playSound(
                player.getLocation(),
                Sound.ENTITY_EXPERIENCE_ORB_PICKUP,
                1.0F,
                1.5F
        );

        player.spawnParticle(
                Particle.ENCHANT,
                player.getEyeLocation(),
                12,
                0.35D,
                0.35D,
                0.35D,
                0.0D
        );

        player.sendMessage(
                ChatColor.GREEN
                        + "Added "
                        + ChatColor.AQUA
                        + applied
                        + ChatColor.GREEN
                        + " Pickaxe XP."
        );

        if (pickaxeService.isReadyToEnchant(pickaxe)) {
            pickaxeService.showReadyToEnchantTitle(player);
        }
    }


    private void applyEquipmentExperience(
            Player player,
            ItemStack equipment,
            ItemStack experienceItem,
            InventoryClickEvent event
    ) {
        int miningLevel = profileService.get(player).miningLevel();
        int requiredLevel = equipmentService.requiredMiningLevel(equipment);

        if (!equipmentService.meetsMiningLevel(equipment, miningLevel)) {
            player.sendMessage(
                    ChatColor.RED
                            + "You need Mining Level "
                            + requiredLevel
                            + " to charge this equipment."
            );
            return;
        }

        long stored = experienceItemService.experienceAmount(experienceItem);
        if (stored <= 0L) {
            player.sendMessage(
                    ChatColor.RED
                            + "This Equipment Energy item contains no energy."
            );
            return;
        }

        long applied = equipmentService.addExperience(equipment, stored);
        if (applied <= 0L) {
            player.sendMessage(
                    ChatColor.RED
                            + "No Equipment Energy could be added."
            );
            return;
        }

        event.setCurrentItem(equipment);
        event.setCursor(null);

        player.playSound(
                player.getLocation(),
                Sound.ENTITY_EXPERIENCE_ORB_PICKUP,
                1.0F,
                1.5F
        );
        player.spawnParticle(
                Particle.ENCHANT,
                player.getEyeLocation(),
                12,
                0.35D,
                0.35D,
                0.35D,
                0.0D
        );
        player.sendMessage(
                ChatColor.GREEN
                        + "Added "
                        + ChatColor.AQUA
                        + applied
                        + ChatColor.GREEN
                        + " Equipment Energy."
        );

        if (equipmentService.isReadyToEnchant(equipment)) {
            equipmentService.showReadyTitle(player, equipment);
        }
    }

    @EventHandler(
            priority = EventPriority.HIGHEST,
            ignoreCancelled = true
    )
    public void onConsume(PlayerItemConsumeEvent event) {
        ItemStack consumedItem = event.getItem();

        if (!experienceItemService.isPlayerExperienceBottle(
                consumedItem
        )) {
            return;
        }

        Player player = event.getPlayer();

        long amount =
                experienceItemService.experienceAmount(
                        consumedItem
                );

        if (amount <= 0L) {
            event.setCancelled(true);

            player.sendMessage(
                    ChatColor.RED
                            + "This Mining XP Bottle contains no XP."
            );

            return;
        }

        /*
         * Cancel the vanilla result so Minecraft cannot create
         * an empty glass bottle.
         *
         * We remove exactly one custom bottle manually.
         */
        event.setCancelled(true);

        consumeOneBottle(
                player,
                event.getHand()
        );

        profileService.addMiningExperience(
                player,
                amount
        );

        playDrinkAnimation(
                player,
                amount
        );
    }

    private void consumeOneBottle(
            Player player,
            EquipmentSlot hand
    ) {
        ItemStack heldItem;

        if (hand == EquipmentSlot.OFF_HAND) {
            heldItem = player
                    .getInventory()
                    .getItemInOffHand();
        } else {
            heldItem = player
                    .getInventory()
                    .getItemInMainHand();
        }

        if (!experienceItemService.isPlayerExperienceBottle(
                heldItem
        )) {
            return;
        }

        if (heldItem.getAmount() <= 1) {
            if (hand == EquipmentSlot.OFF_HAND) {
                player.getInventory().setItemInOffHand(
                        new ItemStack(Material.AIR)
                );
            } else {
                player.getInventory().setItemInMainHand(
                        new ItemStack(Material.AIR)
                );
            }

            return;
        }

        ItemStack remaining = heldItem.clone();

        remaining.setAmount(
                heldItem.getAmount() - 1
        );

        if (hand == EquipmentSlot.OFF_HAND) {
            player.getInventory().setItemInOffHand(
                    remaining
            );
        } else {
            player.getInventory().setItemInMainHand(
                    remaining
            );
        }
    }

    private void playDrinkAnimation(
            Player player,
            long amount
    ) {
        player.playSound(
                player.getLocation(),
                Sound.ENTITY_PLAYER_LEVELUP,
                1.0F,
                1.15F
        );

        player.spawnParticle(
                Particle.HAPPY_VILLAGER,
                player.getLocation()
                        .clone()
                        .add(
                                0.0D,
                                1.0D,
                                0.0D
                        ),
                28,
                0.55D,
                0.75D,
                0.55D,
                0.05D
        );

        player.spawnParticle(
                Particle.ENCHANT,
                player.getLocation()
                        .clone()
                        .add(
                                0.0D,
                                1.0D,
                                0.0D
                        ),
                35,
                0.6D,
                0.8D,
                0.6D,
                0.0D
        );

        String title = plugin.getConfig().getString(
                "experience-items.player-xp.animation.title",
                "&a&lXP ABSORBED"
        );

        String subtitle = plugin.getConfig().getString(
                "experience-items.player-xp.animation.subtitle",
                "&7You received &a{amount} Mining XP"
        );

        player.sendTitle(
                color(title),
                color(subtitle).replace(
                        "{amount}",
                        String.valueOf(amount)
                ),
                5,
                35,
                10
        );
    }

    private String color(String text) {
        return ChatColor.translateAlternateColorCodes(
                '&',
                text == null
                        ? ""
                        : text
        );
    }
}