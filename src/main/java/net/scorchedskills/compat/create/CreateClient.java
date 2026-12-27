package net.scorchedskills.compat.create;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.AllPartialModels;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import net.createmod.catnip.render.CachedBuffers;
import net.createmod.catnip.render.SuperByteBuffer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.scorchedskills.machine.MachineContent;

/** Draws the turning shafts of the Arcana Dyno and the Arcana Extractor. */
public final class CreateClient {
    private CreateClient() {}

    @SuppressWarnings("unchecked")
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(CreateContent.ARCANA_DYNO_ENTITY.get(), context -> new Shaft<>(context, false));
        event.registerBlockEntityRenderer((BlockEntityType<KineticExtractorBlockEntity>) (BlockEntityType<?>) MachineContent.EXTRACTOR_ENTITY.get(),
                context -> new Shaft<>(context, true));
    }

    private static final class Shaft<T extends KineticBlockEntity> extends KineticBlockEntityRenderer<T> {
        private final boolean atBack;

        Shaft(BlockEntityRendererProvider.Context context, boolean atBack) {
            super(context);
            this.atBack = atBack;
        }

        /** Create leaves this to Flywheel where it can. These blocks have no Flywheel visual, so always draw. */
        @Override
        protected void renderSafe(T entity, float partialTicks, PoseStack pose, MultiBufferSource buffer, int light, int overlay) {
            BlockState state = entity.getBlockState();
            renderRotatingBuffer(entity, getRotatedModel(entity, state), pose, buffer.getBuffer(RenderType.solid()), light);
        }

        @Override
        protected SuperByteBuffer getRotatedModel(T entity, BlockState state) {
            Direction facing = state.getValue(BlockStateProperties.FACING);
            return CachedBuffers.partialFacing(AllPartialModels.SHAFT_HALF, state, atBack ? facing.getOpposite() : facing);
        }
    }
}
