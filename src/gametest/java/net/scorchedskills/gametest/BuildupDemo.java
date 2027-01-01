package net.scorchedskills.gametest;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.fml.ModList;
import net.scorchedskills.ScorchedSkills;
import net.scorchedskills.element.BuildupView;
import net.scorchedskills.element.Element;

import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.scorchedskills.worldtier.MobTrait;
import net.scorchedskills.worldtier.MobTraits;
import net.scorchedskills.worldtier.TraitView;

import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

import static net.scorchedskills.gametest.ArcanaDemo.expect;
import static net.scorchedskills.gametest.ArcanaDemo.picture;
import static net.scorchedskills.gametest.ArcanaDemo.server;
import static net.scorchedskills.gametest.ArcanaDemo.then;

/** Statuses that build up on mobs, as Neat and Jade show them. Only runs under: gradlew runBuildupDemo */
final class BuildupDemo {
    private static final Mob[] MOBS = new Mob[3];

    private BuildupDemo() {}

    /** Mob traits, with or without Neat and Jade: gradlew runBuildupDemo -Ponly=traits */
    private static void traits() {
        Minecraft mc = Minecraft.getInstance();
        List<List<MobTrait>> traits = List.of(List.of(MobTrait.PLATED), List.of(MobTrait.SHROUDED), List.of(MobTrait.SWIFT, MobTrait.SHIELDED, MobTrait.BLINKING));
        then(30, () -> server(p -> {
            p.server.setDifficulty(Difficulty.NORMAL, true);
            p.serverLevel().setDayTime(6000);
            BlockPos at = p.blockPosition();
            p.connection.teleport(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 180, 0);
            p.getInventory().clearContent();
            for (int i = 0; i < MOBS.length; i++) {
                Mob mob = EntityType.HUSK.create(p.level());
                mob.setNoAi(true);
                mob.setPersistenceRequired();
                mob.moveTo(at.getX() + 0.5 + (i - 1) * 2, at.getY(), at.getZ() - 2.5, 0, 0);
                MobTraits.set(mob, traits.get(i));
                p.level().addFreshEntity(mob);
                MOBS[i] = mob;
            }
        }));
        then(40, () -> {
            mc.gui.getChat().clearMessages(true);
            mc.getToasts().clear();
            for (int i = 0; i < MOBS.length; i++) {
                TraitView view = TraitView.of(mc.level.getEntity(MOBS[i].getId()));
                expect("mob " + i + " shows " + view, view.traits().equals(traits.get(i)) && view.shield() == (i == 2 ? 100 : 0));
            }
            picture("traits");
            hit(2, ours(Element.TOXIC), 2);
            hit(2, ours(Element.LIGHTNING), 1);
            server(p -> {
                MOBS[1].addEffect(new MobEffectInstance(MobEffects.GLOWING, 200));
                // In front of the third, within Jade's reach.
                p.connection.teleport(p.getX() + 2, p.getY(), p.getZ() - 0.5, 180, 0);
            });
        });
        then(20, () -> {
            int shield = TraitView.of(mc.level.getEntity(MOBS[2].getId())).shield();
            expect("the shield is at " + shield, shield > 0 && shield < 100);
            picture("traits_hit");
            server(p -> {
                MobTraits.set(MOBS[0], List.of(MobTrait.WARDED, MobTrait.COMMANDING, MobTrait.THICK_SKINNED));
                MobTraits.set(MOBS[1], List.of(MobTrait.VOLATILE));
                MobTraits.set(MOBS[2], List.of(MobTrait.ENRAGED, MobTrait.LEECHING));
                MOBS[1].removeAllEffects();
                MOBS[2].setHealth(8);
                p.connection.teleport(p.getX() - 2, p.getY(), p.getZ() + 5, 180, 15);
                MOBS[1].hurt(p.damageSources().genericKill(), Float.MAX_VALUE);
            });
        });
        then(18, () -> {
            picture("traits_volatile");
        });
    }

    private static void hit(int mob, ResourceKey<DamageType> type, float damage) {
        server(p -> {
            MOBS[mob].invulnerableTime = 0;
            MOBS[mob].hurt(new DamageSource(p.level().registryAccess().holderOrThrow(type), p), damage);
        });
    }

