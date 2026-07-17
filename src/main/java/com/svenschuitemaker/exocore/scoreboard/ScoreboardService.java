package com.svenschuitemaker.exocore.scoreboard;

import com.svenschuitemaker.exocore.mine.MineRegion;
import com.svenschuitemaker.exocore.mine.MineService;
import com.svenschuitemaker.exocore.pickaxe.PickaxeService;
import com.svenschuitemaker.exocore.player.PlayerProfile;
import com.svenschuitemaker.exocore.player.ProfileService;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.ScoreboardManager;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

public final class ScoreboardService {

    private static final String OBJECTIVE_NAME = "exocore";

    private final JavaPlugin plugin;
    private final ProfileService profileService;
    private final MineService mineService;
    private final PickaxeService pickaxeService;
    private final NumberFormat numberFormat = NumberFormat.getIntegerInstance(Locale.US);

    private final Map<UUID, Scoreboard> scoreboards = new HashMap<>();
    private final Map<UUID, List<String>> renderedLines = new HashMap<>();

    public ScoreboardService(
            JavaPlugin plugin,
            ProfileService profileService,
            MineService mineService,
            PickaxeService pickaxeService
    ) {
        this.plugin = plugin;
        this.profileService = profileService;
        this.mineService = mineService;
        this.pickaxeService = pickaxeService;
    }

    public void show(Player player) {
        if (!enabled()) {
            clear(player);
            return;
        }

        Scoreboard scoreboard = scoreboards.computeIfAbsent(
                player.getUniqueId(),
                ignored -> createScoreboard()
        );

        if (scoreboard == null) {
            return;
        }

        update(player);
        player.setScoreboard(scoreboard);
    }

    public void update(Player player) {
        if (!player.isOnline()) {
            return;
        }

        if (!enabled()) {
            clear(player);
            return;
        }

        Scoreboard scoreboard = scoreboards.computeIfAbsent(
                player.getUniqueId(),
                ignored -> createScoreboard()
        );

        if (scoreboard == null) {
            return;
        }

        Objective objective = scoreboard.getObjective(OBJECTIVE_NAME);
        if (objective == null) {
            objective = scoreboard.registerNewObjective(
                    OBJECTIVE_NAME,
                    "dummy",
                    color(plugin.getConfig().getString(
                            "scoreboard.title",
                            "&b&lEXOCORE"
                    ))
            );
            objective.setDisplaySlot(DisplaySlot.SIDEBAR);
        } else {
            objective.setDisplayName(color(plugin.getConfig().getString(
                    "scoreboard.title",
                    "&b&lEXOCORE"
            )));
        }

        List<String> newLines = buildLines(player);
        List<String> oldLines = renderedLines.get(player.getUniqueId());

        if (newLines.equals(oldLines)) {
            if (player.getScoreboard() != scoreboard) {
                player.setScoreboard(scoreboard);
            }
            return;
        }

        for (String entry : new ArrayList<>(scoreboard.getEntries())) {
            scoreboard.resetScores(entry);
        }

        int score = newLines.size();
        for (String line : newLines) {
            objective.getScore(line).setScore(score--);
        }

        renderedLines.put(player.getUniqueId(), List.copyOf(newLines));

        if (player.getScoreboard() != scoreboard) {
            player.setScoreboard(scoreboard);
        }
    }

