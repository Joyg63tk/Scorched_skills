package net.scorchedskills.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidType;
import net.scorchedskills.SkillsConfig;
import net.scorchedskills.arcana.ArcanaEvents;
import net.scorchedskills.core.Vehicles;

import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class SoulCollectorBlockEntity extends BlockEntity {
    private static final int TANK_BUCKETS = 4;
    private static final int PUSH_TICKS = 10, SYNC_TICKS = 20;

    /** Collectors that tick, on the server. */
    private static final Set<SoulCollectorBlockEntity> COLLECTORS = new HashSet<>();

    private final LiquidOutput output = new LiquidOutput(TANK_BUCKETS, this::setChanged);
    /** What is left of deaths worth less than a whole mB. */
    private float rest;
    /** What clients were told it holds. */
    private int sent;

    public SoulCollectorBlockEntity(BlockPos pos, BlockState state) {
        super(MachineContent.SOUL_COLLECTOR_ENTITY.get(), pos, state);
    }

    public LiquidOutput output() {
        return output;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, SoulCollectorBlockEntity collector) {
        COLLECTORS.add(collector);
        if (level.getGameTime() % PUSH_TICKS == 0) {
            collector.output.push(level, pos);
            collector.checkPylons(level);
            state = collector.getBlockState();
        }
        if (level.getGameTime() % SYNC_TICKS == 0 && collector.sent != collector.output.amount()) {
            collector.sent = collector.output.amount();
            level.sendBlockUpdated(pos, state, state, Block.UPDATE_CLIENTS);
        }
    }

    private boolean hasPylons() {
        return getBlockState().getValue(SoulCollectorBlock.FORMED);
    }

    /** Joins the pylons around it once all four are there, and lets go of them when one is gone. */
    private void checkPylons(Level level) {
        Map<BlockPos, BlockState> pylons = PylonBlock.around(worldPosition);
        // Some may be in a chunk that is not there.
        if (!pylons.keySet().stream().allMatch(level::isLoaded)) return;
        if (hasPylons()) {
            if (pylons.entrySet().stream().allMatch(e -> level.getBlockState(e.getKey()) == e.getValue())) return;
            level.setBlockAndUpdate(worldPosition, getBlockState().setValue(SoulCollectorBlock.FORMED, false));
            pylons.forEach((pos, pylon) -> {
                if (level.getBlockState(pos) == pylon) PylonBlock.restore(level, pos, pylon);
            });
            return;
        }
        if (!missing(level).isEmpty()) return;
        // The pylons look for this, so it comes first.
        level.setBlockAndUpdate(worldPosition, getBlockState().setValue(SoulCollectorBlock.FORMED, true));
        pylons.forEach(level::setBlockAndUpdate);
        level.playSound(null, worldPosition, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 0.8f, 1.2f);
    }

    private Map<Block, Integer> missing(Level level) {
        Map<Block, Integer> missing = new LinkedHashMap<>();
        PylonBlock.plan(worldPosition).forEach((pos, wanted) -> {
            if (!level.getBlockState(pos).is(wanted)) missing.merge(wanted, 1, Integer::sum);
        });
        return missing;
    }

    /** How many blocks away a death can be. */
    public double reach() {
        return hasPylons() ? SkillsConfig.PYLON_RADIUS.get() : SkillsConfig.COLLECTOR_RADIUS.get();
    }

    /** What it holds, and what its pylons do or still need, for a player to read. */
    public List<Component> describe() {
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable("message.scorched_skills.collector_holds", output.amount(), output.getTankCapacity(0)));
        if (level == null) return lines;
        if (hasPylons()) {
            lines.add(Component.translatable("gui.scorched_skills.collector.pylons", new DecimalFormat("0.#").format(reach())));
            return lines;
        }
        Map<Block, Integer> missing = missing(level);
        if (missing.values().stream().mapToInt(i -> i).sum() == PylonBlock.plan(worldPosition).size()) return lines;
        MutableComponent list = Component.empty();
        missing.forEach((block, count) -> {
            if (!list.getSiblings().isEmpty()) list.append(", ");
            list.append(Component.translatable("gui.scorched_skills.extractor.rig_block", count, block.getName()));
        });
        lines.add(Component.translatable("gui.scorched_skills.collector.pylons_missing", list));
        return lines;
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        COLLECTORS.remove(this);
    }

    public static void forgetAll() {
        COLLECTORS.clear();
    }

    /** Gives a death to the closest collector in reach that has room. Returns the mB it made. */
    public static int collect(ServerLevel level, LivingEntity dead) {
        double best = Double.MAX_VALUE;
        SoulCollectorBlockEntity nearest = null;
        for (SoulCollectorBlockEntity c : COLLECTORS) {
            if (c.level != level || c.output.room() <= 0) continue;
            double distance = Vehicles.distanceToSqr(level, dead.position(), Vec3.atCenterOf(c.worldPosition));
            if (distance > best || distance > c.reach() * c.reach()) continue;
            best = distance;
            nearest = c;
        }
        return nearest == null ? 0 : nearest.absorb(level, dead);
    }

    private int absorb(ServerLevel level, LivingEntity dead) {
        float arcana = ArcanaEvents.worth(dead, SkillsConfig.COLLECTOR_SHARE.get());
        rest += arcana * FluidType.BUCKET_VOLUME / SkillsConfig.ARCANA_PER_BUCKET.get();
        int whole = Math.min((int) rest, output.room());
        rest -= (int) rest;
        output.make(whole);
        setChanged();
        if (arcana > 0) ArcanaEvents.trail(level, dead.getBoundingBox().getCenter(), Vehicles.toWorld(level, Vec3.atCenterOf(worldPosition)));
        return whole;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        output.save(tag, registries);
        tag.putFloat("rest", rest);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        output.load(tag, registries);
        rest = tag.getFloat("rest");
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveCustomOnly(registries);
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
