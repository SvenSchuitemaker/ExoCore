package com.svenschuitemaker.exocore.enchant;

import com.svenschuitemaker.exocore.ExoCorePlugin;
import com.svenschuitemaker.exocore.config.ConfigManager;

import com.svenschuitemaker.exocore.pickaxe.PickaxeService;
import com.svenschuitemaker.exocore.equipment.EquipmentService;
import com.svenschuitemaker.exocore.equipment.EquipmentEnchantment;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.Item;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.TextDisplay;
import org.bukkit.entity.Player;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Slime;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Locale;
import java.util.UUID;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

public final class EnchantmentPitService {

        private final ExoCorePlugin plugin;
        private final PickaxeService pickaxeService;
        private final EquipmentService equipmentService;
        private final EnchantmentItemService enchantmentItemService;
        private final ForgeEventService forgeEventService;
        private final Map<UUID, PitSession> sessions = new HashMap<>();
        private final Map<UUID, OptionReference> optionEntities = new HashMap<>();
        private final Map<String, TextDisplay> forgeNameTags = new HashMap<>();

        public EnchantmentPitService(
                        ExoCorePlugin plugin,
                        PickaxeService pickaxeService,
                        EquipmentService equipmentService,
                        EnchantmentItemService enchantmentItemService,
                        ForgeEventService forgeEventService) {
                this.plugin = plugin;
                this.pickaxeService = pickaxeService;
                this.equipmentService = equipmentService;
                this.enchantmentItemService = enchantmentItemService;
                this.forgeEventService = forgeEventService;
                refreshForgeNameTags();
        }

        public boolean isConfigured() {
                return !getForgeLocations().isEmpty();
        }

        /**
         * Backwards-compatible setter. New commands use setForgeLocation.
         */
        public void setBookLocation(Location location) {
                setForgeLocation("default", location);
        }

        public boolean setForgeLocation(String forgeName, Location location) {
                String id = normalizeForgeId(forgeName);
                if (id == null || location == null || location.getWorld() == null) {
                        return false;
                }

                String base = "enchantment-pit.forges." + id + ".";
                plugin.getConfigManager().setAndSave(
                                ConfigManager.ENCHANTING,
                                base + "world",
                                location.getWorld().getName());
                plugin.getConfigManager().setAndSave(
                                ConfigManager.ENCHANTING,
                                base + "x",
                                location.getX());
                plugin.getConfigManager().setAndSave(
                                ConfigManager.ENCHANTING,
                                base + "y",
                                location.getY());
                plugin.getConfigManager().setAndSave(
                                ConfigManager.ENCHANTING,
                                base + "z",
                                location.getZ());
                plugin.getConfigManager().setAndSave(
                                ConfigManager.ENCHANTING,
                                base + "yaw",
                                location.getYaw());
                plugin.getConfigManager().setAndSave(
                                ConfigManager.ENCHANTING,
                                base + "pitch",
                                location.getPitch());

                refreshForgeNameTags();
                return true;
        }

        public boolean deleteForge(String forgeName) {
                String id = normalizeForgeId(forgeName);
                if (id == null || getForgeLocation(id) == null) {
                        return false;
                }

                plugin.getConfigManager().setAndSave(
                                ConfigManager.ENCHANTING,
                                "enchantment-pit.forges." + id,
                                null);
                refreshForgeNameTags();
                return true;
        }

        public Set<String> getForgeIds() {
                return getForgeLocations().keySet();
        }

        public Map<String, Location> getForgeLocations() {
                Map<String, Location> locations = new LinkedHashMap<>();
                ConfigurationSection section = plugin.getConfig().getConfigurationSection(
                                "enchantment-pit.forges");

                if (section != null) {
                        for (String id : section.getKeys(false)) {
                                Location location = readLocation(
                                                "enchantment-pit.forges." + id + ".");
                                if (location != null) {
                                        locations.put(id, location);
                                }
                        }
                }

                // Backwards compatibility for servers that still have book-location.
                if (locations.isEmpty()
                                && plugin.getConfig().getBoolean(
                                                "enchantment-pit.book-location.is-set",
                                                false)) {
                        Location legacy = readLocation(
                                        "enchantment-pit.book-location.");
                        if (legacy != null) {
                                locations.put("default", legacy);
                        }
                }

                return locations;
        }

        public Location getForgeLocation(String forgeName) {
                String id = normalizeForgeId(forgeName);
                if (id == null) {
                        return null;
                }

                Location location = getForgeLocations().get(id);
                return location == null ? null : location.clone();
        }

        /**
         * Backwards-compatible getter. Returns the default forge or the first forge.
         */
        public Location getBookLocation() {
                Map<String, Location> locations = getForgeLocations();
                Location defaultForge = locations.get("default");
                if (defaultForge != null) {
                        return defaultForge.clone();
                }
                return locations.values().stream()
                                .findFirst()
                                .map(Location::clone)
                                .orElse(null);
        }

        public void refreshForgeNameTags() {
                removeForgeNameTags();

                for (Map.Entry<String, Location> entry : getForgeLocations().entrySet()) {
                        Location forgeLocation = entry.getValue();
                        if (forgeLocation.getWorld() == null) {
                                continue;
                        }

                        Location nameLocation = forgeLocation.clone().add(0.0D, 5.0D, 0.0D);
                        TextDisplay tag = nameLocation.getWorld().spawn(
                                        nameLocation,
                                        TextDisplay.class,
                                        display -> {
                                                display.setText(color("&d&lEnchantment Forge"));
                                                display.setBillboard(Display.Billboard.CENTER);
                                                display.setAlignment(TextDisplay.TextAlignment.CENTER);
                                                display.setShadowed(true);
                                                display.setSeeThrough(false);
                                                display.setDefaultBackground(false);
                                                display.setPersistent(false);
                                                display.setInvulnerable(true);
                                                display.setGravity(false);
                                                display.setViewRange(48.0F);
                                                display.setLineWidth(200);
                                        });
                        forgeNameTags.put(entry.getKey(), tag);
                }
        }

        private void removeForgeNameTags() {
                for (TextDisplay display : forgeNameTags.values()) {
                        if (display != null && display.isValid()) {
                                display.remove();
                        }
                }
                forgeNameTags.clear();
        }

        public boolean isInsideActivationRadius(Location location) {
                return findNearestForge(location, true) != null;
        }

        public boolean isInsideSessionForge(Player player, Location location) {
                PitSession session = sessions.get(player.getUniqueId());
                if (session == null || location == null) {
                        return false;
                }

                Location forgeLocation = session.forgeLocation();
                if (forgeLocation.getWorld() != location.getWorld()) {
                        return false;
                }

                double radius = activationRadius();
                return location.distanceSquared(forgeLocation) <= radius * radius;
        }

        private ForgeReference findNearestForge(Location location, boolean requireInsideRadius) {
                if (location == null || location.getWorld() == null) {
                        return null;
                }

                double maximumDistanceSquared = activationRadius() * activationRadius();
                ForgeReference nearest = null;
                double nearestDistanceSquared = Double.MAX_VALUE;

                for (Map.Entry<String, Location> entry : getForgeLocations().entrySet()) {
                        Location forgeLocation = entry.getValue();
                        if (forgeLocation.getWorld() != location.getWorld()) {
                                continue;
                        }

                        double distanceSquared = location.distanceSquared(forgeLocation);
                        if (requireInsideRadius && distanceSquared > maximumDistanceSquared) {
                                continue;
                        }

                        if (distanceSquared < nearestDistanceSquared) {
                                nearestDistanceSquared = distanceSquared;
                                nearest = new ForgeReference(
                                                entry.getKey(),
                                                forgeLocation.clone());
                        }
                }

                return nearest;
        }

        private double activationRadius() {
                return Math.max(
                                1.0D,
                                plugin.getConfig().getDouble(
                                                "enchantment-pit.activation-radius",
                                                3.5D));
        }

        private Location readLocation(String base) {
                String worldName = plugin.getConfig().getString(base + "world");
                if (worldName == null || worldName.isBlank()) {
                        return null;
                }

                World world = plugin.getServer().getWorld(worldName);
                if (world == null) {
                        return null;
                }

                return new Location(
                                world,
                                plugin.getConfig().getDouble(base + "x"),
                                plugin.getConfig().getDouble(base + "y"),
                                plugin.getConfig().getDouble(base + "z"),
                                (float) plugin.getConfig().getDouble(base + "yaw"),
                                (float) plugin.getConfig().getDouble(base + "pitch"));
        }

        private String normalizeForgeId(String value) {
                if (value == null) {
                        return null;
                }

                String normalized = value.trim()
                                .toLowerCase(Locale.ROOT)
                                .replaceAll("[^a-z0-9_-]", "-")
                                .replaceAll("-{2,}", "-");

                while (normalized.startsWith("-")) {
                        normalized = normalized.substring(1);
                }
                while (normalized.endsWith("-")) {
                        normalized = normalized.substring(0, normalized.length() - 1);
                }

                return normalized.isBlank() ? null : normalized;
        }

        public boolean hasActiveSession(Player player) {
                return sessions.containsKey(player.getUniqueId());
        }

