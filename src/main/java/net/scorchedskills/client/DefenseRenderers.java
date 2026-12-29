package net.scorchedskills.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.scorchedskills.ScorchedSkills;
import net.scorchedskills.core.Vehicles;
import net.scorchedskills.defense.BarrierBlock;
import net.scorchedskills.defense.BarrierBlockEntity;
import net.scorchedskills.defense.DefenseContent;
import net.scorchedskills.defense.InterceptorBlock;
import net.scorchedskills.defense.InterceptorBlockEntity;
import net.scorchedskills.defense.VeilBlock;
import net.scorchedskills.defense.VeilBlockEntity;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import static net.scorchedskills.client.MachineRenderers.draw;
import static net.scorchedskills.client.MachineRenderers.model;

/** Draws the arms and the wall of the Barrier Projector, the Interceptor's head and shots, and the Veil Projector's vanes. */
final class DefenseRenderers {
    private static final ModelResourceLocation ARM = model("barrier_projector_arm"), ARM_ON = model("barrier_projector_arm_on"),
            HEAD = model("interceptor_head"), HEAD_ON = model("interceptor_head_on"),
            VANES = model("veil_projector_vanes"), VANES_ON = model("veil_projector_vanes_on");
    private static final ResourceLocation WALL = ScorchedSkills.id("textures/misc/barrier_wall.png");
    private static final int VIEW_DISTANCE = 128;

    private DefenseRenderers() {}

    static void registerModels(ModelEvent.RegisterAdditional event) {
        for (ModelResourceLocation model : new ModelResourceLocation[]{ARM, ARM_ON, HEAD, HEAD_ON, VANES, VANES_ON}) event.register(model);
    }

