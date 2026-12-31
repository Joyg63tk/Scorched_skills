package net.scorchedskills.armor;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.scorchedskills.ScorchedSkills;
import net.scorchedskills.arcana.Mana;
import net.scorchedskills.arcana.SkillSlots;
import net.scorchedskills.armor.SetPiece.Part;
import net.scorchedskills.element.Element;
import net.scorchedskills.element.ElementAttributes;
import net.scorchedskills.element.HolyDamage;
import net.scorchedskills.element.LightningStrike;
import net.scorchedskills.event.Movement;
import net.scorchedskills.event.Triggers;
import net.scorchedskills.network.ModNetwork;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/** The lightning set, which wants its wearer to keep moving. */
@EventBusSubscriber(modid = ScorchedSkills.MODID)
public final class Stormrider {
    public static final int MAX_CHARGES = 3;
    private static final ResourceKey<DamageType> LIGHTNING = ResourceKey.create(Registries.DAMAGE_TYPE, ScorchedSkills.id("lightning"));
    private static final double WATCH_RANGE = 32;
    private static final float MOVING_TAKEN = 0.8f;
    private static final double ARC_RANGE = 5;
    private static final float ARC_SHARE = 0.2f;
    private static final double BLOCKS_PER_MANA = 4;
    private static final float CELL_MANA_PER_SECOND = 2.5f;
    /** Farther in one tick is a teleport and not a movement. */
    private static final double TELEPORT = 3;
    private static final double SPEED = 0.1, STRIKES = 0.2;
    private static final double BLOCKS_PER_CHARGE = 10;
    private static final float CHARGE_SHARE = 0.25f;
    /** Eight blocks, and then the player keeps a little of the speed. */
    private static final int DASH_TICKS = 5;
    private static final double DASH_SPEED = 1.7, DASH_REACH = 2, SPEED_AFTER = 0.3;
    private static final float DASH_DAMAGE = 8, EYE_DAMAGE = 12;

    /** Only touched on the server thread. */
    private static final class State {
        Set<Part> parts = Set.of();
        Vec3 at;
        double moved, ran;
        int charges;
        long chargedShot = Long.MIN_VALUE;
        List<Integer> stalkers = List.of();
        /** Damage of this tick's hits, which the ring and the charges add to at its end: once per shot, however many pellets it has. */
        final Map<LivingEntity, Float> arcs = new HashMap<>(), thunder = new HashMap<>();
        Vec3 dash = Vec3.ZERO;
        int dashTicks;
        final Set<Integer> dashed = new HashSet<>();
        /** Until when a kill by lightning counts as one of the dash. */
        long dashKillsUntil;
    }

    private static final Map<Player, State> STATES = new WeakHashMap<>();

    private Stormrider() {}

