package com.svenschuitemaker.exocore;

import com.svenschuitemaker.exocore.command.EnchantmentPitCommand;
import com.svenschuitemaker.exocore.command.EnchantmentAdminCommand;
import com.svenschuitemaker.exocore.command.EnchantmentItemCommand;
import com.svenschuitemaker.exocore.command.ForgeEventCommand;
import com.svenschuitemaker.exocore.config.ConfigManager;
import com.svenschuitemaker.exocore.command.EnchantmentDustCommand;
import com.svenschuitemaker.exocore.command.EnchantmentsCommand;
import com.svenschuitemaker.exocore.command.ExoCoreCommand;
import com.svenschuitemaker.exocore.command.ExperienceCommand;
import com.svenschuitemaker.exocore.command.EquipmentCommand;
import com.svenschuitemaker.exocore.command.ExtractCommand;
import com.svenschuitemaker.exocore.command.LevelCommand;
import com.svenschuitemaker.exocore.command.MineAdminCommand;
import com.svenschuitemaker.exocore.command.MiningEventCommand;
import com.svenschuitemaker.exocore.command.PickaxeCommand;
import com.svenschuitemaker.exocore.command.ProfileCommand;
import com.svenschuitemaker.exocore.command.SetSpawnCommand;
import com.svenschuitemaker.exocore.command.ShipCommand;
import com.svenschuitemaker.exocore.command.SpawnCommand;
import com.svenschuitemaker.exocore.database.DatabaseManager;
import com.svenschuitemaker.exocore.event.EventDataService;
import com.svenschuitemaker.exocore.equipment.EquipmentService;
import com.svenschuitemaker.exocore.enchant.EnchantmentPitService;
import com.svenschuitemaker.exocore.enchant.EnchantmentDustService;
import com.svenschuitemaker.exocore.enchant.EnchantmentItemService;
import com.svenschuitemaker.exocore.enchant.ForgeEventService;
import com.svenschuitemaker.exocore.enchant.gui.EnchantmentAdminGuiListener;
import com.svenschuitemaker.exocore.enchant.gui.EnchantmentAdminGuiService;
import com.svenschuitemaker.exocore.enchant.gui.EnchantmentGuiListener;
import com.svenschuitemaker.exocore.enchant.gui.EnchantmentGuiService;
import com.svenschuitemaker.exocore.listener.EnchantmentPitListener;
import com.svenschuitemaker.exocore.listener.StoredEnchantmentListener;
import com.svenschuitemaker.exocore.listener.ExperienceItemListener;
import com.svenschuitemaker.exocore.listener.EquipmentEffectListener;
import com.svenschuitemaker.exocore.listener.EquipmentRequirementListener;
import com.svenschuitemaker.exocore.listener.MineBlockListener;
import com.svenschuitemaker.exocore.listener.MineRegionListener;
import com.svenschuitemaker.exocore.listener.PlayerConnectionListener;
import com.svenschuitemaker.exocore.listener.PickaxeEffectListener;
import com.svenschuitemaker.exocore.listener.ScoreboardListener;
import com.svenschuitemaker.exocore.listener.ShipProtectionListener;
import com.svenschuitemaker.exocore.mine.MineService;
import com.svenschuitemaker.exocore.mine.MiningEventService;
import com.svenschuitemaker.exocore.pickaxe.ExperienceItemService;
import com.svenschuitemaker.exocore.pickaxe.PickaxeService;
import com.svenschuitemaker.exocore.player.LevelRewardAdminGuiListener;
import com.svenschuitemaker.exocore.player.LevelRewardService;
import com.svenschuitemaker.exocore.player.ProfileService;
import com.svenschuitemaker.exocore.scoreboard.ScoreboardService;
import com.svenschuitemaker.exocore.ship.ShipService;
import com.svenschuitemaker.exocore.world.VoidWorldGenerator;
import org.bukkit.World;
import org.bukkit.WorldCreator;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.PluginCommand;
import org.bukkit.command.TabCompleter;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

import java.sql.SQLException;
import java.util.logging.Level;

public final class ExoCorePlugin extends JavaPlugin {

    private ConfigManager configManager;
    private DatabaseManager databaseManager;
    private ProfileService profileService;
    private LevelRewardService levelRewardService;
    private ShipService shipService;
    private MineService mineService;
    private PickaxeService pickaxeService;
    private ExperienceItemService experienceItemService;
    private EquipmentService equipmentService;
    private ScoreboardService scoreboardService;
    private EnchantmentPitService enchantmentPitService;
    private EnchantmentDustService enchantmentDustService;
    private EnchantmentGuiService enchantmentGuiService;
    private EnchantmentAdminGuiService enchantmentAdminGuiService;
    private EnchantmentItemService enchantmentItemService;
    private ForgeEventService forgeEventService;
    private EventDataService eventDataService;
    private MiningEventService miningEventService;

