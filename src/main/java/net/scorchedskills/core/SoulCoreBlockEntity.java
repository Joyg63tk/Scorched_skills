package net.scorchedskills.core;

import com.hollingsworth.arsnouveau.api.source.ISourceCap;
import com.hollingsworth.arsnouveau.api.source.SourceManager;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Clearable;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.scorchedskills.ScorchedSkills;
import net.scorchedskills.SkillsConfig;
import net.scorchedskills.arcana.Mana;
import net.scorchedskills.machine.ArcanaGlow;
import net.scorchedskills.machine.MachineContent;
import net.scorchedskills.machine.PowerPriority;
import net.scorchedskills.machine.Spin;
import org.jetbrains.annotations.Nullable;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Gives machines nearby Source out of source gems and liquid Source, like one of Ars Nouveau's Sourcelinks that has to be fed.
 * They take it with {@link #supply}, which burns fuel at that moment. On a vehicle the core also shields the hull (see CoreShield).
 */
public class SoulCoreBlockEntity extends BlockEntity implements MenuProvider, Clearable, AttackTarget.Owner {
    public static final int FUEL = 0, EFFICIENCY = 1, FIRST_UPGRADE = 2, UPGRADE_SLOTS = 3, EXTRA_FUEL = FIRST_UPGRADE + UPGRADE_SLOTS;
    /** Slots for source gems that each Inventory Upgrade opens. */
    public static final int GEM_SLOTS_PER_UPGRADE = 2;
    public static final int SLOTS = EXTRA_FUEL + UPGRADE_SLOTS * GEM_SLOTS_PER_UPGRADE;
    /** What it burns: the source gems of Ars Nouveau. */
    public static final TagKey<Item> SOURCE_GEMS = ItemTags.create(ScorchedSkills.id("source_gems"));
    /** Tank size without upgrades, and what each Capacity Upgrade adds. As much as one Source Jar. */
    public static final int TANK_BUCKETS = 10;
    private static final int LINK_CHECK_TICKS = 20;

    /** What the screen shows, sent as numbers. */
    public enum Status { NO_FUEL, WORKING, DISABLED }
    public enum LinkStatus { NO_UPGRADE, UNBOUND, AWAY, LINKED }

    private final ItemStackHandler items = new ItemStackHandler(SLOTS) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return accepts(this, slot, stack);
        }

        @Override
        public int getSlotLimit(int slot) {
            return isFuel(slot) ? super.getSlotLimit(slot) : 1;
        }

        @Override
        protected void onContentsChanged(int slot) {
            upgradesChanged();
            setChanged();
        }
    };

    private final FluidTank tank = new FluidTank(TANK_BUCKETS * FluidType.BUCKET_VOLUME, f -> f.is(SoulCoreContent.LIQUID_SOURCE.get())) {
        @Override
        public int fill(FluidStack resource, FluidAction action) {
            // Taking out a Capacity Upgrade can leave more in the tank than it holds. Keep it, but take no more.
            return getFluidAmount() >= getCapacity() ? 0 : super.fill(resource, action);
        }

        @Override
        protected void onContentsChanged() {
            setChanged();
        }
    };

    private final IItemHandler fuelInput = new FuelInput();
    private final IFluidHandler liquidInput = new LiquidInput();
    private final CoreSource source = new CoreSource(this);

    /** The cores in each level, which is how machines find them. Only touched on the server thread. */
    private static final Map<Level, Set<SoulCoreBlockEntity>> LOADED = new WeakHashMap<>();

    private UUID coreId = UUID.randomUUID();
    @Nullable
    private UUID owner;
    @Nullable
    private UUID linkedPlayer;
    /** -1 until it is first used, which counts as full. */
    private float health = -1f;
    private boolean disabled;
    /** What is left of the gem or liquid burned last. */
    private float live;

    private final CoreLoad machines = new CoreLoad();
    /** Source it spent on its shield and repairs in the last second. */
    private float ownUse;

    /** What goggles show. On the server what was sent last, on the client what came in. */
    private int[] readout = {};

    /** The linked player, while they are close enough and carry the link. Looked up once a second. */
    @Nullable
    private Player link;
    /** Each linked player's core. */
    private static final Map<UUID, WeakReference<SoulCoreBlockEntity>> LINKED = new ConcurrentHashMap<>();
    /** Game time until which it takes half damage. */
    private long surgeUntil;
    private int ticks;
    private final Spin spin = new Spin();
    @Nullable
    private AttackTarget target;
    /** The projectile that hit the hull last and what it cost, so its own explosion does not count twice. */
    private int lastProjectile = -1;
    private float lastProjectileDamage;

    private final ContainerData screenData = new ContainerData() {
        @Override
        public int get(int i) {
            return switch (i) {
                case 0 -> (int) Math.ceil(health());
                case 1 -> (int) Math.ceil(maxHealth());
                case 2 -> tank.getFluidAmount();
                case 3 -> tank.getCapacity();
                case 4 -> status().ordinal();
                case 5 -> linkStatus().ordinal();
                case 6 -> (int) Math.ceil(live);
                case 7 -> tenths(load());
                default -> tenths(tier().output());
            };
        }

        @Override
        public void set(int i, int value) {}

        @Override
        public int getCount() {
            return SoulCoreMenu.DATA;
        }
    };

    public SoulCoreBlockEntity(BlockPos pos, BlockState state) {
        super(SoulCoreContent.SOUL_CORE_ENTITY.get(), pos, state);
    }

    /** How far its rings have turned, on the client. */
    public Spin spin() {
        return spin;
    }

    public CoreTier tier() {
        return getBlockState().getBlock() instanceof SoulCoreBlock block ? block.tier() : CoreTier.MARK_1;
    }

    // Slots and tank

    public static boolean isFuel(int slot) {
        return slot == FUEL || slot >= EXTRA_FUEL;
    }

    /** Whether this slot is there, with the upgrades in the others. */
    public static boolean isOpen(IItemHandler items, int slot) {
        return slot < EXTRA_FUEL + GEM_SLOTS_PER_UPGRADE * count(items, CoreUpgrade.INVENTORY);
    }

    /** Whether this stack may go in this slot, next to what the other slots hold. */
    public static boolean accepts(IItemHandler items, int slot, ItemStack stack) {
        if (isFuel(slot)) return stack.is(SOURCE_GEMS) && isOpen(items, slot);
        if (!(stack.getItem() instanceof CoreUpgradeItem item) || !item.upgrade().fits(slot)) return false;
        int others = 0;
        for (int i = EFFICIENCY; i < EXTRA_FUEL; i++) {
            if (i != slot && items.getStackInSlot(i).getItem() instanceof CoreUpgradeItem o && o.upgrade() == item.upgrade()) others++;
        }
        return others < item.upgrade().limit();
    }

    public int count(CoreUpgrade upgrade) {
        return count(items, upgrade);
    }

    private static int count(IItemHandler items, CoreUpgrade upgrade) {
        int n = 0;
        for (int i = EFFICIENCY; i < EXTRA_FUEL; i++) {
            if (items.getStackInSlot(i).getItem() instanceof CoreUpgradeItem item && item.upgrade() == upgrade) n++;
        }
        return n;
    }

    private void upgradesChanged() {
        tank.setCapacity(TANK_BUCKETS * (1 + count(CoreUpgrade.CAPACITY)) * FluidType.BUCKET_VOLUME);
        if (level != null && !level.isClientSide) {
            // An unused core stays full, whatever its upgrades.
            if (health >= 0) health = Math.min(health, maxHealth());
            if (count(CoreUpgrade.LINK) == 0) {
                linkedPlayer = null;
                link = null;
            }
        }
    }

    public ItemStackHandler items() {
        return items;
    }

    public FluidTank tank() {
        return tank;
    }

    /** For funnels, chutes and hoppers: gems go in, nothing comes out. */
    public IItemHandler fuelInput() {
        return fuelInput;
    }

    /** For pipes and buckets: liquid Source goes in, nothing comes out. */
    public IFluidHandler liquidInput() {
        return liquidInput;
    }

    /** For Ars Nouveau's relays. */
    public ISourceCap source() {
        return source.cap();
    }

    /** Every core in this level whose chunk is loaded. */
    public static Iterable<SoulCoreBlockEntity> loaded(Level level) {
        return LOADED.getOrDefault(level, Set.of());
    }

    @Override
    public void setLevel(Level level) {
        super.setLevel(level);
        track();
    }

    @Override
    public void clearRemoved() {
        super.clearRemoved();
        track();
    }

    private void track() {
        if (!(level instanceof ServerLevel)) return;
        LOADED.computeIfAbsent(level, l -> new LinkedHashSet<>()).add(this);
        SourceManager.INSTANCE.addInterface(level, source);
    }

    public ContainerData screenData() {
        return screenData;
    }

    // Arcana

    private float fuelFactor() {
        return SkillsConfig.FUEL_EFFICIENCY.get().floatValue() * (1f + SkillsConfig.CORE_EFFICIENCY.get().floatValue() * count(CoreUpgrade.EFFICIENCY));
    }

    /**
     * Takes live Source for a machine, burning liquid Source, then gems, then the linked player's mana.
     * Returns how much there was, up to the amount asked for. A disabled core gives nothing. Machines go through
     * {@link #supply}, which keeps to the core's output.
     */
    public float draw(float amount, boolean simulate) {
        if (disabled || amount <= 0) return 0f;
        float perMb = fuelFactor();
        float perGem = SkillsConfig.SOURCE_PER_GEM.get() * perMb;
        float perMana = SkillsConfig.SOURCE_PER_MANA.get().floatValue();
        Player from = link;
        if (simulate) {
            float all = live + tank.getFluidAmount() * perMb + gems() * perGem;
            if (from != null) all += Mana.amount(from) * perMana;
            return Math.min(amount, all);
        }
        if (live < amount && !tank.isEmpty()) {
            int mb = Math.min(tank.getFluidAmount(), (int) Math.ceil((amount - live) / perMb));
            live += tank.drain(mb, IFluidHandler.FluidAction.EXECUTE).getAmount() * perMb;
        }
        // The extra slots run out first.
        for (int slot = SLOTS - 1; slot >= 0; slot--) {
            while (isFuel(slot) && live < amount && !items.extractItem(slot, 1, false).isEmpty()) live += perGem;
        }
        float given = Math.min(amount, live);
        live -= given;
        if (given < amount && from != null) {
            float mana = Math.min((amount - given) / perMana, Mana.amount(from));
            if (mana > 0 && Mana.spend(from, mana)) given += mana * perMana;
        }
        setChanged();
        return given;
    }

    /** Source gems in all its slots. */
    public int gems() {
        int n = 0;
        for (int i = 0; i < SLOTS; i++) if (isFuel(i)) n += items.getStackInSlot(i).getCount();
        return n;
    }

    /** What its fuel is worth to Ars Nouveau's blocks. The mana of a linked player is not for them. */
    int exportable() {
        return disabled ? 0 : (int) (live / fuelFactor()) + tank.getFluidAmount() + gems() * SkillsConfig.SOURCE_PER_GEM.get();
    }

    /** Gives Ars Nouveau's blocks this much, or what there is. */
    int takeSource(int amount, boolean simulate) {
        int given = Math.min(amount, exportable());
        if (given <= 0) return 0;
        if (!simulate) draw(given * fuelFactor(), false);
        return given;
    }

    /** Keeps Source that was taken and not used after all, like the rest of a burned gem. */
    void giveBack(int amount) {
        live += amount * fuelFactor();
        setChanged();
    }

    /** Takes in Source from them, as liquid. */
    int addSource(int amount, boolean simulate) {
        return amount <= 0 ? 0 : liquidInput.fill(new FluidStack(SoulCoreContent.LIQUID_SOURCE, amount), simulate ? IFluidHandler.FluidAction.SIMULATE : IFluidHandler.FluidAction.EXECUTE);
    }

    /**
     * Gives a machine what it needs to run for this many ticks, as far as this core has fuel and output to spare. Asking
     * again in time keeps the machine's share for it.
     */
    public float supply(BlockPos machine, float amount, int ticks, PowerPriority priority, boolean simulate) {
        long now = level.getGameTime();
        float given = draw(Math.min(amount, machines.roomFor(machine, priority, tier().output(), ownUse, now) * ticks / 20f), simulate);
        if (!simulate) machines.claim(machine, priority, given, ticks, now);
        return given;
    }

    /** Source per second that goes to machines, its shield and its repairs. */
    public float load() {
        return level == null ? 0f : ownUse + machines.total(level.getGameTime());
    }

    private static int tenths(float value) {
        return Math.round(value * 10f);
    }

    /** Both in tenths of Arcana per second. */
    public static Component outputText(int load, int output) {
        return output <= 0 ? Component.translatable("gui.scorched_skills.core.output_unlimited", SoulCoreContent.number(load / 10f))
                : Component.translatable("gui.scorched_skills.core.output", SoulCoreContent.number(load / 10f), SoulCoreContent.number(output / 10f));
    }

    private boolean hasFuel() {
        return draw(0.001f, true) > 0;
    }

    /** Whether it gives power and, on a vehicle, shields the hull. */
    public boolean isWorking() {
        return !isRemoved() && !disabled && hasFuel();
    }

    public Status status() {
        return disabled ? Status.DISABLED : hasFuel() ? Status.WORKING : Status.NO_FUEL;
    }

    // Health

    public float maxHealth() {
        return (float) (tier().health() + SkillsConfig.CORE_ARMOR_HEALTH.get() * count(CoreUpgrade.ARMOR));
    }

    public float health() {
        return health < 0 ? maxHealth() : health;
    }

    /** Taken off every hit. */
    public float armor() {
        return (float) (SkillsConfig.CORE_ARMOR.get() * count(CoreUpgrade.ARMOR));
    }

    public boolean isDisabled() {
        return disabled;
    }

    /** Lowers its health, after hull and armor. At 0 it stops working until it is repaired. */
    public void damage(float amount) {
        if (amount <= 0 || disabled) return;
        if (isSurging()) amount /= 2;
        health = Math.max(0f, health() - amount);
        Vec3 at = Vehicles.toWorld(level, Vec3.atCenterOf(worldPosition));
        if (health <= 0) disabled = true;
        level.playSound(null, at.x, at.y, at.z, disabled ? SoundEvents.BEACON_DEACTIVATE : SoundEvents.AMETHYST_BLOCK_HIT,
                SoundSource.BLOCKS, disabled ? 2f : 1f, disabled ? 0.6f : 0.8f);
        if (level instanceof ServerLevel s) {
            s.sendParticles(disabled ? ParticleTypes.LARGE_SMOKE : ParticleTypes.ENCHANTED_HIT, at.x, at.y, at.z, disabled ? 40 : 8, 0.5, 0.5, 0.5, 0.05);
        }
        if (disabled) {
            live = 0f;
            refresh();
        }
        setChanged();
    }

    /** Raises its health and returns how much was repaired. A disabled core starts again at half health. */
    public float repair(float amount) {
        float before = health();
        health = Math.min(maxHealth(), before + amount);
        if (disabled && health >= maxHealth() / 2) {
            disabled = false;
            if (level != null) level.playSound(null, worldPosition, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 1f, 1f);
        }
        setChanged();
        return health - before;
    }

    @Override
    public float struck(LivingEntity attacker, float damage, BlockPos where) {
        return CoreShield.hit(this, attacker, damage, where);
    }

    /** Remembers what a projectile's direct hit cost. */
    void rememberHit(int projectileId, float damage) {
        lastProjectile = projectileId;
        lastProjectileDamage = damage;
    }

    /** What the direct hit of this projectile already cost. */
    float alreadyDealtBy(int projectileId) {
        return projectileId == lastProjectile ? lastProjectileDamage : 0f;
    }

    // Owner and Soul Link

    public UUID coreId() {
        return coreId;
    }

    @Nullable
    public UUID owner() {
        return owner;
    }

    public void setOwner(UUID owner) {
        this.owner = owner;
        setChanged();
    }

    @Nullable
    public UUID linkedPlayer() {
        return linkedPlayer;
    }

    /** The linked player, while in range with the link on them. */
    @Nullable
    public Player link() {
        return link;
    }

    public LinkStatus linkStatus() {
        if (count(CoreUpgrade.LINK) == 0) return LinkStatus.NO_UPGRADE;
        return linkedPlayer == null ? LinkStatus.UNBOUND : link == null ? LinkStatus.AWAY : LinkStatus.LINKED;
    }

    /** Ties this core to the player holding the link. Replaces any other player it was tied to. */
    public boolean bind(Player player, ItemStack soulLink) {
        if (count(CoreUpgrade.LINK) == 0) return false;
        soulLink.set(SoulCoreContent.BOUND_CORE.get(), coreId);
        linkedPlayer = player.getUUID();
        checkLink();
        setChanged();
        return true;
    }

    /** Looks the linked player up again. */
    public void checkLink() {
        link = null;
        if (linkedPlayer == null || level == null || count(CoreUpgrade.LINK) == 0) return;
        Player player = level.getPlayerByUUID(linkedPlayer);
        double range = SkillsConfig.LINK_RANGE.get();
        if (player == null || !player.isAlive() || !coreId.equals(SoulLinkItem.coreOf(player))) return;
        if (Vehicles.distanceToSqr(level, player.position(), Vec3.atCenterOf(worldPosition)) <= range * range) {
            link = player;
            LINKED.put(player.getUUID(), new WeakReference<>(this));
        }
    }

    /** The core that this player is linked to and close enough to, or null. */
    @Nullable
    public static SoulCoreBlockEntity linkedTo(Player player) {
        WeakReference<SoulCoreBlockEntity> ref = LINKED.get(player.getUUID());
        SoulCoreBlockEntity core = ref == null ? null : ref.get();
        return core == null || core.isRemoved() || core.link != player ? null : core;
    }

    /** Repairs this share of its health at once and halves the damage it takes for a while. */
    public void surge(float share, int ticks) {
        if (level == null) return;
        repair(maxHealth() * share);
        surgeUntil = level.getGameTime() + ticks;
        Vec3 at = Vehicles.toWorld(level, Vec3.atCenterOf(worldPosition));
        level.playSound(null, at.x, at.y, at.z, SoundEvents.BEACON_POWER_SELECT, SoundSource.BLOCKS, 1.5f, 1.2f);
        if (level instanceof ServerLevel s) s.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, at.x, at.y, at.z, 40, 0.6, 0.6, 0.6, 0.05);
    }

    private boolean isSurging() {
        return level != null && level.getGameTime() < surgeUntil;
    }

    // Ticking

    public static void serverTick(Level level, BlockPos pos, BlockState state, SoulCoreBlockEntity core) {
        CoreShield.track(core);
        // What was built on a vehicle glows only once it finds the core there, which did not change.
        if (core.ticks == 0) ArcanaGlow.coreChanged((ServerLevel) level, pos);
        if (core.ticks++ % LINK_CHECK_TICKS == 0) {
            core.everySecond();
            core.sendReadout();
        }
        core.refresh();
    }

    private void everySecond() {
        checkLink();
        ownUse = 0f;
        if (!isWorking()) return;
        if (Vehicles.at(level, worldPosition) != null) ownUse += draw(SkillsConfig.SHIELD_UPKEEP.get().floatValue(), false);
        int repairers = count(CoreUpgrade.REPAIR);
        float missing = maxHealth() - health();
        if (repairers > 0 && missing > 0) {
            float cost = SkillsConfig.CORE_REPAIR_COST.get().floatValue();
            float heal = Math.min(missing, repairers * SkillsConfig.CORE_REPAIR.get().floatValue());
            if (cost <= 0) {
                repair(heal);
            } else {
                float spent = draw(heal * cost, false);
                ownUse += spent;
                repair(spent / cost);
            }
        }
    }

    /** Brings the glow and what mobs aim at in line with whether it works. */
    private void refresh() {
        if (!(level instanceof ServerLevel s) || isRemoved()) return;
        boolean working = isWorking();
        BlockState state = getBlockState();
        if (state.hasProperty(SoulCoreBlock.LIT) && state.getValue(SoulCoreBlock.LIT) != working) {
            level.setBlockAndUpdate(worldPosition, state.setValue(SoulCoreBlock.LIT, working));
            ArcanaGlow.coreChanged(s, worldPosition);
        }
        boolean wanted = working && SkillsConfig.MOBS_TARGET_VEHICLES.get() && Vehicles.at(level, worldPosition) != null;
        if (!wanted) {
            dropTarget();
        } else if (target == null || target.isRemoved()) {
            // Not every tick, in case the spot it appears at is not loaded.
            if (ticks % LINK_CHECK_TICKS == 1) target = AttackTarget.spawn(s, this);
        } else {
            target.follow();
        }
    }

    private void dropTarget() {
        if (target != null) target.discard();
        target = null;
    }

    @Nullable
    public AttackTarget target() {
        return target;
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        if (level instanceof ServerLevel s) {
            Set<SoulCoreBlockEntity> loaded = LOADED.get(level);
            if (loaded != null && loaded.remove(this) && s.isLoaded(worldPosition)) ArcanaGlow.coreChanged(s, worldPosition);
        }
        dropTarget();
        CoreShield.untrack(this);
    }

    // Goggles

    private int[] readoutNow() {
        return new int[]{status().ordinal(), linkStatus().ordinal(), (int) Math.ceil(health()), (int) Math.ceil(maxHealth()),
                tank.getFluidAmount(), tank.getCapacity(), gems(), tenths(load()), tenths(tier().output())};
    }

    /** Only goggles need this. The screen gets its own numbers. */
    private void sendReadout() {
        if (!MachineContent.CREATE) return;
        int[] now = readoutNow();
        if (Arrays.equals(now, readout)) return;
        readout = now;
        level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    /** What it is doing, line by line, from what the server last sent. */
    public List<Component> describe() {
        int[] r = readout;
        if (r.length < 9) return List.of();
        List<Component> lines = new ArrayList<>();
        Status status = Status.values()[r[0]];
        lines.add(Component.translatable("gui.scorched_skills.core.status." + status.name().toLowerCase(Locale.ROOT))
                .withStyle(status == Status.WORKING ? ChatFormatting.LIGHT_PURPLE : status == Status.DISABLED ? ChatFormatting.RED : ChatFormatting.GOLD));
        lines.add(Component.translatable("gui.scorched_skills.machine_health", r[2], r[3]).withStyle(ChatFormatting.GRAY));
        lines.add(outputText(r[7], r[8]).copy().withStyle(r[8] > 0 && r[7] >= r[8] ? ChatFormatting.GOLD : ChatFormatting.GRAY));
        lines.add(Component.translatable("gui.scorched_skills.core.tank", r[4], r[5]).withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("gui.scorched_skills.core.gems", r[6]).withStyle(ChatFormatting.GRAY));
        LinkStatus link = LinkStatus.values()[r[1]];
        if (link != LinkStatus.NO_UPGRADE) {
            lines.add(Component.translatable("gui.scorched_skills.core.link." + link.name().toLowerCase(Locale.ROOT)).withStyle(ChatFormatting.GRAY));
        }
        return lines;
    }

    /** Clients only get what goggles show. */
    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        if (MachineContent.CREATE) tag.putIntArray("readout", readoutNow());
        return tag;
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    // Saving

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("items", items.serializeNBT(registries));
        tag.put("tank", tank.writeToNBT(registries, new CompoundTag()));
        tag.putUUID("core_id", coreId);
        if (owner != null) tag.putUUID("owner", owner);
        if (linkedPlayer != null) tag.putUUID("linked_player", linkedPlayer);
        tag.putFloat("health", health);
        tag.putBoolean("disabled", disabled);
        tag.putFloat("live", live);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("readout")) readout = tag.getIntArray("readout");
        if (tag.contains("health")) health = tag.getFloat("health");
        disabled = tag.getBoolean("disabled");
        live = tag.getFloat("live");
        if (tag.hasUUID("core_id")) coreId = tag.getUUID("core_id");
        owner = tag.hasUUID("owner") ? tag.getUUID("owner") : null;
        linkedPlayer = tag.hasUUID("linked_player") ? tag.getUUID("linked_player") : null;
        if (tag.contains("tank")) tank.readFromNBT(registries, tag.getCompound("tank"));
        if (tag.contains("items")) {
            // Cores from before the Inventory Upgrade had fewer slots.
            CompoundTag slots = tag.getCompound("items").copy();
            slots.putInt("Size", SLOTS);
            items.deserializeNBT(registries, slots);
        }
        // Loading the slots does not count as changing them.
        tank.setCapacity(TANK_BUCKETS * (1 + count(CoreUpgrade.CAPACITY)) * FluidType.BUCKET_VOLUME);
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        components.set(SoulCoreContent.CORE_STATE.get(), new CoreState(health, disabled, tank.getFluidAmount(), live));
    }

    @Override
    protected void applyImplicitComponents(DataComponentInput input) {
        super.applyImplicitComponents(input);
        CoreState state = input.get(SoulCoreContent.CORE_STATE.get());
        if (state == null) return;
        health = state.health();
        disabled = state.disabled();
        live = state.live();
        tank.setFluid(state.liquid() <= 0 ? FluidStack.EMPTY : new FluidStack(SoulCoreContent.LIQUID_SOURCE.get(), state.liquid()));
    }

    /**
     * Empties it. Sable calls this on the old block after copying a core onto a vehicle, so that breaking the old
     * one does not drop everything a second time.
     */
    @Override
    public void clearContent() {
        for (int i = 0; i < SLOTS; i++) items.setStackInSlot(i, ItemStack.EMPTY);
        tank.setFluid(FluidStack.EMPTY);
        live = 0f;
    }

    // Screen

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new SoulCoreMenu(id, inventory, this);
    }

    private final class FuelInput implements IItemHandler {
        /** The first slot is the one it always has. */
        private static int real(int slot) {
            return slot == 0 ? FUEL : EXTRA_FUEL + slot - 1;
        }

        @Override
        public int getSlots() {
            return 1 + SLOTS - EXTRA_FUEL;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return items.getStackInSlot(real(slot));
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return items.insertItem(real(slot), stack, simulate);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return ItemStack.EMPTY;
        }

        @Override
        public int getSlotLimit(int slot) {
            return items.getSlotLimit(real(slot));
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return items.isItemValid(real(slot), stack);
        }
    }

    private final class LiquidInput implements IFluidHandler {
        @Override
        public int getTanks() {
            return 1;
        }

        @Override
        public FluidStack getFluidInTank(int i) {
            return tank.getFluid();
        }

        @Override
        public int getTankCapacity(int i) {
            return tank.getCapacity();
        }

        @Override
        public boolean isFluidValid(int i, FluidStack stack) {
            return tank.isFluidValid(stack);
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            return tank.fill(resource, action);
        }

        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {
            return FluidStack.EMPTY;
        }

        @Override
        public FluidStack drain(int maxDrain, FluidAction action) {
            return FluidStack.EMPTY;
        }
    }
}
