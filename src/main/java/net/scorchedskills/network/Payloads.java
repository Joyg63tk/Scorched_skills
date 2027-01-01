package net.scorchedskills.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.scorchedskills.ScorchedSkills;
import net.scorchedskills.enchant.HeldBonus;
import net.scorchedskills.player.PlayerSkills;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class Payloads {
    private Payloads() {}

    /** Server to client: every tree's JSON, parsed again on the client. */
    public record SyncTrees(Map<String, String> trees) implements CustomPacketPayload {
        public static final Type<SyncTrees> TYPE = new Type<>(ScorchedSkills.id("sync_trees"));
        public static final StreamCodec<ByteBuf, SyncTrees> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.<ByteBuf, String, String, Map<String, String>>map(HashMap::new, ByteBufCodecs.stringUtf8(1024), ByteBufCodecs.stringUtf8(1 << 20)),
                SyncTrees::trees,
                SyncTrees::new);

        @Override
        public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** Server to client: the player's own skill data. */
    public record SyncSkills(PlayerSkills skills) implements CustomPacketPayload {
        public static final Type<SyncSkills> TYPE = new Type<>(ScorchedSkills.id("sync_skills"));
        public static final StreamCodec<ByteBuf, SyncSkills> STREAM_CODEC =
                PlayerSkills.STREAM_CODEC.map(SyncSkills::new, SyncSkills::skills);

        @Override
        public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** Server to client: talent enchantment levels on the gun the player is holding. */
    public record SyncEnchantBonus(HeldBonus bonus) implements CustomPacketPayload {
        public static final Type<SyncEnchantBonus> TYPE = new Type<>(ScorchedSkills.id("sync_enchant_bonus"));
        public static final StreamCodec<ByteBuf, SyncEnchantBonus> STREAM_CODEC =
                HeldBonus.STREAM_CODEC.map(SyncEnchantBonus::new, SyncEnchantBonus::bonus);

        @Override
        public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** Client to server: spend points on one rank of a node. */
    public record Allocate(ResourceLocation tree, String node) implements CustomPacketPayload {
        public static final Type<Allocate> TYPE = new Type<>(ScorchedSkills.id("allocate"));
        public static final StreamCodec<ByteBuf, Allocate> STREAM_CODEC = StreamCodec.composite(
                ResourceLocation.STREAM_CODEC, Allocate::tree,
                ByteBufCodecs.stringUtf8(256), Allocate::node,
                Allocate::new);

        @Override
        public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** Client to server: the fire mode switch key was pressed. */
    public record ToggleFireMode() implements CustomPacketPayload {
        public static final Type<ToggleFireMode> TYPE = new Type<>(ScorchedSkills.id("toggle_fire_mode"));
        public static final StreamCodec<ByteBuf, ToggleFireMode> STREAM_CODEC = StreamCodec.unit(new ToggleFireMode());

        @Override
        public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** Client to server: which hand the next shot comes from while dual wielding. Sent just before the shot. */
    public record SelectHand(boolean offHand) implements CustomPacketPayload {
        public static final Type<SelectHand> TYPE = new Type<>(ScorchedSkills.id("select_hand"));
        public static final StreamCodec<ByteBuf, SelectHand> STREAM_CODEC =
                ByteBufCodecs.BOOL.map(SelectHand::new, SelectHand::offHand);

        @Override
        public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** Client to server: reload the off-hand gun while dual wielding. */
    public record ReloadOffHand() implements CustomPacketPayload {
        public static final Type<ReloadOffHand> TYPE = new Type<>(ScorchedSkills.id("reload_off_hand"));
        public static final StreamCodec<ByteBuf, ReloadOffHand> STREAM_CODEC = StreamCodec.unit(new ReloadOffHand());

        @Override
        public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** Server to client: the off-hand reload started or ended. */
    public record OffHandReloading(boolean reloading) implements CustomPacketPayload {
        public static final Type<OffHandReloading> TYPE = new Type<>(ScorchedSkills.id("off_hand_reloading"));
        public static final StreamCodec<ByteBuf, OffHandReloading> STREAM_CODEC =
                ByteBufCodecs.BOOL.map(OffHandReloading::new, OffHandReloading::reloading);

        @Override
        public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** Client to server: someone at a Fire Control pressed or let go of the trigger. */
    public record GunnerFire(boolean firing) implements CustomPacketPayload {
        public static final Type<GunnerFire> TYPE = new Type<>(ScorchedSkills.id("gunner_fire"));
        public static final StreamCodec<ByteBuf, GunnerFire> STREAM_CODEC =
                ByteBufCodecs.BOOL.map(GunnerFire::new, GunnerFire::firing);

        @Override
        public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** Client to server: refund all points (costs vanilla XP levels per config). */
    public record Reset() implements CustomPacketPayload {
        public static final Type<Reset> TYPE = new Type<>(ScorchedSkills.id("reset"));
        public static final StreamCodec<ByteBuf, Reset> STREAM_CODEC = StreamCodec.unit(new Reset());

        @Override
        public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** Server to client: the player's Arcana, the talents in their skill slots, and the game time each cooldown ends. */
    public record SyncSlots(List<String> slots, Map<String, Long> readyAt) implements CustomPacketPayload {
        public static final Type<SyncSlots> TYPE = new Type<>(ScorchedSkills.id("sync_slots"));
        public static final StreamCodec<ByteBuf, SyncSlots> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.stringUtf8(512).apply(ByteBufCodecs.list()), SyncSlots::slots,
                ByteBufCodecs.<ByteBuf, String, Long, Map<String, Long>>map(HashMap::new, ByteBufCodecs.stringUtf8(512), ByteBufCodecs.VAR_LONG), SyncSlots::readyAt,
                SyncSlots::new);

        @Override
        public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** Server to client: whether the vision scope the player aims through gets its mana. */
    public record ScopePowered(boolean on) implements CustomPacketPayload {
        public static final Type<ScopePowered> TYPE = new Type<>(ScorchedSkills.id("scope_powered"));
        public static final StreamCodec<ByteBuf, ScopePowered> STREAM_CODEC = ByteBufCodecs.BOOL.map(ScopePowered::new, ScopePowered::on);

        @Override
        public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** Client to server: the key for the power of the worn chestplate was pressed. */
    public record UseArmorPower() implements CustomPacketPayload {
        public static final Type<UseArmorPower> TYPE = new Type<>(ScorchedSkills.id("use_armor_power"));
        public static final StreamCodec<ByteBuf, UseArmorPower> STREAM_CODEC = StreamCodec.unit(new UseArmorPower());

        @Override
        public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** Server to client: the ids of the enemies that the player's helmet outlines. */
    public record AllyThreats(List<Integer> ids) implements CustomPacketPayload {
        public static final Type<AllyThreats> TYPE = new Type<>(ScorchedSkills.id("ally_threats"));
        public static final StreamCodec<ByteBuf, AllyThreats> STREAM_CODEC =
                ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list()).map(AllyThreats::new, AllyThreats::ids);

        @Override
        public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** Server to client: the ids of the mobs that are after the player. */
    public record Stalkers(List<Integer> ids) implements CustomPacketPayload {
        public static final Type<Stalkers> TYPE = new Type<>(ScorchedSkills.id("stalkers"));
        public static final StreamCodec<ByteBuf, Stalkers> STREAM_CODEC =
                ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list()).map(Stalkers::new, Stalkers::ids);

        @Override
        public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** Server to client: what the player's set bonuses have stored up. */
    public record SyncSetCharges(List<Integer> amounts) implements CustomPacketPayload {
        public static final Type<SyncSetCharges> TYPE = new Type<>(ScorchedSkills.id("sync_set_charges"));
        public static final StreamCodec<ByteBuf, SyncSetCharges> STREAM_CODEC =
                ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list()).map(SyncSetCharges::new, SyncSetCharges::amounts);

        @Override
        public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** Server to client: the id of the enemy that the Rime Skull has marked, or -1. */
    public record Marked(int id) implements CustomPacketPayload {
        public static final Type<Marked> TYPE = new Type<>(ScorchedSkills.id("marked"));
        public static final StreamCodec<ByteBuf, Marked> STREAM_CODEC = ByteBufCodecs.INT.map(Marked::new, Marked::id);

        @Override
        public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** Client to server: the player jumped in the air with Spring Geta. */
    public record DoubleJump() implements CustomPacketPayload {
        public static final Type<DoubleJump> TYPE = new Type<>(ScorchedSkills.id("double_jump"));
        public static final StreamCodec<ByteBuf, DoubleJump> STREAM_CODEC = StreamCodec.unit(new DoubleJump());

        @Override
        public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** Server to client: how close a creature is to each status, 0 to 100, in the order of Element. */
    public record SyncBuildup(int entity, byte[] percentages) implements CustomPacketPayload {
        public static final Type<SyncBuildup> TYPE = new Type<>(ScorchedSkills.id("sync_buildup"));
        public static final StreamCodec<ByteBuf, SyncBuildup> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, SyncBuildup::entity,
                ByteBufCodecs.byteArray(64), SyncBuildup::percentages,
                SyncBuildup::new);

        @Override
        public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** Server to client: the traits of a mob, one bit each in the order of MobTrait, and how much of its shield is left in percent. */
    public record SyncTraits(int entity, int traits, int shield) implements CustomPacketPayload {
        public static final Type<SyncTraits> TYPE = new Type<>(ScorchedSkills.id("sync_traits"));
        public static final StreamCodec<ByteBuf, SyncTraits> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, SyncTraits::entity,
                ByteBufCodecs.VAR_INT, SyncTraits::traits,
                ByteBufCodecs.VAR_INT, SyncTraits::shield,
                SyncTraits::new);

        @Override
        public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** Client to server: a skill slot key was pressed. */
    public record UseSkill(int slot) implements CustomPacketPayload {
        public static final Type<UseSkill> TYPE = new Type<>(ScorchedSkills.id("use_skill"));
        public static final StreamCodec<ByteBuf, UseSkill> STREAM_CODEC = ByteBufCodecs.VAR_INT.map(UseSkill::new, UseSkill::slot);

        @Override
        public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** Client to server: put a talent ("tree_id#node_id") in a skill slot, or empty the slot with "". */
    public record AssignSkill(int slot, String skill) implements CustomPacketPayload {
        public static final Type<AssignSkill> TYPE = new Type<>(ScorchedSkills.id("assign_skill"));
        public static final StreamCodec<ByteBuf, AssignSkill> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, AssignSkill::slot,
                ByteBufCodecs.stringUtf8(512), AssignSkill::skill,
                AssignSkill::new);

        @Override
        public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }
}