    private BukkitTask profileSaveTask;
    private BukkitTask scoreboardUpdateTask;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        configManager = new ConfigManager(this);
        configManager.loadAll();

        if (!initializeDatabase()) {
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        try {
            createShipWorld();
            initializeServices();
            registerCommands();
            registerListeners();

        forgeEventService.restore();
        miningEventService.restore();
            startTasks();

            getLogger().info("ExoCore Phase 1 enabled successfully.");
        } catch (Exception exception) {
            getLogger().log(
                    Level.SEVERE,
                    "ExoCore could not finish starting. The plugin will be disabled.",
                    exception
            );

            getServer().getPluginManager().disablePlugin(this);
        }
    }

    public ConfigManager getConfigManager() {
        return configManager;
    }

    private boolean initializeDatabase() {
        databaseManager = new DatabaseManager(this);

        try {
            databaseManager.connect();
            databaseManager.createTables();

            getLogger().info(
                    "ExoCore database connection and tables are ready."
            );
            return true;
        } catch (SQLException exception) {
            getLogger().log(
                    Level.SEVERE,
                    "Could not initialize the ExoCore database. The plugin will be disabled.",
                    exception
            );
            return false;
        }
    }

    private void initializeServices() {
        levelRewardService = new LevelRewardService(this);
        profileService = new ProfileService(this, databaseManager, levelRewardService);
        shipService = new ShipService(this, databaseManager);
        pickaxeService = new PickaxeService(this);
        experienceItemService = new ExperienceItemService(this);
        equipmentService = new EquipmentService(this);
        enchantmentDustService = new EnchantmentDustService(this);
        enchantmentItemService = new EnchantmentItemService(this);
        eventDataService = new EventDataService(this);
        forgeEventService = new ForgeEventService(
                this,
                eventDataService
        );
        miningEventService = new MiningEventService(
                this,
                eventDataService
        );
        mineService = new MineService(
                this,
                profileService,
                pickaxeService,
                miningEventService
        );
        enchantmentPitService = new EnchantmentPitService(this, pickaxeService, equipmentService, enchantmentItemService, forgeEventService);
        enchantmentGuiService = new EnchantmentGuiService(this);
        enchantmentAdminGuiService = new EnchantmentAdminGuiService(
                this,
                enchantmentDustService,
                enchantmentItemService,
                forgeEventService,
                miningEventService,
                eventDataService
        );
        scoreboardService = new ScoreboardService(
                this,
                profileService,
                mineService,
                pickaxeService
        );

        profileService.setScoreboardService(scoreboardService);
    }

    private void createShipWorld() {
        String worldName = getConfig().getString(
                "worlds.ship-world",
                "exocore_ships"
        );

        if (worldName == null || worldName.isBlank()) {
            throw new IllegalStateException(
                    "The configured ship world name may not be empty."
            );
        }

        World existingWorld = getServer().getWorld(worldName);
        if (existingWorld != null) {
            return;
        }

        WorldCreator creator = new WorldCreator(worldName);
        creator.generator(new VoidWorldGenerator());
        creator.generateStructures(false);

        World createdWorld = creator.createWorld();
        if (createdWorld == null) {
            throw new IllegalStateException(
                    "Could not create or load ship world '" + worldName + "'."
            );
        }

        createdWorld.setSpawnLocation(
                0,
                getConfig().getInt("worlds.ship-y", 120) + 2,
                0
        );
    }

    private void registerCommands() {
        registerCommand(
                "mineadmin",
                new MineAdminCommand(mineService)
        );

        registerCommand(
                "ship",
                new ShipCommand(shipService)
        );

        registerCommand(
                "spawn",
                new SpawnCommand(this)
        );

        registerCommand(
                "setspawn",
                new SetSpawnCommand(this)
        );

        registerCommand(
                "profile",
                new ProfileCommand(profileService)
        );

        registerCommand(
                "pickaxe",
                new PickaxeCommand(pickaxeService)
        );

        registerCommand(
                "extract",
                new ExtractCommand(
                        pickaxeService,
                        equipmentService,
                        experienceItemService
                )
        );

        registerCommand(
                "xp",
                new ExperienceCommand(experienceItemService)
        );

        registerCommand(
                "level",
                new LevelCommand()
        );

        registerCommand(
                "equipment",
                new EquipmentCommand(equipmentService, profileService)
        );

        registerCommand(
                "enchantingpit",
                new EnchantmentPitCommand(enchantmentPitService)
        );

        registerCommand(
                "enchantdust",
                new EnchantmentDustCommand(enchantmentDustService)
        );

        registerCommand("enchantitem", new EnchantmentItemCommand(enchantmentItemService));
        registerCommand("forgeevent", new ForgeEventCommand(forgeEventService));
        registerCommand("miningevent", new MiningEventCommand(miningEventService));

        registerCommand(
                "exocoreadmin",
                new EnchantmentAdminCommand(enchantmentAdminGuiService)
        );

        registerCommand(
                "enchantments",
                new EnchantmentsCommand(enchantmentGuiService)
        );

        registerCommand(
                "exocore",
                new ExoCoreCommand(
                        this,
                        mineService,
                        profileService,
                        scoreboardService
                )
        );
    }

