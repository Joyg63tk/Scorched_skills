package net.scorchedskills.event;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.scorchedskills.ScorchedSkills;

/** Tells whoever can change the mod list, in chat on every login, about mods that don't work well with this one. */
@EventBusSubscriber(modid = ScorchedSkills.MODID)
public final class ConflictWarnings {
    /**
     * Create Ars Nouveau, which calls itself Create Ars Compact in the mod list. It replaces about 40 recipes of Ars Nouveau and turns
     * off those of the Sourcelinks. It also makes a source gem out of 100 mB of liquid Source, and ours melt into 500.
     */
    public static final String CREATE_ARS_NOUVEAU = "createarscompact";

    private ConflictWarnings() {}

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!ModList.get().isLoaded(CREATE_ARS_NOUVEAU) || !(event.getEntity() instanceof ServerPlayer p)) return;
        // Other players on a server can do nothing about it.
        if (p.server.isSingleplayerOwner(p.getGameProfile()) || p.hasPermissions(2)) p.sendSystemMessage(createArsNouveau());
    }

    public static Component createArsNouveau() {
        return Component.translatable("message.scorched_skills.conflict.create_ars_nouveau").withStyle(ChatFormatting.RED);
    }
}
