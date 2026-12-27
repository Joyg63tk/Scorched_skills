package net.scorchedskills.client;

import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;

/** Liquid Arcana is water with a violet tint. */
final class LiquidArcanaLook implements IClientFluidTypeExtensions {
    static final LiquidArcanaLook INSTANCE = new LiquidArcanaLook();

    private static final ResourceLocation STILL = ResourceLocation.withDefaultNamespace("block/water_still");
    private static final ResourceLocation FLOWING = ResourceLocation.withDefaultNamespace("block/water_flow");
    private static final int TINT = 0xF0B05CFF;

    private LiquidArcanaLook() {}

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
        return TINT;
    }
}