    private void registerCommand(
            String commandName,
            CommandExecutor executor
    ) {
        PluginCommand command = getCommand(commandName);

        if (command == null) {
            throw new IllegalStateException(
                    "Command '" + commandName + "' is missing from plugin.yml."
            );
        }

        command.setExecutor(executor);

        if (executor instanceof TabCompleter tabCompleter) {
            command.setTabCompleter(tabCompleter);
        }
    }

    private void registerListeners() {
        PluginManager pluginManager = getServer().getPluginManager();

        pluginManager.registerEvents(
                new PlayerConnectionListener(profileService, shipService),
                this
        );

        pluginManager.registerEvents(
                new MineBlockListener(mineService),
                this
        );

        pluginManager.registerEvents(
                new EnchantmentPitListener(
                        enchantmentPitService,
                        pickaxeService,
                        equipmentService,
                        profileService,
                        enchantmentDustService,
                        enchantmentItemService
                ),
                this
        );

        pluginManager.registerEvents(new StoredEnchantmentListener(enchantmentItemService, pickaxeService, equipmentService), this);

        pluginManager.registerEvents(
                new EnchantmentGuiListener(enchantmentGuiService),
                this
        );

        pluginManager.registerEvents(
                new EnchantmentAdminGuiListener(enchantmentAdminGuiService),
                this
        );

        pluginManager.registerEvents(
                new LevelRewardAdminGuiListener(levelRewardService),
                this
        );

        pluginManager.registerEvents(
                new ExperienceItemListener(
                        this,
                        pickaxeService,
                        experienceItemService,
                        equipmentService,
                        profileService
                ),
                this
        );

        pluginManager.registerEvents(
                new PickaxeEffectListener(this, pickaxeService),
                this
        );

        pluginManager.registerEvents(
                new EquipmentEffectListener(this, equipmentService, profileService),
                this
        );

        pluginManager.registerEvents(
                new EquipmentRequirementListener(
                        equipmentService,
                        profileService
                ),
                this
        );

        pluginManager.registerEvents(
                new MineRegionListener(mineService),
                this
        );

        pluginManager.registerEvents(
                new ScoreboardListener(this, scoreboardService),
                this
        );

        pluginManager.registerEvents(
                new ShipProtectionListener(this, shipService),
                this
        );
    }

    private void startTasks() {
        profileSaveTask = getServer()
                .getScheduler()
                .runTaskTimerAsynchronously(
                        this,
                        profileService::saveAll,
                        20L * 300L,
                        20L * 300L
                );

        long refreshTicks = Math.max(
                10L,
                getConfig().getLong("scoreboard.refresh-ticks", 20L)
        );

        scoreboardUpdateTask = getServer()
                .getScheduler()
                .runTaskTimer(
                        this,
                        scoreboardService::updateAll,
                        20L,
                        refreshTicks
                );
    }

    @Override
    public void onDisable() {
        if (profileSaveTask != null) {
            profileSaveTask.cancel();
            profileSaveTask = null;
        }

        if (scoreboardUpdateTask != null) {
            scoreboardUpdateTask.cancel();
            scoreboardUpdateTask = null;
        }

        if (scoreboardService != null) {
            scoreboardService.shutdown();
        }

        if (forgeEventService != null) forgeEventService.shutdown();
        if (miningEventService != null) miningEventService.shutdown();

        if (enchantmentPitService != null) {
            enchantmentPitService.shutdown();
        }

        if (mineService != null) {
            mineService.shutdown();
        }

        if (profileService != null) {
            profileService.saveAll();
        }

        if (databaseManager != null) {
            databaseManager.close();
        }

        miningEventService = null;
        eventDataService = null;
        enchantmentAdminGuiService = null;
        enchantmentGuiService = null;
        enchantmentPitService = null;
        enchantmentDustService = null;
        scoreboardService = null;
        mineService = null;
        experienceItemService = null;
        equipmentService = null;
        pickaxeService = null;
        shipService = null;
        profileService = null;
        databaseManager = null;
    }
}
