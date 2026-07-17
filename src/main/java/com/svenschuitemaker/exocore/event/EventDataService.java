package com.svenschuitemaker.exocore.event;

import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.logging.Level;

public final class EventDataService {

    public record ActiveEvent(
            String type,
            long startedAtMillis,
            long endAtMillis,
            String startedBy
    ) {
    }

    public record HistoryEntry(
            String family,
            String type,
            String action,
            String actor,
            long timestampMillis,
            long durationSeconds
    ) {
        public String formattedTimestamp() {
            return DateTimeFormatter.ofPattern(
                            "dd-MM-yyyy HH:mm",
                            Locale.ROOT
                    )
                    .withZone(ZoneId.systemDefault())
                    .format(Instant.ofEpochMilli(timestampMillis));
        }
    }

    private static final int MAX_HISTORY = 100;

    private final JavaPlugin plugin;
    private final File file;
    private YamlConfiguration data;

    public EventDataService(JavaPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(
                plugin.getDataFolder(),
                "events-data.yml"
        );
        reload();
    }

    public synchronized void reload() {
        data = YamlConfiguration.loadConfiguration(file);
    }

    public synchronized void saveActive(
            String family,
            String type,
            long startedAtMillis,
            long endAtMillis,
            String startedBy
    ) {
        String base = "active." + family;

        data.set(base + ".type", type);
        data.set(base + ".started-at", startedAtMillis);
        data.set(base + ".end-at", endAtMillis);
        data.set(
                base + ".started-by",
                startedBy == null ? "Unknown" : startedBy
        );

        save();
    }

    public synchronized ActiveEvent active(String family) {
        String base = "active." + family;
        String type = data.getString(base + ".type");

        if (type == null || type.isBlank()) {
            return null;
        }

        return new ActiveEvent(
                type,
                data.getLong(base + ".started-at"),
                data.getLong(base + ".end-at"),
                data.getString(base + ".started-by", "Unknown")
        );
    }

    public synchronized void clearActive(String family) {
        data.set("active." + family, null);
        save();
    }

    public synchronized void addHistory(
            String family,
            String type,
            String action,
            String actor,
            long timestampMillis,
            long durationSeconds
    ) {
        List<HistoryEntry> history =
                new ArrayList<>(history());

        history.add(
                0,
                new HistoryEntry(
                        family,
                        type,
                        action,
                        actor == null ? "Unknown" : actor,
                        timestampMillis,
                        Math.max(0L, durationSeconds)
                )
        );

        if (history.size() > MAX_HISTORY) {
            history = new ArrayList<>(
                    history.subList(0, MAX_HISTORY)
            );
        }

        List<String> serialized = new ArrayList<>();

        for (HistoryEntry entry : history) {
            serialized.add(
                    entry.family()
                            + "|"
                            + entry.type()
                            + "|"
                            + entry.action()
                            + "|"
                            + entry.actor().replace("|", "/")
                            + "|"
                            + entry.timestampMillis()
                            + "|"
                            + entry.durationSeconds()
            );
        }

        data.set("history", serialized);
        save();
    }

    public synchronized List<HistoryEntry> history() {
        List<HistoryEntry> entries = new ArrayList<>();

        for (String value : data.getStringList("history")) {
            String[] parts = value.split("\\|", 6);

            if (parts.length != 6) {
                continue;
            }

            try {
                entries.add(
                        new HistoryEntry(
                                parts[0],
                                parts[1],
                                parts[2],
                                parts[3],
                                Long.parseLong(parts[4]),
                                Long.parseLong(parts[5])
                        )
                );
            } catch (NumberFormatException ignored) {
            }
        }

        return Collections.unmodifiableList(entries);
    }

    private void save() {
        try {
            File parent = file.getParentFile();

            if (parent != null && !parent.exists()) {
                parent.mkdirs();
            }

            data.save(file);
        } catch (IOException exception) {
            plugin.getLogger().log(
                    Level.SEVERE,
                    "Could not save events-data.yml.",
                    exception
            );
        }
    }
}
