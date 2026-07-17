package com.svenschuitemaker.exocore.command;

import com.svenschuitemaker.exocore.enchant.gui.EnchantmentAdminGuiService;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public final class EnchantmentAdminCommand implements CommandExecutor {

    private final EnchantmentAdminGuiService guiService;

    public EnchantmentAdminCommand(
            EnchantmentAdminGuiService guiService
    ) {
        this.guiService = guiService;
    }

    @Override
    public boolean onCommand(
            CommandSender sender,
            Command command,
            String label,
            String[] args
    ) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Only players can open the ExoCore admin menu.");
            return true;
        }

        if (!player.hasPermission("exocore.admin.gui")) {
            player.sendMessage(ChatColor.RED + "You do not have permission.");
            return true;
        }

        guiService.open(player);
        return true;
    }
}
