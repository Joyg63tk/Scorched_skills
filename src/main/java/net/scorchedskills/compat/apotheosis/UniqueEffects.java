package net.scorchedskills.compat.apotheosis;

import dev.shadowsoffire.apothic_attributes.util.AttributesUtil;
import dev.shadowsoffire.apothic_attributes.util.LEInvoker;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.event.entity.living.LivingHealEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.scorchedskills.event.Triggers;
import net.scorchedskills.gem.GemEffect;
import net.scorchedskills.gem.LastStand;
import net.scorchedskills.gem.Leech;

/** Carries out the unique gems that act on healing and damage. */
final class UniqueEffects {
    private UniqueEffects() {}

    /** After everything else that changes the amount. */
    static void onHeal(LivingHealEvent event) {
        if (!(event.getEntity() instanceof Player player) || player.level().isClientSide || player.getHealth() <= 0) return;
        float room = Math.max(0, LastStand.healingLimit(player) - player.getHealth());
        float wasted = event.getAmount() - room;
        if (wasted <= 0) return;
        event.setAmount(room);
        if (!Leech.isLeeching(player)) return;
        float share = GemEffect.BLOODWELL.worn(player);
        if (share > 0) shield(player, wasted, share * player.getMaxHealth());
    }

    /** The same kind of shield that Apothic Attributes' Overheal gives, which takes damage before health does. */
    private static void shield(LivingEntity entity, float amount, float most) {
        float now = entity.getAbsorptionAmount();
        float gain = Math.min(amount, most - now);
        if (gain <= 0) return;
        AttributesUtil.setOverhealAbsorption(entity, AttributesUtil.getOverhealAbsorption(entity) + gain);
        ((LEInvoker) entity).apoth_setInternalAbsorption(now + gain);
    }

    static void onHit(LivingIncomingDamageEvent event) {
        if (!(event.getSource().getEntity() instanceof Player player) || player.level().isClientSide || player == event.getEntity() || Triggers.isSecondary()) return;
        float bonus = LastStand.damageBonus(player);
        if (bonus > 0) event.setAmount(event.getAmount() * (1 + bonus));
    }
}
