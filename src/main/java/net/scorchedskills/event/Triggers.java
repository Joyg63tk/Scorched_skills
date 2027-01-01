package net.scorchedskills.event;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.scorchedskills.ScorchedSkills;
import net.scorchedskills.compat.ScorchedGunsCompat;
import net.scorchedskills.core.SoulCoreBlockEntity;
import net.scorchedskills.element.HolyDamage;
import net.scorchedskills.gadget.BoilerPlate;
import net.scorchedskills.gadget.ClockworkSentry;
import net.scorchedskills.gadget.SatchelCharge;
import net.scorchedskills.gadget.TinDouble;
import net.scorchedskills.gun.GunSpells;
import net.scorchedskills.gun.HammerFan;
import net.scorchedskills.keyword.Keywords;
import net.scorchedskills.player.PlayerSkills;
import net.scorchedskills.skill.EffectType;
import net.scorchedskills.skill.SkillEffect;
import net.scorchedskills.skill.SkillTrees;
import net.scorchedskills.skill.Trigger;
import net.scorchedskills.status.Statuses;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Runs action effects when their trigger happens: a gun hit, a gun kill, a finished reload or a
 * weapon swap. Hits and kills are reported by CombatEvents; reloads and swaps are watched here.
 */
@EventBusSubscriber(modid = ScorchedSkills.MODID)
public final class Triggers {
    private record ReloadState(Item item, int startAmmo, int lastAmmo) {}

    private static final Map<UUID, ReloadState> RELOADS = new ConcurrentHashMap<>();
    private static final Map<UUID, ItemStack> LAST_GUN = new ConcurrentHashMap<>();
    /** Players who put tracked effects on enemies, for players the level does not list (such as fake players). */
    private static final Map<UUID, java.lang.ref.WeakReference<Player>> APPLIERS = new ConcurrentHashMap<>();
    /** Set while talents deal extra damage (explosions, ricochets, fragments), so that damage does not set off more talents. */
    private static final ThreadLocal<Boolean> SECONDARY = ThreadLocal.withInitial(() -> false);
    /** Entity persistent-data tag: which player put each mob effect on this entity. */
    public static final String APPLIED_TAG = "scorched_skills:applied_by";

    private static final List<java.util.function.Consumer<Player>> ON_RELOAD = new java.util.ArrayList<>();

    private Triggers() {}

    /** Told about every finished reload, on the server. */
    public static void onReload(java.util.function.Consumer<Player> listener) {
        ON_RELOAD.add(listener);
    }

    public static boolean isSecondary() {
        return SECONDARY.get();
    }

    public static void fire(Trigger trigger, Player player, Set<String> keywords, @Nullable LivingEntity target,
                            ItemStack weapon, List<PlayerSkills.ActiveEffect> effects, RandomSource random) {
        fire(trigger, player, keywords, target, weapon, effects, random, 0f);
    }

