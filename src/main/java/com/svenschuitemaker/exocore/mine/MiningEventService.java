package com.svenschuitemaker.exocore.mine;

import com.svenschuitemaker.exocore.ExoCorePlugin;
import com.svenschuitemaker.exocore.event.EventDataService;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.boss.BossBar;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

public final class MiningEventService {

    public enum MiningEventType {
        MINING_RUSH("mining-rush"),
        EXPERIENCE_FRENZY("experience-frenzy"),
        LOOT_SURGE("loot-surge"),
        TREASURE_HUNT("treasure-hunt"),
        FORTUNE_FESTIVAL("fortune-festival");

        private final String key;

        MiningEventType(String key) {
            this.key = key;
        }

        public String key() {
            return key;
        }

        public static MiningEventType parse(String value) {
            if (value == null) {
                return null;
            }

            for (MiningEventType type : values()) {
                if (type.key.equalsIgnoreCase(value)) {
                    return type;
                }
            }

            return null;
        }
    }

    private final ExoCorePlugin plugin;
    private final EventDataService eventDataService;

    private MiningEventType active;
    private long startedAtMillis;
    private long endAtMillis;

    private BukkitTask stopTask;
    private BukkitTask bossBarTask;
    private BossBar bossBar;

    public MiningEventService(
            ExoCorePlugin plugin,
            EventDataService eventDataService
    ) {
        this.plugin = plugin;
        this.eventDataService = eventDataService;
    }

    public void start(MiningEventType type, long durationTicks) {
        start(type, durationTicks, "System");
    }

    public void start(
            MiningEventType type,
            long durationTicks,
            String startedBy
    ) {
        if (type == null || durationTicks <= 0L) {
            return;
        }

        stop(false);

        long durationMillis = durationTicks * 50L;

        active = type;
        startedAtMillis = System.currentTimeMillis();
        endAtMillis = startedAtMillis + durationMillis;

        eventDataService.saveActive(
                "mining",
                type.key(),
                startedAtMillis,
                endAtMillis,
                startedBy
        );
        eventDataService.addHistory(
                "mining",
                type.key(),
                "STARTED",
                startedBy,
                startedAtMillis,
                durationTicks / 20L
        );

        createBossBar(type);
        updateBossBar();

        bossBarTask = Bukkit.getScheduler().runTaskTimer(
                plugin,
                this::updateBossBar,
                0L,
                20L
        );

        stopTask = Bukkit.getScheduler().runTaskLater(
                plugin,
                () -> stop(true),
                durationTicks
        );

        Bukkit.broadcastMessage(
                color(
                        "&6&lMINING EVENT &8» &f"
                                + display(type)
                                + " &7has started!"
                )
        );
    }

    public void stop(boolean broadcast) {
        if (stopTask != null) {
            stopTask.cancel();
            stopTask = null;
        }

        if (bossBarTask != null) {
            bossBarTask.cancel();
            bossBarTask = null;
        }

        MiningEventType previous = active;

        active = null;
        startedAtMillis = 0L;
        endAtMillis = 0L;

        removeBossBar();
        eventDataService.clearActive("mining");

        if (previous != null) {
            eventDataService.addHistory(
                    "mining",
                    previous.key(),
                    broadcast ? "STOPPED" : "ENDED",
                    broadcast ? "Admin/System" : "System",
                    System.currentTimeMillis(),
                    0L
            );
        }

        if (broadcast && previous != null) {
            Bukkit.broadcastMessage(
                    color(
                            "&6&lMINING EVENT &8» &7"
                                    + display(previous)
                                    + " has ended."
                    )
            );
        }
    }

    public MiningEventType active() {
        if (active != null && System.currentTimeMillis() >= endAtMillis) {
            stop(false);
        }

        return active;
    }

    public boolean is(MiningEventType type) {
        return active() == type;
    }

    public long remainingSeconds() {
        return active() == null
                ? 0L
                : Math.max(
                        0L,
                        (endAtMillis - System.currentTimeMillis() + 999L) / 1000L
                );
    }

