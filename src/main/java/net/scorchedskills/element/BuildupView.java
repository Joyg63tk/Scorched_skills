package net.scorchedskills.element;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.scorchedskills.network.Payloads;
import net.scorchedskills.player.ModAttachments;

import java.util.ArrayList;
import java.util.List;

/** What a client knows about the buildup of a creature, for the mods that show it. */
public final class BuildupView {
    /** One status that has started to build up, 0 to 1. */
    public record Bar(Element element, float fill) {}

    private final float[] fill = new float[Element.values().length];

    public static void receive(Level level, Payloads.SyncBuildup packet) {
        if (level.getEntity(packet.entity()) instanceof LivingEntity target) {
            target.getData(ModAttachments.BUILDUP_VIEW).set(packet.percentages());
        }
    }

    void set(byte[] percentages) {
        for (int i = 0; i < fill.length; i++) fill[i] = i < percentages.length ? Mth.clamp(percentages[i] / 100f, 0, 1) : 0;
    }

    /** The bars of this creature that are not empty, always in the same order. */
    public static List<Bar> of(Entity target) {
        if (!target.hasData(ModAttachments.BUILDUP_VIEW)) return List.of();
        float[] fill = target.getData(ModAttachments.BUILDUP_VIEW).fill;
        List<Bar> out = new ArrayList<>();
        for (Element element : Element.values()) {
            if (fill[element.ordinal()] > 0) out.add(new Bar(element, fill[element.ordinal()]));
        }
        return out;
    }
}
