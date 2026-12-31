package net.scorchedskills.xp;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingExperienceDropEvent;
import net.scorchedskills.ScorchedSkills;
import net.scorchedskills.SkillsConfig;
import net.scorchedskills.core.Vehicles;
import net.scorchedskills.network.ModNetwork;
import net.scorchedskills.player.ModAttachments;
import net.scorchedskills.player.PlayerSkills;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiPredicate;
import java.util.function.ToDoubleFunction;

/** Shares the XP of a kill, skill XP and Minecraft's own, between the killer and the teammates who are there. */
@EventBusSubscriber(modid = ScorchedSkills.MODID)
public final class KillXp {
    private KillXp() {}

    /** Gives the skill XP of a kill to everyone with a share in it. */
    public static void giveSkillXp(LivingEntity dead, ServerPlayer killer, double xp) {
        shares(dead, killer).forEach((player, share) -> {
            int amount = round(xp * share, player.getRandom());
            if (amount <= 0) return;
            PlayerSkills skills = PlayerSkills.get(player);
            int levels = skills.addXp(amount);
            if (levels > 0) {
                player.displayClientMessage(Component.translatable("message.scorched_skills.level_up", skills.level(), skills.unspentPoints()), true);
            }
            ModNetwork.syncSkills(player);
        });
    }

    /** Minecraft's XP goes straight to everyone with a share. Someone alone gets orbs, as always. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onExperienceDrop(LivingExperienceDropEvent event) {
        int xp = event.getDroppedExperience();
        if (xp <= 0 || event.getEntity() instanceof Player || !SkillsConfig.SHARE_VANILLA_XP.get()
                || !(event.getAttackingPlayer() instanceof ServerPlayer killer)) return;
        Map<ServerPlayer, Double> shares = shares(event.getEntity(), killer);
        if (shares.size() < 2) return;
        event.setDroppedExperience(0);
        shares.forEach((player, share) -> collect(player, round(xp * share, player.getRandom())));
    }

    /** As if the player picked up an orb, so that Mending and other mods work with it. */
    private static void collect(ServerPlayer player, int xp) {
        if (xp <= 0) return;
        ExperienceOrb orb = new ExperienceOrb(player.level(), player.getX(), player.getY(), player.getZ(), xp);
        int delay = player.takeXpDelay;
        player.takeXpDelay = 0;
        orb.playerTouch(player);
        player.takeXpDelay = delay;
        // Another mod did not let them have it now.
        if (!orb.isRemoved()) player.level().addFreshEntity(orb);
        else player.playNotifySound(SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.1f, 0.55f + player.getRandom().nextFloat() * 0.7f);
    }

    /** Rounds up as often as the fraction says, so that small shares are not lost. */
    private static int round(double xp, RandomSource random) {
        int whole = (int) xp;
        return random.nextDouble() < xp - whole ? whole + 1 : whole;
    }

    /** The part of a kill's XP that each player gets, the killer included. 1 is all of it. */
    public static Map<ServerPlayer, Double> shares(LivingEntity dead, ServerPlayer killer) {
        XpShare mode = SkillsConfig.XP_SHARE.get();
        // Machines that kill have no team.
        if (mode == XpShare.OFF || killer instanceof FakePlayer) return Map.of(killer, 1.0);
        Fight fight = dead.getData(ModAttachments.FIGHT);
        List<ServerPlayer> present = present(dead, killer, fight);
        if (present.size() < 2) return Map.of(killer, 1.0);
        return switch (mode) {
            case OFF, FULL -> equal(present, 1);
            case SPLIT -> equal(present, (1 + SkillsConfig.XP_GROUP_BONUS.get() * (present.size() - 1)) / present.size());
            case CONTRIBUTION -> {
                Map<ServerPlayer, Double> shares = contribution(present, p -> fight.damageBy(p.getUUID()),
                        (healer, healed) -> Healers.healedSince(healed, healer.getUUID(), fight.start()), SkillsConfig.XP_HEALER_CAP.get());
                // Nobody hurt it, as far as we know.
                if (shares.isEmpty()) shares.put(killer, 1.0);
                for (ServerPlayer player : present) shares.merge(player, SkillsConfig.XP_MINIMUM_SHARE.get(), Math::max);
                yield shares;
            }
        };
    }

