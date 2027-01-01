package net.scorchedskills.client;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderNameTagEvent;
import net.neoforged.neoforge.common.util.TriState;
import net.scorchedskills.ScorchedSkills;
import net.scorchedskills.worldtier.TraitView;

/** Shows the name and traits of mobs that have any. Neat has its own plates, which NeatBuildup adds them to. */
@EventBusSubscriber(modid = ScorchedSkills.MODID, value = Dist.CLIENT)
public final class TraitNames {
    private static final double RANGE = 24;

    private TraitNames() {}

    @SubscribeEvent
    public static void onNameTag(RenderNameTagEvent event) {
        Entity mob = event.getEntity();
        TraitView view = TraitView.of(mob);
        var player = Minecraft.getInstance().player;
        if (view.traits().isEmpty() || player == null || mob.isInvisibleTo(player) || ModList.get().isLoaded("neat")) return;
        event.setContent(Component.empty().append(event.getContent()).append(" [").append(view.line()).append("]"));
        // Names show through walls, which would give away mobs that the player has not seen.
        if (mob.distanceToSqr(player) <= RANGE * RANGE && Minecraft.renderNames() && player.hasLineOfSight(mob)) event.setCanRender(TriState.TRUE);
    }
}
