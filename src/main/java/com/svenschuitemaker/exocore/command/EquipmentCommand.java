package com.svenschuitemaker.exocore.command;

import com.svenschuitemaker.exocore.equipment.EquipmentService;
import com.svenschuitemaker.exocore.equipment.EquipmentTier;
import com.svenschuitemaker.exocore.equipment.EquipmentType;
import com.svenschuitemaker.exocore.player.ProfileService;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

public final class EquipmentCommand implements CommandExecutor, TabCompleter {

    private final EquipmentService equipmentService;
    private final ProfileService profileService;

    public EquipmentCommand(
            EquipmentService equipmentService,
            ProfileService profileService
    ) {
        this.equipmentService = equipmentService;
        this.profileService = profileService;
    }

    @Override
    public boolean onCommand(
            CommandSender sender,
            Command command,
            String label,
            String[] args
    ) {
        if (!sender.hasPermission("exocore.equipment.admin")) {
            sender.sendMessage(ChatColor.RED + "You do not have permission.");
            return true;
        }

        if (args.length < 3
                || args.length > 4
                || !args[0].equalsIgnoreCase("give")) {
            sendUsage(sender);
            return true;
        }

        Player target = Bukkit.getPlayerExact(args[1]);
        if (target == null) {
            sender.sendMessage(ChatColor.RED + "Player not found.");
            return true;
        }

        EquipmentTier tier;
        EquipmentType type;

        if (args.length == 4) {
            tier = EquipmentTier.parse(args[2]);
            type = EquipmentType.parse(args[3]);
        } else {
            /*
             * Backwards compatibility with:
             * /equipment give <player> <type>
             *
             * This gives the highest tier the target has unlocked.
             */
            type = EquipmentType.parse(args[2]);
            tier = highestUnlockedTier(target);
        }

        if (tier == null) {
            sender.sendMessage(
                    ChatColor.RED
                            + "Unknown or not yet unlocked equipment tier."
            );
            sendUsage(sender);
            return true;
        }

        if (type == null) {
            sender.sendMessage(ChatColor.RED + "Unknown equipment type.");
            sendUsage(sender);
            return true;
        }

        int playerMiningLevel = profileService.get(target).miningLevel();
        int requiredMiningLevel = equipmentService.requiredMiningLevel(tier);

        if (playerMiningLevel < requiredMiningLevel) {
            sender.sendMessage(
                    ChatColor.RED
                            + target.getName()
                            + " needs Mining Level "
                            + requiredMiningLevel
                            + " for "
                            + tier.displayName()
                            + " equipment. Current level: "
                            + playerMiningLevel
                            + "."
            );
            return true;
        }

        ItemStack item = equipmentService.createEquipment(type, tier);

        target.getInventory()
                .addItem(item)
                .values()
                .forEach(leftover ->
                        target.getWorld().dropItemNaturally(
                                target.getLocation(),
                                leftover
                        )
                );

        String equipmentName = tier.displayName()
                + " Exo "
                + type.displayName();

        target.sendMessage(
                ChatColor.GREEN
                        + "You received a "
                        + ChatColor.AQUA
                        + equipmentName
                        + ChatColor.GREEN
                        + "."
        );

        sender.sendMessage(
                ChatColor.GREEN
                        + "Gave "
                        + target.getName()
                        + " a "
                        + equipmentName
                        + "."
        );

        return true;
    }

    private EquipmentTier highestUnlockedTier(Player player) {
        int miningLevel = profileService.get(player).miningLevel();
        EquipmentTier highest = null;

        for (EquipmentTier tier : EquipmentTier.values()) {
            if (miningLevel >= equipmentService.requiredMiningLevel(tier)) {
                highest = tier;
            }
        }

        return highest;
    }

    private void sendUsage(CommandSender sender) {
        sender.sendMessage(
                ChatColor.AQUA
                        + "/equipment give <player> "
                        + "<leather|chain|gold|diamond|netherite> "
                        + "<weapon|helmet|chestplate|leggings|boots>"
        );
    }

    @Override
    public List<String> onTabComplete(
            CommandSender sender,
            Command command,
            String alias,
            String[] args
    ) {
        if (args.length == 1) {
            return filter(List.of("give"), args[0]);
        }

        if (args.length == 2) {
            return filter(
                    Bukkit.getOnlinePlayers()
                            .stream()
                            .map(Player::getName)
                            .toList(),
                    args[1]
            );
        }

        if (args.length == 3) {
            List<String> tiers = new ArrayList<>();
            for (EquipmentTier tier : EquipmentTier.values()) {
                tiers.add(tier.key());
            }
            return filter(tiers, args[2]);
        }

        if (args.length == 4) {
            List<String> types = new ArrayList<>();
            for (EquipmentType type : EquipmentType.values()) {
                types.add(type.key());
            }
            return filter(types, args[3]);
        }

        return List.of();
    }

    private List<String> filter(
            List<String> values,
            String input
    ) {
        String lower = input == null ? "" : input.toLowerCase();
        return values.stream()
                .filter(value -> value.toLowerCase().startsWith(lower))
                .toList();
    }
}
