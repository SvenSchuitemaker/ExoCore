package com.svenschuitemaker.exocore.ship;

import com.svenschuitemaker.exocore.database.DatabaseManager;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;

public final class ShipService {

    private final JavaPlugin plugin;
    private final DatabaseManager databaseManager;
    private final Map<UUID, ShipLocation> cache = new ConcurrentHashMap<>();

    public ShipService(JavaPlugin plugin, DatabaseManager databaseManager) {
        this.plugin = plugin;
        this.databaseManager = databaseManager;
    }

    public Location getOrCreateShip(Player player) {
        ShipLocation ship = cache.computeIfAbsent(player.getUniqueId(), uuid -> loadOrCreate(uuid));
        World world = Bukkit.getWorld(plugin.getConfig().getString("worlds.ship-world", "exocore_ships"));
        if (world == null) {
            throw new IllegalStateException("Ship world is not loaded.");
        }
        return new Location(world, ship.x() + 0.5, ship.y() + 2.0, ship.z() + 0.5, 0.0f, 0.0f);
    }

    public boolean isInsideOwnShip(Player player, Location location) {
        String shipWorld = plugin.getConfig().getString("worlds.ship-world", "exocore_ships");
        if (location.getWorld() == null || !location.getWorld().getName().equals(shipWorld)) {
            return true;
        }

        ShipLocation ship = cache.computeIfAbsent(player.getUniqueId(), this::loadOrCreate);
        int spacing = plugin.getConfig().getInt("worlds.ship-spacing", 3000);
        int radius = Math.max(32, spacing / 2 - 16);
        return Math.abs(location.getBlockX() - ship.x()) <= radius
                && Math.abs(location.getBlockZ() - ship.z()) <= radius;
    }

    private ShipLocation loadOrCreate(UUID uuid) {
        ShipLocation existing = load(uuid);
        if (existing != null) {
            return existing;
        }

        int y = plugin.getConfig().getInt("worlds.ship-y", 120);
        try (Connection connection = databaseManager.getConnection()) {
            connection.setAutoCommit(false);
            int temporaryX = 0;
            int temporaryZ = 0;
            try (PreparedStatement insert = connection.prepareStatement(
                    "INSERT INTO exocore_ships (uuid, center_x, center_y, center_z) VALUES (?, ?, ?, ?)",
                    Statement.RETURN_GENERATED_KEYS)) {
                insert.setString(1, uuid.toString());
                insert.setInt(2, temporaryX);
                insert.setInt(3, y);
                insert.setInt(4, temporaryZ);
                insert.executeUpdate();
                try (ResultSet keys = insert.getGeneratedKeys()) {
                    if (!keys.next()) {
                        throw new SQLException("No ship index was generated.");
                    }
                    int index = keys.getInt(1);
                    int spacing = plugin.getConfig().getInt("worlds.ship-spacing", 3000);
                    int gridX = (index - 1) % 1000;
                    int gridZ = (index - 1) / 1000;
                    int x = gridX * spacing;
                    int z = gridZ * spacing;

                    try (PreparedStatement update = connection.prepareStatement(
                            "UPDATE exocore_ships SET center_x=?, center_z=? WHERE uuid=?")) {
                        update.setInt(1, x);
                        update.setInt(2, z);
                        update.setString(3, uuid.toString());
                        update.executeUpdate();
                    }
                    connection.commit();
                    ShipLocation created = new ShipLocation(index, x, y, z);
                    buildStarterShip(created);
                    return created;
                }
            } catch (SQLException exception) {
                connection.rollback();
                throw exception;
            }
        } catch (SQLException exception) {
            plugin.getLogger().log(Level.SEVERE, "Could not create ship for " + uuid, exception);
            throw new IllegalStateException("Could not create ship.", exception);
        }
    }

    private ShipLocation load(UUID uuid) {
        try (Connection connection = databaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT ship_index, center_x, center_y, center_z FROM exocore_ships WHERE uuid=?")) {
            statement.setString(1, uuid.toString());
            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return new ShipLocation(
                            resultSet.getInt("ship_index"),
                            resultSet.getInt("center_x"),
                            resultSet.getInt("center_y"),
                            resultSet.getInt("center_z")
                    );
                }
            }
        } catch (SQLException exception) {
            plugin.getLogger().log(Level.SEVERE, "Could not load ship for " + uuid, exception);
        }
        return null;
    }

    private void buildStarterShip(ShipLocation ship) {
        World world = Bukkit.getWorld(plugin.getConfig().getString("worlds.ship-world", "exocore_ships"));
        if (world == null) {
            return;
        }

        for (int x = -6; x <= 6; x++) {
            for (int z = -6; z <= 6; z++) {
                int distance = Math.abs(x) + Math.abs(z);
                if (distance <= 10) {
                    world.getBlockAt(ship.x() + x, ship.y(), ship.z() + z).setType(Material.POLISHED_DEEPSLATE, false);
                    if (distance == 10) {
                        world.getBlockAt(ship.x() + x, ship.y() + 1, ship.z() + z).setType(Material.IRON_BARS, false);
                    }
                }
            }
        }
        world.getBlockAt(ship.x(), ship.y() + 1, ship.z()).setType(Material.LODESTONE, false);
        world.getBlockAt(ship.x() + 2, ship.y() + 1, ship.z()).setType(Material.CHEST, false);
        world.getBlockAt(ship.x() - 2, ship.y() + 1, ship.z()).setType(Material.CRAFTING_TABLE, false);
        world.getBlockAt(ship.x(), ship.y() + 1, ship.z() + 3).setType(Material.SEA_LANTERN, false);
    }
}
