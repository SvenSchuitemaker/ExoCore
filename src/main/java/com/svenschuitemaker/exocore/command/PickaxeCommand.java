package com.svenschuitemaker.exocore.command;

import com.svenschuitemaker.exocore.pickaxe.PickaxeService;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.Map;

public final class PickaxeCommand implements CommandExecutor {

    private final PickaxeService pickaxeService;

    public PickaxeCommand(PickaxeService pickaxeService) {
        this.pickaxeService = pickaxeService;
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

        if (args.length == 0) {
            ItemStack held = player.getInventory().getItemInMainHand();

            if (!pickaxeService.isExoPickaxe(held)) {
                player.sendMessage(ChatColor.RED + "Hold an Exo Pickaxe to view its progress.");
                return true;
            }

            player.sendMessage(ChatColor.DARK_AQUA + "" + ChatColor.BOLD + "Exo Pickaxe");
            player.sendMessage(
                    ChatColor.GRAY + "Level: "
                            + ChatColor.AQUA + pickaxeService.level(held)
            );
            player.sendMessage(
                    ChatColor.GRAY + "XP: "
                            + ChatColor.AQUA + pickaxeService.experience(held)
                            + ChatColor.GRAY + "/"
                            + ChatColor.AQUA + pickaxeService.requiredExperience(pickaxeService.level(held))
            );
            player.sendMessage(
                    ChatColor.GRAY + "Blocks Mined: "
                            + ChatColor.WHITE + pickaxeService.blocksMined(held)
            );
            return true;
        }

        if (args.length == 1 && args[0].equalsIgnoreCase("give")) {
            if (!player.hasPermission("exocore.admin")) {
                player.sendMessage(ChatColor.RED + "You do not have permission.");
                return true;
            }

            ItemStack pickaxe = pickaxeService.createStarterPickaxe();
            Map<Integer, ItemStack> leftovers = player.getInventory().addItem(pickaxe);
            leftovers.values().forEach(item ->
                    player.getWorld().dropItemNaturally(player.getLocation(), item)
            );

            player.sendMessage(ChatColor.GREEN + "You received an Exo Pickaxe.");
            return true;
        }

        player.sendMessage(ChatColor.AQUA + "/pickaxe");
        if (player.hasPermission("exocore.admin")) {
            player.sendMessage(ChatColor.AQUA + "/pickaxe give");
        }
        return true;
    }
}
