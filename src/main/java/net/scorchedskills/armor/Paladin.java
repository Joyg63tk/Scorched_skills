package net.scorchedskills.armor;

import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.scorchedskills.ScorchedSkills;
import net.scorchedskills.arcana.Mana;
import net.scorchedskills.arcana.SkillSlots;
import net.scorchedskills.armor.SetPiece.Part;
import net.scorchedskills.compat.ScorchedGunsCompat;
import net.scorchedskills.element.Element;
import net.scorchedskills.element.ElementAttributes;
import net.scorchedskills.element.HolyDamage;
import net.scorchedskills.event.Triggers;
import net.scorchedskills.network.ModNetwork;
import net.scorchedskills.xp.Healers;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/** The holy set: what its pieces do and its three bonuses. The dome of the chestplate is {@link Aegis}. */
@EventBusSubscriber(modid = ScorchedSkills.MODID)
public final class Paladin {
    private static final double WATCH_RANGE = 24;
    /** How far a mob may be from the ally it attacks to be found. Few follow farther. */
    private static final double ATTACK_RANGE = 24;
    /** Ticks for which someone who hurt an ally counts as attacking them, for those that have no target, such as players. */
    private static final int HURT_MEMORY = 100;
    private static final double BRACED_REDUCTION = 0.15;
    /** Ticks without moving that count as standing still. */
    private static final int STILL_TICKS = 5;
    private static final double RESCUE_SPEED = 0.3;
    private static final double RING_DAMAGE = 3;
    private static final float SEAL_MANA = 3, SEAL_MANA_PER_SECOND = 10;
    private static final float HEALING = 1.25f;
    private static final double THRESHOLD = -0.2;
    private static final double SHIELD_RANGE = 8;
    private static final float SHIELD_REDUCTION = 0.2f, SHIELD_MANA = 2;
    private static final float LAST_RITES_HEALTH = 0.3f, BURST_MULTIPLIER = 5, BURST_MIN = 15;
    private static final int LAST_RITES_COOLDOWN = 3 * 60 * 20;
    private static final String LAST_RITES = "armor/last_rites";

    /** What is remembered about each player between ticks. Only touched on the server thread. */
    private static final class State {
        Vec3 at = Vec3.ZERO;
        int stillFor;
        boolean rescuing, unslowed;
        List<Integer> threats = List.of();
        long sealSecond;
        float sealGiven;
        Set<Part> parts = Set.of();
    }

    private static final Map<Player, State> STATES = new WeakHashMap<>();

    private Paladin() {}

    private static State state(Player player) {
        return STATES.computeIfAbsent(player, p -> new State());
    }

