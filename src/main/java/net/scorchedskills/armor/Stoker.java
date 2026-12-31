package net.scorchedskills.armor;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.scorchedskills.ScorchedSkills;
import net.scorchedskills.SkillsConfig;
import net.scorchedskills.arcana.Mana;
import net.scorchedskills.armor.SetPiece.Part;
import net.scorchedskills.element.Buildup;
import net.scorchedskills.element.Element;
import net.scorchedskills.element.ElementAttributes;
import net.scorchedskills.element.HolyDamage;
import net.scorchedskills.element.StatusBuildup;
import net.scorchedskills.event.Triggers;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/** The fire set, for fights within 8 blocks. The helmet works on the client. */
@EventBusSubscriber(modid = ScorchedSkills.MODID)
public final class Stoker {
    public static final int MAX_PRESSURE = 10;
    private static final double CLOSE = 8;
    private static final float LAVA_TAKEN = 0.5f;
    private static final double SPEED_PER_ENEMY = 0.05, MAX_SPEED = 0.2;
    private static final double RING_DAMAGE = 0.1;
    private static final float PILOT_MANA = 8, PILOT_HEALTH = 2;
    private static final double BURNS = 0.25;
    private static final double PRESSURE_DAMAGE = 0.015, PRESSURE_REDUCTION = 0.01;
    /** Ticks without a hit after which the Pressure is gone. */
    private static final int PRESSURE_LASTS = 80;
    private static final double BURST = 5, BIG_BURST = 8, THROW = 1.5;
    /** Overpressure and spreading fire burn like a fire hit of this much damage. */
    private static final float BURNS_LIKE = 15;
    private static final int SPREADS_FOR = 100;
    private static final double SPREADS_TO = 4, SPREADS_WITHIN = 16;

    /** Only touched on the server thread. */
    private static final class State {
        int pressure;
        long lastHit, lastShot = Long.MIN_VALUE, spreadsUntil;
        Set<Part> parts = Set.of();
    }

    private static final Map<Player, State> STATES = new WeakHashMap<>();

    private Stoker() {}

