package net.scorchedskills.compat;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.nbt.CompoundTag;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.energy.IEnergyStorage;
import top.ribs.scguns.interfaces.IEnergyGun;
import top.ribs.scguns.util.GunModifierHelper;
import net.scorchedskills.enchant.EnchantBonuses;
import net.scorchedskills.keyword.KeywordMappings;
import net.minecraft.world.entity.Entity;
import top.ribs.scguns.attributes.SCAttributes;
import top.ribs.scguns.common.FireMode;
import top.ribs.scguns.common.GripType;
import top.ribs.scguns.common.Gun;
import top.ribs.scguns.entity.projectile.ProjectileEntity;
import top.ribs.scguns.event.GunProjectileHitEvent;
import top.ribs.scguns.init.ModSyncedDataKeys;
import top.ribs.scguns.item.GunItem;
import top.ribs.scguns.item.animated.AnimatedDualWieldGunItem;
import top.ribs.scguns.util.GunModifierHelper;
import org.jetbrains.annotations.Nullable;

import java.util.Set;

/** Every reference to Scorched Guns classes lives here. */
public final class ScorchedGunsCompat {
    public static final ResourceKey<DamageType> BULLET = ResourceKey.create(Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath("scguns", "bullet"));
    /** Fire, cold and other damage that other mods' attributes add to a hit. With no direct entity, it came from a beam. */
    public static final TagKey<DamageType> BONUS_GUN_DAMAGE = TagKey.create(Registries.DAMAGE_TYPE, net.scorchedskills.ScorchedSkills.id("bonus_gun_damage"));
    public static final ResourceKey<DamageType> MELEE = ResourceKey.create(Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath("scguns", "melee"));

    private ScorchedGunsCompat() {}

    /** Told about every shot from a gun that hits a block. */
    public interface BlockHit {
        void accept(Level level, BlockPos pos, Entity projectile, @Nullable Entity shooter, float damage);
    }

    /** Lets the shot carry on as usual, so that rockets still explode and bullets still break glass. */
    public static void onBlockHit(BlockHit listener) {
        NeoForge.EVENT_BUS.addListener(GunProjectileHitEvent.class, event -> {
            if (!(event.getRayTrace() instanceof BlockHitResult hit) || hit.getType() == HitResult.Type.MISS) return;
            ProjectileEntity projectile = event.getProjectile();
            listener.accept(projectile.level(), hit.getBlockPos(), projectile, projectile.getShooter(), projectile.getDamage());
        });
    }

    public static boolean isGun(ItemStack stack) {
        return stack.getItem() instanceof GunItem;
    }

    /** The gun's weapon type, such as "rifle"; "special" if it has none, and null for anything but a gun. */
    @Nullable
    public static String weaponType(ItemStack stack) {
        if (!(stack.getItem() instanceof GunItem item)) return null;
        Gun.WeaponType type = item.getGun().getGeneral().getWeaponType();
        return type == null ? Gun.WeaponType.special.id() : type.id();
    }

    public static int magazineSize(ItemStack stack) {
        return stack.getItem() instanceof GunItem item ? GunModifierHelper.getModifiedAmmoCapacity(stack, item.getModifiedGun(stack)) : 0;
    }

    /** Magazine size without attachments, or 0 for a gun that never runs out and anything that is no gun. */
    public static int baseMagazineSize(ItemStack stack) {
        if (!(stack.getItem() instanceof GunItem item)) return 0;
        Gun gun = item.getModifiedGun(stack);
        return gun.getGeneral().getInfiniteAmmo() ? 0 : gun.getReloads().getMaxAmmo();
    }

