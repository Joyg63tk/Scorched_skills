package net.scorchedskills.compat.apotheosis;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.shadowsoffire.apotheosis.tiers.WorldTier;
import dev.shadowsoffire.apotheosis.tiers.augments.TierAugment;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ServerLevelAccessor;
import net.neoforged.neoforge.common.util.AttributeTooltipContext;
import net.scorchedskills.worldtier.MobTrait;
import net.scorchedskills.worldtier.MobTraits;

import java.util.List;

/** Gives some enemies of a world tier traits: this chance to have any, and at most this many out of these. */
public record MobTraitsAugment(WorldTier tier, Target target, int sortIndex, float chance, int max, List<MobTrait> traits) implements TierAugment {
    public static final Codec<MobTraitsAugment> CODEC = RecordCodecBuilder.create(i -> i.group(
            WorldTier.CODEC.fieldOf("tier").forGetter(TierAugment::tier),
            Target.CODEC.optionalFieldOf("target", Target.MONSTERS).forGetter(TierAugment::target),
            Codec.intRange(0, 2000).optionalFieldOf("sort_index", 1000).forGetter(TierAugment::sortIndex),
            Codec.floatRange(0, 1).fieldOf("chance").forGetter(MobTraitsAugment::chance),
            Codec.intRange(1, MobTrait.values().length).fieldOf("max").forGetter(MobTraitsAugment::max),
            MobTrait.CODEC.listOf().fieldOf("traits").forGetter(MobTraitsAugment::traits)
    ).apply(i, MobTraitsAugment::new));

    @Override
    public Codec<? extends TierAugment> getCodec() {
        return CODEC;
    }

    @Override
    public void apply(ServerLevelAccessor level, LivingEntity entity) {
        if (entity instanceof Mob mob) MobTraits.roll(mob, chance, max, traits);
    }

    @Override
    public void remove(ServerLevelAccessor level, LivingEntity entity) {
        if (entity instanceof Mob mob && !MobTraits.of(mob).isEmpty()) MobTraits.set(mob, List.of());
    }

    @Override
    public Component getDescription(AttributeTooltipContext ctx) {
        return Component.translatable(max == 1 ? "augment.scorched_skills.mob_trait" : "augment.scorched_skills.mob_traits", Math.round(chance * 100), max);
    }
}
