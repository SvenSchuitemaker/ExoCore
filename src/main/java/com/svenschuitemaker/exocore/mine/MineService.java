package com.svenschuitemaker.exocore.mine;

import com.svenschuitemaker.exocore.enchant.PickaxeEnchantment;
import com.svenschuitemaker.exocore.pickaxe.PickaxeService;
import com.svenschuitemaker.exocore.player.ProfileService;
import com.svenschuitemaker.exocore.util.CustomItemService;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Vector;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.logging.Level;

public final class MineService {

    private final JavaPlugin plugin;
    private final ProfileService profileService;
    private final CustomItemService customItems;
    private final PickaxeService pickaxeService;
    private final MiningEventService miningEventService;
    private final File minesFile;

    private final Map<MineType, MineRegion> mines = new EnumMap<>(MineType.class);

    private final Map<UUID, Location> pos1 = new HashMap<>();

    private final Map<UUID, Location> pos2 = new HashMap<>();

    private final Map<BlockKey, ActiveNode> activeNodes = new LinkedHashMap<>();

    public MineService(
            JavaPlugin plugin,
            ProfileService profileService,
            PickaxeService pickaxeService,
            MiningEventService miningEventService) {
        this.plugin = plugin;
        this.profileService = profileService;
        this.pickaxeService = pickaxeService;
        this.miningEventService = miningEventService;
        this.customItems = new CustomItemService(plugin);
        this.minesFile = new File(
                plugin.getDataFolder(),
                "mines.yml");

        loadMines();
    }

    public CustomItemService customItems() {
        return customItems;
    }

    public MineRegion getMine(MineType type) {
        return mines.get(type);
    }

    public List<MineType> configuredMines() {
        return new ArrayList<>(mines.keySet());
    }

    public MineRegion findMine(Location location) {
        if (location == null || location.getWorld() == null) {
            return null;
        }

        for (MineRegion mine : mines.values()) {
            if (mine.contains(location)) {
                return mine;
            }
        }

        return null;
    }

    public int requiredLevel(MineType type) {
        return Math.max(
                1,
                plugin.getConfig().getInt(
                        minePath(type, "required-level"),
                        1));
    }

    public long respawnSeconds(MineType type) {
        return Math.max(
                1L,
                plugin.getConfig().getLong(
                        minePath(type, "respawn-seconds"),
                        10L));
    }

    public long miningExperience(MineType type) {
        return Math.max(
                0L,
                plugin.getConfig().getLong(
                        minePath(type, "mining-experience"),
                        1L));
    }

    public long pickaxeExperience(MineType type) {
        return Math.max(
                0L,
                plugin.getConfig().getLong(
                        minePath(type, "pickaxe-experience"),
                        1L));
    }

    public String title(MineType type) {
        String fallback = "&f&l"
                + type.displayName().toUpperCase()
                + " MINE";

        return color(
                plugin.getConfig().getString(
                        minePath(type, "title"),
                        fallback));
    }

    public String subtitle(MineType type) {
        String configured = plugin.getConfig().getString(
                minePath(type, "subtitle"),
                "&7Mining Level {level} Area");

        return color(
                (configured == null ? "" : configured)
                        .replace(
                                "{level}",
                                String.valueOf(requiredLevel(type))));
    }

    public boolean isNodeMaterial(
            MineType type,
            Material material) {
        return material == type.oreMaterial()
                || material == deepslateVariant(type);
    }

