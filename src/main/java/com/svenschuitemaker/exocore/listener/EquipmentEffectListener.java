package com.svenschuitemaker.exocore.listener;

import com.svenschuitemaker.exocore.equipment.EquipmentEnchantment;
import com.svenschuitemaker.exocore.equipment.EquipmentService;
import com.svenschuitemaker.exocore.player.ProfileService;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Item;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Monster;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerToggleFlightEvent;
import org.bukkit.event.player.PlayerToggleSneakEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Executes all weapon and armor enchantment effects stored by EquipmentService.
 * Values can be balanced from config.yml under equipment-effects.
 */
public final class EquipmentEffectListener implements Listener {

    private final JavaPlugin plugin;
    private final EquipmentService equipmentService;
    private final ProfileService profileService;

    private final Map<UUID, Long> cooldowns = new HashMap<>();
    private final Map<UUID, Location> lastSafeLocations = new HashMap<>();
    private final Map<UUID, Integer> rampageStacks = new HashMap<>();
    private final Map<UUID, Long> rampageExpires = new HashMap<>();

    public EquipmentEffectListener(
            JavaPlugin plugin,
            EquipmentService equipmentService,
            ProfileService profileService
    ) {
        this.plugin = plugin;
        this.equipmentService = equipmentService;
        this.profileService = profileService;
        startPassiveTask();
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onAttack(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof Player player)
                || !(event.getEntity() instanceof LivingEntity target)) {
            return;
        }

        ItemStack weapon = player.getInventory().getItemInMainHand();
        if (!equipmentService.isExoEquipment(weapon) || !canUse(player, weapon)) {
            return;
        }

        double damage = event.getDamage();

        int critical = level(weapon, EquipmentEnchantment.CRITICAL_STRIKE);
        if (roll(critical, value("weapon.critical-strike.chance-per-level", 0.02))) {
            damage *= 1.0 + critical * value("weapon.critical-strike.damage-per-level", 0.20);
            effect(target.getLocation(), Particle.CRIT, Sound.ENTITY_PLAYER_ATTACK_CRIT);
        }

        int execute = level(weapon, EquipmentEnchantment.EXECUTE);
        if (execute > 0
                && healthFraction(target) <= value("weapon.execute.health-threshold", 0.30)) {
            damage *= 1.0 + execute * value("weapon.execute.damage-per-level", 0.10);
        }

        int berserker = level(weapon, EquipmentEnchantment.BERSERKER);
        if (berserker > 0
                && healthFraction(player) <= value("weapon.berserker.health-threshold", 0.35)) {
            damage *= 1.0 + berserker * value("weapon.berserker.damage-per-level", 0.08);
        }

        int hunter = level(weapon, EquipmentEnchantment.HUNTER);
        if (hunter > 0 && target instanceof Monster) {
            damage *= 1.0 + hunter * value("weapon.hunter.damage-per-level", 0.06);
        }

        int duelist = level(weapon, EquipmentEnchantment.DUELIST);
        if (duelist > 0 && target instanceof Player) {
            damage *= 1.0 + duelist * value("weapon.duelist.damage-per-level", 0.05);
        }

        int finalBlow = level(weapon, EquipmentEnchantment.FINAL_BLOW);
        if (finalBlow > 0
                && healthFraction(target) <= value("weapon.final-blow.health-threshold", 0.15)) {
            damage *= 1.0 + finalBlow * value("weapon.final-blow.damage-per-level", 0.15);
        }

        int armorPiercing = level(weapon, EquipmentEnchantment.ARMOR_PIERCING);
        if (armorPiercing > 0) {
            damage *= 1.0 + armorPiercing * value("weapon.armor-piercing.damage-per-level", 0.04);
        }

        int rampage = level(weapon, EquipmentEnchantment.RAMPAGE);
        if (rampage > 0) {
            int stacks = currentRampageStacks(player);
            damage *= 1.0 + stacks * value("weapon.rampage.damage-per-stack", 0.03);
            rampageStacks.put(player.getUniqueId(), Math.min(rampage, stacks + 1));
            rampageExpires.put(player.getUniqueId(), System.currentTimeMillis() + longValue("weapon.rampage.duration-ms", 4000L));
        }

