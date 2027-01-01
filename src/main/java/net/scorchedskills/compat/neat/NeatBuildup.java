package net.scorchedskills.compat.neat;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.scorchedskills.worldtier.TraitView;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.scorchedskills.ScorchedSkills;
import net.scorchedskills.element.BuildupView;
import net.scorchedskills.element.Element;
import org.joml.Matrix4f;
import vazkii.neat.NeatConfig;

import java.util.List;

/** The traits of a mob and, above them, an icon with a percentage for each status that builds up, above Neat's plate. Only loaded with Neat. */
public final class NeatBuildup {
    /** All icons next to each other, in the order of Element. Made by tools/status_icons.py. */
    private static final ResourceLocation ICONS = ScorchedSkills.id("textures/gui/status_icons.png");
    private static final float ICON = 8, TEXT_SCALE = 0.6f, TEXT_GAP = 0.5f, GAP = 3;
    /** More of them go into another row. */
    private static final int PER_ROW = 3;

    private NeatBuildup() {}

    /** In Neat's own units: its health bar is centered on 0, and its plate starts above that. Below the plate is the creature's head. */
    public static void render(Entity entity, PoseStack pose, MultiBufferSource buffers) {
        List<BuildupView.Bar> all = BuildupView.of(entity);
        TraitView traits = TraitView.of(entity);
        if (all.isEmpty() && traits.traits().isEmpty()) return;
        NeatConfig.ConfigAccess config = NeatConfig.instance;
        // As high as Neat's background, which leaves room for the name, or the numbers without one.
        float y = -config.backgroundHeight() + (config.showEntityName() ? 0 : 4) - 1 - ICON;
        if (!traits.traits().isEmpty()) {
            Component line = traits.line();
            pose.pushPose();
            pose.translate(-Minecraft.getInstance().font.width(line) * TEXT_SCALE / 2, y + ICON - 7 * TEXT_SCALE - 0.5f, 0);
            pose.scale(TEXT_SCALE, TEXT_SCALE, TEXT_SCALE);
            Minecraft.getInstance().font.drawInBatch(line, 0, 0, 0xFFFFFFFF, false, pose.last().pose(), buffers, Font.DisplayMode.NORMAL, 0x60000000, LightTexture.FULL_BRIGHT);
            pose.popPose();
            y -= 7 * TEXT_SCALE + 2;
        }
        for (int from = 0; from < all.size(); from += PER_ROW) {
            row(all.subList(from, Math.min(all.size(), from + PER_ROW)), y, pose, buffers);
            y -= ICON + 1;
        }
    }

    private static void row(List<BuildupView.Bar> row, float y, PoseStack pose, MultiBufferSource buffers) {
        Font font = Minecraft.getInstance().font;
        float width = -GAP;
        for (BuildupView.Bar bar : row) width += ICON + TEXT_GAP + font.width(text(bar)) * TEXT_SCALE + GAP;
        // All icons first: every change of texture is another draw call.
        VertexConsumer icons = buffers.getBuffer(RenderType.text(ICONS));
        float x = -width / 2;
        for (BuildupView.Bar bar : row) {
            icon(icons, pose.last().pose(), bar.element(), x, y);
            x += ICON + TEXT_GAP + font.width(text(bar)) * TEXT_SCALE + GAP;
        }
        x = -width / 2;
        for (BuildupView.Bar bar : row) {
            pose.pushPose();
            pose.translate(x + ICON + TEXT_GAP, y + (ICON - 7 * TEXT_SCALE) / 2, 0);
            pose.scale(TEXT_SCALE, TEXT_SCALE, TEXT_SCALE);
            // The dark box keeps it readable against the sky.
            font.drawInBatch(text(bar), 0, 0, 0xFFFFFFFF, false, pose.last().pose(), buffers, Font.DisplayMode.NORMAL, 0x60000000, LightTexture.FULL_BRIGHT);
            pose.popPose();
            x += ICON + TEXT_GAP + font.width(text(bar)) * TEXT_SCALE + GAP;
        }
    }

    private static String text(BuildupView.Bar bar) {
        return Math.round(bar.fill() * 100) + "%";
    }

    private static void icon(VertexConsumer quads, Matrix4f at, Element element, float x, float y) {
        float u = (float) element.ordinal() / Element.values().length, u2 = (element.ordinal() + 1f) / Element.values().length;
        quads.addVertex(at, x, y, 0).setColor(-1).setUv(u, 0).setLight(LightTexture.FULL_BRIGHT);
        quads.addVertex(at, x, y + ICON, 0).setColor(-1).setUv(u, 1).setLight(LightTexture.FULL_BRIGHT);
        quads.addVertex(at, x + ICON, y + ICON, 0).setColor(-1).setUv(u2, 1).setLight(LightTexture.FULL_BRIGHT);
        quads.addVertex(at, x + ICON, y, 0).setColor(-1).setUv(u2, 0).setLight(LightTexture.FULL_BRIGHT);
    }
}
