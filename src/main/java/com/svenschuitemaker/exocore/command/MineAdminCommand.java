package com.svenschuitemaker.exocore.command;

import com.svenschuitemaker.exocore.mine.MineRegion;
import com.svenschuitemaker.exocore.mine.MineService;
import com.svenschuitemaker.exocore.mine.MineType;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.Arrays;
import java.util.List;

public final class MineAdminCommand implements CommandExecutor, TabCompleter {

    private final MineService mineService;

    public MineAdminCommand(MineService mineService) {
        this.mineService = mineService;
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
        if (!player.hasPermission("exocore.admin")) {
            player.sendMessage(ChatColor.RED + "You do not have permission.");
            return true;
        }
        if (args.length == 0) {
            sendUsage(player);
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "pos1" -> {
                mineService.setPos1(player);
                player.sendMessage(ChatColor.GREEN + "Mine position 1 set to your current block.");
            }
            case "pos2" -> {
                mineService.setPos2(player);
                player.sendMessage(ChatColor.GREEN + "Mine position 2 set to your current block.");
            }
            case "create" -> {
                MineType type = type(args);
                if (type == null) {
                    return unknown(player);
                }
                if (mineService.createMine(player, type)) {
                    player.sendMessage(ChatColor.GREEN + type.displayName()
                            + " Mine area saved. Existing ores inside the area are now resource nodes.");
                } else {
                    player.sendMessage(ChatColor.RED + "Set pos1 and pos2 in the same world first.");
                }
            }
            case "info" -> {
                MineType type = type(args);
                if (type == null) {
                    return unknown(player);
                }
                MineRegion mine = mineService.getMine(type);
                if (mine == null) {
                    player.sendMessage(ChatColor.RED + "That mine is not configured.");
                    return true;
                }
                player.sendMessage(ChatColor.AQUA + type.displayName() + " Mine");
                player.sendMessage(ChatColor.GRAY + "World: " + ChatColor.WHITE + mine.worldName());
                player.sendMessage(ChatColor.GRAY + "Minimum: " + ChatColor.WHITE
                        + mine.minX() + ", " + mine.minY() + ", " + mine.minZ());
                player.sendMessage(ChatColor.GRAY + "Maximum: " + ChatColor.WHITE
                        + mine.maxX() + ", " + mine.maxY() + ", " + mine.maxZ());
                player.sendMessage(ChatColor.GRAY + "Required mining level: " + ChatColor.WHITE
                        + mineService.requiredLevel(type));
            }
            case "delete" -> {
                MineType type = type(args);
                if (type == null) {
                    return unknown(player);
                }
                player.sendMessage(mineService.delete(type)
                        ? ChatColor.GREEN + type.displayName() + " Mine deleted."
                        : ChatColor.RED + "That mine is not configured.");
            }
            case "list" -> player.sendMessage(
                    ChatColor.AQUA + "Configured mines: " + mineService.configuredMines()
            );
            default -> sendUsage(player);
        }
        return true;
    }

    private boolean unknown(Player player) {
        player.sendMessage(ChatColor.RED
                + "Add a valid mine type: coal, iron, lapis, redstone, gold or diamond.");
        return true;
    }

    private MineType type(String[] args) {
        return args.length >= 2 ? MineType.parse(args[1]) : null;
    }

    private void sendUsage(Player player) {
        player.sendMessage(ChatColor.AQUA + "/mineadmin pos1");
        player.sendMessage(ChatColor.AQUA + "/mineadmin pos2");
        player.sendMessage(ChatColor.AQUA + "/mineadmin create <type>");
        player.sendMessage(ChatColor.AQUA + "/mineadmin info <type>");
        player.sendMessage(ChatColor.AQUA + "/mineadmin delete <type>");
        player.sendMessage(ChatColor.AQUA + "/mineadmin list");
    }

    @Override
    public List<String> onTabComplete(
            CommandSender sender,
            Command command,
            String alias,
            String[] args
    ) {
        if (args.length == 1) {
            return List.of("pos1", "pos2", "create", "info", "delete", "list").stream()
                    .filter(value -> value.startsWith(args[0].toLowerCase()))
                    .toList();
        }
        if (args.length == 2 && List.of("create", "info", "delete").contains(args[0].toLowerCase())) {
            return Arrays.stream(MineType.values())
                    .map(MineType::key)
                    .filter(value -> value.startsWith(args[1].toLowerCase()))
                    .toList();
        }
        return List.of();
    }
}
