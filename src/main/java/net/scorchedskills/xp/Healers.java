package net.scorchedskills.xp;

import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingHealEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.scorchedskills.ScorchedSkills;
import net.scorchedskills.player.ModAttachments;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Who healed a player, and when. The game does not say who heals, so whatever heals for a player runs in {@link #by}. */
@EventBusSubscriber(modid = ScorchedSkills.MODID)
public final class Healers {
    /** Whose healing happens now. Only the server thread heals. */
    @Nullable
    private static UUID current;

    private final Map<UUID, Long> lastHeal = new HashMap<>();
    /** Who gave this player the effects that heal them over time. */
    private final Map<Holder<MobEffect>, UUID> givers = new HashMap<>();

    /** Runs something that heals others or gives them healing effects for this entity, if it is a player. */
    public static void by(@Nullable Entity healer, Runnable healing) {
        if (healer != null && healer.level().isClientSide) healing.run();
        else as(healer instanceof Player ? healer.getUUID() : null, healing);
    }

    /** Runs the healing of an effect for whoever gave it. */
    public static void byGiver(LivingEntity target, Holder<MobEffect> effect, Runnable healing) {
        if (!(target instanceof Player) || target.level().isClientSide) healing.run();
        else as(target.getData(ModAttachments.HEALERS).givers.get(effect), healing);
    }

    private static void as(@Nullable UUID healer, Runnable healing) {
        UUID before = current;
        current = healer;
        try {
            healing.run();
        } finally {
            current = before;
        }
    }

    /** Whether this player restored health of the other one at this game time or later. */
    static boolean healedSince(Player target, UUID healer, long time) {
        return target.getData(ModAttachments.HEALERS).lastHeal.getOrDefault(healer, Long.MIN_VALUE) >= time;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onHeal(LivingHealEvent event) {
        if (current == null || !(event.getEntity() instanceof Player target) || target.level().isClientSide || current.equals(target.getUUID())) return;
        // Healing someone who is not hurt does not count.
        if (event.getAmount() <= 0 || target.getHealth() >= target.getMaxHealth()) return;
        target.getData(ModAttachments.HEALERS).lastHeal.put(current, target.level().getGameTime());
    }

    @SubscribeEvent
    public static void onEffect(MobEffectEvent.Added event) {
        if (!(event.getEntity() instanceof Player target) || target.level().isClientSide || event.getEffectInstance() == null) return;
        Holder<MobEffect> effect = event.getEffectInstance().getEffect();
        if (!effect.is(MobEffects.REGENERATION) && !effect.is(MobEffects.HEAL)) return;
        UUID giver = event.getEffectSource() instanceof Player player ? player.getUUID() : current;
        Map<Holder<MobEffect>, UUID> givers = target.getData(ModAttachments.HEALERS).givers;
        if (giver == null) givers.remove(effect);
        else givers.put(effect, giver);
    }
}