    /**
     * Scorched Guns applies its bullet damage attribute to projectiles only. This is what a hit from a
     * beam still has to be multiplied by, and 1 for everything else.
     */
    public static double beamDamageMultiplier(DamageSource source, Player shooter) {
        if (!source.is(BULLET) || source.getDirectEntity() != null || !(shooter.getMainHandItem().getItem() instanceof GunItem item)) return 1;
        FireMode mode = item.getModifiedGun(shooter.getMainHandItem()).getGeneral().getFireMode();
        return mode == FireMode.BEAM || mode == FireMode.SEMI_BEAM ? shooter.getAttributeValue(SCAttributes.BULLET_DAMAGE_MULTIPLIER) : 1;
    }

    /** Tooltips show less spread in the color of a bonus and more spread in the color of a drawback. */
    public static void showLessSpreadAsGood() {
        SCAttributes.SPREAD_MULTIPLIER.value().setSentiment(Attribute.Sentiment.NEGATIVE);
    }

    /**
     * Whether this gun can be one of a pair. Leaves out items that are already a pair of guns, and guns with
     * bursts, beams or a charge-up, whose shots take more than one tick to fire.
     */
    public static boolean canPairInHands(ItemStack stack) {
        if (!(stack.getItem() instanceof GunItem item) || item instanceof AnimatedDualWieldGunItem) return false;
        Gun.General general = item.getModifiedGun(stack).getGeneral();
        return general.getBaseGripType() != GripType.DUAL_WIELD && general.getFireTimer() == 0
                && (general.getFireMode() == FireMode.SEMI_AUTO || general.getFireMode() == FireMode.AUTOMATIC);
    }

    public static boolean isAutomatic(ItemStack stack) {
        return stack.getItem() instanceof GunItem item && item.getModifiedGun(stack).getGeneral().getFireMode() == FireMode.AUTOMATIC;
    }

    /** Whether this gun has a round loaded and is not worn out. */
    public static boolean hasShot(Player player, ItemStack stack) {
        if (stack.isDamageableItem() && stack.getDamageValue() >= stack.getMaxDamage() - 1) return false;
        return player.isCreative() || (Gun.hasAmmo(stack) && Gun.canShoot(stack));
    }

    /** Whether this gun has room for more ammo and the player carries some that fits. */
    public static boolean canReload(Player player, ItemStack stack) {
        if (!(stack.getItem() instanceof GunItem item)) return false;
        Gun gun = item.getModifiedGun(stack);
        return Gun.getAmmoCount(stack) < GunModifierHelper.getModifiedAmmoCapacity(stack, gun)
                && !Gun.findReloadAmmo(player, stack, gun).stack().isEmpty();
    }

    /**
     * Whether this is a gun bash or bayonet stab. Scorched Guns registers scguns:melee but deals these
     * as ordinary player attacks, so a player attack with a gun in the main hand counts too. Its
     * off-hand sword attack looks the same, except that it swings the off hand first.
     */
    public static boolean isGunMelee(DamageSource source, Player attacker) {
        if (source.is(MELEE)) return true;
        return source.is(DamageTypes.PLAYER_ATTACK) && source.getDirectEntity() == attacker
                && isGun(attacker.getMainHandItem())
                && !(attacker.swinging && attacker.swingingArm == InteractionHand.OFF_HAND);
    }

    /**
     * The gun behind this damage, or empty if it was not gun damage. Bullets and explosions carry
     * their projectile; beams and gun melee come straight from the shooter's main hand.
     */
    public static ItemStack weaponFor(DamageSource source, Player shooter) {
        if (source.getDirectEntity() instanceof ProjectileEntity projectile) {
            ItemStack weapon = projectile.getWeapon();
            return weapon.isEmpty() ? shooter.getMainHandItem() : weapon;
        }
        if (source.is(BULLET) || isGunMelee(source, shooter) || source.getDirectEntity() == null && source.is(BONUS_GUN_DAMAGE)) {
            ItemStack held = shooter.getMainHandItem();
            return isGun(held) ? held : ItemStack.EMPTY;
        }
        return ItemStack.EMPTY;
    }

    /** Persistent-data tag on a fired projectile: whether its shooter was aiming down sights when it spawned. */
    public static final String AIMED_TAG = "scorched_skills:aimed";

