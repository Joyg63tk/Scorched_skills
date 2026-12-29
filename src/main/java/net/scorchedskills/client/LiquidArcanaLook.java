package net.scorchedskills.client;

import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;

/** Liquid Arcana and the fuels made from it are water with a tint. */
record LiquidArcanaLook(int tint) implements IClientFluidTypeExtensions {
    static final LiquidArcanaLook LIQUID_ARCANA = new LiquidArcanaLook(0xF0B05CFF);

    private static final ResourceLocation STILL = ResourceLocation.withDefaultNamespace("block/water_still");
    private static final ResourceLocation FLOWING = ResourceLocation.withDefaultNamespace("block/water_flow");

    @Override
    public ResourceLocation getStillTexture() {
        return STILL;
    }

    @Override
    public ResourceLocation getFlowingTexture() {
        return FLOWING;
    }

    @Override
    public int getTintColor() {
        return tint;
    }
}
