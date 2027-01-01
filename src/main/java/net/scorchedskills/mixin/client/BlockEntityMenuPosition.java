package net.scorchedskills.mixin.client;

import dev.shadowsoffire.placebo.menu.BlockEntityMenu;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.gen.Accessor;

@Pseudo
@Mixin(value = BlockEntityMenu.class, remap = false)
public interface BlockEntityMenuPosition {
    @Accessor("pos")
    BlockPos scorchedSkills$pos();
}
