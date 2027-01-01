package net.scorchedskills.worldtier;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Enemy;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.scorchedskills.ScorchedSkills;
import net.scorchedskills.SkillsConfig;
import net.scorchedskills.compat.ScorchedGunsCompat;
import net.scorchedskills.element.LightningStrike;
import net.scorchedskills.element.StatusEffects;
import net.scorchedskills.event.Triggers;
import net.scorchedskills.network.Payloads;
import net.scorchedskills.player.ModAttachments;

import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * The traits of one mob. Apotheosis' tier augments hand them out (see MobTraitsAugment); nothing here needs Apotheosis.
 * Only the traits are saved. The rest lasts seconds.
 */
@EventBusSubscriber(modid = ScorchedSkills.MODID)
public final class MobTraits {
    public static final Codec<MobTraits> CODEC = MobTrait.CODEC.listOf().xmap(MobTraits::new, t -> List.copyOf(t.traits));

    /** Creatures that never have traits. */
    private static final TagKey<EntityType<?>> NONE = TagKey.create(Registries.ENTITY_TYPE, ScorchedSkills.id("without_traits"));
    private static final ResourceLocation PLATES = ScorchedSkills.id("trait_plated"), SPEED = ScorchedSkills.id("trait_swift"), SHIELD = ScorchedSkills.id("trait_shielded");
    /** Ticks a shrouded mob stays visible after an attack. */
    static final int REVEALED = 100;
    private static final int SYNC_INTERVAL = 4;
    private static final double BLINK_MIN = 3, BLINK_MAX = 6;
    private static final long LONG_AGO = Long.MIN_VALUE / 2;

    private final EnumSet<MobTrait> traits = EnumSet.noneOf(MobTrait.class);
    private long lastHurt = LONG_AGO, lastBlink = LONG_AGO, revealedUntil = LONG_AGO, lastSync = LONG_AGO;
    private boolean blink;
    private int sentShield;

    public MobTraits() {}

    private MobTraits(Collection<MobTrait> traits) {
        this.traits.addAll(traits);
    }

    /** The traits of this creature, which is none for most. */
    public static Set<MobTrait> of(Entity mob) {
        return mob.hasData(ModAttachments.TRAITS) ? mob.getData(ModAttachments.TRAITS).traits : Set.of();
    }

    private static boolean has(Entity mob, MobTrait trait) {
        return of(mob).contains(trait);
    }

    /** Rolls the traits of a new enemy: some get one or more, leaders always as many as there can be. */
    public static void roll(Mob mob, float chance, int max, List<MobTrait> pool) {
        if (!SkillsConfig.SPEC.isLoaded() || !SkillsConfig.MOB_TRAITS.get() || mob.hasData(ModAttachments.TRAITS) || mob.getType().is(NONE)) return;
        boolean leader = WorldTiers.isLeader(mob);
        RandomSource random = mob.getRandom();
        if (!leader && (!(mob instanceof Enemy) || random.nextFloat() >= chance)) return;
        List<MobTrait> left = new ArrayList<>(pool);
        left.removeIf(t -> !t.fits(mob));
        int count = Math.min(left.size(), leader ? max : 1 + random.nextInt(max));
        List<MobTrait> chosen = new ArrayList<>();
        for (int i = 0; i < count; i++) chosen.add(left.remove(random.nextInt(left.size())));
        if (!chosen.isEmpty()) set(mob, chosen);
    }

    /** Replaces the traits of a mob, whatever it is. */
    public static void set(Mob mob, Collection<MobTrait> traits) {
        if (has(mob, MobTrait.SHROUDED)) mob.setInvisible(mob.hasEffect(MobEffects.INVISIBILITY));
        if (has(mob, MobTrait.SHIELDED)) mob.setAbsorptionAmount(0);
        mob.setData(ModAttachments.TRAITS, new MobTraits(traits));
        equip(mob);
        if (mob.isAddedToLevel()) PacketDistributor.sendToPlayersTrackingEntity(mob, packet(mob));
    }

