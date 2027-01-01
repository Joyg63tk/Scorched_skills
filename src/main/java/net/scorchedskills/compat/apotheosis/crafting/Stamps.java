package net.scorchedskills.compat.apotheosis.crafting;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.shadowsoffire.apotheosis.affix.AffixType;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.HashMap;
import java.util.Map;

/**
 * What Proof Marks have done to an item.
 *
 * @param marks  affixes that the next reforge with marks will change
 * @param locked affixes that came out of such a reforge, each with the type of affix whose place it takes. Not empty once an item has been reforged with marks.
 */
public record Stamps(Map<ResourceLocation, Mark> marks, Map<ResourceLocation, AffixType> locked) {
    public static final Stamps NONE = new Stamps(Map.of(), Map.of());

    public static final Codec<Stamps> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.unboundedMap(ResourceLocation.CODEC, Mark.CODEC).optionalFieldOf("marks", Map.of()).forGetter(Stamps::marks),
            Codec.unboundedMap(ResourceLocation.CODEC, AffixType.CODEC).optionalFieldOf("locked", Map.of()).forGetter(Stamps::locked)
    ).apply(i, Stamps::new));
    public static final StreamCodec<ByteBuf, Stamps> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.map(HashMap::new, ResourceLocation.STREAM_CODEC, Mark.STREAM_CODEC), Stamps::marks,
            ByteBufCodecs.map(HashMap::new, ResourceLocation.STREAM_CODEC, AffixType.STREAM_CODEC), Stamps::locked,
            Stamps::new);

    public Stamps {
        marks = Map.copyOf(marks);
        locked = Map.copyOf(locked);
    }

    public static Stamps of(ItemStack stack) {
        return stack.getOrDefault(CraftingContent.STAMPS.get(), NONE);
    }

    public void save(ItemStack stack) {
        if (marks.isEmpty() && locked.isEmpty()) stack.remove(CraftingContent.STAMPS.get());
        else stack.set(CraftingContent.STAMPS.get(), this);
    }

    /** Whether nothing but a reforge may touch this affix. */
    public boolean protects(ResourceLocation affix) {
        return marks.containsKey(affix) || locked.containsKey(affix);
    }

    public Stamps with(ResourceLocation affix, Mark mark) {
        Map<ResourceLocation, Mark> more = new HashMap<>(marks);
        more.put(affix, mark);
        return new Stamps(more, locked);
    }
}
