package net.scorchedskills.armor;

import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.scorchedskills.ScorchedSkills;
import net.scorchedskills.arcana.ActiveSkills;
import net.scorchedskills.arcana.Mana;
import net.scorchedskills.arcana.SkillSlots;
import net.scorchedskills.compat.CuriosCompat;
import net.scorchedskills.event.Movement;
import net.scorchedskills.gun.GunSpells;
import net.scorchedskills.network.ModNetwork;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Which set pieces a player wears, and the power of their chestplate. */
public final class ArmorSets {
    private static final List<EquipmentSlot> ARMOR = List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET);

    private ArmorSets() {}

    /** The parts of a set that a player wears. A second ring or trinket of the same set adds nothing. Works on both sides. */
    public static Set<SetPiece.Part> parts(Player player, ArmorSet set) {
        Set<SetPiece.Part> out = EnumSet.noneOf(SetPiece.Part.class);
        for (EquipmentSlot slot : ARMOR) count(player.getItemBySlot(slot), set, out);
        CuriosCompat.worn(player).forEach(stack -> count(stack, set, out));
        return out;
    }

    private static void count(ItemStack stack, ArmorSet set, Set<SetPiece.Part> out) {
        if (stack.getItem() instanceof SetPiece piece && piece.set() == set) out.add(piece.part());
    }

    /** Whether the player has the bonus that needs this many pieces. */
    public static boolean hasBonus(Player player, ArmorSet set, int pieces) {
        return parts(player, set).size() >= pieces;
    }

    /** How many bonuses of a set the player has. */
    public static int bonuses(Player player, ArmorSet set) {
        int worn = parts(player, set).size();
        return (int) Arrays.stream(ArmorSet.BONUSES).filter(pieces -> worn >= pieces).count();
    }

    /** The set whose power the player's chestplate gives, or null. */
    @Nullable
    public static ArmorSet power(Player player) {
        return player.getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof SetPiece piece && piece.part() == SetPiece.Part.CHESTPLATE ? piece.set() : null;
    }

    /** Uses the power of the chestplate and tells the player why if it can't be used. */
    public static void usePower(ServerPlayer player) {
        ArmorSet set = power(player);
        if (set == null) {
            player.displayClientMessage(Component.translatable("message.scorched_skills.no_armor_power"), true);
            return;
        }
        ActiveSkills.Result result = tryUsePower(player, set);
        if (result == ActiveSkills.Result.OK) {
            player.serverLevel().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1f, 1.2f);
            ModNetwork.syncSlots(player);
        } else {
            player.displayClientMessage(Component.translatable("message.scorched_skills.use." + result.name().toLowerCase(Locale.ROOT)), true);
        }
    }

    /** What the power costs this player now. Works on both sides. */
    public static int powerMana(Player player, ArmorSet set) {
        return set == ArmorSet.DRAGOON && Dragoon.isValveReady(player) ? 0 : set.powerMana();
    }

    public static ActiveSkills.Result tryUsePower(ServerPlayer player, ArmorSet set) {
        if (!player.isAlive() || player.isSpectator()) return ActiveSkills.Result.NO_EFFECT;
        if (set == ArmorSet.STORMRIDER && !Movement.isFree(player)) return ActiveSkills.Result.NO_EFFECT;
        if (set == ArmorSet.HEXSLINGER && GunSpells.spell(player.getMainHandItem()).isEmpty()) return ActiveSkills.Result.NO_EFFECT;
        SkillSlots cooldowns = SkillSlots.get(player);
        long now = player.level().getGameTime();
        if (cooldowns.onCooldown(set.powerKey(), now)) return ActiveSkills.Result.COOLDOWN;
        if (!player.isCreative() && !Mana.spend(player, powerMana(player, set))) return ActiveSkills.Result.NOT_ENOUGH_MANA;
        cooldowns.startCooldown(set.powerKey(), now, set.powerCooldown());
        switch (set) {
            case PALADIN -> Aegis.raise(player);
            case DRAGOON -> Dragoon.overpressure(player);
            case STORMRIDER -> Stormrider.dash(player);
            case FROST_WITCH -> FrostWitch.loadSnap(player);
            case PLAGUE_DOCTOR -> PlagueDoctor.release(player);
            case HEXSLINGER -> Hexslinger.speak(player);
        }
        return ActiveSkills.Result.OK;
    }

    /** Gives, changes or takes a bonus to an attribute, and does nothing if it is as wanted already. It is never saved. */
    static void setBonus(Player player, Holder<Attribute> attribute, String name, double amount, AttributeModifier.Operation operation, boolean wanted) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance == null) return;
        var id = ScorchedSkills.id("armor_set/" + name);
        AttributeModifier now = instance.getModifier(id);
        if (wanted ? now != null && now.amount() == amount : now == null) return;
        if (wanted) instance.addOrUpdateTransientModifier(new AttributeModifier(id, amount, operation));
        else instance.removeModifier(id);
    }
}
