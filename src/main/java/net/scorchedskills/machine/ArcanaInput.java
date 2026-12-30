package net.scorchedskills.machine;

import com.hollingsworth.arsnouveau.api.source.ISourceTile;
import com.hollingsworth.arsnouveau.api.source.ISpecialSourceProvider;
import com.hollingsworth.arsnouveau.api.source.SourceManager;
import com.hollingsworth.arsnouveau.common.block.tile.CreativeSourceJarTile;
import com.hollingsworth.arsnouveau.common.block.tile.SourceJarTile;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.scorchedskills.SkillsConfig;
import net.scorchedskills.core.CoreSource;
import net.scorchedskills.core.SoulCoreBlockEntity;
import net.scorchedskills.core.Vehicles;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * How one machine gets Source, without anything between them: from Soul Cores first, and then from Ars Nouveau's Source
 * Jars. In a base it reaches those within sourceRange blocks, on a vehicle all that are on board.
 */
public final class ArcanaInput {
    private static final int LOOK_AGAIN_TICKS = 20;
    /** How far apart two blocks of a vehicle can be, for finding its jars. */
    private static final int VEHICLE_SIZE = 64;
    /** Blocks around a machine that glow along with it. */
    private static final int GLOW_REACH = 3;

    /** A share this close to all counts as all, to allow for rounding. */
    private static final float ENOUGH = 0.99f;

    private final PowerPriority priority;
    private List<BlockPos> cores = List.of();
    private List<ISourceTile> jars = List.of();
    private long lookAgainAt = Long.MIN_VALUE;
    private boolean hadPower;
    /** What is left of the last whole Source that came from a jar. */
    private float rest;

    public ArcanaInput() {
        this(PowerPriority.MACHINES);
    }

    public ArcanaInput(PowerPriority priority) {
        this.priority = priority;
    }

    /**
     * Takes up to this much, from the nearest cores first, to run the machine for this many ticks. Returns how much
     * there was.
     */
    public float draw(Level level, BlockPos machine, float amount, int ticks) {
        float drawn = supply(cores(level, machine), machine, amount, ticks);
        return drawn + fromJars(amount - drawn);
    }

    /** Takes this much, or nothing at all if there is less. */
    public boolean drawAll(Level level, BlockPos machine, float amount, int ticks) {
        if (!canDraw(level, machine, amount, ticks)) return false;
        draw(level, machine, amount, ticks);
        return true;
    }

    /** The same from only those working cores that pass, and no jars. */
    public boolean drawAll(Level level, BlockPos machine, float amount, int ticks, Predicate<SoulCoreBlockEntity> from) {
        List<SoulCoreBlockEntity> usable = cores(level, machine).stream().filter(core -> core.isWorking() && from.test(core)).toList();
        if (usable.isEmpty() || inCores(usable, machine, amount, ticks) < amount * ENOUGH) return false;
        supply(usable, machine, amount, ticks);
        return true;
    }

    /** Whether there is this much, without taking it. */
    public boolean canDraw(Level level, BlockPos machine, float amount, int ticks) {
        List<SoulCoreBlockEntity> usable = cores(level, machine).stream().filter(SoulCoreBlockEntity::isWorking).toList();
        float inJars = rest + inJars(jars);
        return (!usable.isEmpty() || inJars > 0) && inCores(usable, machine, amount, ticks) + inJars >= amount * ENOUGH;
    }

    private float supply(List<SoulCoreBlockEntity> from, BlockPos machine, float amount, int ticks) {
        float drawn = 0f;
        for (SoulCoreBlockEntity core : from) {
            if (drawn >= amount) break;
            drawn += core.supply(machine, amount - drawn, ticks, priority, false);
        }
        return drawn;
    }

    private float inCores(List<SoulCoreBlockEntity> usable, BlockPos machine, float amount, int ticks) {
        float there = 0f;
        for (SoulCoreBlockEntity core : usable) there += core.supply(machine, amount, ticks, priority, true);
        return there;
    }

    /** Jars only give whole Source. What a machine does not need of it yet stays with the machine. */
    private float fromJars(float amount) {
        if (amount <= 0) return 0f;
        for (ISourceTile jar : jars) {
            int missing = (int) Math.ceil(amount - rest);
            if (missing <= 0) break;
            if (jar instanceof CreativeSourceJarTile) {
                rest += missing;
                break;
            }
            int before = jar.getSource();
            if (before <= 0 || isGone(jar)) continue;
            jar.removeSource(Math.min(missing, before));
            rest += before - jar.getSource();
        }
        float given = Math.min(amount, rest);
        rest -= given;
        return given;
    }