        public boolean tryApplyEnchantmentDust(
                        Player player,
                        Item droppedItem,
                        int percentagePerDust,
                        int droppedAmount) {
                PitSession session = sessions.get(player.getUniqueId());
                if (session == null) {
                        return false;
                }

                if (session.selected() || session.options().isEmpty()) {
                        return false;
                }

                int percentage = Math.max(1, percentagePerDust);
                int amount = Math.max(1, droppedAmount);
                int maximumBonus = Math.max(
                                1,
                                plugin.getConfig().getInt(
                                                "enchantment-dust.maximum-total-bonus",
                                                100));
                int remainingCapacity = maximumBonus - session.dustBonus();

                if (remainingCapacity <= 0) {
                        return false;
                }

                int dustToConsume = Math.min(
                                amount,
                                Math.max(1, (int) Math.ceil((double) remainingCapacity / percentage)));
                long requestedLong = (long) percentage * dustToConsume;
                int appliedBonus = (int) Math.min(
                                remainingCapacity,
                                Math.min(Integer.MAX_VALUE, requestedLong));

                if (appliedBonus <= 0) {
                        return false;
                }

                ItemStack originalStack = droppedItem.getItemStack().clone();
                droppedItem.remove();

                int unusedAmount = amount - dustToConsume;
                if (unusedAmount > 0) {
                        ItemStack unusedDust = originalStack.clone();
                        unusedDust.setAmount(unusedAmount);
                        Map<Integer, ItemStack> leftovers = player.getInventory().addItem(unusedDust);
                        for (ItemStack leftover : leftovers.values()) {
                                Item returned = player.getWorld().dropItem(
                                                player.getLocation(),
                                                leftover);
                                returned.setOwner(player.getUniqueId());
                                returned.setPickupDelay(0);
                        }
                }

                session.setDustBonus(session.dustBonus() + appliedBonus);
                refreshVisibleSuccessRates(session);

                Location center = getChoiceCenter(session);
                if (center == null) {
                        center = player.getLocation();
                }

                player.spawnParticle(
                                Particle.ENCHANT,
                                center,
                                45,
                                0.75D,
                                0.45D,
                                0.75D,
                                0.08D);
                player.spawnParticle(
                                Particle.GLOW,
                                center,
                                24,
                                0.55D,
                                0.35D,
                                0.55D,
                                0.04D);
                player.playSound(
                                center,
                                Sound.BLOCK_ENCHANTMENT_TABLE_USE,
                                1.0F,
                                1.45F);
                player.sendTitle(
                                color("&d&lENCHANTMENT DUST"),
                                color("&a+" + appliedBonus + "% &7success rate &8(&a+"
                                                + session.dustBonus() + "% total&8)"),
                                5,
                                45,
                                10);
                return true;
        }

        public boolean tryAcceptDroppedPickaxe(
                        Player player,
                        Item droppedItem) {
                ItemStack droppedStack = droppedItem.getItemStack();

                ForgeReference forge = findNearestForge(
                                droppedItem.getLocation(),
                                true);
                if (!isConfigured() || forge == null) {
                        return false;
                }

                if (!isEnchantable(droppedStack)) {
                        return false;
                }

                if (hasActiveSession(player)) {
                        return false;
                }

                if (!isReadyToEnchant(droppedStack)) {
                        return false;
                }

                ItemStack storedPickaxe = droppedStack.clone();
                storedPickaxe.setAmount(1);

                Location start = droppedItem
                                .getLocation()
                                .clone()
                                .add(0.0D, 0.15D, 0.0D);

                droppedItem.remove();

                ItemDisplay display = start.getWorld().spawn(
                                start,
                                ItemDisplay.class,
                                entity -> {
                                        entity.setItemStack(storedPickaxe.clone());
                                        entity.setPersistent(false);
                                        entity.setInvulnerable(true);
                                        entity.setGravity(false);
                                        entity.setBillboard(
                                                        org.bukkit.entity.Display.Billboard.FIXED);
                                        entity.setTeleportDuration(animationStepTicks());
                                        entity.setInterpolationDelay(0);
                                        entity.setInterpolationDuration(animationStepTicks());
                                });

                makePrivate(player, display);

                PitSession session = new PitSession(
                                player.getUniqueId(),
                                storedPickaxe,
                                display,
                                forge.id(),
                                forge.location());
                sessions.put(player.getUniqueId(), session);

                startAbsorbAnimation(player, session, start);
                return true;
        }

        private void startAbsorbAnimation(
                        Player player,
                        PitSession session,
                        Location start) {
                Location forgeLocation = session.forgeLocation();
                if (forgeLocation.getWorld() == null) {
                        cancelSession(player, true);
                        return;
                }

                Location target = forgeLocation.clone().add(0.0D, 1.25D, 0.0D);
                int duration = Math.max(
                                10,
                                plugin.getConfig().getInt(
                                                "enchantment-pit.absorb-duration-ticks",
                                                30));

                player.playSound(
                                start,
                                Sound.BLOCK_ENCHANTMENT_TABLE_USE,
                                1.0F,
                                0.8F);

                int stepTicks = animationStepTicks();
                int particleInterval = particleIntervalTicks();

                BukkitTask task = new BukkitRunnable() {
                        private int tick;

                        @Override
                        public void run() {
                                if (!isSessionValid(player, session)) {
                                        cancelSession(player, true);
                                        cancel();
                                        return;
                                }

                                double progress = Math.min(
                                                1.0D,
                                                (double) tick / (double) duration);
                                double eased = 1.0D - Math.pow(1.0D - progress, 3.0D);

                                Location current = start.clone().add(
                                                (target.getX() - start.getX()) * eased,
                                                (target.getY() - start.getY()) * eased,
                                                (target.getZ() - start.getZ()) * eased);

                                current.setYaw((float) ((tick * 18.0D) % 360.0D));
                                session.display().teleport(current);

                                if (tick % particleInterval == 0) {
                                        player.spawnParticle(
                                                        Particle.ENCHANT,
                                                        current,
                                                        3,
                                                        0.14D,
                                                        0.14D,
                                                        0.14D,
                                                        0.0D);
                                }

                                if (progress >= 1.0D) {
                                        cancel();
                                        createChoices(player, session, target);
                                        return;
                                }

                                tick += stepTicks;
                        }
                }.runTaskTimer(plugin, 0L, stepTicks);

                session.setTask(task);
        }

        private void createChoices(
                        Player player,
                        PitSession session,
                        Location center) {
                createChoices(player, session, center, true);
        }

        private void createChoices(
                        Player player,
                        PitSession session,
                        Location center,
                        boolean allowPowerup) {
                removeOptions(session);
                session.setSelected(false);

                List<CustomEnchantment> available = availableEnchantments(session.pickaxe());
                available.removeAll(session.pendingEnchantments());

                if (available.isEmpty()) {
                        cancelSession(player, true);
                        return;
                }

                available = weightedOrder(available);

                int configuredOptionCount = Math.max(
                                1,
                                plugin.getConfig().getInt("enchantment-pit.option-count", 5));
                int optionCount = Math.min(configuredOptionCount, available.size());
                double radius = Math.max(
                                1.5D,
                                plugin.getConfig().getDouble("enchantment-pit.option-radius", 2.8D));
                double height = plugin.getConfig().getDouble("enchantment-pit.option-height", 1.15D);

                EnchantmentPowerup powerup = allowPowerup ? rollPowerup() : null;
                int enchantmentSlots = powerup == null
                                ? optionCount
                                : Math.max(1, optionCount - 1);

                List<PitChoice> choices = new ArrayList<>();
                for (int index = 0; index < enchantmentSlots; index++) {
                        CustomEnchantment enchantment = available.get(index);
                        int currentLevel = enchantmentLevel(session.pickaxe(), enchantment);
                        double rate = effectiveSuccessRate(
                                        session,
                                        enchantment,
                                        currentLevel);
                        choices.add(PitChoice.enchantment(enchantment, rate));
                }
                if (powerup != null) {
                        choices.add(PitChoice.powerup(powerup));
                }
                Collections.shuffle(choices);

                for (int index = 0; index < choices.size(); index++) {
                        PitChoice choice = choices.get(index);
                        double angle = Math.toRadians(-90.0D + index * (360.0D / choices.size()));
                        Location itemLocation = center.clone().add(
                                        Math.cos(angle) * radius,
                                        height,
                                        Math.sin(angle) * radius);

                        ItemDisplay itemDisplay;
                        TextDisplay textDisplay;
                        if (choice.powerup() != null) {
                                itemDisplay = spawnPowerupItem(itemLocation, choice.powerup());
                                textDisplay = spawnPowerupText(itemLocation, choice.powerup());
                        } else {
                                int currentLevel = enchantmentLevel(session.pickaxe(), choice.enchantment());
                                itemDisplay = spawnOptionItem(itemLocation, choice.enchantment());
                                textDisplay = spawnOptionText(
                                                itemLocation,
                                                choice.enchantment(),
                                                currentLevel,
                                                choice.successRate());
                        }
                        Slime hitbox = spawnOptionHitbox(itemLocation);

                        makePrivate(player, itemDisplay);
                        makePrivate(player, textDisplay);
                        makePrivate(player, hitbox);

                        UUID optionId = UUID.randomUUID();
                        PitOption option = new PitOption(
                                        optionId,
                                        choice.enchantment(),
                                        choice.powerup(),
                                        choice.successRate(),
                                        itemDisplay,
                                        textDisplay,
                                        hitbox);
                        session.options().add(option);

                        OptionReference reference = new OptionReference(
                                        player.getUniqueId(),
                                        optionId);
                        optionEntities.put(itemDisplay.getUniqueId(), reference);
                        optionEntities.put(textDisplay.getUniqueId(), reference);
                        optionEntities.put(hitbox.getUniqueId(), reference);
                }

                String subtitle = session.sloppySecondsActive()
                                ? "&7Choose " + (2 - session.pendingEnchantments().size()) + " enchantment(s)"
                                : "&7Hit one of the " + choices.size() + " floating options";
                player.sendTitle(
                                color(activePowerupTitle(session)),
                                color(subtitle),
                                5,
                                60,
                                10);
                player.playSound(center, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1.0F, 1.1F);
                startChoiceHover(player, session, center);
        }

