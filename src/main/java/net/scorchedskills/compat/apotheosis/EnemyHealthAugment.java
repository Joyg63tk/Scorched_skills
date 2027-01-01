package net.scorchedskills.compat.apotheosis;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.shadowsoffire.apotheosis.tiers.WorldTier;
import dev.shadowsoffire.apotheosis.tiers.augments.TierAugment;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.ServerLevelAccessor;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.util.AttributeTooltipContext;
import net.scorchedskills.ScorchedSkills;
import net.scorchedskills.worldtier.WorldTiers;

/**
 * More health for enemies in a world tier. Apotheosis' own attribute augment would also go to cows and villagers,
 * and would multiply the large health that bosses, Invaders and raid leaders already have by as much.
 */
public record EnemyHealthAugment(WorldTier tier, Target target, int sortIndex, float bonus, float bossBonus) implements TierAugment {
    public static final ResourceLocation ID = ScorchedSkills.id("world_tier_health");

    public static final Codec<EnemyHealthAugment> CODEC = RecordCodecBuilder.create(i -> i.group(
            WorldTier.CODEC.fieldOf("tier").forGetter(TierAugment::tier),
            Target.CODEC.optionalFieldOf("target", Target.MONSTERS).forGetter(TierAugment::target),
            Codec.intRange(0, 2000).optionalFieldOf("sort_index", 1000).forGetter(TierAugment::sortIndex),
            Codec.floatRange(0, 1000).fieldOf("bonus").forGetter(EnemyHealthAugment::bonus),
            Codec.floatRange(0, 1000).fieldOf("boss_bonus").forGetter(EnemyHealthAugment::bossBonus)
    ).apply(i, EnemyHealthAugment::new));

    @Override
    public Codec<? extends TierAugment> getCodec() {
        return CODEC;
    }

    /** Apotheosis keeps the mob's share of health itself. */
    @Override
    public void apply(ServerLevelAccessor level, LivingEntity entity) {
        var health = entity.getAttribute(Attributes.MAX_HEALTH);
        if (health == null || !(entity instanceof Enemy) && !WorldTiers.isLeader(entity)) return;
        boolean boss = WorldTiers.isLeader(entity) || entity.getType().is(Tags.EntityTypes.BOSSES);
        health.addOrReplacePermanentModifier(new AttributeModifier(ID, boss ? bossBonus : bonus, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
    }

    @Override
    public void remove(ServerLevelAccessor level, LivingEntity entity) {
        var health = entity.getAttribute(Attributes.MAX_HEALTH);
        if (health != null) health.removeModifier(ID);
    }

    @Override
    public Component getDescription(AttributeTooltipContext ctx) {
        return Component.translatable("augment.scorched_skills.enemy_health", Math.round(bonus * 100), Math.round(bossBonus * 100));
    }
}
