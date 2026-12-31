package net.scorchedskills.compat.create.ponder;

import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.element.ElementLink;
import net.createmod.ponder.api.element.EntityElement;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RedStoneWireBlock;
import net.minecraft.world.phys.Vec3;
import net.scorchedskills.core.SoulCoreContent;
import net.scorchedskills.machine.Extractor;
import net.scorchedskills.machine.LeylineBlock;
import net.scorchedskills.machine.LeylineCompassBlockEntity;
import net.scorchedskills.machine.RigShape;
import net.scorchedskills.material.MagitekContent;

/** Finding leylines and emptying them. */
final class LeylineScenes {
    private LeylineScenes() {}

    static void extractor(SceneBuilder builder, SceneBuildingUtil util) {
        Stage s = new Stage(builder, util, "arcana_extractor", "Drawing Source from a leyline", 5);
        BlockPos extractor = s.at(2, 3, 2), core = s.at(3, 3, 2), tank = s.at(2, 3, 3), vein = s.at(1, 1, 2);
        Selection leyline = util.select().fromTo(1, 1, 2, 3, 1, 2), drive = util.select().fromTo(2, 4, 2, 2, 5, 2);
        s.show(util.select().fromTo(1, 1, 1, 3, 1, 3), Direction.UP);
        s.motes(leyline, 1010);
        s.say(70, util.vector().topOf(vein), "Arcane Leylines run through geodes of Sourcestone, most of them deep underground");
        s.say(60, util.vector().topOf(vein), "They are as hard as bedrock, and breaking them gives nothing");
        s.show(extractor);
        s.say(70, util.vector().blockSurface(extractor, Direction.NORTH), "Point an Arcana Extractor at the leyline. It reaches a few blocks far");
        s.show(util.select().fromTo(3, 2, 2, 3, 3, 2), Direction.WEST);
        s.lit(s.only(extractor), true);
        s.motes(s.only(extractor).add(s.only(core)), 810);
        s.say(60, util.vector().blockSurface(core, Direction.NORTH), "It runs on Source...");
        s.scene.world().hideSection(util.select().fromTo(3, 2, 2, 3, 3, 2), Direction.EAST);
        s.lit(s.only(extractor), false);
        s.scene.idle(15);
        // Or its motes would stay behind.
        s.scene.world().setBlock(core, Blocks.AIR.defaultBlockState(), false);
        s.show(drive, Direction.DOWN);
        s.scene.world().setKineticSpeed(drive.copy().add(s.only(extractor)), 64);
        s.lit(s.only(extractor), true);
        s.say(70, util.vector().centerOf(2, 5, 2), "...or on rotation at its back. Faster rotation extracts faster");
        s.show(util.select().fromTo(2, 2, 3, 2, 3, 3), Direction.NORTH);
        s.fill(tank, SoulCoreContent.LIQUID_SOURCE.get(), 700, 6);
        s.say(70, util.vector().topOf(tank), "The liquid Source goes into tanks and Soul Cores that touch it, or out through pipes");
        // Where the core was.
        s.scene.world().setBlock(core, Blocks.BARREL.defaultBlockState(), false);
        s.show(util.select().fromTo(3, 2, 2, 3, 3, 2), Direction.WEST);
        s.hold(util.vector().topOf(core), MagitekContent.LEYLINE_SHARD.get(), 80);
        s.say(80, util.vector().blockSurface(core, Direction.NORTH), "Now and then it also yields a Leyline Shard. It goes into a container that touches the Extractor, or drops out at its back");
        ElementLink<EntityElement> zombie = s.mob(EntityType.ZOMBIE, util.vector().topOf(0, 0, 1), -70);
        ElementLink<EntityElement> spider = s.mob(EntityType.SPIDER, util.vector().topOf(3, 0, 0), 20);
        s.scene.idle(10);
        s.puff(util.vector().topOf(0, 2, 1), ParticleTypes.ANGRY_VILLAGER, Vec3.ZERO, 1, 1);
        s.puff(util.vector().topOf(3, 1, 0), ParticleTypes.ANGRY_VILLAGER, Vec3.ZERO, 1, 1);
        s.say(80, util.vector().topOf(0, 2, 1), "A working Extractor drives monsters nearby into a frenzy, and they attack it. Defend it!");
        s.remove(zombie);
        s.remove(spider);
        s.scene.world().modifyBlocks(leyline, state -> state.setValue(LeylineBlock.CHARGED, false), false);
        s.lit(s.only(extractor), false);
        s.scene.idle(10);
        s.say(70, util.vector().topOf(vein), "A leyline holds a huge amount, but it never refills. Find another one when it runs dry");
        s.end();
    }