    /** The player and those that count as their allies. */
    static boolean protects(Player paladin, LivingEntity other) {
        return other == paladin || HolyDamage.isAlly(paladin, other);
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player) tick(player);
    }

    public static void tick(ServerPlayer player) {
        State state = state(player);
        state.stillFor = player.position().equals(state.at) ? state.stillFor + 1 : 0;
        state.at = player.position();
        Set<Part> parts = ArmorSets.parts(player, ArmorSet.PALADIN);
        if (parts.isEmpty() && state.parts.isEmpty()) return;
        state.parts = parts;

        boolean braced = parts.contains(Part.LEGGINGS) && isBraced(player);
        ArmorSets.setBonus(player, Attributes.KNOCKBACK_RESISTANCE, "braced", 1, Operation.ADD_VALUE, braced);
        ArmorSets.setBonus(player, Attributes.EXPLOSION_KNOCKBACK_RESISTANCE, "braced", 1, Operation.ADD_VALUE, braced);
        ArmorSets.setBonus(player, ElementAttributes.HOLY_DAMAGE, "oath_ring", RING_DAMAGE, Operation.ADD_VALUE, parts.contains(Part.RING));
        ArmorSets.setBonus(player, ElementAttributes.thresholdOf(Element.HOLY), "paladin_2", THRESHOLD, Operation.ADD_MULTIPLIED_TOTAL, parts.size() >= 2);

        boolean boots = parts.contains(Part.BOOTS);
        if (!boots || !player.isSprinting()) state.rescuing = false;
        else if (player.tickCount % 5 == 0) state.rescuing = runsToRescue(player);
        ArmorSets.setBonus(player, Attributes.MOVEMENT_SPEED, "rescue", RESCUE_SPEED, Operation.ADD_MULTIPLIED_TOTAL, state.rescuing);
        if (boots || state.unslowed) slowedByEffects(player, !boots);
        state.unslowed = boots;

        if (player.tickCount % 10 == 0 || !parts.contains(Part.HELMET)) {
            List<Integer> threats = parts.contains(Part.HELMET) ? threats(player).stream().map(LivingEntity::getId).sorted().toList() : List.of();
            if (!threats.equals(state.threats)) ModNetwork.sendAllyThreats(player, threats);
            state.threats = threats;
        }
    }

    /** The client forgets them when it changes dimension, since ids are not the same there. */
    @SubscribeEvent
    public static void onChangeDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        state(event.getEntity()).threats = List.of();
        if (event.getEntity() instanceof ServerPlayer player) ModNetwork.sendAllyThreats(player, List.of());
    }

    // Vigil Helm

    /** Those that are attacking an ally near this player. */
    public static Set<LivingEntity> threats(Player player) {
        Set<LivingEntity> out = new HashSet<>();
        Set<LivingEntity> allies = new HashSet<>(alliesNear(player, WATCH_RANGE));
        if (allies.isEmpty()) return out;
        for (LivingEntity ally : allies) {
            LivingEntity attacker = ally.getLastHurtByMob();
            if (attacker != null && attacker.isAlive() && attacker.level() == player.level() && ally.tickCount - ally.getLastHurtByMobTimestamp() <= HURT_MEMORY) out.add(attacker);
        }
        for (Mob mob : player.level().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(WATCH_RANGE + ATTACK_RANGE))) {
            if (mob.isAlive() && mob.getTarget() != null && allies.contains(mob.getTarget())) out.add(mob);
        }
        // An ally that fights another ally is no enemy, and whoever hides with invisibility stays hidden.
        out.removeIf(e -> protects(player, e) || e.isInvisibleTo(player));
        return out;
    }

    private static List<LivingEntity> alliesNear(Player player, double range) {
        return player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(range),
                e -> e.isAlive() && !e.isSpectator() && e.distanceToSqr(player) <= range * range && HolyDamage.isAlly(player, e));
    }

    // Oath Greaves

    private static boolean isBraced(Player player) {
        return player.isShiftKeyDown() || ScorchedGunsCompat.isAiming(player) || state(player).stillFor >= STILL_TICKS;
    }

    // Pilgrim Sabatons

    /** Whether an ally below half health is about where the player looks, up to 45 degrees to either side. */
    private static boolean runsToRescue(Player player) {
        Vec3 look = Vec3.directionFromRotation(0, player.getYRot());
        return alliesNear(player, WATCH_RANGE).stream().anyMatch(ally -> ally.getHealth() < ally.getMaxHealth() / 2
                && ally.position().subtract(player.position()).multiply(1, 0, 1).normalize().dot(look) >= 0.7);
    }

    /** Takes away what the player's effects slow them by, or gives it back once the boots are off. */
    private static void slowedByEffects(Player player, boolean slowed) {
        AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed == null) return;
        for (MobEffectInstance effect : player.getActiveEffects()) {
            effect.getEffect().value().createModifiers(effect.getAmplifier(), (Holder<Attribute> attribute, net.minecraft.world.entity.ai.attributes.AttributeModifier modifier) -> {
                if (!attribute.is(Attributes.MOVEMENT_SPEED) || modifier.amount() >= 0) return;
                if (slowed) speed.addOrUpdateTransientModifier(modifier);
                else speed.removeModifier(modifier.id());
            });
        }
    }

    // Healing: Sworn Seal and the bonus for 2 pieces

    /** Heals for a player with the bonuses of their set, and returns by how much. */
    public static float heal(Player healer, LivingEntity target, float amount) {
        Set<Part> parts = ArmorSets.parts(healer, ArmorSet.PALADIN);
        float before = target.getHealth();
        Healers.by(healer, () -> target.heal(parts.size() >= 2 ? amount * HEALING : amount));
        float healed = Math.max(0, target.getHealth() - before);
        if (healed > 0 && parts.contains(Part.TRINKET)) {
            State state = state(healer);
            long second = healer.level().getGameTime() / 20;
            if (second != state.sealSecond) state.sealGiven = 0;
            state.sealSecond = second;
            state.sealGiven += Mana.add(healer, Math.min(healed * SEAL_MANA, SEAL_MANA_PER_SECOND - state.sealGiven));
        }
        return healed;
    }

    // Taking less damage

    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        LivingEntity target = event.getEntity();
        if (target.level().isClientSide || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        double taken = 1;
        if (target instanceof Player player && ArmorSets.parts(player, ArmorSet.PALADIN).contains(Part.LEGGINGS) && isBraced(player)) taken -= taken * BRACED_REDUCTION;
        if (Aegis.over(target) != null) taken -= taken * Aegis.REDUCTION;
        if (taken < 1) event.setAmount((float) (event.getAmount() * taken));
    }

    /** Shield of the Company: a Paladin nearby pays for part of what an ally would lose. Two of them don't stop more than one. */
    @SubscribeEvent
    public static void onDamage(LivingDamageEvent.Pre event) {
        LivingEntity target = event.getEntity();
        if (target.level().isClientSide || event.getNewDamage() <= 0 || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        Player paladin = target.level().getEntitiesOfClass(Player.class, target.getBoundingBox().inflate(SHIELD_RANGE), p -> p != target && p.isAlive() && !p.isSpectator()
                        && p != event.getSource().getEntity() && p.distanceToSqr(target) <= SHIELD_RANGE * SHIELD_RANGE
                        && ArmorSets.hasBonus(p, ArmorSet.PALADIN, 4) && HolyDamage.isAlly(p, target))
                .stream().max(Comparator.comparingDouble(Mana::amount)).orElse(null);
        if (paladin == null) return;
        float stopped = Math.min(event.getNewDamage() * SHIELD_REDUCTION, Mana.amount(paladin) / SHIELD_MANA);
        if (stopped <= 0) return;
        Mana.set(paladin, Mana.amount(paladin) - stopped * SHIELD_MANA);
        event.setNewDamage(event.getNewDamage() - stopped);
        ((ServerLevel) target.level()).sendParticles(ParticleTypes.END_ROD, target.getX(), target.getY(0.6), target.getZ(), 6, 0.3, 0.4, 0.3, 0.05);
    }

    // Last Rites

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onDeath(LivingDeathEvent event) {
        LivingEntity dying = event.getEntity();
        if (!(dying.level() instanceof ServerLevel level) || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        Aegis dome = Aegis.over(dying, owner -> ArmorSets.hasBonus(owner, ArmorSet.PALADIN, 6));
        if (dome == null || dome.owner() == null || !startLastRites(dying, level.getGameTime())) return;
        event.setCanceled(true);
        dying.setHealth(dying.getMaxHealth() * LAST_RITES_HEALTH);
        burst(level, dome.owner(), dome.center());
        level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, dying.getX(), dying.getY(0.5), dying.getZ(), 40, 0.4, 0.8, 0.4, 0.3);
    }

    /** Whether this one can be saved again, and if so, not for the next three minutes. */
    private static boolean startLastRites(LivingEntity dying, long now) {
        if (dying instanceof Player player) {
            SkillSlots cooldowns = SkillSlots.get(player);
            if (cooldowns.onCooldown(LAST_RITES, now)) return false;
            cooldowns.startCooldown(LAST_RITES, now, LAST_RITES_COOLDOWN);
            return true;
        }
        CompoundTag data = dying.getPersistentData();
        String key = ScorchedSkills.MODID + ":" + LAST_RITES;
        if (data.getLong(key) > now) return false;
        data.putLong(key, now + LAST_RITES_COOLDOWN);
        return true;
    }

    private static void burst(ServerLevel level, Player owner, Vec3 at) {
        level.sendParticles(ParticleTypes.FLASH, at.x, at.y, at.z, 1, 0, 0, 0, 0);
        level.sendParticles(ParticleTypes.END_ROD, at.x, at.y, at.z, 80, 0.5, 0.5, 0.5, 0.5);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 0.8f, 1.3f);
        DamageSource holy = new DamageSource(level.registryAccess().holderOrThrow(HolyDamage.HOLY), owner);
        float damage = Math.max(BURST_MIN, (float) owner.getAttributeValue(ElementAttributes.HOLY_DAMAGE) * BURST_MULTIPLIER);
        Triggers.asSecondary(() -> {
            for (LivingEntity victim : Triggers.enemiesNear(owner, at, Aegis.RADIUS, null)) {
                if (!protects(owner, victim)) HolyDamage.hurtBesides(victim, holy, damage);
            }
        });
    }
}
