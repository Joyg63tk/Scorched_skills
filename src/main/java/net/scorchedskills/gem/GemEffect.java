package net.scorchedskills.gem;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

import java.util.function.ToDoubleBiFunction;

/**
 * What the unique gems do. They are Apotheosis gems, but some of them change things deep inside the rest of the
 * mod, which asks here. Without Apotheosis nothing ever has one.
 */
public enum GemEffect implements StringRepresentable {
    /** Armor: life leech that would be wasted becomes a shield of up to this share of max health. */
    BLOODWELL("bloodwell", true),
    /** Armor: no healing above half health, but this much more damage at or below it. */
    LAST_STAND("last_stand", true),
    /** Armor: this share of the lightning buildup its owner causes counts as cold too. */
    CONDUCTOR("conductor", true),
    /** Guns: reloading costs health instead of ammo, this much for a full magazine of plain rounds. */
    BLOOD_PRICE("blood_price", false),
    /** Guns: half the magazine, but every round counts as its last, and last rounds deal this much more damage. */
    GLASS_CHAMBER("glass_chamber", true);

    public static final Codec<GemEffect> CODEC = StringRepresentable.fromEnum(GemEffect::values);

    /** Set by the Apotheosis integration: the strength of an effect on an item, or 0. */
    private static ToDoubleBiFunction<ItemStack, GemEffect> source = (stack, effect) -> 0;

    private final String id;
    private final boolean percent;

    GemEffect(String id, boolean percent) {
        this.id = id;
        this.percent = percent;
    }

    public static void source(ToDoubleBiFunction<ItemStack, GemEffect> strengthOf) {
        source = strengthOf;
    }

    @Override
    public String getSerializedName() {
        return id;
    }

    public boolean isPercent() {
        return percent;
    }

    public float on(ItemStack stack) {
        return stack.isEmpty() ? 0 : (float) source.applyAsDouble(stack, this);
    }

    /** The strongest one among the armor. Several never add up. */
    public float worn(LivingEntity wearer) {
        float best = 0;
        for (ItemStack armor : wearer.getArmorSlots()) best = Math.max(best, on(armor));
        return best;
    }
}
