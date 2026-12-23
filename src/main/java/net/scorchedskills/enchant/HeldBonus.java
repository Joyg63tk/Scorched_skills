package net.scorchedskills.enchant;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;

import java.util.HashMap;
import java.util.Map;

/**
 * What talents add to a player's held gun right now: enchantment levels, a fire rate bonus and full
 * auto. Item is the gun they were worked out for.
 *
 * @param fireRate 0.25 = fires 25% faster
 * @param fullAuto whether the gun, if semi-automatic, fires as long as the trigger is held
 */
public record HeldBonus(ResourceLocation item, Map<ResourceLocation, Bonus> enchantments, float fireRate, boolean fullAuto) {
    public static final HeldBonus NONE = new HeldBonus(ResourceLocation.withDefaultNamespace("air"), Map.of(), 0f, false);

    public boolean isEmpty() {
        return enchantments.isEmpty() && fireRate <= 0f && !fullAuto;
    }

    /** Extra levels, and the highest total level those extras may reach. */
    public record Bonus(int levels, int cap) {
        public static final StreamCodec<ByteBuf, Bonus> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Bonus::levels,
                ByteBufCodecs.VAR_INT, Bonus::cap,
                Bonus::new);

        /** Adds the bonus without going over the cap. Never lowers a level the gun already has. */
        public int applyTo(int level) {
            return Math.max(level, Math.min(level + levels, cap));
        }
    }

    public static final StreamCodec<ByteBuf, HeldBonus> STREAM_CODEC = StreamCodec.composite(
            ResourceLocation.STREAM_CODEC, HeldBonus::item,
            ByteBufCodecs.<ByteBuf, ResourceLocation, Bonus, Map<ResourceLocation, Bonus>>map(
                    HashMap::new, ResourceLocation.STREAM_CODEC, Bonus.STREAM_CODEC), HeldBonus::enchantments,
            ByteBufCodecs.FLOAT, HeldBonus::fireRate,
            ByteBufCodecs.BOOL, HeldBonus::fullAuto,
            HeldBonus::new);
}
