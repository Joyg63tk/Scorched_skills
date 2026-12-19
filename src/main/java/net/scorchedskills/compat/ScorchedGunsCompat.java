package net.scorchedskills.compat;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.scorchedskills.keyword.KeywordMappings;
import top.ribs.scguns.common.Gun;
import top.ribs.scguns.entity.projectile.ProjectileEntity;
import top.ribs.scguns.item.GunItem;

import java.util.Set;

/** Every reference to Scorched Guns classes lives here. */
public final class ScorchedGunsCompat {
    public static final ResourceKey<DamageType> BULLET = ResourceKey.create(Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath("scguns", "bullet"));
    public static final ResourceKey<DamageType> MELEE = ResourceKey.create(Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath("scguns", "melee"));

    private ScorchedGunsCompat() {}

    public static boolean isGun(ItemStack stack) {
        return stack.getItem() instanceof GunItem;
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
        if (source.is(BULLET) || source.is(MELEE)) {
            ItemStack held = shooter.getMainHandItem();
            return isGun(held) ? held : ItemStack.EMPTY;
        }
        return ItemStack.EMPTY;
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
}
