package net.scorchedskills.arcana;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.scorchedskills.compat.ScorchedGunsCompat;
import net.scorchedskills.core.SoulCoreBlockEntity;
import net.scorchedskills.event.Marks;
import net.scorchedskills.event.Movement;
import net.scorchedskills.event.SoulTether;
import net.scorchedskills.event.Strikes;
import net.scorchedskills.event.Triggers;
import net.scorchedskills.gadget.BoilerPlate;
import net.scorchedskills.gadget.ClockworkSentry;
import net.scorchedskills.gadget.SatchelCharge;
import net.scorchedskills.gadget.TinDouble;
import net.scorchedskills.gun.HammerFan;
import net.scorchedskills.keyword.Keywords;
import net.scorchedskills.network.ModNetwork;
import net.scorchedskills.player.PlayerSkills;
import net.scorchedskills.skill.EffectType;
import net.scorchedskills.skill.SkillEffect;
import net.scorchedskills.skill.SkillNode;
import net.scorchedskills.skill.SkillTree;
import net.scorchedskills.skill.SkillTrees;
import net.scorchedskills.skill.Trigger;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Using active talents from the skill slots. Server side, except for {@link #node}. */
public final class ActiveSkills {
    public enum Result { OK, EMPTY_SLOT, COOLDOWN, NOT_ENOUGH_ARCANA, NO_EFFECT }

    private ActiveSkills() {}

    /** The active talent with this "tree_id#node_id" key, or null. */
    @Nullable
    public static SkillNode node(SkillTrees trees, String key) {
        int hash = key.indexOf('#');
        ResourceLocation id = hash < 0 ? null : ResourceLocation.tryParse(key.substring(0, hash));
        SkillTree tree = id == null ? null : trees.get(id);
        SkillNode node = tree == null ? null : tree.node(key.substring(hash + 1));
        return node == null || node.active() == null ? null : node;
    }

    private static int rank(Player player, String key) {
        return PlayerSkills.get(player).ranks().getOrDefault(key, 0);
    }

    /** Empties slots whose talent the player no longer has, such as after a reset. */
    public static void dropLostSkills(Player player) {
        PlayerArcana arcana = PlayerArcana.get(player);
        for (String key : arcana.slots()) {
            if (!key.isEmpty() && (rank(player, key) <= 0 || node(SkillTrees.SERVER, key) == null)) arcana.clear(key);
        }
    }

    /** Puts a learned active talent in a slot; an empty key clears it. Returns false if the player can't use that talent. */
    public static boolean assign(Player player, int slot, String key) {
        if (!key.isEmpty() && (rank(player, key) <= 0 || node(SkillTrees.SERVER, key) == null)) return false;
        PlayerArcana.get(player).setSlot(slot, key);
        return true;
    }

    /** Uses the talent in a slot and tells the player why if it can't be used. */
    public static void use(ServerPlayer player, int slot) {
        Result result = tryUse(player, slot);
        if (result == Result.OK) {
            player.serverLevel().playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1f, 1.2f);
            ModNetwork.syncArcana(player);
        } else {
            player.displayClientMessage(Component.translatable("message.scorched_skills.use."
                    + result.name().toLowerCase(Locale.ROOT)), true);
        }
    }

    public static Result tryUse(ServerPlayer player, int slot) {
        PlayerArcana arcana = PlayerArcana.get(player);
        String key = arcana.slot(slot);
        SkillNode node = key.isEmpty() ? null : node(SkillTrees.SERVER, key);
        int rank = node == null ? 0 : rank(player, key);
        if (rank <= 0) return Result.EMPTY_SLOT;
        if (!player.isAlive() || player.isSpectator()) return Result.NO_EFFECT;
        // The second press sets off a charge that is already in place, for free.
        if (node.effects().stream().anyMatch(e -> e.type() == EffectType.SATCHEL) && SatchelCharge.detonate(player)) return Result.OK;
        long now = player.level().getGameTime();
        if (arcana.onCooldown(key, now)) return Result.COOLDOWN;

        ItemStack held = player.getMainHandItem();
        List<PlayerSkills.ActiveEffect> all = PlayerSkills.get(player).activeEffects(SkillTrees.SERVER);
        Set<String> keywords = ScorchedGunsCompat.isGun(held) ? Keywords.forHeld(player, held, all) : Set.of();
        // Nothing is spent when it would do nothing, such as a gun talent without a gun in hand.
        if (node.effects().stream().noneMatch(e -> wouldWork(player, e, held, keywords))) return Result.NO_EFFECT;
        if (!player.isCreative() && !arcana.spend(player, node.active().arcana())) return Result.NOT_ENOUGH_ARCANA;

        arcana.startCooldown(key, now, node.active().cooldown());
        List<PlayerSkills.ActiveEffect> own = node.effects().stream().map(e -> new PlayerSkills.ActiveEffect(e, rank)).toList();
        Triggers.fire(Trigger.ON_USE, player, keywords, null, held, own, player.getRandom());
        return Result.OK;
    }

    private static boolean wouldWork(ServerPlayer player, SkillEffect e, ItemStack held, Set<String> keywords) {
        if (e.trigger() != Trigger.ON_USE) return false;
        if (e.target().equals("hotbar")) return true;
        return e.condition().test(keywords) && switch (e.type()) {
            case LOAD_AMMO -> ScorchedGunsCompat.hasRoom(held);
            case MARK -> Marks.lookedAt(player, e.range()) != null;
            case LAUNCH, CHARGE -> Movement.isFree(player);
            case BLINK -> Movement.isFree(player) && Movement.blinkSpot(player, e.range()) != null;
            case FAN -> HammerFan.canStart(player, e.range());
            case STRIKE -> Strikes.aimedAt(player, e.range()) != null;
            case SENTRY -> ClockworkSentry.spot(player) != null;
            case WALL -> BoilerPlate.spot(player) != null;
            case SATCHEL -> SatchelCharge.spot(player, e.range()) != null;
            case SALVO -> !Triggers.enemiesInView(player, e.range()).isEmpty();
            case TETHER -> !SoulTether.targets(player, e).isEmpty();
            case CORE_SURGE -> SoulCoreBlockEntity.linkedTo(player) != null;
            case DECOY -> TinDouble.spot(player) != null;
            default -> true;
        };
    }
}
