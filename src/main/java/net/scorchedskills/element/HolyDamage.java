package net.scorchedskills.element;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.scorchedskills.ScorchedSkills;
import net.scorchedskills.SkillsConfig;
import net.scorchedskills.compat.ScorchedGunsCompat;
import net.scorchedskills.event.Triggers;
import net.scorchedskills.mixin.LivingEntityAccessor;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Holy damage always crits against the undead and heals allies. The holy_damage attribute adds it to gun
 * hits and melee attacks; a hit on an ally then does no harm at all and heals them by that much instead.
 */
@EventBusSubscriber(modid = ScorchedSkills.MODID)
public final class HolyDamage {
    public static final ResourceKey<DamageType> HOLY = ResourceKey.create(Registries.DAMAGE_TYPE, ScorchedSkills.id("holy"));
    /** Creatures that holy damage heals for everyone, unless they are fighting the one who deals it. */
    private static final TagKey<EntityType<?>> FRIENDLY = TagKey.create(Registries.ENTITY_TYPE, ScorchedSkills.id("holy_heals"));
    private static final ResourceLocation CRIT_DAMAGE = ResourceLocation.fromNamespaceAndPath("apothic_attributes", "crit_damage");

    /** Dealt at the end of the tick: a kill inside the hit that caused it would make the target die twice. */
    private static final List<Hit> PENDING = new ArrayList<>();

    private record Hit(Player attacker, LivingEntity target, @Nullable Entity direct, float damage) {}

    private HolyDamage() {}

    public static boolean isAlly(Player player, LivingEntity other) {
        if (other == player) return false;
        if (other instanceof Player friend) {
            if (player.getTeam() != null || friend.getTeam() != null) return player.isAlliedTo(friend);
            return SkillsConfig.HOLY_HEALS_PLAYERS.get();
        }
        if (other instanceof Mob mob && mob.getTarget() == player) return false;
        if (other instanceof OwnableEntity pet && pet.getOwnerUUID() != null) {
            return pet.getOwnerUUID().equals(player.getUUID()) || pet.getOwner() instanceof Player owner && isAlly(player, owner);
        }
        return player.isAlliedTo(other) || other.getType().is(FRIENDLY);
    }

    /** Heals an ally hit by a player whose hits are holy. Returns whether the hit must do nothing else. */
    public static boolean healedInstead(Player attacker, LivingEntity target) {
        double amount = attacker.getAttributeValue(ElementAttributes.HOLY_DAMAGE);
        if (amount <= 0 || !target.isAlive() || !isAlly(attacker, target)) return false;
        heal(target, (float) amount);
        return true;
    }

    /** Whether this player's hits would heal the other one. */
    public static boolean reachesAlly(Player attacker, Player other) {
        return attacker.getAttributeValue(ElementAttributes.HOLY_DAMAGE) > 0 && isAlly(attacker, other);
    }

    /** Whether this damage is a hit that the holy_damage attribute adds to: from a gun, or a melee attack. */
    public static boolean isHit(DamageSource source, Player attacker) {
        if (Triggers.isSecondary()) return false;
        return source.is(DamageTypes.PLAYER_ATTACK) && source.getDirectEntity() == attacker
                || !source.is(ScorchedGunsCompat.BONUS_GUN_DAMAGE) && !ScorchedGunsCompat.weaponFor(source, attacker).isEmpty();
    }