    /**
     * Fires every effect with this trigger whose keywords match, each with its own "chance" per rank.
     *
     * @param target the entity that was hit or killed; null for reloads and swaps
     * @param weapon the gun involved; load_ammo only loads it if it is still in the player's main hand
     * @param damage the damage of the hit, for explode, ricochet and fragment
     */
    public static void fire(Trigger trigger, Player player, Set<String> keywords, @Nullable LivingEntity target,
                            ItemStack weapon, List<PlayerSkills.ActiveEffect> effects, RandomSource random, float damage) {
        for (PlayerSkills.ActiveEffect a : effects) {
            SkillEffect e = a.effect();
            if (e.trigger() != trigger) continue;
            boolean hotbar = e.target().equals("hotbar");
            // A hotbar load tests the other gun's keywords instead of the trigger's.
            if (!hotbar && !e.condition().test(keywords)) continue;
            if (random.nextDouble() >= e.chance() * a.rank()) continue;
            switch (e.type()) {
                case APPLY_EFFECT -> {
                    for (LivingEntity who : recipients(e, player, target)) {
                        BuiltInRegistries.MOB_EFFECT.getHolder(e.id()).ifPresent(h -> {
                            if (who.addEffect(new MobEffectInstance(h, e.duration(), e.amplifier()), player) && who != player) {
                                markAppliedBy(who, e.id().toString(), player);
                            }
                        });
                    }
                }
                case IGNITE -> recipients(e, player, target).forEach(who -> who.igniteForSeconds((float) e.seconds()));
                case LOAD_AMMO -> {
                    if (hotbar) {
                        loadIntoHotbar(player, e, effects);
                    } else {
                        ItemStack held = player.getMainHandItem();
                        if (!weapon.isEmpty() && held.getItem() == weapon.getItem()) ScorchedGunsCompat.loadRounds(held, (int) e.value());
                    }
                }
                case GRANT_STATUS -> Statuses.grant(player, e, target);
                case EXPLODE -> { if (target != null) explode(player, target, e, damage); }
                case RICOCHET -> { if (target != null) ricochet(player, target, e, damage); }
                case BLAST -> blast(player, e, a.rank());
                case EXTEND_STATUS -> extend(player, e);
                case MARK -> Marks.mark(player, e, a.rank());
                case LAUNCH -> Movement.launch(player, e, a.rank());
                case CHARGE -> Movement.charge(player, e, a.rank());
                case BLINK -> Movement.blink(player, e);
                case FAN -> HammerFan.start(player, e);
                case STRIKE -> Strikes.call(player, e, a.rank());
                case SENTRY -> ClockworkSentry.setUp(player, e, a.rank());
                case WALL -> BoilerPlate.setUp(player, e, a.rank());
                case SATCHEL -> SatchelCharge.setUp(player, e, a.rank());
                case SALVO -> JetSalvo.launch(player, e, a.rank());
                case TETHER -> SoulTether.pull(player, e);
                case CORE_SURGE -> {
                    SoulCoreBlockEntity core = SoulCoreBlockEntity.linkedTo(player);
                    if (core != null) core.surge((float) e.value() * a.rank(), e.duration());
                }
                case DECOY -> TinDouble.setUp(player, e, a.rank());
                case CAST_SPELL -> GunSpells.castFromTalent(player, weapon, target, e);
                case FRAGMENT -> { if (target != null) fragment(player, target, e, damage); }
                default -> {}
            }
        }
    }

    private static List<LivingEntity> recipients(SkillEffect e, Player player, @Nullable LivingEntity target) {
        return switch (e.target()) {
            case "self" -> List.of(player);
            case "nearby" -> enemiesNear(player, player.position(), e.radius(), null);
            default -> target != null && target.isAlive() ? List.of(target) : List.of();
        };
    }

    private static void extend(Player player, SkillEffect e) {
        int gained = Statuses.extend(player, e.status(), e.duration());
        if (gained <= 0) return;
        for (String id : e.effects()) {
            BuiltInRegistries.MOB_EFFECT.getHolder(ResourceLocation.parse(id)).ifPresent(h -> {
                MobEffectInstance now = player.getEffect(h);
                if (now != null && !now.isInfiniteDuration()) player.addEffect(new MobEffectInstance(h, now.getDuration() + gained, now.getAmplifier()), player);
            });
        }
    }

    /** Remembers who put a mob effect on an entity, for vulnerability talents. */
    public static void markAppliedBy(LivingEntity who, String effect, Player player) {
        APPLIERS.put(player.getUUID(), new java.lang.ref.WeakReference<>(player));
        CompoundTag tag = who.getPersistentData().getCompound(APPLIED_TAG);
        tag.putUUID(effect, player.getUUID());
        who.getPersistentData().put(APPLIED_TAG, tag);
    }

    /** The player who put this mob effect on an entity, if that is known and they are still around. */
    @Nullable
    public static Player appliedBy(LivingEntity who, net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect> effect) {
        CompoundTag tag = who.getPersistentData().getCompound(APPLIED_TAG);
        String name = effect.getRegisteredName();
        return tag.hasUUID(name) ? applier(who.level(), tag.getUUID(name)) : null;
    }

    /** The player with this id who put a tracked effect on an enemy, if they are still around. */
    @Nullable
    public static Player applier(net.minecraft.world.level.Level level, UUID id) {
        Player p = level.getPlayerByUUID(id);
        if (p != null) return p;
        java.lang.ref.WeakReference<Player> ref = APPLIERS.get(id);
        p = ref == null ? null : ref.get();
        return p != null && !p.isRemoved() ? p : null;
    }

    /** Loads the first other gun in the hotbar whose keywords match and that has room. */
    private static void loadIntoHotbar(Player player, SkillEffect e, List<PlayerSkills.ActiveEffect> effects) {
        for (int slot = 0; slot < 9; slot++) {
            if (slot == player.getInventory().selected) continue;
            ItemStack other = player.getInventory().getItem(slot);
            if (!ScorchedGunsCompat.isGun(other)) continue;
            Set<String> kw = new HashSet<>();
            ScorchedGunsCompat.addWeaponKeywords(other, kw);
            if (e.condition().test(kw) && ScorchedGunsCompat.loadRounds(other, (int) e.value()) > 0) return;
        }
    }

