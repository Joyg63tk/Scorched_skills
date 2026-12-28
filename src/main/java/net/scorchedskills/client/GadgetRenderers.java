package net.scorchedskills.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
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
import net.scorchedskills.gadget.StrikeBolt;
import net.scorchedskills.gadget.TinDouble;
import org.joml.Matrix4f;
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

    /** Jagged lightning with small kinks. The game's own has kinks 16 blocks apart, so up close it looks like a straight beam. */
    private static final class Bolt extends EntityRenderer<StrikeBolt> {
        private static final int KINKS = 20, FORKS = 4, FORK_KINKS = 4;
        private static final float STEP = 1.5f;
        /** Half the width of each layer: a bright core in a wide glow. */
        private static final float[] LAYERS = {0.04f, 0.1f, 0.18f};

        Bolt(EntityRendererProvider.Context context) {
            super(context);
        }

        @Override
        public void render(StrikeBolt bolt, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
            RandomSource random = RandomSource.create(bolt.seed);
            VertexConsumer out = buffers.getBuffer(RenderType.lightning());
            Matrix4f at = pose.last().pose();
            Vector3f from = new Vector3f();
            for (int i = 0; i < KINKS; i++) {
                Vector3f to = kink(from, random, STEP);
                draw(out, at, from, to, 1);
                if (i > 0 && i <= FORKS) {
                    // Forks hang down from the main bolt.
                    Vector3f start = to;
                    for (int k = 0; k < FORK_KINKS; k++) {
                        Vector3f end = kink(start, random, -0.6f);
                        draw(out, at, start, end, 0.5f);
                        start = end;
                    }
                }
                from = to;
            }
        }

        private static Vector3f kink(Vector3f from, RandomSource random, float up) {
            return new Vector3f(from).add((random.nextFloat() - 0.5f) * 1.6f, up, (random.nextFloat() - 0.5f) * 1.6f);
        }

        private static void draw(VertexConsumer out, Matrix4f at, Vector3f from, Vector3f to, float width) {
            for (float layer : LAYERS) {
                float w = layer * width;
                side(out, at, from, to, -w, -w, w, -w);
                side(out, at, from, to, w, -w, w, w);
                side(out, at, from, to, w, w, -w, w);
                side(out, at, from, to, -w, w, -w, -w);
            }
        }

        /** One side of a piece, facing both ways. */
        private static void side(VertexConsumer out, Matrix4f at, Vector3f from, Vector3f to, float x1, float z1, float x2, float z2) {
            for (int face = 0; face < 2; face++) {
                float ax = face == 0 ? x1 : x2, az = face == 0 ? z1 : z2, bx = face == 0 ? x2 : x1, bz = face == 0 ? z2 : z1;
                corner(out, at, from, ax, az);
                corner(out, at, from, bx, bz);
                corner(out, at, to, bx, bz);
                corner(out, at, to, ax, az);
            }
        }

        private static void corner(VertexConsumer out, Matrix4f at, Vector3f point, float x, float z) {
            out.addVertex(at, point.x + x, point.y, point.z + z).setColor(0.45f, 0.5f, 0.75f, 0.35f);
        }

        @Override
        public ResourceLocation getTextureLocation(StrikeBolt bolt) {
            return InventoryMenu.BLOCK_ATLAS;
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
