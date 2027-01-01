package net.scorchedskills.compat.apotheosis;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.shadowsoffire.apotheosis.affix.Affix;
import dev.shadowsoffire.apotheosis.affix.AffixDefinition;
import dev.shadowsoffire.apotheosis.affix.AffixHelper;
import dev.shadowsoffire.apotheosis.affix.AffixInstance;
import dev.shadowsoffire.apotheosis.loot.LootCategory;
import dev.shadowsoffire.apotheosis.loot.LootRarity;
import dev.shadowsoffire.placebo.util.StepFunction;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.util.AttributeTooltipContext;
import net.scorchedskills.compat.ScorchedGunsCompat;

import java.util.Map;
import java.util.Set;

/** An affix that only Blood Marks give. Its weight has to be 0, so that it never rolls like the others. See BloodedEffects. */
public final class BloodedAffix extends Affix {
    public enum Effect implements StringRepresentable {
        /** The last round in the magazine deals this much more damage. */
        LAST_ROUND("last_round", true),
        /** A kill passes the target's statuses on to enemies nearby, for this share of the time they had left. */
        CONTAGION("contagion", true),
        /** The chance that a shot uses up no round. */
        FREE_ROUND("free_round", true),
        /** Survives a deadly hit, once in this many seconds. */
        SECOND_WIND("second_wind", false),
        /** Reloading makes its owner faster for this many seconds. */
        RELOAD_RUSH("reload_rush", false);

        static final Codec<Effect> CODEC = StringRepresentable.fromEnum(Effect::values);
        private final String id;
        private final boolean percent;

        Effect(String id, boolean percent) {
            this.id = id;
            this.percent = percent;
        }

        @Override
        public String getSerializedName() {
            return id;
        }
    }

    /** With fewer rounds than this, too many shots would be the last one. */
    private static final int LEAST_ROUNDS = 4;

    public static final Codec<BloodedAffix> CODEC = RecordCodecBuilder.create(i -> i.group(
            affixDef(),
            Effect.CODEC.fieldOf("effect").forGetter(a -> a.effect),
            LootRarity.mapCodec(StepFunction.CODEC).fieldOf("values").forGetter(a -> a.values),
            LootCategory.SET_CODEC.fieldOf("categories").forGetter(a -> a.categories)
    ).apply(i, BloodedAffix::new));

    private final Effect effect;
    private final Map<LootRarity, StepFunction> values;
    private final Set<LootCategory> categories;

    public BloodedAffix(AffixDefinition definition, Effect effect, Map<LootRarity, StepFunction> values, Set<LootCategory> categories) {
        super(definition);
        this.effect = effect;
        this.values = values;
        this.categories = categories;
    }

    public Effect effect() {
        return effect;
    }

    private float value(AffixInstance inst) {
        return values.get(inst.getRarity()).get(inst.level());
    }

    /** What an item has of this effect, or 0. */
    static float of(ItemStack stack, Effect effect) {
        return (float) AffixHelper.streamAffixes(stack).filter(inst -> inst.getAffix() instanceof BloodedAffix affix && affix.effect == effect)
                .mapToDouble(inst -> ((BloodedAffix) inst.getAffix()).value(inst)).max().orElse(0);
    }

    @Override
    public boolean canApplyTo(ItemStack stack, LootCategory category, LootRarity rarity) {
        if (category.isNone() || !categories.contains(category) || !values.containsKey(rarity)) return false;
        return switch (effect) {
            case LAST_ROUND -> ScorchedGunsCompat.baseMagazineSize(stack) >= LEAST_ROUNDS;
            case FREE_ROUND -> ScorchedGunsCompat.baseMagazineSize(stack) > 0;
            default -> true;
        };
    }

    @Override
    public MutableComponent getDescription(AffixInstance inst, AttributeTooltipContext ctx) {
        return Component.translatable("affix.scorched_skills.blooded." + effect.id, shown(value(inst))).withStyle(ChatFormatting.RED);
    }

    @Override
    public Component getAugmentingText(AffixInstance inst, AttributeTooltipContext ctx) {
        MutableComponent text = getDescription(inst, ctx);
        StepFunction range = values.get(inst.getRarity());
        return range.isConstant() ? text
                : text.append(valueBounds(Component.literal(shown(range.get(0))), Component.literal(shown(range.get(1)))));
    }

    private String shown(float value) {
        return effect.percent ? fmt(Math.round(value * 100)) + "%" : fmt(value);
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