    public long totalSeconds() {
        if (active() == null) {
            return 0L;
        }

        return Math.max(
                1L,
                (endAtMillis - startedAtMillis + 999L) / 1000L
        );
    }

    public String formattedRemainingTime() {
        return formatDuration(remainingSeconds());
    }

    public double miningXpMultiplier() {
        return multiplier("mining-xp-multiplier", 1.0D)
                * plugin.getConfig().getDouble(
                        "global-modifiers.mining-xp-multiplier",
                        1.0D
                );
    }

    public double playerXpMultiplier() {
        return multiplier("player-xp-multiplier", 1.0D)
                * plugin.getConfig().getDouble(
                        "global-modifiers.player-xp-multiplier",
                        1.0D
                );
    }

    public double lootMultiplier() {
        return multiplier("loot-multiplier", 1.0D)
                * plugin.getConfig().getDouble(
                        "global-modifiers.loot-multiplier",
                        1.0D
                );
    }

    public double treasureChanceMultiplier() {
        return multiplier("treasure-chance-multiplier", 1.0D)
                * plugin.getConfig().getDouble(
                        "global-modifiers.treasure-chance-multiplier",
                        1.0D
                );
    }

    public double treasureBaseChance() {
        MiningEventType event = active();

        if (event == null) {
            return 0.0D;
        }

        return Math.max(
                0.0D,
                Math.min(
                        1.0D,
                        plugin.getConfig().getDouble(
                                path(event, "treasure-base-chance"),
                                0.0D
                        )
                )
        );
    }

    public int playerExperiencePerNode() {
        MiningEventType event = active();

        if (event == null) {
            return 0;
        }

        int base = Math.max(
                0,
                plugin.getConfig().getInt(
                        "mining-events.base-player-xp-per-node",
                        2
                )
        );

        return Math.max(
                0,
                (int) Math.round(base * playerXpMultiplier())
        );
    }

    public void restore() {
        EventDataService.ActiveEvent saved =
                eventDataService.active("mining");

        if (saved == null) {
            return;
        }

        MiningEventType type = MiningEventType.parse(saved.type());
        long remainingMillis = saved.endAtMillis()
                - System.currentTimeMillis();

        if (type == null || remainingMillis <= 0L) {
            eventDataService.clearActive("mining");
            return;
        }

        active = type;
        startedAtMillis = saved.startedAtMillis();
        endAtMillis = saved.endAtMillis();

        createBossBar(type);
        updateBossBar();

        bossBarTask = Bukkit.getScheduler().runTaskTimer(
                plugin,
                this::updateBossBar,
                0L,
                20L
        );

        stopTask = Bukkit.getScheduler().runTaskLater(
                plugin,
                () -> stop(true),
                Math.max(1L, remainingMillis / 50L)
        );
    }

    public void shutdown() {
        stop(false);
    }

    private double multiplier(String setting, double fallback) {
        MiningEventType event = active();

        if (event == null) {
            return 1.0D;
        }

        return Math.max(
                0.0D,
                plugin.getConfig().getDouble(
                        path(event, setting),
                        fallback
                )
        );
    }

    private String path(MiningEventType event, String setting) {
        return "mining-events."
                + event.key()
                + "."
                + setting;
    }

    private void createBossBar(MiningEventType type) {
        if (!plugin.getConfig().getBoolean(
                "mining-events.bossbar.enabled",
                true
        )) {
            return;
        }

        bossBar = Bukkit.createBossBar(
                "",
                bossBarColor(type),
                bossBarStyle()
        );

        bossBar.setVisible(true);
    }

