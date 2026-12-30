package net.scorchedskills.compat.create.ponder;

import com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HeatLevel;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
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
import net.scorchedskills.compat.create.ArcanaCombusterBlock;
import net.scorchedskills.compat.create.CreateContent;
import net.scorchedskills.core.SoulCoreContent;
import net.scorchedskills.item.ModItems;
import net.scorchedskills.material.MagitekContent;

/** The Soul Core and what carries its Arcana. */
final class CoreScenes {
    private CoreScenes() {}

    static void soulCore(SceneBuilder builder, SceneBuildingUtil util) {
        Stage s = new Stage(builder, util, "soul_core", "Making live Arcana with a Soul Core", 5);
        BlockPos core = s.at(1, 1, 2), hopper = s.at(1, 2, 2), pipe = s.at(2, 1, 2), dyno = s.at(3, 1, 2), shaft = s.at(4, 1, 2);
        Vec3 front = util.vector().blockSurface(core, Direction.WEST);
        s.show(core);
        s.say(70, front, "Soul Cores turn fuel into live Arcana, the power that Arcana machines run on");
        s.click(util.vector().topOf(core), Pointing.DOWN, ModItems.ARCANA_GEM.get(), 50);
        s.lit(s.only(core), true);
        s.motes(s.only(core), 600);
        s.say(60, front, "Put Arcana Gems into its fuel slot...");
        s.click(util.vector().topOf(core), Pointing.DOWN, SoulCoreContent.LIQUID_SOURCE_BUCKET.get(), 50);
        s.say(60, front, "...or fill it with liquid Arcana, from a bucket or a pipe");
        s.show(hopper);
        ElementLink<EntityElement> gem = s.scene.world().createItemEntity(util.vector().centerOf(hopper.above(2)), Vec3.ZERO, new ItemStack(ModItems.ARCANA_GEM.get()));
        s.scene.idle(12);
        s.remove(gem);
        s.say(50, util.vector().blockSurface(hopper, Direction.WEST), "Hoppers, chutes and funnels can feed it gems too");
        s.show(util.select().fromTo(pipe, dyno), Direction.DOWN);
        s.show(s.only(shaft), Direction.WEST);
        s.lit(util.select().fromTo(pipe, dyno), true);
        s.scene.world().setKineticSpeed(util.select().fromTo(dyno, shaft), 64);
        s.motes(util.select().fromTo(pipe, dyno), 400);
        s.say(70, util.vector().blockSurface(pipe, Direction.NORTH), "Machines draw live Arcana when they touch the core, or through Arcana Pipes");
        s.say(70, front, "Live Arcana can't be stored, so a core in a base burns fuel only while a machine needs it");
        s.say(80, front, "Machines share the output of a core. When it can't feed all of them, the last ones to start get nothing");
        s.scene.world().setBlock(core, Stage.lit(SoulCoreContent.SOUL_CORE_MARK_2.get().defaultBlockState(), true), true);
        s.scene.idle(25);
        s.scene.world().setBlock(core, Stage.lit(SoulCoreContent.SOUL_CORE_MARK_3.get().defaultBlockState(), true), true);
        s.scene.idle(10);
        s.say(80, front, "Mark II and Mark III cores give more at a time. You can also connect several cores to add up their output");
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
        s.say(70, heart, "On a vehicle, a working Soul Core also shields the hull");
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
        s.click(util.vector().topOf(core), Pointing.DOWN, ModItems.ARCANA_GEM.get(), 50);
        s.scene.effects().indicateSuccess(core);
        s.say(70, landed, "Use Arcana Gems on it for repairs. It starts again at half of its health");
        s.lit(ship, true);
        s.scene.world().moveSection(hull, new Vec3(0, 1, 0), 40);
        s.scene.idle(45);
        s.say(80, heart, "Upgrades add armor, slow repairs, tank space, or a link that lets a player feed it their own Arcana");
        s.end();
    }

    static void pipe(SceneBuilder builder, SceneBuildingUtil util) {
        Stage s = new Stage(builder, util, "arcana_pipe", "Carrying live Arcana with pipes", 5);
        BlockPos core = s.at(3, 1, 3), first = s.at(2, 1, 3), corner = s.at(1, 1, 3), last = s.at(1, 1, 2), combuster = s.at(1, 1, 1);
        Selection pipes = util.select().fromTo(first, corner).add(s.only(last));
        s.show(core);
        s.show(combuster);
        s.motes(s.only(core), 600);
        for (BlockPos pos : new BlockPos[]{first, corner, last}) s.show(pos);
        s.scene.idle(5);
        s.lit(pipes, true);
        s.scene.world().modifyBlock(combuster, state -> state.setValue(ArcanaCombusterBlock.HEAT, HeatLevel.KINDLED), false);
        s.motes(pipes.copy().add(s.only(combuster)), 600);
        s.say(70, util.vector().centerOf(corner), "Arcana Pipes carry live Arcana from Soul Cores to machines");
        s.say(60, util.vector().centerOf(first), "They glow while a working core powers them");
        s.click(util.vector().topOf(first), Pointing.DOWN, Stage.create("copper_casing"), 40);
        s.scene.world().modifyBlock(first, state -> CreateContent.ENCASED_ARCANA_PIPE.get().withPropertiesOf(state), true);
        s.scene.idle(38);
        s.click(util.vector().topOf(corner), Pointing.DOWN, MagitekContent.SOUL_IRON_CASING.get(), 40);
        s.scene.world().modifyBlock(corner, state -> CreateContent.SOUL_IRON_ENCASED_ARCANA_PIPE.get().withPropertiesOf(state), true);
        s.scene.idle(10);
        s.say(80, util.vector().topOf(first), "Copper Casing or Soul Iron Casing encases a pipe. The casing is not used up");
        s.say(70, util.vector().blockSurface(first, Direction.NORTH), "Pipes placed later don't connect to the closed sides of an encased pipe");
        s.click(util.vector().topOf(first), Pointing.DOWN, Stage.create("wrench"), 40);
        s.scene.world().restoreBlocks(s.only(first));
        s.lit(s.only(first), true);
        s.scene.idle(10);
        s.say(50, util.vector().centerOf(first), "A wrench takes the casing off again");
        s.scene.world().setBlock(last, Stage.lit(MagitekContent.CONDUIT_PLATE.get().defaultBlockState(), true), true);
        s.scene.idle(10);
        s.say(80, s.only(last), PonderPalette.MEDIUM, util.vector().topOf(last), "Conduit Plates carry live Arcana as well, and are solid blocks for hulls and walls");
        s.end();
    }
}
