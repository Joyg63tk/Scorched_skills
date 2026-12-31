package net.scorchedskills.armor;

import com.hollingsworth.arsnouveau.api.perk.ITickablePerk;
import com.hollingsworth.arsnouveau.api.perk.PerkAttributes;
import com.hollingsworth.arsnouveau.api.perk.PerkInstance;
import com.hollingsworth.arsnouveau.api.util.PerkUtil;
import com.hollingsworth.arsnouveau.common.items.data.ArmorPerkHolder;
import com.hollingsworth.arsnouveau.common.perk.RepairingPerk;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.level.Level;
import net.scorchedskills.ScorchedSkills;
import net.scorchedskills.client.SetArmorRenderer;
import net.scorchedskills.compat.ScorchedGunsCompat;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.animatable.client.GeoRenderProvider;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.List;
import java.util.function.Consumer;

/**
 * One of a set's four armor pieces. Like Ars Nouveau's own armor it raises the wearer's mana and holds a thread.
 * What the piece does besides is in the class of its set.
 */
public class SetArmorItem extends ArmorItem implements SetPiece, GeoItem {
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
    private static final double MAX_MANA = 25, MANA_REGEN = 1;

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final ArmorSet set;

    public SetArmorItem(ArmorSet set, Holder<ArmorMaterial> material, Type type, Properties properties) {
        super(material, type, properties);
        this.set = set;
    }

    @Override
    public ArmorSet set() {
        return set;
    }

    @Override
    public Part part() {
        return switch (type) {
            case HELMET -> Part.HELMET;
            case LEGGINGS -> Part.LEGGINGS;
            case BOOTS -> Part.BOOTS;
            default -> Part.CHESTPLATE;
        };
    }

    @Override
    public ItemAttributeModifiers getDefaultAttributeModifiers(ItemStack stack) {
        ItemAttributeModifiers out = super.getDefaultAttributeModifiers(stack);
        EquipmentSlotGroup slot = EquipmentSlotGroup.bySlot(type.getSlot());
        ArmorPerkHolder threads = PerkUtil.getPerkHolder(stack);
        if (threads != null) {
            for (PerkInstance thread : threads.getPerkInstances(stack)) {
                out = thread.getPerk().applyAttributeModifiers(out, stack, thread.getSlot().value(), slot);
            }
        }
        // One id per slot: modifiers of the same attribute with the same id would replace each other.
        String name = "armor_mana_" + type.getName();
        return out.withModifierAdded(PerkAttributes.MAX_MANA, new AttributeModifier(ScorchedSkills.id(name), MAX_MANA, AttributeModifier.Operation.ADD_VALUE), slot)
                .withModifierAdded(PerkAttributes.MANA_REGEN_BONUS, new AttributeModifier(ScorchedSkills.id(name), MANA_REGEN, AttributeModifier.Operation.ADD_VALUE), slot);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity holder, int slot, boolean selected) {
        super.inventoryTick(stack, level, holder, slot, selected);
        if (level.isClientSide) return;
        if (holder instanceof ServerPlayer player) returnModules(stack, player);
        if (!(holder instanceof LivingEntity living)) return;
        RepairingPerk.attemptRepair(stack, living);
        ArmorPerkHolder threads = PerkUtil.getPerkHolder(stack);
        if (threads == null || living.getItemBySlot(type.getSlot()) != stack) return;
        for (PerkInstance thread : threads.getPerkInstances(stack)) {
            if (thread.getPerk() instanceof ITickablePerk ticking) ticking.tick(stack, level, living, thread);
        }
    }

    /**
     * The recipe keeps what is stored on the ExoSuit piece, for its enchantments and name. Its modules come along that way,
     * and the first player to hold the new piece gets them back.
     */
    public static void returnModules(ItemStack stack, ServerPlayer player) {
        for (ItemStack module : ScorchedGunsCompat.takeExoSuitModules(stack)) player.getInventory().placeItemBackInInventory(module);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, context, lines, flag);
        ArmorPerkHolder threads = PerkUtil.getPerkHolder(stack);
        if (threads != null) threads.appendPerkTooltip(lines, stack);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, 0, state -> state.setAndContinue(IDLE)));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }

    @Override
    public void createGeoRenderer(Consumer<GeoRenderProvider> consumer) {
        consumer.accept(SetArmorRenderer.provider(set));
    }
}
