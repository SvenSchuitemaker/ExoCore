package com.svenschuitemaker.exocore.command;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

public final class SpawnCommand implements CommandExecutor {
    private final JavaPlugin plugin;
    public SpawnCommand(JavaPlugin plugin) { this.plugin = plugin; }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) return true;
        String worldName = plugin.getConfig().getString("spawn.world");
        World world = worldName == null ? null : Bukkit.getWorld(worldName);
        if (world == null) {
            player.sendMessage(ChatColor.RED + "The ExoCore spawn has not been set yet.");
            return true;
        }
        Location location = new Location(world,
                plugin.getConfig().getDouble("spawn.x"), plugin.getConfig().getDouble("spawn.y"), plugin.getConfig().getDouble("spawn.z"),
                (float) plugin.getConfig().getDouble("spawn.yaw"), (float) plugin.getConfig().getDouble("spawn.pitch"));
        player.teleport(location);
        player.sendMessage(ChatColor.AQUA + "Teleported to spawn.");
        return true;
    }
}