    /** Not saved with the mob, so that a change of the config reaches it too. */
    private static void equip(Mob mob) {
        modify(mob, Attributes.ARMOR, PLATES, has(mob, MobTrait.PLATED) ? SkillsConfig.PLATED_ARMOR.get() : 0, AttributeModifier.Operation.ADD_VALUE);
        double speed = has(mob, MobTrait.SWIFT) ? SkillsConfig.SWIFT_SPEED.get() : 0;
        modify(mob, Attributes.MOVEMENT_SPEED, SPEED, speed, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        modify(mob, Attributes.FLYING_SPEED, SPEED, speed, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
    }

    private static void modify(Mob mob, Holder<Attribute> attribute, ResourceLocation id, double amount, AttributeModifier.Operation operation) {
        var instance = mob.getAttribute(attribute);
        if (instance == null) return;
        instance.removeModifier(id);
        if (amount != 0) instance.addTransientModifier(new AttributeModifier(id, amount, operation));
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide) return;
        if (event.getEntity() instanceof Mob mob && !of(mob).isEmpty()) equip(mob);
        // Gun mobs fire bullets, others arrows and potions: all of them give a shrouded mob away.
        if (!event.loadedFromDisk() && ScorchedGunsCompat.shooterOf(event.getEntity()) instanceof Mob shooter) reveal(shooter);
    }

    /** A shrouded mob that attacks can be seen for a while. */
    private static void reveal(Mob mob) {
        if (has(mob, MobTrait.SHROUDED)) mob.getData(ModAttachments.TRAITS).revealedUntil = mob.level().getGameTime() + REVEALED;
    }

    @SubscribeEvent
    public static void onTick(EntityTickEvent.Post event) {
        if (event.getEntity() instanceof Mob mob && mob.level() instanceof ServerLevel level && !of(mob).isEmpty() && mob.isAlive()) {
            mob.getData(ModAttachments.TRAITS).tick(mob, level);
        }
    }

    private void tick(Mob mob, ServerLevel level) {
        long now = level.getGameTime();
        if (traits.contains(MobTrait.REGENERATING) && mob.tickCount % 20 == 0 && mob.getHealth() < mob.getMaxHealth() && !MobTrait.REGENERATING.isCountered(mob)) {
            mob.heal((float) (mob.getMaxHealth() * SkillsConfig.REGENERATING_SHARE.get()));
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, mob.getX(), mob.getY(0.6), mob.getZ(), 3, mob.getBbWidth() * 0.4, mob.getBbHeight() * 0.3, mob.getBbWidth() * 0.4, 0);
        }
        if (traits.contains(MobTrait.SHROUDED)) {
            if (mob instanceof Creeper creeper && creeper.getSwellDir() > 0) reveal(mob);
            boolean hidden = now >= revealedUntil && !mob.isCurrentlyGlowing() || mob.hasEffect(MobEffects.INVISIBILITY);
            // The game resets this whenever the effects of a mob change.
            if (mob.isInvisible() != hidden) mob.setInvisible(hidden);
        }
        if (traits.contains(MobTrait.SHIELDED)) {
            if (now - lastHurt >= 20 * SkillsConfig.SHIELD_SECONDS.get()) raiseShield(mob, level);
            int shield = shieldPercent(mob);
            if (shield != sentShield && now - lastSync >= SYNC_INTERVAL) {
                sentShield = shield;
                lastSync = now;
                PacketDistributor.sendToPlayersTrackingEntity(mob, packet(mob));
            }
        }
        if (blink) {
            blink = false;
            if (now - lastBlink >= 20 * SkillsConfig.BLINK_SECONDS.get() && !isHeld(mob) && blink(mob, level)) lastBlink = now;
        }
    }

    private static boolean isHeld(Mob mob) {
        return MobTrait.BLINKING.isCountered(mob) || StatusEffects.isStaggered(mob) || mob.isPassenger() || mob.isVehicle() || mob.isNoAi();
    }

    private static void raiseShield(Mob mob, ServerLevel level) {
        float full = (float) (mob.getMaxHealth() * SkillsConfig.SHIELD_SHARE.get());
        if (mob.getAbsorptionAmount() >= full - 0.01f) return;
        modify(mob, Attributes.MAX_ABSORPTION, SHIELD, full, AttributeModifier.Operation.ADD_VALUE);
        mob.setAbsorptionAmount(full);
        level.sendParticles(ParticleTypes.ENCHANTED_HIT, mob.getX(), mob.getY(0.5), mob.getZ(), 24, mob.getBbWidth() * 0.6, mob.getBbHeight() * 0.4, mob.getBbWidth() * 0.6, 0.05);
        level.playSound(null, mob, SoundEvents.BEACON_POWER_SELECT, SoundSource.HOSTILE, 0.5f, 1.8f);
    }

