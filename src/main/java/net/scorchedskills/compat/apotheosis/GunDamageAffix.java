package net.scorchedskills.compat.apotheosis;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.shadowsoffire.apotheosis.affix.Affix;
import dev.shadowsoffire.apotheosis.affix.AffixDefinition;
import dev.shadowsoffire.apotheosis.affix.AffixInstance;
import dev.shadowsoffire.apotheosis.affix.AttributeAffix;
import dev.shadowsoffire.apotheosis.loot.LootCategory;
import dev.shadowsoffire.apotheosis.loot.LootRarity;
import dev.shadowsoffire.apothic_attributes.modifiers.StackAttributeModifiersEvent;
import dev.shadowsoffire.placebo.util.StepFunction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.neoforged.neoforge.common.util.AttributeTooltipContext;
import net.scorchedskills.compat.ScorchedGunsCompat;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Damage added to every shot. Fast guns would gain far more from the same number than slow ones, so each
 * category says what the values are multiplied by. Lasers are both: some fire single shots, others a continuous
 * beam, which has a multiplier of its own on top.
 */
public final class GunDamageAffix extends AttributeAffix {
    public static final Codec<GunDamageAffix> CODEC = RecordCodecBuilder.create(i -> i.group(
            affixDef(),
            BuiltInRegistries.ATTRIBUTE.holderByNameCodec().fieldOf("attribute").forGetter(a -> a.attribute),
            LootRarity.mapCodec(StepFunction.CODEC).fieldOf("values").forGetter(a -> a.values),
            Codec.unboundedMap(LootCategory.CODEC, Codec.floatRange(0.01f, 100f)).fieldOf("categories").forGetter(a -> a.multipliers),
            Codec.floatRange(0.01f, 100f).optionalFieldOf("continuous_beams", 1f).forGetter(a -> a.beamMultiplier)
    ).apply(i, GunDamageAffix::new));

    private final Map<LootCategory, Float> multipliers;
    private final float beamMultiplier;
    /** This affix as each category gets it. */
    private final Map<LootCategory, AttributeAffix> scaled, scaledBeams;

    public GunDamageAffix(AffixDefinition definition, Holder<Attribute> attribute, Map<LootRarity, StepFunction> values, Map<LootCategory, Float> multipliers, float beamMultiplier) {
        super(definition, attribute, AttributeModifier.Operation.ADD_VALUE, values, multipliers.keySet());
        this.multipliers = multipliers;
        this.beamMultiplier = beamMultiplier;
        scaled = scaled(1);
        scaledBeams = scaled(beamMultiplier);
    }

    private Map<LootCategory, AttributeAffix> scaled(float extra) {
        Map<LootCategory, AttributeAffix> out = new HashMap<>();
        multipliers.forEach((category, multiplier) -> {
            float by = multiplier * extra;
            Map<LootRarity, StepFunction> own = new HashMap<>();
            values.forEach((rarity, range) -> {
                float min = range.min() * by, step = range.step() * by;
                own.put(rarity, new StepFunction(min, range.steps(), step, min + range.steps() * step));
            });
            out.put(category, new AttributeAffix(definition, attribute, operation, own, categories));
        });
        return out;
    }

    /** Null on an item that no longer belongs to one of the categories. */
    private AttributeAffix of(AffixInstance inst) {
        return (ScorchedGunsCompat.isContinuousBeam(inst.stack()) ? scaledBeams : scaled).get(inst.category());
    }

    @Override
    public Component getAugmentingText(AffixInstance inst, AttributeTooltipContext ctx) {
        AttributeAffix own = of(inst);
        return own == null ? Component.empty() : own.getAugmentingText(inst, ctx);
    }

    @Override
    public void addModifiers(AffixInstance inst, StackAttributeModifiersEvent event) {
        AttributeAffix own = of(inst);
        if (own != null) own.addModifiers(inst, event);
    }

    @Override
    public void gatherModifierTooltips(AffixInstance inst, AttributeTooltipContext ctx, Consumer<Component> list) {
        AttributeAffix own = of(inst);
        if (own != null) own.gatherModifierTooltips(inst, ctx, list);
    }

    @Override
    public Codec<? extends Affix> getCodec() {
        return CODEC;
    }
}
