package net.scorchedskills.client;

import net.minecraft.world.item.ItemDisplayContext;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.registries.DeferredItem;
import net.minecraft.world.item.Item;
import net.scorchedskills.gear.GearContent;
import top.ribs.scguns.client.render.gun.ModelOverrides;

import java.util.List;

/**
 * Shows the magitek guns in the hands of others. Scorched Guns only draws animated guns in the first person, and has a second,
 * still model of each of its own for everything else. Ours use the same model for both.
 */
final class GearRenderers {
    private GearRenderers() {}

    static void setUp() {
        for (DeferredItem<Item> gun : List.of(GearContent.VESPER, GearContent.COVENANT, GearContent.RELIQUARY)) {
            ModelOverrides.register(gun.get(), (partialTick, display, stack, parent, entity, pose, buffers, light, overlay) -> {
                // Frames and menus draw the gun by themselves.
                if (display != ItemDisplayContext.THIRD_PERSON_RIGHT_HAND && display != ItemDisplayContext.THIRD_PERSON_LEFT_HAND) return;
                pose.pushPose();
                pose.translate(-0.5f, -0.5f, -0.5f);
                IClientItemExtensions.of(stack).getCustomRenderer().renderByItem(stack, display, pose, buffers, light, overlay);
                pose.popPose();
            });
        }
    }
}
