package net.scorchedskills.armor;

import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.VanillaGameEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.scorchedskills.ScorchedSkills;
import net.scorchedskills.SkillsConfig;
import net.scorchedskills.arcana.Mana;
import net.scorchedskills.armor.SetPiece.Part;
import net.scorchedskills.compat.ScorchedGunsCompat;
import net.scorchedskills.element.Element;
import net.scorchedskills.element.ElementAttributes;
import net.scorchedskills.element.StatusBuildup;
import net.scorchedskills.event.Triggers;
import net.scorchedskills.gem.Leech;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/** The toxic set, which wins long fights with statuses. */
@EventBusSubscriber(modid = ScorchedSkills.MODID)
public final class PlagueDoctor {
    private static final float SICK_DAMAGE = 0.85f;
    private static final double RING_DAMAGE = 0.03, RING_MAX = 0.15;
    private static final float LEECH_HEALTH = 0.1f, LEECH_MANA = 0.25f, LEECH_MANA_PER_SECOND = 3;
    private static final double POISON_LASTS = 0.4;
    private static final float POISON_DAMAGE = 1.15f;
    private static final double SPREADS_TO = 5;
    private static final double CLOUD_REACH = 24;

    /** Only touched on the server thread. */
    private static final class State {
        Set<Part> parts = Set.of();
        long leechSecond;
        float leeched;
    }

    private static final Map<Player, State> STATES = new WeakHashMap<>();

    private PlagueDoctor() {}

    private static State state(Player player) {
        return STATES.computeIfAbsent(player, p -> new State());
    }