        int plasma = level(weapon, EquipmentEnchantment.PLASMA_EDGE);
        if (roll(plasma, value("weapon.plasma-edge.chance-per-level", 0.015))) {
            damage += plasma * value("weapon.plasma-edge.flat-damage-per-level", 1.5);
            target.getWorld().spawnParticle(
                    Particle.ELECTRIC_SPARK,
                    target.getLocation().add(0, 1, 0),
                    18,
                    .3,
                    .5,
                    .3,
                    .05
            );
        }

        int frost = level(weapon, EquipmentEnchantment.FROSTBITE);
        if (roll(frost, value("weapon.frostbite.chance-per-level", 0.02))) {
            target.addPotionEffect(new PotionEffect(
                    PotionEffectType.SLOWNESS,
                    30 + frost * 10,
                    Math.min(3, frost - 1)
            ));
        }

        int venom = level(weapon, EquipmentEnchantment.VENOM);
        if (roll(venom, value("weapon.venom.chance-per-level", 0.015))) {
            target.addPotionEffect(new PotionEffect(
                    PotionEffectType.POISON,
                    30 + venom * 10,
                    Math.min(2, venom - 1)
            ));
        }

        int lifeSteal = level(weapon, EquipmentEnchantment.LIFE_STEAL);
        if (roll(lifeSteal, value("weapon.life-steal.chance-per-level", 0.015))) {
            heal(player, damage * value("weapon.life-steal.heal-fraction-per-level", 0.03) * lifeSteal);
        }

        int shockwave = level(weapon, EquipmentEnchantment.SHOCKWAVE);
        if (roll(shockwave, value("weapon.shockwave.chance-per-level", 0.012))) {
            knockbackNearby(player, target.getLocation(), 3.0, 0.5 + shockwave * 0.12);
        }

        int cleave = level(weapon, EquipmentEnchantment.CLEAVE);
        if (roll(cleave, value("weapon.cleave.chance-per-level", 0.018))) {
            damageNearby(player, target.getLocation(), 3.0, damage * Math.min(0.75, cleave * 0.10));
        }

        int chainLightning = level(weapon, EquipmentEnchantment.CHAIN_LIGHTNING);
        if (roll(chainLightning, value("weapon.chain-lightning.chance-per-level", 0.012))) {
            chainLightning(player, target, chainLightning, damage * 0.25);
        }

        int meteor = level(weapon, EquipmentEnchantment.METEOR_STRIKE);
        if (roll(meteor, value("weapon.meteor-strike.chance-per-level", 0.008))) {
            target.getWorld().spawnParticle(Particle.FLAME, target.getLocation(), 45, 1.0, 1.4, 1.0, .04);
            damageNearby(player, target.getLocation(), 3.5, meteor * 1.5);
        }

        int voidPulse = level(weapon, EquipmentEnchantment.VOID_PULSE);
        if (roll(voidPulse, value("weapon.void-pulse.chance-per-level", 0.01))) {
            target.addPotionEffect(new PotionEffect(PotionEffectType.WEAKNESS, 40 + voidPulse * 10, Math.min(2, voidPulse - 1)));
            target.getWorld().spawnParticle(Particle.PORTAL, target.getLocation().add(0, 1, 0), 35, .5, .8, .5, .1);
        }

        int disarm = level(weapon, EquipmentEnchantment.DISARM);
        if (target instanceof Player targetPlayer
                && roll(disarm, value("weapon.disarm.chance-per-level", 0.006))) {
            ItemStack held = targetPlayer.getInventory().getItemInMainHand();
            if (!held.getType().isAir()) {
                targetPlayer.getInventory().setItemInMainHand(null);
                targetPlayer.getWorld().dropItemNaturally(targetPlayer.getLocation(), held);
            }
        }

        event.setDamage(damage);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onEntityDeath(EntityDeathEvent event) {
        Player killer = event.getEntity().getKiller();
        if (killer == null) {
            return;
        }

        ItemStack weapon = killer.getInventory().getItemInMainHand();
        if (!equipmentService.isExoEquipment(weapon) || !canUse(killer, weapon)) {
            return;
        }

        int soulHarvest = level(weapon, EquipmentEnchantment.SOUL_HARVEST);
        if (soulHarvest <= 0) {
            return;
        }

        double heal = value("weapon.soul-harvest.heal-per-level", 0.5D) * soulHarvest;
        heal(killer, heal);
        double absorption = Math.min(20.0D, killer.getAbsorptionAmount()
                + value("weapon.soul-harvest.absorption-per-level", 0.25D) * soulHarvest);
        killer.setAbsorptionAmount(absorption);
        killer.spawnParticle(Particle.SOUL, event.getEntity().getLocation().add(0, 1, 0), 18, .35, .55, .35, .04);
        killer.playSound(killer.getLocation(), Sound.PARTICLE_SOUL_ESCAPE, .65F, 1.2F);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPlayerDamage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }

        double damage = event.getDamage();

        int reinforced = totalArmorLevel(player, EquipmentEnchantment.REINFORCED);
        if (reinforced > 0) {
            damage *= Math.max(
                    value("armor.reinforced.minimum-damage-multiplier", 0.55),
                    1.0 - reinforced * value("armor.reinforced.reduction-per-level", 0.025)
            );
        }

        int plasmaResistance = totalArmorLevel(player, EquipmentEnchantment.PLASMA_RESISTANCE);
        if (plasmaResistance > 0 && isPlasmaDamage(event.getCause())) {
            damage *= Math.max(0.20, 1.0 - plasmaResistance * value("armor.plasma-resistance.reduction-per-level", 0.04));
        }

        ItemStack boots = player.getInventory().getBoots();
        int feather = canUse(player, boots)
                ? level(boots, EquipmentEnchantment.FEATHER_CORE)
                : 0;
        if (event.getCause() == EntityDamageEvent.DamageCause.FALL && feather > 0) {
            damage *= Math.max(0.0, 1.0 - feather * value("boots.feather-core.reduction-per-level", 0.15));
        }

        int stability = totalArmorLevel(player, EquipmentEnchantment.STABILITY);
        if (stability > 0 && event.getCause() == EntityDamageEvent.DamageCause.FLY_INTO_WALL) {
            damage *= Math.max(0.0, 1.0 - stability * 0.15);
        }

        int reactive = totalArmorLevel(player, EquipmentEnchantment.REACTIVE_ARMOR);
        if (reactive > 0 && roll(reactive, value("chestplate.reactive-armor.chance-per-level", 0.012))) {
            damage *= Math.max(0.25, 1.0 - reactive * 0.08);
            player.getWorld().spawnParticle(Particle.WAX_ON, player.getLocation().add(0, 1, 0), 25, .4, .7, .4, .05);
        }

        int shield = totalArmorLevel(player, EquipmentEnchantment.ENERGY_SHIELD);
        if (roll(shield, value("armor.energy-shield.chance-per-level", 0.008))
                && ready(player, "energy-shield", longValue("armor.energy-shield.cooldown-ms", 6000L))) {
            player.setAbsorptionAmount(Math.min(20.0, player.getAbsorptionAmount() + shield));
            player.playSound(player.getLocation(), Sound.BLOCK_BEACON_ACTIVATE, .6f, 1.5f);
        }

