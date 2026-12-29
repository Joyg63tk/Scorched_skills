package net.scorchedskills.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.scorchedskills.lift.KeelBlock;
import net.scorchedskills.lift.KeelBlockEntity;
import net.scorchedskills.lift.LiftContent;
import net.scorchedskills.lift.SkidBlock;
import net.scorchedskills.lift.SkidBlockEntity;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import static net.scorchedskills.client.MachineRenderers.draw;
import static net.scorchedskills.client.MachineRenderers.model;

/** Draws the rings of the Lift Keel and the Hover Skid. */
final class LiftRenderers {
    private static final ModelResourceLocation KEEL_RING = model("lift_keel_ring"), KEEL_RING_ON = model("lift_keel_ring_on"),
            SKID_RING = model("hover_skid_ring"), SKID_EMITTER = model("hover_skid_emitter"), SKID_EMITTER_ON = model("hover_skid_emitter_on");
    private static final int KEEL_RINGS = 4;
    /** In blocks: how far the rings of a keel slide, from inside one end to inside the other. */
    private static final float KEEL_TRACK = 38 / 16f;

    private LiftRenderers() {}

    static void registerModels(ModelEvent.RegisterAdditional event) {
        for (ModelResourceLocation model : new ModelResourceLocation[]{KEEL_RING, KEEL_RING_ON, SKID_RING, SKID_EMITTER, SKID_EMITTER_ON}) event.register(model);
    }

    static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(LiftContent.KEEL_ENTITY.get(), context -> new Keel());
        event.registerBlockEntityRenderer(LiftContent.SKID_ENTITY.get(), context -> new Skid());
    }

    /** Rings that slide along the coil and vanish into the end they reach, while the next one leaves the other end. */
    private static final class Keel implements BlockEntityRenderer<KeelBlockEntity> {
        @Override
        public void render(KeelBlockEntity keel, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
            if (keel.getBlockState().getValue(KeelBlock.PART) != KeelBlock.Part.MIDDLE) return;
            Direction facing = keel.getBlockState().getValue(KeelBlock.FACING);
            float along = keel.spin().angle(partialTick) * 0.5f / Mth.TWO_PI;
            pose.pushPose();
            pose.translate(0.5, 0.5, 0.5);
            // The models face north.
            pose.mulPose(Axis.YP.rotationDegrees(180 - facing.toYRot()));
            for (int i = 0; i < KEEL_RINGS; i++) {
                pose.pushPose();
                pose.translate(0, 0, (0.5f - Mth.frac(along + (i + 0.5f) / KEEL_RINGS)) * KEEL_TRACK);
                draw(keel.getBlockState().getValue(KeelBlock.LIT) ? KEEL_RING_ON : KEEL_RING, pose, buffers, light, false);
                pose.popPose();
            }
            pose.popPose();
        }

        @Override
        public AABB getRenderBoundingBox(KeelBlockEntity keel) {
            return new AABB(keel.getBlockPos()).inflate(1, 0, 1);
        }
    }

    /** A ring that lies along the ground below, with an emitter that turns in it. */
    private static final class Skid implements BlockEntityRenderer<SkidBlockEntity> {
        @Override
        public void render(SkidBlockEntity skid, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
            boolean on = skid.getBlockState().getValue(SkidBlock.LIT);
            Vector3f up = new Vector3f((float) skid.tiltX(partialTick), 1, (float) skid.tiltZ(partialTick)).normalize();
            pose.pushPose();
            pose.translate(0.5, 5 / 16.0, 0.5);
            pose.mulPose(new Quaternionf().rotationTo(new Vector3f(0, 1, 0), up));
            draw(SKID_RING, pose, buffers, light, false);
            pose.mulPose(Axis.YP.rotation(skid.spin().angle(partialTick)));
            draw(on ? SKID_EMITTER_ON : SKID_EMITTER, pose, buffers, light, on);
            pose.popPose();
        }

        @Override
        public AABB getRenderBoundingBox(SkidBlockEntity skid) {
            return new AABB(skid.getBlockPos()).inflate(0.25);
        }
    }
}