    public void handleNodeBreak(
            Player player,
            Block primaryBlock,
            MineRegion mine) {
        MineType type = mine.type();

        ItemStack pickaxe = player.getInventory()
                .getItemInMainHand();

        if (!isNodeMaterial(
                type,
                primaryBlock.getType())) {
            return;
        }

        if (plugin.getConfig().getBoolean(
                "pickaxe.required-for-nodes",
                false) && !pickaxeService.isExoPickaxe(pickaxe)) {
            player.sendMessage(
                    color(
                            "&cYou need an Exo Pickaxe "
                                    + "to mine resource nodes."));

            return;
        }

        if (pickaxeService.isExoPickaxe(pickaxe)
                && pickaxeService.isReadyToEnchant(pickaxe)) {
            pickaxeService.showReadyToEnchantTitle(player);
            return;
        }

        int requiredLevel = requiredLevel(type);

        if (profileService.get(player).miningLevel() < requiredLevel) {
            player.sendMessage(
                    color(
                            "&cYou need Mining Level "
                                    + requiredLevel
                                    + " to mine in the "
                                    + type.displayName()
                                    + " Mine."));

            return;
        }

        Map<BlockKey, Block> nodes = new LinkedHashMap<>();

        addNode(
                nodes,
                primaryBlock,
                mine,
                type);

        if (pickaxeService.isExoPickaxe(pickaxe)) {
            collectAreaEnchantNodes(
                    player,
                    pickaxe,
                    primaryBlock,
                    mine,
                    type,
                    nodes);
        }

        int maxNodes = Math.max(
                1,
                plugin.getConfig().getInt(
                        "pickaxe-enchantments."
                                + "maximum-nodes-per-activation",
                        64));

        int processed = 0;

        for (Block node : nodes.values()) {
            if (processed >= maxNodes) {
                break;
            }

            if (processNode(
                    player,
                    pickaxe,
                    node,
                    mine,
                    type)) {
                processed++;
            }
        }

        if (processed > 1) {
            player.getWorld().playSound(
                    primaryBlock.getLocation(),
                    Sound.ENTITY_GENERIC_EXPLODE,
                    0.35F,
                    1.6F);

            player.getWorld().spawnParticle(
                    Particle.ENCHANT,
                    primaryBlock.getLocation()
                            .clone()
                            .add(
                                    0.5D,
                                    0.5D,
                                    0.5D),
                    Math.min(
                            60,
                            processed * 3),
                    0.8D,
                    0.8D,
                    0.8D,
                    0.05D);
        }
    }

    private boolean processNode(
            Player player,
            ItemStack pickaxe,
            Block block,
            MineRegion mine,
            MineType type) {
        if (!mine.contains(block.getLocation())
                || !isNodeMaterial(
                        type,
                        block.getType())) {
            return false;
        }

        BlockKey key = BlockKey.from(block.getLocation());

        if (activeNodes.containsKey(key)) {
            return false;
        }

        Material originalMaterial = block.getType();

        int fortuneLevel = pickaxeService.activeEnchantmentLevel(
                pickaxe,
                PickaxeEnchantment.ORE_HARVEST);

        int amount = 1 + fortuneLevel / 4;

        double fortuneBonusChance = Math.min(
                0.85D,
                fortuneLevel
                        * plugin.getConfig().getDouble(
                                "pickaxe-enchantments."
                                        + "ore-harvest."
                                        + "bonus-chance-per-level",
                                0.06D));

        if (fortuneLevel > 0
                && ThreadLocalRandom.current()
                        .nextDouble() < fortuneBonusChance) {
            amount++;
        }

        int luckyLevel = pickaxeService.activeEnchantmentLevel(
                pickaxe,
                PickaxeEnchantment.LUCKY);

        if (rollLevelChance(
                PickaxeEnchantment.LUCKY,
                luckyLevel,
                "chance-per-level",
                0.006D)) {
            amount += Math.max(
                    1,
                    plugin.getConfig().getInt(
                            "pickaxe-enchantments."
                                    + "lucky."
                                    + "bonus-drops",
                            2));
        }

        amount = applyLootMultiplier(
                amount,
                miningEventService.lootMultiplier()
        );

        boolean autoSmelt = rollLevelChance(
                PickaxeEnchantment.FORGE_HEART,
                pickaxeService.activeEnchantmentLevel(
                        pickaxe,
                        PickaxeEnchantment.FORGE_HEART),
                "chance-per-level",
                0.08D);

        ItemStack reward = autoSmelt
                ? customItems.createAutoSmeltDrop(
                        type,
                        amount)
                : customItems.createMineDrop(
                        type,
                        amount);

        giveItem(
                player,
                reward,
                block.getLocation());

        double xpMultiplier = 1.0D + enchantBonus(pickaxe, PickaxeEnchantment.EXPERIENCE, 0.05D)
                + enchantBonus(pickaxe, PickaxeEnchantment.KNOWLEDGE_SURGE, 0.06D)
                + enchantBonus(pickaxe, PickaxeEnchantment.STELLAR_INSIGHT, 0.08D);

        long miningXp = Math.max(
                1L,
                Math.round(
                        miningExperience(type)
                                * xpMultiplier
                                * miningEventService.miningXpMultiplier()
                )
        );

        profileService.addMiningReward(
                player,
                miningXp,
                0L
        );

        int vanillaExperience =
                miningEventService.playerExperiencePerNode();

        if (vanillaExperience > 0) {
            player.giveExp(vanillaExperience);
        }

        pickaxeService.addMiningProgress(
                player,
                boostedPickaxeExperience(pickaxe, type)
        );

        /*
         * Normal rare Credits configured per mine.
         */
        rewardRareCredits(
                player,
                type);

        /*
         * Custom pickaxe enchantment rewards.
         */
        rewardGem(
                player,
                pickaxe,
                block.getLocation());

        rewardCreditFinder(
                player,
                pickaxe);

        rewardTreasure(
                player,
                pickaxe,
                block.getLocation());

        triggerEnergySurge(
                player,
                pickaxe);

        block.setType(
                replacementMaterial(),
                false);

        BukkitTask task = Bukkit.getScheduler()
                .runTaskLater(
                        plugin,
                        () -> restoreNode(key),
                        respawnSeconds(type) * 20L);

        activeNodes.put(
                key,
                new ActiveNode(
                        key,
                        originalMaterial,
                        task));

        return true;
    }