    /** Whether the player is aiming down sights right now (synced by Scorched Guns). */
    public static boolean isAiming(Player player) {
        Boolean aiming = ModSyncedDataKeys.AIMING.getValue(player);
        return aiming != null && aiming;
    }

    /** Called when a projectile spawns: remember whether its player shooter was aiming, and their talent enchantments. */
    public static void recordShotOnSpawn(Entity entity) {
        if (entity instanceof ProjectileEntity projectile && projectile.getShooter() instanceof Player shooter) {
            projectile.getPersistentData().putBoolean(AIMED_TAG, isAiming(shooter));
            EnchantBonuses.stampBulletCopy(shooter, projectile.getWeapon());
            net.scorchedskills.status.Statuses.stamp(shooter, projectile);
        }
    }

    /**
     * Whether this hit was fired while aiming. Bullets use the stance recorded when they were fired,
     * since the shooter may have stopped aiming while the bullet was in flight; beams and melee use
     * the current stance.
     */
    public static boolean wasAimed(DamageSource source, Player shooter) {
        if (source.getDirectEntity() instanceof ProjectileEntity projectile
                && projectile.getPersistentData().contains(AIMED_TAG)) {
            return projectile.getPersistentData().getBoolean(AIMED_TAG);
        }
        return isAiming(shooter);
    }

    public static boolean isProjectile(DamageSource source) {
        return source.getDirectEntity() instanceof ProjectileEntity;
    }

    /** Adds the weapon's own keywords: weapon type, gun id, ammo and advantage, plus mapped extras. */
    public static void addWeaponKeywords(ItemStack stack, Set<String> out) {
        if (!(stack.getItem() instanceof GunItem gunItem)) return;
        out.add("gun");
        ResourceLocation gunId = BuiltInRegistries.ITEM.getKey(stack.getItem());
        out.add("gun:" + gunId.getPath());
        out.addAll(KeywordMappings.forItem(gunId));

        Gun gun = gunItem.getModifiedGun(stack);
        if (gun == null) return;
        Gun.WeaponType type = gun.getGeneral().getWeaponType();
        if (type != null) {
            out.add(type.id());
            out.addAll(KeywordMappings.forWeaponType(type.id()));
        }
        Item ammo = gun.getProjectile().getItem();
        if (ammo != null) {
            ResourceLocation ammoId = BuiltInRegistries.ITEM.getKey(ammo);
            out.add("ammo:" + ammoId.getPath());
            out.addAll(KeywordMappings.forItem(ammoId));
        }
        ResourceLocation advantage = gun.getProjectile().getAdvantage();
        if (advantage != null && !"none".equals(advantage.getPath())) {
            out.add("advantage:" + advantage.getPath());
            out.addAll(KeywordMappings.forAdvantage(advantage.getPath()));
        }
    }

    /** Scorched Guns' count of rounds loaded in a gun. */
    public static final String AMMO_TAG = "AmmoCount";

    public static int loadedAmmo(ItemStack stack) {
        return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getInt(AMMO_TAG);
    }

    /** Whether the player is reloading right now (synced by Scorched Guns). */
    public static boolean isReloading(Player player) {
        Boolean reloading = ModSyncedDataKeys.RELOADING.getValue(player);
        return reloading != null && reloading;
    }

