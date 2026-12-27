package net.scorchedskills.gadget;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.Vec3;
import net.scorchedskills.core.Vehicles;
import net.scorchedskills.event.Triggers;
import net.scorchedskills.skill.SkillEffect;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** A clockwork copy of the player that monsters attack instead, until it explodes. */
public class TinDouble extends LivingEntity {
    @Nullable
    private Player owner;
    @Nullable
    private Gadget.Spot spot;
    private int life;
    private float damage;
    private double radius, range;

    public TinDouble(EntityType<? extends TinDouble> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    @Nullable
    public static Gadget.Spot spot(Player player) {
        return Gadget.below(player, player.position().add(0, 0.5, 0), 2);
    }

    public static void setUp(Player player, SkillEffect e, int rank) {
        Gadget.Spot spot = spot(player);
        if (spot == null || !(player.level() instanceof ServerLevel level)) return;
        TinDouble copy = new TinDouble(Gadgets.TIN_DOUBLE.get(), level);
        copy.owner = player;
        copy.spot = spot;
        copy.life = e.duration();
        copy.damage = (float) e.value() * rank;
        copy.radius = e.radius();
        copy.range = e.range();
        copy.follow();
        copy.setYRot(player.getYRot());
        copy.setYHeadRot(player.getYRot());
        copy.setYBodyRot(player.getYRot());
        level.addFreshEntity(copy);
        copy.taunt(level);
        level.playSound(null, copy.getX(), copy.getY(), copy.getZ(), SoundEvents.ARMOR_EQUIP_IRON.value(), SoundSource.PLAYERS, 1.2f, 0.7f);
    }

    private void follow() {
        Vec3 at = Vehicles.toWorld(level(), spot.at());
        setPos(at.x, at.y, at.z);
    }

    @Override
    public void tick() {
        super.tick();
        setDeltaMovement(Vec3.ZERO);
        if (!(level() instanceof ServerLevel level)) return;
        // One without an owner, such as from /summon, has nothing to do.
        if (owner == null || owner.isRemoved() || owner.level() != level) {
            discard();
            return;
        }
        if (level.getBlockState(spot.block()).isAir() || --life <= 0) {
            explode(level);
            return;
        }
        follow();
        if (life % 10 == 0) taunt(level);
    }

    /** Makes the monsters around it go for it. */
    private void taunt(ServerLevel level) {
        for (LivingEntity enemy : Triggers.enemiesNear(owner, position(), range, this)) {
            if (enemy instanceof Mob mob && mob.canAttack(this) && mob.hasLineOfSight(this)) mob.setTarget(this);
        }
    }

    private void explode(ServerLevel level) {
        discard();
        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, getX(), getY(0.5), getZ(), 1, 0, 0, 0, 0);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 2f, 1f);
        Triggers.hitAround(owner, position(), radius, damage, 1.0);
    }

    /** Blows only ring on it, so it always lasts its whole time. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!level().isClientSide) playSound(SoundEvents.IRON_GOLEM_HURT, 0.5f, 1.6f);
        return false;
    }

    @Override
    public void kill() {
        discard();
    }

    @Override
    public void knockback(double strength, double x, double z) {}

    @Override
    public boolean ignoreExplosion(Explosion explosion) {
        return true;
    }

    @Override
    public boolean canBeAffected(MobEffectInstance effect) {
        return false;
    }

    /** Shots by the player and their friends pass through it. */
    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void pushEntities() {}

    @Override
    public PushReaction getPistonPushReaction() {
        return PushReaction.IGNORE;
    }

    @Override
    public Iterable<ItemStack> getArmorSlots() {
        return List.of();
    }

    @Override
    public ItemStack getItemBySlot(EquipmentSlot slot) {
        return ItemStack.EMPTY;
    }

    @Override
    public void setItemSlot(EquipmentSlot slot, ItemStack stack) {}

    @Override
    public HumanoidArm getMainArm() {
        return HumanoidArm.RIGHT;
    }
}
