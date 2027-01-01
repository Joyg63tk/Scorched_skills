package net.scorchedskills.worldtier;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.scorchedskills.network.Payloads;
import net.scorchedskills.player.ModAttachments;

import java.util.List;

/** What a client knows about the traits of a mob. The shield is in percent. */
public record TraitView(List<MobTrait> traits, int shield) {
    public static final TraitView NONE = new TraitView(List.of(), 0);

    public static void receive(Level level, Payloads.SyncTraits packet) {
        if (level.getEntity(packet.entity()) instanceof Mob mob) mob.setData(ModAttachments.TRAIT_VIEW, new TraitView(MobTrait.ofBits(packet.traits()), packet.shield()));
    }

    public static TraitView of(Entity mob) {
        return mob.hasData(ModAttachments.TRAIT_VIEW) ? mob.getData(ModAttachments.TRAIT_VIEW) : NONE;
    }

    /** Such as "Plated, Shielded 80%". */
    public MutableComponent line() {
        MutableComponent out = Component.empty();
        for (MobTrait trait : traits) {
            if (trait != traits.getFirst()) out.append(", ");
            out.append(label(trait));
        }
        return out;
    }

    public Component label(MobTrait trait) {
        return trait == MobTrait.SHIELDED ? trait.displayName().copy().append(" " + shield + "%") : trait.displayName();
    }
}