    private static boolean wears(LivingEntity who, Part part) {
        return who instanceof Player player && ArmorSets.parts(player, ArmorSet.PLAGUE_DOCTOR).contains(part);
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player) tick(player);
    }

    public static void tick(ServerPlayer player) {
        State state = state(player);
        Set<Part> parts = ArmorSets.parts(player, ArmorSet.PLAGUE_DOCTOR);
        if (parts.isEmpty() && state.parts.isEmpty()) return;
        state.parts = parts;
        ArmorSets.setBonus(player, ElementAttributes.potencyOf(Element.TOXIC), "plague_doctor_2", POISON_LASTS, Operation.ADD_MULTIPLIED_TOTAL, parts.size() >= 2);
        ArmorSets.setBonus(player, Attributes.MOVEMENT_EFFICIENCY, "gravedigger", 1, Operation.ADD_VALUE, parts.contains(Part.BOOTS));
        if (parts.contains(Part.HELMET)) List.copyOf(player.getActiveEffects()).stream().map(MobEffectInstance::getEffect).filter(PlagueDoctor::isPoison).forEach(player::removeEffect);
    }

    // Beaked Mask

    private static boolean isPoison(Holder<MobEffect> effect) {
        return effect.is(MobEffects.POISON) || ScorchedGunsCompat.isToxicGas(effect);
    }

    @SubscribeEvent
    public static void onEffect(MobEffectEvent.Applicable event) {
        if (isPoison(event.getEffectInstance().getEffect()) && wears(event.getEntity(), Part.HELMET)) event.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY);
    }

    // Gravedigger Boots

    /** Whether this block holds the player back. Works on both sides, since players move themselves. */
    public static boolean walksThrough(Player player, BlockState block) {
        return !block.is(Blocks.POWDER_SNOW) && wears(player, Part.BOOTS);
    }

    @SubscribeEvent
    public static void onGameEvent(VanillaGameEvent event) {
        if ((event.getVanillaEvent().is(GameEvent.STEP) || event.getVanillaEvent().is(GameEvent.HIT_GROUND))
                && event.getCause() instanceof Player player && wears(player, Part.BOOTS)) event.setCanceled(true);
    }

    // Waxed Breeches, and what the poison and the cloud do to damage

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        LivingEntity target = event.getEntity();
        if (target.level().isClientSide) return;
        if (event.getSource().is(Tags.DamageTypes.IS_POISON)) {
            if (wears(target, Part.HELMET)) event.setCanceled(true);
            Player doctor = poisoner(target);
            if (doctor != null && ArmorSets.hasBonus(doctor, ArmorSet.PLAGUE_DOCTOR, 2)) event.setAmount(event.getAmount() * POISON_DAMAGE);
        }
        if (!(event.getSource().getEntity() instanceof LivingEntity attacker) || attacker == target) return;
        if (Miasma.isInside(attacker)) event.setAmount(event.getAmount() * SICK_DAMAGE);
        if (wears(target, Part.LEGGINGS) && carriesStatusOf(attacker, (Player) target)) event.setAmount(event.getAmount() * SICK_DAMAGE);
    }

    private static boolean carriesStatusOf(LivingEntity sick, Player doctor) {
        if (sick.isOnFire() && sick.getLastHurtByMob() == doctor) return true;
        for (Element element : Element.values()) {
            if (element.effect() != null && sick.hasEffect(element.effect()) && Triggers.appliedBy(sick, element.effect()) == doctor) return true;
        }
        return false;
    }

    // Vector Ring

    static double damageBonus(Player attacker, LivingEntity target) {
        if (!wears(attacker, Part.RING)) return 0;
        int statuses = target.isOnFire() ? 1 : 0;
        for (Element element : Element.values()) if (element.effect() != null && target.hasEffect(element.effect())) statuses++;
        return Math.min(RING_MAX, RING_DAMAGE * statuses);
    }

    // The poison: Leech Jar and No Known Cure

    /** The player whose poison is on this one, or null. */
    @Nullable
    private static Player poisoner(LivingEntity sick) {
        return sick.hasEffect(MobEffects.POISON) ? Triggers.appliedBy(sick, MobEffects.POISON) : null;
    }

    /** Poison stops at the last point of health, unless it comes from a whole set. */
    public static boolean poisonKills(LivingEntity sick) {
        Player doctor = sick.level().isClientSide ? null : poisoner(sick);
        if (doctor == null || !ArmorSets.hasBonus(doctor, ArmorSet.PLAGUE_DOCTOR, 6)) return false;
        // The poison itself has no attacker, so this is what makes the kill the player's.
        sick.setLastHurtByPlayer(doctor);
        return true;
    }

    @SubscribeEvent
    public static void onDamage(LivingDamageEvent.Post event) {
        if (event.getEntity().level().isClientSide || event.getNewDamage() <= 0 || !event.getSource().is(Tags.DamageTypes.IS_POISON)) return;
        Player doctor = poisoner(event.getEntity());
        if (doctor == null || doctor == event.getEntity() || !doctor.isAlive() || !wears(doctor, Part.TRINKET)) return;
        Leech.heal(doctor, event.getNewDamage() * LEECH_HEALTH);
        State state = state(doctor);
        long second = doctor.level().getGameTime() / 20;
        if (second != state.leechSecond) state.leeched = 0;
        state.leechSecond = second;
        state.leeched += Mana.add(doctor, Math.min(event.getNewDamage() * LEECH_MANA, LEECH_MANA_PER_SECOND - state.leeched));
    }

    // Contagion

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onDeath(LivingDeathEvent event) {
        LivingEntity dead = event.getEntity();
        if (!(dead.level() instanceof ServerLevel level)) return;
        Player doctor = poisoner(dead);
        if (doctor == null || doctor == dead || doctor.level() != level || !ArmorSets.hasBonus(doctor, ArmorSet.PLAGUE_DOCTOR, 4)) return;
        for (LivingEntity next : SetHits.enemies(doctor, dead.position(), SPREADS_TO, dead)) {
            if (next instanceof Player && !SkillsConfig.STATUS_ON_PLAYERS.get()) continue;
            StatusBuildup.spread(dead, next, doctor, 0.5);
            Vec3 a = dead.getBoundingBox().getCenter(), b = next.getBoundingBox().getCenter();
            for (double d = 0; d <= 1; d += 0.1) {
                Vec3 at = a.lerp(b, d);
                level.sendParticles(Element.TOXIC.particle(), at.x, at.y, at.z, 1, 0.05, 0.05, 0.05, 0);
            }
        }
    }

    // Miasma

    static void release(ServerPlayer player) {
        Vec3 at = player.pick(CLOUD_REACH, 1, false).getLocation();
        // From a wall or the sky down to the ground, if there is any close below.
        Vec3 ground = player.level().clip(new net.minecraft.world.level.ClipContext(at.subtract(player.getLookAngle().scale(0.2)), at.add(0, -8, 0),
                net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, player)).getLocation();
        Miasma cloud = new Miasma(ArmorContent.MIASMA.get(), player.level());
        cloud.release(player, ground);
        player.level().playSound(null, ground.x, ground.y, ground.z, SoundEvents.BREWING_STAND_BREW, SoundSource.PLAYERS, 1.5f, 0.6f);
        player.level().playSound(null, ground.x, ground.y, ground.z, SoundEvents.SPLASH_POTION_BREAK, SoundSource.PLAYERS, 1f, 0.7f);
    }
}
