package net.scorchedskills.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.scorchedskills.fuel.FuelContent;
import net.scorchedskills.fuel.RefinerBlockEntity;
import net.scorchedskills.fuel.RefineryBlockEntity;
import net.scorchedskills.fuel.RefineryPartBlock;
import net.scorchedskills.fuel.RefineryShape;
import org.jetbrains.annotations.Nullable;

import static net.scorchedskills.client.MachineRenderers.draw;
import static net.scorchedskills.client.MachineRenderers.model;

/** Draws the parts of the Arcana Refiner and the Arcanojet Refinery that move, and the fuel in them. */
final class FuelRenderers {
    /** One block high from its bottom, for stretching. */
    private static final ModelResourceLocation LIQUID = model("fuel_column");
    private static final ModelResourceLocation DRUM = model("arcana_refiner_drum"),
            COIL = model("arcanojet_refinery_coil"), COIL_ON = model("arcanojet_refinery_coil_on"), RING = model("arcanojet_refinery_ring");
    private static final int COILS = 5;

    private FuelRenderers() {}

    static void registerModels(ModelEvent.RegisterAdditional event) {
        for (ModelResourceLocation model : new ModelResourceLocation[]{LIQUID, DRUM, COIL, COIL_ON, RING}) event.register(model);
    }

    static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(FuelContent.REFINER_ENTITY.get(), context -> new Refiner());
        event.registerBlockEntityRenderer(FuelContent.REFINERY_ENTITY.get(), context -> new Refinery());
    }

    /** A glowing column of fuel. Sizes are in blocks, from the corner of the machine's block; share is how full its room is. */
    private static void liquid(FuelContent.Fuel fuel, double x, double y, double z, float width, float height, float share, PoseStack pose, MultiBufferSource buffers) {
        if (share <= 0) return;
        pose.pushPose();
        // The model is half a block wide and starts at the bottom of its block.
        pose.translate(x, y, z);
        pose.scale(width * 2, height * Math.max(0.04f, Math.min(1f, share)), width * 2);
        pose.translate(0, 0.5, 0);
        draw(LIQUID, pose, buffers, 0, true, fuel.color());
        pose.popPose();
    }

    /** A drum full of Arcanojet that spins in its cradle. */
    private static final class Refiner implements BlockEntityRenderer<RefinerBlockEntity> {
        @Override
        public void render(RefinerBlockEntity refiner, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
            liquid(FuelContent.ARCANOJET, 0.5, 7.5 / 16, 0.5, 7 / 16f, 17 / 16f, (float) refiner.output().amount() / refiner.output().getTankCapacity(0), pose, buffers);
            pose.pushPose();
            pose.translate(0.5, 0.5, 0.5);
            pose.mulPose(Axis.YP.rotation(refiner.spin().angle(partialTick) * 1.5f));
            draw(DRUM, pose, buffers, light, false);
            pose.popPose();
        }

        @Override
        public AABB getRenderBoundingBox(RefinerBlockEntity refiner) {
            return new AABB(refiner.getBlockPos()).expandTowards(0, 1, 0);
        }
    }

    /** Coils that light up one after the other from the bottom to the top, a ring that turns above them, and four tanks. */
    private static final class Refinery implements BlockEntityRenderer<RefineryBlockEntity> {
        @Override
        public void render(RefineryBlockEntity refinery, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
            Level level = refinery.getLevel();
            if (level == null) return;
            if (!refinery.isFormed()) {
                plan(level, refinery.getBlockPos(), pose, buffers);
                return;
            }
            // The middle itself is in the dark under its parts.
            light = LevelRenderer.getLightColor(level, refinery.getBlockPos().above(3));
            boolean on = refinery.getBlockState().getValue(BlockStateProperties.LIT);
            float turn = refinery.spin().angle(partialTick);
            float in = (float) refinery.input().getFluidAmount() / refinery.input().getCapacity();
            float out = (float) refinery.output().amount() / refinery.output().getTankCapacity(0);
            for (int side = -1; side <= 1; side += 2) {
                liquid(FuelContent.ARCANOJET, 0.5 + side, 18.5 / 16, 0.5 + side, 7 / 16f, 27 / 16f, in, pose, buffers);
                liquid(FuelContent.SUPERHEAT_ARCANOJET, 0.5 + side, 18.5 / 16, 0.5 - side, 7 / 16f, 27 / 16f, out, pose, buffers);
            }
            // The column is where one becomes the other.
            if (on) liquid(FuelContent.SUPERHEAT_ARCANOJET, 0.5, 1, 0.5, (5.2f + 0.8f * Mth.sin(turn * 3)) / 16f, 27 / 16f, 1f, pose, buffers);
            for (int i = 0; i < COILS; i++) {
                float wave = Mth.sin(turn * 2 - i * Mth.TWO_PI / COILS);
                boolean hot = on && wave > 0.3f;
                pose.pushPose();
                pose.translate(0.5, (21 + i * 4.6 + 0.7 * wave) / 16, 0.5);
                draw(hot ? COIL_ON : COIL, pose, buffers, light, hot);
                pose.popPose();
            }
            pose.pushPose();
            pose.translate(0.5, 55.5 / 16, 0.5);
            pose.mulPose(Axis.YP.rotation(turn));
            draw(RING, pose, buffers, light, false);
            pose.popPose();
        }

        /** While a player looks at an incomplete Refinery, small copies of the missing blocks float where they belong. */
        @SuppressWarnings("deprecation")
        private static void plan(Level level, BlockPos middle, PoseStack pose, MultiBufferSource buffers) {
            if (!isLookedAt(middle)) return;
            RefineryShape.forEach(middle, (pos, part) -> {
                BlockState wanted = RefineryPartBlock.original(part).defaultBlockState();
                if (level.getBlockState(pos).is(wanted.getBlock())) return;
                pose.pushPose();
                pose.translate(pos.getX() - middle.getX() + 0.3, pos.getY() - middle.getY() + 0.3, pos.getZ() - middle.getZ() + 0.3);
                pose.scale(0.4f, 0.4f, 0.4f);
                Minecraft.getInstance().getBlockRenderer().renderSingleBlock(wanted, pose, buffers, LevelRenderer.getLightColor(level, pos), OverlayTexture.NO_OVERLAY);
                pose.popPose();
            });
        }

        private static boolean isLookedAt(@Nullable BlockPos pos) {
            return Minecraft.getInstance().hitResult instanceof BlockHitResult hit && hit.getBlockPos().equals(pos);
        }

        @Override
        public AABB getRenderBoundingBox(RefineryBlockEntity refinery) {
            return new AABB(refinery.getBlockPos()).inflate(1, 0, 1).expandTowards(0, 3, 0);
        }
    }
}