        private ItemDisplay spawnPowerupItem(
                        Location location,
                        EnchantmentPowerup powerup) {
                String path = "enchantment-pit.powerups." + powerup.key() + ".icon";
                org.bukkit.Material icon = org.bukkit.Material.matchMaterial(
                                plugin.getConfig().getString(path, powerup.defaultIcon().name()));
                if (icon == null) {
                        icon = powerup.defaultIcon();
                }
                final org.bukkit.Material finalIcon = icon;
                float scale = (float) Math.max(
                                0.5D,
                                plugin.getConfig().getDouble("enchantment-pit.option-item-scale", 1.8D));
                return location.getWorld().spawn(location, ItemDisplay.class, spawnedDisplay -> {
                        spawnedDisplay.setItemStack(new ItemStack(finalIcon));
                        spawnedDisplay.setPersistent(false);
                        spawnedDisplay.setInvulnerable(true);
                        spawnedDisplay.setGravity(false);
                        spawnedDisplay.setBillboard(Display.Billboard.FIXED);
                        spawnedDisplay.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
                        spawnedDisplay.setViewRange(optionViewRange());
                        spawnedDisplay.setInterpolationDelay(0);
                        spawnedDisplay.setInterpolationDuration(2);
                        spawnedDisplay.setTeleportDuration(2);
                        setDisplayScale(spawnedDisplay, scale);
                });
        }

        private TextDisplay spawnPowerupText(
                        Location itemLocation,
                        EnchantmentPowerup powerup) {
                double yOffset = plugin.getConfig().getDouble(
                                "enchantment-pit.option-text-y-offset",
                                1.35D);
                float textScale = (float) Math.max(
                                0.5D,
                                plugin.getConfig().getDouble("enchantment-pit.option-text-scale", 1.0D));
                Location textLocation = itemLocation.clone().add(0.0D, yOffset, 0.0D);
                String displayName = plugin.getConfig().getString(
                                "enchantment-pit.powerups." + powerup.key() + ".display-name",
                                "&e&l" + powerup.displayName().toUpperCase(java.util.Locale.ROOT));
                String text = color(
                                "&6&lPOWERUP\n"
                                                + displayName
                                                + "\n&7"
                                                + powerup.description());
                return textLocation.getWorld().spawn(textLocation, TextDisplay.class, spawnedDisplay -> {
                        spawnedDisplay.setText(text);
                        spawnedDisplay.setPersistent(false);
                        spawnedDisplay.setInvulnerable(true);
                        spawnedDisplay.setGravity(false);
                        spawnedDisplay.setBillboard(Display.Billboard.CENTER);
                        spawnedDisplay.setViewRange(optionViewRange());
                        spawnedDisplay.setSeeThrough(false);
                        spawnedDisplay.setShadowed(true);
                        spawnedDisplay.setAlignment(TextDisplay.TextAlignment.CENTER);
                        spawnedDisplay.setLineWidth(260);
                        spawnedDisplay.setInterpolationDelay(0);
                        spawnedDisplay.setInterpolationDuration(2);
                        spawnedDisplay.setTeleportDuration(2);
                        setDisplayScale(spawnedDisplay, textScale);
                });
        }

        private ItemDisplay spawnOptionItem(
                        Location location,
                        CustomEnchantment enchantment) {
                float scale = (float) Math.max(
                                0.5D,
                                plugin.getConfig().getDouble(
                                                "enchantment-pit.option-item-scale",
                                                1.8D));

                return location.getWorld().spawn(
                                location,
                                ItemDisplay.class,
                                display -> {
                                        display.setItemStack(
                                                        new ItemStack(enchantment.icon()));
                                        display.setPersistent(false);
                                        display.setInvulnerable(true);
                                        display.setGravity(false);
                                        display.setBillboard(Display.Billboard.FIXED);
                                        display.setItemDisplayTransform(
                                                        ItemDisplay.ItemDisplayTransform.FIXED);
                                        display.setViewRange(optionViewRange());
                                        display.setInterpolationDelay(0);
                                        display.setInterpolationDuration(2);
                                        display.setTeleportDuration(2);

                                        setDisplayScale(display, scale);
                                });
        }

        private TextDisplay spawnOptionText(
                        Location itemLocation,
                        CustomEnchantment enchantment,
                        int currentLevel,
                        double successRate) {
                double yOffset = plugin.getConfig().getDouble(
                                "enchantment-pit.option-text-y-offset",
                                1.35D);
                float textScale = (float) Math.max(
                                0.5D,
                                plugin.getConfig().getDouble(
                                                "enchantment-pit.option-text-scale",
                                                1.0D));

                Location textLocation = itemLocation.clone().add(
                                0.0D,
                                yOffset,
                                0.0D);

                String text = optionText(enchantment, currentLevel, successRate);

                return textLocation.getWorld().spawn(
                                textLocation,
                                TextDisplay.class,
                                display -> {
                                        display.setText(text);
                                        display.setPersistent(false);
                                        display.setInvulnerable(true);
                                        display.setGravity(false);
                                        display.setBillboard(Display.Billboard.CENTER);
                                        display.setViewRange(optionViewRange());
                                        display.setSeeThrough(false);
                                        display.setShadowed(true);
                                        display.setAlignment(TextDisplay.TextAlignment.CENTER);
                                        display.setLineWidth(220);
                                        display.setInterpolationDelay(0);
                                        display.setInterpolationDuration(2);
                                        display.setTeleportDuration(2);

                                        setDisplayScale(display, textScale);
                                });
        }

        private Slime spawnOptionHitbox(Location itemLocation) {
                double yOffset = plugin.getConfig().getDouble(
                                "enchantment-pit.option-hitbox-y-offset",
                                0.65D);
                int hitboxSize = Math.max(
                                1,
                                Math.min(
                                                5,
                                                plugin.getConfig().getInt(
                                                                "enchantment-pit.option-hitbox-size",
                                                                3)));

                Location hitboxLocation = itemLocation.clone().add(
                                0.0D,
                                yOffset,
                                0.0D);

                return hitboxLocation.getWorld().spawn(
                                hitboxLocation,
                                Slime.class,
                                slime -> {
                                        slime.setSize(hitboxSize);
                                        slime.setAI(false);
                                        slime.setGravity(false);
                                        slime.setSilent(true);
                                        slime.setInvisible(true);
                                        slime.setCollidable(false);
                                        slime.setPersistent(false);
                                        slime.setInvulnerable(false);
                                        slime.setRemoveWhenFarAway(false);
                                });
        }

        private void startChoiceHover(
                        Player player,
                        PitSession session,
                        Location center) {
                int stepTicks = animationStepTicks();
                int particleInterval = particleIntervalTicks();

                boolean rotationEnabled = plugin.getConfig().getBoolean(
                                "enchantment-pit.option-rotation.enabled",
                                true);
                double rotationSpeed = plugin.getConfig().getDouble(
                                "enchantment-pit.option-rotation.speed-degrees-per-tick",
                                6.0D);
                boolean bobEnabled = plugin.getConfig().getBoolean(
                                "enchantment-pit.option-rotation.bob-enabled",
                                true);
                double bobHeight = Math.max(
                                0.0D,
                                plugin.getConfig().getDouble(
                                                "enchantment-pit.option-rotation.bob-height",
                                                0.10D));
                double bobSpeed = Math.max(
                                0.01D,
                                plugin.getConfig().getDouble(
                                                "enchantment-pit.option-rotation.bob-speed",
                                                0.12D));

                Map<UUID, Location> originalOptionLocations = new HashMap<>();
                for (PitOption option : session.options()) {
                        originalOptionLocations.put(
                                        option.itemDisplay().getUniqueId(),
                                        option.itemDisplay().getLocation().clone());
                }

                BukkitTask task = new BukkitRunnable() {
                        private int tick;

                        @Override
                        public void run() {
                                if (!isSessionValid(player, session)) {
                                        cancelSession(player, true);
                                        cancel();
                                        return;
                                }

                                if (session.selected()) {
                                        cancel();
                                        return;
                                }

                                double pickaxeBob = Math.sin(tick * 0.14D) * 0.10D;
                                Location pickaxeLocation = center.clone().add(
                                                0.0D,
                                                pickaxeBob,
                                                0.0D);
                                pickaxeLocation.setYaw((float) ((tick * 5.0D) % 360.0D));
                                session.display().teleport(pickaxeLocation);

                                for (int index = 0; index < session.options().size(); index++) {
                                        PitOption option = session.options().get(index);
                                        ItemDisplay itemDisplay = option.itemDisplay();

                                        if (!itemDisplay.isValid()) {
                                                continue;
                                        }

                                        Location originalLocation = originalOptionLocations.get(
                                                        itemDisplay.getUniqueId());
                                        if (originalLocation == null) {
                                                continue;
                                        }

                                        double phaseOffset = index * (
                                                        Math.PI * 2.0D
                                                                        / Math.max(1, session.options().size()));
                                        double optionBob = bobEnabled
                                                        ? Math.sin(tick * bobSpeed + phaseOffset) * bobHeight
                                                        : 0.0D;

                                        Location displayLocation = originalLocation.clone().add(
                                                        0.0D,
                                                        optionBob,
                                                        0.0D);

                                        if (rotationEnabled) {
                                                displayLocation.setYaw((float) (
                                                                (tick * rotationSpeed + index * 45.0D)
                                                                                % 360.0D));
                                        }

                                        itemDisplay.teleport(displayLocation);
                                }

                                if (tick % particleInterval == 0) {
                                        player.spawnParticle(
                                                        Particle.ENCHANT,
                                                        center,
                                                        2,
                                                        0.28D,
                                                        0.16D,
                                                        0.28D,
                                                        0.0D);
                                }

                                if (tick % 40 == 0) {
                                        player.playSound(
                                                        center,
                                                        Sound.BLOCK_ENCHANTMENT_TABLE_USE,
                                                        0.4F,
                                                        1.3F);
                                }

                                tick += stepTicks;
                        }
                }.runTaskTimer(plugin, 0L, stepTicks);

                session.setTask(task);
        }

