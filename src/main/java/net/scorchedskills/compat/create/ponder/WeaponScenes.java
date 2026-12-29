package net.scorchedskills.compat.create.ponder;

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
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.phys.Vec3;
import net.scorchedskills.arcana.ArcanaParticles;
import net.scorchedskills.machine.DeviceBlockEntity;
import net.scorchedskills.machine.DeviceBlockEntity.Status;
import net.scorchedskills.weapon.LanceBlock;
import net.scorchedskills.weapon.LanceBlockEntity;
import net.scorchedskills.weapon.MortarBlock;
import net.scorchedskills.weapon.MortarBlockEntity;
import net.scorchedskills.weapon.MortarShell;
import net.scorchedskills.weapon.WeaponContent;

import java.util.function.Consumer;

/** Mounted weapons and the seat they are controlled from. */
final class WeaponScenes {
    private WeaponScenes() {}

    private static void change(Stage s, BlockPos pos, Consumer<CompoundTag> change) {
        s.scene.world().modifyBlockEntityNBT(s.only(pos), DeviceBlockEntity.class, change);
    }

    private static void status(Stage s, BlockPos pos, Status status) {
        change(s, pos, tag -> tag.putInt("status", status.ordinal()));
    }

    private static void put(CompoundTag tag, String name, Vec3 at) {
        tag.putDouble(name + "_x", at.x);
        tag.putDouble(name + "_y", at.y);
        tag.putDouble(name + "_z", at.z);
    }

    private static void aim(Stage s, BlockPos weapon, Vec3 at) {
        change(s, weapon, tag -> put(tag, "posed", at));
    }

    private static void shoot(Stage s, BlockPos weapon, Vec3 to) {
        change(s, weapon, tag -> {
            tag.putInt("shots", tag.getInt("shots") + 1);
            put(tag, "target", to);
        });
    }

    /** A second of fire. */
    private static void volley(Stage s, Vec3 to, BlockPos... repeaters) {
        for (BlockPos repeater : repeaters) status(s, repeater, Status.FIRING);
        for (int i = 0; i < 5; i++) {
            for (BlockPos repeater : repeaters) shoot(s, repeater, to);
            s.puff(to, ArcanaParticles.MOTE.get(), new Vec3(0, 0.03, 0), 3, 1);
            s.scene.idle(4);
        }
        for (BlockPos repeater : repeaters) status(s, repeater, Status.READY);
    }

    static void fireControl(SceneBuilder builder, SceneBuildingUtil util) {
        Stage s = new Stage(builder, util, "fire_control", "Aiming mounted weapons from a Fire Control", 7);
        BlockPos station = s.at(1, 2, 3), core = s.at(1, 1, 3), left = s.at(3, 2, 2), right = s.at(3, 2, 4);
        Vec3 seat = util.vector().topOf(station);
        s.show(s.only(core), Direction.UP);
        s.show(station);
        s.lit(s.only(station), true);
        status(s, station, Status.READY);
        s.motes(s.only(core), 700);
        s.scene.overlay().showControls(seat, Pointing.DOWN, 50).rightClick();
        s.say(80, seat, "A Fire Control is a seat for a gunner. Use it with an empty hand to sit down");
        status(s, station, Status.WORKING);
        s.show(util.select().fromTo(2, 1, 2, 3, 2, 4), Direction.DOWN);
        Selection weapons = s.only(left).add(s.only(right));
        s.lit(weapons, true);
        for (BlockPos weapon : new BlockPos[]{left, right}) status(s, weapon, Status.READY);
        Vec3 near = util.vector().of(6.5, 2, 0.5), far = util.vector().of(6.5, 2, 6.5);
        for (BlockPos weapon : new BlockPos[]{left, right}) aim(s, weapon, near);
        s.say(80, util.vector().topOf(left), "Every weapon on the same vehicle then aims where you look. In a base it reaches the ones nearby");
        ElementLink<EntityElement> zombie = s.mob(EntityType.ZOMBIE, util.vector().topOf(6, 0, 6), 90);
        for (BlockPos weapon : new BlockPos[]{left, right}) aim(s, weapon, far);
        s.scene.idle(15);
        s.scene.overlay().showControls(seat, Pointing.DOWN, 40).leftClick();
        volley(s, far, left, right);
        volley(s, far, left, right);
        s.remove(zombie);
        s.say(80, seat, "Hold the attack button to fire. You can't use the gun in your hand meanwhile");
        s.say(80, util.vector().topOf(right), "Hits count as yours, and leave you, your allies and your own Soul Core alone");
        s.lit(weapons, false);
        for (BlockPos weapon : new BlockPos[]{left, right}) status(s, weapon, Status.NO_ARCANA);
        s.say(80, util.vector().topOf(core), "When a Soul Core can't feed everything, weapons go without first");
        s.end();
    }

