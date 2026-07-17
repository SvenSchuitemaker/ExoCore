package com.svenschuitemaker.exocore.command;

import com.svenschuitemaker.exocore.player.PlayerProfile;
import com.svenschuitemaker.exocore.player.ProfileService;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public final class ProfileCommand implements CommandExecutor {
    private final ProfileService profileService;
    public ProfileCommand(ProfileService profileService) { this.profileService = profileService; }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) return true;
        PlayerProfile profile = profileService.get(player);
        player.sendMessage(ChatColor.DARK_AQUA + "ExoCore Profile");
        player.sendMessage(ChatColor.GRAY + "Mining Level: " + ChatColor.AQUA + profile.miningLevel());
        player.sendMessage(ChatColor.GRAY + "Mining XP: " + ChatColor.AQUA + profile.miningExperience());
        player.sendMessage(ChatColor.GRAY + "XP until next level: " + ChatColor.AQUA + profile.experienceRequiredForNextLevel());
        player.sendMessage(ChatColor.GRAY + "Credits: " + ChatColor.GOLD + profile.credits());
        return true;
    }
}
