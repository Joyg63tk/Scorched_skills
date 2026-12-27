package net.scorchedskills.core;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/** What a Soul Core keeps when it is picked up, so that breaking it neither repairs it nor empties its tank. */
public record CoreState(float health, boolean disabled, int liquid, float live) {
    public static final Codec<CoreState> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.FLOAT.fieldOf("health").forGetter(CoreState::health),
            Codec.BOOL.optionalFieldOf("disabled", false).forGetter(CoreState::disabled),
            Codec.INT.optionalFieldOf("liquid", 0).forGetter(CoreState::liquid),
            Codec.FLOAT.optionalFieldOf("live", 0f).forGetter(CoreState::live)
    ).apply(i, CoreState::new));

    public static final StreamCodec<ByteBuf, CoreState> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.FLOAT, CoreState::health,
            ByteBufCodecs.BOOL, CoreState::disabled,
            ByteBufCodecs.VAR_INT, CoreState::liquid,
            ByteBufCodecs.FLOAT, CoreState::live,
            CoreState::new);
}
