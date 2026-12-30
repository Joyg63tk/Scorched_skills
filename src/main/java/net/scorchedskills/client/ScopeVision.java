package net.scorchedskills.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.scorchedskills.SkillsConfig;
import net.scorchedskills.compat.ScorchedGunsCompat;
import net.scorchedskills.scope.Vision;
import net.scorchedskills.scope.VisionScopeItem;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;

import java.util.HashSet;
import java.util.Set;

/** What the player sees through a vision scope. Nothing here reaches other players or the server. */
public final class ScopeVision {
    private static final int HOSTILE = 0xFF4A3D, PLAYER = 0x4FC3FF, OTHER = 0xFFD166;
    /** How much brighter or darker night vision gets each tick, so that it fades in while the gun comes up. */
    private static final float FADE = 0.25f;
    /** For mods and shader packs that ask how long the effect lasts. Long enough not to blink. */
    private static final MobEffectInstance NIGHT_VISION = new MobEffectInstance(MobEffects.NIGHT_VISION, 1200, 0, false, false, false);

    private static boolean powered;
    private static float night, lastNight;
    private static Set<Entity> highlighted = Set.of();

    private ScopeVision() {}

    /** The server says whether the player is paying for the scope. */
    public static void setPowered(boolean on) {
        powered = on;
    }

    public static void clear() {
        powered = false;
        night = lastNight = 0;
        highlighted = Set.of();
    }

    public static void tick(Minecraft mc) {
        LocalPlayer player = mc.player;
        Vision vision = powered && player != null && mc.level != null && mc.options.getCameraType().isFirstPerson() && mc.getCameraEntity() == player
                && ScorchedGunsCompat.isAiming(player) ? VisionScopeItem.on(player.getMainHandItem()) : null;
        lastNight = night;
        night = Mth.clamp(night + (vision == Vision.NIGHT ? FADE : -FADE), 0, 1);
        highlighted = vision == Vision.HIGHLIGHT ? targets(mc, player) : Set.of();
    }

    private static Set<Entity> targets(Minecraft mc, LocalPlayer player) {
        double range = SkillsConfig.SEEKER_RANGE.get();
        boolean walls = SkillsConfig.SEEKER_THROUGH_WALLS.get();
        Set<Entity> out = new HashSet<>();
        for (Entity e : mc.level.entitiesForRendering()) {
            // Whoever hides with invisibility stays hidden.
            if (e instanceof LivingEntity && !(e instanceof ArmorStand) && e != player && e.isAlive() && !e.isSpectator() && !e.isInvisibleTo(player)
                    && e.distanceToSqr(player) <= range * range && (walls || player.hasLineOfSight(e))) out.add(e);
        }
        return out;
    }

    public static boolean isHighlighted(Entity entity) {
        return !highlighted.isEmpty() && highlighted.contains(entity);
    }

    /** The outline's color, or -1 to leave it alone: other entities and members of a team with a color keep theirs. */
    public static int outlineColor(Entity entity) {
        if (!isHighlighted(entity) || entity.getTeam() != null && entity.getTeam().getColor().getColor() != null) return -1;
        return entity instanceof Enemy ? HOSTILE : entity instanceof Player ? PLAYER : OTHER;
    }

    /** Night vision from the scope for this entity, or null. */
    @Nullable
    public static MobEffectInstance nightVision(LivingEntity entity) {
        return (night > 0 || lastNight > 0) && entity == Minecraft.getInstance().player ? NIGHT_VISION : null;
    }

    public static float nightStrength(float partialTick) {
        return Mth.lerp(partialTick, lastNight, night);
    }

    /** Colors the view green, below the rest of the HUD. */
    public static void renderTint(GuiGraphics g, DeltaTracker delta) {
        float strength = nightStrength(delta.getGameTimeDeltaPartialTick(false));
        if (strength <= 0) return;
        g.flush();
        // Multiplies what is on the screen by this color.
        float r = 1 - 0.68f * strength, b = 1 - 0.72f * strength;
        RenderSystem.enableBlend();
        RenderSystem.disableDepthTest();
        RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.DST_COLOR, GlStateManager.DestFactor.ZERO, GlStateManager.SourceFactor.ZERO, GlStateManager.DestFactor.ONE);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        Matrix4f at = g.pose().last().pose();
        BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        buffer.addVertex(at, 0, 0, 0).setColor(r, 1f, b, 1f);
        buffer.addVertex(at, 0, g.guiHeight(), 0).setColor(r, 1f, b, 1f);
        buffer.addVertex(at, g.guiWidth(), g.guiHeight(), 0).setColor(r, 1f, b, 1f);
        buffer.addVertex(at, g.guiWidth(), 0, 0).setColor(r, 1f, b, 1f);
        BufferUploader.drawWithShader(buffer.buildOrThrow());
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableDepthTest();
    }
}
