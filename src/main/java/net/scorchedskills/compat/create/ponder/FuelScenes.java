package net.scorchedskills.compat.create.ponder;

import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.scorchedskills.fuel.FuelContent;
import net.scorchedskills.fuel.RefinerBlockEntity;
import net.scorchedskills.fuel.RefineryBlock;
import net.scorchedskills.fuel.RefineryBlockEntity;
import net.scorchedskills.fuel.RefineryShape;

/** Fuel for thrusters. */
final class FuelScenes {
    private FuelScenes() {}

    static void refiner(SceneBuilder builder, SceneBuildingUtil util) {
        Stage s = new Stage(builder, util, "arcana_refiner", "Making Arcanojet", 5);
        BlockPos refiner = s.at(2, 1, 2), core = s.at(2, 1, 3), tank = s.at(1, 1, 2), lever = s.at(3, 1, 2);
        Selection both = util.select().fromTo(refiner, refiner.above());
        s.show(both, Direction.DOWN);
        s.say(70, util.vector().topOf(refiner.above()), "Arcana Refiners condense live Arcana into Arcanojet, a fuel for thrusters");
        s.show(s.only(core), Direction.NORTH);
        s.lit(both, true);
        s.motes(both.copy().add(s.only(core)), 600);
        for (int i = 0; i < 5; i++) {
            s.scene.world().modifyBlockEntity(refiner, RefinerBlockEntity.class, be -> be.output().make(800));
            s.scene.idle(6);
        }
        s.say(70, util.vector().blockSurface(refiner, Direction.NORTH), "Arcana Pipes and fluid pipes connect to the lower half");
        s.show(s.only(tank), Direction.EAST);
        s.fill(tank, FuelContent.ARCANOJET.still().get(), 700, 6);
        s.say(70, util.vector().topOf(tank), "It fills tanks, thrusters and Arcanojet Refineries that touch it");
        s.show(lever);
        s.lever(lever);
        s.lit(both, false);
        s.say(60, util.vector().blockSurface(refiner, Direction.NORTH), "A redstone signal stops it");
        s.end();
    }

    static void refinery(SceneBuilder builder, SceneBuildingUtil util) {
        Stage s = new Stage(builder, util, "arcanojet_refinery", "Building an Arcanojet Refinery", 7);
        BlockPos middle = s.at(3, 1, 3), core = s.at(3, 1, 1), refiner = s.at(2, 1, 1), tank = s.at(1, 1, 3), lever = s.at(1, 1, 2);
        Selection whole = util.select().fromTo(2, 1, 2, 4, 4, 4), refiners = util.select().fromTo(refiner, refiner.above());
        s.show(middle);
        s.say(70, util.vector().topOf(middle), "Arcanojet Refineries turn Arcanojet into the stronger superheat Arcanojet");
        s.show(util.select().fromTo(2, 1, 2, 4, 1, 4).substract(s.only(middle)), Direction.UP);
        s.say(80, util.select().fromTo(2, 1, 2, 4, 1, 4), PonderPalette.GREEN, util.vector().blockSurface(s.at(2, 1, 2), Direction.WEST),
                "Start with the Refinery block in the middle of a layer of Soul Iron Casings");
        s.show(util.select().fromTo(2, 2, 2, 4, 2, 4), Direction.DOWN);
        s.show(util.select().layers(3, 1), Direction.DOWN);
        s.say(90, util.select().fromTo(2, 2, 2, 4, 3, 4), PonderPalette.BLUE, util.vector().blockSurface(s.at(2, 3, 2), Direction.WEST),
                "Then two layers with Arcana Glass at the corners, Soul Iron Grates at the sides and a Conduit Plate in the middle");
        s.show(util.select().layers(4, 1), Direction.DOWN);
        s.say(80, util.select().fromTo(2, 4, 2, 4, 4, 4), PonderPalette.GREEN, util.vector().topOf(2, 4, 2),
                "The roof has Soul Iron Grates at the sides and Soul Iron Casings everywhere else");
        s.scene.world().modifyBlock(middle, state -> state.setValue(RefineryBlock.FORMED, true), false);
        RefineryShape.forEach(middle, (pos, part) -> s.scene.world().setBlock(pos, part, false));
        s.scene.effects().indicateSuccess(s.at(3, 4, 3));
        s.scene.idle(15);
        s.say(70, util.vector().blockSurface(s.at(2, 3, 2), Direction.WEST), "It joins by itself. While blocks are missing, look at the Refinery block to see where they belong");
        s.show(s.only(core), Direction.SOUTH);
        s.show(refiners, Direction.SOUTH);
        s.scene.world().modifyBlockEntity(refiner, RefinerBlockEntity.class, be -> be.output().make(5000));
        s.lit(whole.copy().add(refiners), true);
        s.motes(s.only(middle).add(s.only(core)).add(refiners), 500);
        pour(s, middle, 1200, 5);
        s.say(80, util.vector().blockSurface(core, Direction.NORTH), "Live Arcana goes in at the bottom layer. It needs a lot, so use a Mark II core or several cores");
        s.say(70, util.vector().blockSurface(refiner.above(), Direction.WEST), "Arcanojet goes in anywhere, from pipes or from Refiners that touch it");
        for (int i = 0; i < 5; i++) {
            s.scene.world().modifyBlockEntity(middle, RefineryBlockEntity.class, be -> be.output().make(1500));
            s.scene.idle(6);
        }
        s.show(s.only(tank), Direction.EAST);
        s.fill(tank, FuelContent.SUPERHEAT_ARCANOJET.still().get(), 700, 6);
        s.say(70, util.vector().topOf(tank), "The superheat Arcanojet comes out anywhere too, into tanks, thrusters or pipes");
        s.show(lever);
        s.lever(lever);
        s.lit(whole, false);
        s.say(60, util.vector().blockSurface(lever, Direction.WEST), "A redstone signal at the bottom layer stops it");
        s.end();
    }

    private static void pour(Stage s, BlockPos middle, int each, int times) {
        for (int i = 0; i < times; i++) {
            s.scene.world().modifyBlockEntity(middle, RefineryBlockEntity.class,
                    be -> be.input().fill(new FluidStack(FuelContent.ARCANOJET.still().get(), each), IFluidHandler.FluidAction.EXECUTE));
            s.scene.idle(6);
        }
    }
}
