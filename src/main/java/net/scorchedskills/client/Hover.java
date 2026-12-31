package net.scorchedskills.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import net.scorchedskills.ScorchedSkills;
import net.scorchedskills.armor.Hexslinger;

/** Lightfoot Boots. The server takes the player's gravity and the mana; the speed they already fall with is up to their own client. */
final class Hover {
    private static final double SLOWS = 0.5;

    private Hover() {}

    static void tick(Minecraft mc) {
        LocalPlayer player = mc.player;
        AttributeInstance gravity = player == null || player.onGround() ? null : player.getAttribute(Attributes.GRAVITY);
        if (gravity == null || !gravity.hasModifier(ScorchedSkills.id("armor_set/" + Hexslinger.HOVER))) return;
        Vec3 speed = player.getDeltaMovement();
        player.setDeltaMovement(speed.x, speed.y * SLOWS, speed.z);
        player.resetFallDistance();
    }
}
