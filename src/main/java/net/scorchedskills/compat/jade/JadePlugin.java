package net.scorchedskills.compat.jade;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.scorchedskills.worldtier.MobTrait;
import net.scorchedskills.worldtier.TraitView;
import net.minecraft.ChatFormatting;
import net.scorchedskills.ScorchedSkills;
import net.scorchedskills.element.BuildupView;
import snownee.jade.api.EntityAccessor;
import snownee.jade.api.IEntityComponentProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;
import snownee.jade.api.config.IPluginConfig;
import snownee.jade.api.ui.BoxStyle;
import snownee.jade.api.ui.IElementHelper;

/** Shows a bar for each status that builds up on the creature the player looks at. Jade finds and loads this class itself. */
@WailaPlugin
public final class JadePlugin implements IWailaPlugin {
    @Override
    public void registerClient(IWailaClientRegistration registration) {
        registration.registerEntityComponent(Traits.INSTANCE, Mob.class);
        registration.registerEntityComponent(StatusBars.INSTANCE, LivingEntity.class);
    }

    /** The traits in one line, and with Jade's key for details what each one does. */
    private enum Traits implements IEntityComponentProvider {
        INSTANCE;

        private static final ResourceLocation ID = ScorchedSkills.id("mob_traits");

        @Override
        public void appendTooltip(ITooltip tooltip, EntityAccessor accessor, IPluginConfig config) {
            TraitView view = TraitView.of(accessor.getEntity());
            if (view.traits().isEmpty()) return;
            if (!accessor.showDetails()) {
                tooltip.add(view.line());
                return;
            }
            for (MobTrait trait : view.traits()) {
                tooltip.add(view.label(trait));
                tooltip.add(trait.description().copy().withStyle(ChatFormatting.GRAY));
            }
        }

        @Override
        public ResourceLocation getUid() {
            return ID;
        }
    }

    /** Can be turned off in Jade's own settings, under its id. */
    private enum StatusBars implements IEntityComponentProvider {
        INSTANCE;

        private static final ResourceLocation ID = ScorchedSkills.id("status_buildup");

        @Override
        public void appendTooltip(ITooltip tooltip, EntityAccessor accessor, IPluginConfig config) {
            IElementHelper helper = IElementHelper.get();
            for (BuildupView.Bar bar : BuildupView.of(accessor.getEntity())) {
                Component text = Component.translatable("gui.scorched_skills.buildup", bar.element().displayName(), Math.round(bar.fill() * 100));
                // With a tag, Jade moves the bar smoothly to a new value.
                tooltip.add(helper.progress(bar.fill(), text, helper.progressStyle().color(dark(bar.element().color())).textColor(-1), BoxStyle.getNestedBox(), true)
                        .tag(ID.withSuffix("/" + bar.element().id())));
            }
        }

        /** Dark enough for Jade's light text, which also has to be read where the bar is empty. */
        private static int dark(int rgb) {
            return FastColor.ARGB32.color((rgb >> 16 & 255) * 5 / 9, (rgb >> 8 & 255) * 5 / 9, (rgb & 255) * 5 / 9);
        }

        @Override
        public ResourceLocation getUid() {
            return ID;
        }
    }
}