    private void collectAreaEnchantNodes(
            Player player,
            ItemStack pickaxe,
            Block primary,
            MineRegion mine,
            MineType type,
            Map<BlockKey, Block> nodes) {
        int explosive = pickaxeService.activeEnchantmentLevel(
                pickaxe,
                PickaxeEnchantment.SHATTER);

        if (rollActivation(
                PickaxeEnchantment.SHATTER,
                explosive)) {
            int radius = Math.min(
                    3,
                    1 + explosive / 4);

            for (int x = -radius; x <= radius; x++) {
                for (int y = -radius; y <= radius; y++) {
                    for (int z = -radius; z <= radius; z++) {
                        addNode(
                                nodes,
                                primary.getRelative(
                                        x,
                                        y,
                                        z),
                                mine,
                                type);
                    }
                }
            }
        }

        int laser = pickaxeService.activeEnchantmentLevel(
                pickaxe,
                PickaxeEnchantment.BLOCKBREAKER);

        if (rollActivation(
                PickaxeEnchantment.BLOCKBREAKER,
                laser)) {
            int length = Math.max(
                    2,
                    plugin.getConfig().getInt(
                            "pickaxe-enchantments."
                                    + "blockbreaker.base-length",
                            4) + laser / 2);

            Vector direction = player.getEyeLocation()
                    .getDirection()
                    .normalize();

            Location cursor = primary.getLocation()
                    .clone()
                    .add(
                            0.5D,
                            0.5D,
                            0.5D);

            for (int step = 1; step <= length; step++) {

                cursor.add(direction);

                addNode(
                        nodes,
                        cursor.getBlock(),
                        mine,
                        type);
            }
        }

        int jackhammer = pickaxeService.activeEnchantmentLevel(
                pickaxe,
                PickaxeEnchantment.FRACTURE);

        if (rollActivation(
                PickaxeEnchantment.FRACTURE,
                jackhammer)) {
            int verticalRange = Math.max(
                    3,
                    plugin.getConfig().getInt(
                            "pickaxe-enchantments."
                                    + "fracture."
                                    + "vertical-range",
                            12) + jackhammer);

            int minY = Math.max(
                    mine.minY(),
                    primary.getY() - verticalRange);

            int maxY = Math.min(
                    mine.maxY(),
                    primary.getY() + verticalRange);

            for (int y = minY; y <= maxY; y++) {

                addNode(
                        nodes,
                        primary.getWorld()
                                .getBlockAt(
                                        primary.getX(),
                                        y,
                                        primary.getZ()),
                        mine,
                        type);
            }
        }

        int drill = pickaxeService.activeEnchantmentLevel(
                pickaxe,
                PickaxeEnchantment.POWERBALL);

        if (rollActivation(
                PickaxeEnchantment.POWERBALL,
                drill)) {
            int depth = Math.max(
                    2,
                    plugin.getConfig().getInt(
                            "pickaxe-enchantments."
                                    + "powerball.base-depth",
                            3) + drill / 2);

            Vector direction = horizontalCardinal(
                    player.getEyeLocation()
                            .getDirection());

            for (int step = 1; step <= depth; step++) {

                Location center = primary.getLocation()
                        .clone()
                        .add(
                                direction.getX() * step,
                                direction.getY() * step,
                                direction.getZ() * step);

                for (int a = -1; a <= 1; a++) {
                    for (int b = -1; b <= 1; b++) {
                        Block candidate;

                        if (Math.abs(direction.getX()) > 0.5D) {
                            candidate = center.clone()
                                    .add(
                                            0,
                                            a,
                                            b)
                                    .getBlock();
                        } else {
                            candidate = center.clone()
                                    .add(
                                            a,
                                            b,
                                            0)
                                    .getBlock();
                        }

                        addNode(
                                nodes,
                                candidate,
                                mine,
                                type);
                    }
                }
            }
        }
    }

