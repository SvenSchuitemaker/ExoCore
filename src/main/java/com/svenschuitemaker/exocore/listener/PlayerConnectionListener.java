package com.svenschuitemaker.exocore.listener;

import com.svenschuitemaker.exocore.player.ProfileService;
import com.svenschuitemaker.exocore.ship.ShipService;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

public final class PlayerConnectionListener implements Listener {
    private final ProfileService profileService;
    private final ShipService shipService;

    public PlayerConnectionListener(ProfileService profileService, ShipService shipService) {
        this.profileService = profileService;
        this.shipService = shipService;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        profileService.load(event.getPlayer());
        shipService.getOrCreateShip(event.getPlayer());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        profileService.unload(event.getPlayer());
    }
}
