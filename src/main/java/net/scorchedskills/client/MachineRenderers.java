package net.scorchedskills.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.scorchedskills.ScorchedSkills;
import net.scorchedskills.core.CoreTier;
import net.scorchedskills.core.SoulCoreBlock;
import net.scorchedskills.core.SoulCoreBlockEntity;
import net.scorchedskills.core.SoulCoreContent;
import net.scorchedskills.machine.Extractor;
import net.scorchedskills.machine.MachineContent;
import net.scorchedskills.machine.RigPartBlock;
import net.scorchedskills.machine.RigShape;
import net.scorchedskills.machine.PylonBlock;
import net.scorchedskills.machine.SoulCollectorBlock;
import net.scorchedskills.machine.SoulCollectorBlockEntity;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;

/** Draws the parts of the Soul Core and the Arcana Extractor that move. The rest of them are normal block models. */
public final class MachineRenderers {
    private static final ModelResourceLocation ORB = model("soul_core_orb"), ORB_ON = model("soul_core_orb_on"), ORB_WHITE = model("soul_core_orb_white"),
            CLAW = model("arcana_extractor_claw"), RING = model("arcana_extractor_ring"),
            CRYSTAL = model("arcana_extractor_crystal"), CRYSTAL_ON = model("arcana_extractor_crystal_on"),
            RIG_CLAW = model("extractor_rig_claw"), RIG_RING = model("extractor_rig_ring"),
            RIG_LANCE = model("extractor_rig_lance"), RIG_LANCE_ON = model("extractor_rig_lance_on"),
            ROTOR = model("arcana_dyno_rotor"), ROTOR_FRONT = model("arcana_dyno_rotor_front"),
            ROTOR_MIDDLE = model("arcana_dyno_rotor_middle"), ROTOR_BACK = model("arcana_dyno_rotor_back"), COILS = model("arcana_dyno_coils"), COILS_ON = model("arcana_dyno_coils_on"),
            PYLON_CRYSTAL = model("soul_pylon_crystal"), COLLECTOR_RING = model("soul_collector_ring"), RING_CRYSTALS = model("soul_collector_ring_crystals"),
            BURNER = model("arcana_combuster_burner"), JETS = model("arcana_combuster_jets"), JETS_ON = model("arcana_combuster_jets_on"), JETS_SUPER = model("arcana_combuster_jets_super");
    /** From the inside out. */
    private static final float RING_SIZE = 0.87f;
    private static final ModelResourceLocation[] CORE_RINGS = {model("soul_core_ring_1"), model("soul_core_ring_2"), model("soul_core_ring_3")};

    private MachineRenderers() {}

    static ModelResourceLocation model(String name) {
        return ModelResourceLocation.standalone(ScorchedSkills.id("block/" + name));
    }

    static void registerModels(ModelEvent.RegisterAdditional event) {
        for (ModelResourceLocation model : new ModelResourceLocation[]{ORB, ORB_ON, ORB_WHITE, CLAW, RING, CRYSTAL, CRYSTAL_ON, RIG_CLAW, RIG_RING, RIG_LANCE, RIG_LANCE_ON,
                ROTOR, ROTOR_FRONT, ROTOR_MIDDLE, ROTOR_BACK, COILS, COILS_ON, PYLON_CRYSTAL, COLLECTOR_RING, RING_CRYSTALS, BURNER, JETS, JETS_ON, JETS_SUPER}) event.register(model);
        for (ModelResourceLocation model : CORE_RINGS) event.register(model);
    }