    private void addNode(
            Map<BlockKey, Block> nodes,
            Block block,
            MineRegion mine,
            MineType type) {
        if (block == null
                || !mine.contains(block.getLocation())
                || !isNodeMaterial(
                        type,
                        block.getType())) {
            return;
        }

        BlockKey key = BlockKey.from(block.getLocation());

        if (!activeNodes.containsKey(key)) {
            nodes.putIfAbsent(
                    key,
                    block);
        }
    }

    private Vector horizontalCardinal(
            Vector direction) {
        if (Math.abs(direction.getX()) >= Math.abs(direction.getZ())) {
            return new Vector(
                    direction.getX() >= 0
                            ? 1
                            : -1,
                    0,
                    0);
        }

        return new Vector(
                0,
                0,
                direction.getZ() >= 0
                        ? 1
                        : -1);
    }

    private long boostedPickaxeExperience(ItemStack pickaxe, MineType type) {
        double base = pickaxeExperience(type);
        double exact = base * (1.0D + enchantBonus(pickaxe, PickaxeEnchantment.ENERGY_FLOW, 0.08D));
        long whole = (long) Math.floor(exact);
        return whole < Long.MAX_VALUE && ThreadLocalRandom.current().nextDouble() < exact - whole ? whole + 1 : whole;
    }

    private double enchantBonus(ItemStack pickaxe, PickaxeEnchantment enchantment, double fallback) {
        return pickaxeService.activeEnchantmentLevel(pickaxe, enchantment)
                * Math.max(0.0D, plugin.getConfig().getDouble("pickaxe-enchantments." + enchantment.key() + ".bonus-per-level", fallback));
    }

    private boolean rollActivation(
            PickaxeEnchantment enchantment,
            int level) {
        if (level <= 0) {
            return false;
        }

        double base = plugin.getConfig().getDouble(
                "pickaxe-enchantments."
                        + enchantment.key()
                        + ".activation-chance-base",
                0.02D);

        double perLevel = plugin.getConfig().getDouble(
                "pickaxe-enchantments."
                        + enchantment.key()
                        + ".activation-chance-per-level",
                0.015D);

        double chance = Math.min(
                1.0D,
                base + level * perLevel);

        return ThreadLocalRandom.current()
                .nextDouble() < chance;
    }

    private boolean rollLevelChance(
            PickaxeEnchantment enchantment,
            int level,
            String setting,
            double fallback) {
        if (level <= 0) {
            return false;
        }

        double perLevel = plugin.getConfig().getDouble(
                "pickaxe-enchantments."
                        + enchantment.key()
                        + "."
                        + setting,
                fallback);

        double chance = Math.min(
                1.0D,
                level * perLevel);

        return ThreadLocalRandom.current()
                .nextDouble() < chance;
    }

