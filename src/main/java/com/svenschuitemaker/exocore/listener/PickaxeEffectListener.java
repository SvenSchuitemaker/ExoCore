package com.svenschuitemaker.exocore.listener;

import com.svenschuitemaker.exocore.enchant.PickaxeEnchantment;
import com.svenschuitemaker.exocore.pickaxe.PickaxeService;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockDamageEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

public final class PickaxeEffectListener implements Listener {

    private final JavaPlugin plugin;
    private final PickaxeService pickaxeService;

    public PickaxeEffectListener(
            JavaPlugin plugin,
            PickaxeService pickaxeService
    ) {
        this.plugin = plugin;
        this.pickaxeService = pickaxeService;
    }

    @EventHandler(
            priority = EventPriority.MONITOR,
            ignoreCancelled = true
    )
    public void onBlockDamage(BlockDamageEvent event) {
        Player player = event.getPlayer();
        ItemStack pickaxe = player.getInventory().getItemInMainHand();

        if (!pickaxeService.isExoPickaxe(pickaxe)) {
            return;
        }

        double points = 0.0D;
        for (PickaxeEnchantment enchantment : new PickaxeEnchantment[] {
                PickaxeEnchantment.EFFICIENCY, PickaxeEnchantment.HEAVY_EFFICIENCY,
                PickaxeEnchantment.ABSOLUTE_EFFICIENCY, PickaxeEnchantment.MOMENTOUS_EFFICIENCY }) {
            points += pickaxeService.activeEnchantmentLevel(pickaxe, enchantment)
                    * Math.max(0, plugin.getConfig().getDouble("pickaxe-enchantments." + enchantment.key() + ".haste-per-level", 1.0D));
        }
        if (points <= 0) return;
        int amplifier = Math.max(0, Math.min(7, (int) ((points - 1) / 3)));
        int duration = Math.max(
                10,
                plugin.getConfig().getInt(
                        "pickaxe-enchantments.efficiency.effect-duration-ticks",
                        40
                )
        );

        player.addPotionEffect(new PotionEffect(
                PotionEffectType.HASTE,
                duration,
                amplifier,
                true,
                false,
                false
        ));
    }
}