        public boolean handleOptionHit(
                        Player player,
                        Entity hitEntity) {
                OptionReference reference = optionEntities.get(hitEntity.getUniqueId());
                if (reference == null) {
                        return false;
                }
                if (!reference.ownerId().equals(player.getUniqueId())) {
                        return true;
                }

                PitSession session = sessions.get(player.getUniqueId());
                if (session == null || session.selected()) {
                        return true;
                }

                PitOption selectedOption = session.options().stream()
                                .filter(option -> option.id().equals(reference.optionId()))
                                .findFirst()
                                .orElse(null);
                if (selectedOption == null) {
                        return true;
                }

                Location center = getChoiceCenter(session);
                if (center == null) {
                        cancelSession(player, true);
                        return true;
                }

                if (session.utilityMode() != UtilityMode.NONE && selectedOption.enchantment() != null) {
                        handleUtilitySelection(player, session, selectedOption.enchantment());
                        return true;
                }

                if (selectedOption.powerup() != null) {
                        activatePowerup(player, session, selectedOption, center);
                        return true;
                }

                if (selectedOption.enchantment() == null) {
                        return true;
                }

                if (session.sloppySecondsActive()) {
                        session.pendingEnchantments().add(selectedOption.enchantment());
                        if (session.pendingEnchantments().size() < 2) {
                                removeOption(session, selectedOption);
                                player.sendTitle(
                                                color("&6&lSLOPPY SECONDS"),
                                                color("&7Choose one more enchantment"),
                                                5,
                                                45,
                                                10);
                                player.playSound(center, Sound.BLOCK_NOTE_BLOCK_PLING, 0.8F, 1.4F);
                                return true;
                        }
                }

                Location selectedOrigin = selectedOption.itemDisplay().getLocation().clone();
                session.setSelected(true);
                removeOptions(session);
                startEnchantAnimation(player, session, selectedOption, selectedOrigin);
                return true;
        }

        private void activatePowerup(
                        Player player,
                        PitSession session,
                        PitOption selectedPowerupOption,
                        Location center) {
                EnchantmentPowerup powerup = selectedPowerupOption.powerup();
                if (powerup == null) {
                        return;
                }

                session.setSelected(false);
                player.spawnParticle(Particle.TOTEM_OF_UNDYING, center, 30, 0.6D, 0.4D, 0.6D, 0.08D);
                player.playSound(center, Sound.UI_TOAST_CHALLENGE_COMPLETE, 0.9F, 1.25F);

                /*
                 * A selected powerup should not replace the enchantments that are
                 * already visible. Only the selected powerup display is removed.
                 * Reroll is the deliberate exception because changing the choices
                 * is its actual effect. All In also resolves immediately.
                 */
                switch (powerup) {
                        case REROLL -> {
                                removeOptions(session);
                                createChoices(player, session, center, true);
                        }
                        case ALL_IN -> {
                                removeOptions(session);
                                resolveAllIn(player, session, center);
                        }
                        case PERFECT_ROLL -> {
                                session.setPerfectRollActive(true);
                                removeOption(session, selectedPowerupOption);
                                refreshVisibleSuccessRates(session, 100.0D);
                                showActivatedPowerup(player, session, "&a&lPERFECT ROLL");
                        }
                        case DOUBLE_TAP -> {
                                session.setDoubleTapActive(true);
                                removeOption(session, selectedPowerupOption);
                                showActivatedPowerup(player, session, "&b&lDOUBLE TAP");
                        }
                        case OVERDRIVE -> {
                                session.setOverdriveActive(true);
                                removeOption(session, selectedPowerupOption);
                                showActivatedPowerup(player, session, "&5&lOVERDRIVE");
                        }
                        case SLOPPY_SECONDS -> {
                                session.setSloppySecondsActive(true);
                                session.pendingEnchantments().clear();
                                removeOption(session, selectedPowerupOption);
                                player.sendTitle(
                                                color("&6&lSLOPPY SECONDS"),
                                                color("&7Choose two of the current enchantments"),
                                                5,
                                                50,
                                                10);
                        }
                        case W -> {
                                session.setGuaranteedNext(true);
                                removeOption(session, selectedPowerupOption);
                                refreshVisibleSuccessRates(session, 100.0D);
                                showActivatedPowerup(player, session, "&d&lW");
                        }
                }
        }

        private void showActivatedPowerup(
                        Player player,
                        PitSession session,
                        String title) {
                int enchantmentChoices = (int) session.options().stream()
                                .filter(option -> option.enchantment() != null)
                                .count();

                player.sendTitle(
                                color(title),
                                color("&7Powerup active - choose one of the same "
                                                + enchantmentChoices
                                                + " enchantments"),
                                5,
                                50,
                                10);
        }

        private void refreshVisibleSuccessRates(
                        PitSession session,
                        double forcedSuccessRate) {
                for (PitOption option : session.options()) {
                        if (option.enchantment() == null
                                        || option.textDisplay() == null
                                        || !option.textDisplay().isValid()) {
                                continue;
                        }

                        int currentLevel = enchantmentLevel(
                                        session.pickaxe(),
                                        option.enchantment());

                        option.textDisplay().setText(
                                        optionText(
                                                        option.enchantment(),
                                                        currentLevel,
                                                        Math.max(0.0D, Math.min(100.0D, forcedSuccessRate))));
                }
        }

        private void refreshVisibleSuccessRates(PitSession session) {
                for (PitOption option : session.options()) {
                        if (option.enchantment() == null
                                        || option.textDisplay() == null
                                        || !option.textDisplay().isValid()) {
                                continue;
                        }

                        int currentLevel = enchantmentLevel(
                                        session.pickaxe(),
                                        option.enchantment());
                        double rate = effectiveSuccessRate(
                                        session,
                                        option.enchantment(),
                                        currentLevel);

                        option.textDisplay().setText(
                                        optionText(
                                                        option.enchantment(),
                                                        currentLevel,
                                                        rate));
                }
        }

        private String optionText(
                        CustomEnchantment enchantment,
                        int currentLevel,
                        double successRate) {
                EnchantmentRarity enchantmentRarity = rarity(enchantment);

                return color(
                                enchantmentRarity.color()
                                                + "&l"
                                                + enchantment.displayName()
                                                + "\n&7Level "
                                                + currentLevel
                                                + " ➜ "
                                                + (currentLevel + 1)
                                                + "\n&a"
                                                + formatRate(successRate)
                                                + "% Success &8| &c"
                                                + formatRate(100.0D - successRate)
                                                + "% Fail");
        }

        private void resolveAllIn(
                        Player player,
                        PitSession session,
                        Location center) {
                List<CustomEnchantment> available = availableEnchantments(session.pickaxe());
                if (available.isEmpty()) {
                        cancelSession(player, true);
                        return;
                }

                session.pendingEnchantments().clear();
                session.pendingEnchantments().addAll(available);
                session.setSloppySecondsActive(true);
                session.setSelected(true);

                CustomEnchantment first = available.get(0);
                PitOption animationOption = new PitOption(
                                UUID.randomUUID(),
                                first,
                                null,
                                successRate(first, enchantmentLevel(session.pickaxe(), first)),
                                null,
                                null,
                                null);

                player.sendTitle(
                                color("&c&lALL IN"),
                                color("&7Trying " + available.size() + " enchantments"),
                                5,
                                45,
                                10);
                startEnchantAnimation(player, session, animationOption, center.clone());
        }

        private Location getChoiceCenter(PitSession session) {
                if (session == null || session.forgeLocation().getWorld() == null) {
                        return null;
                }
                return session.forgeLocation().clone().add(0.0D, 1.25D, 0.0D);
        }

