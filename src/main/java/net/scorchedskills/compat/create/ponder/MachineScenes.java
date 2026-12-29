package net.scorchedskills.compat.create.ponder;

import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import com.simibubi.create.content.kinetics.mixer.MechanicalMixerBlockEntity;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HeatLevel;
import net.createmod.catnip.math.Pointing;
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
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.phys.Vec3;
import net.scorchedskills.arcana.ArcanaParticles;
import net.scorchedskills.compat.create.ArcanaCombusterBlock;
import net.scorchedskills.compat.create.ArcanaDynoBlock;
import net.scorchedskills.core.SoulCoreContent;
import net.scorchedskills.item.ModItems;
import net.scorchedskills.machine.PylonBlock;
import net.scorchedskills.machine.SoulCollectorBlock;

/** Machines that run on live Arcana together with Create, and the Soul Collector. */
final class MachineScenes {
    private static final float RPM = 64;

    private MachineScenes() {}

    static void dyno(SceneBuilder builder, SceneBuildingUtil util) {
        Stage s = new Stage(builder, util, "arcana_dyno", "Turning live Arcana into rotation", 5);
        BlockPos core = s.at(0, 1, 2), dyno = s.at(1, 1, 2), lever = s.at(1, 2, 2);
        Selection train = util.select().fromTo(1, 1, 2, 3, 1, 2);
        s.show(s.only(dyno), Direction.DOWN);
        s.show(util.select().fromTo(2, 1, 2, 3, 1, 2), Direction.WEST);
        s.say(60, util.vector().topOf(dyno), "Arcana Dynos turn live Arcana into rotation");
        s.show(s.only(core), Direction.EAST);
        s.motes(s.only(core), 400);
        s.lit(s.only(dyno), true);
        s.scene.world().setKineticSpeed(train, RPM);
        s.scene.effects().rotationDirectionIndicator(s.at(3, 1, 2));
        s.scene.idle(15);
        s.say(70, util.vector().blockSurface(core, Direction.WEST), "They need a Soul Core that touches them, or one at the other end of an Arcana Pipe");
        s.say(70, util.vector().topOf(dyno), "Their speed is always the same, however much stress there is, up to their limit");
        s.show(lever);
        s.lever(lever);
        s.lit(s.only(dyno), false);
        s.scene.world().setKineticSpeed(train, 0);
        s.say(70, util.vector().topOf(dyno), "A redstone signal stops a Dyno, and it uses no Arcana while it stands still");
        s.lever(lever);
        s.lit(s.only(dyno), true);
        s.scene.world().setKineticSpeed(train, RPM);
        s.scene.idle(20);
        s.end();
    }

    static void turbine(SceneBuilder builder, SceneBuildingUtil util) {
        Stage s = new Stage(builder, util, "dyno_turbine", "Building a Dyno turbine", 7);
        BlockPos front = s.at(3, 1, 3), middle = s.at(4, 1, 3), back = s.at(5, 1, 3), core = s.at(5, 1, 4), lever = s.at(4, 2, 3);
        Selection dynos = util.select().fromTo(front, back), train = util.select().fromTo(1, 1, 3, 5, 1, 3);
        s.show(s.only(front), Direction.DOWN);
        s.show(util.select().fromTo(1, 1, 3, 2, 1, 3), Direction.EAST);
        s.show(middle);
        part(s, front, ArcanaDynoBlock.Part.FRONT);
        part(s, middle, ArcanaDynoBlock.Part.BACK);
        s.show(back);
        part(s, middle, ArcanaDynoBlock.Part.MIDDLE);
        part(s, back, ArcanaDynoBlock.Part.BACK);
        s.scene.idle(5);
        s.say(80, dynos, PonderPalette.GREEN, util.vector().topOf(middle), "Up to three Arcana Dynos in a line that face the same way join into a turbine");
        s.show(s.only(core), Direction.NORTH);
        s.motes(s.only(core), 400);
        s.lit(dynos, true);
        s.scene.world().setKineticSpeed(train, RPM);
        s.scene.effects().rotationDirectionIndicator(s.at(1, 1, 3));
        s.scene.idle(15);
        s.say(70, util.vector().topOf(back), "Live Arcana that reaches any one of them feeds them all");
        s.say(80, util.vector().centerOf(1, 1, 3), "It turns no faster than a single Dyno, but every Dyno adds its own stress capacity and uses its own Arcana");
        s.show(lever);
        s.lever(lever);
        s.lit(dynos, false);
        s.scene.world().setKineticSpeed(train, 0);
        s.say(60, util.vector().topOf(middle), "A redstone signal at any of them stops the whole turbine");
        s.end();
    }

    private static void part(Stage s, BlockPos dyno, ArcanaDynoBlock.Part part) {
        s.scene.world().modifyBlock(dyno, state -> state.setValue(ArcanaDynoBlock.PART, part), false);
    }

