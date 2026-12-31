package net.scorchedskills.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.scorchedskills.ScorchedSkills;
import net.scorchedskills.armor.Aegis;
import net.scorchedskills.armor.ArmorSet;

/** A golden sphere of panes around its owner. It unfolds from the top and is faint where it is looked at straight on. */
final class AegisRenderer extends EntityRenderer<Aegis> {
    private static final ResourceLocation TEXTURE = ScorchedSkills.id("textures/entity/aegis.png");
    private static final int ROWS = 12, COLUMNS = 24, UNFOLD = 8, FADE = 10;

    AegisRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(Aegis dome, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        float age = dome.tickCount + partialTick;
        float open = Mth.clamp(age / UNFOLD, 0, 1), strength = Mth.clamp((Aegis.LIFE - age) / FADE, 0, 1);
        if (strength <= 0) return;
        Entity owner = dome.drawnOwner();
        Vec3 at = dome.getPosition(partialTick), shift = owner == null ? Vec3.ZERO : owner.getPosition(partialTick).subtract(at);
        // Seen from the middle of the sphere, to tell its edge from its face.
        Vec3 center = at.add(shift).add(0, 1, 0), eye = entityRenderDispatcher.camera.getPosition().subtract(center);
        boolean inside = eye.length() < Aegis.RADIUS;
        VertexConsumer out = buffers.getBuffer(RenderType.entityTranslucentEmissive(TEXTURE));
        pose.pushPose();
        pose.translate(shift.x, shift.y + 1, shift.z);
        float turn = age * 0.004f;
        int rows = Mth.ceil(ROWS * open);
        for (int row = 0; row < rows; row++) for (int column = 0; column < COLUMNS; column++) {
            corner(pose.last(), out, row, column, turn, strength, eye, inside);
            corner(pose.last(), out, row + 1, column, turn, strength, eye, inside);
            corner(pose.last(), out, row + 1, column + 1, turn, strength, eye, inside);
            corner(pose.last(), out, row, column + 1, turn, strength, eye, inside);
        }
        pose.popPose();
    }

    private static void corner(PoseStack.Pose at, VertexConsumer out, int row, int column, float turn, float strength, Vec3 eye, boolean inside) {
        double down = Math.PI * row / ROWS, around = 2 * Math.PI * column / COLUMNS + turn;
        Vec3 normal = new Vec3(Math.sin(down) * Math.cos(around), Math.cos(down), Math.sin(down) * Math.sin(around));
        Vec3 point = normal.scale(Aegis.RADIUS);
        double facing = Math.abs(eye.subtract(point).normalize().dot(normal));
        float alpha = inside ? 0.16f : 0.2f + 0.6f * (float) Math.pow(1 - facing, 2);
        out.addVertex(at, (float) point.x, (float) point.y, (float) point.z)
                .setColor((int) (255 * alpha * strength) << 24 | ArmorSet.PALADIN.color())
                .setUv(column / 2f, row / 2f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(at, 0, 1, 0);
    }

    @Override
    public ResourceLocation getTextureLocation(Aegis dome) {
        return TEXTURE;
    }
}
