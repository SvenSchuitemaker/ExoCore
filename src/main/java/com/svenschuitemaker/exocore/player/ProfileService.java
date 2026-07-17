package com.svenschuitemaker.exocore.player;

import com.svenschuitemaker.exocore.database.DatabaseManager;
import com.svenschuitemaker.exocore.scoreboard.ScoreboardService;
import org.bukkit.ChatColor;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;

public final class ProfileService {

    private final JavaPlugin plugin;
    private final DatabaseManager databaseManager;
    private final LevelRewardService levelRewardService;
    private final Map<UUID, PlayerProfile> profiles =
            new ConcurrentHashMap<>();

    private ScoreboardService scoreboardService;

    public ProfileService(
            JavaPlugin plugin,
            DatabaseManager databaseManager,
            LevelRewardService levelRewardService
    ) {
        this.plugin = plugin;
        this.databaseManager = databaseManager;
        this.levelRewardService = levelRewardService;
    }

    public void setScoreboardService(
            ScoreboardService scoreboardService
    ) {
        this.scoreboardService = scoreboardService;
    }

    public PlayerProfile load(Player player) {
        PlayerProfile cached =
                profiles.get(player.getUniqueId());

        if (cached != null) {
            cached.setLastName(player.getName());
            return cached;
        }

        String select =
                "SELECT last_name, mining_level, "
                        + "mining_experience, credits "
                        + "FROM exocore_profiles WHERE uuid=?";

        try (
                Connection connection =
                        databaseManager.getConnection();

                PreparedStatement statement =
                        connection.prepareStatement(select)
        ) {
            statement.setString(
                    1,
                    player.getUniqueId().toString()
            );

            try (ResultSet resultSet =
                         statement.executeQuery()) {

                if (resultSet.next()) {
                    PlayerProfile profile =
                            new PlayerProfile(
                                    player.getUniqueId(),
                                    player.getName(),
                                    resultSet.getInt(
                                            "mining_level"
                                    ),
                                    resultSet.getLong(
                                            "mining_experience"
                                    ),
                                    resultSet.getLong(
                                            "credits"
                                    )
                            );

                    profiles.put(
                            player.getUniqueId(),
                            profile
                    );

                    return profile;
                }
            }
        } catch (SQLException exception) {
            plugin.getLogger().log(
                    Level.SEVERE,
                    "Could not load profile for "
                            + player.getName(),
                    exception
            );
        }

        PlayerProfile profile =
                new PlayerProfile(
                        player.getUniqueId(),
                        player.getName(),
                        1,
                        0,
                        0
                );

        profile.setDirty(true);

        profiles.put(
                player.getUniqueId(),
                profile
        );

        save(profile);

        return profile;
    }

    public PlayerProfile get(Player player) {
        PlayerProfile profile =
                profiles.get(player.getUniqueId());

        return profile != null
                ? profile
                : load(player);
    }

    public void unload(Player player) {
        PlayerProfile profile =
                profiles.remove(player.getUniqueId());

        if (profile != null) {
            save(profile);
        }
    }

    public void addMiningReward(
            Player player,
            long experience,
            long credits
    ) {
        PlayerProfile profile = get(player);
        int previousLevel = profile.miningLevel();

        profile.addExperience(experience);
        profile.addCredits(credits);

        if (profile.miningLevel() > previousLevel) {
            player.sendMessage(
                    ChatColor.GOLD
                            + "Mining level increased to "
                            + ChatColor.YELLOW
                            + profile.miningLevel()
                            + ChatColor.GOLD
                            + "!"
            );
        }

        levelRewardService.grantReachedLevels(
                player,
                previousLevel,
                profile.miningLevel()
        );

        updateScoreboard(player);
    }

    public void addMiningExperience(
            Player player,
            long experience
    ) {
        PlayerProfile profile = get(player);
        int previousLevel = profile.miningLevel();

        profile.addExperience(experience);

        if (profile.miningLevel() > previousLevel) {
            player.sendMessage(
                    ChatColor.GOLD
                            + "Mining level increased to "
                            + ChatColor.YELLOW
                            + profile.miningLevel()
                            + ChatColor.GOLD
                            + "!"
            );
        }

        levelRewardService.grantReachedLevels(
                player,
                previousLevel,
                profile.miningLevel()
        );

        updateScoreboard(player);
    }

    public void addCredits(
            Player player,
            long credits
    ) {
        if (credits <= 0L) {
            return;
        }

        get(player).addCredits(credits);
        updateScoreboard(player);
    }

    /**
     * Gives Credits found through the Credit Finder enchantment.
     */
    public void addCreditFinderReward(
            Player player,
            long credits
    ) {
        if (credits <= 0L) {
            return;
        }

        addCredits(player, credits);

        String configuredMessage =
                plugin.getConfig().getString(
                        "pickaxe-enchantments.credit-finder.message",
                        "&6&lCREDIT FINDER &8» "
                                + "&7You found &6{amount} Credits&7!"
                );

        player.sendMessage(
                color(configuredMessage)
                        .replace(
                                "{amount}",
                                String.valueOf(credits)
                        )
        );

        player.playSound(
                player.getLocation(),
                Sound.ENTITY_EXPERIENCE_ORB_PICKUP,
                1.0F,
                1.6F
        );

        player.spawnParticle(
                Particle.WAX_ON,
                player.getLocation()
                        .clone()
                        .add(
                                0.0D,
                                1.0D,
                                0.0D
                        ),
                18,
                0.45D,
                0.55D,
                0.45D,
                0.05D
        );

        player.spawnParticle(
                Particle.HAPPY_VILLAGER,
                player.getLocation()
                        .clone()
                        .add(
                                0.0D,
                                1.0D,
                                0.0D
                        ),
                8,
                0.35D,
                0.4D,
                0.35D,
                0.02D
        );
    }

    public void saveAll() {
        for (PlayerProfile profile : profiles.values()) {
            if (profile.dirty()) {
                save(profile);
            }
        }
    }

    private void updateScoreboard(Player player) {
        if (scoreboardService != null) {
            scoreboardService.update(player);
        }
    }

    private void save(PlayerProfile profile) {
        String sql = """
                INSERT INTO exocore_profiles (
                    uuid,
                    last_name,
                    mining_level,
                    mining_experience,
                    credits
                )
                VALUES (?, ?, ?, ?, ?)
                ON DUPLICATE KEY UPDATE
                    last_name=VALUES(last_name),
                    mining_level=VALUES(mining_level),
                    mining_experience=VALUES(mining_experience),
                    credits=VALUES(credits)
                """;

        try (
                Connection connection =
                        databaseManager.getConnection();

                PreparedStatement statement =
                        connection.prepareStatement(sql)
        ) {
            statement.setString(
                    1,
                    profile.uuid().toString()
            );

            statement.setString(
                    2,
                    profile.lastName()
            );

            statement.setInt(
                    3,
                    profile.miningLevel()
            );

            statement.setLong(
                    4,
                    profile.miningExperience()
            );

            statement.setLong(
                    5,
                    profile.credits()
            );

            statement.executeUpdate();
            profile.setDirty(false);
        } catch (SQLException exception) {
            plugin.getLogger().log(
                    Level.SEVERE,
                    "Could not save profile "
                            + profile.uuid(),
                    exception
            );
        }
    }

    private String color(String value) {
        return ChatColor.translateAlternateColorCodes(
                '&',
                value == null ? "" : value
        );
    }
}