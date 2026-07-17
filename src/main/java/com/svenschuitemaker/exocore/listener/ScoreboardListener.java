package com.svenschuitemaker.exocore.listener;

import com.svenschuitemaker.exocore.scoreboard.ScoreboardService;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.java.JavaPlugin;

public final class ScoreboardListener implements Listener {

    private final JavaPlugin plugin;
    private final ScoreboardService scoreboardService;

    public ScoreboardListener(
            JavaPlugin plugin,
            ScoreboardService scoreboardService
    ) {
        this.plugin = plugin;
        this.scoreboardService = scoreboardService;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        plugin.getServer().getScheduler().runTask(
                plugin,
                () -> scoreboardService.show(event.getPlayer())
        );
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        scoreboardService.remove(event.getPlayer());
    }
}
