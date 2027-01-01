package net.scorchedskills.network;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.scorchedskills.SkillsConfig;
import net.scorchedskills.arcana.ActiveSkills;
import net.scorchedskills.armor.ArmorSets;
import net.scorchedskills.armor.SetCharges;
import net.scorchedskills.armor.Stormrider;
import net.scorchedskills.client.ArmorVision;
import net.scorchedskills.arcana.SkillSlots;
import net.scorchedskills.client.ClientSkillSlots;
import net.scorchedskills.client.ClientSkillData;
import net.scorchedskills.client.DualWieldClient;
import net.scorchedskills.client.ScopeVision;
import net.scorchedskills.dualwield.DualWield;
import net.scorchedskills.dualwield.OffHandReload;
import net.scorchedskills.element.BuildupView;
import net.scorchedskills.worldtier.TraitView;
import net.scorchedskills.enchant.EnchantBonuses;
import net.scorchedskills.event.PlayerEvents;
import net.scorchedskills.player.PlayerSkills;
import net.scorchedskills.skill.SkillNode;
import net.scorchedskills.skill.SkillTree;
import net.scorchedskills.skill.SkillTrees;
import net.scorchedskills.weapon.GunnerSeat;

import java.util.List;
import java.util.Map;

public final class ModNetwork {
    private ModNetwork() {}

    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar r = event.registrar("12");
        r.playToClient(Payloads.SyncTrees.TYPE, Payloads.SyncTrees.STREAM_CODEC,
                (p, ctx) -> ctx.enqueueWork(() -> ClientSkillData.setTrees(p.trees())));
        r.playToClient(Payloads.SyncSkills.TYPE, Payloads.SyncSkills.STREAM_CODEC,
                (p, ctx) -> ctx.enqueueWork(() -> ClientSkillData.setSkills(p.skills())));
        r.playToClient(Payloads.SyncEnchantBonus.TYPE, Payloads.SyncEnchantBonus.STREAM_CODEC,
                (p, ctx) -> ctx.enqueueWork(() -> EnchantBonuses.setClient(ctx.player(), p.bonus())));
        r.playToClient(Payloads.OffHandReloading.TYPE, Payloads.OffHandReloading.STREAM_CODEC,
                (p, ctx) -> ctx.enqueueWork(() -> DualWieldClient.setOffHandReloading(p.reloading())));
        r.playToClient(Payloads.SyncSlots.TYPE, Payloads.SyncSlots.STREAM_CODEC,
                (p, ctx) -> ctx.enqueueWork(() -> ClientSkillSlots.set(p.slots(), p.readyAt())));
        r.playToClient(Payloads.ScopePowered.TYPE, Payloads.ScopePowered.STREAM_CODEC,
                (p, ctx) -> ctx.enqueueWork(() -> ScopeVision.setPowered(p.on())));
        r.playToClient(Payloads.AllyThreats.TYPE, Payloads.AllyThreats.STREAM_CODEC,
                (p, ctx) -> ctx.enqueueWork(() -> ArmorVision.setThreats(p.ids())));
        r.playToClient(Payloads.Stalkers.TYPE, Payloads.Stalkers.STREAM_CODEC,
                (p, ctx) -> ctx.enqueueWork(() -> ArmorVision.setStalkers(p.ids())));
        r.playToClient(Payloads.SyncSetCharges.TYPE, Payloads.SyncSetCharges.STREAM_CODEC,
                (p, ctx) -> ctx.enqueueWork(() -> SetCharges.setClient(p.amounts())));
        r.playToClient(Payloads.Marked.TYPE, Payloads.Marked.STREAM_CODEC,
                (p, ctx) -> ctx.enqueueWork(() -> ArmorVision.setMarked(p.id())));
        r.playToServer(Payloads.DoubleJump.TYPE, Payloads.DoubleJump.STREAM_CODEC, (p, ctx) -> ctx.enqueueWork(() -> {
            if (ctx.player() instanceof ServerPlayer player) Stormrider.jumped(player);
        }));
        r.playToServer(Payloads.UseArmorPower.TYPE, Payloads.UseArmorPower.STREAM_CODEC, (p, ctx) -> ctx.enqueueWork(() -> {
            if (ctx.player() instanceof ServerPlayer player) ArmorSets.usePower(player);
        }));
        r.playToClient(Payloads.SyncBuildup.TYPE, Payloads.SyncBuildup.STREAM_CODEC,
                (p, ctx) -> ctx.enqueueWork(() -> BuildupView.receive(ctx.player().level(), p)));
        r.playToClient(Payloads.SyncTraits.TYPE, Payloads.SyncTraits.STREAM_CODEC,
                (p, ctx) -> ctx.enqueueWork(() -> TraitView.receive(ctx.player().level(), p)));
        r.playToServer(Payloads.UseSkill.TYPE, Payloads.UseSkill.STREAM_CODEC, (p, ctx) -> ctx.enqueueWork(() -> {
            if (ctx.player() instanceof ServerPlayer player) ActiveSkills.use(player, p.slot());
        }));
        r.playToServer(Payloads.AssignSkill.TYPE, Payloads.AssignSkill.STREAM_CODEC, (p, ctx) -> ctx.enqueueWork(() -> {
            if (ctx.player() instanceof ServerPlayer player && ActiveSkills.assign(player, p.slot(), p.skill())) syncSlots(player);
        }));
        r.playToServer(Payloads.Allocate.TYPE, Payloads.Allocate.STREAM_CODEC,
                (p, ctx) -> ctx.enqueueWork(() -> handleAllocate(p, ctx)));
        r.playToServer(Payloads.ToggleFireMode.TYPE, Payloads.ToggleFireMode.STREAM_CODEC,
                (p, ctx) -> ctx.enqueueWork(() -> {
                    if (ctx.player() instanceof ServerPlayer player) net.scorchedskills.gun.FireModes.toggle(player);
                }));
        r.playToServer(Payloads.Reset.TYPE, Payloads.Reset.STREAM_CODEC,
                (p, ctx) -> ctx.enqueueWork(() -> handleReset(ctx)));
        r.playToServer(Payloads.SelectHand.TYPE, Payloads.SelectHand.STREAM_CODEC, (p, ctx) -> ctx.enqueueWork(() -> {
            if (ctx.player() instanceof ServerPlayer player) DualWield.selectHand(player, p.offHand());
        }));
        r.playToServer(Payloads.GunnerFire.TYPE, Payloads.GunnerFire.STREAM_CODEC, (p, ctx) -> ctx.enqueueWork(() -> {
            if (ctx.player().getVehicle() instanceof GunnerSeat seat) seat.setFiring(p.firing());
        }));
        r.playToServer(Payloads.ReloadOffHand.TYPE, Payloads.ReloadOffHand.STREAM_CODEC, (p, ctx) -> ctx.enqueueWork(() -> {
            if (ctx.player() instanceof ServerPlayer player) OffHandReload.start(player);
        }));
    }

    public static void syncTrees(ServerPlayer player) {
        PacketDistributor.sendToPlayer(player, new Payloads.SyncTrees(SkillTrees.SERVER.rawJson()));
    }

    public static void syncSkills(ServerPlayer player) {
        PacketDistributor.sendToPlayer(player, new Payloads.SyncSkills(PlayerSkills.get(player)));
        ActiveSkills.dropLostSkills(player);
        syncSlots(player);
    }

    public static void syncSlots(ServerPlayer player) {
        SkillSlots slots = SkillSlots.get(player);
        PacketDistributor.sendToPlayer(player, new Payloads.SyncSlots(slots.slots(), Map.copyOf(slots.readyAt())));
    }

    public static void sendAllyThreats(ServerPlayer player, List<Integer> ids) {
        PacketDistributor.sendToPlayer(player, new Payloads.AllyThreats(ids));
    }

    public static void sendStalkers(ServerPlayer player, List<Integer> ids) {
        PacketDistributor.sendToPlayer(player, new Payloads.Stalkers(ids));
    }

    public static void sendSetCharges(ServerPlayer player, List<Integer> amounts) {
        PacketDistributor.sendToPlayer(player, new Payloads.SyncSetCharges(amounts));
    }

    public static void sendMark(ServerPlayer player, int id) {
        PacketDistributor.sendToPlayer(player, new Payloads.Marked(id));
    }

    public static void sendDoubleJump() {
        PacketDistributor.sendToServer(new Payloads.DoubleJump());
    }

    public static void sendScopePower(ServerPlayer player, boolean on) {
        PacketDistributor.sendToPlayer(player, new Payloads.ScopePowered(on));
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
        } else if (node.active() != null) {
            SkillSlots.get(player).fillSlot(PlayerSkills.key(tree.id(), node.id()));
        }
        PlayerEvents.refreshAttributes(player);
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
        PlayerSkills.get(player).reset();
        PlayerEvents.refreshAttributes(player);
        syncSkills(player);
    }

    /** Client-side helpers that send requests. */
    public static void sendAllocate(SkillTree tree, SkillNode node) {
        PacketDistributor.sendToServer(new Payloads.Allocate(tree.id(), node.id()));
    }

    public static void sendReset() {
        PacketDistributor.sendToServer(new Payloads.Reset());
    }

    public static void sendUseSkill(int slot) {
        PacketDistributor.sendToServer(new Payloads.UseSkill(slot));
    }

    public static void sendUseArmorPower() {
        PacketDistributor.sendToServer(new Payloads.UseArmorPower());
    }

    public static void sendAssignSkill(int slot, String skill) {
        PacketDistributor.sendToServer(new Payloads.AssignSkill(slot, skill));
    }

    public static void sendGunnerFire(boolean firing) {
        PacketDistributor.sendToServer(new Payloads.GunnerFire(firing));
    }

    public static void sendToggleFireMode() {
        PacketDistributor.sendToServer(new Payloads.ToggleFireMode());
    }

}
