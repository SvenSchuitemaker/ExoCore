package com.svenschuitemaker.exocore.enchant;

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

public final class ForgeEventService {

    public enum ForgeEventType {
        ENCHANTMENT_SURGE("enchantment-surge"),
        POWERUP_RUSH("powerup-rush"),
        DUST_STORM("dust-storm"),
        MYTHIC_WINDOW("mythic-window");

        private final String key;

        ForgeEventType(String key) {
            this.key = key;
        }

        public String key() {
            return key;
        }

        public static ForgeEventType parse(String value) {
            if (value == null) {
                return null;
            }

            for (ForgeEventType type : values()) {
                if (type.key.equalsIgnoreCase(value)) {
                    return type;
                }
            }

            return null;
        }
    }

    private final ExoCorePlugin plugin;
    private final EventDataService eventDataService;

    private ForgeEventType active;
    private long startedAtMillis;
    private long endAtMillis;

    private BukkitTask stopTask;
    private BukkitTask bossBarTask;
    private BossBar bossBar;

    public ForgeEventService(
            ExoCorePlugin plugin,
            EventDataService eventDataService
    ) {
        this.plugin = plugin;
        this.eventDataService = eventDataService;
    }

    public void start(ForgeEventType type, long durationTicks) {
        start(type, durationTicks, "System");
    }

    public void start(
            ForgeEventType type,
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
                "forge",
                type.key(),
                startedAtMillis,
                endAtMillis,
                startedBy
        );
        eventDataService.addHistory(
                "forge",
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
                        "&d&lFORGE EVENT &8» &f"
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

        ForgeEventType previous = active;

        active = null;
        startedAtMillis = 0L;
        endAtMillis = 0L;

        removeBossBar();
        eventDataService.clearActive("forge");

        if (previous != null) {
            eventDataService.addHistory(
                    "forge",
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
                            "&d&lFORGE EVENT &8» &7"
                                    + display(previous)
                                    + " has ended."
                    )
            );
        }
    }

    public ForgeEventType active() {
        if (active != null && System.currentTimeMillis() >= endAtMillis) {
            stop(false);
        }

        return active;
    }

    public boolean is(ForgeEventType type) {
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

    public double successBonus() {
        double eventBonus = is(ForgeEventType.ENCHANTMENT_SURGE)
                ? plugin.getConfig().getDouble(
                        "forge-events.enchantment-surge.success-bonus",
                        10.0D
                )
                : 0.0D;

        return eventBonus
                + plugin.getConfig().getDouble(
                        "global-modifiers.forge-success-bonus",
                        0.0D
                );
    }

    public double powerupMultiplier() {
        return is(ForgeEventType.POWERUP_RUSH)
                ? plugin.getConfig().getDouble(
                        "forge-events.powerup-rush.chance-multiplier",
                        2.0D
                )
                : 1.0D;
    }

    public double dustMultiplier() {
        return is(ForgeEventType.DUST_STORM)
                ? plugin.getConfig().getDouble(
                        "forge-events.dust-storm.bonus-multiplier",
                        1.5D
                )
                : 1.0D;
    }

    public double highRarityMultiplier() {
        return is(ForgeEventType.MYTHIC_WINDOW)
                ? plugin.getConfig().getDouble(
                        "forge-events.mythic-window.high-rarity-weight-multiplier",
                        3.0D
                )
                : 1.0D;
    }

    public void restore() {
        EventDataService.ActiveEvent saved =
                eventDataService.active("forge");

        if (saved == null) {
            return;
        }

        ForgeEventType type = ForgeEventType.parse(saved.type());
        long remainingMillis = saved.endAtMillis()
                - System.currentTimeMillis();

        if (type == null || remainingMillis <= 0L) {
            eventDataService.clearActive("forge");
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

    private void createBossBar(ForgeEventType type) {
        if (!plugin.getConfig().getBoolean(
                "forge-events.bossbar.enabled",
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
        ForgeEventType event = active();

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

        syncBossBarPlayers();

        long remaining = remainingSeconds();
        long total = totalSeconds();

        double progress = total <= 0L
                ? 0.0D
                : Math.max(
                        0.0D,
                        Math.min(1.0D, remaining / (double) total)
                );

        String configuredTitle = plugin.getConfig().getString(
                "forge-events.bossbar.title",
                "&d&lFORGE EVENT &8» &f{event} &8- &f{time}"
        );

        String title = configuredTitle
                .replace("{event}", display(event))
                .replace("{event_key}", event.key())
                .replace("{time}", formatCompactDuration(remaining))
                .replace(
                        "{hours}",
                        String.format(
                                Locale.ROOT,
                                "%02d",
                                remaining / 3600L
                        )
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
                        String.format(
                                Locale.ROOT,
                                "%02d",
                                remaining % 60L
                        )
                );

        bossBar.setTitle(color(title));
        bossBar.setProgress(progress);
        bossBar.setColor(bossBarColor(event));
        bossBar.setStyle(bossBarStyle());
        bossBar.setVisible(true);
    }

    private void syncBossBarPlayers() {
        if (bossBar == null) {
            return;
        }

        Set<UUID> onlineIds = new HashSet<>();

        for (Player player : Bukkit.getOnlinePlayers()) {
            onlineIds.add(player.getUniqueId());

            if (!bossBar.getPlayers().contains(player)) {
                bossBar.addPlayer(player);
            }
        }

        for (Player player : Set.copyOf(bossBar.getPlayers())) {
            if (!onlineIds.contains(player.getUniqueId())) {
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

    private BarColor bossBarColor(ForgeEventType type) {
        String fallback = switch (type) {
            case ENCHANTMENT_SURGE -> "PURPLE";
            case POWERUP_RUSH -> "BLUE";
            case DUST_STORM -> "YELLOW";
            case MYTHIC_WINDOW -> "PINK";
        };

        String configured = plugin.getConfig().getString(
                "forge-events.bossbar.colors." + type.key(),
                fallback
        );

        try {
            return BarColor.valueOf(
                    configured.toUpperCase(Locale.ROOT)
            );
        } catch (IllegalArgumentException exception) {
            return BarColor.PURPLE;
        }
    }

    private BarStyle bossBarStyle() {
        String configured = plugin.getConfig().getString(
                "forge-events.bossbar.style",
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

    private String display(ForgeEventType type) {
        String[] parts = type.key().split("-");
        StringBuilder builder = new StringBuilder();

        for (String part : parts) {
            if (part.isBlank()) {
                continue;
            }

            builder.append(
                    Character.toUpperCase(part.charAt(0))
            );

            if (part.length() > 1) {
                builder.append(part.substring(1));
            }

            builder.append(' ');
        }

        return builder.toString().trim();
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

    private String formatCompactDuration(long totalSeconds) {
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
