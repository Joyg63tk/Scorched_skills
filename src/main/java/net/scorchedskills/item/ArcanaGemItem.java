package net.scorchedskills.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.scorchedskills.SkillsConfig;
import net.scorchedskills.arcana.PlayerArcana;
import net.scorchedskills.network.ModNetwork;

import java.util.List;

/** Crystallized Arcana: using one restores Arcana. */
public class ArcanaGemItem extends Item {
    private static final int COOLDOWN = 20;

    public ArcanaGemItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!(player instanceof ServerPlayer p)) return InteractionResultHolder.consume(stack);
        if (PlayerArcana.get(p).add(p, SkillsConfig.ARCANA_PER_GEM.get()) <= 0) {
            p.displayClientMessage(Component.translatable("message.scorched_skills.arcana_full"), true);
            return InteractionResultHolder.fail(stack);
        }
        level.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 1f, 1f);
        p.getCooldowns().addCooldown(this, COOLDOWN);
        stack.consume(1, p);
        ModNetwork.syncArcana(p);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        // The amount is a server setting, unknown until a world is open.
        if (SkillsConfig.SPEC.isLoaded()) {
            lines.add(Component.translatable("item.scorched_skills.arcana_gem.desc", SkillsConfig.ARCANA_PER_GEM.get()).withStyle(ChatFormatting.GRAY));
        }
    }
}
