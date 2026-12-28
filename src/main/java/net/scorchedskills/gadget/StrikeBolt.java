package net.scorchedskills.gadget;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.level.Level;

/** The flash of a lightning strike. Only for show: none of what a real bolt does to the world, the sky or advancements. */
public class StrikeBolt extends LightningBolt {
    private static final int LIFE = 8;

    public StrikeBolt(EntityType<? extends StrikeBolt> type, Level level) {
        super(type, level);
        setVisualOnly(true);
    }

    @Override
    public void tick() {
        baseTick();
        if (level().isClientSide) {
            // A new shape now and then makes it flicker.
            if (tickCount % 3 == 0) seed = random.nextLong();
        } else if (tickCount >= LIFE) {
            discard();
        }
    }
}
