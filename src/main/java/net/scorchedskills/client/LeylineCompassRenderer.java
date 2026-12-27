package net.scorchedskills.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.world.level.block.state.BlockState;
import net.scorchedskills.ScorchedSkills;
import net.scorchedskills.machine.LeylineCompassBlock;
import net.scorchedskills.machine.LeylineCompassBlockEntity;

/** Draws the needle, which glows. The dial is a normal block model. */
final class LeylineCompassRenderer implements BlockEntityRenderer<LeylineCompassBlockEntity> {
    /** Points north on a dial that looks up. */
    static final ModelResourceLocation NEEDLE = ModelResourceLocation.standalone(ScorchedSkills.id("block/leyline_compass_needle"));

    private final BlockRenderDispatcher blocks;

    LeylineCompassRenderer(BlockEntityRendererProvider.Context context) {
        blocks = context.getBlockRenderDispatcher();
    }

    @Override
    public void render(LeylineCompassBlockEntity compass, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        BlockState state = compass.getBlockState();
        pose.pushPose();
        pose.translate(0.5, 0.5, 0.5);
        pose.mulPose(state.getValue(LeylineCompassBlock.FACING).getRotation());
        pose.mulPose(Axis.YP.rotation(compass.needle(partialTick)));
        pose.translate(-0.5, -0.5, -0.5);
        blocks.getModelRenderer().renderModel(pose.last(), buffers.getBuffer(RenderType.cutout()), null,
                Minecraft.getInstance().getModelManager().getModel(NEEDLE), 1f, 1f, 1f, LightTexture.FULL_BRIGHT, overlay);
        pose.popPose();
    }
}
