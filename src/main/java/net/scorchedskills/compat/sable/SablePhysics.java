package net.scorchedskills.compat.sable;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.physics.handle.RigidBodyHandle;
import dev.ryanhcode.sable.api.physics.mass.MassData;
import dev.ryanhcode.sable.mixinterface.clip_overwrite.ClipContextExtension;
import dev.ryanhcode.sable.physics.config.dimension_physics.DimensionPhysicsData;
import dev.ryanhcode.sable.platform.SableEventPlatform;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.system.SubLevelPhysicsSystem;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.scorchedskills.SkillsConfig;
import net.scorchedskills.core.Vehicles;
import net.scorchedskills.lift.KeelBlockEntity;
import net.scorchedskills.lift.LiftBlockEntity;
import net.scorchedskills.lift.SkidBlockEntity;
import org.joml.Vector3d;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Pushes vehicles for Lift Keels and Hover Skids. Only touched with Sable installed. Impulses go to Sable in the
 * vehicle's own frame, so everything is worked out in the world and turned into that frame at the end.
 */
public final class SablePhysics {
    /** Seconds in which a lift brings its vehicle to the speed it wants. Several times longer than a physics step. */
    private static final double RESPONSE = 0.2;
    /** Force beyond what holds the most weight a lift can carry, to speed up and to catch a fall. Too heavy a vehicle gets none. */
    private static final double KEEL_SPARE = 1.25, SKID_SPARE = 2.5;
    /** Blocks the vehicle can lag behind the height a keel aims for. */
    private static final double MAX_LAG = 2;
    private static final double SINK_SPEED = 1;
    /** How strongly a keel levels its vehicle, and how strongly it slows its tumbling. */
    private static final double LEVELING = 4, STEADYING = 3;
    /** How a keel ship loses sideways speed per second: this share of it, and up to this much more, which ends a slow drift. */
    private static final double KEEL_DRAG = 0.05, KEEL_BRAKE = 0.3;
    /** Blocks above its height at which a skid still pushes. */
    private static final double SKID_REACH = 1.5;
    /** The share of its sideways speed a hovering vehicle loses per second. */
    private static final double SKID_DRAG = 0.4;
    /** From the middle of a skid to its underside, and to the points around it where it feels for ground. */
    private static final double UNDERSIDE = 0.5, FEELERS = 0.9;

    private SablePhysics() {}

    public static void register() {
        SableEventPlatform.INSTANCE.onPhysicsTick(SablePhysics::tick);
    }

    public static float weight(Level level, BlockPos pos) {
        if (!(Sable.HELPER.getContaining(level, pos) instanceof ServerSubLevel vehicle)) return 0f;
        MassData mass = vehicle.getMassTracker();
        return mass == null || mass.isInvalid() ? 0f : (float) mass.getMass();
    }

    private static void tick(SubLevelPhysicsSystem system, double seconds) {
        Map<ServerSubLevel, List<KeelBlockEntity>> keels = new HashMap<>();
        Map<ServerSubLevel, List<SkidBlockEntity>> skids = new HashMap<>();
        for (LiftBlockEntity lift : LiftBlockEntity.pushing(system.getLevel())) {
            if (!(Sable.HELPER.getContaining(system.getLevel(), lift.getBlockPos()) instanceof ServerSubLevel vehicle) || vehicle.isRemoved()) continue;
            if (lift instanceof KeelBlockEntity keel) keels.computeIfAbsent(vehicle, v -> new ArrayList<>()).add(keel);
            if (lift instanceof SkidBlockEntity skid) skids.computeIfAbsent(vehicle, v -> new ArrayList<>()).add(skid);
        }
        keels.forEach((vehicle, on) -> {
            Body body = Body.of(system, vehicle);
            if (body != null) hold(body, on, seconds);
        });
        skids.forEach((vehicle, on) -> {
            Body body = Body.of(system, vehicle);
            if (body != null) hover(body, on, seconds);
        });
    }

    /** A vehicle as it is in this physics step. Everything but the center in its own blocks is in the world. */
    private record Body(ServerSubLevel vehicle, RigidBodyHandle handle, MassData mass, Vector3d center, Vector3d speed, Vector3d turning, double gravity) {
        static Body of(SubLevelPhysicsSystem system, ServerSubLevel vehicle) {
            MassData mass = vehicle.getMassTracker();
            RigidBodyHandle handle = system.getPhysicsHandle(vehicle);
            if (mass == null || mass.isInvalid() || handle == null || !handle.isValid()) return null;
            Vector3d center = vehicle.logicalPose().transformPosition(new Vector3d(mass.getCenterOfMass()));
            return new Body(vehicle, handle, mass, center, handle.getLinearVelocity(new Vector3d()), handle.getAngularVelocity(new Vector3d()),
                    DimensionPhysicsData.getGravity(vehicle.getLevel(), center).length());
        }

        Vector3d toVehicle(Vector3d direction) {
            return vehicle.logicalPose().transformNormalInverse(new Vector3d(direction));
        }
    }