    public void updateAll() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            update(player);
        }
    }

    public void reload() {
        renderedLines.clear();

        for (Player player : Bukkit.getOnlinePlayers()) {
            if (enabled()) {
                show(player);
            } else {
                clear(player);
            }
        }
    }

    public void remove(Player player) {
        scoreboards.remove(player.getUniqueId());
        renderedLines.remove(player.getUniqueId());
    }

    public void clear(Player player) {
        ScoreboardManager manager = Bukkit.getScoreboardManager();
        if (manager != null) {
            player.setScoreboard(manager.getMainScoreboard());
        }

        remove(player);
    }

    public void shutdown() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            clear(player);
        }

        scoreboards.clear();
        renderedLines.clear();
    }

    private Scoreboard createScoreboard() {
        ScoreboardManager manager = Bukkit.getScoreboardManager();
        if (manager == null) {
            plugin.getLogger().warning("Could not create the ExoCore scoreboard: ScoreboardManager is unavailable.");
            return null;
        }

        Scoreboard scoreboard = manager.getNewScoreboard();
        Objective objective = scoreboard.registerNewObjective(
                OBJECTIVE_NAME,
                "dummy",
                color(plugin.getConfig().getString(
                        "scoreboard.title",
                        "&b&lEXOCORE"
                ))
        );
        objective.setDisplaySlot(DisplaySlot.SIDEBAR);
        return scoreboard;
    }

    private List<String> buildLines(Player player) {
        PlayerProfile profile = profileService.get(player);
        MineRegion mine = mineService.findMine(player.getLocation());

        long currentLevelStart = PlayerProfile.totalExperienceForLevel(profile.miningLevel());
        long nextLevelTotal = PlayerProfile.totalExperienceForLevel(profile.miningLevel() + 1);
        long progress = Math.max(0L, profile.miningExperience() - currentLevelStart);
        long required = Math.max(1L, nextLevelTotal - currentLevelStart);

        String mineName = mine == null
                ? plugin.getConfig().getString("scoreboard.no-mine", "None")
                : mine.type().displayName() + " Mine";

        ItemStack heldItem = player.getInventory().getItemInMainHand();
        boolean hasPickaxe = pickaxeService.isExoPickaxe(heldItem);
        int pickaxeLevel = hasPickaxe ? pickaxeService.level(heldItem) : 0;
        long pickaxeXp = hasPickaxe ? pickaxeService.experience(heldItem) : 0L;
        long pickaxeRequired = hasPickaxe
                ? pickaxeService.requiredExperience(pickaxeLevel)
                : 0L;
        String pickaxeStatus = hasPickaxe
                ? (pickaxeService.isReadyToEnchant(heldItem) ? "Ready" : "Training")
                : "None";

        List<String> configuredLines = plugin.getConfig().getStringList("scoreboard.lines");
        if (configuredLines.isEmpty()) {
            configuredLines = List.of(
                    "&7&m----------------",
                    "&fPlayer: &b{player}",
                    "&fMine: &b{mine}",
                    " ",
                    "&fMining Level: &b{level}",
                    "&fMining XP: &b{xp}&7/&b{xp_required}",
                    " ",
                    "&fPickaxe Level: &b{pickaxe_level}",
                    "&fPickaxe XP: &b{pickaxe_xp}&7/&b{pickaxe_xp_required}",
                    "&fCredits: &6{credits}",
                    "  ",
                    "&7&m----------------"
            );
        }

        List<String> lines = new ArrayList<>();
        Map<String, Integer> occurrences = new HashMap<>();

        for (String configuredLine : configuredLines) {
            String line = configuredLine
                    .replace("{player}", player.getName())
                    .replace("{mine}", mineName == null ? "None" : mineName)
                    .replace("{level}", numberFormat.format(profile.miningLevel()))
                    .replace("{total_xp}", numberFormat.format(profile.miningExperience()))
                    .replace("{xp}", numberFormat.format(progress))
                    .replace("{xp_required}", numberFormat.format(required))
                    .replace("{xp_remaining}", numberFormat.format(Math.max(0L, required - progress)))
                    .replace("{pickaxe_level}", hasPickaxe ? numberFormat.format(pickaxeLevel) : "None")
                    .replace("{pickaxe_xp}", numberFormat.format(pickaxeXp))
                    .replace("{pickaxe_xp_required}", numberFormat.format(pickaxeRequired))
                    .replace("{pickaxe_status}", pickaxeStatus)
                    .replace("{credits}", numberFormat.format(profile.credits()));

            line = color(line);
            lines.add(makeUnique(line, occurrences));
        }

        return lines;
    }

    private String makeUnique(String line, Map<String, Integer> occurrences) {
        int occurrence = occurrences.getOrDefault(line, 0);
        occurrences.put(line, occurrence + 1);

        if (occurrence == 0) {
            return line;
        }

        ChatColor[] colors = ChatColor.values();
        String suffix = colors[occurrence % colors.length].toString();
        return line + suffix;
    }

    private boolean enabled() {
        return plugin.getConfig().getBoolean("scoreboard.enabled", true);
    }

    private String color(String value) {
        if (value == null) {
            return "";
        }

        return ChatColor.translateAlternateColorCodes('&', value);
    }
}
