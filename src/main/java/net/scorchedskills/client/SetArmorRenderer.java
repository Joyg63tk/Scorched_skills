package net.scorchedskills.client;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.scorchedskills.armor.ArmorSet;
import net.scorchedskills.armor.SetArmorItem;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.client.GeoRenderProvider;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoArmorRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

/** Draws the armor pieces of a set. One model and texture, made by tools/armor_models.py, holds all four. */
public final class SetArmorRenderer extends GeoArmorRenderer<SetArmorItem> {
    private SetArmorRenderer(ArmorSet set) {
        super(new Model(set));
        addRenderLayer(new AutoGlowingGeoLayer<>(this));
    }

    public static GeoRenderProvider provider(ArmorSet set) {
        return new GeoRenderProvider() {
            @Nullable
            private SetArmorRenderer renderer;

            @Override
            public <T extends LivingEntity> HumanoidModel<?> getGeoArmorRenderer(@Nullable T wearer, ItemStack stack, @Nullable EquipmentSlot slot, @Nullable HumanoidModel<T> original) {
                if (renderer == null) renderer = new SetArmorRenderer(set);
                return renderer;
            }
        };
    }

    private static final class Model extends GeoModel<SetArmorItem> {
        private final ResourceLocation model, texture, animation;

        Model(ArmorSet set) {
            model = set.asset("geo/armor/%.geo.json");
            texture = set.asset("textures/armor/%.png");
            animation = set.asset("animations/armor/%.animation.json");
        }

        @Override
        public ResourceLocation getModelResource(SetArmorItem item) {
            return model;
        }

        @Override
        public ResourceLocation getTextureResource(SetArmorItem item) {
            return texture;
        }

        /** There is none, and it is never looked up, since the pieces have no animation controllers. */
        @Override
        public ResourceLocation getAnimationResource(SetArmorItem item) {
            return animation;
        }
    }
}