    private static void heal(LivingEntity target, float amount) {
        if (!Buildup.get(target).healReady(target)) return;
        float before = target.getHealth();
        target.heal(amount);
        if (target.getHealth() > before && target.level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.HEART, target.getX(), target.getY(0.9), target.getZ(), 4, 0.4, 0.3, 0.4, 0);
            level.playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1f, 1.4f);
        }
    }

    /** A bullet that heals an ally flies on through them. One whose ammo heals by itself still does. */
    public static boolean bulletHealed(Entity bullet, Entity hit) {
        if (bullet.level().isClientSide || !(hit instanceof LivingEntity target) || !(ScorchedGunsCompat.shooterOf(bullet) instanceof Player shooter)) return false;
        if (!healedInstead(shooter, target)) return false;
        Set<String> keywords = new HashSet<>();
        ScorchedGunsCompat.addWeaponKeywords(ScorchedGunsCompat.weaponOf(bullet), keywords);
        return !keywords.contains(Element.HOLY.id());
    }

    /** Before talents and armor: allies are healed, and the undead take a critical hit. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onIncoming(LivingIncomingDamageEvent event) {
        LivingEntity target = event.getEntity();
        DamageSource source = event.getSource();
        if (target.level().isClientSide) return;
        if (source.getEntity() instanceof Player attacker && attacker != target) {
            if (source.is(HOLY) && isAlly(attacker, target)) {
                heal(target, event.getAmount());
                event.setCanceled(true);
                return;
            }
            if (isHit(source, attacker) && event.getAmount() > 0 && healedInstead(attacker, target)) {
                event.setCanceled(true);
                return;
            }
        }
        if (target.getType().is(EntityTypeTags.UNDEAD) && Element.of(source, target).contains(Element.HOLY)) {
            event.setAmount((float) (event.getAmount() * critMultiplier(source.getEntity())));
            if (target.level() instanceof ServerLevel level) {
                level.sendParticles(ParticleTypes.CRIT, target.getX(), target.getY(0.6), target.getZ(), 10, 0.3, 0.4, 0.3, 0.2);
            }
        }
    }

    /** With Apothic Attributes, the attacker's critical damage. */
    private static double critMultiplier(@Nullable Entity attacker) {
        double base = SkillsConfig.HOLY_CRIT.get();
        if (!(attacker instanceof LivingEntity living)) return base;
        return BuiltInRegistries.ATTRIBUTE.getHolder(CRIT_DAMAGE).map(living::getAttribute)
                .map(crit -> Math.max(base, crit.getValue())).orElse(base);
    }

    @SubscribeEvent
    public static void onHit(LivingDamageEvent.Post event) {
        LivingEntity target = event.getEntity();
        if (target.level().isClientSide || !(event.getSource().getEntity() instanceof Player attacker) || attacker == target) return;
        double holy = attacker.getAttributeValue(ElementAttributes.HOLY_DAMAGE);
        if (holy > 0 && isHit(event.getSource(), attacker)) {
            // The pellets of a shell count once together.
            if (PENDING.stream().anyMatch(hit -> hit.attacker() == attacker && hit.target() == target)) return;
            PENDING.add(new Hit(attacker, target, event.getSource().getDirectEntity(), (float) holy));
        }
    }

    @SubscribeEvent
    public static void afterTick(ServerTickEvent.Post event) {
        if (PENDING.isEmpty()) return;
        List<Hit> hits = List.copyOf(PENDING);
        PENDING.clear();
        Triggers.asSecondary(() -> hits.forEach(HolyDamage::deal));
    }

    private static void deal(Hit hit) {
        LivingEntity target = hit.target();
        if (target.isRemoved() || target.isDeadOrDying()) return;
        hurtBesides(target, new DamageSource(target.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(HOLY),
                hit.direct(), hit.attacker()), hit.damage());
    }

    /** Extra damage that neither waits for the invulnerability after an ordinary hit nor changes it. Returns whether it hurt. */
    public static boolean hurtBesides(LivingEntity target, DamageSource source, float damage) {
        LivingEntityAccessor access = (LivingEntityAccessor) target;
        int invulnerable = target.invulnerableTime;
        float lastHurt = access.scorched_skills$getLastHurt();
        target.invulnerableTime = 0;
        boolean hurt = target.hurt(source, damage);
        target.invulnerableTime = invulnerable;
        access.scorched_skills$setLastHurt(lastHurt);
        return hurt;
    }
}