        private void startEnchantAnimation(
                        Player player,
                        PitSession session,
                        PitOption option,
                        Location selectedOrigin) {
                Location center = getChoiceCenter(session);
                if (center == null) {
                        cancelSession(player, true);
                        return;
                }

                List<CustomEnchantment> attemptedEnchantments = session.sloppySecondsActive()
                                ? new ArrayList<>(session.pendingEnchantments())
                                : List.of(option.enchantment());
                if (attemptedEnchantments.isEmpty()) {
                        cancelSession(player, true);
                        return;
                }

                int itemCount = Math.max(
                                1,
                                Math.min(
                                                30,
                                                plugin.getConfig().getInt(
                                                                "enchantment-pit.enchant-animation.item-count",
                                                                10)));
                int launchDelay = Math.max(
                                1,
                                plugin.getConfig().getInt(
                                                "enchantment-pit.enchant-animation.launch-delay-ticks",
                                                4));
                int flyDuration = Math.max(
                                4,
                                plugin.getConfig().getInt(
                                                "enchantment-pit.enchant-animation.fly-in-duration-ticks",
                                                18));
                int orbitDuration = Math.max(
                                10,
                                plugin.getConfig().getInt(
                                                "enchantment-pit.enchant-animation.orbit-duration-ticks",
                                                65));
                int resultDelay = Math.max(
                                0,
                                plugin.getConfig().getInt(
                                                "enchantment-pit.enchant-animation.result-delay-ticks",
                                                8));
                int collapseDuration = Math.max(
                                4,
                                plugin.getConfig().getInt(
                                                "enchantment-pit.enchant-animation.success.collapse-duration-ticks",
                                                12));
                int explosionDuration = Math.max(
                                4,
                                plugin.getConfig().getInt(
                                                "enchantment-pit.enchant-animation.failure.explosion-duration-ticks",
                                                16));

                double orbitRadius = Math.max(
                                0.25D,
                                plugin.getConfig().getDouble(
                                                "enchantment-pit.enchant-animation.orbit-radius",
                                                1.35D));
                double minimumOrbitRadius = Math.max(
                                0.05D,
                                Math.min(
                                                orbitRadius,
                                                plugin.getConfig().getDouble(
                                                                "enchantment-pit.enchant-animation.minimum-orbit-radius",
                                                                0.45D)));
                double orbitHeight = plugin.getConfig().getDouble(
                                "enchantment-pit.enchant-animation.orbit-height",
                                0.15D);
                double orbitSpeed = plugin.getConfig().getDouble(
                                "enchantment-pit.enchant-animation.orbit-speed",
                                0.12D);
                double outwardDistance = Math.max(
                                1.0D,
                                plugin.getConfig().getDouble(
                                                "enchantment-pit.enchant-animation.failure.outward-distance",
                                                4.5D));

                int selectedCurrentLevel = enchantmentLevel(
                                session.pickaxe(),
                                option.enchantment());
                double selectedSuccessRate = effectiveSuccessRate(
                                session,
                                option.enchantment(),
                                selectedCurrentLevel);
                boolean success = attemptedEnchantments.size() > 1
                                || ThreadLocalRandom.current().nextDouble(100.0D) < selectedSuccessRate;

                int totalAnimationItems = itemCount * attemptedEnchantments.size();
                int launchPhaseDuration = ((itemCount - 1) * launchDelay) + flyDuration;

                player.sendTitle(
                                color("&d&lENCHANTING"),
                                color(attemptedEnchantments.size() > 1
                                                ? "&7Trying " + attemptedEnchantments.size() + " enchantments"
                                                : "&7" + option.enchantment().displayName()),
                                5,
                                45,
                                10);

                player.playSound(
                                center,
                                Sound.BLOCK_ENCHANTMENT_TABLE_USE,
                                1.0F,
                                0.9F);

                int stepTicks = animationStepTicks();
                int particleInterval = particleIntervalTicks();

                BukkitTask task = new BukkitRunnable() {
                        private int tick;
                        private boolean resultStarted;

                        @Override
                        public void run() {
                                if (!isSessionValid(player, session)) {
                                        cancelSession(player, true);
                                        cancel();
                                        return;
                                }

                                Location pickaxeLocation = center.clone().add(
                                                0.0D,
                                                Math.sin(tick * 0.18D) * 0.10D,
                                                0.0D);
                                pickaxeLocation.setYaw((float) ((tick * 10.0D) % 360.0D));
                                session.display().teleport(pickaxeLocation);

                                if (tick <= launchPhaseDuration) {
                                        runFlyInPhase(
                                                        player,
                                                        session,
                                                        attemptedEnchantments,
                                                        selectedOrigin,
                                                        center,
                                                        itemCount,
                                                        totalAnimationItems,
                                                        launchDelay,
                                                        flyDuration,
                                                        orbitRadius,
                                                        orbitHeight,
                                                        orbitSpeed,
                                                        tick,
                                                        particleInterval);
                                } else if (tick <= launchPhaseDuration + orbitDuration) {
                                        int orbitTick = tick - launchPhaseDuration;
                                        double orbitProgress = Math.min(
                                                        1.0D,
                                                        (double) orbitTick / (double) orbitDuration);
                                        double currentRadius = orbitRadius
                                                        + (minimumOrbitRadius - orbitRadius)
                                                                        * orbitProgress;

                                        updateOrbitingItems(
                                                        player,
                                                        session,
                                                        center,
                                                        totalAnimationItems,
                                                        currentRadius,
                                                        orbitHeight,
                                                        orbitSpeed,
                                                        tick,
                                                        particleInterval,
                                                        orbitProgress);
                                } else if (tick <= launchPhaseDuration
                                                + orbitDuration
                                                + resultDelay) {
                                        updateOrbitingItems(
                                                        player,
                                                        session,
                                                        center,
                                                        totalAnimationItems,
                                                        minimumOrbitRadius,
                                                        orbitHeight,
                                                        orbitSpeed * 1.5D,
                                                        tick,
                                                        particleInterval,
                                                        1.0D);
                                } else {
                                        if (!resultStarted) {
                                                resultStarted = true;
                                                playResultStartEffect(player, center, success);
                                        }

                                        int resultTick = tick
                                                        - launchPhaseDuration
                                                        - orbitDuration
                                                        - resultDelay;
                                        int resultDuration = success
                                                        ? collapseDuration
                                                        : explosionDuration;

                                        double resultProgress = Math.min(
                                                        1.0D,
                                                        (double) resultTick / (double) resultDuration);
                                        double eased = 1.0D
                                                        - Math.pow(1.0D - resultProgress, 3.0D);

                                        if (success) {
                                                updateSuccessCollapse(
                                                                session,
                                                                center,
                                                                totalAnimationItems,
                                                                minimumOrbitRadius,
                                                                orbitHeight,
                                                                orbitSpeed * 1.5D,
                                                                tick,
                                                                eased);
                                        } else {
                                                updateFailureExplosion(
                                                                session,
                                                                center,
                                                                totalAnimationItems,
                                                                minimumOrbitRadius,
                                                                orbitHeight,
                                                                orbitSpeed * 1.5D,
                                                                tick,
                                                                eased,
                                                                outwardDistance);
                                        }

                                        if (resultProgress >= 1.0D) {
                                                cancel();
                                                finishAttempt(
                                                                player,
                                                                session,
                                                                option,
                                                                center,
                                                                success);
                                                return;
                                        }
                                }

                                tick += stepTicks;
                        }
                }.runTaskTimer(plugin, 0L, stepTicks);

                session.setTask(task);
        }

        private void runFlyInPhase(
                        Player player,
                        PitSession session,
                        List<CustomEnchantment> attemptedEnchantments,
                        Location selectedOrigin,
                        Location center,
                        int itemsPerEnchantment,
                        int totalItemCount,
                        int launchDelay,
                        int flyDuration,
                        double orbitRadius,
                        double orbitHeight,
                        double orbitSpeed,
                        int tick,
                        int particleInterval) {
                for (int index = 0; index < totalItemCount; index++) {
                        int itemIndexWithinEnchantment = index % itemsPerEnchantment;
                        int launchTick = itemIndexWithinEnchantment * launchDelay;
                        if (tick < launchTick) {
                                continue;
                        }

                        AnimatedEnchantItem animatedItem = findAnimatedItem(session, index);

                        if (animatedItem == null) {
                                int enchantmentIndex = index / itemsPerEnchantment;
                                CustomEnchantment enchantment = attemptedEnchantments.get(enchantmentIndex);
                                ItemDisplay display = spawnAnimationItem(
                                                player,
                                                selectedOrigin,
                                                enchantment);
                                animatedItem = new AnimatedEnchantItem(
                                                index,
                                                enchantment,
                                                display,
                                                selectedOrigin.clone());
                                session.animationItems().add(animatedItem);

                                player.playSound(
                                                selectedOrigin,
                                                Sound.ENTITY_EXPERIENCE_ORB_PICKUP,
                                                0.45F,
                                                0.8F + (itemIndexWithinEnchantment * 0.04F));
                        }

                        double localProgress = Math.min(
                                        1.0D,
                                        (double) (tick - launchTick)
                                                        / (double) flyDuration);
                        double eased = 1.0D
                                        - Math.pow(1.0D - localProgress, 3.0D);

                        Location orbitTarget = orbitLocation(
                                        center,
                                        index,
                                        totalItemCount,
                                        orbitRadius,
                                        orbitHeight,
                                        tick * orbitSpeed);
                        Location current = interpolate(
                                        animatedItem.origin(),
                                        orbitTarget,
                                        eased);
                        faceDisplayAlongMotion(
                                        animatedItem.display(),
                                        current,
                                        tick);

                        if (tick % particleInterval == 0) {
                                player.spawnParticle(
                                                Particle.ENCHANT,
                                                current,
                                                2,
                                                0.05D,
                                                0.05D,
                                                0.05D,
                                                0.0D);
                        }
                }
        }

        private void updateOrbitingItems(
                        Player player,
                        PitSession session,
                        Location center,
                        int itemCount,
                        double radius,
                        double orbitHeight,
                        double orbitSpeed,
                        int tick,
                        int particleInterval,
                        double progress) {
                for (AnimatedEnchantItem animatedItem : session.animationItems()) {
                        Location location = orbitLocation(
                                        center,
                                        animatedItem.index(),
                                        itemCount,
                                        radius,
                                        orbitHeight,
                                        tick * orbitSpeed);
                        faceDisplayAlongMotion(
                                        animatedItem.display(),
                                        location,
                                        tick);

                        if (tick % particleInterval == 0) {
                                Vector direction = center.toVector()
                                                .subtract(location.toVector())
                                                .normalize()
                                                .multiply(0.22D);

                                player.spawnParticle(
                                                Particle.ENCHANT,
                                                location,
                                                2,
                                                direction.getX(),
                                                direction.getY(),
                                                direction.getZ(),
                                                0.0D);
                        }
                }

                if (tick % 6 == 0) {
                        player.playSound(
                                        center,
                                        Sound.BLOCK_AMETHYST_BLOCK_CHIME,
                                        0.65F,
                                        0.8F + (float) progress);
                }
        }

        private void updateSuccessCollapse(
                        PitSession session,
                        Location center,
                        int itemCount,
                        double radius,
                        double orbitHeight,
                        double orbitSpeed,
                        int tick,
                        double progress) {
                for (AnimatedEnchantItem animatedItem : session.animationItems()) {
                        Location orbit = orbitLocation(
                                        center,
                                        animatedItem.index(),
                                        itemCount,
                                        radius,
                                        orbitHeight,
                                        tick * orbitSpeed);
                        Location current = interpolate(
                                        orbit,
                                        center,
                                        progress);
                        faceDisplayAlongMotion(
                                        animatedItem.display(),
                                        current,
                                        tick);

                        float scale = (float) Math.max(
                                        0.05D,
                                        animationItemScale() * (1.0D - progress));
                        setDisplayScale(animatedItem.display(), scale);
                }
        }

        private void updateFailureExplosion(
                        PitSession session,
                        Location center,
                        int itemCount,
                        double radius,
                        double orbitHeight,
                        double orbitSpeed,
                        int tick,
                        double progress,
                        double outwardDistance) {
                for (AnimatedEnchantItem animatedItem : session.animationItems()) {
                        Location orbit = orbitLocation(
                                        center,
                                        animatedItem.index(),
                                        itemCount,
                                        radius,
                                        orbitHeight,
                                        tick * orbitSpeed);

                        double angle = (Math.PI * 2.0D
                                        * animatedItem.index() / itemCount);
                        Vector outward = new Vector(
                                        Math.cos(angle),
                                        0.25D + ((animatedItem.index() % 3) * 0.12D),
                                        Math.sin(angle)).normalize().multiply(outwardDistance * progress);

                        Location current = orbit.clone().add(outward);
                        faceDisplayAlongMotion(
                                        animatedItem.display(),
                                        current,
                                        tick * 2);

                        float scale = (float) Math.max(
                                        0.05D,
                                        animationItemScale() * (1.0D - progress));
                        setDisplayScale(animatedItem.display(), scale);
                }
        }