    /** All keels of a vehicle work as one. They push at its center of mass, so where they are does not matter. */
    private static void hold(Body body, List<KeelBlockEntity> keels, double seconds) {
        double maxSpeed = SkillsConfig.KEEL_SPEED.get(), capacity = 0, target = 0, command = 0;
        int aiming = 0;
        boolean holding = false, climbing = false;
        for (KeelBlockEntity keel : keels) {
            capacity += keel.capacity();
            command += keel.command();
            holding |= keel.isHolding();
            climbing |= keel.isClimbing();
            if (Double.isNaN(keel.target())) continue;
            target += keel.target();
            aiming++;
        }
        double wanted = -SINK_SPEED;
        if (holding) {
            double climb = Mth.clamp(command, -1, 1) * maxSpeed;
            target = aiming == 0 ? body.center.y : target / aiming;
            // Only gravity slows a climb, so it ends where the vehicle comes to rest and not where the signal stopped.
            if (climbing && climb <= 0 && body.speed.y > 0) target = body.center.y + body.speed.y * body.speed.y / (2 * Math.max(body.gravity, 0.1));
            target = Mth.clamp(target + climb * seconds, body.center.y - MAX_LAG, body.center.y + MAX_LAG);
            for (KeelBlockEntity keel : keels) keel.setTarget(target, climb > 0);
            wanted = Mth.clamp((target - body.center.y) * 1.5 + climb, -maxSpeed - 1, maxSpeed + 1);
        }
        double weight = body.mass.getMass();
        double force = Mth.clamp(weight * ((wanted - body.speed.y) / RESPONSE + body.gravity), 0, capacity * body.gravity * (weight > capacity ? 1 : KEEL_SPARE));
        double sideways = Math.hypot(body.speed.x, body.speed.z);
        double drag = holding && sideways > 1.0e-4 ? weight * Math.min(1, capacity / weight) * (KEEL_DRAG + Math.min(1, KEEL_BRAKE / sideways)) : 0;
        Vector3d impulse = body.toVehicle(new Vector3d(-body.speed.x * drag, force, -body.speed.z * drag).mul(seconds));
        // Turns the vehicle's own up toward the world's. Turning around the world's up is left to its rudders.
        Vector3d up = body.toVehicle(new Vector3d(0, 1, 0)), turning = body.toVehicle(body.turning);
        turning.fma(-turning.dot(up), up);
        Vector3d correction = new Vector3d(up.z, 0, -up.x).mul(LEVELING).fma(-STEADYING, turning).mul(Math.min(1, capacity / weight) * seconds);
        body.handle.applyLinearAndAngularImpulse(impulse, body.mass.getInertiaTensor().transform(correction), true);
    }

    /** Each skid pushes where it is, so together they also keep the vehicle level with the ground. */
    private static void hover(Body body, List<SkidBlockEntity> skids, double seconds) {
        List<SkidBlockEntity> near = new ArrayList<>();
        for (SkidBlockEntity skid : skids) {
            Vec3 at = Vehicles.toWorld(body.vehicle.getLevel(), Vec3.atCenterOf(skid.getBlockPos()));
            long now = body.vehicle.getLevel().getGameTime();
            if (skid.isGroundOld(now)) skid.setGround(findGround(body.vehicle, at, skid.height() + SKID_REACH + UNDERSIDE), now);
            if (!Double.isNaN(skid.ground())) near.add(skid);
        }
        if (near.isEmpty()) return;
        double share = body.mass.getMass() / near.size();
        Vector3d impulse = new Vector3d(), torque = new Vector3d();
        for (SkidBlockEntity skid : near) {
            Vec3 middle = Vec3.atCenterOf(skid.getBlockPos());
            Vector3d inBlocks = new Vector3d(middle.x, middle.y, middle.z);
            Vector3d at = body.vehicle.logicalPose().transformPosition(new Vector3d(inBlocks));
            Vector3d speed = new Vector3d(body.turning).cross(new Vector3d(at).sub(body.center)).add(body.speed);
            double gap = at.y - UNDERSIDE - skid.ground();
            // Lets go softly at the edge of its reach.
            double grip = Mth.clamp((skid.height() + SKID_REACH - gap) * 2, 0, 1);
            double wanted = Mth.clamp((skid.height() - gap) * 3, -2, 3);
            double force = Mth.clamp(share * ((wanted - speed.y) / RESPONSE + body.gravity), 0, skid.capacity() * body.gravity * (skid.load() > skid.capacity() ? 1 : SKID_SPARE)) * grip;
            double drag = Math.min(share, skid.capacity()) * SKID_DRAG * grip;
            Vector3d push = body.toVehicle(new Vector3d(-speed.x * drag, force, -speed.z * drag).mul(seconds));
            impulse.add(push);
            torque.add(new Vector3d(inBlocks).sub(body.mass.getCenterOfMass()).cross(push));
        }
        body.handle.applyLinearAndAngularImpulse(impulse, torque, true);
    }

    /** The highest ground, water or other vehicle under a skid, so that it rides over holes. NaN if there is none in reach. */
    private static double findGround(ServerSubLevel vehicle, Vec3 at, double reach) {
        double highest = Double.NaN;
        for (int i = 0; i < 5; i++) {
            Vec3 from = at.add(i == 1 ? FEELERS : i == 2 ? -FEELERS : 0, 0, i == 3 ? FEELERS : i == 4 ? -FEELERS : 0);
            ClipContext ray = new ClipContext(from, from.add(0, -reach, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, CollisionContext.empty());
            ((ClipContextExtension) ray).sable$setIgnoredSubLevel(vehicle);
            BlockHitResult hit = vehicle.getLevel().clip(ray);
            if (hit.getType() == HitResult.Type.MISS) continue;
            double y = Vehicles.toWorld(vehicle.getLevel(), hit.getLocation()).y;
            if (Double.isNaN(highest) || y > highest) highest = y;
        }
        return highest;
    }
}
