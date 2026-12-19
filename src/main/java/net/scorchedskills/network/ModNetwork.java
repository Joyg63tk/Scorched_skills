package net.scorchedskills.network;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.scorchedskills.SkillsConfig;
import net.scorchedskills.client.ClientSkillData;
import net.scorchedskills.enchant.EnchantBonuses;
import net.scorchedskills.event.PlayerEvents;
import net.scorchedskills.player.PlayerSkills;
import net.scorchedskills.skill.SkillNode;
import net.scorchedskills.skill.SkillTree;
import net.scorchedskills.skill.SkillTrees;

public final class ModNetwork {
    private ModNetwork() {}

    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar r = event.registrar("2");
        r.playToClient(Payloads.SyncTrees.TYPE, Payloads.SyncTrees.STREAM_CODEC,
                (p, ctx) -> ctx.enqueueWork(() -> ClientSkillData.setTrees(p.trees())));
        r.playToClient(Payloads.SyncSkills.TYPE, Payloads.SyncSkills.STREAM_CODEC,
                (p, ctx) -> ctx.enqueueWork(() -> ClientSkillData.setSkills(p.skills())));
        r.playToClient(Payloads.SyncEnchantBonus.TYPE, Payloads.SyncEnchantBonus.STREAM_CODEC,
                (p, ctx) -> ctx.enqueueWork(() -> EnchantBonuses.setClient(ctx.player(), p.bonus())));
        r.playToServer(Payloads.Allocate.TYPE, Payloads.Allocate.STREAM_CODEC,
                (p, ctx) -> ctx.enqueueWork(() -> handleAllocate(p, ctx)));
        r.playToServer(Payloads.ChooseClass.TYPE, Payloads.ChooseClass.STREAM_CODEC,
                (p, ctx) -> ctx.enqueueWork(() -> handleChooseClass(p, ctx)));
        r.playToServer(Payloads.Reset.TYPE, Payloads.Reset.STREAM_CODEC,
                (p, ctx) -> ctx.enqueueWork(() -> handleReset(ctx)));
    }

    public static void syncTrees(ServerPlayer player) {
        PacketDistributor.sendToPlayer(player, new Payloads.SyncTrees(SkillTrees.SERVER.rawJson()));
    }

    public static void syncSkills(ServerPlayer player) {
        PacketDistributor.sendToPlayer(player, new Payloads.SyncSkills(PlayerSkills.get(player)));
    }

    public static void syncEnchantBonus(ServerPlayer player) {
        PacketDistributor.sendToPlayer(player, new Payloads.SyncEnchantBonus(EnchantBonuses.get(player)));
    }

    private static void handleAllocate(Payloads.Allocate p, IPayloadContext ctx) {
        if (!(ctx.player() instanceof ServerPlayer player)) return;
        SkillTree tree = SkillTrees.SERVER.get(p.tree());
        SkillNode node = tree == null ? null : tree.node(p.node());
        PlayerSkills skills = PlayerSkills.get(player);
        PlayerSkills.AllocateResult result = skills.allocate(tree, node);
        if (result != PlayerSkills.AllocateResult.OK) {
            player.displayClientMessage(Component.translatable("message.scorched_skills.cannot_allocate."
                    + result.name().toLowerCase(java.util.Locale.ROOT)), true);
        }
        PlayerEvents.refreshAttributes(player);
        syncSkills(player);
    }

    private static void handleChooseClass(Payloads.ChooseClass p, IPayloadContext ctx) {
        if (!(ctx.player() instanceof ServerPlayer player)) return;
        PlayerSkills skills = PlayerSkills.get(player);
        if (skills.playerClass() == null && SkillTrees.SERVER.get(p.tree()) != null) {
            skills.setPlayerClass(p.tree());
            PlayerEvents.refreshAttributes(player);
        }
        syncSkills(player);
    }

    private static void handleReset(IPayloadContext ctx) {
        if (!(ctx.player() instanceof ServerPlayer player)) return;
        int cost = SkillsConfig.RESPEC_COST_LEVELS.get();
        if (!player.isCreative() && player.experienceLevel < cost) {
            player.displayClientMessage(Component.translatable("message.scorched_skills.reset_cost", cost), true);
            return;
        }
        if (!player.isCreative() && cost > 0) player.giveExperienceLevels(-cost);
        PlayerSkills.get(player).reset(SkillsConfig.RESPEC_CLEARS_CLASS.get());
        PlayerEvents.refreshAttributes(player);
        syncSkills(player);
    }

    /** Client-side helpers that send requests. */
    public static void sendAllocate(SkillTree tree, SkillNode node) {
        PacketDistributor.sendToServer(new Payloads.Allocate(tree.id(), node.id()));
    }

    public static void sendChooseClass(SkillTree tree) {
        PacketDistributor.sendToServer(new Payloads.ChooseClass(tree.id()));
    }

    public static void sendReset() {
        PacketDistributor.sendToServer(new Payloads.Reset());
    }

}
