package net.scorchedskills.compat.create.ponder;

import com.simibubi.create.content.redstone.analogLever.AnalogLeverBlockEntity;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.element.ElementLink;
import net.createmod.ponder.api.element.WorldSectionElement;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;
import net.scorchedskills.lift.KeelBlock;

/** What holds vehicles up. The vehicles are sections of the scene that move, one block below where they are built until they fly. */
final class LiftScenes {
    private LiftScenes() {}

    static void keel(SceneBuilder builder, SceneBuildingUtil util) {
        Stage s = new Stage(builder, util, "lift_keel", "Lifting a vehicle with a Lift Keel", 7);
        BlockPos front = s.at(2, 3, 3), back = s.at(4, 3, 3), added = s.at(5, 3, 3), lever = s.at(3, 3, 2);
        Selection keel = util.select().fromTo(front, back), ship = util.select().fromTo(1, 2, 2, 5, 3, 5).substract(s.only(added));
        // It needs room to rise.
        s.scene.scaleSceneView(0.8f);
        s.scene.setSceneOffsetY(-1.5f);
        ElementLink<WorldSectionElement> hull = s.scene.world().showIndependentSection(ship.copy().substract(s.only(lever)), Direction.DOWN);
        s.scene.world().moveSection(hull, new Vec3(0, -1, 0), 0);
        s.scene.idle(15);
        part(s, front, KeelBlock.Part.FRONT);
        part(s, front.east(), KeelBlock.Part.MIDDLE);
        part(s, back, KeelBlock.Part.BACK);
        s.say(80, util.select().fromTo(2, 2, 3, 4, 2, 3), PonderPalette.GREEN, util.vector().blockSurface(s.at(2, 2, 3), Direction.WEST),
                "Three or more Lift Keels in a row join into one");
        s.lit(ship, true);
        s.scene.world().showSectionAndMerge(s.only(lever), Direction.DOWN, hull);
        s.scene.idle(15);
        s.motes(hull, keel.copy().add(s.only(s.at(3, 3, 4))), 1300);
        signal(s, lever, 7, -1);
        s.scene.world().moveSection(hull, new Vec3(0, 1, 0), 40);
        s.scene.idle(45);
        s.say(90, util.vector().blockSurface(front, Direction.WEST), "With live Arcana and a redstone signal it lifts a vehicle, keeps it level and stops it from drifting");
        signal(s, lever, 15, 0);
        s.scene.world().moveSection(hull, new Vec3(0, 1, 0), 40);
        s.scene.idle(45);
        s.say(80, util.vector().centerOf(lever.above()), "The stronger the signal, the higher the vehicle goes. A weaker one brings it down");
        signal(s, lever, 7, 1);
        s.scene.world().moveSection(hull, new Vec3(0, -1, 0), 40);
        s.scene.idle(45);
        s.scene.world().showSectionAndMerge(s.only(added), Direction.WEST, hull);
        s.scene.idle(15);
        part(s, back, KeelBlock.Part.MIDDLE);
        part(s, added, KeelBlock.Part.BACK);
        s.lit(s.only(added), true);
        signal(s, lever, 15, 0);
        s.scene.world().moveSection(hull, new Vec3(0, 1.5, 0), 50);
        s.scene.idle(55);
        s.say(100, util.vector().centerOf(added).add(0, 1.5, 0), "Every keel block on the vehicle adds to the height it can reach and the weight it can carry. Several rows add up");
        s.say(80, util.vector().centerOf(3, 3, 4).add(0, 1.5, 0), "Each one also makes it use more Arcana, and so does a heavier vehicle");
        s.lit(ship.copy().add(s.only(added)), false);
        s.scene.world().moveSection(hull, new Vec3(0, -1, 0), 92);
        s.say(80, util.vector().blockSurface(front, Direction.WEST), "Without Arcana or a signal the vehicle sinks slowly for a few seconds, and then it falls");
        s.scene.world().moveSection(hull, new Vec3(0, -1.5, 0), 8);
        s.scene.idle(20);
        s.end();
    }

    private static void part(Stage s, BlockPos at, KeelBlock.Part part) {
        s.scene.world().modifyBlock(at, state -> state.setValue(KeelBlock.PART, part), false);
    }

    /** Sets Create's analog lever, on a section that was raised by so many blocks. */
    private static void signal(Stage s, BlockPos lever, int strength, int raised) {
        s.scene.world().modifyBlockEntityNBT(s.only(lever), AnalogLeverBlockEntity.class, tag -> tag.putInt("State", strength));
        s.scene.effects().indicateRedstone(lever.above(raised));
    }

    static void skid(SceneBuilder builder, SceneBuildingUtil util) {
        Stage s = new Stage(builder, util, "hover_skid", "Hovering over the ground with Hover Skids", 7);
        Selection ship = util.select().fromTo(1, 2, 2, 4, 4, 4);
        BlockPos skid = s.at(1, 2, 2), lever = s.at(1, 4, 2);
        // It needs room to rise.
        s.scene.scaleSceneView(0.8f);
        s.scene.setSceneOffsetY(-1.5f);
        s.show(util.select().fromTo(5, 1, 1, 6, 1, 5), Direction.UP);
        ElementLink<WorldSectionElement> hull = s.scene.world().showIndependentSection(ship, Direction.DOWN);
        s.scene.world().moveSection(hull, new Vec3(0, -1, 0), 0);
        s.scene.idle(20);
        s.say(70, util.vector().blockSurface(skid.below(), Direction.WEST), "Hover Skids float a vehicle a little above land or water");
        s.lit(ship, true);
        s.motes(hull, ship, 900);
        s.scene.world().moveSection(hull, new Vec3(0, 2, 0), 30);
        s.scene.idle(35);
        s.say(70, util.vector().blockSurface(skid.above(2), Direction.WEST), "They run on live Arcana, here through Conduit Plates");
        s.say(70, util.vector().blockSurface(s.at(1, 3, 4), Direction.WEST), "Put several under a vehicle and spread them out, so that it stays level");
        s.scene.world().moveSection(hull, new Vec3(2, 1, 0), 40);
        s.scene.idle(45);
        s.say(60, util.vector().topOf(5, 1, 1), "They follow the ground below");
        s.scene.world().moveSection(hull, new Vec3(-2, -1, 0), 40);
        s.scene.idle(45);
        s.lever(lever, 1);
        s.scene.world().moveSection(hull, new Vec3(0, 2, 0), 40);
        s.scene.idle(45);
        s.say(80, util.vector().blockSurface(skid.above(3), Direction.WEST), "A redstone signal sets the height: the stronger the signal, the higher they float");
        s.say(80, util.vector().blockSurface(skid.above(3), Direction.WEST), "They lose their grip over deep drops, so they can't fly");
        s.end();
    }
}
