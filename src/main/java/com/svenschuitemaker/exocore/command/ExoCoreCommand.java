package com.svenschuitemaker.exocore.command;

import com.svenschuitemaker.exocore.ExoCorePlugin;
import com.svenschuitemaker.exocore.mine.MineService;
import com.svenschuitemaker.exocore.player.ProfileService;
import com.svenschuitemaker.exocore.scoreboard.ScoreboardService;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

public final class ExoCoreCommand implements CommandExecutor {

    private final ExoCorePlugin plugin;
    private final MineService mineService;
    private final ProfileService profileService;
    private final ScoreboardService scoreboardService;

    public ExoCoreCommand(
            ExoCorePlugin plugin,
            MineService mineService,
            ProfileService profileService,
            ScoreboardService scoreboardService
    ) {
        this.plugin = plugin;
        this.mineService = mineService;
        this.profileService = profileService;
        this.scoreboardService = scoreboardService;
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

        if (args.length == 1 && args[0].equalsIgnoreCase("reload")) {
            plugin.getConfigManager().reloadAll();
            mineService.reload();
            scoreboardService.reload();

            sender.sendMessage(
                    ChatColor.GREEN + "ExoCore configuration reloaded."
            );
            return true;
        }

        if (args.length >= 4
                && args[0].equalsIgnoreCase("give")
                && args[1].equalsIgnoreCase("special")) {

            Player target = plugin.getServer().getPlayer(args[2]);

            if (target == null) {
                sender.sendMessage(ChatColor.RED + "Player not found.");
                return true;
            }

            ItemStack item = mineService.customItems()
                    .createSpecialMaterial(args[3], 1);

            if (item == null) {
                sender.sendMessage(
                        ChatColor.RED
                                + "Unknown special material. Use lead, zinc or plasma."
                );
                return true;
            }

            target.getInventory().addItem(item);
            sender.sendMessage(
                    ChatColor.GREEN + "Special material given for testing."
            );
            return true;
        }

        if (args.length >= 3 && args[0].equalsIgnoreCase("credits")) {
            Player target = plugin.getServer().getPlayer(args[1]);

            if (target == null) {
                sender.sendMessage(ChatColor.RED + "Player not found.");
                return true;
            }

            try {
                long amount = Long.parseLong(args[2]);
                profileService.addCredits(target, amount);

                sender.sendMessage(
                        ChatColor.GREEN
                                + "Updated the Credits balance of "
                                + target.getName()
                                + "."
                );
            } catch (NumberFormatException exception) {
                sender.sendMessage(
                        ChatColor.RED + "Amount must be a whole number."
                );
            }

            return true;
        }

        sender.sendMessage(ChatColor.AQUA + "/exocore reload");
        sender.sendMessage(
                ChatColor.AQUA
                        + "/exocore give special <player> <lead|zinc|plasma>"
        );
        sender.sendMessage(
                ChatColor.AQUA
                        + "/exocore credits <player> <amount>"
        );
        return true;
    }
}