    private static ResourceKey<DamageType> ours(Element element) {
        return ResourceKey.create(Registries.DAMAGE_TYPE, ScorchedSkills.id(element.id()));
    }

    /** What the client knows, such as "cold 40, fire 20". */
    private static String seen(int mob) {
        var entity = Minecraft.getInstance().level.getEntity(MOBS[mob].getId());
        return BuildupView.of(entity).stream().map(b -> b.element().id() + " " + Math.round(b.fill() * 100)).collect(Collectors.joining(", "));
    }

    private static void sees(int mob, String want) {
        String got = seen(mob);
        expect("mob " + mob + " shows [" + want + "]: [" + got + "]", got.equals(want));
    }

    static void plan() {
        if (ArcanaDemo.ONLY.contains("traits")) {
            traits();
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        for (String mod : List.of("neat", "jade")) expect(mod + " is installed", ModList.get().isLoaded(mod));
        then(30, () -> server(p -> {
            p.server.setDifficulty(Difficulty.NORMAL, true);
            p.serverLevel().setDayTime(6000);
            BlockPos at = p.blockPosition();
            p.connection.teleport(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 180, 0);
            p.getInventory().clearContent();
            for (int i = 0; i < MOBS.length; i++) {
                // Poison does nothing to the undead.
                Mob mob = (i == 1 ? EntityType.VINDICATOR : EntityType.HUSK).create(p.level());
                mob.setNoAi(true);
                mob.setPersistenceRequired();
                mob.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100);
                mob.getAttribute(Attributes.ARMOR).setBaseValue(0);
                mob.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1);
                mob.setHealth(100);
                mob.moveTo(at.getX() + 0.5 + (i - 1) * 2, at.getY(), at.getZ() - 2, 0, 0);
                p.level().addFreshEntity(mob);
                MOBS[i] = mob;
            }
        }));
        then(40, () -> {
            mc.gui.getChat().clearMessages(true);
            mc.getToasts().clear();
            for (int i = 0; i < 3; i++) sees(i, "");
            picture("before");
            // Full at 25 damage.
            hit(0, DamageTypes.FREEZE, 20);
            hit(1, DamageTypes.FREEZE, 10);
            hit(1, ours(Element.TOXIC), 20);
            hit(1, ours(Element.LIGHTNING), 5);
            for (Element e : List.of(Element.HOLY, Element.LACERATION, Element.PLASMA, Element.CONCUSSION, Element.MAGIC)) hit(2, ours(e), 2.5f * (1 + e.ordinal() % 5));
        });
        then(30, () -> {
            sees(0, "cold 80");
            sees(1, "cold 40, toxic 80, lightning 20");
            ScorchedSkills.LOGGER.info("DEMO third mob: {}", seen(2));
            picture("bars");
            // Out of Jade's reach, for the nameplates alone.
            server(p -> p.connection.teleport(p.getX(), p.getY(), p.getZ() + 2, 180, 0));
        });
        then(15, () -> {
            picture("nameplates");
            server(p -> p.connection.teleport(p.getX(), p.getY(), p.getZ() - 2, 180, 0));
            hit(1, ours(Element.TOXIC), 6);
        });
        then(15, () -> {
            sees(1, "cold 40, lightning 20");
            picture("poisoned");
        });
        // Leaves and comes back: the client has forgotten the mobs, and the server tells it again.
        then(1, () -> server(p -> p.connection.teleport(p.getX() + 600, p.getY(), p.getZ(), 180, 0)));
        then(20, () -> {
            expect("mobs out of sight", StreamSupport.stream(mc.level.entitiesForRendering().spliterator(), false).noneMatch(e -> e instanceof Mob));
            server(p -> p.connection.teleport(p.getX() - 600, p.getY(), p.getZ(), 180, 0));
        });
        then(30, () -> expect("the bars are back: " + seen(1), seen(1).startsWith("cold ")));
        // Bars hold for 8 seconds, then lose 5% per second.
        then(200, () -> {
            String left = seen(1);
            expect("bars drain: " + left, !left.equals("cold 40, lightning 20"));
            picture("drained");
        });
        then(500, () -> sees(1, ""));
    }
}
