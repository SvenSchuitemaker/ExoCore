package com.svenschuitemaker.exocore.command;

import com.svenschuitemaker.exocore.equipment.EquipmentService;
import com.svenschuitemaker.exocore.equipment.EquipmentType;
import com.svenschuitemaker.exocore.pickaxe.ExperienceItemService;
import com.svenschuitemaker.exocore.pickaxe.PickaxeService;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.Map;

public final class ExtractCommand implements CommandExecutor {

    private final PickaxeService pickaxeService;
    private final EquipmentService equipmentService;
    private final ExperienceItemService experienceItemService;

    public ExtractCommand(
            PickaxeService pickaxeService,
            EquipmentService equipmentService,
            ExperienceItemService experienceItemService
    ) {
        this.pickaxeService = pickaxeService;
        this.equipmentService = equipmentService;
        this.experienceItemService = experienceItemService;
    }

    @Override
    public boolean onCommand(
            CommandSender sender,
            Command command,
            String label,
            String[] args
    ) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Only players can use this command.");
            return true;
        }

        if (args.length != 1) {
            player.sendMessage(ChatColor.AQUA + "/extract <amount|all>");
            return true;
        }

        ItemStack heldItem = player.getInventory().getItemInMainHand();
        boolean pickaxe = pickaxeService.isExoPickaxe(heldItem);
        boolean equipment = equipmentService.isExoEquipment(heldItem);
        boolean energyOrb = experienceItemService.isPickaxeExperienceItem(heldItem);

        if (!pickaxe && !equipment && !energyOrb) {
            player.sendMessage(
                    ChatColor.RED
                            + "Hold an Exo Pickaxe, Exo Weapon, Exo Armor item "
                            + "or Equipment Energy orb in your main hand."
            );
            return true;
        }

        long currentExperience;
        if (pickaxe) {
            currentExperience = pickaxeService.experience(heldItem);
        } else if (equipment) {
            currentExperience = equipmentService.experience(heldItem);
        } else {
            currentExperience = experienceItemService.experienceAmount(heldItem);
        }

        String itemName = itemName(heldItem, pickaxe, equipment, energyOrb);

        if (currentExperience <= 0L) {
            player.sendMessage(
                    ChatColor.RED
                            + "This "
                            + itemName
                            + " does not contain any Equipment Energy."
            );
            return true;
        }

        long amount;

        if (args[0].equalsIgnoreCase("all")) {
            amount = currentExperience;
        } else {
            try {
                amount = Long.parseLong(args[0]);
            } catch (NumberFormatException exception) {
                player.sendMessage(
                        ChatColor.RED
                                + "Amount must be a whole number or 'all'."
                );
                return true;
            }

            if (amount <= 0L) {
                player.sendMessage(
                        ChatColor.RED + "Amount must be greater than zero."
                );
                return true;
            }

            if (currentExperience < amount) {
                player.sendMessage(
                        ChatColor.RED
                                + "This "
                                + itemName
                                + " only contains "
                                + ChatColor.WHITE
                                + currentExperience
                                + ChatColor.RED
                                + " Equipment Energy."
                );
                return true;
            }
        }

        if (energyOrb) {
            extractFromEnergyOrb(
                    player,
                    heldItem,
                    currentExperience,
                    amount
            );
            return true;
        }

        boolean removed = pickaxe
                ? pickaxeService.removeExperience(heldItem, amount)
                : equipmentService.removeExperience(heldItem, amount);

        if (!removed) {
            player.sendMessage(
                    ChatColor.RED
                            + "The Equipment Energy could not be extracted."
            );
            return true;
        }

        giveOrDrop(
                player,
                experienceItemService.createPickaxeExperienceItem(amount)
        );

        player.sendMessage(
                ChatColor.GREEN
                        + "Extracted "
                        + ChatColor.AQUA
                        + amount
                        + ChatColor.GREEN
                        + " Equipment Energy from your "
                        + ChatColor.WHITE
                        + itemName
                        + ChatColor.GREEN
                        + "."
        );

        return true;
    }

    /**
     * Splits one Equipment Energy orb from the held stack. The requested
     * amount is returned as a fresh orb and any remainder is returned as a
     * second orb. This also makes /extract all valid while holding an orb.
     */
    private void extractFromEnergyOrb(
            Player player,
            ItemStack heldOrb,
            long currentExperience,
            long amount
    ) {
        int stackAmount = Math.max(1, heldOrb.getAmount());
        long remainder = currentExperience - amount;

        if (stackAmount <= 1) {
            player.getInventory().setItemInMainHand(
                    new ItemStack(Material.AIR)
            );
        } else {
            ItemStack remainingStack = heldOrb.clone();
            remainingStack.setAmount(stackAmount - 1);
            player.getInventory().setItemInMainHand(remainingStack);
        }

        if (remainder > 0L) {
            giveOrDrop(
                    player,
                    experienceItemService.createPickaxeExperienceItem(
                            remainder
                    )
            );
        }

        giveOrDrop(
                player,
                experienceItemService.createPickaxeExperienceItem(amount)
        );

        player.sendMessage(
                ChatColor.GREEN
                        + "Extracted "
                        + ChatColor.AQUA
                        + amount
                        + ChatColor.GREEN
                        + " Equipment Energy from the orb."
        );
    }

    private String itemName(
            ItemStack item,
            boolean pickaxe,
            boolean equipment,
            boolean energyOrb
    ) {
        if (pickaxe) {
            return "Exo Pickaxe";
        }

        if (equipment) {
            EquipmentType type = equipmentService.type(item);
            return type == null
                    ? "Exo Equipment"
                    : equipmentService.displayName(item);
        }

        if (energyOrb) {
            return "Equipment Energy orb";
        }

        return "item";
    }

    private void giveOrDrop(Player player, ItemStack item) {
        Map<Integer, ItemStack> leftovers =
                player.getInventory().addItem(item);

        for (ItemStack leftover : leftovers.values()) {
            Item dropped = player.getWorld().dropItem(
                    player.getLocation(),
                    leftover
            );

            dropped.setOwner(player.getUniqueId());
            dropped.setPickupDelay(0);
        }
    }
}