    static void combuster(SceneBuilder builder, SceneBuildingUtil util) {
        Stage s = new Stage(builder, util, "arcana_combuster", "Heating with live Arcana", 5);
        BlockPos core = s.at(3, 1, 2), combuster = s.at(2, 1, 2), basin = s.at(2, 2, 2), mixer = s.at(2, 4, 2), lever = s.at(1, 1, 2);
        s.show(combuster);
        s.show(s.only(core), Direction.WEST);
        s.motes(s.only(core).add(s.only(combuster)), 700);
        heat(s, combuster, HeatLevel.KINDLED);
        s.say(70, util.vector().blockSurface(combuster, Direction.WEST), "Arcana Combusters turn live Arcana into heat, like a Blaze Burner that needs no fuel items");
        s.show(basin);
        s.show(util.select().fromTo(2, 1, 3, 2, 4, 3).add(s.only(mixer)), Direction.DOWN);
        s.scene.world().setKineticSpeed(util.select().fromTo(2, 1, 3, 2, 4, 3), 32);
        s.scene.world().setKineticSpeed(s.only(mixer), -32);
        s.scene.idle(5);
        s.scene.world().createItemOnBeltLike(basin, Direction.UP, new ItemStack(ModItems.ARCANA_GEM.get()));
        s.scene.world().modifyBlockEntity(mixer, MechanicalMixerBlockEntity.class, MechanicalMixerBlockEntity::startProcessingBasin);
        s.say(70, util.vector().blockSurface(basin, Direction.WEST), "They heat the basin or boiler above them, and fans that blow through them");
        s.click(util.vector().topOf(core), Pointing.DOWN, SoulCoreContent.SUPERHEAT_UPGRADE.get(), 50);
        heat(s, combuster, HeatLevel.SEETHING);
        s.say(80, util.vector().blockSurface(combuster, Direction.WEST), "With a Superheat Upgrade in the Soul Core they superheat, for more Arcana");
        heat(s, combuster, HeatLevel.KINDLED);
        s.say(70, util.vector().blockSurface(combuster, Direction.WEST), "If there is too little for that, they fall back to normal heat");
        s.show(lever);
        s.lever(lever);
        heat(s, combuster, HeatLevel.NONE);
        s.say(60, util.vector().blockSurface(combuster, Direction.WEST), "A redstone signal puts them out");
        s.end();
    }

    static void bed(SceneBuilder builder, SceneBuildingUtil util) {
        Stage s = new Stage(builder, util, "combuster_bed", "Heating a boiler with a bed of Combusters", 5);
        // It is tall.
        s.scene.scaleSceneView(0.7f);
        s.scene.setSceneOffsetY(-2);
        BlockPos core = s.at(0, 1, 2), lever = s.at(0, 2, 1), corner = s.at(1, 2, 1), boiler = s.at(1, 3, 1);
        Selection plates = util.select().fromTo(1, 1, 1, 3, 1, 3), combusters = util.select().fromTo(1, 2, 1, 3, 2, 3), shafts = util.select().fromTo(1, 7, 2, 3, 7, 2);
        s.show(plates, Direction.UP);
        s.show(combusters, Direction.DOWN);
        s.scene.idle(15);
        s.show(util.select().fromTo(1, 3, 1, 3, 4, 3), Direction.DOWN);
        for (int x = 1; x <= 3; x++) for (int z = 1; z <= 3; z++) {
            boolean north = z > 1, south = z < 3, west = x > 1, east = x < 3;
            s.scene.world().modifyBlock(s.at(x, 2, z), state -> state.setValue(PipeBlock.NORTH, north).setValue(PipeBlock.SOUTH, south)
                    .setValue(PipeBlock.WEST, west).setValue(PipeBlock.EAST, east), false);
        }
        s.show(util.select().fromTo(2, 5, 2, 2, 5, 2).add(shafts), Direction.DOWN);
        s.say(80, combusters, PonderPalette.GREEN, util.vector().blockSurface(s.at(1, 2, 3), Direction.WEST), "Arcana Combusters under the same boiler join into one bed of coals");
        s.show(s.only(core), Direction.EAST);
        s.lit(plates, true);
        s.scene.world().modifyBlocks(combusters, state -> state.setValue(ArcanaCombusterBlock.HEAT, HeatLevel.KINDLED), false);
        activeHeat(s, boiler, 9);
        s.scene.world().setKineticSpeed(shafts, RPM);
        s.motes(s.only(core).add(combusters), 500);
        s.scene.idle(10);
        s.say(80, util.vector().blockSurface(s.at(1, 1, 3), Direction.WEST), "Each one still needs its own live Arcana. A floor of Conduit Plates reaches them all");
        s.say(80, util.vector().blockSurface(s.at(1, 4, 3), Direction.WEST), "Each one adds its own heat, so a bigger bed can drive more Steam Engines");
        s.show(util.select().fromTo(lever.below(), lever), Direction.EAST);
        s.lever(lever);
        heat(s, corner, HeatLevel.NONE);
        activeHeat(s, boiler, 8);
        s.scene.idle(10);
        s.say(80, util.vector().blockSurface(lever, Direction.WEST), "A redstone signal puts out only the Combusters that it reaches");
        s.end();
    }

