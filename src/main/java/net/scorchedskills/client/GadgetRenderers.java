package net.scorchedskills.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LightningBoltRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.scorchedskills.ScorchedSkills;
import net.scorchedskills.gadget.BoilerPlate;
import net.scorchedskills.gadget.ClockworkSentry;
import net.scorchedskills.gadget.Gadget;
import net.scorchedskills.gadget.Gadgets;
import net.scorchedskills.gadget.SatchelCharge;
import net.scorchedskills.gadget.TinDouble;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Draws what active talents set down. All but the Tin Double are block models. */
final class GadgetRenderers {
    private static final ModelResourceLocation SENTRY_BASE = model("clockwork_sentry_base"), SENTRY_HEAD = model("clockwork_sentry_head"),
            SENTRY_KEY = model("clockwork_sentry_key"), PLATE = model("boiler_plate"), SATCHEL = model("satchel_charge");

    private GadgetRenderers() {}

    private static ModelResourceLocation model(String name) {
        return ModelResourceLocation.standalone(ScorchedSkills.id("block/" + name));
    }

    static void registerModels(ModelEvent.RegisterAdditional event) {
        for (ModelResourceLocation model : new ModelResourceLocation[]{SENTRY_BASE, SENTRY_HEAD, SENTRY_KEY, PLATE, SATCHEL}) event.register(model);
    }

    static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(Gadgets.CLOCKWORK_SENTRY.get(), Sentry::new);
        event.registerEntityRenderer(Gadgets.BOILER_PLATE.get(), Plate::new);
        event.registerEntityRenderer(Gadgets.SATCHEL_CHARGE.get(), Satchel::new);
        event.registerEntityRenderer(Gadgets.TIN_DOUBLE.get(), Copy::new);
        event.registerEntityRenderer(Gadgets.STRIKE_BOLT.get(), Bolt::new);
    }

    /** The game's own lightning, but thinner. */
    private static final class Bolt extends LightningBoltRenderer {
        Bolt(EntityRendererProvider.Context context) {
            super(context);
        }

        @Override
        public void render(LightningBolt bolt, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
            pose.pushPose();
            pose.scale(0.4f, 1f, 0.4f);
            super.render(bolt, yaw, partialTick, pose, buffers, light);
            pose.popPose();
        }
    }

    private abstract static class GadgetRenderer<T extends Gadget> extends EntityRenderer<T> {
        GadgetRenderer(EntityRendererProvider.Context context) {
            super(context);
        }

        /** Draws a model with the middle of its bottom at the current place. */
        static void draw(ModelResourceLocation model, PoseStack pose, MultiBufferSource buffers, int light) {
            Minecraft mc = Minecraft.getInstance();
            pose.pushPose();
            pose.translate(-0.5, 0, -0.5);
            mc.getBlockRenderer().getModelRenderer().renderModel(pose.last(), buffers.getBuffer(Sheets.cutoutBlockSheet()), null,
                    mc.getModelManager().getModel(model), 1f, 1f, 1f, light, OverlayTexture.NO_OVERLAY);
            pose.popPose();
        }

        @Override
        public ResourceLocation getTextureLocation(T gadget) {
            return InventoryMenu.BLOCK_ATLAS;
        }
    }

    private static final class Sentry extends GadgetRenderer<ClockworkSentry> {
        Sentry(EntityRendererProvider.Context context) {
            super(context);
        }

        @Override
        public void render(ClockworkSentry sentry, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
            draw(SENTRY_BASE, pose, buffers, light);
            pose.pushPose();
            pose.translate(0, ClockworkSentry.BARREL, 0);
            // The model looks north.
            pose.mulPose(Axis.YP.rotationDegrees(180 - Mth.rotLerp(partialTick, sentry.yRotO, sentry.getYRot())));
            pose.mulPose(Axis.XP.rotationDegrees(-Mth.lerp(partialTick, sentry.xRotO, sentry.getXRot())));
            draw(SENTRY_HEAD, pose, buffers, light);
            pose.mulPose(Axis.ZP.rotationDegrees((sentry.tickCount + partialTick) * 12));
            draw(SENTRY_KEY, pose, buffers, light);
            pose.popPose();
        }
    }

    private static final class Plate extends GadgetRenderer<BoilerPlate> {
        Plate(EntityRendererProvider.Context context) {
            super(context);
        }

        @Override
        public void render(BoilerPlate plate, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
            Vec3 facing = plate.worldFacing();
            pose.pushPose();
            pose.mulPose(Axis.YP.rotation((float) Math.atan2(facing.x, facing.z)));
            // Models can be 32 pixels high at most, so this one is drawn at 90% of its 35.
            pose.scale(1f, 1f / 0.9f, 1f);
            // Three panels side by side.
            for (int i = -1; i <= 1; i++) {
                pose.pushPose();
                pose.translate(i, 0, 0);
                draw(PLATE, pose, buffers, light);
                pose.popPose();
            }
            pose.popPose();
        }
    }

    private static final class Satchel extends GadgetRenderer<SatchelCharge> {
        Satchel(EntityRendererProvider.Context context) {
            super(context);
        }

        @Override
        public void render(SatchelCharge charge, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
            pose.pushPose();
            pose.mulPose(new Quaternionf().rotationTo(new Vector3f(0, 1, 0), charge.worldFacing().toVector3f()));
            draw(SATCHEL, pose, buffers, light);
            pose.popPose();
        }
    }

    private static final class Copy extends LivingEntityRenderer<TinDouble, HumanoidModel<TinDouble>> {
        private static final ResourceLocation TEXTURE = ScorchedSkills.id("textures/entity/tin_double.png");

        Copy(EntityRendererProvider.Context context) {
            super(context, new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER)), 0.5f);
        }

        @Override
        public ResourceLocation getTextureLocation(TinDouble copy) {
            return TEXTURE;
        }

        /** It appears where the player stands, and from inside it would fill the whole view. */
        @Override
        public boolean shouldRender(TinDouble copy, Frustum frustum, double x, double y, double z) {
            return !copy.getBoundingBox().inflate(0.3).contains(x, y, z) && super.shouldRender(copy, frustum, x, y, z);
        }

        @Override
        protected boolean shouldShowName(TinDouble copy) {
            return false;
        }
    }
}
