package net.scorchedskills.gadget;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.scorchedskills.event.Triggers;
import net.scorchedskills.skill.SkillEffect;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.WeakHashMap;

/** An explosive that sticks to a block until its owner uses the talent again. */
public class SatchelCharge extends Gadget {
    /** Each player's charge. Only touched on the server thread. */
    private static final Map<Player, SatchelCharge> SET = new WeakHashMap<>();

    private float damage;
    private double radius;

    public SatchelCharge(EntityType<?> type, Level level) {
        super(type, level);
    }

    @Nullable
    public static Spot spot(Player player, double range) {
        return aimedAt(player, range, false);
    }

    public static void setUp(Player player, SkillEffect e, int rank) {
        Spot spot = spot(player, e.range());
        if (spot == null || !(player.level() instanceof ServerLevel level)) return;
        SatchelCharge charge = new SatchelCharge(Gadgets.SATCHEL_CHARGE.get(), level);
        charge.damage = (float) e.value() * rank;
        charge.radius = e.radius();
        charge.place(level, player, spot, spot.face(), e.duration());
        SET.put(player, charge);
        level.playSound(null, charge.getX(), charge.getY(), charge.getZ(), SoundEvents.HONEY_BLOCK_PLACE, SoundSource.PLAYERS, 1.2f, 0.7f);
    }

    /** Sets off the player's charge. Returns false if they have none. */
    public static boolean detonate(Player player) {
        SatchelCharge charge = SET.remove(player);
        if (charge == null || charge.isRemoved() || !(charge.level() instanceof ServerLevel level) || player.level() != level) return false;
        charge.discard();
        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, charge.getX(), charge.getY(), charge.getZ(), 1, 0, 0, 0, 0);
        level.playSound(null, charge.getX(), charge.getY(), charge.getZ(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 2.5f, 0.9f);
        Triggers.hitAround(player, charge.position(), charge.radius, charge.damage, 1.2);
        return true;
    }

    @Override
    protected void work(ServerLevel level) {
        if (life % 20 != 0) return;
        level.sendParticles(ParticleTypes.SMALL_FLAME, getX(), getY() + 0.2, getZ(), 1, 0, 0, 0, 0);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.LEVER_CLICK, SoundSource.PLAYERS, 0.4f, 1.6f);
    }

    /** Off the block it sticks to, since it is dark inside that. */
    @Override
    public Vec3 getLightProbePosition(float partialTick) {
        return position().add(worldFacing().scale(0.25));
    }

    /** It goes out without exploding. */
    @Override
    protected void expire(ServerLevel level) {
        level.sendParticles(ParticleTypes.SMOKE, getX(), getY(), getZ(), 10, 0.1, 0.1, 0.1, 0.02);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 0.6f, 1.2f);
    }
}
