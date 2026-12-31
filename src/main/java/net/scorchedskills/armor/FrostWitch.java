package net.scorchedskills.armor;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.BlockSnapshot;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.scorchedskills.ScorchedSkills;
import net.scorchedskills.SkillsConfig;
import net.scorchedskills.arcana.Mana;
import net.scorchedskills.armor.SetPiece.Part;
import net.scorchedskills.compat.Headshots;
import net.scorchedskills.compat.ScorchedGunsCompat;
import net.scorchedskills.element.Element;
import net.scorchedskills.element.ElementAttributes;
import net.scorchedskills.element.StatusBuildup;
import net.scorchedskills.element.StatusEffects;
import net.scorchedskills.network.ModNetwork;
import org.jetbrains.annotations.Nullable;

import java.lang.ref.WeakReference;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/** The cold set, for hunting one big target. */
@EventBusSubscriber(modid = ScorchedSkills.MODID)
public final class FrostWitch {
    public static final int MAX_GRUDGE = 6;
    private static final double MARK_RANGE = 64;
    private static final int MARK_TICKS = 20;
    private static final float SHOTS_TAKEN = 0.85f;
    private static final float GRIP = 0.6f;
    private static final int ICE_REACH = 2;
    private static final double RING_DAMAGE = 0.15;
    private static final float KILL_MANA = 20, HEADSHOT_MANA = 4;
    private static final double THRESHOLD = -0.2;
    private static final double GRUDGE_DAMAGE = 0.04;
    private static final int GRUDGE_LASTS = 120;
    private static final int SNAP_LASTS = 100, FREEZE_TICKS = 40;
    private static final double SNAP_BOSS_SHARE = 0.5, FROZEN_DAMAGE = 0.5;

    /** An enemy that Cold Snap froze solid. The shot after the one that did it, whichever pellets it has, hurts it more. */
    private record Frozen(LivingEntity target, long until, long byShot, long brokenBy) {}

    /** Only touched on the server thread. */
    private static final class State {
        Set<Part> parts = Set.of();
        WeakReference<LivingEntity> aimedAt = new WeakReference<>(null), marked = new WeakReference<>(null), grudge = new WeakReference<>(null);
        int aimedFor, sentMark = -1, grudges;
        long lastShot = Long.MIN_VALUE, lastHit, headshot = Long.MIN_VALUE, snapUntil;
        boolean thaw;
        Frozen frozen;
    }

    private static final Map<Player, State> STATES = new WeakHashMap<>();

    private FrostWitch() {}

