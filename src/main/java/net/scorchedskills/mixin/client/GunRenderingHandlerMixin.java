package net.scorchedskills.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.scorchedskills.client.DualWieldClient;
import org.lwjgl.opengl.GL11;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import top.ribs.scguns.client.handler.GunRecoilHandler;
import top.ribs.scguns.client.handler.GunRenderingHandler;
import top.ribs.scguns.client.handler.RecoilHandler;

/** Draws the off-hand gun, which Scorched Guns normally hides, as a mirror image of a main-hand one. */
@Mixin(value = GunRenderingHandler.class, remap = false)
public abstract class GunRenderingHandlerMixin {
    @Inject(method = "onRenderOverlay", at = @At("HEAD"), cancellable = true)
    private void scorched_skills$drawOffHand(RenderHandEvent event, CallbackInfo ci) {
        if (event.getHand() != InteractionHand.OFF_HAND || !DualWieldClient.isActive()) return;
        event.setCanceled(true);
        ci.cancel();

        PoseStack pose = event.getPoseStack();
        MultiBufferSource buffers = event.getMultiBufferSource();
        RenderHandEvent mirrored = new RenderHandEvent(InteractionHand.MAIN_HAND, pose, buffers, event.getPackedLight(),
                event.getPartialTick(), event.getInterpolatedPitch(), event.getSwingProgress(), event.getEquipProgress(), event.getItemStack());

        // Mirroring turns every face inside out, so draw this gun on its own with the front faces flipped.
        scorched_skills$flush(buffers);
        GL11.glFrontFace(GL11.GL_CW);
        DualWieldClient.setDrawingOffHand(true);
        pose.pushPose();
        try {
            pose.scale(-1f, 1f, 1f);
            pose.translate(0f, -1.2f * DualWieldClient.offHandLowered(event.getPartialTick()), 0f);
            RecoilHandler.get().onRenderOverlay(mirrored);
            GunRecoilHandler.get().onRenderOverlay(mirrored);
            ((GunRenderingHandler) (Object) this).onRenderOverlay(mirrored);
            scorched_skills$flush(buffers);
        } finally {
            pose.popPose();
            DualWieldClient.setDrawingOffHand(false);
            GL11.glFrontFace(GL11.GL_CCW);
        }
    }

    private static void scorched_skills$flush(MultiBufferSource buffers) {
        if (buffers instanceof MultiBufferSource.BufferSource source) source.endBatch();
    }

    @Inject(method = "renderMuzzleFlash", at = @At("HEAD"), cancellable = true)
    private void scorched_skills$flashOnlyTheGunThatFired(LivingEntity entity, PoseStack pose, MultiBufferSource buffers,
            ItemStack weapon, ItemDisplayContext display, float partialTick, CallbackInfo ci) {
        if (display.firstPerson() && entity == Minecraft.getInstance().player && DualWieldClient.hidesFlash()) ci.cancel();
    }
}