    private void rewardGem(
            Player player,
            ItemStack pickaxe,
            Location location) {
        int level = pickaxeService.activeEnchantmentLevel(
                pickaxe,
                PickaxeEnchantment.CRYSTAL_SEEKER);

        if (!rollLevelChance(
                PickaxeEnchantment.CRYSTAL_SEEKER,
                level,
                "chance-per-level",
                0.004D)) {
            return;
        }

        giveItem(
                player,
                customItems.createUnrefinedGem(1),
                location);

        player.sendMessage(
                color(
                        "&dYou found an Unrefined Gem!"));
    }

    /**
     * Gives Credits directly to the player's ExoCore profile.
     *
     * This replaces the old Token Finder enchantment.
     */
    private void rewardCreditFinder(
            Player player,
            ItemStack pickaxe) {
        int level = pickaxeService.activeEnchantmentLevel(
                pickaxe,
                PickaxeEnchantment.CREDIT_PULSE);

        if (!rollLevelChance(
                PickaxeEnchantment.CREDIT_PULSE,
                level,
                "chance-per-level",
                0.001D)) {
            return;
        }

        long minimumCredits = Math.max(
                1L,
                plugin.getConfig().getLong(
                        "pickaxe-enchantments."
                                + "credit-pulse."
                                + "minimum-credits",
                        1L));

        long maximumCredits = Math.max(
                minimumCredits,
                plugin.getConfig().getLong(
                        "pickaxe-enchantments."
                                + "credit-pulse."
                                + "maximum-credits",
                        3L));

        long amount;

        if (minimumCredits == maximumCredits) {
            amount = minimumCredits;
        } else {
            amount = ThreadLocalRandom.current()
                    .nextLong(
                            minimumCredits,
                            maximumCredits + 1L);
        }

        profileService.addCreditFinderReward(
                player,
                amount);
    }

    private void rewardTreasure(
            Player player,
            ItemStack pickaxe,
            Location location) {
        int level = pickaxeService.activeEnchantmentLevel(
                pickaxe,
                PickaxeEnchantment.COSMIC_LUCK
        );

        double chancePerLevel = Math.max(
                0.0D,
                plugin.getConfig().getDouble(
                        "pickaxe-enchantments."
                                + "cosmic-luck."
                                + "chance-per-level",
                        0.001D
                )
        );

        double chance = level * chancePerLevel;
        chance *= miningEventService.treasureChanceMultiplier();
        chance += miningEventService.treasureBaseChance();
        chance = Math.max(0.0D, Math.min(1.0D, chance));

        if (chance <= 0.0D
                || ThreadLocalRandom.current().nextDouble() >= chance) {
            return;
        }

        giveItem(
                player,
                customItems.createTreasure(1),
                location
        );

        player.sendMessage(
                color(
                        "&bYou discovered an Ancient Fragment!"
                )
        );
    }

    private int applyLootMultiplier(
            int baseAmount,
            double multiplier
    ) {
        if (baseAmount <= 0 || multiplier <= 0.0D) {
            return 0;
        }

        double exact = baseAmount * multiplier;
        int result = (int) Math.floor(exact);
        double fraction = exact - result;

        if (fraction > 0.0D
                && ThreadLocalRandom.current().nextDouble() < fraction) {
            result++;
        }

        return Math.max(1, result);
    }

    private void triggerEnergySurge(
            Player player,
            ItemStack pickaxe) {
        int level = pickaxeService.activeEnchantmentLevel(
                pickaxe,
                PickaxeEnchantment.MOMENTUM);

        if (!rollLevelChance(
                PickaxeEnchantment.MOMENTUM,
                level,
                "chance-per-level",
                0.01D)) {
            return;
        }

        int duration = Math.max(
                20,
                plugin.getConfig().getInt(
                        "pickaxe-enchantments."
                                + "momentum."
                                + "duration-ticks",
                        100));

        int amplifier = Math.max(
                0,
                Math.min(
                        10,
                        8 + level / 2));

        player.addPotionEffect(
                new PotionEffect(
                        PotionEffectType.HASTE,
                        duration,
                        amplifier,
                        true,
                        false,
                        true));

        player.sendMessage(
                color(
                        "&bMomentum activated!"));
    }