    static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(SoulCoreContent.SOUL_CORE_ENTITY.get(), context -> new Core());
        event.registerBlockEntityRenderer(MachineContent.SOUL_COLLECTOR_ENTITY.get(), context -> new Collector());
        // With Create the Extractor also has a shaft, see CreateClient.
        if (!MachineContent.CREATE) event.registerBlockEntityRenderer(MachineContent.EXTRACTOR_ENTITY.get(), context -> new PlainExtractor());
    }

    /** Draws a model around the middle of the block. Glowing ones are flat and bright, the others are lit like the world around them. */
    static void draw(ModelResourceLocation model, PoseStack pose, MultiBufferSource buffers, int light, boolean glows) {
        draw(model, pose, buffers, light, glows, 0xFFFFFF);
    }

    /** The color goes on faces with a tint index. */
    static void draw(ModelResourceLocation model, PoseStack pose, MultiBufferSource buffers, int light, boolean glows, int color) {
        pose.pushPose();
        pose.translate(-0.5, -0.5, -0.5);
        Minecraft mc = Minecraft.getInstance();
        mc.getBlockRenderer().getModelRenderer().renderModel(pose.last(), buffers.getBuffer(glows ? RenderType.cutout() : Sheets.cutoutBlockSheet()),
                null, mc.getModelManager().getModel(model), (color >> 16 & 255) / 255f, (color >> 8 & 255) / 255f, (color & 255) / 255f, glows ? LightTexture.FULL_BRIGHT : light, OverlayTexture.NO_OVERLAY);
        pose.popPose();
    }

    /** A sphere with rings that turn around it, each its own way. */
    private static final class Core implements BlockEntityRenderer<SoulCoreBlockEntity> {
        @Override
        public void render(SoulCoreBlockEntity core, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
            if (!(core.getBlockState().getBlock() instanceof SoulCoreBlock block)) return;
            boolean on = core.getBlockState().getValue(SoulCoreBlock.LIT);
            float turn = core.spin().angle(partialTick);
            pose.pushPose();
            pose.translate(0.5, 0.5, 0.5);
            pose.pushPose();
            pose.mulPose(Axis.YP.rotation(turn * 0.25f));
            draw(!on ? ORB : block.tier() == CoreTier.MARK_3 ? ORB_WHITE : ORB_ON, pose, buffers, light, on);
            pose.popPose();
            for (int i = 0; i < Math.min(block.rings(), CORE_RINGS.length); i++) {
                pose.pushPose();
                // Each ring lies on its side at another angle and tumbles around that line.
                pose.mulPose(Axis.YP.rotation(i * Mth.PI / 3 + turn * (i % 2 == 0 ? 0.5f : -0.35f)));
                pose.mulPose(Axis.XP.rotation(Mth.PI / 5 + i * Mth.PI / 2 + turn * (i % 2 == 0 ? 1f : -0.75f)));
                // Inside of the ports in the middle of each side.
                pose.scale(RING_SIZE, RING_SIZE, RING_SIZE);
                draw(CORE_RINGS[i], pose, buffers, light, false);
                pose.popPose();
            }
            pose.popPose();
        }
    }

    /** A soul that hovers in its claws, larger the more it holds, inside a ring. The crystals of its pylons hover too. */
    private static final class Collector implements BlockEntityRenderer<SoulCollectorBlockEntity> {
        /** The time after which all of it is back where it began, in ticks. */
        private static final int LOOP = 2400;

        @Override
        public void render(SoulCollectorBlockEntity collector, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
            Level level = collector.getLevel();
            if (level == null) return;
            boolean pylons = collector.getBlockState().getValue(SoulCollectorBlock.FORMED);
            if (!pylons) plan(collector, pose, buffers, () -> PylonBlock.plan(collector.getBlockPos()));
            float turn = (level.getGameTime() % LOOP + partialTick) * 40 * Mth.PI / LOOP;
            pose.pushPose();
            pose.translate(0.5, 0.74 + 0.03 * Mth.sin(turn), 0.5);
            pose.pushPose();
            pose.mulPose(Axis.YP.rotation(turn * 0.25f));
            float size = 0.5f + 0.3f * collector.output().amount() / collector.output().getTankCapacity(0);
            pose.scale(size, size, size);
            draw(ORB_ON, pose, buffers, light, true);
            pose.popPose();
            pose.mulPose(Axis.YP.rotation(turn * -0.5f));
            pose.mulPose(Axis.XP.rotation(0.3f));
            draw(COLLECTOR_RING, pose, buffers, light, false);
            draw(RING_CRYSTALS, pose, buffers, light, true);
            pose.popPose();
            if (!pylons) return;
            int d = PylonBlock.DISTANCE;
            for (int i = 0; i < 4; i++) {
                pose.pushPose();
                pose.translate(0.5 + (i % 2 == 0 ? d : -d), 1.55 + 0.05 * Mth.sin(turn + i * Mth.HALF_PI), 0.5 + (i < 2 ? d : -d));
                pose.mulPose(Axis.YP.rotation(turn * (i % 2 == 0 ? 0.5f : -0.5f)));
                draw(PYLON_CRYSTAL, pose, buffers, light, true);
                pose.popPose();
            }
        }

        @Override
        public AABB getRenderBoundingBox(SoulCollectorBlockEntity collector) {
            return new AABB(collector.getBlockPos()).inflate(PylonBlock.DISTANCE, 0, PylonBlock.DISTANCE).expandTowards(0, 1, 0);
        }
    }

    /** The Extractor's claw and ring turn against each other, and its crystal reaches out toward the leyline and back. A rig has large ones. */
    public static void extractor(BlockEntity entity, Extractor extractor, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        BlockState state = entity.getBlockState();
        boolean rig = state.getValue(Extractor.FORMED);
        if (!rig) {
            plan(entity, pose, buffers, () -> {
                Map<BlockPos, Block> blocks = new LinkedHashMap<>();
                RigShape.forEach(entity.getBlockPos(), state.getValue(BlockStateProperties.FACING), (pos, part) -> blocks.put(pos, RigPartBlock.original(part)));
                return blocks;
            });
        }
        boolean on = state.getValue(Extractor.LIT);
        float turn = extractor.spin().angle(partialTick);
        pose.pushPose();
        pose.translate(0.5, 0.5, 0.5);
        Direction facing = state.getValue(BlockStateProperties.FACING);
        // The models face north. This turns up, where Minecraft's own rotation starts, to north first.
        pose.mulPose(facing.getRotation());
        pose.mulPose(Axis.XP.rotation(Mth.HALF_PI));
        pose.pushPose();
        // The large claw also bites.
        if (rig) pose.translate(0, 0, -0.1 * (1 - Mth.cos(turn * 1.5f)));
        pose.mulPose(Axis.ZP.rotation(rig ? turn * 0.5f : turn));
        draw(rig ? RIG_CLAW : CLAW, pose, buffers, light, false);
        pose.popPose();
        pose.pushPose();
        pose.mulPose(Axis.ZP.rotation(turn * (rig ? -0.25f : -0.5f)));
        draw(rig ? RIG_RING : RING, pose, buffers, light, false);
        pose.popPose();
        pose.translate(0, 0, (rig ? -0.25 : -0.09) * (1 - Mth.cos(turn * 1.5f)));
        pose.mulPose(Axis.ZP.rotation(turn * 0.25f));
        draw(rig ? on ? RIG_LANCE_ON : RIG_LANCE : on ? CRYSTAL_ON : CRYSTAL, pose, buffers, light, on);
        pose.popPose();
    }
    /** The ring of jets in a Combuster, which turns and bobs over the coals. */
    public static void burner(boolean on, boolean superheats, float angle, PoseStack pose, MultiBufferSource buffers, int light) {
        pose.pushPose();
        pose.translate(0.5, 0.5 + 0.03 * Mth.sin(angle), 0.5);
        pose.mulPose(Axis.YP.rotation(angle));
        draw(BURNER, pose, buffers, light, false);
        draw(superheats ? JETS_SUPER : on ? JETS_ON : JETS, pose, buffers, light, on);
        pose.popPose();
    }


    /** The turning inside of an Arcana Dyno, which goes on into the ones joined ahead of it and behind it. The angle is around the shaft as Create counts it, in radians. */
    public static void rotor(Direction facing, boolean on, boolean ahead, boolean behind, float angle, PoseStack pose, MultiBufferSource buffers, int light) {
        pose.pushPose();
        pose.translate(0.5, 0.5, 0.5);
        pose.mulPose(Axis.of(Direction.get(Direction.AxisDirection.POSITIVE, facing.getAxis()).step()).rotation(angle));
        // The models face north, see extractor.
        pose.mulPose(facing.getRotation());
        pose.mulPose(Axis.XP.rotation(Mth.HALF_PI));
        draw(ahead ? behind ? ROTOR_MIDDLE : ROTOR_BACK : behind ? ROTOR_FRONT : ROTOR, pose, buffers, light, false);
        draw(on ? COILS_ON : COILS, pose, buffers, light, on);
        pose.popPose();
    }

    /** What it covers, with the claw. */
    public static AABB extractorBounds(BlockEntity entity) {
        return new AABB(entity.getBlockPos()).inflate(entity.getBlockState().getValue(Extractor.FORMED) ? 2 : 1);
    }

    /** While a player looks at a machine with one of the blocks in hand that can go around it, small copies of the missing ones float where they belong. */
    @SuppressWarnings("deprecation")
    private static void plan(BlockEntity entity, PoseStack pose, MultiBufferSource buffers, Supplier<Map<BlockPos, Block>> plan) {
        Minecraft mc = Minecraft.getInstance();
        Level level = entity.getLevel();
        BlockPos middle = entity.getBlockPos();
        if (level == null || mc.player == null || !(mc.hitResult instanceof BlockHitResult hit) || !hit.getBlockPos().equals(middle)) return;
        Map<BlockPos, Block> blocks = plan.get();
        if (blocks.values().stream().distinct().noneMatch(b -> mc.player.isHolding(b.asItem()))) return;
        blocks.forEach((pos, wanted) -> {
            if (level.getBlockState(pos).is(wanted)) return;
            pose.pushPose();
            pose.translate(pos.getX() - middle.getX() + 0.3, pos.getY() - middle.getY() + 0.3, pos.getZ() - middle.getZ() + 0.3);
            pose.scale(0.4f, 0.4f, 0.4f);
            mc.getBlockRenderer().renderSingleBlock(wanted.defaultBlockState(), pose, buffers, LevelRenderer.getLightColor(level, pos), OverlayTexture.NO_OVERLAY);
            pose.popPose();
        });
    }

    private static final class PlainExtractor implements BlockEntityRenderer<BlockEntity> {
        @Override
        public void render(BlockEntity entity, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
            if (entity instanceof Extractor.Holder h) extractor(entity, h.extractor(), partialTick, pose, buffers, light);
        }

        @Override
        public AABB getRenderBoundingBox(BlockEntity entity) {
            return extractorBounds(entity);
        }
    }
}
