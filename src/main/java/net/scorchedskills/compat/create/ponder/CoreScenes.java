package net.scorchedskills.compat.create.ponder;

import com.hollingsworth.arsnouveau.setup.registry.ItemsRegistry;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.element.ElementLink;
import net.createmod.ponder.api.element.EntityElement;
import net.createmod.ponder.api.element.WorldSectionElement;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.scorchedskills.core.SoulCoreContent;

/** The Soul Core. */
final class CoreScenes {
    private CoreScenes() {}

    static void soulCore(SceneBuilder builder, SceneBuildingUtil util) {
        Stage s = new Stage(builder, util, "soul_core", "Powering machines with a Soul Core", 5);
        BlockPos core = s.at(1, 1, 2), hopper = s.at(1, 2, 2), dyno = s.at(3, 1, 2), shaft = s.at(4, 1, 2);
        Vec3 front = util.vector().blockSurface(core, Direction.WEST);
        s.show(core);
        s.say(70, front, "Soul Cores give Source to machines, like a Sourcelink that you feed");
        s.click(util.vector().topOf(core), Pointing.DOWN, ItemsRegistry.SOURCE_GEM.get(), 50);
        s.lit(s.only(core), true);
        s.motes(s.only(core), 600);
        s.say(60, front, "Put source gems into its fuel slot...");
        s.click(util.vector().topOf(core), Pointing.DOWN, SoulCoreContent.LIQUID_SOURCE_BUCKET.get(), 50);
        s.say(60, front, "...or fill it with liquid Source, from a bucket or a pipe");
        s.show(hopper);
        ElementLink<EntityElement> gem = s.scene.world().createItemEntity(util.vector().centerOf(hopper.above(2)), Vec3.ZERO, new ItemStack(ItemsRegistry.SOURCE_GEM.get()));
        s.scene.idle(12);
        s.remove(gem);
        s.say(50, util.vector().blockSurface(hopper, Direction.WEST), "Hoppers, chutes and funnels can feed it gems too");
        s.show(s.only(dyno), Direction.DOWN);
        s.show(s.only(shaft), Direction.WEST);
        s.lit(s.only(dyno), true);
        s.scene.world().setKineticSpeed(util.select().fromTo(dyno, shaft), 64);
        s.motes(s.only(dyno), 400);
        s.say(70, util.vector().topOf(dyno), "Machines draw Source by themselves from Soul Cores and Source Jars within 10 blocks");
        s.say(70, front, "In a base it burns fuel only while a machine needs it. Ars Nouveau's own blocks can use it like a Source Jar");
        s.say(80, front, "Machines share the output of a core. When it can't feed all of them, the last ones to start get nothing");
        s.scene.world().setBlock(core, Stage.lit(SoulCoreContent.SOUL_CORE_MARK_2.get().defaultBlockState(), true), true);
        s.scene.idle(25);
        s.scene.world().setBlock(core, Stage.lit(SoulCoreContent.SOUL_CORE_MARK_3.get().defaultBlockState(), true), true);
        s.scene.idle(10);
        s.say(80, front, "Mark II and Mark III cores give more at a time. Several cores in reach add up their output");
        s.end();
    }

    static void vehicle(SceneBuilder builder, SceneBuildingUtil util) {
        Stage s = new Stage(builder, util, "soul_core_vehicle", "Protecting a vehicle with a Soul Core", 7);
        Selection ship = util.select().fromTo(1, 1, 2, 5, 3, 4);
        BlockPos core = s.at(3, 3, 3);
        ElementLink<WorldSectionElement> hull = s.scene.world().showIndependentSection(ship, Direction.DOWN);
        s.scene.world().moveSection(hull, new Vec3(0, 1, 0), 0);
        s.motes(hull, util.select().fromTo(2, 1, 3, 4, 1, 3).add(s.only(core)), 1100);
        s.scene.idle(20);
        Vec3 heart = util.vector().centerOf(core.above()), side = util.vector().blockSurface(s.at(3, 3, 2), Direction.NORTH);
        s.say(70, heart, "On a vehicle, a Soul Core powers every machine on board and shields the hull");
        ElementLink<EntityElement> monster = s.mob(EntityType.SKELETON, util.vector().topOf(1, 0, 0), -30);
        s.scene.idle(15);
        s.say(60, util.vector().topOf(1, 2, 0), "Monsters attack a vehicle while its core works");
        for (int i = 0; i < 3; i++) {
            s.puff(side.add(i - 1, 0, -0.1), ParticleTypes.CRIT, new Vec3(0, 0.1, -0.15), 14, 1);
            s.scene.idle(8);
        }
        s.say(60, side, "Hits on the hull cost the core health. Harder hull blocks let less through");
        s.puff(side.add(0, 0.3, -1), ParticleTypes.EXPLOSION, Vec3.ZERO, 1, 1);
        s.scene.idle(10);
        s.say(70, side, "Explosions break no blocks of the hull while the shield is up");
        s.remove(monster);
        s.lit(ship, false);
        s.puff(heart, ParticleTypes.LARGE_SMOKE, new Vec3(0, 0.05, 0), 2, 20);
        s.scene.world().moveSection(hull, new Vec3(0, -1, 0), 40);
        s.scene.idle(40);
        Vec3 landed = util.vector().centerOf(core);
        s.say(70, landed, "At 0 health the core shuts down, and everything it powers stops");
        s.click(util.vector().topOf(core), Pointing.DOWN, ItemsRegistry.SOURCE_GEM.get(), 50);
        s.scene.effects().indicateSuccess(core);
        s.say(70, landed, "Use source gems on it for repairs. It starts again at half of its health");
        s.lit(ship, true);
        s.scene.world().moveSection(hull, new Vec3(0, 1, 0), 40);
        s.scene.idle(45);
        s.say(80, heart, "Upgrades add armor, slow repairs, more room for liquid Source or gems, or a link to the mana of a player");
        s.end();
    }
}
