package com.svenschuitemaker.exocore.config;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.logging.Level;

/**
 * Loads ExoCore's split YAML files and exposes them through Bukkit's normal
 * plugin.getConfig() object. Existing services can therefore keep using their
 * current paths while the physical configuration remains organised.
 */
public final class ConfigManager {

    public static final String MAIN = "config.yml";
    public static final String PICKAXE = "pickaxe.yml";
    public static final String PICKAXE_TREE = "pickaxe-tree.yml";
    public static final String ENCHANTING = "enchanting.yml";
    public static final String EQUIPMENT = "equipment.yml";
    public static final String MINING_EVENTS = "mining-events.yml";
    public static final String GLOBAL_MODIFIERS = "global-modifiers.yml";

    private final JavaPlugin plugin;
    private final Map<String, YamlConfiguration> files = new LinkedHashMap<>();

    public ConfigManager(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    public void loadAll() {
        ensureResource(PICKAXE);
        ensureResource(PICKAXE_TREE);
        ensureResource(ENCHANTING);
        ensureResource(EQUIPMENT);
        ensureResource(MINING_EVENTS);
        ensureResource(GLOBAL_MODIFIERS);
        reloadAll();
    }

    public void reloadAll() {
        plugin.reloadConfig();
        files.clear();

        files.put(MAIN, YamlConfiguration.loadConfiguration(file(MAIN)));
        files.put(PICKAXE, YamlConfiguration.loadConfiguration(file(PICKAXE)));
        files.put(PICKAXE_TREE, YamlConfiguration.loadConfiguration(file(PICKAXE_TREE)));
        files.put(ENCHANTING, YamlConfiguration.loadConfiguration(file(ENCHANTING)));
        files.put(EQUIPMENT, YamlConfiguration.loadConfiguration(file(EQUIPMENT)));
        files.put(MINING_EVENTS, YamlConfiguration.loadConfiguration(file(MINING_EVENTS)));
        files.put(GLOBAL_MODIFIERS, YamlConfiguration.loadConfiguration(file(GLOBAL_MODIFIERS)));

        FileConfiguration combined = plugin.getConfig();
        mergeInto(combined, files.get(PICKAXE));
        mergeInto(combined, files.get(ENCHANTING));
        mergeInto(combined, files.get(EQUIPMENT));
        mergeInto(combined, files.get(MINING_EVENTS));
        mergeInto(combined, files.get(GLOBAL_MODIFIERS));
        // Ignore the old enchant section without deleting the server's original file.
        combined.set("pickaxe-enchantments", null);
        try (var stream = plugin.getResource(PICKAXE_TREE)) {
            if (stream != null) mergeInto(combined, YamlConfiguration.loadConfiguration(new java.io.InputStreamReader(stream, java.nio.charset.StandardCharsets.UTF_8)));
        } catch (IOException e) {
            throw new IllegalStateException("Could not load default pickaxe tree", e);
        }
        mergeInto(combined, files.get(PICKAXE_TREE));
    }

    public FileConfiguration get(String fileName) {
        YamlConfiguration configuration = files.get(fileName);
        if (configuration == null) {
            throw new IllegalArgumentException("Unknown configuration file: " + fileName);
        }
        return configuration;
    }

    public void setAndSave(String fileName, String path, Object value) {
        FileConfiguration source = get(fileName);
        source.set(path, value);

        // Keep the combined runtime configuration immediately in sync.
        plugin.getConfig().set(path, value);
        save(fileName);
    }

    public void save(String fileName) {
        YamlConfiguration configuration = files.get(fileName);
        if (configuration == null) {
            throw new IllegalArgumentException("Unknown configuration file: " + fileName);
        }

        try {
            configuration.save(file(fileName));
        } catch (IOException exception) {
            plugin.getLogger().log(
                    Level.SEVERE,
                    "Could not save " + fileName + ".",
                    exception
            );
        }
    }

    private void ensureResource(String fileName) {
        File target = file(fileName);
        if (!target.exists()) {
            plugin.saveResource(fileName, false);
        }
    }

    private File file(String fileName) {
        return new File(plugin.getDataFolder(), fileName);
    }

    private void mergeInto(
            FileConfiguration target,
            ConfigurationSection source
    ) {
        for (String key : source.getKeys(false)) {
            Object value = source.get(key);

            if (value instanceof ConfigurationSection section) {
                ConfigurationSection targetSection = target.getConfigurationSection(key);
                if (targetSection == null) {
                    targetSection = target.createSection(key);
                }
                mergeSection(targetSection, section);
            } else {
                target.set(key, value);
            }
        }
    }

    private void mergeSection(
            ConfigurationSection target,
            ConfigurationSection source
    ) {
        for (String key : source.getKeys(false)) {
            Object value = source.get(key);

            if (value instanceof ConfigurationSection section) {
                ConfigurationSection child = target.getConfigurationSection(key);
                if (child == null) {
                    child = target.createSection(key);
                }
                mergeSection(child, section);
            } else {
                target.set(key, value);
            }
        }
    }
}
