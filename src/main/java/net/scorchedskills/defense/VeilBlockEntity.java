package net.scorchedskills.defense;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.event.entity.living.LivingEvent;
import net.neoforged.neoforge.event.entity.player.ArrowLooseEvent;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.scorchedskills.ScorchedSkills;
import net.scorchedskills.SkillsConfig;
import net.scorchedskills.core.AttackTarget;
import net.scorchedskills.core.Vehicles;
import net.scorchedskills.machine.DeviceBlockEntity;
import net.scorchedskills.machine.PowerPriority;
import net.scorchedskills.fuel.FuelContent;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Makes mobs notice its vehicle, and those on board, only from close by. Shooting and superheat fuel give the vehicle away. */
@EventBusSubscriber(modid = ScorchedSkills.MODID)
public class VeilBlockEntity extends DeviceBlockEntity {
    private static final int LOOK_TICKS = 20;
    /** Chunks around it that are searched for thrusters. */
    private static final int LOOK_CHUNKS = 4;
    private static final boolean PROPULSION = ModList.get().isLoaded("createpropulsion");

    /** Veils that tick, on the server. */
    private static final Set<VeilBlockEntity> VEILS = new HashSet<>();

    /** Ticks until it works again after something gave its vehicle away. */
    private int revealed;

    public VeilBlockEntity(BlockPos pos, BlockState state) {
        super(DefenseContent.VEIL_ENTITY.get(), pos, state, PowerPriority.DEFENSE);
    }

    public static void forgetAll() {
        VEILS.clear();
    }

    @Override
    protected void serverTick(Level level) {
        VEILS.add(this);
        if (revealed > 0) revealed--;
        UUID vehicle = Vehicles.at(level, worldPosition);
        if (PROPULSION && vehicle != null && level.getGameTime() % LOOK_TICKS == 0 && burnsSuperheat(level, vehicle)) reveal();
        if (level.getGameTime() % WORK_TICKS != 0) return;
        if (vehicle == null) status = Status.NO_VEHICLE;
        else if (level.hasNeighborSignal(worldPosition)) status = Status.STOPPED;
        else if (revealed > 0) status = Status.REVEALED;
        else status = power.drawAll(level, worldPosition, SkillsConfig.VEIL_SOURCE.get().floatValue() * WORK_TICKS / 20f, WORK_TICKS, core -> true) ? Status.WORKING : Status.NO_ARCANA;
        BlockState state = getBlockState();
        if (state.getValue(VeilBlock.LIT) != isOn()) level.setBlock(worldPosition, state.setValue(VeilBlock.LIT, isOn()), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
    }

    private void reveal() {
        revealed = SkillsConfig.VEIL_REVEALED_SECONDS.get() * 20;
        if (status == Status.WORKING) status = Status.REVEALED;
        setChanged();
    }

    /** Whether one of Create Propulsion's thrusters on this vehicle runs on superheat Arcanojet. */
    private boolean burnsSuperheat(Level level, UUID vehicle) {
        int x = SectionPos.blockToSectionCoord(worldPosition.getX()), z = SectionPos.blockToSectionCoord(worldPosition.getZ());
        for (int cx = x - LOOK_CHUNKS; cx <= x + LOOK_CHUNKS; cx++) for (int cz = z - LOOK_CHUNKS; cz <= z + LOOK_CHUNKS; cz++) {
            BlockPos corner = new BlockPos(SectionPos.sectionToBlockCoord(cx), worldPosition.getY(), SectionPos.sectionToBlockCoord(cz));
            if (!level.isLoaded(corner)) continue;
            for (BlockEntity block : List.copyOf(level.getChunkAt(corner).getBlockEntities().values())) {
                if (!BuiltInRegistries.BLOCK.getKey(block.getBlockState().getBlock()).getNamespace().equals("createpropulsion")) continue;
                if (holdsSuperheat(level, block.getBlockPos()) && vehicle.equals(Vehicles.at(level, block.getBlockPos()))
                        && block.saveWithoutMetadata(level.registryAccess()).getFloat("Thrust") > 0) return true;
            }
        }
        return false;
    }

    private static boolean holdsSuperheat(Level level, BlockPos pos) {
        for (Direction side : Direction.values()) {
            IFluidHandler tank = level.getCapability(Capabilities.FluidHandler.BLOCK, pos, side);
            if (tank == null) continue;
            for (int i = 0; i < tank.getTanks(); i++) if (tank.getFluidInTank(i).is(FuelContent.SUPERHEAT_ARCANOJET.still().get())) return true;
        }
        return false;
    }

    private boolean isAboard(Entity entity) {
        AABB bounds = level == null || entity.level() != level ? null : Vehicles.bounds(level, worldPosition);
        return bounds != null && bounds.inflate(1).intersects(entity.getBoundingBox());
    }

    /** Someone shot. If they are on a veiled vehicle, that gives it away. */
    public static void fired(Player player) {
        for (VeilBlockEntity veil : VEILS) if (veil.isAboard(player)) veil.reveal();
    }

    /** A weapon mounted here fired. */
    public static void firedFrom(Level level, BlockPos weapon) {
        UUID vehicle = Vehicles.at(level, weapon);
        if (vehicle == null) return;
        for (VeilBlockEntity veil : VEILS) if (veil.level == level && vehicle.equals(Vehicles.at(level, veil.worldPosition))) veil.reveal();
    }

    @SubscribeEvent
    public static void onArrow(ArrowLooseEvent event) {
        if (!event.getLevel().isClientSide && event.hasAmmo()) fired(event.getEntity());
    }

    /** Mobs look for targets within their follow range times this. Those that already attack keep on. */
    @SubscribeEvent
    public static void onVisibility(LivingEvent.LivingVisibilityEvent event) {
        if (VEILS.isEmpty() || !(event.getLookingEntity() instanceof Mob)) return;
        LivingEntity seen = event.getEntity();
        for (VeilBlockEntity veil : VEILS) {
            if (!veil.isOn() || !veil.hides(seen)) continue;
            event.modifyVisibility(SkillsConfig.VEIL_NOTICE.get());
            return;
        }
    }

    private boolean hides(LivingEntity seen) {
        if (seen.level() != level) return false;
        if (!(seen instanceof AttackTarget target)) return isAboard(seen);
        UUID vehicle = Vehicles.at(level, worldPosition);
        return target.owner() != null && vehicle != null && vehicle.equals(Vehicles.at(level, target.owner().getBlockPos()));
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        VEILS.remove(this);
    }

    @Override
    protected int extra() {
        return 0;
    }

    @Override
    public List<Component> describe() {
        return List.of(statusLine());
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("revealed", revealed);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        revealed = tag.getInt("revealed");
    }
}
