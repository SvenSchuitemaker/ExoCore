package com.svenschuitemaker.exocore.command;

import com.svenschuitemaker.exocore.enchant.EnchantmentDustService;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class EnchantmentDustCommand implements CommandExecutor, TabCompleter {

    private final EnchantmentDustService dustService;

    public EnchantmentDustCommand(EnchantmentDustService dustService) {
        this.dustService = dustService;
    }

    @Override
    public boolean onCommand(
            CommandSender sender,
            Command command,
            String label,
            String[] args
    ) {
        if (args.length < 3 || !args[0].equalsIgnoreCase("give")) {
            sendUsage(sender, label);
            return true;
        }

        Player target = Bukkit.getPlayerExact(args[1]);
        if (target == null) {
            sender.sendMessage(color("&cThat player is not online."));
            return true;
        }

        int percentage;
        try {
            percentage = Integer.parseInt(args[2]);
        } catch (NumberFormatException exception) {
            sender.sendMessage(color("&cThe percentage must be a whole number."));
            return true;
        }

        if (percentage < dustService.minimumPercentage()
                || percentage > dustService.maximumPercentage()) {
            sender.sendMessage(color(
                    "&cThe percentage must be between &f"
                            + dustService.minimumPercentage()
                            + "&c and &f"
                            + dustService.maximumPercentage()
                            + "&c."
            ));
            return true;
        }

        int amount = 1;
        if (args.length >= 4) {
            try {
                amount = Integer.parseInt(args[3]);
            } catch (NumberFormatException exception) {
                sender.sendMessage(color("&cThe amount must be a whole number."));
                return true;
            }
        }

        if (amount < 1 || amount > 2304) {
            sender.sendMessage(color("&cThe amount must be between 1 and 2304."));
            return true;
        }

        int remaining = amount;
        while (remaining > 0) {
            int stackAmount = Math.min(64, remaining);
            ItemStack dust = dustService.createDust(percentage);
            dust.setAmount(stackAmount);

            Map<Integer, ItemStack> leftovers = target.getInventory().addItem(dust);
            for (ItemStack leftover : leftovers.values()) {
                target.getWorld().dropItemNaturally(target.getLocation(), leftover);
            }

            remaining -= stackAmount;
        }

        sender.sendMessage(color(
                "&aGave &f"
                        + amount
                        + "x &dEnchantment Dust &7[&a+"
                        + percentage
                        + "%&7] &ato &f"
                        + target.getName()
                        + "&a."
        ));

        if (!sender.equals(target)) {
            target.sendMessage(color(
                    "&aYou received &f"
                            + amount
                            + "x &dEnchantment Dust &7[&a+"
                            + percentage
                            + "%&7]&a."
            ));
        }

        return true;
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
            List<String> names = new ArrayList<>();
            for (Player player : Bukkit.getOnlinePlayers()) {
                names.add(player.getName());
            }
            return filter(names, args[1]);
        }

        if (args.length == 3 && args[0].equalsIgnoreCase("give")) {
            List<String> percentages = new ArrayList<>();
            for (int percentage = dustService.minimumPercentage();
                 percentage <= dustService.maximumPercentage();
                 percentage++) {
                percentages.add(String.valueOf(percentage));
            }
            return filter(percentages, args[2]);
        }

        if (args.length == 4 && args[0].equalsIgnoreCase("give")) {
            return filter(List.of("1", "5", "10", "32", "64"), args[3]);
        }

        return Collections.emptyList();
    }

    private void sendUsage(CommandSender sender, String label) {
        sender.sendMessage(color(
                "&cUsage: /"
                        + label
                        + " give <player> <"
                        + dustService.minimumPercentage()
                        + "-"
                        + dustService.maximumPercentage()
                        + "> [amount]"
        ));
    }

    private List<String> filter(List<String> values, String input) {
        String lowerInput = input.toLowerCase(Locale.ROOT);
        return values.stream()
                .filter(value -> value.toLowerCase(Locale.ROOT).startsWith(lowerInput))
                .toList();
    }

    private String color(String text) {
        return ChatColor.translateAlternateColorCodes(
                '&',
                text == null ? "" : text
        );
    }
}
