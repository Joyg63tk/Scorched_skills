package net.scorchedskills.gadget;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.scorchedskills.ScorchedSkills;

import java.util.function.Supplier;

/** What active talents set down in the world, and the flash of a lightning strike. */
public final class Gadgets {
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, ScorchedSkills.MODID);

    public static final Supplier<EntityType<ClockworkSentry>> CLOCKWORK_SENTRY = register("clockwork_sentry", ClockworkSentry::new, 0.7f, 1f);
    public static final Supplier<EntityType<BoilerPlate>> BOILER_PLATE = register("boiler_plate", BoilerPlate::new, 3f, 2.25f);
    public static final Supplier<EntityType<SatchelCharge>> SATCHEL_CHARGE = register("satchel_charge", SatchelCharge::new, 0.5f, 0.5f);
    public static final Supplier<EntityType<TinDouble>> TIN_DOUBLE = register("tin_double", TinDouble::new, 0.6f, 1.8f);
    public static final Supplier<EntityType<StrikeBolt>> STRIKE_BOLT = register("strike_bolt", StrikeBolt::new, 0f, 0f);

    private Gadgets() {}

    private static <T extends Entity> Supplier<EntityType<T>> register(String name, EntityType.EntityFactory<T> factory, float width, float height) {
        return ENTITIES.register(name, () -> EntityType.Builder.of(factory, MobCategory.MISC).sized(width, height)
                .noSave().noSummon().fireImmune().clientTrackingRange(6).updateInterval(1).build(name));
    }

    public static void register(IEventBus modBus) {
        ENTITIES.register(modBus);
        modBus.addListener(EntityAttributeCreationEvent.class, event ->
                event.put(TIN_DOUBLE.get(), LivingEntity.createLivingAttributes().build()));
    }
}
