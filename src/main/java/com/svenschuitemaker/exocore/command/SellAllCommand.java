package com.svenschuitemaker.exocore.command;

import com.svenschuitemaker.exocore.player.ProfileService;
import com.svenschuitemaker.exocore.util.CustomItemService;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

public final class SellAllCommand implements CommandExecutor {
    private final JavaPlugin plugin;
    private final ProfileService profileService;
    private final CustomItemService customItems;

    public SellAllCommand(JavaPlugin plugin, ProfileService profileService) {
        this.plugin = plugin;
        this.profileService = profileService;
        this.customItems = new CustomItemService(plugin);
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) return true;
        long total = 0;
        for (int slot = 0; slot < player.getInventory().getSize(); slot++) {
            ItemStack item = player.getInventory().getItem(slot);
            String id = customItems.getItemId(item);
            if (id == null || item == null) continue;
            long price = plugin.getConfig().getLong("selling.prices." + id, 0);
            if (price <= 0) continue;
            total += price * item.getAmount();
            player.getInventory().setItem(slot, null);
        }
        if (total <= 0) {
            player.sendMessage(ChatColor.RED + "You have no sellable mining materials.");
            return true;
        }
        profileService.addCredits(player, total);
        player.sendMessage(ChatColor.GREEN + "Sold all mining materials for " + ChatColor.GOLD + total + " Credits" + ChatColor.GREEN + ".");
        return true;
    }
}