    /**
     * Loads up to "rounds" rounds into a gun, never past its magazine capacity, and returns how many
     * went in. Energy guns fire on charge rather than rounds, so they get "rounds" shots' worth of
     * charge instead. Guns with infinite ammo get nothing.
     */
    public static int loadRounds(ItemStack stack, int rounds) {
        if (rounds <= 0 || !(stack.getItem() instanceof GunItem item)) return 0;
        Gun gun = item.getModifiedGun(stack);
        if (gun == null || gun.getGeneral().getInfiniteAmmo()) return 0;
        int energyUse = gun.getGeneral().getEnergyUse();
        if (stack.getItem() instanceof IEnergyGun && energyUse > 0) {
            IEnergyStorage energy = stack.getCapability(Capabilities.EnergyStorage.ITEM);
            if (energy == null) return 0;
            return energy.receiveEnergy(energyUse * rounds, false) / energyUse;
        }
        CompoundTag tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        int loaded = tag.getInt(AMMO_TAG);
        int added = Math.min(rounds, GunModifierHelper.getModifiedAmmoCapacity(stack, gun) - loaded);
        if (added <= 0) return 0;
        tag.putInt(AMMO_TAG, loaded + added);
        CustomData.set(DataComponents.CUSTOM_DATA, stack, tag);
        return added;
    }

    /** Whether {@link #loadRounds} could put anything in this gun. */
    public static boolean hasRoom(ItemStack stack) {
        if (!(stack.getItem() instanceof GunItem item)) return false;
        Gun gun = item.getModifiedGun(stack);
        if (gun.getGeneral().getInfiniteAmmo()) return false;
        if (stack.getItem() instanceof IEnergyGun && gun.getGeneral().getEnergyUse() > 0) {
            IEnergyStorage energy = stack.getCapability(Capabilities.EnergyStorage.ITEM);
            return energy != null && energy.getEnergyStored() < energy.getMaxEnergyStored();
        }
        return loadedAmmo(stack) < GunModifierHelper.getModifiedAmmoCapacity(stack, gun);
    }

    /** Whether the gun is held in one hand (Scorched Guns' one-handed grips). */
    public static boolean isOneHanded(ItemStack stack) {
        if (!(stack.getItem() instanceof GunItem item)) return false;
        GripType grip = item.getModifiedGun(stack).getGeneral().getBaseGripType();
        return grip == GripType.ONE_HANDED || grip == GripType.ONE_HANDED_2;
    }

    /** Whether the gun fires for as long as the trigger is held, including full auto from talents. */
    public static boolean isFullAuto(ItemStack stack) {
        return stack.getItem() instanceof GunItem item
                && top.ribs.scguns.common.FireMode.AUTOMATIC.equals(item.getModifiedGun(stack).getGeneral().getFireMode());
    }

    /** How hot the player's gun of this type is, 0 to 1, from Scorched Guns' Hot Barrel. */
    public static float heat(Player player, ItemStack stack) {
        return isGun(stack) ? top.ribs.scguns.cache.HotBarrelCache.getSmoothHotBarrelPercentage(player, stack) : 0f;
    }

    /** Whether the gun reloads a few rounds at a time (shotgun tubes, revolvers) rather than a whole magazine. */
    public static boolean loadsOneAtATime(ItemStack stack) {
        return stack.getItem() instanceof GunItem item
                && item.getModifiedGun(stack).getReloads().getReloadType() == top.ribs.scguns.common.ReloadType.MANUAL;
    }

    /** Loads up to this many more rounds, taking ammo from the player's inventory as Scorched Guns does. Creative players need none. */
    public static int loadRoundsFromInventory(Player player, ItemStack stack, int rounds) {
        if (!(stack.getItem() instanceof GunItem item)) return 0;
        Gun gun = item.getModifiedGun(stack);
        int room = GunModifierHelper.getModifiedAmmoCapacity(stack, gun) - loadedAmmo(stack);
        rounds = Math.min(rounds, room);
        if (rounds <= 0) return 0;
        if (player.getAbilities().instabuild) return loadRounds(stack, rounds);
        int loaded = 0;
        while (loaded < rounds) {
            top.ribs.scguns.common.AmmoContext ctx = Gun.findAmmo(player, gun);
            ItemStack ammo = ctx.stack();
            if (ammo.isEmpty()) break;
            int take = Math.min(ammo.getCount(), rounds - loaded);
            ammo.shrink(take);
            if (ctx.container() != null) ctx.container().setChanged();
            loaded += loadRounds(stack, take);
        }
        return loaded;
    }
}
