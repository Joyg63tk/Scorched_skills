package net.scorchedskills.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.material.FogType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderBlockScreenEffectEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.scorchedskills.ScorchedSkills;
import net.scorchedskills.armor.ArmorContent;
import net.scorchedskills.armor.ArmorSet;

/** What the helmets of the Stoker and the Stormrider show. The client knows who burns by itself. */
@EventBusSubscriber(modid = ScorchedSkills.MODID, value = Dist.CLIENT)
public final class SetVision {
    private static final double BURNING_RANGE = 24;
    private static final int BURNING = 0xFF5A1E;
    private static final float LAVA_NEAR = 4, LAVA_FAR = 48;

    private SetVision() {}

    private static boolean wearsMask() {
        LocalPlayer player = Minecraft.getInstance().player;
        return player != null && player.getItemBySlot(EquipmentSlot.HEAD).is(ArmorContent.FURNACE_MASK.get());
    }

    public static boolean isBurningEnemy(Entity entity) {
        return entity instanceof Enemy && entity instanceof LivingEntity living && living.isAlive() && entity.isOnFire() && wearsMask()
                && entity.distanceToSqr(Minecraft.getInstance().player) <= BURNING_RANGE * BURNING_RANGE && !entity.isInvisibleTo(Minecraft.getInstance().player);
    }

    /** The outline's color, or -1 to leave it alone. */
    public static int outlineColor(Entity entity) {
        return !isBurningEnemy(entity) || entity.getTeam() != null && entity.getTeam().getColor().getColor() != null ? -1 : BURNING;
    }

    @SubscribeEvent
    public static void onFog(ViewportEvent.RenderFog event) {
        if (event.getCamera().getFluidInCamera() != FogType.LAVA || !wearsMask()) return;
        event.setNearPlaneDistance(LAVA_NEAR);
        event.setFarPlaneDistance(LAVA_FAR);
        event.setCanceled(true);
    }

    /** The flames over the screen would hide what the fog no longer does. */
    @SubscribeEvent
    public static void onScreenEffect(RenderBlockScreenEffectEvent event) {
        if (event.getOverlayType() == RenderBlockScreenEffectEvent.OverlayType.FIRE && event.getPlayer().isInLava() && wearsMask()) event.setCanceled(true);
    }

    /** An arrow for each mob that is after the player from out of view, around the middle of the screen. */
    static void renderStalkers(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || ArmorVision.stalkers().isEmpty()) return;
        Camera camera = mc.gameRenderer.getMainCamera();
        double tall = Math.tan(Math.toRadians(mc.options.fov().get() / 2.0)), wide = tall * g.guiWidth() / g.guiHeight();
        float edge = (float) Math.toDegrees(Math.atan(wide)), partialTick = delta.getGameTimeDeltaPartialTick(false);
        PoseStack pose = g.pose();
        for (int id : ArmorVision.stalkers()) {
            Entity mob = mc.level.getEntity(id);
            if (mob == null) continue;
            var to = mob.getPosition(partialTick).subtract(camera.getPosition());
            float turn = Mth.wrapDegrees((float) Math.toDegrees(Math.atan2(-to.x, to.z)) - camera.getYRot());
            if (Math.abs(turn) <= edge) continue;
            double angle = Math.toRadians(turn);
            pose.pushPose();
            pose.translate(g.guiWidth() / 2.0 + Math.sin(angle) * g.guiWidth() * 0.36, g.guiHeight() / 2.0 - Math.cos(angle) * g.guiHeight() * 0.24, 0);
            pose.mulPose(Axis.ZP.rotationDegrees(turn));
            // An arrowhead that points up before it is turned, with a dark rim.
            for (int row = 0; row < 8; row++) g.fill(-row - 1, row - 5, row + 1, row - 4, 0xC0101828);
            for (int row = 0; row < 6; row++) g.fill(-row, row - 3, row, row - 2, 0xFF000000 | ArmorSet.STORMRIDER.color());
            pose.popPose();
        }
    }
}
