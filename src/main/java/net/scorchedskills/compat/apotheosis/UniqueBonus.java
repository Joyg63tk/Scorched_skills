package net.scorchedskills.compat.apotheosis;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.shadowsoffire.apotheosis.affix.Affix;
import dev.shadowsoffire.apotheosis.event.CanSocketGemEvent;
import dev.shadowsoffire.apotheosis.loot.LootCategory;
import dev.shadowsoffire.apotheosis.socket.SocketHelper;
import dev.shadowsoffire.apotheosis.socket.gem.Gem;
import dev.shadowsoffire.apotheosis.socket.gem.GemClass;
import dev.shadowsoffire.apotheosis.socket.gem.GemInstance;
import dev.shadowsoffire.apotheosis.socket.gem.GemItem;
import dev.shadowsoffire.apotheosis.socket.gem.GemView;
import dev.shadowsoffire.apotheosis.socket.gem.Purity;
import dev.shadowsoffire.apotheosis.socket.gem.bonus.GemBonus;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.util.AttributeTooltipContext;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.scorchedskills.compat.ScorchedGunsCompat;
import net.scorchedskills.gem.GemEffect;

import java.util.Map;

/** One of the unique effects on a gem, stronger with its purity. UniqueEffects and those who ask GemEffect carry them out. */
public final class UniqueBonus extends GemBonus {
    public static final Codec<UniqueBonus> CODEC = RecordCodecBuilder.create(i -> i.group(
            gemClass(),
            GemEffect.CODEC.fieldOf("effect").forGetter(b -> b.effect),
            Codec.intRange(1, 3).fieldOf("tier").forGetter(b -> b.tier),
            Purity.mapCodec(Codec.floatRange(0.001f, 1000f)).fieldOf("values").forGetter(b -> b.values)
    ).apply(i, UniqueBonus::new));

    private final GemEffect effect;
    /** How strong the effect is, combos included, and so how rare: 1 is the strongest. Only shown here; the loot tables make it so. */
    private final int tier;
    private final Map<Purity, Float> values;

    public UniqueBonus(GemClass gemClass, GemEffect effect, int tier, Map<Purity, Float> values) {
        super(gemClass);
        this.effect = effect;
        this.tier = tier;
        this.values = values;
    }

    /** What the gems in an item have of this effect, or 0. */
    static float of(ItemStack stack, GemEffect effect) {
        float best = 0;
        for (GemInstance inst : SocketHelper.getGems(stack)) {
            if (inst.isValid() && inst.getBonus().orElse(null) instanceof UniqueBonus bonus && bonus.effect == effect) {
                best = Math.max(best, bonus.values.get(inst.purity()));
            }
        }
        return best;
    }

    /** The tier of a unique gem, or 0 for anything else. */
    public static int tier(ItemStack stack) {
        Gem gem = GemItem.getGem(stack).getOptional().orElse(null);
        return gem == null ? 0 : gem.getBonuses().stream().mapToInt(b -> b instanceof UniqueBonus unique ? unique.tier : 0).max().orElse(0);
    }

    /** Under the name of the gem. */
    static void addTier(ItemTooltipEvent event) {
        int tier = tier(event.getItemStack());
        if (tier == 0 || event.getToolTip().isEmpty()) return;
        ChatFormatting color = tier == 1 ? ChatFormatting.GOLD : tier == 2 ? ChatFormatting.LIGHT_PURPLE : ChatFormatting.AQUA;
        event.getToolTip().add(1, Component.translatable("tooltip.scorched_skills.unique_tier", tier).withStyle(color));
    }

    private boolean worksOn(ItemStack stack) {
        return switch (effect) {
            case GLASS_CHAMBER -> ScorchedGunsCompat.baseMagazineSize(stack) >= BloodedAffix.LEAST_ROUNDS && !ScorchedGunsCompat.runsOnCharge(stack);
            case BLOOD_PRICE -> ScorchedGunsCompat.baseMagazineSize(stack) > 0 && !ScorchedGunsCompat.runsOnCharge(stack);
            default -> true;
        };
    }

    /** Guns without a magazine, or with a very small one, have no use for some effects. Keeps the gem from being wasted on them. */
    static void refuseUseless(CanSocketGemEvent event) {
        Gem gem = GemItem.getGem(event.getInputGem()).getOptional().orElse(null);
        if (gem != null && gem.getBonus(LootCategory.forItem(event.getInputStack())) instanceof UniqueBonus bonus && !bonus.worksOn(event.getInputStack())) {
            event.setCanceled(true);
        }
    }

    @Override
    public boolean supports(Purity purity) {
        return values.containsKey(purity);
    }

    @Override
    public Component getSocketBonusTooltip(GemView gem, AttributeTooltipContext ctx) {
        float value = values.get(gem.purity());
        String shown = effect.isPercent() ? Affix.fmt(Math.round(value * 100)) + "%" : Affix.fmt(value);
        return Component.translatable("bonus.scorched_skills." + effect.getSerializedName(), shown).withStyle(ChatFormatting.YELLOW);
    }

    @Override
    public Codec<? extends GemBonus> getCodec() {
        return CODEC;
    }
}
