package net.scorchedskills.compat.create;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HeatLevel;
import com.simibubi.create.AllPartialModels;
import com.simibubi.create.AllSpriteShifts;
import com.simibubi.create.content.decoration.encasing.EncasedCTBehaviour;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import com.simibubi.create.foundation.block.connected.CTModel;
import net.createmod.catnip.render.CachedBuffers;
import net.createmod.catnip.render.SuperByteBuffer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.minecraft.world.phys.AABB;
import net.scorchedskills.client.MachineRenderers;
import net.scorchedskills.compat.create.ponder.ArcanaPonders;
import net.scorchedskills.machine.MachineContent;

/** Draws the turning shafts of the Arcana Dyno and the Arcana Extractor, and the casing of encased Arcana Pipes. */
public final class CreateClient {
    private CreateClient() {}

    @SuppressWarnings("unchecked")
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(CreateContent.ARCANA_DYNO_ENTITY.get(), DynoRenderer::new);
        event.registerBlockEntityRenderer(CreateContent.ARCANA_COMBUSTER_ENTITY.get(), context -> CreateClient::burner);
        event.registerBlockEntityRenderer((BlockEntityType<KineticExtractorBlockEntity>) (BlockEntityType<?>) MachineContent.EXTRACTOR_ENTITY.get(),
                ExtractorRenderer::new);
    }

    public static void setUp() {
        connectCasings();
        ArcanaPonders.register();
    }

    /** Lets the casing around encased pipes join up with the Copper Casings next to it, except on sides with a port. */
    private static void connectCasings() {
        com.simibubi.create.CreateClient.CASING_CONNECTIVITY.make(CreateContent.ENCASED_ARCANA_PIPE.get(), AllSpriteShifts.COPPER_CASING,
                (state, side) -> !state.getValue(PipeBlock.PROPERTY_BY_DIRECTION.get(side)));
    }

    public static void wrapModels(ModelEvent.ModifyBakingResult event) {
        EncasedCTBehaviour connected = new EncasedCTBehaviour(AllSpriteShifts.COPPER_CASING);
        for (BlockState state : CreateContent.ENCASED_ARCANA_PIPE.get().getStateDefinition().getPossibleStates()) {
            event.getModels().computeIfPresent(BlockModelShaper.stateToModelLocation(state), (at, model) -> new CTModel(model, connected));
        }
    }

    private static class Shaft<T extends KineticBlockEntity> extends KineticBlockEntityRenderer<T> {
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

    /** Its shaft and its rotor. In a turbine the rotors meet. */
    private static void burner(ArcanaCombusterBlockEntity entity, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        HeatLevel heat = entity.getBlockState().getValue(ArcanaCombusterBlock.HEAT);
        MachineRenderers.burner(heat != HeatLevel.NONE, heat == HeatLevel.SEETHING, entity.spin().angle(partialTick), pose, buffers, light);
    }

    private static final class DynoRenderer extends Shaft<ArcanaDynoBlockEntity> {
        DynoRenderer(BlockEntityRendererProvider.Context context) {
            super(context, false);
        }

        @Override
        protected void renderSafe(ArcanaDynoBlockEntity entity, float partialTicks, PoseStack pose, MultiBufferSource buffer, int light, int overlay) {
            BlockState state = entity.getBlockState();
            ArcanaDynoBlock.Part part = state.getValue(ArcanaDynoBlock.PART);
            if (!part.ahead) super.renderSafe(entity, partialTicks, pose, buffer, light, overlay);
            float angle = getAngleForBe(entity, entity.getBlockPos(), getRotationAxisOf(entity));
            MachineRenderers.rotor(state.getValue(BlockStateProperties.FACING), state.getValue(ArcanaDynoBlock.LIT), part.ahead, part.behind,
                    angle, pose, buffer, light);
        }
    }

    /** Its shaft, and the parts that move while it taps a leyline. */
    private static final class ExtractorRenderer extends Shaft<KineticExtractorBlockEntity> {
        ExtractorRenderer(BlockEntityRendererProvider.Context context) {
            super(context, true);
        }

        @Override
        protected void renderSafe(KineticExtractorBlockEntity entity, float partialTicks, PoseStack pose, MultiBufferSource buffer, int light, int overlay) {
            super.renderSafe(entity, partialTicks, pose, buffer, light, overlay);
            MachineRenderers.extractor(entity, entity.extractor(), partialTicks, pose, buffer, light);
        }

        @Override
        public AABB getRenderBoundingBox(KineticExtractorBlockEntity entity) {
            return MachineRenderers.extractorBounds(entity);
        }
    }
}