    static void repeater(SceneBuilder builder, SceneBuildingUtil util) {
        Stage s = new Stage(builder, util, "soul_repeater", "Firing soul bolts with a Soul Repeater", 7);
        BlockPos floor = s.at(2, 2, 2), wall = s.at(3, 3, 3), core = s.at(3, 4, 4), lever = s.at(2, 1, 1);
        s.show(util.select().fromTo(2, 1, 4, 3, 3, 4).add(util.select().fromTo(2, 1, 2, 2, 1, 3)), Direction.UP);
        s.show(floor);
        s.show(s.only(wall), Direction.SOUTH);
        s.show(core);
        s.lit(s.only(floor).add(s.only(wall)), true);
        for (BlockPos weapon : new BlockPos[]{floor, wall}) status(s, weapon, Status.READY);
        s.motes(s.only(core), 600);
        s.say(70, util.vector().topOf(floor), "Soul Repeaters can be mounted on floors, walls and ceilings");
        s.show(s.only(lever), Direction.SOUTH);
        s.scene.world().toggleRedstonePower(s.only(lever));
        s.scene.effects().indicateRedstone(lever);
        Vec3 ahead = util.vector().of(7, 2.7, 2.5);
        volley(s, ahead, floor);
        volley(s, ahead, floor);
        s.say(70, util.vector().centerOf(lever), "Without a gunner, a redstone signal makes one fire straight ahead");
        volley(s, ahead, floor);
        s.say(60, util.vector().topOf(core), "It takes live Arcana only while it fires");
        s.scene.world().toggleRedstonePower(s.only(lever));
        for (Vec3 at : new Vec3[]{util.vector().of(3.5, 7, 0), util.vector().of(0, 5, 6), util.vector().of(6.5, 1.8, 6.5)}) {
            aim(s, floor, at);
            s.scene.idle(20);
        }
        s.say(90, util.vector().topOf(floor), "A gunner at a Fire Control can aim it all around, but only a little below its mount");
        s.end();
    }

    static void lance(SceneBuilder builder, SceneBuildingUtil util) {
        Stage s = new Stage(builder, util, "arcana_lance", "Piercing armor with an Arcana Lance", 9);
        s.scene.scaleSceneView(0.8f);
        BlockPos breech = s.at(0, 2, 4), muzzle = s.at(4, 2, 4), core = s.at(0, 1, 4), lever = s.at(2, 2, 3);
        Selection row = util.select().fromTo(breech, muzzle);
        s.show(util.select().fromTo(1, 1, 3, 4, 1, 4), Direction.UP);
        LanceBlock.Part[] parts = {LanceBlock.Part.BREECH, LanceBlock.Part.COIL_1, LanceBlock.Part.COIL_2, LanceBlock.Part.COIL_3, LanceBlock.Part.MUZZLE};
        for (int i = 0; i < parts.length; i++) s.show(breech.east(i));
        for (int i = 0; i < parts.length; i++) {
            LanceBlock.Part part = parts[i];
            s.scene.world().modifyBlock(breech.east(i), state -> state.setValue(LanceBlock.PART, part), false);
        }
        status(s, muzzle, Status.READY);
        s.say(80, row, PonderPalette.GREEN, util.vector().topOf(s.at(2, 2, 4)), "Five Arcana Lances in a row that face the same way join into one");
        s.show(s.only(core), Direction.EAST);
        s.lit(row, true);
        s.motes(row.copy().add(s.only(core)), 600);
        ElementLink<EntityElement> first = s.mob(EntityType.ZOMBIE, util.vector().of(6.5, 1, 4.5), 90), second = s.mob(EntityType.ZOMBIE, util.vector().of(8, 1, 4.5), 90);
        s.show(lever);
        s.lever(lever);
        status(s, muzzle, Status.CHARGING);
        s.say(LanceBlockEntity.CHARGE_TICKS - 12, util.vector().centerOf(lever), "It charges while it has a redstone signal, or while a gunner holds the trigger");
        Vec3 end = util.vector().of(12, 2.5, 4.5);
        change(s, muzzle, tag -> {
            tag.putInt("charge", 0);
            tag.putInt("status", Status.FIRING.ordinal());
        });
        shoot(s, muzzle, end);
        s.puff(util.vector().of(6.5, 2.2, 4.5), ArcanaParticles.MOTE.get(), new Vec3(0, 0.03, 0), 12, 1);
        s.puff(util.vector().of(8, 2.2, 4.5), ArcanaParticles.MOTE.get(), new Vec3(0, 0.03, 0), 12, 1);
        s.scene.idle(3);
        s.remove(first);
        s.remove(second);
        s.say(90, util.vector().of(7, 2.5, 4.5), "Fully charged, it fires a beam through every creature in its way. Armor and hard hulls don't weaken it");
        status(s, muzzle, Status.READY);
        aim(s, muzzle, util.vector().of(12, 5, 2));
        s.say(80, util.vector().blockSurface(muzzle, Direction.EAST), "Only its lens turns, so a gunner has to point the vehicle roughly at the target");
        s.end();
    }

