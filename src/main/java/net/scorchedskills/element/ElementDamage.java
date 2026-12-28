package net.scorchedskills.element;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.scorchedskills.ScorchedSkills;
import net.scorchedskills.event.Triggers;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * The attributes such as holy_damage or toxic_damage, which add damage of an element to gun hits and melee
 * attacks. Fire and cold damage are Apothic Attributes' own (see BonusDamage).
 */
@EventBusSubscriber(modid = ScorchedSkills.MODID)
public final class ElementDamage {
    /** Dealt at the end of the tick: a kill inside the hit that caused it would make the target die twice. */
    private static final List<Hit> PENDING = new ArrayList<>();

    private record Hit(Player attacker, LivingEntity target, @Nullable Entity direct, Element element, float damage) {}

    private ElementDamage() {}

    @SubscribeEvent
    public static void onHit(LivingDamageEvent.Post event) {
        LivingEntity target = event.getEntity();
        if (target.level().isClientSide || !(event.getSource().getEntity() instanceof Player attacker) || attacker == target
                || !HolyDamage.isHit(event.getSource(), attacker)) return;
        // The pellets of a shell count once together.
        if (PENDING.stream().anyMatch(hit -> hit.attacker() == attacker && hit.target() == target)) return;
        ElementAttributes.DAMAGE.forEach((element, attribute) -> {
            double damage = attacker.getAttributeValue(attribute);
            if (damage > 0) PENDING.add(new Hit(attacker, target, event.getSource().getDirectEntity(), element, (float) damage));
        });
    }

    @SubscribeEvent
    public static void afterTick(ServerTickEvent.Post event) {
        if (PENDING.isEmpty()) return;
        List<Hit> hits = List.copyOf(PENDING);
        PENDING.clear();
        Triggers.asSecondary(() -> hits.forEach(ElementDamage::deal));
    }

    private static void deal(Hit hit) {
        LivingEntity target = hit.target();
        if (target.isRemoved() || target.isDeadOrDying()) return;
        HolyDamage.hurtBesides(target, new DamageSource(target.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE)
                .getHolderOrThrow(hit.element().addedType()), hit.direct(), hit.attacker()), hit.damage());
    }
}
