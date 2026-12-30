package net.scorchedskills.gun;

import com.hollingsworth.arsnouveau.api.spell.AbstractCastMethod;
import com.hollingsworth.arsnouveau.api.spell.AbstractSpellPart;
import com.hollingsworth.arsnouveau.api.spell.Spell;
import com.hollingsworth.arsnouveau.api.spell.SpellContext;
import com.hollingsworth.arsnouveau.api.spell.SpellResolver;
import com.hollingsworth.arsnouveau.common.spell.method.MethodProjectile;
import com.hollingsworth.arsnouveau.common.spell.method.MethodTouch;
import com.hollingsworth.arsnouveau.setup.registry.DataComponentRegistry;
import com.hollingsworth.arsnouveau.setup.registry.EnchantmentRegistry;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.scorchedskills.ScorchedSkills;
import net.scorchedskills.SkillsConfig;
import net.scorchedskills.compat.ScorchedGunsCompat;
import net.scorchedskills.element.HolyDamage;
import net.scorchedskills.enchant.EnchantBonuses;
import net.scorchedskills.event.Triggers;
import net.scorchedskills.skill.SkillEffect;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Ars Nouveau's Reactive enchantment on guns. Ars writes the spell onto the gun, but casts it by chance on a left
 * click. A gun casts it when it hits a creature instead, always, and then waits a few seconds by the enchantment's level.
 * ReactiveEventsMixin turns the left click off.
 */
@EventBusSubscriber(modid = ScorchedSkills.MODID)
public final class GunSpells {
    /** The game time at which each player's guns can cast again. Only touched on the server thread. */
    private static final Map<Player, Long> READY = new WeakHashMap<>();
    /** The game time at which each player's gun last cast a spell from the player. Only touched on the server thread. */
    private static final Map<Player, Long> CAST_FROM_SELF = new WeakHashMap<>();
    /** Whether a gun's spell is resolving right now. Only touched on the server thread. */
    private static boolean casting;

    private GunSpells() {}

    /** The spell on this gun, or an empty one if it has none or lacks Reactive. */
    public static Spell spell(ItemStack gun) {
        var caster = gun.get(DataComponentRegistry.REACTIVE_CASTER);
        return caster == null || level(gun) <= 0 || !ScorchedGunsCompat.isGun(gun) ? new Spell() : caster.getSpell();
    }

    private static int level(ItemStack gun) {
        return EnchantBonuses.level(gun, EnchantmentRegistry.REACTIVE_ENCHANTMENT);
    }

    /** Seconds between two casts of this gun, which needs to have Reactive. */
    public static double seconds(ItemStack gun) {
        return SkillsConfig.REACTIVE_GUN_SECONDS.get() / Math.max(1, level(gun));
    }

    /** Spells written without a form, as for Ars Nouveau's sword, act on whatever is hit. So do Projectile and Touch: the bullet delivers them. */
    public static Spell castable(Spell spell) {
        if (spell.isEmpty() || spell.getCastMethod() != null) return spell;
        List<AbstractSpellPart> parts = new ArrayList<>();
        parts.add(MethodTouch.INSTANCE);
        parts.addAll(spell.unsafeList());
        return spell.setRecipe(parts);
    }

    /** Whether a spell this gun cast is hurting something right now, so that its kills count as the gun's. */
    public static boolean isCasting() {
        return casting;
    }

    @SubscribeEvent
    public static void onHit(LivingDamageEvent.Post event) {
        LivingEntity target = event.getEntity();
        if (casting || event.getNewDamage() <= 0 || Triggers.isSecondary()
                || !(event.getSource().getEntity() instanceof ServerPlayer player) || player == target) return;
        ItemStack gun = ScorchedGunsCompat.weaponFor(event.getSource(), player);
        Spell spell = castable(spell(gun));
        long now = player.level().getGameTime();
        if (spell.isEmpty() || now < READY.getOrDefault(player, 0L)) return;
        if (cast(player, gun, spell, target)) READY.put(player, now + Math.round(seconds(gun) * 20));
    }

    /**
     * Casts the gun's spell for a cast_spell talent. It costs the usual mana, but neither needs nor starts the wait between hits.
     *
     * @param killed what the gun just killed; null after a reload or a swap
     */
    public static void castFromTalent(Player shooter, ItemStack gun, @Nullable LivingEntity killed, SkillEffect e) {
        if (casting || !(shooter instanceof ServerPlayer player)) return;
        Spell spell = castable(spell(gun));
        if (spell.isEmpty()) return;
        if (!landsOnTarget(spell)) {
            // The shot that killed may have cast it already.
            if (CAST_FROM_SELF.getOrDefault(player, -1L) != player.level().getGameTime()) cast(player, gun, spell, player);
            return;
        }
        Vec3 from = killed == null ? player.getEyePosition() : killed.getBoundingBox().getCenter();
        List<LivingEntity> near = killed == null ? Triggers.enemiesInView(player, e.range())
                : Triggers.enemiesNear(player, killed.position(), e.radius(), killed).stream().filter(killed::hasLineOfSight).toList();
        if (near.isEmpty() || !cast(player, gun, spell, near.get(0))) return;
        Vec3 to = near.get(0).getBoundingBox().getCenter();
        for (int i = 1; i <= 8; i++) {
            Vec3 at = from.lerp(to, i / 8.0);
            player.serverLevel().sendParticles(ParticleTypes.WITCH, at.x, at.y, at.z, 2, 0.05, 0.05, 0.05, 0);
        }
    }

    /** Whether the bullet or the talent brings this spell to a creature. Other forms are cast from the shooter. */
    private static boolean landsOnTarget(Spell spell) {
        AbstractCastMethod form = spell.getCastMethod();
        return form == MethodProjectile.INSTANCE || form == MethodTouch.INSTANCE;
    }

    /** Casts the spell and takes its mana. Returns false, at no cost, if the player can't cast it or there is nothing left to hit. */
    private static boolean cast(ServerPlayer player, ItemStack gun, Spell spell, LivingEntity target) {
        SpellResolver resolver = new SpellResolver(SpellContext.fromEntity(spell, player, gun)).withSilent(true);
        casting = true;
        try {
            if (!landsOnTarget(spell)) {
                boolean cast = resolver.onCast(gun, player.level());
                if (cast) CAST_FROM_SELF.put(player, player.level().getGameTime());
                return cast;
            }
            if (target.isDeadOrDying() || !resolver.canCast(player) || resolver.postEvent().isCanceled()) return false;
            resolver.expendMana();
            // The bullet that brought the spell has just hurt the target, and must not shield it from the spell.
            HolyDamage.besides(target, () -> resolver.onResolveEffect(player.level(), new EntityHitResult(target)));
            return true;
        } finally {
            casting = false;
        }
    }
}
