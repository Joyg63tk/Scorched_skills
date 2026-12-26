package net.scorchedskills.arcana;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.scorchedskills.ScorchedSkills;
import net.scorchedskills.SkillsConfig;
import net.scorchedskills.compat.ScorchedGunsCompat;
import net.scorchedskills.keyword.Keywords;
import net.scorchedskills.network.ModNetwork;
import net.scorchedskills.player.PlayerSkills;
import net.scorchedskills.skill.EffectType;
import net.scorchedskills.skill.SkillEffect;
import net.scorchedskills.skill.SkillTrees;

import java.util.List;
import java.util.Set;

/** Arcana regeneration, draining from nearby deaths, and what is left after dying. */
@EventBusSubscriber(modid = ScorchedSkills.MODID)
public final class ArcanaEvents {
    private ArcanaEvents() {}

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && player.tickCount % 20 == 0) regenerate(player);
    }

    /** One second of regeneration. Also trims Arcana above the maximum, once talents have had time to raise it after login. */
    public static void regenerate(ServerPlayer player) {
        if (!player.isAlive()) return;
        PlayerArcana arcana = PlayerArcana.get(player);
        float before = arcana.amount(player);
        arcana.add(player, (float) player.getAttributeValue(ArcanaAttributes.ARCANA_REGEN));
        if (arcana.amount(player) > PlayerArcana.max(player)) arcana.set(PlayerArcana.max(player));
        if (arcana.amount(player) != before) ModNetwork.syncArcana(player);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onClone(PlayerEvent.Clone event) {
        if (!event.isWasDeath()) return;
        double kept = PlayerArcana.max(event.getOriginal()) * SkillsConfig.ARCANA_AFTER_DEATH.get();
        PlayerArcana.get(event.getEntity()).set((float) kept);
    }

    /** Lowest priority, so deaths that another mod or a totem prevents give nothing. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeath(LivingDeathEvent event) {
        LivingEntity dead = event.getEntity();
        if (!(dead.level() instanceof ServerLevel level) || !(dead instanceof Mob || dead instanceof Player)) return;
        for (ServerPlayer player : level.players()) {
            if (player == dead || !player.isAlive() || player.isSpectator()) continue;
            if (drain(player, dead) > 0) ModNetwork.syncArcana(player);
        }
    }

    /** Gives a player with a drain talent Arcana for a death within its radius. Returns how much they got. */
    public static float drain(ServerPlayer player, LivingEntity dead) {
        List<PlayerSkills.ActiveEffect> effects = PlayerSkills.get(player).activeEffects(SkillTrees.SERVER);
        double share = 0;
        Set<String> held = null;
        for (PlayerSkills.ActiveEffect a : effects) {
            SkillEffect e = a.effect();
            if (e.type() != EffectType.ARCANA_DRAIN || player.distanceTo(dead) > e.radius()) continue;
            if (!e.condition().isAlways()) {
                ItemStack gun = player.getMainHandItem();
                if (held == null) held = ScorchedGunsCompat.isGun(gun) ? Keywords.forHeld(player, gun, effects) : Set.of();
                if (!e.condition().test(held)) continue;
            }
            share += e.value() * a.rank();
        }
        if (share <= 0) return 0;
        double amount = share * Math.min(dead.getMaxHealth(), SkillsConfig.ARCANA_DRAIN_HEALTH_CAP.get());
        if (dead instanceof Mob mob && (mob.getSpawnType() == MobSpawnType.SPAWNER || mob.getSpawnType() == MobSpawnType.TRIAL_SPAWNER)) {
            amount *= SkillsConfig.ARCANA_DRAIN_SPAWNER.get();
        }
        float gained = PlayerArcana.get(player).add(player, (float) amount);
        if (gained > 0) trail(player.serverLevel(), dead, player);
        return gained;
    }

    /** Soul particles from the body to the player. */
    private static void trail(ServerLevel level, LivingEntity from, Player to) {
        Vec3 a = from.getBoundingBox().getCenter(), b = to.getBoundingBox().getCenter();
        int steps = Math.max(4, (int) (a.distanceTo(b) * 1.5));
        for (int i = 0; i < steps; i++) {
            Vec3 p = a.lerp(b, i / (double) steps);
            level.sendParticles(ParticleTypes.SOUL, p.x, p.y, p.z, 1, 0.05, 0.05, 0.05, 0.0);
        }
    }
}
