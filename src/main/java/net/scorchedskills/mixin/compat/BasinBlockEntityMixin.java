package net.scorchedskills.mixin.compat;

import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.fluid.SmartFluidTankBehaviour;
import com.simibubi.create.foundation.fluid.SmartFluidTank;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.scorchedskills.core.SoulCoreContent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

/**
 * A basin only holds 1,000 mB of a result and skips recipes that make more, such as melting Crystallized Arcana.
 * This makes room for one such result of liquid Arcana. Does nothing without Create.
 */
@Pseudo
@Mixin(BasinBlockEntity.class)
public abstract class BasinBlockEntityMixin {
    @Shadow
    protected SmartFluidTankBehaviour outputTank;

    @Inject(method = "acceptFluidOutputsIntoBasin", at = @At("HEAD"), require = 0)
    private void scorchedSkills$fitLiquidArcana(List<FluidStack> outputs, boolean simulate, IFluidHandler target, CallbackInfoReturnable<Boolean> cir) {
        if (target != outputTank.getCapability()) return;
        SmartFluidTank tank = outputTank.getPrimaryHandler();
        for (FluidStack output : outputs) {
            if (output.is(SoulCoreContent.LIQUID_SOURCE.get()) && output.getAmount() > tank.getCapacity()) tank.setCapacity(output.getAmount());
        }
    }
}