    private void rewardRareCredits(
            Player player,
            MineType type) {
        double chance = Math.max(
                0.0D,
                Math.min(
                        100.0D,
                        plugin.getConfig().getDouble(
                                minePath(
                                        type,
                                        "credit-drop.chance-percent"),
                                0.0D)));

        if (chance <= 0.0D
                || ThreadLocalRandom.current()
                        .nextDouble(100.0D) >= chance) {
            return;
        }

        long minimum = Math.max(
                1L,
                plugin.getConfig().getLong(
                        minePath(
                                type,
                                "credit-drop.minimum"),
                        1L));

        long maximum = Math.max(
                minimum,
                plugin.getConfig().getLong(
                        minePath(
                                type,
                                "credit-drop.maximum"),
                        minimum));

        long amount = minimum == maximum
                ? minimum
                : ThreadLocalRandom.current()
                        .nextLong(
                                minimum,
                                maximum + 1L);

        profileService.addCredits(
                player,
                amount);

        player.sendMessage(
                color(
                        "&6You found "
                                + amount
                                + (amount == 1L
                                        ? " Credit"
                                        : " Credits")
                                + " while mining!"));
    }

    private void giveItem(
            Player player,
            ItemStack item,
            Location location) {
        Map<Integer, ItemStack> leftovers = player.getInventory()
                .addItem(item);

        leftovers.values().forEach(
                leftover -> player.getWorld()
                        .dropItemNaturally(
                                location.clone()
                                        .add(
                                                0.5D,
                                                0.5D,
                                                0.5D),
                                leftover));
    }

    public void setPos1(Player player) {
        pos1.put(
                player.getUniqueId(),
                player.getLocation()
                        .getBlock()
                        .getLocation());
    }

    public void setPos2(Player player) {
        pos2.put(
                player.getUniqueId(),
                player.getLocation()
                        .getBlock()
                        .getLocation());
    }

    public boolean createMine(
            Player player,
            MineType type) {
        Location first = pos1.get(player.getUniqueId());

        Location second = pos2.get(player.getUniqueId());

        if (first == null
                || second == null
                || first.getWorld() == null
                || second.getWorld() == null
                || !first.getWorld()
                        .equals(second.getWorld())) {
            return false;
        }

        mines.put(
                type,
                new MineRegion(
                        type,
                        first.getWorld().getName(),
                        Math.min(
                                first.getBlockX(),
                                second.getBlockX()),
                        Math.min(
                                first.getBlockY(),
                                second.getBlockY()),
                        Math.min(
                                first.getBlockZ(),
                                second.getBlockZ()),
                        Math.max(
                                first.getBlockX(),
                                second.getBlockX()),
                        Math.max(
                                first.getBlockY(),
                                second.getBlockY()),
                        Math.max(
                                first.getBlockZ(),
                                second.getBlockZ())));

        saveMines();
        return true;
    }

    public boolean delete(MineType type) {
        boolean removed = mines.remove(type) != null;

        if (removed) {
            saveMines();
        }

        return removed;
    }

    public void reload() {
        restoreAllNodes();
        mines.clear();
        loadMines();
    }

    public void shutdown() {
        restoreAllNodes();
    }

    private Material replacementMaterial() {
        Material material = Material.matchMaterial(
                plugin.getConfig().getString(
                        "mining.replacement-block",
                        "STONE"));

        return material == null || material.isAir()
                ? Material.STONE
                : material;
    }

    private void restoreNode(BlockKey key) {
        ActiveNode node = activeNodes.remove(key);

        if (node == null) {
            return;
        }

        Location location = key.toLocation();

        if (location != null) {
            location.getBlock()
                    .setType(
                            node.originalMaterial(),
                            false);
        }
    }

