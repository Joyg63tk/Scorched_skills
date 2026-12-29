package net.scorchedskills.compat.create.ponder;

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
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.scorchedskills.arcana.ArcanaParticles;
import net.scorchedskills.defense.BarrierBlock;
import net.scorchedskills.defense.BarrierBlockEntity;
import net.scorchedskills.defense.DefenseBlockEntity;
import net.scorchedskills.defense.DefenseBlockEntity.Status;
import net.scorchedskills.defense.InterceptorBlockEntity;

/** What keeps shots and monsters away. */
final class DefenseScenes {
    private DefenseScenes() {}

    private static void status(Stage s, BlockPos pos, Status status) {
        s.scene.world().modifyBlockEntityNBT(s.only(pos), DefenseBlockEntity.class, tag -> tag.putInt("status", status.ordinal()));
    }

    static void barrier(SceneBuilder builder, SceneBuildingUtil util) {
        Stage s = new Stage(builder, util, "barrier_projector", "Stopping shots with a Barrier Projector", 9);
        s.scene.scaleSceneView(0.65f);
        s.scene.setSceneOffsetY(-2);
        BlockPos left = s.at(3, 4, 5), middle = s.at(4, 4, 5), right = s.at(5, 4, 5), core = s.at(6, 4, 5), lever = s.at(2, 4, 5);
        Selection row = util.select().fromTo(left, right);
        s.show(util.select().fromTo(2, 1, 5, 6, 3, 5), Direction.UP);
        for (BlockPos pos : new BlockPos[]{left, middle, right}) s.show(pos);
        BarrierBlock.Part[] parts = {BarrierBlock.Part.LEFT, BarrierBlock.Part.MIDDLE, BarrierBlock.Part.RIGHT};
        for (int i = 0; i < parts.length; i++) {
            BarrierBlock.Part part = parts[i];
            s.scene.world().modifyBlock(left.east(i), state -> state.setValue(BarrierBlock.PART, part), false);
        }
        s.scene.idle(5);
        s.say(80, row, PonderPalette.GREEN, util.vector().blockSurface(left, Direction.WEST), "Three Barrier Projectors side by side that face the same way join into one");
        s.show(s.only(core), Direction.WEST);
        s.lit(row, true);
        status(s, middle, Status.WORKING);
        s.motes(s.only(core), 900);
        s.scene.idle(20);
        // Ponder draws blocks over the wall, so outline it. Until it breaks:
        outline(s, 432);
        Vec3 wall = util.vector().of(0, 5, 3.5);
        s.say(70, wall, "With live Arcana it holds up a wall in front of it");
        s.mob(EntityType.SKELETON, util.vector().topOf(6, 0, 0), 20);
        s.scene.idle(10);
        hit(s, middle, util.vector().of(6.5, 2.5, 0.5));
        hit(s, middle, util.vector().of(6.5, 2.5, 0.5));
        s.say(70, wall, "The wall stops shots, beams and explosions that come from in front");
        Vec3 behind = util.vector().of(2.5, 2.5, 8), out = util.vector().of(2.5, 2.5, 0);
        ElementLink<EntityElement> yours = s.shot(EntityType.SNOWBALL, behind);
        s.fly(yours, behind, out, 20);
        s.remove(yours);
        s.say(80, wall, "Your own shots pass out through it from behind. Creatures can walk through both ways");
        s.say(80, wall, "Every hit costs it health. When it was not hit for a moment, it recovers for extra Arcana");
        hit(s, middle, util.vector().of(6.5, 2.5, 0.5));
        status(s, middle, Status.BROKEN);
        s.scene.idle(15);
        s.say(80, util.vector().blockSurface(left, Direction.WEST), "A barrier with no health left breaks. It comes back after a while, but weakened");
        status(s, middle, Status.WORKING);
        s.scene.idle(25);
        outline(s, 8);
        s.show(lever);
        s.lever(lever);
        status(s, middle, Status.STOPPED);
        s.scene.idle(10);
        s.say(60, util.vector().blockSurface(lever, Direction.WEST), "A redstone signal lowers the wall");
        s.end();
    }

    private static void outline(Stage s, int ticks) {
        s.scene.overlay().chaseBoundingBoxOutline(PonderPalette.INPUT, "wall", new AABB(0, 1, 3.5, 9, 9, 3.5), ticks);
    }

    /** An arrow that ends at the wall. */
    private static void hit(Stage s, BlockPos middle, Vec3 from) {
        Vec3 to = new Vec3(from.x, from.y, 3.4);
        ElementLink<EntityElement> arrow = s.shot(EntityType.ARROW, from);
        s.fly(arrow, from, to, 6);
        s.remove(arrow);
        // From the middle of the wall. Someone behind it who looks north has east on their right.
        float across = (float) (from.x - middle.getX() - 0.5), up = (float) (from.y - middle.getY() - 0.5);
        s.scene.world().modifyBlockEntityNBT(s.only(middle), BarrierBlockEntity.class, tag -> {
            tag.putInt("hits", tag.getInt("hits") + 1);
            tag.putFloat("hit_across", across);
            tag.putFloat("hit_up", up);
        });
        s.scene.idle(12);
    }