    private static Map<ServerPlayer, Double> equal(List<ServerPlayer> players, double share) {
        Map<ServerPlayer, Double> shares = new LinkedHashMap<>();
        for (ServerPlayer player : players) shares.put(player, share);
        return shares;
    }

    /**
     * Divides 1 by damage. A healer counts as if they had dealt as much as the strongest of those they healed, unless they dealt
     * more themselves. What healers get for healing is at most the cap, however many there are. Empty if nobody dealt damage.
     */
    public static <P> Map<P, Double> contribution(List<P> players, ToDoubleFunction<P> damageBy, BiPredicate<P, P> healed, double healerCap) {
        Map<P, Double> shares = new LinkedHashMap<>();
        double dealt = players.stream().mapToDouble(damageBy).sum();
        if (dealt <= 0) return shares;
        Map<P, Double> healing = new LinkedHashMap<>();
        double healedFor = 0;
        for (P healer : players) {
            double best = players.stream().filter(other -> other != healer && damageBy.applyAsDouble(other) > 0 && healed.test(healer, other))
                    .mapToDouble(damageBy).max().orElse(0);
            double extra = Math.max(0, best - damageBy.applyAsDouble(healer));
            healing.put(healer, extra);
            healedFor += extra;
        }
        double toHealers = Math.min(healerCap, healedFor / (dealt + healedFor));
        for (P player : players) {
            double share = (1 - toHealers) * damageBy.applyAsDouble(player) / dealt;
            if (healedFor > 0) share += toHealers * healing.get(player) / healedFor;
            shares.put(player, share);
        }
        return shares;
    }

    /** The killer, and teammates in range of the killer or the dead, or who hurt it from farther away. */
    private static List<ServerPlayer> present(LivingEntity dead, ServerPlayer killer, Fight fight) {
        List<ServerPlayer> present = new ArrayList<>();
        present.add(killer);
        double range = SkillsConfig.XP_SHARE_RANGE.get();
        for (ServerPlayer player : killer.serverLevel().players()) {
            if (player == killer || !player.isAlive() || player.isSpectator() || !Teams.together(killer, player)) continue;
            if (near(player, dead, range) || near(player, killer, range) || fight.damageBy(player.getUUID()) > 0) present.add(player);
        }
        return present;
    }

    private static boolean near(Entity a, Entity b, double range) {
        Vec3 from = Vehicles.toWorld(a.level(), a.position());
        return a.level() == b.level() && from.closerThan(Vehicles.toWorld(b.level(), b.position()), range);
    }

    // Who hurt it

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDamage(LivingDamageEvent.Pre event) {
        LivingEntity target = event.getEntity();
        if (target.level().isClientSide || target instanceof Player) return;
        // Damage beyond the health that is left does not count.
        float damage = Math.min(event.getNewDamage(), target.getHealth() + target.getAbsorptionAmount());
        Player player = damage > 0 ? responsible(event.getSource(), target) : null;
        if (player != null) target.getData(ModAttachments.FIGHT).hurt(player.getUUID(), damage, target.level().getGameTime());
    }

    @Nullable
    private static Player responsible(DamageSource source, LivingEntity target) {
        Entity attacker = source.getEntity();
        if (attacker instanceof Player player) return player;
        if (attacker instanceof OwnableEntity pet) return pet.getOwner() instanceof Player owner ? owner : null;
        // Burning, bleeding, poison or a fall: whoever hurt it last, as Minecraft does for its own XP.
        return attacker == null && target.getKillCredit() instanceof Player last ? last : null;
    }
}
