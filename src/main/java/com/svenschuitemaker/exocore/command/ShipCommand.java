package com.svenschuitemaker.exocore.command;

import com.svenschuitemaker.exocore.ship.ShipService;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public final class ShipCommand implements CommandExecutor {
    private final ShipService shipService;
    public ShipCommand(ShipService shipService) { this.shipService = shipService; }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Only players can use this command.");
            return true;
        }
        try {
            player.teleport(shipService.getOrCreateShip(player));
            player.sendMessage(ChatColor.AQUA + "Teleported to your ship.");
        } catch (IllegalStateException exception) {
            player.sendMessage(ChatColor.RED + "Your ship could not be loaded. Contact an administrator.");
        }
        return true;
    }
}