    /** Hostile mobs (and anything that attacked this player) near a point, nearest first. */
    public static List<LivingEntity> enemiesNear(Player player, Vec3 at, double radius, @Nullable LivingEntity except) {
        return player.level().getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(radius),
                        le -> le != player && le != except && le.isAlive() && le.position().distanceTo(at) <= radius
                                && (le instanceof Enemy || le.getLastHurtByMob() == player))
                .stream().sorted(Comparator.comparingDouble(le -> le.position().distanceToSqr(at))).toList();
    }

    /** Enemies the player can see, up to 60 degrees off the crosshair, nearest first. */
    public static List<LivingEntity> enemiesInView(Player player, double range) {
        Vec3 eyes = player.getEyePosition(), look = player.getLookAngle();
        return enemiesNear(player, player.position(), range, null).stream()
                .filter(le -> le.getBoundingBox().getCenter().subtract(eyes).normalize().dot(look) >= 0.5 && player.hasLineOfSight(le)).toList();
    }

    /** Talent damage that counts as the player's gun damage but sets off no further talents. */
    public static void secondaryHit(Player player, LivingEntity victim, float amount, boolean explosion) {
        if (amount <= 0f) return;
        DamageSource source = explosion
                ? player.damageSources().explosion(player, player)
                : new DamageSource(player.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE)
                        .getHolderOrThrow(ScorchedGunsCompat.BULLET), player);
        SECONDARY.set(true);
        try {
            HolyDamage.hurtBesides(victim, source, amount);
        } finally {
            SECONDARY.set(false);
        }
    }

    /** Runs something that hurts enemies without setting off talents that react to hits. Kills still count. */
    public static void asSecondary(Runnable damage) {
        boolean before = SECONDARY.get();
        SECONDARY.set(true);
        try {
            damage.run();
        } finally {
            SECONDARY.set(before);
        }
    }

    private static void explode(Player player, LivingEntity target, SkillEffect e, float damage) {
        Vec3 at = target.position().add(0, target.getBbHeight() / 2, 0);
        if (player.level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y, at.z, 1, 0, 0, 0, 0);
            level.playSound(null, at.x, at.y, at.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.8f, 1.2f);
        }
        float amount = (float) (damage * e.value());
        for (LivingEntity victim : enemiesNear(player, at, e.radius(), null)) secondaryHit(player, victim, amount, true);
    }

    /** A shockwave around the player that hurts enemies and throws them back. */
    private static void blast(Player player, SkillEffect e, int rank) {
        Vec3 at = player.position().add(0, player.getBbHeight() / 2, 0);
        if (player.level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y, at.z, 10, e.radius() / 3, 0.5, e.radius() / 3, 0);
            level.playSound(null, at.x, at.y, at.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1f, 0.8f);
        }
        hitAround(player, at, e.radius(), (float) (e.value() * rank), 1.5);
    }

    /** Explosion damage to every enemy around a point, which also throws them away from it. */
    public static void hitAround(Player player, Vec3 at, double radius, float damage, double knockback) {
        for (LivingEntity victim : enemiesNear(player, at, radius, null)) {
            secondaryHit(player, victim, damage, true);
            victim.knockback(knockback, at.x - victim.getX(), at.z - victim.getZ());
        }
    }

    private static void ricochet(Player player, LivingEntity target, SkillEffect e, float damage) {
        List<LivingEntity> near = enemiesNear(player, target.position(), e.radius(), target);
        if (near.isEmpty()) return;
        LivingEntity next = near.get(0);
        if (player.level() instanceof ServerLevel level) {
            Vec3 from = target.getEyePosition(), to = next.getEyePosition();
            for (int i = 0; i <= 8; i++) {
                Vec3 p = from.lerp(to, i / 8.0);
                level.sendParticles(ParticleTypes.CRIT, p.x, p.y, p.z, 1, 0, 0, 0, 0);
            }
        }
        secondaryHit(player, next, (float) (damage * e.value()), false);
    }

    /** Shards fly on from the target in a cone along the shot's direction. */
    private static void fragment(Player player, LivingEntity target, SkillEffect e, float damage) {
        Vec3 at = target.position().add(0, target.getBbHeight() / 2, 0);
        Vec3 dir = at.subtract(player.getEyePosition()).normalize();
        if (player.level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.CRIT, at.x, at.y, at.z, 12, dir.x, dir.y, dir.z, 0.4);
        }
        int hit = 0;
        for (LivingEntity victim : enemiesNear(player, at, e.radius(), target)) {
            Vec3 to = victim.position().add(0, victim.getBbHeight() / 2, 0).subtract(at);
            if (to.lengthSqr() < 1e-6 || to.normalize().dot(dir) < 0.7) continue; // about 45 degrees either side
            secondaryHit(player, victim, (float) (damage * e.value()), false);
            if (++hit >= e.count()) return;
        }
    }

    /** Called when a reload of the held gun finishes with more rounds than it started with. */
    public static void reloadFinished(Player player) {
        ON_RELOAD.forEach(listener -> listener.accept(player));
        List<PlayerSkills.ActiveEffect> effects = PlayerSkills.get(player).activeEffects(SkillTrees.SERVER);
        if (!effects.isEmpty()) {
            ItemStack held = player.getMainHandItem();
            fire(Trigger.ON_RELOAD, player, Keywords.forHeld(player, held, effects), null, held, effects, player.getRandom());
        }
        Statuses.consume(player, "reload");
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity().level().isClientSide) return;
        watchReload(event.getEntity());
        watchSwap(event.getEntity());
    }

    /**
     * One tick of reload watching for a server player. Scorched Guns reloads on the server while the
     * player's "reloading" flag is set. A reload counts when the flag goes off with the same gun in
     * hand and more rounds loaded than when it went on. Guns that load one round at a time get their
     * extra_reload_rounds each time a round goes in.
     */
    public static void watchReload(Player player) {
        boolean reloading = ScorchedGunsCompat.isReloading(player);
        ReloadState state = RELOADS.get(player.getUUID());
        ItemStack held = player.getMainHandItem();
        if (reloading && state == null) {
            if (ScorchedGunsCompat.isGun(held)) {
                int ammo = ScorchedGunsCompat.loadedAmmo(held);
                RELOADS.put(player.getUUID(), new ReloadState(held.getItem(), ammo, ammo));
            }
        } else if (reloading) {
            int ammo = ScorchedGunsCompat.loadedAmmo(held);
            if (held.getItem() == state.item() && ammo > state.lastAmmo() && ScorchedGunsCompat.loadsOneAtATime(held)) {
                ammo += extraRounds(player, held);
            }
            RELOADS.put(player.getUUID(), new ReloadState(state.item(), state.startAmmo(), ammo));
        } else if (state != null) {
            RELOADS.remove(player.getUUID());
            if (held.getItem() == state.item() && ScorchedGunsCompat.loadedAmmo(held) > state.startAmmo()) {
                reloadFinished(player);
            }
        }
    }

    private static int extraRounds(Player player, ItemStack held) {
        List<PlayerSkills.ActiveEffect> effects = PlayerSkills.get(player).activeEffects(SkillTrees.SERVER);
        int extra = 0;
        Set<String> kw = null;
        for (PlayerSkills.ActiveEffect a : effects) {
            if (a.effect().type() != EffectType.EXTRA_RELOAD_ROUNDS) continue;
            if (kw == null) kw = Keywords.forHeld(player, held, effects);
            if (a.effect().condition().test(kw)) extra += (int) a.effect().value() * a.rank();
        }
        return extra <= 0 ? 0 : ScorchedGunsCompat.loadRoundsFromInventory(player, held, extra);
    }

    /** Fires on_swap when the player goes from one gun straight to another. */
    public static void watchSwap(Player player) {
        ItemStack held = player.getMainHandItem();
        ItemStack last = LAST_GUN.get(player.getUUID());
        if (!ScorchedGunsCompat.isGun(held)) {
            if (!held.isEmpty()) LAST_GUN.remove(player.getUUID());
            return;
        }
        LAST_GUN.put(player.getUUID(), held);
        if (last == null || last == held) return;
        swapped(player, last, held);
    }

    public static void swapped(Player player, ItemStack from, ItemStack to) {
        List<PlayerSkills.ActiveEffect> effects = PlayerSkills.get(player).activeEffects(SkillTrees.SERVER);
        if (effects.isEmpty()) return;
        Set<String> kw = new HashSet<>(Keywords.forHeld(player, to, effects));
        Set<String> old = new HashSet<>();
        ScorchedGunsCompat.addWeaponKeywords(from, old);
        for (String k : old) if (!k.contains(":") && !k.equals("gun")) kw.add("from:" + k);
        fire(Trigger.ON_SWAP, player, kw, null, to, effects, player.getRandom());
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        RELOADS.remove(event.getEntity().getUUID());
        LAST_GUN.remove(event.getEntity().getUUID());
        APPLIERS.remove(event.getEntity().getUUID());
        Statuses.forget(event.getEntity());
    }
}