    private static State state(Player player) {
        return STATES.computeIfAbsent(player, p -> new State());
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player) tick(player);
    }

    public static void tick(ServerPlayer player) {
        State state = state(player);
        double moved = state.at == null || player.isPassenger() ? 0 : player.position().subtract(state.at).horizontalDistance();
        state.at = player.position();
        if (state.dashTicks > 0) dashOn(player, state);
        strikeOut(player, state);
        Set<Part> parts = ArmorSets.parts(player, ArmorSet.STORMRIDER);
        if (parts.isEmpty() && state.parts.isEmpty()) return;
        state.parts = parts;
        ArmorSets.setBonus(player, Attributes.MOVEMENT_SPEED, "stormrider_2", SPEED, Operation.ADD_MULTIPLIED_TOTAL, parts.size() >= 2);
        ArmorSets.setBonus(player, ElementAttributes.potencyOf(Element.LIGHTNING), "stormrider_2", STRIKES, Operation.ADD_MULTIPLIED_TOTAL, parts.size() >= 2);
        if (moved < TELEPORT) {
            if (parts.contains(Part.TRINKET)) state.moved += moved;
            if (parts.size() >= 4 && player.isSprinting() && state.charges < MAX_CHARGES) state.ran += moved;
        }
        if (parts.size() < 4) state.charges = 0;
        if (state.ran >= BLOCKS_PER_CHARGE) {
            state.ran = 0;
            state.charges++;
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.8f, 0.8f + 0.3f * state.charges);
        }
        if (player.tickCount % 20 == 0) {
            float mana = (float) Math.min(CELL_MANA_PER_SECOND, state.moved / BLOCKS_PER_MANA);
            if (mana > 0) Mana.add(player, mana);
            state.moved = 0;
        }
        if (player.tickCount % 10 == 0 || !parts.contains(Part.HELMET)) {
            List<Integer> stalkers = parts.contains(Part.HELMET) ? stalkers(player).stream().map(Mob::getId).sorted().toList() : List.of();
            if (!stalkers.equals(state.stalkers)) ModNetwork.sendStalkers(player, stalkers);
            state.stalkers = stalkers;
        }
    }

    /** The client forgets the stalkers when it changes dimension, since ids are not the same there. */
    @SubscribeEvent
    public static void onChangeDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        state(event.getEntity()).stalkers = List.of();
        if (event.getEntity() instanceof ServerPlayer player) ModNetwork.sendStalkers(player, List.of());
    }

    // Weathervane Goggles

    /** The mobs near the player that are after them. Whoever hides with invisibility stays hidden. */
    public static List<Mob> stalkers(Player player) {
        return player.level().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(WATCH_RANGE),
                mob -> mob.isAlive() && mob.getTarget() == player && !mob.isInvisibleTo(player));
    }

    // Live-Wire Chaps

    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        if ((player.isSprinting() || !player.onGround() && !player.isPassenger()) && ArmorSets.parts(player, ArmorSet.STORMRIDER).contains(Part.LEGGINGS)) {
            event.setAmount(event.getAmount() * MOVING_TAKEN);
        }
    }

    // Spring Heels: the client jumps by itself

    public static void jumped(ServerPlayer player) {
        if (player.onGround() || !ArmorSets.parts(player, ArmorSet.STORMRIDER).contains(Part.BOOTS)) return;
        player.serverLevel().sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY(), player.getZ(), 8, 0.25, 0.02, 0.25, 0.05);
        player.serverLevel().sendParticles(ParticleTypes.ELECTRIC_SPARK, player.getX(), player.getY(), player.getZ(), 10, 0.3, 0.05, 0.3, 0.1);
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BREEZE_JUMP, SoundSource.PLAYERS, 0.6f, 1.2f);
    }

    @SubscribeEvent
    public static void onFall(LivingFallEvent event) {
        if (event.getEntity() instanceof Player player && ArmorSets.parts(player, ArmorSet.STORMRIDER).contains(Part.BOOTS)) event.setCanceled(true);
    }

    // Copper Band and Rolling Thunder

    static void onShotHit(Player attacker, LivingEntity target, long shot, float damage) {
        Set<Part> parts = ArmorSets.parts(attacker, ArmorSet.STORMRIDER);
        if (parts.isEmpty()) return;
        State state = state(attacker);
        if (parts.contains(Part.RING)) state.arcs.merge(target, damage, Float::sum);
        if (parts.size() < 4) return;
        if (shot != state.chargedShot) {
            if (state.charges <= 0) return;
            state.charges--;
            state.chargedShot = shot;
        }
        state.thunder.merge(target, damage, Float::sum);
    }

    /** How many charges of Rolling Thunder the player has. */
    public static int charges(Player player) {
        State state = STATES.get(player);
        return state == null ? 0 : state.charges;
    }

    /** Deals what this tick's shots add. One shot arcs to one enemy, from the target it hurt most. */
    private static void strikeOut(ServerPlayer player, State state) {
        if (state.arcs.isEmpty() && state.thunder.isEmpty()) return;
        Map<LivingEntity, Float> arcs = Map.copyOf(state.arcs), thunder = Map.copyOf(state.thunder);
        state.arcs.clear();
        state.thunder.clear();
        thunder.forEach((target, damage) -> {
            if (!target.isAlive() || target.level() != player.level()) return;
            shock(player, target, damage * CHARGE_SHARE);
            player.level().playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.TRIDENT_THUNDER.value(), SoundSource.PLAYERS, 0.4f, 1.8f);
        });
        arcs.entrySet().stream().max(Map.Entry.comparingByValue()).ifPresent(hit -> {
            LivingEntity from = hit.getKey();
            if (from.level() != player.level()) return;
            float damage = (float) arcs.values().stream().mapToDouble(Float::doubleValue).sum() * ARC_SHARE;
            Triggers.enemiesNear(player, from.position(), ARC_RANGE, from).stream().filter(e -> !HolyDamage.isAlly(player, e)).findFirst().ifPresent(next -> {
                Vec3 a = from.getBoundingBox().getCenter(), b = next.getBoundingBox().getCenter();
                for (double d = 0; d <= 1; d += 0.1) {
                    Vec3 at = a.lerp(b, d);
                    player.serverLevel().sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y, at.z, 2, 0.05, 0.05, 0.05, 0.02);
                }
                shock(player, next, damage);
            });
        });
    }

    private static void shock(ServerPlayer player, LivingEntity victim, float damage) {
        DamageSource source = new DamageSource(player.registryAccess().holderOrThrow(LIGHTNING), null, player);
        Triggers.asSecondary(() -> HolyDamage.hurtBesides(victim, source, damage));
        player.serverLevel().sendParticles(ParticleTypes.ELECTRIC_SPARK, victim.getX(), victim.getY(0.5), victim.getZ(), 12, 0.3, 0.4, 0.3, 0.2);
    }

    // Arc Dash and Eye of the Storm

    static void dash(ServerPlayer player) {
        State state = state(player);
        state.dash = Vec3.directionFromRotation(0, player.getYRot()).scale(DASH_SPEED);
        state.dashTicks = DASH_TICKS + 1;
        state.dashed.clear();
        state.dashKillsUntil = player.level().getGameTime() + DASH_TICKS + 5;
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BREEZE_SHOOT, SoundSource.PLAYERS, 1f, 1.3f);
    }

    /** One tick of a dash. Mobs don't stop players, so it goes right through them. */
    private static void dashOn(ServerPlayer player, State state) {
        if (!player.isAlive() || !Movement.isFree(player)) {
            state.dashTicks = 0;
            return;
        }
        for (LivingEntity victim : Triggers.enemiesNear(player, player.position(), DASH_REACH, null)) {
            if (!HolyDamage.isAlly(player, victim) && state.dashed.add(victim.getId())) shock(player, victim, DASH_DAMAGE);
        }
        player.serverLevel().sendParticles(ParticleTypes.ELECTRIC_SPARK, player.getX(), player.getY(0.5), player.getZ(), 15, 0.3, 0.5, 0.3, 0.1);
        boolean ends = --state.dashTicks <= 0;
        player.setDeltaMovement(ends ? state.dash.scale(SPEED_AFTER / DASH_SPEED) : state.dash);
        // Tells the player's own client too.
        player.hurtMarked = true;
        player.resetFallDistance();
        if (ends && ArmorSets.hasBonus(player, ArmorSet.STORMRIDER, 6)) {
            LightningStrike.callAt(player, player.position(), (float) (EYE_DAMAGE * ElementAttributes.potency(player, Element.LIGHTNING)));
        }
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer player) || event.getEntity() == player) return;
        State state = STATES.get(player);
        if (state == null || player.level().getGameTime() > state.dashKillsUntil) return;
        if (!event.getSource().is(LIGHTNING) && !event.getSource().is(LightningStrike.STRIKE) || !ArmorSets.hasBonus(player, ArmorSet.STORMRIDER, 6)) return;
        if (SkillSlots.get(player).readyAt().remove(ArmorSet.STORMRIDER.powerKey()) != null) ModNetwork.syncSlots(player);
    }
}