    static void mortar(SceneBuilder builder, SceneBuildingUtil util) {
        Stage s = new Stage(builder, util, "gravity_mortar", "Lobbing shells with a Gravity Mortar", 9);
        s.scene.scaleSceneView(0.7f);
        s.scene.setSceneOffsetY(-2);
        // Facing east, left is north.
        BlockPos corner = s.at(0, 2, 4), core = s.at(0, 1, 5), lever = s.at(1, 2, 6);
        Selection square = util.select().fromTo(0, 2, 4, 1, 2, 5);
        s.show(util.select().fromTo(0, 1, 4, 1, 1, 6).substract(s.only(core)), Direction.UP);
        for (int x = 0; x < 2; x++) for (int z = 4; z < 6; z++) s.show(s.at(x, 2, z));
        for (int x = 0; x < 2; x++) for (int z = 4; z < 6; z++) {
            MortarBlock.Part part = x == 0 ? z == 4 ? MortarBlock.Part.BACK_LEFT : MortarBlock.Part.BACK_RIGHT : z == 4 ? MortarBlock.Part.FRONT_LEFT : MortarBlock.Part.FRONT_RIGHT;
            s.scene.world().modifyBlock(s.at(x, 2, z), state -> state.setValue(MortarBlock.PART, part), false);
        }
        s.say(80, square, PonderPalette.GREEN, util.vector().topOf(corner), "Four Gravity Mortars in a square that face the same way join into one");
        s.show(s.only(core), Direction.EAST);
        s.lit(square, true);
        s.motes(square.copy().add(s.only(core)), 600);
        status(s, corner, Status.CHARGING);
        s.say(MortarBlockEntity.LOAD_TICKS, util.vector().of(1, 4, 5), "With live Arcana it loads a shell and keeps it until it fires");
        status(s, corner, Status.READY);
        s.show(util.select().fromTo(4, 1, 3, 4, 2, 6), Direction.DOWN);
        ElementLink<EntityElement> first = s.mob(EntityType.ZOMBIE, util.vector().topOf(6, 0, 3), 90), second = s.mob(EntityType.ZOMBIE, util.vector().topOf(8, 0, 6), 90);
        s.show(lever);
        s.lever(lever);
        Vec3 middle = util.vector().of(7, 1.2, 5);
        shoot(s, corner, middle);
        change(s, corner, tag -> {
            tag.putInt("load", 0);
            tag.putInt("status", Status.CHARGING.ordinal());
        });
        ElementLink<EntityElement> shell = s.shot(WeaponContent.MORTAR_SHELL.get(), util.vector().of(1.5, 4, 5));
        arc(s, shell, util.vector().of(1.5, 4, 5), middle);
        for (int i = 1; i <= MortarShell.PULL_TICKS; i++) {
            double share = (double) i / MortarShell.PULL_TICKS;
            Vec3 a = util.vector().topOf(6, 0, 3).lerp(middle.add(-0.5, -0.2, -0.3), share), b = util.vector().topOf(8, 0, 6).lerp(middle.add(0.5, -0.2, 0.3), share);
            s.scene.world().modifyEntity(first, e -> e.setPos(a));
            s.scene.world().modifyEntity(second, e -> e.setPos(b));
            s.puff(middle, ArcanaParticles.MOTE.get(), new Vec3(0, 0.05, 0), 2, 1);
            s.scene.idle(1);
        }
        s.remove(shell);
        s.remove(first);
        s.remove(second);
        s.puff(middle, ParticleTypes.EXPLOSION, Vec3.ZERO, 3, 1);
        s.scene.idle(10);
        s.say(60, util.vector().of(4.5, 5, 5), "The shell flies in a high arc, over walls");
        s.say(80, middle, "Where it lands it pulls enemies together, then bursts. No blocks break");
        s.say(80, util.vector().of(1, 4, 5), "A gunner at a Fire Control only has to look where the shell should land");
        s.end();
    }

    private static void arc(Stage s, ElementLink<EntityElement> shell, Vec3 from, Vec3 to) {
        int ticks = 30;
        for (int i = 1; i <= ticks; i++) {
            double share = (double) i / ticks;
            Vec3 at = from.lerp(to, share).add(0, 16 * share * (1 - share), 0);
            s.scene.world().modifyEntity(shell, e -> e.setPos(at));
            s.scene.idle(1);
        }
    }
}
