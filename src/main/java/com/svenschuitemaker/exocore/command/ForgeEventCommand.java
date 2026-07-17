package com.svenschuitemaker.exocore.command;

import com.svenschuitemaker.exocore.enchant.ForgeEventService;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

public final class ForgeEventCommand implements CommandExecutor, TabCompleter {

    private final ForgeEventService service;

    public ForgeEventCommand(ForgeEventService service) {
        this.service = service;
    }

    @Override
    public boolean onCommand(
            CommandSender sender,
            Command command,
            String label,
            String[] args
    ) {
        if (args.length == 0) {
            sendUsage(sender);
            return true;
        }

        if (args[0].equalsIgnoreCase("stop")) {
            service.stop(true);
            sender.sendMessage(
                    ChatColor.GREEN + "Forge event stopped."
            );
            return true;
        }

        if (args[0].equalsIgnoreCase("status")) {
            ForgeEventService.ForgeEventType event = service.active();

            if (event == null) {
                sender.sendMessage(
                        ChatColor.GRAY + "No active Forge Event."
                );
                return true;
            }

            sender.sendMessage(
                    ChatColor.LIGHT_PURPLE
                            + "Active: "
                            + ChatColor.WHITE
                            + event.key()
                            + ChatColor.GRAY
                            + " "
                            + service.formattedRemainingTime()
            );
            return true;
        }

        if (args[0].equalsIgnoreCase("start")
                && args.length >= 2) {

            ForgeEventService.ForgeEventType type =
                    ForgeEventService.ForgeEventType.parse(args[1]);

            if (type == null) {
                sender.sendMessage(
                        ChatColor.RED + "Unknown event."
                );
                return true;
            }

            long ticks = parseDurationTicks(
                    args.length >= 3 ? args[2] : "15m"
            );

            if (ticks <= 0L) {
                sender.sendMessage(
                        ChatColor.RED
                                + "Use a duration such as 15m, 1h or 300s."
                );
                return true;
            }

            service.start(type, ticks, sender.getName());
            return true;
        }

        sendUsage(sender);
        return true;
    }

    private long parseDurationTicks(String value) {
        if (value == null || value.isBlank()) {
            return 0L;
        }

        try {
            String normalized = value
                    .trim()
                    .toLowerCase(Locale.ROOT);

            char unit = normalized.charAt(normalized.length() - 1);
            boolean hasUnit = !Character.isDigit(unit);

            String numericPart = hasUnit
                    ? normalized.substring(0, normalized.length() - 1)
                    : normalized;

            long amount = Long.parseLong(numericPart);

            if (amount <= 0L) {
                return 0L;
            }

            long seconds = hasUnit
                    ? switch (unit) {
                        case 's' -> amount;
                        case 'm' -> amount * 60L;
                        case 'h' -> amount * 3600L;
                        default -> 0L;
                    }
                    : amount;

            if (seconds <= 0L || seconds > Long.MAX_VALUE / 20L) {
                return 0L;
            }

            return seconds * 20L;
        } catch (NumberFormatException exception) {
            return 0L;
        }
    }

    private void sendUsage(CommandSender sender) {
        sender.sendMessage(
                ChatColor.LIGHT_PURPLE
                        + "/forgeevent start <event> [duration]"
        );
        sender.sendMessage(
                ChatColor.LIGHT_PURPLE
                        + "/forgeevent stop | status"
        );
    }

    @Override
    public List<String> onTabComplete(
            CommandSender sender,
            Command command,
            String alias,
            String[] args
    ) {
        if (args.length == 1) {
            String input = args[0].toLowerCase(Locale.ROOT);

            return List.of("start", "stop", "status")
                    .stream()
                    .filter(value -> value.startsWith(input))
                    .toList();
        }

        if (args.length == 2
                && args[0].equalsIgnoreCase("start")) {

            String input = args[1].toLowerCase(Locale.ROOT);

            return Arrays.stream(
                            ForgeEventService.ForgeEventType.values()
                    )
                    .map(ForgeEventService.ForgeEventType::key)
                    .filter(value -> value.startsWith(input))
                    .toList();
        }

        if (args.length == 3
                && args[0].equalsIgnoreCase("start")) {

            return List.of("15m", "30m", "1h");
        }

        return List.of();
    }
}
