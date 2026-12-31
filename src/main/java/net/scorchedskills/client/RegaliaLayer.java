package net.scorchedskills.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoObjectRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

/** Draws the {@link Regalia} of a player: a back piece for each set with a bonus, and the headpiece of a whole set. */
final class RegaliaLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    private final Renderer renderer = new Renderer();

    RegaliaLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player, float limbSwing, float limbSwingAmount,
                       float partialTick, float age, float yaw, float pitch) {
        if (player.isInvisible() || player.isSpectator()) return;
        Regalia.Worn worn = Regalia.of(player);
        for (Regalia back : worn.backs()) draw(back, getParentModel().body, pose, buffers, light, partialTick);
        for (Regalia head : worn.heads()) draw(head, getParentModel().head, pose, buffers, light, partialTick);
    }

    private void draw(Regalia regalia, ModelPart part, PoseStack pose, MultiBufferSource buffers, int light, float partialTick) {
        if (!regalia.shows()) return;
        pose.pushPose();
        part.translateAndRotate(pose);
        // From the player's model, upside down with the neck at 0, to one that stands on the ground.
        pose.translate(0, 1.5f, 0);
        pose.scale(-1, -1, 1);
        renderer.render(pose, regalia, buffers, null, null, light, partialTick);
        pose.popPose();
    }

    private static final class Renderer extends GeoObjectRenderer<Regalia> {
        Renderer() {
            super(new Model());
            addRenderLayer(new AutoGlowingGeoLayer<>(this));
        }

        /** Without moving it to the middle of a block. Shows the parts that the player has earned. */
        @Override
        public void preRender(PoseStack pose, Regalia regalia, BakedGeoModel model, MultiBufferSource buffers, VertexConsumer buffer, boolean again, float partialTick,
                              int light, int overlay, int color) {
            objectRenderTranslations = new Matrix4f(pose.last().pose());
            if (regalia.isHead()) return;
            for (int part = 1; part <= Regalia.COMPLETE; part++) {
                boolean hidden = regalia.bonuses() < part;
                String name = "tier_" + part;
                // Parts sit on the ones before them, so each has several bones.
                for (var bone : model.topLevelBones()) hide(bone, name, hidden);
            }
        }

        private static void hide(GeoBone bone, String name, boolean hidden) {
            if (bone.getName().startsWith(name)) bone.setHidden(hidden);
            for (var child : bone.getChildBones()) hide(child, name, hidden);
        }
    }

    private static final class Model extends GeoModel<Regalia> {
        @Override
        public void setCustomAnimations(Regalia regalia, long instance, AnimationState<Regalia> state) {
            if (regalia.isHead()) return;
            float turn = -regalia.turned(state.getPartialTick()) * Mth.DEG_TO_RAD;
            for (var bone : getAnimationProcessor().getRegisteredBones()) {
                if (bone.getName().contains("clock")) bone.setRotZ(turn);
            }
        }

        private static ResourceLocation asset(Regalia regalia, String path) {
            return regalia.set().asset(path.replace("?", regalia.isHead() ? "head" : "back"));
        }

        @Override
        public ResourceLocation getModelResource(Regalia regalia) {
            return asset(regalia, "geo/regalia/%_?.geo.json");
        }

        @Override
        public ResourceLocation getTextureResource(Regalia regalia) {
            return asset(regalia, "textures/regalia/%_?.png");
        }

        @Override
        public ResourceLocation getAnimationResource(Regalia regalia) {
            return asset(regalia, "animations/regalia/%_?.animation.json");
        }
    }
}
