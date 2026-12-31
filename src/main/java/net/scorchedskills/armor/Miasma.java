package net.scorchedskills.armor;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.scorchedskills.SkillsConfig;
import net.scorchedskills.element.Element;
import net.scorchedskills.element.StatusBuildup;
import net.scorchedskills.element.StatusEffects;
import org.jetbrains.annotations.Nullable;

/** The cloud of the Apothecary Coat. It poisons its owner's enemies, who also deal less damage inside. */
public class Miasma extends Entity {
    public static final double RADIUS = 4;
    static final int LIFE = 160;
    /** Fills the poison bar of a creature in two and a half seconds, twice a second. */
    private static final int EVERY = 10;
    private static final double SHARE = 0.2;

    private static final DustParticleOptions FUMES = new DustParticleOptions(Vec3.fromRGB24(0x9CC23C).toVector3f(), 3);

    @Nullable
    private Player owner;

    public Miasma(EntityType<?> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    void release(Player player, Vec3 at) {
        owner = player;
        setPos(at);
        level().addFreshEntity(this);
    }

    private boolean covers(LivingEntity who) {
        return owner != null && who.getBoundingBox().getCenter().distanceToSqr(position().add(0, 1, 0)) <= RADIUS * RADIUS && SetHits.isEnemy(owner, who);
    }

    /** Whether this one is in a cloud of an enemy. */
    static boolean isInside(LivingEntity who) {
        return !who.level().getEntitiesOfClass(Miasma.class, who.getBoundingBox().inflate(RADIUS + 1), cloud -> cloud.covers(who)).isEmpty();
    }

    @Override
    public void tick() {
        if (!(level() instanceof ServerLevel level)) {
            drift();
            return;
        }
        if (owner == null || !owner.isAlive() || owner.level() != level || tickCount > LIFE) {
            discard();
            return;
        }
        boolean cureless = ArmorSets.hasBonus(owner, ArmorSet.PLAGUE_DOCTOR, 6);
        if (!cureless && tickCount % EVERY != 0) return;
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, new AABB(position(), position()).inflate(RADIUS + 1), e -> e.isAlive() && covers(e))) {
            if (victim instanceof Player && !SkillsConfig.STATUS_ON_PLAYERS.get()) continue;
            if (tickCount % EVERY == 0) StatusBuildup.addShare(victim, owner, Element.TOXIC, SHARE);
            // One cloud at most does this, however many overlap.
            if (cureless && level.getEntitiesOfClass(Miasma.class, victim.getBoundingBox().inflate(RADIUS + 1), c -> c.covers(victim) && c.getId() < getId()).isEmpty()) hasten(victim);
        }
    }

    /** Lets a second tick pass for the statuses that hurt. They deal the same damage in half the time. */
    private static void hasten(LivingEntity victim) {
        for (var effect : java.util.List.of(MobEffects.POISON, MobEffects.WITHER, StatusEffects.LACERATED)) {
            MobEffectInstance status = victim.getEffect(effect);
            if (status != null && !status.isInfiniteDuration() && victim.isAlive()) status.tick(victim, () -> {});
        }
        int fire = victim.getRemainingFireTicks();
        if (fire <= 0 || !victim.isAlive()) return;
        if (fire % 20 == 0) StatusBuildup.burnNow(victim);
        victim.setRemainingFireTicks(fire - 1);
    }

    private void drift() {
        for (int i = 0; i < 14; i++) {
            double turn = random.nextDouble() * Math.PI * 2, out = Math.sqrt(random.nextDouble()) * RADIUS, up = random.nextDouble() * random.nextDouble() * 3;
            level().addParticle(i % 7 == 0 ? ParticleTypes.ITEM_SLIME : i % 2 == 0 ? FUMES : ParticleTypes.SNEEZE, getX() + Math.cos(turn) * out, getY() + 0.1 + up, getZ() + Math.sin(turn) * out,
                    -Math.sin(turn) * 0.03, 0.01, Math.cos(turn) * 0.03);
        }
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {}

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return false;
    }

    @Override
    public PushReaction getPistonPushReaction() {
        return PushReaction.IGNORE;
    }
}
