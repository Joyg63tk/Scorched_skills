package net.scorchedskills.mixin.client;

import dev.shadowsoffire.apotheosis.affix.augmenting.AugmentingScreen;
import dev.shadowsoffire.apotheosis.client.SimpleTexButton;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.gen.Accessor;

@Pseudo
@Mixin(value = AugmentingScreen.class, remap = false)
public interface AugmentingScreenButtons {
    @Accessor("upgradeBtn")
    SimpleTexButton scorchedSkills$upgrade();

    @Accessor("rerollBtn")
    SimpleTexButton scorchedSkills$reroll();
}