    private static void activeHeat(Stage s, BlockPos boiler, int heat) {
        s.scene.world().modifyBlockEntityNBT(s.only(boiler), FluidTankBlockEntity.class, tag -> tag.getCompound("Boiler").putInt("ActiveHeat", heat));
    }

    private static void heat(Stage s, BlockPos combuster, HeatLevel heat) {
        s.scene.world().modifyBlock(combuster, state -> state.setValue(ArcanaCombusterBlock.HEAT, heat), false);
    }

    static void collector(SceneBuilder builder, SceneBuildingUtil util) {
        Stage s = new Stage(builder, util, "soul_collector", "Collecting Arcana from the dead", 5);
        BlockPos collector = s.at(2, 1, 2), tank = s.at(3, 1, 2);
        s.show(collector);
        s.motes(s.only(collector), 500);
        s.say(70, util.vector().topOf(collector), "Soul Collectors make liquid Arcana out of deaths nearby");
        s.show(s.only(tank), Direction.WEST);
        die(s, EntityType.ZOMBIE, util.vector().topOf(0, 0, 1), collector);
        s.fill(tank, SoulCoreContent.LIQUID_ARCANA.get(), 400, 4);
        s.say(70, util.vector().blockSurface(tank, Direction.NORTH), "They fill tanks and Soul Cores that touch them. Pipes and buckets can empty them too");
        die(s, EntityType.CREEPER, util.vector().topOf(1, 0, 0), collector);
        s.fill(tank, SoulCoreContent.LIQUID_ARCANA.get(), 500, 4);
        s.say(70, util.vector().topOf(collector), "The more health a creature had, the more Arcana it leaves");
        s.say(60, util.vector().topOf(collector), "Creatures from spawners give less");
        s.end();
    }

    static void pylons(SceneBuilder builder, SceneBuildingUtil util) {
        Stage s = new Stage(builder, util, "collector_pylons", "Building Soul Pylons", 7);
        BlockPos collector = s.at(3, 1, 3);
        s.show(collector);
        s.motes(s.only(collector), 500);
        for (int x : new int[]{1, 5}) for (int z : new int[]{1, 5}) s.show(s.at(x, 1, z));
        for (int x : new int[]{1, 5}) for (int z : new int[]{1, 5}) s.show(s.at(x, 2, z));
        s.say(80, util.vector().blockSurface(s.at(1, 1, 5), Direction.WEST), "Four pylons widen the reach of a Soul Collector. Each is a Soul Iron Casing with a Soul Iron Lamp on top");
        s.say(80, util.select().fromTo(1, 1, 1, 5, 1, 5), PonderPalette.GREEN, util.vector().topOf(1, 0, 3),
                "They stand at the corners of a 5x5 area with the Collector in the middle, on the same level");
        s.scene.world().modifyBlock(collector, state -> state.setValue(SoulCollectorBlock.FORMED, true), false);
        PylonBlock.around(collector).forEach((pos, state) -> s.scene.world().setBlock(pos, state, false));
        s.scene.effects().indicateSuccess(collector);
        s.scene.idle(15);
        s.say(70, util.vector().topOf(collector), "With the last block in place they join by themselves");
        die(s, EntityType.ZOMBIE, util.vector().topOf(3, 0, 0), collector);
        s.say(70, util.vector().topOf(collector), "Now it collects from deaths much farther away");
        s.end();
    }

    /** Falls over, vanishes, and its Arcana flies to the collector. */
    private static void die(Stage s, EntityType<? extends LivingEntity> type, Vec3 at, BlockPos collector) {
        ElementLink<EntityElement> mob = s.mob(type, at, -45);
        s.scene.idle(20);
        // Ponder removes the dead at once, so it only looks dead.
        for (int i = 1; i <= 18; i++) {
            int time = i;
            s.scene.world().modifyEntity(mob, e -> ((LivingEntity) e).deathTime = time);
            s.scene.idle(1);
        }
        s.remove(mob);
        Vec3 from = at.add(0, 0.7, 0), way = Vec3.atCenterOf(collector).add(0, 0.6, 0).subtract(from);
        s.puff(from, ParticleTypes.POOF, new Vec3(0, 0.03, 0), 8, 1);
        s.puff(from, ArcanaParticles.MOTE.get(), way.scale(0.06), 2, 15);
        s.scene.idle(20);
    }
}