    private static State state(Player player) {
        return STATES.computeIfAbsent(player, p -> new State());
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player) tick(player);
    }

    public static void tick(ServerPlayer player) {
        State state = state(player);
        Set<Part> parts = ArmorSets.parts(player, ArmorSet.STOKER);
        if (parts.isEmpty() && state.parts.isEmpty()) return;
        boolean bootsChanged = parts.contains(Part.BOOTS) != state.parts.contains(Part.BOOTS);
        state.parts = parts;
        ArmorSets.setBonus(player, ElementAttributes.potencyOf(Element.FIRE), "stoker_2", BURNS, Operation.ADD_MULTIPLIED_TOTAL, parts.size() >= 2);
        if (bootsChanged || player.tickCount % 5 == 0) {
            double speed = !parts.contains(Part.BOOTS) ? 0 : Math.min(MAX_SPEED, SPEED_PER_ENEMY
                    * enemies(player, player.position(), CLOSE, null).stream().filter(LivingEntity::isOnFire).count());
            ArmorSets.setBonus(player, Attributes.MOVEMENT_SPEED, "hot_soles", speed, Operation.ADD_MULTIPLIED_TOTAL, speed > 0);
        }
        // Hissing before the valve can blow.
        if (isValveReady(player) && player.tickCount % 10 == 0) {
            player.serverLevel().sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY(1), player.getZ(), 2, 0.25, 0.1, 0.25, 0.03);
        }
    }

    private static List<LivingEntity> enemies(Player player, Vec3 at, double radius, LivingEntity except) {
        return Triggers.enemiesNear(player, at, radius, except).stream().filter(e -> !HolyDamage.isAlly(player, e)).toList();
    }

    // Asbestos Chaps

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        if (event.getSource().is(DamageTypeTags.IS_FIRE) && ArmorSets.parts(player, ArmorSet.STOKER).contains(Part.LEGGINGS)) {
            if (!event.getSource().is(DamageTypes.LAVA)) {
                event.setCanceled(true);
                return;
            }
            event.setAmount(event.getAmount() * LAVA_TAKEN);
        }
        int pressure = pressure(player);
        if (pressure > 0) event.setAmount((float) (event.getAmount() * (1 - PRESSURE_REDUCTION * pressure)));
    }

    // Cinder Ring and Head of Steam

    static double damageBonus(Player attacker, LivingEntity target) {
        double bonus = PRESSURE_DAMAGE * pressure(attacker);
        return target.isOnFire() && ArmorSets.parts(attacker, ArmorSet.STOKER).contains(Part.RING) ? bonus + RING_DAMAGE : bonus;
    }

    static void onShotHit(Player attacker, LivingEntity target, long shot) {
        if (attacker.distanceToSqr(target) > CLOSE * CLOSE || !ArmorSets.hasBonus(attacker, ArmorSet.STOKER, 4)) return;
        State state = state(attacker);
        int before = pressure(attacker);
        state.lastHit = attacker.level().getGameTime();
        if (shot == state.lastShot) return;
        state.lastShot = shot;
        state.pressure = Math.min(MAX_PRESSURE, before + 1);
        if (state.pressure == MAX_PRESSURE && before < MAX_PRESSURE) {
            attacker.level().playSound(null, attacker.getX(), attacker.getY(), attacker.getZ(), SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 0.6f, 1.6f);
        }
    }

    /** How much Pressure the player has. Works on both sides, but on a client only for its own player. */
    public static int pressure(Player player) {
        if (player.level().isClientSide) return SetCharges.clientPressure();
        State state = STATES.get(player);
        if (state == null || state.pressure == 0) return 0;
        if (player.level().getGameTime() - state.lastHit > PRESSURE_LASTS || !ArmorSets.hasBonus(player, ArmorSet.STOKER, 4)) state.pressure = 0;
        return state.pressure;
    }

    // Overpressure and Blow the Valve

    /** Whether Overpressure is free and larger. */
    static boolean isValveReady(Player player) {
        return pressure(player) >= MAX_PRESSURE && ArmorSets.hasBonus(player, ArmorSet.STOKER, 6);
    }

    static void overpressure(ServerPlayer player) {
        boolean valve = isValveReady(player);
        double radius = valve ? BIG_BURST : BURST;
        Vec3 at = player.position();
        for (LivingEntity victim : enemies(player, at, radius, null)) {
            burn(player, victim);
            victim.knockback(THROW, at.x - victim.getX(), at.z - victim.getZ());
        }
        if (valve) state(player).spreadsUntil = player.level().getGameTime() + SPREADS_FOR;
        ServerLevel level = player.serverLevel();
        // A ring of steam that rolls outward, with sparks in it.
        int jets = (int) (radius * 10);
        for (int i = 0; i < jets; i++) {
            double turn = Math.PI * 2 * i / jets, x = Math.cos(turn), z = Math.sin(turn);
            level.sendParticles(ParticleTypes.CLOUD, at.x + x, at.y + 0.6, at.z + z, 0, x, 0.05, z, radius / 9);
            if (i % 2 == 0) level.sendParticles(ParticleTypes.FLAME, at.x + x, at.y + 0.4, at.z + z, 0, x, 0.1, z, radius / 14);
        }
        level.playSound(null, at.x, at.y, at.z, SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 1.2f, valve ? 0.5f : 0.7f);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 1f, 0.7f);
    }

    private static void burn(Player player, LivingEntity victim) {
        if (victim.fireImmune() || victim instanceof Player && !SkillsConfig.STATUS_ON_PLAYERS.get()) return;
        StatusBuildup.ignite(victim, player, Buildup.get(victim), BURNS_LIKE);
    }

    // Pilot Light and the spreading fire

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onDeath(LivingDeathEvent event) {
        LivingEntity dead = event.getEntity();
        if (!(dead.level() instanceof ServerLevel level) || !dead.isOnFire()) return;
        for (Player player : List.copyOf(level.players())) onBurningDeath(player, dead);
    }

    public static void onBurningDeath(Player player, LivingEntity dead) {
        double distance = player.distanceTo(dead);
        if (player == dead || !player.isAlive() || player.isSpectator() || distance > SPREADS_WITHIN) return;
        if (!(dead instanceof Enemy) && dead.getLastHurtByMob() != player || HolyDamage.isAlly(player, dead)) return;
        if (distance <= CLOSE && ArmorSets.parts(player, ArmorSet.STOKER).contains(Part.TRINKET)) {
            Mana.add(player, PILOT_MANA);
            player.heal(PILOT_HEALTH);
        }
        State state = STATES.get(player);
        if (state == null || state.spreadsUntil <= player.level().getGameTime()) return;
        for (LivingEntity next : enemies(player, dead.position(), SPREADS_TO, dead)) burn(player, next);
    }
}
