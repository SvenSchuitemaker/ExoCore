package com.svenschuitemaker.exocore.command;

import com.svenschuitemaker.exocore.enchant.gui.EnchantmentGuiService;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public final class EnchantmentsCommand implements CommandExecutor {

    private final EnchantmentGuiService guiService;

    public EnchantmentsCommand(
            EnchantmentGuiService guiService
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
            sender.sendMessage(
                    ChatColor.RED
                            + "Only players can open the enchantment menu."
            );
            return true;
        }

        guiService.openCategories(player);
        return true;
    }
}
