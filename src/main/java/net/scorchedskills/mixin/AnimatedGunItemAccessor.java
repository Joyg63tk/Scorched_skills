package net.scorchedskills.mixin;

import net.minecraft.sounds.SoundEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import top.ribs.scguns.item.animated.AnimatedGunItem;

/** The sounds a gun's reload animation plays, for off-hand reloads that run without the animation. */
@Mixin(value = AnimatedGunItem.class, remap = false)
public interface AnimatedGunItemAccessor {
    @Accessor("reloadSoundMagOut")
    SoundEvent scorched_skills$magOut();

    @Accessor("reloadSoundMagIn")
    SoundEvent scorched_skills$magIn();
}
