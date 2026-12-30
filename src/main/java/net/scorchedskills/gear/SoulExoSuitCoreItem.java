package net.scorchedskills.gear;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.scorchedskills.ScorchedSkills;
import net.scorchedskills.SkillsConfig;
import net.scorchedskills.arcana.Mana;
import net.scorchedskills.compat.ScorchedGunsCompat;

import java.util.List;

/**
 * A power core for Scorched Guns' ExoSuit that never needs charging: it holds little energy, and while the suit
 * is worn it turns the wearer's mana into more. The suit's modules use that energy as from any other core.
 */
@EventBusSubscriber(modid = ScorchedSkills.MODID)
public class SoulExoSuitCoreItem extends Item {
    /** Five seconds of flight, so that a jetpack doesn't stop the moment the mana does. */
    public static final int CAPACITY = 400;
    /** Most energy made at once. The jetpack uses 80 in that time. */
    private static final int PER_SECOND = 160;

    public SoulExoSuitCoreItem(Properties properties) {
        super(properties);
    }

    static void registerCapability(RegisterCapabilitiesEvent event) {
        event.registerItem(Capabilities.EnergyStorage.ITEM, (stack, context) -> ScorchedGunsCompat.exoSuitEnergy(stack, CAPACITY), GearContent.SOUL_EXO_SUIT_CORE);
    }

    @SubscribeEvent
    public static void afterTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && player.tickCount % 20 == 0) charge(player);
    }

    /** One second of charging the core in the suit that the player wears, if it is this one. */
    public static void charge(Player player) {
        ScorchedGunsCompat.changeExoSuitCore(player, core -> {
            if (!(core.getItem() instanceof SoulExoSuitCoreItem)) return false;
            IEnergyStorage energy = core.getCapability(Capabilities.EnergyStorage.ITEM);
            if (energy == null) return false;
            double perMana = SkillsConfig.EXO_SUIT_ENERGY_PER_MANA.get();
            int wanted = Math.min(PER_SECOND, energy.getMaxEnergyStored() - energy.getEnergyStored());
            if (!player.hasInfiniteMaterials()) wanted = Math.min(wanted, (int) (Mana.amount(player) * perMana));
            if (wanted <= 0 || !player.hasInfiniteMaterials() && !Mana.spend(player, (float) (wanted / perMana))) return false;
            energy.receiveEnergy(wanted, false);
            return true;
        });
    }

    private static float charged(ItemStack stack) {
        IEnergyStorage energy = stack.getCapability(Capabilities.EnergyStorage.ITEM);
        return energy == null ? 0 : (float) energy.getEnergyStored() / energy.getMaxEnergyStored();
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return true;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.round(13 * charged(stack));
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return 0xBE6EFF;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, context, lines, flag);
        lines.add(Component.translatable(getDescriptionId() + ".desc", Mth.floor(SkillsConfig.EXO_SUIT_ENERGY_PER_MANA.get())).withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("tooltip.scorched_skills.exo_suit_energy", Math.round(CAPACITY * charged(stack)), CAPACITY).withStyle(ChatFormatting.AQUA));
    }
}
