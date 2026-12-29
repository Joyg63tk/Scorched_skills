package net.scorchedskills.compat.create.ponder;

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
        BlockPos front = s.at(2, 2, 3), middle = s.at(3, 2, 3), back = s.at(4, 2, 3);
        Selection keel = util.select().fromTo(front, back), ship = util.select().fromTo(1, 2, 2, 5, 4, 5), switches = util.select().fromTo(3, 2, 2, 3, 3, 2).add(util.select().position(1, 2, 3)).add(util.select().position(5, 2, 3));
        BlockPos up = s.at(1, 2, 3), off = off, down = s.at(5, 2, 3);
        // It needs room to rise.
        s.scene.scaleSceneView(0.85f);
        s.scene.setSceneOffsetY(-1);
        ElementLink<WorldSectionElement> hull = s.scene.world().showIndependentSection(ship.copy().substract(switches), Direction.DOWN);
        s.scene.world().moveSection(hull, new Vec3(0, -1, 0), 0);
        s.scene.idle(15);
        KeelBlock.Part[] parts = {KeelBlock.Part.FRONT, KeelBlock.Part.MIDDLE, KeelBlock.Part.BACK};
        for (int i = 0; i < parts.length; i++) {
            KeelBlock.Part part = parts[i];
            s.scene.world().modifyBlock(front.east(i), state -> state.setValue(KeelBlock.PART, part), false);
        }
        s.say(80, util.select().fromTo(2, 1, 3, 4, 1, 3), PonderPalette.GREEN, util.vector().blockSurface(s.at(2, 1, 3), Direction.WEST),
                "Three Lift Keels in a row that face the same way join into one");
        s.lit(keel, true);
        s.motes(hull, keel.copy().add(s.only(s.at(4, 3, 3))), 1300);
        s.scene.world().moveSection(hull, new Vec3(0, 1, 0), 40);
        s.scene.idle(45);
        s.say(80, util.vector().blockSurface(middle, Direction.NORTH), "With live Arcana it holds a vehicle at its height, keeps it level and stops it from drifting");
        s.scene.world().showSectionAndMerge(switches, Direction.UP, hull);
        s.scene.idle(15);
        s.lever(up);
        s.scene.world().moveSection(hull, new Vec3(0, 1, 0), 40);
        s.scene.idle(40);
        s.lever(up, 1);
        s.say(70, util.vector().blockSurface(up.above(), Direction.WEST), "A redstone signal at the end with the up arrow raises the vehicle");
        s.lever(down, 1);
        s.scene.world().moveSection(hull, new Vec3(0, -1, 0), 40);
        s.scene.idle(40);
        s.lever(down);
        s.say(60, util.vector().blockSurface(down, Direction.NORTH), "A signal at the other end lowers it");
        s.lever(off);
        s.lit(keel, false);
        s.scene.world().moveSection(hull, new Vec3(0, -1, 0), 15);
        s.scene.idle(15);
        s.say(60, util.vector().blockSurface(off.below(), Direction.WEST), "A signal in the middle switches it off");
        s.lever(off, -1);
        s.lit(ship, true);
        s.scene.world().moveSection(hull, new Vec3(0, 1, 0), 40);
        s.scene.idle(45);
        s.say(80, util.vector().topOf(3, 3, 4), "The heavier the vehicle, the more Arcana it takes. Several keels share the weight");
        s.lit(ship, false);
        s.scene.world().moveSection(hull, new Vec3(0, -0.5, 0), 92);
        s.say(80, util.vector().blockSurface(front, Direction.WEST), "When the Arcana runs out, the vehicle sinks slowly for a few seconds, and then it falls");
        s.scene.world().moveSection(hull, new Vec3(0, -0.5, 0), 4);
        s.scene.idle(20);
        s.end();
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