        int regeneration = totalArmorLevel(player, EquipmentEnchantment.REGENERATION_CORE);
        if (roll(regeneration, value("armor.regeneration-core.chance-per-level", 0.008))) {
            player.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, 40 + regeneration * 5, Math.min(2, regeneration / 8)));
        }

        int damageConverter = totalArmorLevel(player, EquipmentEnchantment.DAMAGE_CONVERTER);
        if (roll(damageConverter, value("chestplate.damage-converter.chance-per-level", 0.008))) {
            heal(player, damage * Math.min(0.50, damageConverter * 0.025));
        }

        double projectedHealth = player.getHealth() - damage;

        int lastStand = totalArmorLevel(player, EquipmentEnchantment.LAST_STAND);
        if (lastStand > 0
                && projectedHealth <= maxHealth(player) * value("armor.last-stand.health-threshold", 0.25)
                && ready(player, "last-stand", longValue("armor.last-stand.cooldown-ms", 15000L))) {
            player.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, 60 + lastStand * 5, Math.min(3, lastStand / 4)));
        }

        int emergencyBarrier = totalArmorLevel(player, EquipmentEnchantment.EMERGENCY_BARRIER);
        if (emergencyBarrier > 0
                && projectedHealth <= maxHealth(player) * 0.20
                && ready(player, "emergency-barrier", longValue("armor.emergency-barrier.cooldown-ms", 30000L))) {
            player.setAbsorptionAmount(Math.min(20.0, player.getAbsorptionAmount() + 2.0 + emergencyBarrier));
            player.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, 80, Math.min(3, emergencyBarrier / 4)));
            player.playSound(player.getLocation(), Sound.ITEM_SHIELD_BLOCK, 1.0f, 0.8f);
        }

        int unbreakableWill = totalArmorLevel(player, EquipmentEnchantment.UNBREAKABLE_WILL);
        if (unbreakableWill > 0
                && projectedHealth <= 0.0
                && ready(player, "unbreakable-will", longValue("armor.unbreakable-will.cooldown-ms", 60000L))) {
            event.setCancelled(true);
            player.setHealth(Math.min(maxHealth(player), 1.0 + unbreakableWill));
            player.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, 100, 1));
            player.getWorld().spawnParticle(Particle.TOTEM_OF_UNDYING, player.getLocation().add(0, 1, 0), 50, .6, 1.0, .6, .1);
            player.playSound(player.getLocation(), Sound.ITEM_TOTEM_USE, 1.0f, 1.0f);
            return;
        }

        int coreOverload = totalArmorLevel(player, EquipmentEnchantment.CORE_OVERLOAD);
        if (coreOverload > 0 && projectedHealth <= maxHealth(player) * 0.30
                && ready(player, "core-overload", 12000L)) {
            player.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, 80 + coreOverload * 10, Math.min(2, coreOverload / 3)));
            player.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 80 + coreOverload * 10, Math.min(2, coreOverload / 3)));
        }

        int phaseStep = totalArmorLevel(player, EquipmentEnchantment.PHASE_STEP);
        if (phaseStep > 0 && roll(phaseStep, 0.006) && ready(player, "phase-step", 6000L)) {
            event.setCancelled(true);
            player.getWorld().spawnParticle(Particle.PORTAL, player.getLocation().add(0, 1, 0), 30, .4, .8, .4, .1);
            return;
        }

        int guardian = totalArmorLevel(player, EquipmentEnchantment.GUARDIAN);
        if (guardian > 0 && projectedHealth <= maxHealth(player) * 0.40 && ready(player, "guardian", 12000L)) {
            for (Entity nearby : player.getNearbyEntities(4, 3, 4)) {
                if (nearby instanceof LivingEntity living && nearby != player) {
                    Vector away = living.getLocation().toVector().subtract(player.getLocation().toVector());
                    if (away.lengthSquared() > 0.01) {
                        living.setVelocity(away.normalize().multiply(0.7 + guardian * 0.03).setY(0.3));
                    }
                }
            }
        }

        event.setDamage(Math.max(0.0, damage));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onFallLanding(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player player)
                || event.getCause() != EntityDamageEvent.DamageCause.FALL) {
            return;
        }

        int shockLanding = totalArmorLevel(player, EquipmentEnchantment.SHOCK_LANDING);
        if (shockLanding <= 0 || !ready(player, "shock-landing", 2500L)) {
            return;
        }

        double radius = 2.5 + shockLanding * 0.35;
        damageNearby(player, player.getLocation(), radius, 1.0 + shockLanding * 0.8);
        knockbackNearby(player, player.getLocation(), radius, 0.5 + shockLanding * 0.08);
        player.getWorld().spawnParticle(Particle.BLOCK, player.getLocation(), 35, 1.0, .1, 1.0, .1, player.getLocation().getBlock().getBlockData());
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onArmorRetaliation(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Player player)
                || !(event.getDamager() instanceof LivingEntity attacker)) {
            return;
        }

        int thorns = totalArmorLevel(player, EquipmentEnchantment.THORNS_PULSE);
        if (roll(thorns, 0.012)) {
            attacker.damage(Math.max(1.0, thorns * 0.6), player);
            attacker.getWorld().spawnParticle(Particle.DAMAGE_INDICATOR, attacker.getLocation().add(0, 1, 0), 12, .3, .5, .3, .05);
        }

        int earthquake = totalArmorLevel(player, EquipmentEnchantment.EARTHQUAKE);
        if (roll(earthquake, 0.008) && ready(player, "earthquake", 5000L)) {
            damageNearby(player, player.getLocation(), 3.5, earthquake * 0.6);
            knockbackNearby(player, player.getLocation(), 3.5, 0.6 + earthquake * 0.05);
        }

        int guardianPulse = totalArmorLevel(player, EquipmentEnchantment.GUARDIAN_PULSE);
        if (roll(guardianPulse, 0.008) && ready(player, "guardian-pulse", 5000L)) {
            attacker.addPotionEffect(new PotionEffect(PotionEffectType.WEAKNESS, 50 + guardianPulse * 10, Math.min(2, guardianPulse / 2)));
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onMove(PlayerMoveEvent event) {
        Player player = event.getPlayer();
        if (event.getTo() == null) {
            return;
        }

        if (player.isOnGround() && !event.getTo().getBlock().isLiquid()) {
            lastSafeLocations.put(player.getUniqueId(), event.getTo().clone());
        }

        int momentum = totalArmorLevel(player, EquipmentEnchantment.MOMENTUM);
        if (momentum > 0 && event.getFrom().distanceSquared(event.getTo()) > 0.0025) {
            player.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 30, Math.min(2, Math.max(0, momentum / 5)), true, false, true));
        }

        int kinetic = totalArmorLevel(player, EquipmentEnchantment.KINETIC_CHARGE);
        if (kinetic > 0 && player.isSprinting()) {
            player.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, 30, Math.min(1, kinetic / 6), true, false, true));
        }

        int trailblazer = totalArmorLevel(player, EquipmentEnchantment.TRAILBLAZER);
        if (trailblazer > 0 && player.isSprinting() && ThreadLocalRandom.current().nextInt(3) == 0) {
            player.getWorld().spawnParticle(Particle.FLAME, player.getLocation().add(0, .1, 0), 2, .15, .05, .15, .01);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDoubleJump(PlayerToggleFlightEvent event) {
        Player player = event.getPlayer();
        if (player.getGameMode() == GameMode.CREATIVE || player.getGameMode() == GameMode.SPECTATOR) {
            return;
        }

        int doubleJump = totalArmorLevel(player, EquipmentEnchantment.DOUBLE_JUMP);
        int rocketJump = totalArmorLevel(player, EquipmentEnchantment.ROCKET_JUMP);
        if (doubleJump <= 0 && rocketJump <= 0) {
            return;
        }

        event.setCancelled(true);
        player.setFlying(false);
        player.setAllowFlight(false);

        if (rocketJump > 0 && ready(player, "rocket-jump", Math.max(1800L, 5000L - rocketJump * 450L))) {
            Vector launch = player.getLocation().getDirection().multiply(0.65 + rocketJump * 0.06);
            launch.setY(0.95 + rocketJump * 0.08);
            player.setVelocity(launch);
            player.spawnParticle(Particle.FLAME, player.getLocation(), 28, .30, .15, .30, .08);
            player.spawnParticle(Particle.CLOUD, player.getLocation(), 22, .35, .12, .35, .06);
            player.playSound(player.getLocation(), Sound.ENTITY_FIREWORK_ROCKET_LAUNCH, .9F, 1.1F);
            return;
        }

        if (doubleJump <= 0 || !ready(player, "double-jump", Math.max(1200L, 3500L - doubleJump * 350L))) {
            return;
        }

        Vector direction = player.getLocation().getDirection().multiply(0.45 + doubleJump * 0.04);
        direction.setY(0.65 + doubleJump * 0.04);
        player.setVelocity(direction);
        player.spawnParticle(Particle.CLOUD, player.getLocation(), 20, .3, .1, .3, .05);
        player.playSound(player.getLocation(), Sound.ENTITY_BREEZE_JUMP, .8f, 1.25f);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onSneak(PlayerToggleSneakEvent event) {
        if (!event.isSneaking()) {
            return;
        }

        Player player = event.getPlayer();
        int dash = totalArmorLevel(player, EquipmentEnchantment.DASH);
        if (dash <= 0 || !player.isSprinting() || !ready(player, "dash", Math.max(900L, 3000L - dash * 300L))) {
            return;
        }

        Vector velocity = player.getLocation().getDirection().normalize().multiply(1.0 + dash * 0.12);
        velocity.setY(Math.max(0.12, velocity.getY()));
        player.setVelocity(velocity);
        player.getWorld().spawnParticle(Particle.CLOUD, player.getLocation(), 14, .25, .2, .25, .04);
        player.playSound(player.getLocation(), Sound.ENTITY_BREEZE_WIND_BURST, .7f, 1.3f);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onVoidDamage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player player)
                || event.getCause() != EntityDamageEvent.DamageCause.VOID) {
            return;
        }

        int voidStep = totalArmorLevel(player, EquipmentEnchantment.VOID_STEP);
        Location safe = lastSafeLocations.get(player.getUniqueId());
        if (voidStep <= 0 || safe == null || !ready(player, "void-step", 30000L)) {
            return;
        }

        event.setCancelled(true);
        player.teleport(safe);
        player.setFallDistance(0.0f);
        player.getWorld().spawnParticle(Particle.PORTAL, player.getLocation().add(0, 1, 0), 50, .6, 1.0, .6, .15);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBlockBreak(BlockBreakEvent event) {
        Player player = event.getPlayer();
        int miningAura = totalArmorLevel(player, EquipmentEnchantment.MINING_AURA);
        if (miningAura > 0) {
            player.addPotionEffect(new PotionEffect(PotionEffectType.HASTE, 50, Math.min(3, Math.max(0, miningAura / 5)), true, false, true));
        }

        int experienceSensor = totalArmorLevel(player, EquipmentEnchantment.EXPERIENCE_SENSOR);
        if (experienceSensor > 0
                && ThreadLocalRandom.current().nextDouble() < Math.min(0.50D, experienceSensor * value("helmet.experience-sensor.chance-per-level", 0.03D))) {
            long bonus = Math.max(1L, Math.round(experienceSensor * value("helmet.experience-sensor.mining-xp-per-level", 1.0D)));
            profileService.addMiningExperience(player, bonus);
            player.spawnParticle(Particle.HAPPY_VILLAGER, event.getBlock().getLocation().add(.5, .5, .5), 5, .2, .2, .2, 0.0D);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        UUID id = event.getPlayer().getUniqueId();
        lastSafeLocations.remove(id);
        rampageStacks.remove(id);
        rampageExpires.remove(id);
        cooldowns.keySet().removeIf(key -> key.toString().startsWith(id.toString()));
    }

    private void startPassiveTask() {
        new BukkitRunnable() {
            @Override
            public void run() {
                for (Player player : plugin.getServer().getOnlinePlayers()) {
                    applyPassiveEffects(player);
                }
            }
        }.runTaskTimer(plugin, 20L, 20L);
    }

    private void applyPassiveEffects(Player player) {
        int targetScanner = totalArmorLevel(player, EquipmentEnchantment.TARGET_SCANNER);
        if (targetScanner > 0) {
            double radius = 6.0D + targetScanner * 2.0D;
            for (Entity entity : player.getNearbyEntities(radius, radius, radius)) {
                if (entity instanceof LivingEntity living && entity != player && (entity instanceof Monster || entity instanceof Player)) {
                    Location scan = living.getLocation().add(0, living.getHeight() + .25D, 0);
                    player.spawnParticle(Particle.ELECTRIC_SPARK, scan, 3, .15, .15, .15, .01D);
                }
            }
        }

        int treasureVision = totalArmorLevel(player, EquipmentEnchantment.TREASURE_VISION);
        if (treasureVision > 0) {
            showNearbyTreasure(player, Math.min(12, 4 + treasureVision));
        }

        int energyReserve = totalArmorLevel(player, EquipmentEnchantment.ENERGY_RESERVE);
        if (energyReserve > 0) {
            double targetAbsorption = Math.min(10.0D, energyReserve * value("leggings.energy-reserve.absorption-per-level", 0.5D));
            if (player.getAbsorptionAmount() < targetAbsorption) {
                player.setAbsorptionAmount(targetAbsorption);
            }
        }

        int nightVision = totalArmorLevel(player, EquipmentEnchantment.NIGHT_VISION);
        if (nightVision > 0) {
            addPassive(player, PotionEffectType.NIGHT_VISION, 240, 0);
        }

        int oxygen = totalArmorLevel(player, EquipmentEnchantment.OXYGEN_RECYCLER);
        if (oxygen > 0) {
            addPassive(player, PotionEffectType.WATER_BREATHING, 240, 0);
        }

        int mindShield = totalArmorLevel(player, EquipmentEnchantment.MIND_SHIELD);
        if (mindShield > 0) {
            player.removePotionEffect(PotionEffectType.NAUSEA);
            player.removePotionEffect(PotionEffectType.BLINDNESS);
        }

        int speed = totalArmorLevel(player, EquipmentEnchantment.SPEED_BOOST);
        if (speed > 0) {
            addPassive(player, PotionEffectType.SPEED, 40, Math.min(3, Math.max(0, speed / 5)));
        }

        int adrenaline = totalArmorLevel(player, EquipmentEnchantment.ADRENALINE);
        if (adrenaline > 0 && healthFraction(player) <= 0.35) {
            addPassive(player, PotionEffectType.SPEED, 40, Math.min(3, Math.max(0, adrenaline / 3)));
        }

        int lavaWalker = totalArmorLevel(player, EquipmentEnchantment.LAVA_WALKER);
        if (lavaWalker > 0) {
            addPassive(player, PotionEffectType.FIRE_RESISTANCE, 240, 0);
        }

        int gravity = totalArmorLevel(player, EquipmentEnchantment.GRAVITY_CONTROL);
        if (gravity > 0 && !player.isOnGround()) {
            addPassive(player, PotionEffectType.SLOW_FALLING, 40, 0);
        }

        int magnet = totalArmorLevel(player, EquipmentEnchantment.MAGNET);
        if (magnet > 0) {
            double radius = 2.5 + magnet * 0.75;
            for (Entity entity : player.getNearbyEntities(radius, radius, radius)) {
                if (!(entity instanceof Item item) || item.getPickupDelay() > 20) {
                    continue;
                }
                Vector direction = player.getEyeLocation().toVector().subtract(item.getLocation().toVector());
                if (direction.lengthSquared() > 0.01) {
                    item.setVelocity(direction.normalize().multiply(0.22 + magnet * 0.02));
                }
            }
        }

        int threat = totalArmorLevel(player, EquipmentEnchantment.THREAT_DETECTION);
        if (threat > 0 && hasNearbyMonster(player, 5.0 + threat)) {
            addPassive(player, PotionEffectType.RESISTANCE, 40, Math.min(1, threat / 4));
        }

        int doubleJump = totalArmorLevel(player, EquipmentEnchantment.DOUBLE_JUMP);
        int rocketJump = totalArmorLevel(player, EquipmentEnchantment.ROCKET_JUMP);
        if ((doubleJump > 0 || rocketJump > 0)
                && player.isOnGround()
                && player.getGameMode() != GameMode.CREATIVE
                && player.getGameMode() != GameMode.SPECTATOR) {
            player.setAllowFlight(true);
        }
    }

    private void showNearbyTreasure(Player player, int radius) {
        Location base = player.getLocation();
        int maxMarkers = 24;
        int shown = 0;
        for (int x = -radius; x <= radius && shown < maxMarkers; x++) {
            for (int y = -Math.min(4, radius); y <= Math.min(4, radius) && shown < maxMarkers; y++) {
                for (int z = -radius; z <= radius && shown < maxMarkers; z++) {
                    Material material = base.getWorld().getBlockAt(
                            base.getBlockX() + x, base.getBlockY() + y, base.getBlockZ() + z).getType();
                    if (!isTreasureMaterial(material)) {
                        continue;
                    }
                    Location marker = new Location(base.getWorld(), base.getBlockX() + x + .5D,
                            base.getBlockY() + y + .7D, base.getBlockZ() + z + .5D);
                    player.spawnParticle(Particle.END_ROD, marker, 2, .08, .12, .08, 0.0D);
                    shown++;
                }
            }
        }
    }

    private boolean isTreasureMaterial(Material material) {
        String name = material.name();
        return name.endsWith("_ORE")
                || material == Material.ANCIENT_DEBRIS
                || material == Material.CHEST
                || material == Material.TRAPPED_CHEST
                || material == Material.BARREL
                || material == Material.ENDER_CHEST;
    }

    private int totalArmorLevel(Player player, EquipmentEnchantment enchantment) {
        int total = 0;
        for (ItemStack item : player.getInventory().getArmorContents()) {
            if (canUse(player, item)) {
                total += level(item, enchantment);
            }
        }
        return total;
    }

    private int level(ItemStack item, EquipmentEnchantment enchantment) {
        return equipmentService.enchantmentLevel(item, enchantment);
    }

    private boolean canUse(Player player, ItemStack item) {
        if (!equipmentService.isExoEquipment(item)) {
            return false;
        }
        int miningLevel = profileService.get(player).miningLevel();
        return equipmentService.meetsMiningLevel(item, miningLevel);
    }

    private boolean roll(int level, double perLevel) {
        return level > 0
                && ThreadLocalRandom.current().nextDouble()
                < Math.min(0.75, level * perLevel);
    }

    private boolean ready(Player player, String effect, long cooldownMillis) {
        String keyText = player.getUniqueId() + ":" + effect;
        UUID key = UUID.nameUUIDFromBytes(keyText.getBytes(java.nio.charset.StandardCharsets.UTF_8));
        long now = System.currentTimeMillis();
        long until = cooldowns.getOrDefault(key, 0L);
        if (until > now) {
            return false;
        }
        cooldowns.put(key, now + cooldownMillis);
        return true;
    }

    private int currentRampageStacks(Player player) {
        UUID id = player.getUniqueId();
        if (rampageExpires.getOrDefault(id, 0L) < System.currentTimeMillis()) {
            rampageStacks.remove(id);
            rampageExpires.remove(id);
            return 0;
        }
        return rampageStacks.getOrDefault(id, 0);
    }

    private double maxHealth(LivingEntity entity) {
        var attribute = entity.getAttribute(Attribute.MAX_HEALTH);
        return attribute == null ? 20.0 : attribute.getValue();
    }

    private double healthFraction(LivingEntity entity) {
        return maxHealth(entity) <= 0.0 ? 1.0 : entity.getHealth() / maxHealth(entity);
    }

    private void heal(Player player, double amount) {
        if (amount <= 0.0) {
            return;
        }
        player.setHealth(Math.min(maxHealth(player), player.getHealth() + amount));
    }

    private void damageNearby(Player source, Location center, double radius, double damage) {
        for (Entity nearby : center.getWorld().getNearbyEntities(center, radius, radius, radius)) {
            if (nearby instanceof LivingEntity living && nearby != source) {
                living.damage(Math.max(0.0, damage), source);
            }
        }
    }

    private void knockbackNearby(Player source, Location center, double radius, double strength) {
        for (Entity nearby : center.getWorld().getNearbyEntities(center, radius, radius, radius)) {
            if (!(nearby instanceof LivingEntity living) || nearby == source) {
                continue;
            }
            Vector away = living.getLocation().toVector().subtract(center.toVector());
            if (away.lengthSquared() > 0.01) {
                living.setVelocity(away.normalize().multiply(strength).setY(0.25));
            }
        }
    }

    private void chainLightning(Player source, LivingEntity first, int level, double damage) {
        LivingEntity current = first;
        int jumps = Math.min(4, 1 + level / 2);
        for (int i = 0; i < jumps; i++) {
            LivingEntity next = null;
            double nearest = Double.MAX_VALUE;
            for (Entity nearby : current.getNearbyEntities(4, 3, 4)) {
                if (nearby instanceof LivingEntity living && living != source && living != current) {
                    double distance = living.getLocation().distanceSquared(current.getLocation());
                    if (distance < nearest) {
                        nearest = distance;
                        next = living;
                    }
                }
            }
            if (next == null) {
                break;
            }
            next.damage(Math.max(1.0, damage), source);
            next.getWorld().spawnParticle(Particle.ELECTRIC_SPARK, next.getLocation().add(0, 1, 0), 16, .3, .5, .3, .08);
            current = next;
        }
    }

    private boolean isPlasmaDamage(EntityDamageEvent.DamageCause cause) {
        return cause == EntityDamageEvent.DamageCause.FIRE
                || cause == EntityDamageEvent.DamageCause.FIRE_TICK
                || cause == EntityDamageEvent.DamageCause.LAVA
                || cause == EntityDamageEvent.DamageCause.LIGHTNING
                || cause == EntityDamageEvent.DamageCause.MAGIC
                || cause == EntityDamageEvent.DamageCause.DRAGON_BREATH;
    }

    private boolean hasNearbyMonster(Player player, double radius) {
        for (Entity entity : player.getNearbyEntities(radius, radius, radius)) {
            if (entity instanceof Monster) {
                return true;
            }
        }
        return false;
    }

    private void addPassive(Player player, PotionEffectType type, int duration, int amplifier) {
        player.addPotionEffect(new PotionEffect(type, duration, Math.max(0, amplifier), true, false, true));
    }

    private void effect(Location location, Particle particle, Sound sound) {
        location.getWorld().spawnParticle(particle, location.add(0, 1, 0), 18, .35, .5, .35, .05);
        location.getWorld().playSound(location, sound, .7f, 1.2f);
    }

    private double value(String path, double fallback) {
        return plugin.getConfig().getDouble("equipment-effects." + path, fallback);
    }

    private long longValue(String path, long fallback) {
        return plugin.getConfig().getLong("equipment-effects." + path, fallback);
    }
}