    static void rig(SceneBuilder builder, SceneBuildingUtil util) {
        Stage s = new Stage(builder, util, "extractor_rig", "Building an Extractor rig", 7);
        BlockPos extractor = s.at(3, 4, 3), core = s.at(4, 3, 1);
        Selection leyline = util.select().fromTo(1, 1, 3, 5, 1, 3);
        s.show(util.select().fromTo(1, 1, 1, 5, 1, 5), Direction.UP);
        s.motes(leyline, 900);
        s.show(extractor);
        s.say(60, util.vector().blockSurface(extractor, Direction.NORTH), "A frame around an Arcana Extractor turns it into a much stronger rig");
        s.show(util.select().fromTo(2, 2, 2, 4, 2, 4), Direction.UP);
        s.show(util.select().fromTo(2, 3, 2, 4, 3, 4), Direction.UP);
        s.say(80, util.select().fromTo(2, 3, 2, 4, 3, 4), PonderPalette.GREEN, util.vector().blockSurface(s.at(2, 3, 2), Direction.WEST),
                "It is 3 blocks wide on every side, made of 20 Soul Iron Casings...");
        s.show(util.select().fromTo(2, 4, 2, 4, 4, 4).substract(s.only(extractor)), Direction.DOWN);
        s.say(80, s.only(s.at(3, 4, 2)), PonderPalette.BLUE, util.vector().blockSurface(s.at(3, 4, 2), Direction.NORTH),
                "...and 4 Soul Iron Grates, on the sides where it touches the Extractor");
        s.show(util.select().fromTo(2, 5, 2, 4, 5, 4), Direction.DOWN);
        s.say(80, s.only(s.at(3, 5, 3)), PonderPalette.INPUT, util.vector().topOf(3, 5, 3),
                "The places in front of the Extractor and behind it stay free, for its claw and for a shaft or pipe");
        s.scene.world().modifyBlock(extractor, state -> state.setValue(Extractor.FORMED, true), false);
        RigShape.forEach(extractor, Direction.DOWN, (pos, part) -> s.scene.world().setBlock(pos, part, false));
        s.scene.effects().indicateSuccess(extractor.above());
        s.scene.idle(15);
        s.say(60, util.vector().blockSurface(s.at(2, 4, 2), Direction.WEST), "With the last block in place it joins by itself");
        s.show(util.select().fromTo(4, 2, 1, 4, 3, 1), Direction.SOUTH);
        s.lit(util.select().fromTo(2, 3, 2, 4, 5, 4), true);
        s.motes(s.only(extractor).add(s.only(core)), 400);
        s.show(util.select().fromTo(1, 2, 3, 1, 3, 3), Direction.EAST);
        s.fill(s.at(1, 3, 3), SoulCoreContent.LIQUID_SOURCE.get(), 700, 6);
        s.say(80, util.vector().blockSurface(s.at(1, 3, 3), Direction.WEST), "The rig draws Source like the Extractor, and any block of the frame gives out the liquid");
        s.say(80, util.vector().topOf(2, 5, 2), "A rig does the work of several Extractors, and needs the power of as many");
        s.hold(util.vector().topOf(3, 5, 2), MagitekContent.SOUL_IRON_CASING.get(), 70);
        s.say(80, util.vector().topOf(3, 5, 2), "Missing a block? Hold a Casing or Grate and look at the Extractor to see where it belongs");
        s.end();
    }

    static void compass(SceneBuilder builder, SceneBuildingUtil util) {
        Stage s = new Stage(builder, util, "leyline_compass", "Finding leylines", 5);
        BlockPos compass = s.at(2, 1, 2), northWire = s.at(2, 1, 1), northLamp = s.at(2, 1, 0), westWire = s.at(1, 1, 2), westLamp = s.at(0, 1, 2);
        s.show(compass);
        s.motes(s.only(compass), 600);
        point(s, compass, compass.offset(-60, -20, 0));
        s.scene.idle(20);
        s.say(70, util.vector().topOf(compass), "The needle of a Leyline Compass points to the nearest full leyline");
        s.show(util.select().fromTo(northLamp, northWire).add(util.select().fromTo(westLamp, westWire)), Direction.DOWN);
        power(s, westWire, westLamp, true);
        s.say(80, util.vector().blockSurface(westLamp, Direction.WEST), "The sides toward the leyline give a redstone signal, strongest where the needle points");
        s.say(60, util.vector().topOf(compass), "It works on moving vehicles, so a vehicle can steer by it");
        s.hold(util.vector().topOf(compass), Stage.create("goggles"), 50);
        s.say(60, util.vector().topOf(compass), "Engineer's Goggles show how far away the leyline is");
        power(s, westWire, westLamp, false);
        point(s, compass, compass.offset(0, -20, -60));
        s.scene.idle(10);
        power(s, northWire, northLamp, true);
        s.scene.idle(10);
        s.say(80, util.vector().topOf(compass), "As soon as something is drawn from a leyline, the needle moves on to the next one");
        s.say(70, util.vector().topOf(compass), "It only knows land that was explored before");
        s.end();
    }

    private static void point(Stage s, BlockPos compass, BlockPos leyline) {
        s.scene.world().modifyBlockEntityNBT(s.only(compass), LeylineCompassBlockEntity.class, tag -> tag.putLong("target", leyline.asLong()));
    }

    private static void power(Stage s, BlockPos wire, BlockPos lamp, boolean on) {
        s.scene.world().modifyBlock(wire, state -> state.setValue(RedStoneWireBlock.POWER, on ? 15 : 0), false);
        s.lit(s.only(lamp), on);
        if (on) s.scene.effects().indicateRedstone(wire);
    }
}
