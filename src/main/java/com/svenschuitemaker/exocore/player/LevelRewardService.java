package com.svenschuitemaker.exocore.player;

import com.svenschuitemaker.exocore.ExoCorePlugin;
import org.bukkit.ChatColor;
import org.bukkit.Sound;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.logging.Level;

public final class LevelRewardService {

    private static final int DEFAULT_MAX_LEVEL = 100;

    private final ExoCorePlugin plugin;
    private final File file;
    private YamlConfiguration configuration;

    public LevelRewardService(ExoCorePlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "level-rewards.yml");
        load();
    }

    public void load() {
        if (!plugin.getDataFolder().exists() && !plugin.getDataFolder().mkdirs()) {
            plugin.getLogger().warning("Could not create the ExoCore plugin folder.");
        }

        if (!file.exists()) {
            plugin.saveResource("level-rewards.yml", false);
        }

        configuration = YamlConfiguration.loadConfiguration(file);
        configuration.addDefault("settings.maximum-configurable-level", DEFAULT_MAX_LEVEL);
        configuration.options().copyDefaults(true);
        save();
    }

    public int maximumConfigurableLevel() {
        return Math.max(5, configuration.getInt(
                "settings.maximum-configurable-level",
                DEFAULT_MAX_LEVEL
        ));
    }

    public List<Integer> configurableLevels() {
        List<Integer> levels = new ArrayList<>(List.of(2, 3, 4, 5));
        int maximum = maximumConfigurableLevel();

        for (int level = 10; level <= maximum; level += 5) {
            levels.add(level);
        }

        return Collections.unmodifiableList(levels);
    }

    public boolean isConfigurableLevel(int level) {
        return level >= 2 && (level <= 5 || level % 5 == 0)
                && level <= maximumConfigurableLevel();
    }

    public List<ItemStack> getRewards(int level) {
        if (!isConfigurableLevel(level)) {
            return List.of();
        }

        List<?> stored = configuration.getList("rewards." + level + ".items", List.of());
        List<ItemStack> rewards = new ArrayList<>();

        for (Object value : stored) {
            if (value instanceof ItemStack itemStack && !itemStack.getType().isAir()) {
                rewards.add(itemStack.clone());
            }
        }

        return rewards;
    }

    public void setRewards(int level, List<ItemStack> rewards) {
        if (!isConfigurableLevel(level)) {
            throw new IllegalArgumentException("Level " + level + " is not configurable.");
        }

        List<ItemStack> cleanRewards = new ArrayList<>();
        for (ItemStack reward : rewards) {
            if (reward != null && !reward.getType().isAir()) {
                cleanRewards.add(reward.clone());
            }
        }

        String path = "rewards." + level;
        if (cleanRewards.isEmpty()) {
            configuration.set(path, null);
        } else {
            configuration.set(path + ".items", cleanRewards);
        }

        save();
    }

    public int rewardCount(int level) {
        return getRewards(level).size();
    }

    public void grantReachedLevels(Player player, int previousLevel, int newLevel) {
        if (newLevel <= previousLevel) {
            return;
        }

        for (int level = previousLevel + 1; level <= newLevel; level++) {
            if (!isConfigurableLevel(level)) {
                continue;
            }

            List<ItemStack> rewards = getRewards(level);
            if (rewards.isEmpty()) {
                continue;
            }

            for (ItemStack reward : rewards) {
                player.getInventory().addItem(reward.clone()).values().forEach(leftover ->
                        player.getWorld().dropItemNaturally(player.getLocation(), leftover)
                );
            }

            player.sendMessage(
                    ChatColor.GOLD + "Level " + ChatColor.YELLOW + level
                            + ChatColor.GOLD + " reward received!"
            );
            player.playSound(
                    player.getLocation(),
                    Sound.UI_TOAST_CHALLENGE_COMPLETE,
                    0.9F,
                    1.1F
            );
        }
    }

    public void save() {
        try {
            configuration.save(file);
        } catch (IOException exception) {
            plugin.getLogger().log(
                    Level.SEVERE,
                    "Could not save level-rewards.yml.",
                    exception
            );
        }
    }
}
