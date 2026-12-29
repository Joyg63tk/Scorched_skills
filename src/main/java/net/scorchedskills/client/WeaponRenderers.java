package net.scorchedskills.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.scorchedskills.client.DefenseRenderers.Far;
import net.scorchedskills.core.Vehicles;
import net.scorchedskills.weapon.LanceBlock;
import net.scorchedskills.weapon.LanceBlockEntity;
import net.scorchedskills.weapon.MortarBlock;
import net.scorchedskills.weapon.MortarBlockEntity;
import net.scorchedskills.weapon.MortarShell;
import net.scorchedskills.weapon.RepeaterBlock;
import net.scorchedskills.weapon.RepeaterBlockEntity;
import net.scorchedskills.weapon.WeaponBlockEntity;
import net.scorchedskills.weapon.WeaponContent;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import static net.scorchedskills.client.DefenseRenderers.turn;
import static net.scorchedskills.client.MachineRenderers.draw;
import static net.scorchedskills.client.MachineRenderers.model;

/** Draws the parts of mounted weapons that aim, turn and recoil, and their shots. */
final class WeaponRenderers {
    private static final ModelResourceLocation HEAD = model("soul_repeater_head"), HEAD_ON = model("soul_repeater_head_on"),
            BARRELS = model("soul_repeater_barrels"), BARRELS_ON = model("soul_repeater_barrels_on"),
            LENS = model("arcana_lance_lens"), LENS_ON = model("arcana_lance_lens_on"), COIL = model("arcana_lance_rings"), COIL_ON = model("arcana_lance_rings_on"),
            BARREL = model("gravity_mortar_barrel"), BARREL_ON = model("gravity_mortar_barrel_on"), SHELL = model("gravity_mortar_shell");
    /** How far from a weapon its shots are still drawn. */
    private static final double SHOT_SIGHT = 100;

    private WeaponRenderers() {}

    static void registerModels(ModelEvent.RegisterAdditional event) {
        for (ModelResourceLocation model : new ModelResourceLocation[]{HEAD, HEAD_ON, BARRELS, BARRELS_ON, LENS, LENS_ON, COIL, COIL_ON, BARREL, BARREL_ON, SHELL}) event.register(model);
    }

