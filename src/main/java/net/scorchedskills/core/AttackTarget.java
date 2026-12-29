package net.scorchedskills.core;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.UUID;

/**
 * What mobs aim at when they attack a machine, since they can only attack entities: an unseen one that follows a working
 * Soul Core on a vehicle, or an Arcana Extractor. It has no health of its own; what hits it goes to its owner. Players
 * and shots pass through it, since shots stop at the block.
 */
public class AttackTarget extends LivingEntity {
    /** The machine that mobs attack through it. */
    public interface Owner {
        BlockPos getBlockPos();

        boolean isRemoved();

        /** Whether this block is part of it. */
        default boolean covers(BlockPos pos) {
            return pos.equals(getBlockPos());
        }

        /** The room it takes up where it was built. */
        default AABB body() {
            return new AABB(getBlockPos());
        }

        /** Takes a blow that landed on this block and returns what it cost. */
        float struck(LivingEntity attacker, float damage, BlockPos where);
    }

    @Nullable
    private Owner owner;

    public AttackTarget(EntityType<? extends AttackTarget> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
        setSilent(true);
    }

    @Nullable
    public static AttackTarget spawn(ServerLevel level, Owner owner) {
        AttackTarget target = new AttackTarget(SoulCoreContent.ATTACK_TARGET.get(), level);
        target.owner = owner;
        target.follow();
        return level.addFreshEntity(target) ? target : null;
    }

    /** The machine it stands for. */
    @Nullable
    public Owner owner() {
        return owner;
    }

    /** Moves to where its owner appears in the world. */
    public void follow() {
        Vec3 at = Vehicles.toWorld(level(), Vec3.atCenterOf(owner.getBlockPos()));
        setPos(at.x, at.y - getBbHeight() / 2, at.z);
    }

    @Override
    public void tick() {
        // The owner moves it. One without an owner, such as from /summon, has nothing to do.
        if (!level().isClientSide && (owner == null || owner.isRemoved())) discard();
    }

    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps) {
        setPos(x, y, z);
    }

    /** The whole vehicle or machine, so that mobs which fight up close can strike any part of it. */
    @Override
    public AABB getHitbox() {
        AABB hull = owner == null ? null : Vehicles.bounds(level(), owner.getBlockPos());
        return hull != null ? hull : owner != null ? owner.body() : super.getHitbox();
    }

    /** Whether nothing but the machine itself, or the hull of its vehicle, is in the way. */
    public boolean isVisibleTo(LivingEntity viewer) {
        if (viewer.level() != level() || owner == null || viewer.distanceToSqr(this) > 128 * 128) return false;
        BlockPos block = blockToward(viewer);
        return block == null || partOfMachine(block);
    }

    /**
     * The first block on the way from the attacker to the side of the machine it is on, or null if there is none. From
     * close by, what stands on top of the machine would hide its middle.
     */
    @Nullable
    private BlockPos blockToward(LivingEntity attacker) {
        Vec3 eyes = attacker.getEyePosition();
        AABB box = getBoundingBox().deflate(0.01);
        Vec3 side = new Vec3(Mth.clamp(eyes.x, box.minX, box.maxX), box.getCenter().y, Mth.clamp(eyes.z, box.minZ, box.maxZ));
        BlockHitResult hit = level().clip(new ClipContext(eyes, side,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, attacker));
        return hit.getType() == HitResult.Type.MISS ? null : hit.getBlockPos();
    }

    private boolean partOfMachine(BlockPos pos) {
        if (owner.covers(pos)) return true;
        UUID mine = Vehicles.at(level(), owner.getBlockPos());
        return mine != null && mine.equals(Vehicles.at(level(), pos));
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (level().isClientSide || owner == null || !(source.getEntity() instanceof LivingEntity attacker)) return false;
        BlockPos struck = blockToward(attacker);
        // A reaching attack can end up behind something else, so fall back on the machine's own block.
        BlockPos hull = struck != null && partOfMachine(struck) ? struck : owner.getBlockPos();
        return owner.struck(attacker, amount, hull) > 0;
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
