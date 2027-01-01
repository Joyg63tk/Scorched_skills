package net.scorchedskills.compat.apotheosis.crafting;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringRepresentable;

/** What a Proof Mark does to the affix it is stamped on once the item is reforged. */
public enum Mark implements StringRepresentable {
    PROOF("proof_mark", 0f),
    GREATER("greater_proof_mark", 0.5f),
    PERFECT("perfect_proof_mark", 0.8f),
    /** Keeps the affix and makes it stronger. */
    ARMORER("armorers_mark", 0f),
    /** Puts a Blooded affix in its place. */
    BLOOD("blood_mark", 0f);

    public static final float ARMORER_GAIN = 0.25f;
    public static final Codec<Mark> CODEC = StringRepresentable.fromEnum(Mark::values);
    public static final StreamCodec<ByteBuf, Mark> STREAM_CODEC = ByteBufCodecs.VAR_INT.map(i -> values()[Math.floorMod(i, values().length)], Mark::ordinal);

    private final String item;
    private final float leastLevel;

    Mark(String item, float leastLevel) {
        this.item = item;
        this.leastLevel = leastLevel;
    }

    /** The least strength of the new affix, 0 to 1. */
    public float leastLevel() {
        return leastLevel;
    }

    /** Also the name of its item. */
    @Override
    public String getSerializedName() {
        return item;
    }
}