    private static State state(Player player) {
        return STATES.computeIfAbsent(player, p -> new State());
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player) tick(player);
    }

    public static void tick(ServerPlayer player) {
        State state = state(player);
        Set<Part> parts = ArmorSets.parts(player, ArmorSet.FROST_WITCH);
        if (parts.isEmpty() && state.parts.isEmpty()) return;
        state.parts = parts;
        ArmorSets.setBonus(player, ElementAttributes.thresholdOf(Element.COLD), "frost_witch_2", THRESHOLD, Operation.ADD_MULTIPLIED_TOTAL, parts.size() >= 2);
        if (parts.contains(Part.LEGGINGS)) {
            if (player.getTicksFrozen() > 0) player.setTicksFrozen(0);
            if (state.thaw) player.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
        }
        state.thaw = false;
        if (parts.contains(Part.BOOTS)) freezeWater(player);
        if (!parts.contains(Part.CHESTPLATE)) state.snapUntil = 0;
        watch(player, state, parts.contains(Part.HELMET) && ScorchedGunsCompat.isAiming(player));
        if (!parts.contains(Part.HELMET)) state.marked.clear();
        LivingEntity marked = marked(player);
        int id = marked == null ? -1 : marked.getId();
        if (id != state.sentMark) ModNetwork.sendMark(player, id);
        state.sentMark = id;
    }

    /** The client forgets the mark when it changes dimension, since ids are not the same there. */
    @SubscribeEvent
    public static void onChangeDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        state(event.getEntity()).sentMark = -1;
        if (event.getEntity() instanceof ServerPlayer player) ModNetwork.sendMark(player, -1);
    }

    // Rime Skull

    /** Marks whoever the player has aimed at for a second. */
    public static void watch(Player player, boolean aiming) {
        watch(player, state(player), aiming);
    }

    private static void watch(Player player, State state, boolean aiming) {
        LivingEntity seen = aiming ? inSights(player) : null;
        if (seen == null || seen != state.aimedAt.get()) {
            state.aimedAt = new WeakReference<>(seen);
            state.aimedFor = 0;
        }
        if (seen == null || ++state.aimedFor != MARK_TICKS || seen == state.marked.get()) return;
        state.marked = new WeakReference<>(seen);
        player.playNotifySound(SoundEvents.SPYGLASS_USE, SoundSource.PLAYERS, 1f, 1.2f);
    }

    @Nullable
    private static LivingEntity inSights(Player player) {
        Vec3 from = player.getEyePosition(), way = player.getViewVector(1).scale(MARK_RANGE);
        Vec3 to = player.pick(MARK_RANGE, 1, false).getLocation();
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(player, from, to, player.getBoundingBox().expandTowards(way).inflate(1),
                e -> e instanceof LivingEntity living && !(e instanceof Player) && living.isAlive() && SetHits.isEnemy(player, living) && !e.isInvisibleTo(player), from.distanceToSqr(to));
        return hit == null ? null : (LivingEntity) hit.getEntity();
    }

    @Nullable
    public static LivingEntity marked(Player player) {
        State state = STATES.get(player);
        LivingEntity marked = state == null ? null : state.marked.get();
        return marked != null && marked.isAlive() && !marked.isRemoved() && marked.level() == player.level() ? marked : null;
    }

    // Frostbound Wraps

    /** Whether cold leaves this one alone. */
    public static boolean isWarm(LivingEntity who) {
        return who instanceof Player player && ArmorSets.parts(player, ArmorSet.FROST_WITCH).contains(Part.LEGGINGS);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !isWarm(player)) return;
        if (event.getSource().is(DamageTypeTags.IS_FREEZING)) event.setCanceled(true);
        else if (event.getSource().is(DamageTypeTags.IS_PROJECTILE) || ScorchedGunsCompat.isProjectile(event.getSource())) event.setAmount(event.getAmount() * SHOTS_TAKEN);
    }

    /** The arrows of strays slow with an ordinary effect. It can't be refused here, so the next tick takes it away. */
    @SubscribeEvent
    public static void onEffect(MobEffectEvent.Added event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getEffectInstance().is(MobEffects.MOVEMENT_SLOWDOWN)
                && event.getEffectSource() != null && event.getEffectSource().getType() == EntityType.STRAY && isWarm(player)) state(player).thaw = true;
    }

    // Snowstep Boots

    /** What the ground's friction is for this one: ice is like any other ground to the boots. Works on both sides, since players move themselves. */
    public static float friction(LivingEntity who, float friction) {
        return friction > GRIP && who instanceof Player player && player.getItemBySlot(EquipmentSlot.FEET).is(ArmorContent.SNOWSTEP_BOOTS.get()) ? GRIP : friction;
    }

    /** Like Frost Walker, but it also keeps the ice below the player, and it stops while they sneak. */
    private static void freezeWater(ServerPlayer player) {
        if (!player.onGround() || player.isShiftKeyDown() || player.isPassenger() || player.isSpectator()) return;
        ServerLevel level = player.serverLevel();
        BlockPos middle = BlockPos.containing(player.getX(), player.getY() - 0.2, player.getZ());
        for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-ICE_REACH, 0, -ICE_REACH), middle.offset(ICE_REACH, 0, ICE_REACH))) {
            if (pos.distToCenterSqr(player.getX(), pos.getY() + 0.5, player.getZ()) > (ICE_REACH + 0.5) * (ICE_REACH + 0.5)) continue;
            var ice = Blocks.FROSTED_ICE.defaultBlockState();
            if (!level.getBlockState(pos).is(Blocks.WATER) || level.getFluidState(pos).getType() != Fluids.WATER || !level.getBlockState(pos.above()).isAir()
                    || !level.isUnobstructed(ice, pos, net.minecraft.world.phys.shapes.CollisionContext.empty()) || !level.mayInteract(player, pos)) continue;
            BlockPos at = pos.immutable();
            if (EventHooks.onBlockPlace(player, BlockSnapshot.create(level.dimension(), level, at), Direction.UP)) continue;
            level.setBlockAndUpdate(at, ice);
            level.scheduleTick(at, Blocks.FROSTED_ICE, Mth.nextInt(player.getRandom(), 60, 120));
        }
    }

    // Antler Band, Old Grudge and the hit on a frozen enemy

    static double damageBonus(Player attacker, LivingEntity target, DamageSource source, long shot) {
        State state = STATES.get(attacker);
        double bonus = 0;
        if (state != null) {
            if (state.grudge.get() == target) bonus += GRUDGE_DAMAGE * grudge(attacker);
            if (isBrittle(state, target, shot)) bonus += FROZEN_DAMAGE;
        }
        if (Headshots.isHeadshot(source.getDirectEntity()) && isSlowed(target) && ArmorSets.parts(attacker, ArmorSet.FROST_WITCH).contains(Part.RING)) bonus += RING_DAMAGE;
        return bonus;
    }

    private static boolean isSlowed(LivingEntity target) {
        return target.hasEffect(MobEffects.MOVEMENT_SLOWDOWN) || target.hasEffect(StatusEffects.FROZEN_SOLID);
    }

    private static boolean isBrittle(State state, LivingEntity target, long shot) {
        Frozen frozen = state.frozen;
        return frozen != null && frozen.target() == target && target.level().getGameTime() <= frozen.until() && shot != frozen.byShot()
                && (frozen.brokenBy() == Long.MIN_VALUE || frozen.brokenBy() == shot);
    }

    static void onShotHit(Player attacker, LivingEntity target, DamageSource source, long shot) {
        Set<Part> parts = ArmorSets.parts(attacker, ArmorSet.FROST_WITCH);
        State state = state(attacker);
        long now = attacker.level().getGameTime();
        if (isBrittle(state, target, shot) && state.frozen.brokenBy() == Long.MIN_VALUE) {
            state.frozen = new Frozen(target, state.frozen.until(), state.frozen.byShot(), shot);
            shatter(target);
        }
        if (parts.size() >= 4) {
            // What the same shot also hits, such as with stray pellets, neither adds to the grudge nor ends it.
            if (shot != state.lastShot) {
                int before = state.grudge.get() == target ? grudge(attacker) : 0;
                state.grudge = new WeakReference<>(target);
                state.grudges = Math.min(MAX_GRUDGE, before + 1);
                state.lastHit = now;
            }
            state.lastShot = shot;
        }
        if (state.snapUntil >= now) {
            state.snapUntil = 0;
            snap(attacker, target, state, shot, parts.size() >= 6);
        }
        if (parts.contains(Part.TRINKET) && shot != state.headshot && Headshots.isHeadshot(source.getDirectEntity()) && marked(attacker) == target) {
            state.headshot = shot;
            Mana.add(attacker, HEADSHOT_MANA);
        }
    }

    /** How many shots in a row have hit the same enemy. */
    public static int grudge(Player player) {
        State state = STATES.get(player);
        if (state == null || state.grudges == 0) return 0;
        LivingEntity target = state.grudge.get();
        if (target == null || !target.isAlive() || player.level().getGameTime() - state.lastHit > GRUDGE_LASTS || !ArmorSets.hasBonus(player, ArmorSet.FROST_WITCH, 4)) state.grudges = 0;
        return state.grudges;
    }

    // Cold Snap and Dead of Winter

    static void loadSnap(ServerPlayer player) {
        state(player).snapUntil = player.level().getGameTime() + SNAP_LASTS;
        player.serverLevel().sendParticles(ParticleTypes.SNOWFLAKE, player.getX(), player.getY(0.6), player.getZ(), 30, 0.4, 0.5, 0.4, 0.05);
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.PLAYER_HURT_FREEZE, SoundSource.PLAYERS, 0.8f, 1.4f);
    }

    /** Whether the next shot that hits is a Cold Snap. */
    public static boolean isSnapLoaded(Player player) {
        State state = STATES.get(player);
        return state != null && state.snapUntil >= player.level().getGameTime();
    }

    private static void snap(Player attacker, LivingEntity target, State state, long shot, boolean solid) {
        if (target instanceof Player && !SkillsConfig.STATUS_ON_PLAYERS.get()) return;
        boolean boss = target.getType().is(StatusEffects.RESISTS_STAGGER);
        StatusBuildup.fillBar(target, attacker, Element.COLD, boss ? SNAP_BOSS_SHARE : 1);
        if (solid && target.addEffect(new MobEffectInstance(StatusEffects.FROZEN_SOLID, FREEZE_TICKS), attacker)) {
            StatusEffects.interrupt(target);
            state.frozen = new Frozen(target, target.level().getGameTime() + FREEZE_TICKS, shot, Long.MIN_VALUE);
        }
        target.level().playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1f, 0.6f);
        ice(target, 30);
    }

    private static void shatter(LivingEntity target) {
        target.level().playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1f, 1.2f);
        ice(target, 60);
    }

    private static void ice(LivingEntity at, int count) {
        if (at.level() instanceof ServerLevel level) level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.PACKED_ICE.defaultBlockState()),
                at.getX(), at.getY(0.5), at.getZ(), count, at.getBbWidth() * 0.4, at.getBbHeight() * 0.3, at.getBbWidth() * 0.4, 0.1);
    }

    // Bone Charm

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onDeath(LivingDeathEvent event) {
        LivingEntity dead = event.getEntity();
        if (!(dead.level() instanceof ServerLevel level)) return;
        for (Map.Entry<Player, State> entry : Map.copyOf(STATES).entrySet()) {
            Player player = entry.getKey();
            if (entry.getValue().marked.get() != dead || player.level() != level || !player.isAlive()) continue;
            entry.getValue().marked.clear();
            boolean killed = event.getSource().getEntity() == player || event.getSource().getEntity() == null && dead.getLastHurtByMob() == player;
            if (killed && ArmorSets.parts(player, ArmorSet.FROST_WITCH).contains(Part.TRINKET)) Mana.add(player, KILL_MANA);
        }
    }
}
