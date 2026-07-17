package com.svenschuitemaker.exocore.command;

import com.svenschuitemaker.exocore.enchant.EnchantmentPitService;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class EnchantmentPitCommand implements CommandExecutor, TabCompleter {

    private final EnchantmentPitService pitService;

    public EnchantmentPitCommand(EnchantmentPitService pitService) {
        this.pitService = pitService;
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

        if (!player.hasPermission("exocore.enchantingpit.admin")) {
            player.sendMessage(ChatColor.RED + "You do not have permission.");
            return true;
        }

        if (args.length >= 1 && args[0].equalsIgnoreCase("setforge")) {
            String forgeName = args.length >= 2
                    ? args[1]
                    : "default";

            Location location = player.getLocation().clone();
            if (!pitService.setForgeLocation(forgeName, location)) {
                player.sendMessage(
                        ChatColor.RED
                                + "Invalid forge name. Use letters, numbers, - or _."
                );
                return true;
            }

            player.sendMessage(
                    ChatColor.GREEN
                            + "Enchantment Forge '"
                            + forgeName.toLowerCase(Locale.ROOT)
                            + "' set at "
                            + location.getBlockX() + ", "
                            + location.getBlockY() + ", "
                            + location.getBlockZ() + "."
            );
            return true;
        }

        if (args.length == 2 && args[0].equalsIgnoreCase("deleteforge")) {
            if (!pitService.deleteForge(args[1])) {
                player.sendMessage(
                        ChatColor.RED
                                + "No Enchantment Forge named '"
                                + args[1]
                                + "' exists."
                );
                return true;
            }

            player.sendMessage(
                    ChatColor.GREEN
                            + "Enchantment Forge '"
                            + args[1].toLowerCase(Locale.ROOT)
                            + "' deleted."
            );
            return true;
        }

        if (args.length == 1 && args[0].equalsIgnoreCase("list")) {
            Map<String, Location> locations = pitService.getForgeLocations();

            if (locations.isEmpty()) {
                player.sendMessage(ChatColor.RED + "No Enchantment Forges are configured.");
                return true;
            }

            player.sendMessage(
                    ChatColor.LIGHT_PURPLE
                            + "Enchantment Forges "
                            + ChatColor.GRAY
                            + "(" + locations.size() + ")"
            );

            for (Map.Entry<String, Location> entry : locations.entrySet()) {
                Location location = entry.getValue();
                player.sendMessage(
                        ChatColor.DARK_PURPLE + "- "
                                + ChatColor.LIGHT_PURPLE + entry.getKey()
                                + ChatColor.GRAY + ": "
                                + ChatColor.WHITE + location.getWorld().getName()
                                + " "
                                + location.getBlockX() + ", "
                                + location.getBlockY() + ", "
                                + location.getBlockZ()
                );
            }
            return true;
        }

        if (args.length >= 1 && args[0].equalsIgnoreCase("status")) {
            if (args.length == 1) {
                player.sendMessage(
                        ChatColor.LIGHT_PURPLE
                                + "Configured Enchantment Forges: "
                                + ChatColor.WHITE
                                + pitService.getForgeIds().size()
                );
                player.sendMessage(
                        ChatColor.GRAY
                                + "Use /enchantingpit status <name> for a location."
                );
                return true;
            }

            Location location = pitService.getForgeLocation(args[1]);
            if (location == null) {
                player.sendMessage(
                        ChatColor.RED
                                + "No Enchantment Forge named '"
                                + args[1]
                                + "' exists."
                );
                return true;
            }

            player.sendMessage(
                    ChatColor.LIGHT_PURPLE
                            + "Enchantment Forge: "
                            + ChatColor.WHITE
                            + args[1].toLowerCase(Locale.ROOT)
            );
            player.sendMessage(
                    ChatColor.GRAY
                            + "World: "
                            + ChatColor.WHITE
                            + location.getWorld().getName()
            );
            player.sendMessage(
                    ChatColor.GRAY
                            + "Location: "
                            + ChatColor.WHITE
                            + location.getX() + ", "
                            + location.getY() + ", "
                            + location.getZ()
            );
            return true;
        }

        sendUsage(player, label);
        return true;
    }

    private void sendUsage(Player player, String label) {
        player.sendMessage(ChatColor.LIGHT_PURPLE + "/" + label + " setforge <name>");
        player.sendMessage(ChatColor.LIGHT_PURPLE + "/" + label + " deleteforge <name>");
        player.sendMessage(ChatColor.LIGHT_PURPLE + "/" + label + " list");
        player.sendMessage(ChatColor.LIGHT_PURPLE + "/" + label + " status [name]");
    }

    @Override
    public List<String> onTabComplete(
            CommandSender sender,
            Command command,
            String alias,
            String[] args
    ) {
        if (args.length == 1) {
            String input = args[0].toLowerCase(Locale.ROOT);
            return List.of("setforge", "deleteforge", "list", "status")
                    .stream()
                    .filter(value -> value.startsWith(input))
                    .toList();
        }

        if (args.length == 2
                && (args[0].equalsIgnoreCase("deleteforge")
                || args[0].equalsIgnoreCase("status"))) {
            String input = args[1].toLowerCase(Locale.ROOT);
            List<String> values = new ArrayList<>(pitService.getForgeIds());
            return values.stream()
                    .filter(value -> value.startsWith(input))
                    .sorted()
                    .toList();
        }

        return List.of();
    }
}
