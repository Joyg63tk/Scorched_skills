package net.scorchedskills.gametest;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.PacketSendListener;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.PlayerTeam;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.scorchedskills.ScorchedSkills;
import net.scorchedskills.SkillsConfig;
import net.scorchedskills.compat.ScorchedGunsCompat;
import net.scorchedskills.player.PlayerSkills;
import net.scorchedskills.xp.KillXp;
import net.scorchedskills.xp.XpShare;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Sharing the XP of kills. In batches of their own, because they change server settings and put players in the level. */
@GameTestHolder(ScorchedSkills.MODID)
@PrefixGameTestTemplate(false)
public final class KillXpGameTests {
    private static final String TEMPLATE = "igloo/top";
    private static final String NS = "minecraft";
    private static final boolean FTB_TEAMS = ModList.get().isLoaded("ftbteams");

    private static ServerPlayer player(GameTestHelper t) {
        GameProfile profile = new GameProfile(UUID.randomUUID(), "xp" + UUID.randomUUID().toString().substring(0, 8));
        ServerPlayer p = new ServerPlayer(t.getLevel().getServer(), t.getLevel(), profile, ClientInformation.createDefault());
        p.setGameMode(GameType.SURVIVAL);
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        // FTB Teams asks the connection what the client understands.
        new EmbeddedChannel(connection);
        p.connection = new ServerGamePacketListenerImpl(t.getLevel().getServer(), connection, p, CommonListenerCookie.createInitial(profile, false)) {
            @Override
            public void send(Packet<?> packet) {}

            @Override
            public void send(Packet<?> packet, @Nullable PacketSendListener listener) {}
        };
        p.setPos(t.absoluteVec(new Vec3(2, 2, 2)));
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("scguns", "marlin"))));
        PlayerSkills.get(p).ensureInitialized();
        t.getLevel().addNewPlayer(p);
        return p;
    }

    /** 90 health and no armor, for 90 skill XP. Husks drop 5 XP. */
    private static Husk husk(GameTestHelper t) {
        Husk husk = t.spawn(EntityType.HUSK, 4, 2, 3);
        husk.setNoAi(true);
        husk.setBaby(false);
        husk.getAttribute(Attributes.MAX_HEALTH).setBaseValue(90);
        husk.getAttribute(Attributes.ARMOR).setBaseValue(0);
        husk.setHealth(90);
        for (var slot : net.minecraft.world.entity.EquipmentSlot.values()) husk.setItemSlot(slot, ItemStack.EMPTY);
        return husk;
    }

    private static void shoot(LivingEntity target, ServerPlayer by, float damage) {
        target.invulnerableTime = 0;
        target.hurt(new DamageSource(target.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(ScorchedGunsCompat.BULLET), null, by), damage);
    }

    private static void xp(GameTestHelper t, ServerPlayer p, int expected, String who) {
        int got = PlayerSkills.get(p).xp();
        t.assertTrue(got == expected, who + " has " + got + " skill XP, not " + expected);
    }

    /** Runs a test with these settings and players, and puts everything back. */
    private static void with(GameTestHelper t, XpShare mode, boolean pvp, int count, java.util.function.Consumer<ServerPlayer[]> test) {
        if (FTB_TEAMS) {
            ScorchedSkills.LOGGER.warn("FTB Teams is installed: test of the other teams skipped");
            t.succeed();
            return;
        }
        var server = t.getLevel().getServer();
        boolean pvpBefore = server.isPvpAllowed();
        ServerPlayer[] players = new ServerPlayer[count];
        try {
            server.setPvpAllowed(pvp);
            SkillsConfig.XP_SHARE.set(mode);
            for (int i = 0; i < count; i++) players[i] = player(t);
            test.accept(players);
            t.succeed();
        } finally {
            server.setPvpAllowed(pvpBefore);
            SkillsConfig.XP_SHARE.set(SkillsConfig.XP_SHARE.getDefault());
            for (ServerPlayer p : players) if (p != null) t.getLevel().removePlayerImmediately(p, Entity.RemovalReason.DISCARDED);
        }
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void healersGetWhatTheyHealedForUpToTheCap(GameTestHelper t) {
        // One dealt all of the damage and has three healers.
        check(t, Map.of("a", 10.0), Map.of("h1", "a", "h2", "a", "h3", "a"), Map.of("a", 0.5, "h1", 1 / 6.0, "h2", 1 / 6.0, "h3", 1 / 6.0));
        // Below the cap, a healer gets exactly as much as whoever they healed.
        check(t, Map.of("a", 5.0, "b", 5.0), Map.of("h1", "a"), Map.of("a", 1 / 3.0, "b", 1 / 3.0, "h1", 1 / 3.0));
        // One who also fights gets no less than for their damage, and healing a bystander brings nothing.
        check(t, Map.of("a", 6.0, "h1", 4.0), Map.of("h1", "a", "h2", "c"), Map.of("a", 0.5, "h1", 0.5, "h2", 0.0, "c", 0.0));
        check(t, Map.of("a", 2.0, "h1", 8.0), Map.of("h1", "a"), Map.of("a", 0.2, "h1", 0.8));
        t.succeed();
    }

    private static void check(GameTestHelper t, Map<String, Double> damage, Map<String, String> healed, Map<String, Double> expected) {
        var got = KillXp.contribution(List.copyOf(expected.keySet()), p -> damage.getOrDefault(p, 0.0), (h, o) -> o.equals(healed.get(h)), 0.5);
        expected.forEach((p, share) -> t.assertTrue(Math.abs(got.get(p) - share) < 1e-6, p + " gets " + got.get(p) + " and not " + share + " in " + got));
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS, batch = "xp1")
    public static void fullGivesEveryoneAllOfBothXps(GameTestHelper t) {
        with(t, XpShare.FULL, false, 2, p -> {
            shoot(husk(t), p[0], 100);
            for (ServerPlayer each : p) {
                xp(t, each, 90, "each");
                t.assertTrue(each.totalExperience == 5, "each has " + each.totalExperience + " XP, not 5");
            }
            t.assertEntityNotPresent(EntityType.EXPERIENCE_ORB);
        });
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS, batch = "xp2")
    public static void splitDividesAndAddsTheGroupBonus(GameTestHelper t) {
        with(t, XpShare.SPLIT, false, 3, p -> {
            shoot(husk(t), p[0], 100);
            // 90 and 20% more, divided by 3.
            for (ServerPlayer each : p) xp(t, each, 36, "each");
        });
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS, batch = "xp3")
    public static void contributionFollowsDamageAndHealing(GameTestHelper t) {
        with(t, XpShare.CONTRIBUTION, false, 4, p -> {
            Husk husk = husk(t);
            shoot(husk, p[0], 30);
            p[0].setHealth(5);
            // Regeneration heals later, for the one who gave it.
            p[0].addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100), p[2]);
            MobEffects.REGENERATION.value().applyEffectTick(p[0], 0);
            shoot(husk, p[1], 100);
            // 30, 60 and a healer worth 30, of 120 together. The fourth only watched.
            xp(t, p[0], 23, 22, "the first");
            xp(t, p[1], 45, 45, "the second");
            xp(t, p[2], 23, 22, "the healer");
            xp(t, p[3], 9, 9, "the one who watched");
        });
    }

    private static void xp(GameTestHelper t, ServerPlayer p, int high, int low, String who) {
        int got = PlayerSkills.get(p).xp();
        t.assertTrue(got >= low && got <= high, who + " has " + got + " skill XP, not " + low + " to " + high);
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS, batch = "xp4")
    public static void healingIsCreditedToThePotionAndTheHealSpell(GameTestHelper t) {
        with(t, XpShare.CONTRIBUTION, false, 3, p -> {
            Husk husk = husk(t);
            shoot(husk, p[0], 30);
            p[0].setHealth(5);
            MobEffects.HEAL.value().applyInstantenousEffect(p[1], p[1], p[0], 0, 1);
            t.assertTrue(p[0].getHealth() > 5, "the potion heals");
            // As healing ammo does it: the effect comes without a source.
            p[0].setHealth(5);
            net.scorchedskills.xp.Healers.by(p[2], () -> p[0].addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100)));
            MobEffects.REGENERATION.value().applyEffectTick(p[0], 0);
            Map<ServerPlayer, Double> shares = KillXp.shares(husk, p[0]);
            t.assertTrue(Math.abs(shares.get(p[0]) - 0.5) < 1e-6 && Math.abs(shares.get(p[1]) - 0.25) < 1e-6 && Math.abs(shares.get(p[2]) - 0.25) < 1e-6,
                    "half for the fighter and the rest for the healers, not " + shares.values());
        });
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS, batch = "xp5")
    public static void onlyVanillaTeammatesShareWithPvp(GameTestHelper t) {
        with(t, XpShare.FULL, true, 4, p -> {
            var scoreboard = t.getLevel().getServer().getScoreboard();
            PlayerTeam team = scoreboard.addPlayerTeam("scorched_xp");
            try {
                t.assertTrue(KillXp.shares(husk(t), p[0]).keySet().equals(Set.of(p[0])), "without teams everyone is alone");
                scoreboard.addPlayerToTeam(p[0].getScoreboardName(), team);
                scoreboard.addPlayerToTeam(p[1].getScoreboardName(), team);
                scoreboard.addPlayerToTeam(p[3].getScoreboardName(), team);
                p[3].setPos(p[0].position().add(200, 0, 0));
                Husk husk = husk(t);
                t.assertTrue(KillXp.shares(husk, p[0]).keySet().equals(Set.of(p[0], p[1])), "the teammate nearby shares, others don't");
                shoot(husk, p[3], 1);
                t.assertTrue(KillXp.shares(husk, p[0]).containsKey(p[3]), "a sniper of the team far away shares too");
            } finally {
                scoreboard.removePlayerTeam(team);
            }
        });
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS, batch = "xp6")
    public static void offIsAsBefore(GameTestHelper t) {
        with(t, XpShare.OFF, false, 2, p -> {
            shoot(husk(t), p[0], 100);
            xp(t, p[0], 90, "the killer");
            xp(t, p[1], 0, "the other");
            t.assertTrue(p[0].totalExperience == 0, "the killer has to pick up orbs");
        });
    }

    /** Needs FTB Teams in run/mods. */
    @GameTest(template = TEMPLATE, templateNamespace = NS, batch = "xp7")
    public static void ftbPartiesShare(GameTestHelper t) {
        if (!FTB_TEAMS) {
            ScorchedSkills.LOGGER.warn("FTB Teams is not installed: test skipped");
            t.succeed();
            return;
        }
        ServerPlayer[] p = {player(t), player(t), player(t)};
        try {
            SkillsConfig.XP_SHARE.set(XpShare.FULL);
            for (ServerPlayer each : p) FtbTeamsParty.login(each);
            t.assertTrue(KillXp.shares(husk(t), p[0]).size() == 1, "without a party everyone is alone");
            FtbTeamsParty.of(p[0], p[1]);
            Set<ServerPlayer> sharing = KillXp.shares(husk(t), p[0]).keySet();
            t.assertTrue(sharing.equals(Set.of(p[0], p[1])), "the party shares, not " + sharing.size() + " players");
            shoot(husk(t), p[1], 100);
            xp(t, p[0], 90, "a party member");
            xp(t, p[2], 0, "a stranger");
            t.succeed();
        } finally {
            SkillsConfig.XP_SHARE.set(SkillsConfig.XP_SHARE.getDefault());
            for (ServerPlayer each : p) t.getLevel().removePlayerImmediately(each, Entity.RemovalReason.DISCARDED);
        }
    }
}