        private void playResultStartEffect(
                        Player player,
                        Location center,
                        boolean success) {
                if (success) {
                        player.spawnParticle(
                                        Particle.ENCHANT,
                                        center,
                                        35,
                                        0.55D,
                                        0.55D,
                                        0.55D,
                                        0.05D);
                        player.playSound(
                                        center,
                                        Sound.BLOCK_BEACON_POWER_SELECT,
                                        1.0F,
                                        1.35F);
                        return;
                }

                player.spawnParticle(
                                Particle.SMOKE,
                                center,
                                50,
                                0.45D,
                                0.45D,
                                0.45D,
                                0.08D);
                player.playSound(
                                center,
                                Sound.ENTITY_GENERIC_EXPLODE,
                                0.9F,
                                0.75F);
        }

        private void finishAttempt(
                        Player player,
                        PitSession session,
                        PitOption option,
                        Location center,
                        boolean rolledSuccess) {
                List<CustomEnchantment> selected = session.sloppySecondsActive()
                                ? new ArrayList<>(session.pendingEnchantments())
                                : List.of(option.enchantment());

                List<CustomEnchantment> successful = new ArrayList<>();
                for (CustomEnchantment enchantment : selected) {
                        if (enchantment instanceof PickaxeEnchantment p && !pickaxeService.canUpgrade(session.pickaxe(), p)) continue;
                        int currentLevel = enchantmentLevel(session.pickaxe(), enchantment);
                        double rate = effectiveSuccessRate(session, enchantment, currentLevel);
                        boolean success = selected.size() == 1
                                        ? (session.perfectRollActive() || session.guaranteedNext() || rolledSuccess)
                                        : ThreadLocalRandom.current().nextDouble(100.0D) < rate;
                        if (success) successful.add(enchantment);
                }

                boolean protectedFailure = successful.isEmpty() && session.protectionRuneActive();
                if (!protectedFailure && !consumeAttempt(session.pickaxe())) {
                        finishSession(player, session);
                        return;
                }

                int successCount = 0;
                String lastName = option.enchantment().displayName();
                for (CustomEnchantment enchantment : successful) {
                        int levels = session.doubleTapActive() ? 2 : 1;
                        if (session.overdriveActive()) levels = 999;
                        if (upgradeEnchantment(session.pickaxe(), enchantment, levels) > 0) {
                                successCount++;
                                lastName = enchantment.displayName();
                        }
                }

                if (successCount > 0) setPity(session.pickaxe(), 0);
                else setPity(session.pickaxe(), pity(session.pickaxe()) + 1);

                removeAnimationItems(session);
                if (successCount > 0) {
                        player.spawnParticle(Particle.TOTEM_OF_UNDYING, center, 55, 0.8D, 0.7D, 0.8D, 0.12D);
                        player.playSound(center, Sound.UI_TOAST_CHALLENGE_COMPLETE, 1.0F, 1.0F);
                        String subtitle = selected.size() > 1
                                        ? "&7" + successCount + " of " + selected.size() + " enchantments succeeded"
                                        : "&7" + lastName + " upgraded to level " + enchantmentLevel(session.pickaxe(), option.enchantment());
                        player.sendTitle(color("&a&lENCHANTMENT SUCCESS"), color(subtitle), 5, 60, 15);
                } else if (protectedFailure) {
                        player.spawnParticle(Particle.TOTEM_OF_UNDYING, center, 35, 0.7D, 0.6D, 0.7D, 0.08D);
                        player.sendTitle(color("&b&lPROTECTED"), color("&7No Energy or equipment level was consumed."), 5, 60, 15);
                } else {
                        player.spawnParticle(Particle.SMOKE, center, 55, 0.9D, 0.6D, 0.9D, 0.06D);
                        player.playSound(center, Sound.BLOCK_RESPAWN_ANCHOR_DEPLETE, 1.0F, 0.7F);
                        player.sendTitle(color("&c&lENCHANTMENT FAILED"), color("&7Pity increased to " + pity(session.pickaxe()) + "."), 5, 60, 15);
                }
                finishSession(player, session);
        }

        private void finishSession(Player player, PitSession session) {
                sessions.remove(player.getUniqueId());
                removeOptions(session);
                removeAnimationItems(session);
                if (session.display() != null && session.display().isValid()) {
                        session.display().remove();
                }
                returnPickaxe(player, session.pickaxe());
        }

        private ItemDisplay spawnAnimationItem(
                        Player owner,
                        Location location,
                        CustomEnchantment enchantment) {
                ItemDisplay display = location.getWorld().spawn(
                                location,
                                ItemDisplay.class,
                                spawnedDisplay -> {
                                        spawnedDisplay.setItemStack(
                                                        new ItemStack(enchantment.icon()));
                                        spawnedDisplay.setPersistent(false);
                                        spawnedDisplay.setInvulnerable(true);
                                        spawnedDisplay.setGravity(false);
                                        spawnedDisplay.setBillboard(Display.Billboard.FIXED);
                                        spawnedDisplay.setItemDisplayTransform(
                                                        ItemDisplay.ItemDisplayTransform.FIXED);
                                        spawnedDisplay.setViewRange(optionViewRange());
                                        spawnedDisplay.setInterpolationDelay(0);
                                        spawnedDisplay.setInterpolationDuration(animationStepTicks());
                                        spawnedDisplay.setTeleportDuration(animationStepTicks());
                                        setDisplayScale(spawnedDisplay, animationItemScale());
                                });
                makePrivate(owner, display);
                return display;
        }

        private AnimatedEnchantItem findAnimatedItem(
                        PitSession session,
                        int index) {
                for (AnimatedEnchantItem item : session.animationItems()) {
                        if (item.index() == index) {
                                return item;
                        }
                }
                return null;
        }

        private Location orbitLocation(
                        Location center,
                        int index,
                        int itemCount,
                        double radius,
                        double height,
                        double rotation) {
                double baseAngle = Math.PI * 2.0D
                                * index / Math.max(1, itemCount);
                double angle = baseAngle + rotation;
                double verticalWave = Math.sin(
                                angle * 2.0D + index * 0.45D) * 0.18D;

                return center.clone().add(
                                Math.cos(angle) * radius,
                                height + verticalWave,
                                Math.sin(angle) * radius);
        }

        private Location interpolate(
                        Location from,
                        Location to,
                        double progress) {
                return from.clone().add(
                                (to.getX() - from.getX()) * progress,
                                (to.getY() - from.getY()) * progress,
                                (to.getZ() - from.getZ()) * progress);
        }

        private void faceDisplayAlongMotion(
                        ItemDisplay display,
                        Location location,
                        int tick) {
                location.setYaw((float) ((tick * 14.0D) % 360.0D));
                location.setPitch((float) (Math.sin(tick * 0.12D) * 18.0D));
                display.teleport(location);
        }

        private float animationItemScale() {
                return (float) Math.max(
                                0.1D,
                                plugin.getConfig().getDouble(
                                                "enchantment-pit.enchant-animation.item-scale",
                                                0.65D));
        }

        private boolean isEnchantable(ItemStack item) {
                return pickaxeService.isExoPickaxe(item)
                                || equipmentService.isExoEquipment(item);
        }

        private boolean isReadyToEnchant(ItemStack item) {
                if (pickaxeService.isExoPickaxe(item)) {
                        return pickaxeService.isReadyToEnchant(item);
                }
                return equipmentService.isReadyToEnchant(item);
        }

        private List<CustomEnchantment> availableEnchantments(ItemStack item) {
                List<CustomEnchantment> result = new ArrayList<>();
                if (pickaxeService.isExoPickaxe(item)) {
                        for (PickaxeEnchantment enchantment : PickaxeEnchantment.values()) {
                                if (pickaxeService.canUpgrade(item, enchantment)) {
                                        result.add(enchantment);
                                }
                        }
                        return result;
                }
                result.addAll(equipmentService.availableEnchantments(item));
                return result;
        }

        private int enchantmentLevel(ItemStack item, CustomEnchantment enchantment) {
                if (enchantment instanceof PickaxeEnchantment pickaxeEnchantment) {
                        return pickaxeService.enchantmentLevel(item, pickaxeEnchantment);
                }
                if (enchantment instanceof EquipmentEnchantment equipmentEnchantment) {
                        return equipmentService.enchantmentLevel(item, equipmentEnchantment);
                }
                return 0;
        }

        private void completeEnchantmentAttempt(
                        ItemStack item,
                        CustomEnchantment enchantment,
                        boolean success
        ) {
                if (enchantment instanceof PickaxeEnchantment pickaxeEnchantment) {
                        pickaxeService.completeEnchantmentAttempt(item, pickaxeEnchantment, success);
                        return;
                }
                if (enchantment instanceof EquipmentEnchantment equipmentEnchantment) {
                        equipmentService.completeEnchantmentAttempt(item, equipmentEnchantment, success);
                }
        }

        private boolean consumeAttempt(ItemStack item) {
                if (pickaxeService.isExoPickaxe(item)) {
                        return pickaxeService.consumeEnchantmentAttempt(item);
                }
                return equipmentService.consumeEnchantmentAttempt(item);
        }

        private int upgradeEnchantment(
                        ItemStack item,
                        CustomEnchantment enchantment,
                        int levels) {
                if (enchantment instanceof PickaxeEnchantment pickaxeEnchantment) {
                        return pickaxeService.upgradeEnchantment(item, pickaxeEnchantment, levels);
                }
                if (enchantment instanceof EquipmentEnchantment equipmentEnchantment) {
                        return equipmentService.upgradeEnchantment(item, equipmentEnchantment, levels);
                }
                return 0;
        }

