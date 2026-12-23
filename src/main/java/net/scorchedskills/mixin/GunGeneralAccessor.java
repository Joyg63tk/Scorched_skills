package net.scorchedskills.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import top.ribs.scguns.common.FireMode;
import top.ribs.scguns.common.Gun;

/** Lets FireModes set the fire mode on its own copy of a gun's stats. */
@Mixin(value = Gun.General.class, remap = false)
public interface GunGeneralAccessor {
    @Accessor("fireMode")
    void scorched_skills$setFireMode(FireMode mode);
}
