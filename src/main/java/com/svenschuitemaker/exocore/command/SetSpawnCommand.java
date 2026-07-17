package com.svenschuitemaker.exocore.command;

import com.svenschuitemaker.exocore.ExoCorePlugin;
import com.svenschuitemaker.exocore.config.ConfigManager;

import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public final class SetSpawnCommand implements CommandExecutor {
    private final ExoCorePlugin plugin;
    public SetSpawnCommand(ExoCorePlugin plugin) { this.plugin = plugin; }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) return true;
        Location location = player.getLocation();
        plugin.getConfigManager().setAndSave(
                ConfigManager.MAIN,
                "spawn.world",
                location.getWorld().getName()
        );
        plugin.getConfigManager().setAndSave(ConfigManager.MAIN, "spawn.x", location.getX());
        plugin.getConfigManager().setAndSave(ConfigManager.MAIN, "spawn.y", location.getY());
        plugin.getConfigManager().setAndSave(ConfigManager.MAIN, "spawn.z", location.getZ());
        plugin.getConfigManager().setAndSave(ConfigManager.MAIN, "spawn.yaw", location.getYaw());
        plugin.getConfigManager().setAndSave(ConfigManager.MAIN, "spawn.pitch", location.getPitch());
        player.sendMessage(ChatColor.GREEN + "ExoCore spawn set.");
        return true;
    }
}
