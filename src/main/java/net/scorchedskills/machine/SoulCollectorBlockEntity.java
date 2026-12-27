package net.scorchedskills.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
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

import java.util.HashSet;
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
        if (level.getGameTime() % PUSH_TICKS == 0) collector.output.push(level, pos);
        if (level.getGameTime() % SYNC_TICKS == 0 && collector.sent != collector.output.amount()) {
            collector.sent = collector.output.amount();
            level.sendBlockUpdated(pos, state, state, Block.UPDATE_CLIENTS);
        }
    }

    /** What it holds, for a player to read. */
    public Component report() {
        return Component.translatable("message.scorched_skills.collector_holds", output.amount(), output.getTankCapacity(0));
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
        double best = Math.pow(SkillsConfig.COLLECTOR_RADIUS.get(), 2);
        SoulCollectorBlockEntity nearest = null;
        for (SoulCollectorBlockEntity c : COLLECTORS) {
            if (c.level != level || c.output.room() <= 0) continue;
            double distance = Vehicles.distanceToSqr(level, dead.position(), Vec3.atCenterOf(c.worldPosition));
            if (distance > best) continue;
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