    static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(DefenseContent.BARRIER_ENTITY.get(), context -> new Barrier());
        event.registerBlockEntityRenderer(DefenseContent.INTERCEPTOR_ENTITY.get(), context -> new Interceptor());
        event.registerBlockEntityRenderer(DefenseContent.VEIL_ENTITY.get(), context -> new Veil());
    }

    /** The turn a block state gives its model, in degrees as in the block state file. */
    private static Quaternionf turn(int x, int y) {
        return new Quaternionf().rotateYXZ(-y * Mth.DEG_TO_RAD, -x * Mth.DEG_TO_RAD, 0);
    }

    /** Reaches further than its block, so it is drawn even when its block is out of sight. */
    private interface Far<T extends BlockEntity> extends BlockEntityRenderer<T> {
        @Override
        default boolean shouldRenderOffScreen(T block) {
            return true;
        }

        @Override
        default int getViewDistance() {
            return VIEW_DISTANCE;
        }
    }

    private static final class Barrier implements Far<BarrierBlockEntity> {
        /** Squares along one side of the wall. */
        private static final int SQUARES = 18;
        private static final float FOLDED = -75f, UNFOLDED = 12f;
        private static final int TEAL = 0x40E0D0, PALE = 0xE4F4F4, RIPPLE = 0x00F0D0;
        /** The middle of a pixel on one of the texture's lines, where it is nearly solid. */
        private static final float SPOT_U = 1.5f / 32, SPOT_V = 9.5f / 32;

        @Override
        public void render(BarrierBlockEntity barrier, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
            BlockState state = barrier.getBlockState();
            if (state.getValue(BarrierBlock.PART) != BarrierBlock.Part.MIDDLE) return;
            Direction facing = state.getValue(BarrierBlock.FACING);
            boolean lit = state.getValue(BarrierBlock.LIT);
            float open = barrier.open(partialTick), arms = Mth.lerp(Mth.clamp(open * 2, 0, 1), FOLDED, UNFOLDED);
            pose.pushPose();
            pose.translate(0.5, 0.5, 0.5);
            // The models face north.
            pose.mulPose(switch (facing) {
                case UP -> turn(270, state.getValue(BarrierBlock.ROW) == Direction.Axis.X ? 0 : 90);
                case DOWN -> turn(90, state.getValue(BarrierBlock.ROW) == Direction.Axis.X ? 0 : 90);
                default -> turn(0, (int) facing.toYRot() + 180);
            });
            for (int side = -1; side <= 1; side += 2) {
                pose.pushPose();
                pose.translate(side, 0, -2 / 16f);
                pose.mulPose(Axis.YP.rotationDegrees(-side * arms));
                draw(lit ? ARM_ON : ARM, pose, buffers, light, false);
                pose.popPose();
            }
            float size = Mth.clamp(open * 2 - 1, 0, 1);
            if (size > 0) wall(barrier, partialTick, size, pose, buffers.getBuffer(RenderType.entityTranslucentEmissive(WALL)));
            pose.popPose();
        }

        /** Teal, and paler the less health it has. Ripples run out from where it was hit. */
        private static void wall(BarrierBlockEntity barrier, float partialTick, float size, PoseStack pose, VertexConsumer out) {
            float health = barrier.health() / BarrierBlockEntity.maxHealth();
            int color = FastColor.ARGB32.lerp(Mth.clamp(health, 0, 1), PALE, TEAL);
            long now = barrier.getLevel().getGameTime();
            float half = (float) BarrierBlockEntity.HALF, step = half * 2 / SQUARES;
            int[] colors = new int[(SQUARES + 1) * (SQUARES + 1)], rings = new int[(SQUARES + 1) * (SQUARES + 1)];
            for (int i = 0; i <= SQUARES; i++) for (int j = 0; j <= SQUARES; j++) {
                float x = i * step - half, y = j * step - half, edge = Math.max(Math.abs(x), Math.abs(y)) / half;
                float strength = 0.3f + 0.35f * edge * edge * edge * edge, ring = 0;
                for (BarrierBlockEntity.Ripple ripple : barrier.ripples()) {
                    if (ripple == null) continue;
                    float age = now - ripple.start() + partialTick;
                    if (age < 0 || age > BarrierBlockEntity.RIPPLE_TICKS) continue;
                    float off = (Mth.sqrt(Mth.square(x - ripple.across()) + Mth.square(y - ripple.up())) - age * 0.3f) / 0.7f;
                    ring += (1 - age / BarrierBlockEntity.RIPPLE_TICKS) * (float) Math.exp(-off * off);
                }
                colors[i * (SQUARES + 1) + j] = (int) (255 * strength) << 24 | color & 0xFFFFFF;
                rings[i * (SQUARES + 1) + j] = (int) (255 * Math.min(1, ring)) << 24 | RIPPLE;
            }
            PoseStack.Pose at = pose.last();
            for (int i = 0; i < SQUARES; i++) for (int j = 0; j < SQUARES; j++) {
                square(at, out, i, j, step, half, size, colors, false);
                square(at, out, i, j, step, half, size, rings, true);
            }
        }

        /** Plain ones take their color from a single spot of the texture, without its pattern. */
        private static void square(PoseStack.Pose at, VertexConsumer out, int i, int j, float step, float half, float size, int[] colors, boolean plain) {
            int row = SQUARES + 1;
            int[] corners = {i * row + j, (i + 1) * row + j, (i + 1) * row + j + 1, i * row + j + 1};
            if (plain && ((colors[corners[0]] | colors[corners[1]] | colors[corners[2]] | colors[corners[3]]) >>> 24) == 0) return;
            for (int corner : corners) {
                float x = corner / row * step - half, y = corner % row * step - half;
                out.addVertex(at, x * size, y * size, (float) -BarrierBlockEntity.DISTANCE).setColor(colors[corner])
                        .setUv(plain ? SPOT_U : x / 2, plain ? SPOT_V : -y / 2)
                        .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(at, 0, 0, -1);
            }
        }

        @Override
        public AABB getRenderBoundingBox(BarrierBlockEntity barrier) {
            return new AABB(barrier.getBlockPos()).inflate(5);
        }
    }

    private static final class Interceptor implements Far<InterceptorBlockEntity> {
        /** Ticks for which the head keeps looking where it shot. */
        private static final float STARE = 30;
        private static final float WIDTH = 0.05f;

        @Override
        public void render(InterceptorBlockEntity interceptor, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
            BlockState state = interceptor.getBlockState();
            boolean lit = state.getValue(InterceptorBlock.LIT);
            // The model stands up.
            Quaternionf turn = switch (state.getValue(InterceptorBlock.FACING)) {
                case UP -> turn(0, 0);
                case DOWN -> turn(180, 0);
                default -> turn(90, (int) state.getValue(InterceptorBlock.FACING).toYRot() + 180);
            };
            float yaw = interceptor.spin().angle(partialTick) * 0.25f, pitch = 0.25f;
            Vector3f aim = null;
            float since = interceptor.sinceShot(partialTick);
            if (since < STARE) {
                Vec3 middle = Vec3.atCenterOf(interceptor.getBlockPos());
                Vec3 to = Vehicles.toVehicle(interceptor.getLevel(), interceptor.getBlockPos(), interceptor.target()).subtract(middle);
                aim = new Quaternionf(turn).conjugate().transform(to.toVector3f()).sub(0, (float) InterceptorBlockEntity.HEAD, 0);
                yaw = (float) Mth.atan2(-aim.x, -aim.z);
                pitch = (float) Mth.atan2(aim.y, Mth.sqrt(aim.x * aim.x + aim.z * aim.z));
            }
            pose.pushPose();
            pose.translate(0.5, 0.5, 0.5);
            pose.mulPose(turn);
            pose.translate(0, InterceptorBlockEntity.HEAD, 0);
            pose.mulPose(Axis.YP.rotation(yaw));
            pose.mulPose(Axis.XP.rotation(pitch));
            draw(lit ? HEAD_ON : HEAD, pose, buffers, light, false);
            if (aim != null && since < InterceptorBlockEntity.FLASH_TICKS) {
                beam(pose.last(), buffers.getBuffer(RenderType.lightning()), aim.length(), 1 - since / InterceptorBlockEntity.FLASH_TICKS);
            }
            pose.popPose();
        }

        /** Two crossed strips from the barrel to where it shot, seen from both sides. */
        private static void beam(PoseStack.Pose at, VertexConsumer out, float length, float strength) {
            for (int strip = 0; strip < 2; strip++) for (int side = -1; side <= 1; side += 2) {
                float x = strip == 0 ? WIDTH * side : 0, y = strip == 0 ? 0 : WIDTH * side;
                for (int i = 0; i < 4; i++) {
                    float across = i == 0 || i == 3 ? -1 : 1, z = i < 2 ? -0.4f : -length;
                    out.addVertex(at, x * across, y * across, z).setColor(0.1f, 0.8f, 0.7f, strength);
                }
            }
        }

        @Override
        public AABB getRenderBoundingBox(InterceptorBlockEntity interceptor) {
            return new AABB(interceptor.getBlockPos()).inflate(interceptor.sinceShot(0) < STARE ? 64 : 0.5);
        }
    }

    private static final class Veil implements BlockEntityRenderer<VeilBlockEntity> {
        @Override
        public void render(VeilBlockEntity veil, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
            pose.pushPose();
            pose.translate(0.5, 0.5, 0.5);
            pose.mulPose(Axis.YP.rotation(veil.spin().angle(partialTick) * 0.35f));
            draw(veil.getBlockState().getValue(VeilBlock.LIT) ? VANES_ON : VANES, pose, buffers, light, false);
            pose.popPose();
        }
    }
}
