package net.scorchedskills.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;

/** A speck of Arcana, as bright in the dark as by day. */
final class ArcanaMoteParticle extends TextureSheetParticle {
    private final float size;

    private ArcanaMoteParticle(ClientLevel level, double x, double y, double z, double dx, double dy, double dz, SpriteSet sprites) {
        super(level, x, y, z);
        xd = dx;
        yd = dy;
        zd = dz;
        friction = 0.97f;
        hasPhysics = false;
        lifetime = 20 + random.nextInt(20);
        size = 0.04f + random.nextFloat() * 0.05f;
        // Anything from violet to nearly white, as in the textures.
        float pale = random.nextFloat();
        setColor(Mth.lerp(pale, 0.66f, 0.95f), Mth.lerp(pale, 0.36f, 0.82f), 1f);
        pickSprite(sprites);
    }

    /** Grows in, then shrinks away. */
    @Override
    public float getQuadSize(float partialTick) {
        return size * Mth.sin(Mth.clamp((age + partialTick) / lifetime, 0f, 1f) * Mth.PI);
    }

    @Override
    protected int getLightColor(float partialTick) {
        return LightTexture.FULL_BRIGHT;
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    record Provider(SpriteSet sprites) implements ParticleProvider<SimpleParticleType> {
        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z, double dx, double dy, double dz) {
            return new ArcanaMoteParticle(level, x, y, z, dx, dy, dz, sprites);
        }
    }
}
