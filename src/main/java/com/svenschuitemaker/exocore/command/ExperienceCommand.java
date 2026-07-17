package com.svenschuitemaker.exocore.command;

import com.svenschuitemaker.exocore.pickaxe.ExperienceItemService;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class ExperienceCommand implements CommandExecutor, TabCompleter {

    private final ExperienceItemService experienceItemService;

    public ExperienceCommand(ExperienceItemService experienceItemService) {
        this.experienceItemService = experienceItemService;
    }

    @Override
    public boolean onCommand(
            CommandSender sender,
            Command command,
            String label,
            String[] args
    ) {
        if (!sender.hasPermission("exocore.admin")) {
            sender.sendMessage(ChatColor.RED + "You do not have permission.");
            return true;
        }

        if (args.length != 4 || !args[0].equalsIgnoreCase("give")) {
            sendUsage(sender);
            return true;
        }

        Player target = Bukkit.getPlayerExact(args[2]);
        if (target == null) {
            sender.sendMessage(ChatColor.RED + "Player not found.");
            return true;
        }

        long amount;
        try {
            amount = Long.parseLong(args[3]);
        } catch (NumberFormatException exception) {
            sender.sendMessage(ChatColor.RED + "Amount must be a whole number.");
            return true;
        }

        if (amount <= 0L) {
            sender.sendMessage(ChatColor.RED + "Amount must be greater than zero.");
            return true;
        }

        String type = args[1].toLowerCase(Locale.ROOT);
        ItemStack item;
        String displayType;

        if (type.equals("mining") || type.equals("pickaxe")) {
            item = experienceItemService.createPickaxeExperienceItem(amount);
            displayType = "Pickaxe XP item";
        } else if (type.equals("player")) {
            item = experienceItemService.createPlayerExperienceBottle(amount);
            displayType = "Mining XP Bottle";
        } else {
            sender.sendMessage(ChatColor.RED + "Type must be mining/pickaxe or player.");
            return true;
        }

        giveOrDrop(target, item);
        sender.sendMessage(
                ChatColor.GREEN + "Gave " + target.getName() + " a "
                        + displayType + " containing " + amount + " XP."
        );
        target.sendMessage(
                ChatColor.GREEN + "You received a " + displayType
                        + " containing " + amount + " XP."
        );
        return true;
    }

    private void giveOrDrop(Player player, ItemStack item) {
        Map<Integer, ItemStack> leftovers = player.getInventory().addItem(item);
        for (ItemStack leftover : leftovers.values()) {
            Item dropped = player.getWorld().dropItem(player.getLocation(), leftover);
            dropped.setOwner(player.getUniqueId());
            dropped.setPickupDelay(0);
        }
    }

    private void sendUsage(CommandSender sender) {
        sender.sendMessage(ChatColor.AQUA + "/xp give <mining|player> <player> <amount>");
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
        if (args.length == 2 && args[0].equalsIgnoreCase("give")) {
            return filter(List.of("mining", "player"), args[1]);
        }
        if (args.length == 3 && args[0].equalsIgnoreCase("give")) {
            return filter(
                    Bukkit.getOnlinePlayers().stream().map(Player::getName).toList(),
                    args[2]
            );
        }
        return List.of();
    }

    private List<String> filter(List<String> values, String input) {
        String lower = input.toLowerCase(Locale.ROOT);
        List<String> result = new ArrayList<>();
        for (String value : values) {
            if (value.toLowerCase(Locale.ROOT).startsWith(lower)) {
                result.add(value);
            }
        }
        return result;
    }
}