    static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(WeaponContent.REPEATER_ENTITY.get(), context -> new Repeater());
        event.registerBlockEntityRenderer(WeaponContent.LANCE_ENTITY.get(), context -> new Lance());
        event.registerBlockEntityRenderer(WeaponContent.MORTAR_ENTITY.get(), context -> new Mortar());
        event.registerEntityRenderer(WeaponContent.MORTAR_SHELL.get(), Shell::new);
        event.registerEntityRenderer(WeaponContent.GUNNER_SEAT.get(), NoopRenderer::new);
    }

    /** Turns something that stands up and faces north on a mount that is itself turned, so that it points this way. */
    private static void aim(PoseStack pose, Quaternionf mount, Vec3 way) {
        Vector3f aim = new Quaternionf(mount).conjugate().transform(way.toVector3f());
        pose.mulPose(mount);
        pose.mulPose(Axis.YP.rotation((float) Mth.atan2(-aim.x, -aim.z)));
        pose.mulPose(Axis.XP.rotation((float) Mth.atan2(aim.y, Mth.sqrt(aim.x * aim.x + aim.z * aim.z))));
    }

    /** A beam from the end of the barrel to where the last shot went. The pose is at the weapon's pivot, but not turned. */
    private static void beam(WeaponBlockEntity weapon, double start, PoseStack pose, VertexConsumer out, float width, int color, float strength) {
        Vector3f to = Vehicles.toVehicle(weapon.getLevel(), weapon.getBlockPos(), weapon.target()).subtract(weapon.pivot()).toVector3f();
        float length = to.length();
        if (length <= start) return;
        pose.pushPose();
        pose.mulPose(new Quaternionf().rotationTo(new Vector3f(0, 0, -1), to));
        PoseStack.Pose at = pose.last();
        float red = (color >> 16 & 255) / 255f, green = (color >> 8 & 255) / 255f, blue = (color & 255) / 255f;
        for (int strip = 0; strip < 2; strip++) for (int side = -1; side <= 1; side += 2) {
            float x = strip == 0 ? width * side : 0, y = strip == 0 ? 0 : width * side;
            for (int i = 0; i < 4; i++) {
                float across = i == 0 || i == 3 ? -1 : 1, z = i < 2 ? (float) -start : -length;
                out.addVertex(at, x * across, y * across, z).setColor(red, green, blue, strength);
            }
        }
        pose.popPose();
    }

    private static AABB reach(WeaponBlockEntity weapon, float ticks, double size) {
        return new AABB(weapon.getBlockPos()).inflate(weapon.sinceShot(0) < ticks ? SHOT_SIGHT : size);
    }

    private static final class Repeater implements Far<RepeaterBlockEntity> {
        private static final float FLASH = 3, RECOIL = 4;

        @Override
        public void render(RepeaterBlockEntity repeater, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
            BlockState state = repeater.getBlockState();
            boolean lit = state.getValue(RepeaterBlock.LIT);
            Direction up = state.getValue(RepeaterBlock.FACING);
            // The model stands up.
            Quaternionf mount = switch (up) {
                case UP -> turn(0, 0);
                case DOWN -> turn(180, 0);
                default -> turn(90, (int) up.toYRot() + 180);
            };
            float since = repeater.sinceShot(partialTick);
            pose.pushPose();
            pose.translate(0.5 + up.getStepX() * RepeaterBlockEntity.HEAD, 0.5 + up.getStepY() * RepeaterBlockEntity.HEAD, 0.5 + up.getStepZ() * RepeaterBlockEntity.HEAD);
            if (since < FLASH) beam(repeater, 0.9, pose, buffers.getBuffer(RenderType.lightning()), 0.045f, 0xB45CFF, 1 - since / FLASH);
            aim(pose, mount, repeater.aim(partialTick));
            draw(lit ? HEAD_ON : HEAD, pose, buffers, light, false);
            pose.translate(0, 0, since < RECOIL ? 0.12f * (1 - since / RECOIL) : 0);
            pose.mulPose(Axis.ZP.rotation(repeater.spin().angle(partialTick) * 5));
            draw(lit ? BARRELS_ON : BARRELS, pose, buffers, light, false);
            pose.popPose();
        }

        @Override
        public AABB getRenderBoundingBox(RepeaterBlockEntity repeater) {
            return reach(repeater, FLASH, 1);
        }
    }

    private static final class Lance implements Far<LanceBlockEntity> {
        private static final float FLASH = 12;
        private static final int COILS = 3;

        @Override
        public void render(LanceBlockEntity lance, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
            BlockState state = lance.getBlockState();
            if (state.getValue(LanceBlock.PART) != LanceBlock.Part.MUZZLE) return;
            Direction facing = state.getValue(LanceBlock.FACING);
            float charge = lance.charge(partialTick), since = lance.sinceShot(partialTick);
            Quaternionf turn = switch (facing) {
                case UP -> turn(270, 0);
                case DOWN -> turn(90, 0);
                default -> turn(0, (int) facing.toYRot() + 180);
            };
            pose.pushPose();
            pose.translate(0.5, 0.5, 0.5);
            if (since < FLASH) {
                float left = 1 - since / FLASH;
                VertexConsumer out = buffers.getBuffer(RenderType.lightning());
                beam(lance, 0.7, pose, out, 0.28f * left, 0x9A3CFF, 0.7f * left);
                beam(lance, 0.7, pose, out, 0.12f * left, 0xEAD8FF, left);
            }
            pose.pushPose();
            // From the breech to the muzzle, and faster the more it is charged.
            for (int i = 0; i < COILS; i++) {
                double back = COILS - i;
                boolean on = charge * COILS >= i + 1 || since < FLASH / 2;
                pose.pushPose();
                pose.translate(-facing.getStepX() * back, -facing.getStepY() * back, -facing.getStepZ() * back);
                pose.mulPose(turn);
                pose.mulPose(Axis.ZP.rotation(lance.spin().angle(partialTick) * (i % 2 == 0 ? 0.5f : -0.5f)));
                draw(on ? COIL_ON : COIL, pose, buffers, on ? LightTexture.FULL_BRIGHT : light, false);
                pose.popPose();
            }
            pose.popPose();
            // Relative to a mount that points ahead: the muzzle turns by little, so it never comes near a pole.
            aim(pose, turn, lance.aim(partialTick));
            pose.translate(0, 0, since < FLASH ? 0.15f * (1 - since / FLASH) : 0);
            draw(charge > 0.05f || since < FLASH ? LENS_ON : LENS, pose, buffers, light, false);
            pose.popPose();
        }

        @Override
        public AABB getRenderBoundingBox(LanceBlockEntity lance) {
            return reach(lance, FLASH, LanceBlockEntity.LENGTH);
        }
    }

    private static final class Mortar implements Far<MortarBlockEntity> {
        /** The barrel drops back at once and takes this long to come up again. */
        private static final float RECOIL = 14;

        @Override
        public void render(MortarBlockEntity mortar, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
            BlockState state = mortar.getBlockState();
            if (state.getValue(MortarBlock.PART) != MortarBlock.Part.BACK_LEFT) return;
            Vec3 pivot = mortar.pivot().subtract(Vec3.atLowerCornerOf(mortar.getBlockPos()));
            Vec3 aim = mortar.aim(partialTick);
            float since = mortar.sinceShot(partialTick);
            pose.pushPose();
            pose.translate(pivot.x, pivot.y, pivot.z);
            aim(pose, turn(0, 0), aim);
            pose.translate(0, 0, since < RECOIL ? 0.35f * Mth.square(1 - since / RECOIL) : 0);
            draw(state.getValue(MortarBlock.LIT) ? BARREL_ON : BARREL, pose, buffers, light, false);
            float load = mortar.load(partialTick);
            if (load > 0.1f) {
                // The next shell comes up in the barrel.
                pose.translate(0, 0, -0.3 - 0.7 * load);
                pose.scale(0.8f, 0.8f, 0.8f);
                draw(SHELL, pose, buffers, LightTexture.FULL_BRIGHT, false);
            }
            pose.popPose();
        }

        @Override
        public AABB getRenderBoundingBox(MortarBlockEntity mortar) {
            return reach(mortar, 0, 3);
        }
    }

    private static final class Shell extends EntityRenderer<MortarShell> {
        Shell(EntityRendererProvider.Context context) {
            super(context);
        }

        @Override
        public void render(MortarShell shell, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
            float age = shell.tickCount + partialTick;
            pose.pushPose();
            pose.translate(0, shell.getBbHeight() / 2, 0);
            pose.mulPose(Axis.YP.rotation(age * 0.4f));
            pose.mulPose(Axis.XP.rotation(age * 0.3f));
            float size = shell.isPulling() ? 1.6f + 0.4f * Mth.sin(age * 1.5f) : 1;
            pose.scale(size, size, size);
            draw(SHELL, pose, buffers, LightTexture.FULL_BRIGHT, false);
            pose.popPose();
        }

        @Override
        public ResourceLocation getTextureLocation(MortarShell shell) {
            return InventoryMenu.BLOCK_ATLAS;
        }
    }
}