    /** Looks for ground on about the same height, so that nobody falls off a cliff. */
    private static boolean blink(Mob mob, ServerLevel level) {
        double x = mob.getX(), y = mob.getY(), z = mob.getZ();
        RandomSource random = mob.getRandom();
        for (int i = 0; i < 16; i++) {
            double angle = random.nextDouble() * Mth.TWO_PI, distance = Mth.lerp(random.nextDouble(), BLINK_MIN, BLINK_MAX);
            double toX = x + Math.cos(angle) * distance, toZ = z + Math.sin(angle) * distance;
            BlockPos at = BlockPos.containing(toX, y + 2, toZ);
            int down = 0;
            while (down < 5 && level.isLoaded(at) && !level.getBlockState(at.below()).blocksMotion()) {
                at = at.below();
                down++;
            }
            if (down == 5 || !mob.randomTeleport(toX, at.getY(), toZ, true)) continue;
            level.playSound(null, x, y, z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 0.7f, 1.4f);
            return true;
        }
        return false;
    }

    /** A lightning strike breaks the shield before its damage counts. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onIncoming(LivingIncomingDamageEvent event) {
        DamageSource source = event.getSource();
        if (!(event.getEntity() instanceof Mob mob) || !has(mob, MobTrait.SHIELDED) || mob.level().isClientSide
                || !source.is(LightningStrike.STRIKE) && !source.is(DamageTypes.LIGHTNING_BOLT) || mob.getAbsorptionAmount() <= 0) return;
        mob.setAbsorptionAmount(0);
        shieldBroke(mob);
    }

    private static void shieldBroke(Mob mob) {
        if (!(mob.level() instanceof ServerLevel level)) return;
        level.sendParticles(ParticleTypes.ENCHANTED_HIT, mob.getX(), mob.getY(0.5), mob.getZ(), 40, 0.3, mob.getBbHeight() * 0.3, 0.3, 0.6);
        level.playSound(null, mob, SoundEvents.GLASS_BREAK, SoundSource.HOSTILE, 1.2f, 0.8f);
    }

    /** The part of this damage that the shield took. Statuses build up through the shield, or lightning could not break it. */
    public static float shielded(LivingDamageEvent.Post event) {
        return has(event.getEntity(), MobTrait.SHIELDED) ? event.getReduction(DamageContainer.Reduction.ABSORPTION) : 0;
    }

    @SubscribeEvent
    public static void onDamage(LivingDamageEvent.Post event) {
        LivingEntity target = event.getEntity();
        if (target.level().isClientSide) return;
        Entity attacker = event.getSource().getEntity();
        if (attacker instanceof Mob mob && mob != target) reveal(mob);
        if (!(target instanceof Mob mob) || of(mob).isEmpty()) return;
        float shielded = shielded(event);
        if (event.getNewDamage() + shielded <= 0) return;
        MobTraits own = mob.getData(ModAttachments.TRAITS);
        own.lastHurt = mob.level().getGameTime();
        if (shielded > 0 && mob.getAbsorptionAmount() <= 0) shieldBroke(mob);
        // Only after the tick: the other pellets of a shot are still on their way. Fire and bleeding do not count as hits.
        if (attacker instanceof LivingEntity && attacker != mob && own.traits.contains(MobTrait.BLINKING) && !Triggers.isSecondary()) own.blink = true;
    }

    private static int shieldPercent(Mob mob) {
        double full = mob.getMaxHealth() * SkillsConfig.SHIELD_SHARE.get();
        return full <= 0 || !has(mob, MobTrait.SHIELDED) ? 0 : (int) Math.ceil(Mth.clamp(mob.getAbsorptionAmount() / full, 0, 1) * 100 - 1e-3);
    }

    private static Payloads.SyncTraits packet(Mob mob) {
        int bits = 0;
        for (MobTrait trait : of(mob)) bits |= trait.bit();
        return new Payloads.SyncTraits(mob.getId(), bits, shieldPercent(mob));
    }

    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof Mob mob && event.getEntity() instanceof ServerPlayer player && !of(mob).isEmpty()) {
            PacketDistributor.sendToPlayer(player, packet(mob));
        }
    }
}