        private EnchantmentPowerup rollPowerup() {
                if (!plugin.getConfig().getBoolean("enchantment-pit.powerups.enabled", true)) {
                        return null;
                }
                double appearanceChance = Math.max(0.0D, Math.min(100.0D,
                                plugin.getConfig().getDouble("enchantment-pit.powerups.appearance-chance", 8.0D)
                                                * forgeEventService.powerupMultiplier()));
                if (ThreadLocalRandom.current().nextDouble(100.0D) >= appearanceChance) {
                        return null;
                }

                List<EnchantmentPowerup> enabled = new ArrayList<>();
                int totalWeight = 0;
                for (EnchantmentPowerup powerup : EnchantmentPowerup.values()) {
                        String path = "enchantment-pit.powerups." + powerup.key() + ".";
                        if (!plugin.getConfig().getBoolean(path + "enabled", true)) {
                                continue;
                        }
                        int weight = Math.max(0, plugin.getConfig().getInt(path + "weight", 10));
                        if (weight <= 0) {
                                continue;
                        }
                        enabled.add(powerup);
                        totalWeight += weight;
                }
                if (enabled.isEmpty() || totalWeight <= 0) {
                        return null;
                }

                int roll = ThreadLocalRandom.current().nextInt(totalWeight);
                for (EnchantmentPowerup powerup : enabled) {
                        int weight = Math.max(0, plugin.getConfig().getInt(
                                        "enchantment-pit.powerups." + powerup.key() + ".weight",
                                        10));
                        roll -= weight;
                        if (roll < 0) {
                                return powerup;
                        }
                }
                return enabled.get(enabled.size() - 1);
        }

        private String activePowerupTitle(PitSession session) {
                if (session.sloppySecondsActive()) return "&6&lSLOPPY SECONDS ACTIVE";
                if (session.overdriveActive()) return "&5&lOVERDRIVE ACTIVE";
                if (session.doubleTapActive()) return "&b&lDOUBLE TAP ACTIVE";
                if (session.guaranteedNext()) return "&d&lW ACTIVE";
                if (session.perfectRollActive()) return "&a&lPERFECT ROLL ACTIVE";
                return "&d&lCHOOSE AN ENCHANTMENT";
        }

        private double effectiveSuccessRate(
                        PitSession session,
                        CustomEnchantment enchantment,
                        int currentLevel) {
                if (session.perfectRollActive() || session.guaranteedNext()) {
                        return 100.0D;
                }

                int pity = pity(session.pickaxe());
                int guaranteedAt = Math.max(1, plugin.getConfig().getInt("enchantment-pity.guaranteed-after-failures", 5));
                if (pity >= guaranteedAt) return 100.0D;
                double pityBonus = pity * plugin.getConfig().getDouble("enchantment-pity.bonus-per-failure", 2.0D);
                return Math.min(100.0D, successRate(enchantment, currentLevel)
                                + raritySuccessModifier(enchantment)
                                + pityBonus
                                + forgeEventService.successBonus()
                                + Math.max(0, session.dustBonus()));
        }

        private double successRate(
                        CustomEnchantment enchantment,
                        int currentLevel) {
                String path = (enchantment instanceof PickaxeEnchantment
                                ? "pickaxe-enchantments."
                                : "equipment-enchantments.")
                                + enchantment.key()
                                + ".";

                double base = plugin.getConfig().getDouble(
                                path + "base-success-rate",
                                75.0D);
                double lossPerLevel = plugin.getConfig().getDouble(
                                path + "success-loss-per-level",
                                2.0D);
                double minimum = plugin.getConfig().getDouble(
                                path + "minimum-success-rate",
                                10.0D);

                return Math.max(
                                minimum,
                                Math.min(100.0D, base - currentLevel * lossPerLevel));
        }

        private String formatRate(double rate) {
                if (Math.abs(rate - Math.rint(rate)) < 0.0001D) {
                        return String.valueOf((int) Math.rint(rate));
                }
                return String.format(java.util.Locale.US, "%.1f", rate);
        }

        private boolean isSessionValid(
                        Player player,
                        PitSession session) {
                return sessions.get(player.getUniqueId()) == session
                                && player.isOnline()
                                && session.display() != null
                                && session.display().isValid();
        }

        public boolean tryApplyUtilityItem(Player player, Item droppedItem, EnchantmentItemService.UtilityItem type) {
                PitSession session=sessions.get(player.getUniqueId());
                if(session==null||session.selected()||!isInsideSessionForge(player,droppedItem.getLocation())) return false;
                droppedItem.remove();
                switch(type){
                        case PROTECTION_RUNE -> { session.setProtectionRuneActive(true); player.sendTitle(color("&b&lPROTECTION ACTIVE"),color("&7The next failed attempt is protected."),5,45,10); }
                        case PURIFICATION_CRYSTAL -> { session.setUtilityMode(UtilityMode.PURIFY); showExistingEnchantments(player,session); }
                        case EXTRACTOR -> { session.setUtilityMode(UtilityMode.EXTRACT); showExistingEnchantments(player,session); }
                }
                return true;
        }

        private void showExistingEnchantments(Player player, PitSession session){
                removeOptions(session); Location center=getChoiceCenter(session); if(center==null)return;
                List<CustomEnchantment> existing=existingEnchantments(session.pickaxe());
                if(existing.isEmpty()){session.setUtilityMode(UtilityMode.NONE);createChoices(player,session,center,false);return;}
                double radius=Math.max(1.5D,plugin.getConfig().getDouble("enchantment-pit.option-radius",2.8D)); double height=plugin.getConfig().getDouble("enchantment-pit.option-height",1.15D);
                int count=Math.min(existing.size(),Math.max(1,plugin.getConfig().getInt("enchantment-pit.option-count",8)));
                for(int i=0;i<count;i++){CustomEnchantment e=existing.get(i);double angle=Math.toRadians(-90.0D+i*(360.0D/count));Location loc=center.clone().add(Math.cos(angle)*radius,height,Math.sin(angle)*radius);ItemDisplay item=spawnOptionItem(loc,e);TextDisplay text=spawnOptionText(loc,e,enchantmentLevel(session.pickaxe(),e),100.0D);Slime hit=spawnOptionHitbox(loc);makePrivate(player,item);makePrivate(player,text);makePrivate(player,hit);UUID id=UUID.randomUUID();PitOption option=new PitOption(id,e,null,100.0D,item,text,hit);session.options().add(option);OptionReference ref=new OptionReference(player.getUniqueId(),id);optionEntities.put(item.getUniqueId(),ref);optionEntities.put(text.getUniqueId(),ref);optionEntities.put(hit.getUniqueId(),ref);}startChoiceHover(player,session,center);
                player.sendTitle(color(session.utilityMode()==UtilityMode.PURIFY?"&d&lCHOOSE ENCHANT TO REMOVE":"&b&lCHOOSE ENCHANT TO EXTRACT"),color("&7Hit one of your current enchantments"),5,60,10);
        }

        private void handleUtilitySelection(Player player,PitSession session,CustomEnchantment enchantment){
                int level=enchantmentLevel(session.pickaxe(),enchantment); if(level<=0)return;
                setEnchantmentLevel(session.pickaxe(),enchantment,0);
                if(enchantmentLevel(session.pickaxe(),enchantment)>0) {
                        player.sendMessage(color("&cRemove dependent enchantments first."));
                        showExistingEnchantments(player,session);
                        return;
                }
                if(session.utilityMode()==UtilityMode.EXTRACT){ItemStack stored=enchantmentItemService.createStored(enchantment,level);Map<Integer,ItemStack> overflow=player.getInventory().addItem(stored);overflow.values().forEach(i->player.getWorld().dropItemNaturally(player.getLocation(),i));player.sendTitle(color("&b&lENCHANTMENT EXTRACTED"),color("&7"+enchantment.displayName()+" "+level),5,50,10);}else player.sendTitle(color("&d&lENCHANTMENT REMOVED"),color("&7"+enchantment.displayName()),5,50,10);
                finishSession(player,session);
        }

        private List<CustomEnchantment> existingEnchantments(ItemStack item){List<CustomEnchantment> result=new ArrayList<>();for(PickaxeEnchantment e:PickaxeEnchantment.values())if(pickaxeService.canRemoveEnchantment(item,e))result.add(e);for(EquipmentEnchantment e:EquipmentEnchantment.values())if(enchantmentLevel(item,e)>0)result.add(e);return result;}
        private void setEnchantmentLevel(ItemStack item,CustomEnchantment e,int level){if(e instanceof PickaxeEnchantment p)pickaxeService.setEnchantmentLevel(item,p,level);else if(e instanceof EquipmentEnchantment q)equipmentService.setEnchantmentLevel(item,q,level);}
        private int pity(ItemStack item){return pickaxeService.isExoPickaxe(item)?pickaxeService.pity(item):equipmentService.pity(item);}
        private void setPity(ItemStack item,int value){if(pickaxeService.isExoPickaxe(item))pickaxeService.setPity(item,value);else equipmentService.setPity(item,value);}
        private EnchantmentRarity rarity(CustomEnchantment enchantment){if(enchantment instanceof PickaxeEnchantment p)return p.tier();String base=(enchantment instanceof PickaxeEnchantment?"pickaxe-enchantments.":"equipment-enchantments.")+enchantment.key()+".rarity";return EnchantmentRarity.parse(plugin.getConfig().getString(base,"common"));}
        private double raritySuccessModifier(CustomEnchantment e){EnchantmentRarity r=rarity(e);return plugin.getConfig().getDouble("enchantment-rarities."+r.key()+".success-rate-modifier",r.defaultSuccessModifier());}
        private List<CustomEnchantment> weightedOrder(List<CustomEnchantment> source){List<CustomEnchantment> pool=new ArrayList<>(source),result=new ArrayList<>();while(!pool.isEmpty()){int total=0;for(CustomEnchantment e:pool){EnchantmentRarity r=rarity(e);double multi=(r==EnchantmentRarity.EPIC||r==EnchantmentRarity.ULTIMATE||r==EnchantmentRarity.LEGENDARY||r==EnchantmentRarity.MYTHIC||r==EnchantmentRarity.GODLY)?forgeEventService.highRarityMultiplier():1.0D;total+=Math.max(1,(int)Math.round(plugin.getConfig().getInt("enchantment-rarities."+r.key()+".weight",r.defaultWeight())*multi));}int roll=ThreadLocalRandom.current().nextInt(Math.max(1,total));CustomEnchantment chosen=pool.get(0);for(CustomEnchantment e:pool){EnchantmentRarity r=rarity(e);double multi=(r==EnchantmentRarity.EPIC||r==EnchantmentRarity.ULTIMATE||r==EnchantmentRarity.LEGENDARY||r==EnchantmentRarity.MYTHIC||r==EnchantmentRarity.GODLY)?forgeEventService.highRarityMultiplier():1.0D;roll-=Math.max(1,(int)Math.round(plugin.getConfig().getInt("enchantment-rarities."+r.key()+".weight",r.defaultWeight())*multi));if(roll<0){chosen=e;break;}}result.add(chosen);pool.remove(chosen);}return result;}