    static void interceptor(SceneBuilder builder, SceneBuildingUtil util) {
        Stage s = new Stage(builder, util, "interceptor", "Shooting down explosives with an Interceptor", 7);
        BlockPos interceptor = s.at(3, 2, 4), core = s.at(4, 2, 4), lever = s.at(2, 2, 4);
        s.show(util.select().fromTo(2, 1, 4, 4, 1, 4), Direction.UP);
        s.show(interceptor);
        s.show(s.only(core), Direction.WEST);
        s.lit(s.only(interceptor), true);
        status(s, interceptor, Status.READY);
        s.motes(s.only(core), 700);
        s.scene.idle(10);
        intercept(s, interceptor, util.vector().of(1, 5, 0), util.vector().of(2, 4.2, 2));
        s.say(70, util.vector().topOf(interceptor), "Interceptors shoot rockets, grenades and fireballs out of the air");
        s.say(70, util.vector().topOf(interceptor), "Each shot takes live Arcana, and then it needs a moment to reload");
        intercept(s, interceptor, util.vector().of(6, 5, 0), util.vector().of(5, 4.2, 2));
        s.say(70, util.vector().topOf(interceptor), "They ignore bullets and beams, and can't shoot at what they don't see");
        s.say(80, util.vector().topOf(interceptor), "The shots of the player who placed one, and of that player's team, are safe from it");
        s.show(lever);
        s.lever(lever);
        s.lit(s.only(interceptor), false);
        status(s, interceptor, Status.STOPPED);
        s.say(60, util.vector().blockSurface(lever, Direction.WEST), "A redstone signal stops it");
        s.end();
    }

    private static void intercept(Stage s, BlockPos interceptor, Vec3 from, Vec3 to) {
        ElementLink<EntityElement> fireball = s.shot(EntityType.FIREBALL, from);
        s.fly(fireball, from, to, 20);
        s.scene.world().modifyBlockEntityNBT(s.only(interceptor), InterceptorBlockEntity.class, tag -> {
            tag.putInt("shots", tag.getInt("shots") + 1);
            tag.putDouble("target_x", to.x);
            tag.putDouble("target_y", to.y);
            tag.putDouble("target_z", to.z);
        });
        s.scene.idle(1);
        s.remove(fireball);
        s.puff(to, ParticleTypes.EXPLOSION, Vec3.ZERO, 1, 1);
        s.puff(to, ArcanaParticles.MOTE.get(), new Vec3(0, 0.03, 0), 8, 1);
        s.scene.idle(12);
    }

    static void veil(SceneBuilder builder, SceneBuildingUtil util) {
        Stage s = new Stage(builder, util, "veil_projector", "Hiding a vehicle with a Veil Projector", 7);
        Selection ship = util.select().fromTo(1, 1, 2, 5, 3, 4);
        BlockPos veil = s.at(2, 3, 3), core = s.at(3, 3, 3), lever = s.at(1, 3, 3);
        ElementLink<WorldSectionElement> hull = s.scene.world().showIndependentSection(ship.copy().substract(s.only(lever)), Direction.DOWN);
        s.scene.world().moveSection(hull, new Vec3(0, 1, 0), 0);
        s.scene.idle(20);
        s.lit(s.only(veil), true);
        status(s, veil, Status.WORKING);
        s.motes(hull, s.only(veil).add(s.only(core)), 700);
        Vec3 top = util.vector().centerOf(veil.above());
        s.say(70, top, "A Veil Projector hides its vehicle, and everyone on board, from mobs");
        s.mob(EntityType.SKELETON, util.vector().topOf(1, 0, 0), 150);
        s.scene.idle(10);
        s.say(80, util.vector().topOf(1, 2, 0), "They notice the vehicle only from close by. Those that already attack it keep on");
        s.lit(s.only(veil), false);
        status(s, veil, Status.REVEALED);
        s.scene.idle(5);
        s.say(80, top, "Shooting from on board gives the vehicle away for a while. So does superheat Arcanojet in its thrusters");
        s.lit(s.only(veil), true);
        status(s, veil, Status.WORKING);
        s.scene.idle(20);
        s.scene.world().showSectionAndMerge(s.only(lever), Direction.DOWN, hull);
        s.scene.idle(16);
        s.lever(lever, 1);
        s.lit(s.only(veil), false);
        status(s, veil, Status.STOPPED);
        s.say(60, util.vector().centerOf(lever.above()), "A redstone signal stops it");
        s.end();
    }
}
