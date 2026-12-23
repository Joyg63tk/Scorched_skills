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

    /** Client to server: refund all points (costs vanilla XP levels per config). */
    public record Reset() implements CustomPacketPayload {
        public static final Type<Reset> TYPE = new Type<>(ScorchedSkills.id("reset"));
        public static final StreamCodec<ByteBuf, Reset> STREAM_CODEC = StreamCodec.unit(new Reset());

        @Override
        public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }
}