    private static float inJars(List<ISourceTile> jars) {
        float there = 0f;
        for (ISourceTile jar : jars) if (!isGone(jar)) there += jar.getSource();
        return there;
    }

    private static boolean isGone(ISourceTile jar) {
        return jar instanceof BlockEntity entity && entity.isRemoved();
    }

    private List<SoulCoreBlockEntity> cores(Level level, BlockPos machine) {
        long now = level.getGameTime();
        // A clock that ran backwards means the time was changed.
        if (now >= lookAgainAt || lookAgainAt > now + LOOK_AGAIN_TICKS) {
            cores = findCores(level, machine);
            jars = findJars(level, machine);
            lookAgainAt = now + LOOK_AGAIN_TICKS;
            boolean power = inJars(jars) > 0;
            for (BlockPos pos : cores) power |= level.getBlockEntity(pos) instanceof SoulCoreBlockEntity core && core.isWorking();
            if (power != hadPower) ArcanaGlow.checkAround(level, machine, GLOW_REACH);
            hadPower = power;
        }
        List<SoulCoreBlockEntity> found = new ArrayList<>();
        for (BlockPos pos : cores) {
            if (level.isLoaded(pos) && level.getBlockEntity(pos) instanceof SoulCoreBlockEntity core) found.add(core);
        }
        return found;
    }

    private static int distance(BlockPos a, BlockPos b) {
        return Math.max(Math.abs(a.getX() - b.getX()), Math.max(Math.abs(a.getY() - b.getY()), Math.abs(a.getZ() - b.getZ())));
    }

    /** Every core this machine can draw from, nearest first. */
    public static List<BlockPos> findCores(Level level, BlockPos machine) {
        UUID vehicle = Vehicles.at(level, machine);
        List<BlockPos> found = new ArrayList<>();
        for (SoulCoreBlockEntity core : SoulCoreBlockEntity.loaded(level)) if (reaches(level, core.getBlockPos(), machine, vehicle)) found.add(core.getBlockPos());
        found.sort(Comparator.comparingDouble(pos -> pos.distSqr(machine)));
        return found;
    }

    /** Whether Source gets from one place to the other, which is on this vehicle or on none. */
    private static boolean reaches(Level level, BlockPos from, BlockPos machine, @Nullable UUID vehicle) {
        if (vehicle != null) return vehicle.equals(Vehicles.at(level, from));
        return distance(from, machine) <= SkillsConfig.SOURCE_RANGE.get() && Vehicles.at(level, from) == null;
    }

    /** Source Jars, and what else gives Source to Ars Nouveau's own blocks, except for Soul Cores. */
    private static List<ISourceTile> findJars(Level level, BlockPos machine) {
        UUID vehicle = Vehicles.at(level, machine);
        int range = vehicle == null ? SkillsConfig.SOURCE_RANGE.get() : VEHICLE_SIZE;
        List<BlockEntity> found = new ArrayList<>();
        for (int x = SectionPos.blockToSectionCoord(machine.getX() - range); x <= SectionPos.blockToSectionCoord(machine.getX() + range); x++) {
            for (int z = SectionPos.blockToSectionCoord(machine.getZ() - range); z <= SectionPos.blockToSectionCoord(machine.getZ() + range); z++) {
                if (!(level.getChunk(x, z, net.minecraft.world.level.chunk.status.ChunkStatus.FULL, false) instanceof LevelChunk chunk)) continue;
                for (BlockEntity entity : chunk.getBlockEntities().values()) {
                    if (entity instanceof SourceJarTile && reaches(level, entity.getBlockPos(), machine, vehicle)) found.add(entity);
                }
            }
        }
        found.sort(Comparator.comparingDouble(entity -> entity.getBlockPos().distSqr(machine)));
        List<ISourceTile> jars = new ArrayList<>();
        for (BlockEntity entity : found) jars.add((ISourceTile) entity);
        for (ISpecialSourceProvider other : SourceManager.INSTANCE.canTakeSourceNearby(machine, level, range)) {
            if (!(other instanceof CoreSource) && reaches(level, other.getCurrentPos(), machine, vehicle)) jars.add(other.getSource());
        }
        return jars;
    }

    /** Whether a machine in this place would find any Source. */
    static boolean hasPower(Level level, BlockPos pos) {
        for (BlockPos at : findCores(level, pos)) if (level.getBlockEntity(at) instanceof SoulCoreBlockEntity core && core.isWorking()) return true;
        return inJars(findJars(level, pos)) > 0;
    }
}
