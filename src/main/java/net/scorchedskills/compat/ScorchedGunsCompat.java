package net.scorchedskills.compat;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.energy.IEnergyStorage;
import top.ribs.scguns.network.message.C2SMessageShoot;
import top.ribs.scguns.interfaces.IEnergyGun;
import top.ribs.scguns.util.GunModifierHelper;
import net.scorchedskills.enchant.EnchantBonuses;
import net.scorchedskills.gun.ArcanaRounds;
import net.scorchedskills.keyword.KeywordMappings;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import top.ribs.scguns.attributes.SCAttributes;
import top.ribs.scguns.common.AmmoContext;
import top.ribs.scguns.common.exosuit.ExoSuitData;
import top.ribs.scguns.common.exosuit.ExoSuitUpgrade;
import top.ribs.scguns.common.exosuit.ExoSuitUpgradeManager;
import top.ribs.scguns.common.FireMode;
import top.ribs.scguns.common.GripType;
import top.ribs.scguns.common.Gun;
import top.ribs.scguns.common.ReloadType;
import top.ribs.scguns.common.network.ServerPlayHandler;
import top.ribs.scguns.entity.projectile.ProjectileEntity;
import top.ribs.scguns.Config;
import top.ribs.scguns.compat.SableBlockInteraction;
import top.ribs.scguns.entity.monster.ScampRocketEntity;
import top.ribs.scguns.event.GunFireEvent;
import top.ribs.scguns.event.GunProjectileHitEvent;
import top.ribs.scguns.util.GunEnchantmentHelper;
import net.scorchedskills.core.CoreShield;
import net.scorchedskills.defense.Barriers;
import top.ribs.scguns.init.ModEffects;
import top.ribs.scguns.init.ModSyncedDataKeys;
import top.ribs.scguns.item.GunItem;
import top.ribs.scguns.item.ammo_boxes.CreativeAmmoBoxItem;
import top.ribs.scguns.item.animated.AnimatedDualWieldGunItem;
import top.ribs.scguns.item.animated.AnimatedGunItem;
import top.ribs.scguns.item.animated.ExoSuitItem;
import top.ribs.scguns.item.exosuit.ExoSuitCoreItem;
import top.ribs.scguns.init.ModSounds;
import top.ribs.scguns.util.GunModifierHelper;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.BiPredicate;
import java.util.function.Consumer;
import java.util.function.Predicate;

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

    /** Told about every shot from a gun that hits an entity. Returning true makes the shot fly on as if it had not. */
    public static void onEntityHit(BiPredicate<Entity, Entity> listener) {
        NeoForge.EVENT_BUS.addListener(GunProjectileHitEvent.class, event -> {
            if (event.getRayTrace() instanceof EntityHitResult hit && listener.test(event.getProjectile(), hit.getEntity())) event.setCanceled(true);
        });
    }

    /** Whether this is a bullet, rocket or grenade of Scorched Guns. */
    public static boolean isShot(Entity entity) {
        return entity instanceof ProjectileEntity || entity instanceof ScampRocketEntity;
    }

    public static float shotDamage(Entity shot) {
        return shot instanceof ProjectileEntity bullet ? bullet.getDamage() : shot instanceof ScampRocketEntity rocket ? (float) rocket.getDamage() : -1f;
    }

    /** Told about every shot a player fires on the server, beams too. */
    public static void onFire(Consumer<Player> listener) {
        NeoForge.EVENT_BUS.addListener(GunFireEvent.Post.class, event -> {
            if (!event.isClient()) listener.accept(event.getEntity());
        });
    }

    /** Keeps players from firing the gun they hold, on the server and on clients. */
    public static void holdFire(Predicate<Player> when) {
        NeoForge.EVENT_BUS.addListener(GunFireEvent.Pre.class, event -> {
            if (when.test(event.getEntity())) event.setCanceled(true);
        });
    }

    /** A beam's damage each time it hits, worked out as Scorched Guns does for creatures. */
    private static float beamDamage(ServerPlayer player, Gun gun, double multiplier) {
        ItemStack weapon = player.getMainHandItem();
        float damage = GunModifierHelper.getModifiedDamage(weapon, gun, gun.getProjectile().getDamage());
        damage = GunEnchantmentHelper.getAcceleratorDamage(weapon, damage);
        damage = GunEnchantmentHelper.getHeavyShotDamage(weapon, damage);
        damage = GunEnchantmentHelper.getHotBarrelDamage(player, weapon, damage);
        return (float) (damage * multiplier * Config.COMMON.gameplay.globalDamageMultiplier.get() * player.getAttributeValue(SCAttributes.BULLET_DAMAGE_MULTIPLIER));
    }

    /** Scorched Guns only hurts creatures with beams. This lets them hurt barriers and Soul Cores. */
    public static void beamHit(ServerPlayer player, HitResult result, Gun gun, double multiplier) {
        if (result instanceof Barriers.BeamStop stop) stop.crossing().absorb(beamDamage(player, gun, 1));
        else if (result instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK) {
            CoreShield.hullHit(player.level(), SableBlockInteraction.blockPosFor(hit), null, player, beamDamage(player, gun, multiplier));
        }
    }

    /** The gun a projectile was fired from, or empty if it is not one of Scorched Guns'. */
    public static ItemStack weaponOf(Entity projectile) {
        return projectile instanceof ProjectileEntity bullet ? bullet.getWeapon() : ItemStack.EMPTY;
    }

    /** Sulfur gas and Vicious Acid deal plain magic damage. This tells them apart by what the target is suffering from or standing in. */
    public static boolean isToxicMagic(LivingEntity target) {
        if (target.hasEffect(ModEffects.SULFUR_POISONING)) return true;
        BlockPos feet = target.blockPosition();
        return isAcid(target.level().getBlockState(feet)) || isAcid(target.level().getBlockState(feet.below()));
    }

    /** Whether this effect is what Scorched Guns' gas does to those who breathe it. */
    public static boolean isToxicGas(net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect> effect) {
        return effect.is(ModEffects.SULFUR_POISONING.getKey());
    }

    private static boolean isAcid(BlockState state) {
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        return id.getNamespace().equals("scguns") && id.getPath().startsWith("vicious_acid");
    }

    /**
     * A gun with the model, texture and animations "scorched_skills/[name]" and its stats in guns/[name].json. Must be of
     * Scorched Guns' own class: it refuses to reload guns whose class is from another package.
     */
    public static Item newGun(Item.Properties properties, String name) {
        return new AnimatedGunItem(properties, net.scorchedskills.ScorchedSkills.MODID + "/" + name, ModSounds.MAG_OUT.get(), ModSounds.MAG_IN.get(),
                ModSounds.RELOAD_END.get(), ModSounds.BOLT_PULL.get(), ModSounds.BOLT_RELEASE.get());
    }

    /** The energy inside a power core for the ExoSuit. */
    public static IEnergyStorage exoSuitEnergy(ItemStack core, int capacity) {
        return new ExoSuitCoreItem.SimpleExoSuitEnergyStorage(core, capacity);
    }

    /** The power core in the ExoSuit chestplate that the player wears, or empty. */
    public static ItemStack exoSuitCore(Player player) {
        int slot = exoSuitCoreSlot(player.getItemBySlot(EquipmentSlot.CHEST));
        return slot < 0 ? ItemStack.EMPTY : ExoSuitData.getUpgradeInSlot(player.getItemBySlot(EquipmentSlot.CHEST), slot);
    }

    /** Hands out the power core in the ExoSuit that the player wears, and puts it back if the function says that it changed. */
    public static void changeExoSuitCore(Player player, Predicate<ItemStack> change) {
        ItemStack chestplate = player.getItemBySlot(EquipmentSlot.CHEST);
        int slot = exoSuitCoreSlot(chestplate);
        if (slot < 0) return;
        ItemStack core = ExoSuitData.getUpgradeInSlot(chestplate, slot);
        if (change.test(core)) ExoSuitData.setUpgradeInSlot(chestplate, slot, core);
    }

    /** Takes the modules out of something that carries the data of an ExoSuit piece, and removes that data. */
    public static List<ItemStack> takeExoSuitModules(ItemStack stack) {
        List<ItemStack> out = new ArrayList<>();
        if (!stack.has(DataComponents.CUSTOM_DATA) || !ExoSuitData.hasUpgrades(stack)) return out;
        int slots = ExoSuitData.getUpgradeData(stack).getList("Upgrades", Tag.TAG_COMPOUND).stream()
                .mapToInt(tag -> ((CompoundTag) tag).getInt("Slot") + 1).max().orElse(0);
        for (int slot = 0; slot < slots; slot++) {
            ItemStack module = ExoSuitData.getUpgradeInSlot(stack, slot);
            if (!module.isEmpty()) out.add(module.copy());
        }
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.remove("ExoSuitUpgrades"));
        return out;
    }

    private static int exoSuitCoreSlot(ItemStack chestplate) {
        if (!(chestplate.getItem() instanceof ExoSuitItem suit)) return -1;
        for (int slot = 0; slot < suit.getMaxUpgradeSlots(); slot++) {
            ExoSuitUpgrade upgrade = ExoSuitUpgradeManager.getUpgradeForItem(ExoSuitData.getUpgradeInSlot(chestplate, slot));
            if (upgrade != null && upgrade.getType().equals("power_core")) return slot;
        }
        return -1;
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

    /** Whether this gun fires one beam that hurts several times a second for as long as the trigger is held. */
    public static boolean isContinuousBeam(ItemStack stack) {
        return stack.getItem() instanceof GunItem item && item.getGun().getGeneral().getFireMode() == top.ribs.scguns.common.FireMode.BEAM;
    }

    public static int magazineSize(ItemStack stack) {
        return stack.getItem() instanceof GunItem item ? GunModifierHelper.getModifiedAmmoCapacity(stack, item.getModifiedGun(stack)) : 0;
    }

    /** Whether this gun fires from a battery instead of rounds. */
    public static boolean runsOnCharge(ItemStack stack) {
        return stack.getItem() instanceof IEnergyGun && stack.getItem() instanceof GunItem item && item.getModifiedGun(stack).getGeneral().getEnergyUse() > 0;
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
            net.scorchedskills.gun.Shots.stamp(projectile);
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

    /** Who fired this bullet, arrow or other projectile. Null for anything else. */
    @Nullable
    public static Entity shooterOf(@Nullable Entity entity) {
        if (entity instanceof ProjectileEntity bullet) return bullet.getShooter();
        return entity instanceof net.minecraft.world.entity.projectile.Projectile projectile ? projectile.getOwner() : null;
    }

    /** Whether the loaded ammo flies as arrows that can be picked up again. */
    public static boolean shootsArrows(ItemStack stack) {
        return stack.getItem() instanceof GunItem item && Gun.getLoadedProjectile(stack, item.getModifiedGun(stack)).firesArrows();
    }

    public static boolean shootsBeam(ItemStack stack) {
        if (!(stack.getItem() instanceof GunItem item)) return false;
        FireMode mode = item.getModifiedGun(stack).getGeneral().getFireMode();
        return mode == FireMode.BEAM || mode == FireMode.SEMI_BEAM;
    }

    /** Fires the gun in the main hand once in this direction, as if the player had pulled the trigger. */
    public static void shoot(ServerPlayer player, float yaw, float pitch) {
        ServerPlayHandler.handleShoot(new C2SMessageShoot(yaw, pitch), player);
    }

    /** Scorched Guns' count of rounds loaded in a gun. */
    public static final String AMMO_TAG = "AmmoCount";

    public static int loadedAmmo(ItemStack stack) {
        return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getInt(AMMO_TAG);
    }

    /** Persistent data of a gun: how many of its loaded rounds came from Arcana (see ArcanaRounds). */
    private static final String ARCANA_ROUNDS_TAG = "scorched_skills:arcana_rounds";

    public static int arcanaRounds(ItemStack stack) {
        return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getInt(ARCANA_ROUNDS_TAG);
    }

    public static void setArcanaRounds(ItemStack stack, int rounds) {
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> {
            if (rounds > 0) tag.putInt(ARCANA_ROUNDS_TAG, rounds);
            else tag.remove(ARCANA_ROUNDS_TAG);
        });
    }

    /** Takes rounds out of a gun without giving them to anyone. */
    public static void removeRounds(ItemStack stack, int rounds) {
        int left = Math.max(0, loadedAmmo(stack) - rounds);
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putInt(AMMO_TAG, left));
        if (left == 0) Gun.clearLoadedProjectileItem(stack);
    }

    /** The ammo this gun takes next: more of what is in it, or if it is empty the type it is set to. */
    @Nullable
    public static Item reloadAmmo(ItemStack stack) {
        return stack.getItem() instanceof GunItem item ? Gun.getDisplayProjectileItem(stack, item.getModifiedGun(stack)) : null;
    }

    /** Damage of a whole shot with this ammo, all pellets together. */
    public static float roundDamage(ItemStack stack, Item ammo) {
        return stack.getItem() instanceof GunItem item ? item.getModifiedGun(stack).getProjectileForItem(ammo).getDamage() : 0;
    }

    /** Rounds that go in at once: a few for guns loaded by hand, otherwise the whole magazine. */
    public static int roundsPerLoad(ItemStack stack) {
        return loadsOneAtATime(stack) ? ((GunItem) stack.getItem()).getModifiedGun(stack).getReloads().getReloadAmount() : Integer.MAX_VALUE;
    }

    /** Whether unloading this gun gives its rounds back. Guns filled by a single item, such as a fuel can, keep them. */
    public static boolean canUnload(ItemStack stack) {
        return stack.getItem() instanceof GunItem item && item.getModifiedGun(stack).getReloads().getReloadType() != ReloadType.SINGLE_ITEM;
    }

    /** What Scorched Guns gets when it looks for ammo that does not come from the inventory. */
    public static AmmoContext endlessAmmo(Item ammo) {
        return ammo(ammo, Integer.MAX_VALUE);
    }

    /** The same with only so many rounds. */
    public static AmmoContext ammo(Item ammo, int rounds) {
        return new AmmoContext(new ItemStack(ammo, rounds), null);
    }

    /** Creative players and owners of a creative ammo box reload for free. */
    public static boolean hasFreeAmmo(Player player) {
        return player.getAbilities().instabuild
                || player.getInventory().items.stream().anyMatch(i -> i.getItem() instanceof CreativeAmmoBoxItem)
                || player instanceof ServerPlayer server && ServerPlayHandler.hasCreativeAmmoBoxInCurios(server);
    }

    /** Whether the player carries real ammo that the next reload of this gun can use. */
    public static boolean carriesReloadAmmo(Player player, ItemStack stack) {
        if (!(stack.getItem() instanceof GunItem item)) return false;
        Gun gun = item.getModifiedGun(stack);
        AmmoContext found;
        if (gun.getReloads().getReloadType() == ReloadType.SINGLE_ITEM) found = Gun.findAmmo(player, gun.getReloads().getReloadItem());
        else if (loadedAmmo(stack) > 0 || gun.getGeneral().allowsAmmoChange()) found = Gun.findAmmo(player, reloadAmmo(stack));
        else found = Gun.findAmmo(player, gun);
        return !found.stack().isEmpty();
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
                && item.getModifiedGun(stack).getReloads().getReloadType() == ReloadType.MANUAL;
    }

    /** Loads up to this many more rounds, taking ammo from the player's inventory as Scorched Guns does. Creative players need none. */
    public static int loadRoundsFromInventory(Player player, ItemStack stack, int rounds) {
        if (!(stack.getItem() instanceof GunItem item)) return 0;
        Gun gun = item.getModifiedGun(stack);
        int room = GunModifierHelper.getModifiedAmmoCapacity(stack, gun) - loadedAmmo(stack);
        rounds = Math.min(rounds, room);
        if (rounds <= 0) return 0;
        if (player.getAbilities().instabuild) return loadRounds(stack, rounds);
        if (ArcanaRounds.isManaGun(stack)) return ArcanaRounds.loadPaid(player, stack, rounds);
        int loaded = 0;
        while (loaded < rounds) {
            AmmoContext ctx = Gun.findAmmo(player, gun);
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