        public void cancelSession(Player player, boolean returnPickaxe) {
                PitSession session = sessions.remove(player.getUniqueId());
                if (session == null) {
                        return;
                }

                if (session.task() != null && !session.task().isCancelled()) {
                        session.task().cancel();
                }

                removeOptions(session);
                removeAnimationItems(session);

                if (session.display() != null && session.display().isValid()) {
                        session.display().remove();
                }

                if (returnPickaxe) {
                        returnPickaxe(player, session.pickaxe());
                }
        }

        private void removeOption(
                        PitSession session,
                        PitOption option) {
                if (option == null) {
                        return;
                }

                optionEntities.remove(option.itemDisplay().getUniqueId());
                optionEntities.remove(option.textDisplay().getUniqueId());
                optionEntities.remove(option.hitbox().getUniqueId());

                if (option.itemDisplay().isValid()) {
                        option.itemDisplay().remove();
                }
                if (option.textDisplay().isValid()) {
                        option.textDisplay().remove();
                }
                if (option.hitbox().isValid()) {
                        option.hitbox().remove();
                }

                session.options().remove(option);
        }

        private void removeOptions(PitSession session) {
                for (PitOption option : session.options()) {
                        optionEntities.remove(option.itemDisplay().getUniqueId());
                        optionEntities.remove(option.textDisplay().getUniqueId());
                        optionEntities.remove(option.hitbox().getUniqueId());

                        if (option.itemDisplay().isValid()) {
                                option.itemDisplay().remove();
                        }

                        if (option.textDisplay().isValid()) {
                                option.textDisplay().remove();
                        }

                        if (option.hitbox().isValid()) {
                                option.hitbox().remove();
                        }
                }
                session.options().clear();
        }

        private void removeAnimationItems(PitSession session) {
                for (AnimatedEnchantItem animatedItem : session.animationItems()) {
                        ItemDisplay display = animatedItem.display();
                        if (display != null && display.isValid()) {
                                display.remove();
                        }
                }
                session.animationItems().clear();
        }

        public void returnPickaxe(
                        Player player,
                        ItemStack pickaxe) {
                Map<Integer, ItemStack> leftovers = player
                                .getInventory()
                                .addItem(pickaxe.clone());

                for (ItemStack leftover : leftovers.values()) {
                        Item dropped = player.getWorld().dropItem(
                                        player.getLocation(),
                                        leftover);
                        dropped.setOwner(player.getUniqueId());
                        dropped.setPickupDelay(0);
                }
        }

        public void hideOtherPlayersSessions(Player viewer) {
                for (Map.Entry<UUID, PitSession> entry : sessions.entrySet()) {
                        if (entry.getKey().equals(viewer.getUniqueId())) {
                                continue;
                        }

                        PitSession session = entry.getValue();
                        hideFrom(viewer, session.display());
                        for (PitOption option : session.options()) {
                                hideFrom(viewer, option.itemDisplay());
                                hideFrom(viewer, option.textDisplay());
                                hideFrom(viewer, option.hitbox());
                        }
                        for (AnimatedEnchantItem animated : session.animationItems()) {
                                hideFrom(viewer, animated.display());
                        }
                }
        }

        private void makePrivate(Player owner, Entity entity) {
                if (entity == null) {
                        return;
                }
                for (Player viewer : plugin.getServer().getOnlinePlayers()) {
                        if (!viewer.getUniqueId().equals(owner.getUniqueId())) {
                                viewer.hideEntity(plugin, entity);
                        }
                }
        }

        private void hideFrom(Player viewer, Entity entity) {
                if (entity != null && entity.isValid()) {
                        viewer.hideEntity(plugin, entity);
                }
        }

        public void shutdown() {
                removeForgeNameTags();
                for (UUID playerId : sessions.keySet().toArray(UUID[]::new)) {
                        Player player = plugin.getServer().getPlayer(playerId);
                        if (player != null && player.isOnline()) {
                                cancelSession(player, true);
                        } else {
                                PitSession session = sessions.remove(playerId);
                                if (session != null) {
                                        removeOptions(session);
                                        removeAnimationItems(session);
                                        if (session.display().isValid()) {
                                                session.display().remove();
                                        }
                                }
                        }
                }
                optionEntities.clear();
        }

        private int animationStepTicks() {
                return Math.max(
                                1,
                                Math.min(
                                                5,
                                                plugin.getConfig().getInt(
                                                                "enchantment-pit.animation-step-ticks",
                                                                2)));
        }

        private int particleIntervalTicks() {
                return Math.max(
                                animationStepTicks(),
                                plugin.getConfig().getInt(
                                                "enchantment-pit.particle-interval-ticks",
                                                4));
        }

        private float optionViewRange() {
                return (float) Math.max(
                                8.0D,
                                plugin.getConfig().getDouble(
                                                "enchantment-pit.option-view-range",
                                                48.0D));
        }

        private void setDisplayScale(
                        Display display,
                        float scale) {
                Transformation transformation = display.getTransformation();
                transformation.getScale().set(
                                scale,
                                scale,
                                scale);
                display.setTransformation(transformation);
        }

        private String color(String value) {
                return ChatColor.translateAlternateColorCodes(
                                '&',
                                value == null ? "" : value);
        }

        private enum UtilityMode { NONE, PURIFY, EXTRACT }

        private static final class PitSession {
                private final UUID playerId;
                private final ItemStack pickaxe;
                private final ItemDisplay display;
                private final String forgeId;
                private final Location forgeLocation;
                private final List<PitOption> options = new ArrayList<>();
                private final List<AnimatedEnchantItem> animationItems = new ArrayList<>();
                private final List<CustomEnchantment> pendingEnchantments = new ArrayList<>();
                private BukkitTask task;
                private boolean selected;
                private boolean perfectRollActive;
                private boolean doubleTapActive;
                private boolean overdriveActive;
                private boolean sloppySecondsActive;
                private boolean guaranteedNext;
                private boolean protectionRuneActive;
                private UtilityMode utilityMode = UtilityMode.NONE;
                private int dustBonus;

                private PitSession(
                                UUID playerId,
                                ItemStack pickaxe,
                                ItemDisplay display,
                                String forgeId,
                                Location forgeLocation) {
                        this.playerId = playerId;
                        this.pickaxe = pickaxe;
                        this.display = display;
                        this.forgeId = forgeId;
                        this.forgeLocation = forgeLocation.clone();
                }

                public UUID playerId() { return playerId; }
                public ItemStack pickaxe() { return pickaxe; }
                public ItemDisplay display() { return display; }
                public String forgeId() { return forgeId; }
                public Location forgeLocation() { return forgeLocation.clone(); }
                public List<PitOption> options() { return options; }
                public List<AnimatedEnchantItem> animationItems() { return animationItems; }
                public List<CustomEnchantment> pendingEnchantments() { return pendingEnchantments; }
                public BukkitTask task() { return task; }
                public void setTask(BukkitTask task) { this.task = task; }
                public boolean selected() { return selected; }
                public void setSelected(boolean selected) { this.selected = selected; }
                public boolean perfectRollActive() { return perfectRollActive; }
                public void setPerfectRollActive(boolean value) { this.perfectRollActive = value; }
                public boolean doubleTapActive() { return doubleTapActive; }
                public void setDoubleTapActive(boolean value) { this.doubleTapActive = value; }
                public boolean overdriveActive() { return overdriveActive; }
                public void setOverdriveActive(boolean value) { this.overdriveActive = value; }
                public boolean sloppySecondsActive() { return sloppySecondsActive; }
                public void setSloppySecondsActive(boolean value) { this.sloppySecondsActive = value; }
                public boolean guaranteedNext() { return guaranteedNext; }
                public void setGuaranteedNext(boolean value) { this.guaranteedNext = value; }
                public boolean protectionRuneActive() { return protectionRuneActive; }
                public void setProtectionRuneActive(boolean value) { this.protectionRuneActive = value; }
                public UtilityMode utilityMode() { return utilityMode; }
                public void setUtilityMode(UtilityMode value) { this.utilityMode = value == null ? UtilityMode.NONE : value; }
                public int dustBonus() { return dustBonus; }
                public void setDustBonus(int value) { this.dustBonus = Math.max(0, value); }
        }

        private record PitOption(
                        UUID id,
                        CustomEnchantment enchantment,
                        EnchantmentPowerup powerup,
                        double successRate,
                        ItemDisplay itemDisplay,
                        TextDisplay textDisplay,
                        Slime hitbox) {
        }

        private record PitChoice(
                        CustomEnchantment enchantment,
                        EnchantmentPowerup powerup,
                        double successRate) {
                private static PitChoice enchantment(CustomEnchantment enchantment, double successRate) {
                        return new PitChoice(enchantment, null, successRate);
                }

                private static PitChoice powerup(EnchantmentPowerup powerup) {
                        return new PitChoice(null, powerup, 0.0D);
                }
        }

        private record AnimatedEnchantItem(
                        int index,
                        CustomEnchantment enchantment,
                        ItemDisplay display,
                        Location origin) {
        }

        private record ForgeReference(String id, Location location) {
        }

        private record OptionReference(UUID ownerId, UUID optionId) {
        }

}