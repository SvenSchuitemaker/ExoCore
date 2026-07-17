package com.svenschuitemaker.exocore.command;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class LevelCommand implements CommandExecutor, TabCompleter {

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

        if (args.length != 3) {
            sendUsage(sender);
            return true;
        }

        String action = args[0].toLowerCase(Locale.ROOT);
        if (!action.equals("give") && !action.equals("set")) {
            sendUsage(sender);
            return true;
        }

        Player target = Bukkit.getPlayerExact(args[1]);
        if (target == null) {
            sender.sendMessage(ChatColor.RED + "Player not found.");
            return true;
        }

        int amount;
        try {
            amount = Integer.parseInt(args[2]);
        } catch (NumberFormatException exception) {
            sender.sendMessage(ChatColor.RED + "Level must be a whole number.");
            return true;
        }

        if (amount < 0) {
            sender.sendMessage(ChatColor.RED + "Level may not be negative.");
            return true;
        }

        if (action.equals("give")) {
            if (amount == 0) {
                sender.sendMessage(ChatColor.RED + "Amount must be greater than zero.");
                return true;
            }

            target.giveExpLevels(amount);
            sender.sendMessage(
                    ChatColor.GREEN + "Gave " + target.getName() + " "
                            + amount + " vanilla XP levels."
            );
            target.sendMessage(
                    ChatColor.GREEN + "You received " + amount + " XP levels."
            );
            return true;
        }

        target.setLevel(amount);
        target.setExp(0.0F);
        target.setTotalExperience(totalExperienceForLevel(amount));

        sender.sendMessage(
                ChatColor.GREEN + "Set " + target.getName()
                        + " to vanilla XP level " + amount + "."
        );
        target.sendMessage(
                ChatColor.GREEN + "Your XP level was set to " + amount + "."
        );
        return true;
    }

    private int totalExperienceForLevel(int level) {
        if (level <= 16) {
            return level * level + 6 * level;
        }
        if (level <= 31) {
            return (int) (2.5D * level * level - 40.5D * level + 360.0D);
        }
        return (int) (4.5D * level * level - 162.5D * level + 2220.0D);
    }

    private void sendUsage(CommandSender sender) {
        sender.sendMessage(ChatColor.AQUA + "/level give <player> <amount>");
        sender.sendMessage(ChatColor.AQUA + "/level set <player> <level>");
    }

    @Override
    public List<String> onTabComplete(
            CommandSender sender,
            Command command,
            String alias,
            String[] args
    ) {
        if (args.length == 1) {
            return filter(List.of("give", "set"), args[0]);
        }
        if (args.length == 2) {
            return filter(
                    Bukkit.getOnlinePlayers().stream().map(Player::getName).toList(),
                    args[1]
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
