package net.scorchedskills.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.scorchedskills.ScorchedSkills;
import net.scorchedskills.arcana.ArcanaParticles;
import net.scorchedskills.armor.ArmorSet;
import net.scorchedskills.armor.ArmorSets;

/** Low fog that creeps from the feet of who wears the whole Plague Doctor set. Only a look. */
final class GraveFog extends TextureSheetParticle {
    private static final float THICKEST = 0.34f;

    private final float size;

    private GraveFog(ClientLevel level, double x, double y, double z, double dx, double dz, SpriteSet sprites) {
        super(level, x, y, z);
        xd = dx;
        yd = 0;
        zd = dz;
        friction = 0.96f;
        hasPhysics = false;
        lifetime = 45 + random.nextInt(30);
        size = 0.45f + random.nextFloat() * 0.35f;
        roll = oRoll = random.nextFloat() * Mth.TWO_PI;
        float green = random.nextFloat();
        setColor(Mth.lerp(green, 0.72f, 0.56f), Mth.lerp(green, 0.80f, 0.78f), Mth.lerp(green, 0.70f, 0.42f));
        alpha = 0;
        pickSprite(sprites);
    }

    @Override
    public void tick() {
        super.tick();
        oRoll = roll;
        roll += 0.006f;
        alpha = THICKEST * Mth.sin(Mth.clamp((float) age / lifetime, 0f, 1f) * Mth.PI);
    }

    /** Spreads as it fades. */
    @Override
    public float getQuadSize(float partialTick) {
        return size * (0.6f + 0.6f * Math.min(1, (age + partialTick) / lifetime));
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    record Provider(SpriteSet sprites) implements ParticleProvider<SimpleParticleType> {
        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z, double dx, double dy, double dz) {
            return new GraveFog(level, x, y, z, dx, dz, sprites);
        }
    }

    @EventBusSubscriber(modid = ScorchedSkills.MODID, value = Dist.CLIENT)
    static final class Feet {
        private Feet() {}

        @SubscribeEvent
        public static void onTick(ClientTickEvent.Post event) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.level == null || mc.isPaused()) return;
            for (AbstractClientPlayer player : mc.level.players()) {
                if (player.isInvisible() || player.isSpectator() || !player.onGround()) continue;
                if (ArmorSets.bonuses(player, ArmorSet.PLAGUE_DOCTOR) < Regalia.COMPLETE) continue;
                RandomSource random = player.getRandom();
                double turn = random.nextDouble() * Mth.TWO_PI, out = 0.2 + random.nextDouble() * 0.9;
                double x = Math.cos(turn), z = Math.sin(turn);
                mc.level.addParticle(ArcanaParticles.FOG.get(), player.getX() + x * out, player.getY() + 0.08 + random.nextDouble() * 0.12, player.getZ() + z * out, x * 0.014, 0, z * 0.014);
            }
        }
    }
}
