package net.scorchedskills.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.phys.Vec3;
import net.scorchedskills.armor.ArmorContent;
import net.scorchedskills.event.Movement;
import net.scorchedskills.network.ModNetwork;

/** The second jump of Spring Heels. Players move themselves on their own client, so it happens here. */
final class DoubleJump {
    private static final double SPEED = 0.5;

    private static boolean held, wasInAir, used;

    private DoubleJump() {}

    static void tick(Minecraft mc) {
        LocalPlayer player = mc.player;
        if (player == null) return;
        boolean down = player.input.jumping, pressed = down && !held;
        held = down;
        // The press that left the ground is not one in the air.
        boolean inAir = !player.onGround() && !player.isInWater() && !player.isInLava() && !player.onClimbable();
        if (!inAir) used = false;
        if (pressed && inAir && wasInAir && !used && canJump(player)) {
            used = true;
            Vec3 speed = player.getDeltaMovement();
            player.setDeltaMovement(speed.x, SPEED, speed.z);
            player.resetFallDistance();
            ModNetwork.sendDoubleJump();
        }
        wasInAir = inAir;
    }

    /** Those who can fly do that with the same key. */
    private static boolean canJump(LocalPlayer player) {
        return player.getItemBySlot(EquipmentSlot.FEET).is(ArmorContent.SPRING_HEELS.get()) && !player.getAbilities().mayfly && !player.isSpectator()
                && Movement.isFree(player) && !player.isFallFlying() && !player.getItemBySlot(EquipmentSlot.CHEST).canElytraFly(player);
    }
}