    private void restoreAllNodes() {
        List<ActiveNode> nodes = new ArrayList<>(
                activeNodes.values());

        activeNodes.clear();

        for (ActiveNode node : nodes) {
            if (!node.task().isCancelled()) {
                node.task().cancel();
            }

            Location location = node.key().toLocation();

            if (location != null) {
                location.getBlock()
                        .setType(
                                node.originalMaterial(),
                                false);
            }
        }
    }

    private void loadMines() {
        if (!minesFile.exists()) {
            plugin.getLogger().info(
                    "No mines.yml found yet. "
                            + "Mine areas can be created "
                            + "with /mineadmin.");

            return;
        }

        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(
                minesFile);

        ConfigurationSection root = yaml.getConfigurationSection(
                "mines");

        if (root == null) {
            return;
        }

        for (String key : root.getKeys(false)) {
            MineType type = MineType.parse(key);

            ConfigurationSection section = root.getConfigurationSection(key);

            if (type == null || section == null) {
                continue;
            }

            String worldName = section.getString("world");

            if (worldName == null
                    || worldName.isBlank()) {
                continue;
            }

            mines.put(
                    type,
                    new MineRegion(
                            type,
                            worldName,
                            section.getInt("min.x"),
                            section.getInt("min.y"),
                            section.getInt("min.z"),
                            section.getInt("max.x"),
                            section.getInt("max.y"),
                            section.getInt("max.z")));
        }

        plugin.getLogger().info(
                "Loaded "
                        + mines.size()
                        + " mine area(s) from mines.yml.");
    }

    private void saveMines() {
        YamlConfiguration yaml = new YamlConfiguration();

        for (MineRegion mine : mines.values()) {
            String path = "mines."
                    + mine.type().key();

            yaml.set(
                    path + ".world",
                    mine.worldName());

            yaml.set(
                    path + ".min.x",
                    mine.minX());

            yaml.set(
                    path + ".min.y",
                    mine.minY());

            yaml.set(
                    path + ".min.z",
                    mine.minZ());

            yaml.set(
                    path + ".max.x",
                    mine.maxX());

            yaml.set(
                    path + ".max.y",
                    mine.maxY());

            yaml.set(
                    path + ".max.z",
                    mine.maxZ());
        }

        try {
            yaml.save(minesFile);
        } catch (IOException exception) {
            plugin.getLogger().log(
                    Level.SEVERE,
                    "Could not save mines.yml.",
                    exception);
        }
    }

    private String minePath(
            MineType type,
            String setting) {
        return "mines."
                + type.key()
                + "."
                + setting;
    }

    private String color(String text) {
        return ChatColor.translateAlternateColorCodes(
                '&',
                text == null ? "" : text);
    }

    private Material deepslateVariant(
            MineType type) {
        return switch (type) {
            case COAL ->
                Material.DEEPSLATE_COAL_ORE;

            case IRON ->
                Material.DEEPSLATE_IRON_ORE;

            case LAPIS ->
                Material.DEEPSLATE_LAPIS_ORE;

            case REDSTONE ->
                Material.DEEPSLATE_REDSTONE_ORE;

            case GOLD ->
                Material.DEEPSLATE_GOLD_ORE;

            case DIAMOND ->
                Material.DEEPSLATE_DIAMOND_ORE;
        };
    }

    private record ActiveNode(
            BlockKey key,
            Material originalMaterial,
            BukkitTask task) {
    }

    private record BlockKey(
            String worldName,
            int x,
            int y,
            int z) {

        private static BlockKey from(
                Location location) {
            return new BlockKey(
                    location.getWorld() == null
                            ? ""
                            : location.getWorld().getName(),
                    location.getBlockX(),
                    location.getBlockY(),
                    location.getBlockZ());
        }

        private Location toLocation() {
            if (worldName.isBlank()) {
                return null;
            }

            var world = Bukkit.getWorld(worldName);

            return world == null
                    ? null
                    : new Location(
                            world,
                            x,
                            y,
                            z);
        }
    }
}