package net.scorchedskills.machine;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.scorchedskills.ScorchedSkills;
import net.scorchedskills.SkillsConfig;

/** What a tapped leyline does to monsters: they move faster, notice more, and go for the extractor. */
public class FrenzyEffect extends MobEffect {
    /** Longer than the time between two calls of stir, so that it lasts while the extractor works. */
    private static final int TICKS = 100;
    /** A monster that was hurt this recently fights back instead. */
    private static final int GRUDGE_TICKS = 100;

    public FrenzyEffect() {
        super(MobEffectCategory.NEUTRAL, 0xB05CFF);
        addAttributeModifier(Attributes.MOVEMENT_SPEED, ScorchedSkills.id("frenzy_speed"), 0.2, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        // Monsters find no path to something farther away than this.
        addAttributeModifier(Attributes.FOLLOW_RANGE, ScorchedSkills.id("frenzy_range"), 24, AttributeModifier.Operation.ADD_VALUE);
    }

    /** Sends the monsters around it after this target. */
    public static void stir(Level level, LivingEntity target) {
        double radius = SkillsConfig.FRENZY_RADIUS.get();
        if (radius <= 0) return;
        for (Mob mob : level.getEntitiesOfClass(Mob.class, new AABB(target.position(), target.position()).inflate(radius),
                m -> m instanceof Enemy && !(m instanceof NeutralMob) && m.isAlive() && !m.isNoAi() && m.distanceTo(target) <= radius)) {
            mob.addEffect(new MobEffectInstance(MachineContent.FRENZY, TICKS, 0, true, true));
            boolean fightsBack = mob.getLastHurtByMob() != null && mob.getLastHurtByMob().isAlive()
                    && mob.tickCount - mob.getLastHurtByMobTimestamp() < GRUDGE_TICKS;
            if (!fightsBack && mob.canAttack(target)) mob.setTarget(target);
        }
    }
}