    private void updateBossBar() {
        MiningEventType event = active();

        if (event == null) {
            removeBossBar();
            return;
        }

        if (bossBar == null) {
            createBossBar(event);
        }

        if (bossBar == null) {
            return;
        }

        syncPlayers();

        long remaining = remainingSeconds();
        long total = totalSeconds();

        double progress = total <= 0L
                ? 0.0D
                : Math.max(
                        0.0D,
                        Math.min(1.0D, remaining / (double) total)
                );

        String configuredTitle = plugin.getConfig().getString(
                "mining-events.bossbar.title",
                "&6&lMINING EVENT &8» &f{event} &8- &f{time}"
        );

        String title = configuredTitle
                .replace("{event}", display(event))
                .replace("{event_key}", event.key())
                .replace("{time}", compactDuration(remaining))
                .replace(
                        "{hours}",
                        String.format(Locale.ROOT, "%02d", remaining / 3600L)
                )
                .replace(
                        "{minutes}",
                        String.format(
                                Locale.ROOT,
                                "%02d",
                                (remaining % 3600L) / 60L
                        )
                )
                .replace(
                        "{seconds}",
                        String.format(Locale.ROOT, "%02d", remaining % 60L)
                );

        bossBar.setTitle(color(title));
        bossBar.setProgress(progress);
        bossBar.setColor(bossBarColor(event));
        bossBar.setStyle(bossBarStyle());
        bossBar.setVisible(true);
    }

    private void syncPlayers() {
        if (bossBar == null) {
            return;
        }

        Set<UUID> online = new HashSet<>();

        for (Player player : Bukkit.getOnlinePlayers()) {
            online.add(player.getUniqueId());

            if (!bossBar.getPlayers().contains(player)) {
                bossBar.addPlayer(player);
            }
        }

        for (Player player : Set.copyOf(bossBar.getPlayers())) {
            if (!online.contains(player.getUniqueId())) {
                bossBar.removePlayer(player);
            }
        }
    }

    private void removeBossBar() {
        if (bossBar == null) {
            return;
        }

        bossBar.removeAll();
        bossBar.setVisible(false);
        bossBar = null;
    }

    private BarColor bossBarColor(MiningEventType type) {
        String fallback = switch (type) {
            case MINING_RUSH -> "GREEN";
            case EXPERIENCE_FRENZY -> "BLUE";
            case LOOT_SURGE -> "YELLOW";
            case TREASURE_HUNT -> "PURPLE";
            case FORTUNE_FESTIVAL -> "PINK";
        };

        String configured = plugin.getConfig().getString(
                "mining-events.bossbar.colors." + type.key(),
                fallback
        );

        try {
            return BarColor.valueOf(
                    configured.toUpperCase(Locale.ROOT)
            );
        } catch (IllegalArgumentException exception) {
            return BarColor.YELLOW;
        }
    }

    private BarStyle bossBarStyle() {
        String configured = plugin.getConfig().getString(
                "mining-events.bossbar.style",
                "SOLID"
        );

        try {
            return BarStyle.valueOf(
                    configured.toUpperCase(Locale.ROOT)
            );
        } catch (IllegalArgumentException exception) {
            return BarStyle.SOLID;
        }
    }

    private String display(MiningEventType type) {
        String[] parts = type.key().split("-");
        StringBuilder builder = new StringBuilder();

        for (String part : parts) {
            if (part.isBlank()) {
                continue;
            }

            if (!builder.isEmpty()) {
                builder.append(' ');
            }

            builder.append(Character.toUpperCase(part.charAt(0)));

            if (part.length() > 1) {
                builder.append(part.substring(1));
            }
        }

        return builder.toString();
    }

    private String formatDuration(long totalSeconds) {
        long hours = totalSeconds / 3600L;
        long minutes = (totalSeconds % 3600L) / 60L;
        long seconds = totalSeconds % 60L;

        return String.format(
                Locale.ROOT,
                "(%02d) h (%02d) m (%02d) seconds",
                hours,
                minutes,
                seconds
        );
    }

    private String compactDuration(long totalSeconds) {
        long hours = totalSeconds / 3600L;
        long minutes = (totalSeconds % 3600L) / 60L;
        long seconds = totalSeconds % 60L;

        return String.format(
                Locale.ROOT,
                "%02dh %02dm %02ds",
                hours,
                minutes,
                seconds
        );
    }

    private String color(String value) {
        return ChatColor.translateAlternateColorCodes(
                '&',
                value == null ? "" : value
        );
    }
}
