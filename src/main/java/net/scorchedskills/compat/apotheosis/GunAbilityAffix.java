package net.scorchedskills.compat.apotheosis;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.shadowsoffire.apotheosis.affix.Affix;
import dev.shadowsoffire.apotheosis.affix.AffixDefinition;
import dev.shadowsoffire.apotheosis.affix.AffixInstance;
import dev.shadowsoffire.apotheosis.loot.LootCategory;
import dev.shadowsoffire.apotheosis.loot.LootRarity;
import dev.shadowsoffire.placebo.util.StepFunction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.util.AttributeTooltipContext;

import java.util.Map;
import java.util.Set;

/** What a gun affix can do beyond attributes and mob effects. ApotheosisCompat carries the abilities out. */
public final class GunAbilityAffix extends Affix {
    public enum Ability implements StringRepresentable {
        /** Kills reload this share of the magazine, at least one round. */
        KILL_RELOAD("kill_reload", true),
        /** Kills restore this much Arcana. */
        KILL_ARCANA("kill_arcana", false),
        /** Hits deal this much more damage to targets below half health. */
        FINISHER("finisher", true);

        static final Codec<Ability> CODEC = StringRepresentable.fromEnum(Ability::values);
        private final String id;
        private final boolean percent;

        Ability(String id, boolean percent) {
            this.id = id;
            this.percent = percent;
        }

        @Override
        public String getSerializedName() {
            return id;
        }
    }

    public static final Codec<GunAbilityAffix> CODEC = RecordCodecBuilder.create(i -> i.group(
            affixDef(),
            Ability.CODEC.fieldOf("effect").forGetter(a -> a.ability),
            LootRarity.mapCodec(StepFunction.CODEC).fieldOf("values").forGetter(a -> a.values),
            LootCategory.SET_CODEC.fieldOf("categories").forGetter(a -> a.categories)
    ).apply(i, GunAbilityAffix::new));

    private final Ability ability;
    private final Map<LootRarity, StepFunction> values;
    private final Set<LootCategory> categories;

    public GunAbilityAffix(AffixDefinition definition, Ability ability, Map<LootRarity, StepFunction> values, Set<LootCategory> categories) {
        super(definition);
        this.ability = ability;
        this.values = values;
        this.categories = categories;
    }

    public Ability ability() {
        return ability;
    }

    public float value(AffixInstance inst) {
        return values.get(inst.getRarity()).get(inst.level());
    }

    @Override
    public boolean canApplyTo(ItemStack stack, LootCategory category, LootRarity rarity) {
        return !category.isNone() && (categories.isEmpty() || categories.contains(category)) && values.containsKey(rarity);
    }

    @Override
    public MutableComponent getDescription(AffixInstance inst, AttributeTooltipContext ctx) {
        return Component.translatable("affix.scorched_skills.ability." + ability.id, shown(value(inst)));
    }

    @Override
    public Component getAugmentingText(AffixInstance inst, AttributeTooltipContext ctx) {
        MutableComponent text = getDescription(inst, ctx);
        StepFunction range = values.get(inst.getRarity());
        return range.isConstant() ? text
                : text.append(valueBounds(Component.literal(shown(range.get(0))), Component.literal(shown(range.get(1)))));
    }

    /** Percentages come with their sign, so the text itself needs none. */
    private String shown(float value) {
        return ability.percent ? fmt(Math.round(value * 100)) + "%" : fmt(value);
    }

    @Override
    public boolean isLevelIndependent(AffixInstance inst) {
        return values.get(inst.getRarity()).isConstant();
    }

    @Override
    public Codec<? extends Affix> getCodec() {
        return CODEC;
    }
}
