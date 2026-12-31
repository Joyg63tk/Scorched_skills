package net.scorchedskills.arcana;

import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.scorchedskills.ScorchedSkills;

public final class ArcanaParticles {
    public static final DeferredRegister<ParticleType<?>> PARTICLES = DeferredRegister.create(Registries.PARTICLE_TYPE, ScorchedSkills.MODID);

    /** A glowing speck of Arcana that drifts the way it is sent and fades. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> MOTE = PARTICLES.register("arcana_mote", () -> new SimpleParticleType(false));
    /** Around the feet of who wears the whole Plague Doctor set. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> FOG = PARTICLES.register("grave_fog", () -> new SimpleParticleType(false));

    private ArcanaParticles() {}

    /** Shows one, on the client. Speeds are in blocks per tick. */
    public static void mote(Level level, double x, double y, double z, double dx, double dy, double dz) {
        level.addParticle(MOTE.get(), x, y, z, dx, dy, dz);
    }
}
