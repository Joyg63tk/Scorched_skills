package net.scorchedskills.compat.create.ponder;

import com.simibubi.create.infrastructure.ponder.AllCreatePonderTags;
import net.createmod.ponder.api.registration.MultiTagBuilder;
import net.createmod.ponder.api.registration.PonderPlugin;
import net.createmod.ponder.api.registration.PonderSceneRegistrationHelper;
import net.createmod.ponder.api.registration.PonderTagRegistrationHelper;
import net.createmod.ponder.foundation.PonderIndex;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ItemLike;
import net.scorchedskills.ScorchedSkills;
import net.scorchedskills.compat.create.CreateContent;
import net.scorchedskills.core.SoulCoreContent;
import net.scorchedskills.defense.DefenseContent;
import net.scorchedskills.fuel.FuelContent;
import net.scorchedskills.lift.LiftContent;
import net.scorchedskills.lift.VehiclePhysics;
import net.scorchedskills.machine.MachineContent;
import net.scorchedskills.material.MagitekContent;
import net.scorchedskills.weapon.WeaponContent;

/**
 * Create's ponder scenes for the machines and multiblocks. What each scene starts from is a structure in
 * assets/scorched_skills/ponder, written by tools/ponder_schematics.py. The texts in the scenes are only what the language
 * files fall back on: players read scorched_skills.ponder.* from those, numbered in the order the scene shows them.
 */
public final class ArcanaPonders implements PonderPlugin {
    public static final ResourceLocation ARCANA = ScorchedSkills.id("arcana_machines");

    private ArcanaPonders() {}

    public static void register() {
        PonderIndex.addPlugin(new ArcanaPonders());
    }

    @Override
    public String getModId() {
        return ScorchedSkills.MODID;
    }

    @Override
    public void registerScenes(PonderSceneRegistrationHelper<ResourceLocation> helper) {
        PonderSceneRegistrationHelper<ItemLike> scenes = helper.withKeyFunction(ArcanaPonders::id);
        scenes.forComponents(SoulCoreContent.SOUL_CORE.get(), SoulCoreContent.SOUL_CORE_MARK_2.get(), SoulCoreContent.SOUL_CORE_MARK_3.get())
                .addStoryBoard("soul_core", CoreScenes::soulCore, ARCANA)
                .addStoryBoard("soul_core_vehicle", CoreScenes::vehicle);
        scenes.forComponents(MachineContent.ARCANA_PIPE.get(), MagitekContent.CONDUIT_PLATE.get())
                .addStoryBoard("arcana_pipe", CoreScenes::pipe, ARCANA);
        scenes.forComponents(CreateContent.ARCANA_DYNO.get())
                .addStoryBoard("arcana_dyno", MachineScenes::dyno, ARCANA, AllCreatePonderTags.KINETIC_SOURCES)
                .addStoryBoard("dyno_turbine", MachineScenes::turbine);
        scenes.forComponents(CreateContent.ARCANA_COMBUSTER.get())
                .addStoryBoard("arcana_combuster", MachineScenes::combuster, ARCANA)
                .addStoryBoard("combuster_bed", MachineScenes::bed);
        scenes.forComponents(MachineContent.SOUL_COLLECTOR.get())
                .addStoryBoard("soul_collector", MachineScenes::collector, ARCANA)
                .addStoryBoard("collector_pylons", MachineScenes::pylons);
        scenes.forComponents(MachineContent.EXTRACTOR.get(), MachineContent.LEYLINE.get())
                .addStoryBoard("arcana_extractor", LeylineScenes::extractor, ARCANA)
                .addStoryBoard("extractor_rig", LeylineScenes::rig);
        scenes.forComponents(MachineContent.LEYLINE_COMPASS.get())
                .addStoryBoard("leyline_compass", LeylineScenes::compass, ARCANA);
        scenes.forComponents(FuelContent.REFINER.get())
                .addStoryBoard("arcana_refiner", FuelScenes::refiner, ARCANA)
                .addStoryBoard("arcanojet_refinery", FuelScenes::refinery);
        scenes.forComponents(FuelContent.REFINERY.get())
                .addStoryBoard("arcanojet_refinery", FuelScenes::refinery, ARCANA)
                .addStoryBoard("arcana_refiner", FuelScenes::refiner);
        scenes.forComponents(DefenseContent.BARRIER.get()).addStoryBoard("barrier_projector", DefenseScenes::barrier, ARCANA);
        scenes.forComponents(DefenseContent.INTERCEPTOR.get()).addStoryBoard("interceptor", DefenseScenes::interceptor, ARCANA);
        scenes.forComponents(WeaponContent.FIRE_CONTROL.get()).addStoryBoard("fire_control", WeaponScenes::fireControl, ARCANA);
        scenes.forComponents(WeaponContent.REPEATER.get()).addStoryBoard("soul_repeater", WeaponScenes::repeater, ARCANA);
        scenes.forComponents(WeaponContent.LANCE.get()).addStoryBoard("arcana_lance", WeaponScenes::lance, ARCANA);
        scenes.forComponents(WeaponContent.MORTAR.get()).addStoryBoard("gravity_mortar", WeaponScenes::mortar, ARCANA);
        // Nobody can craft or use these without Sable.
        if (!VehiclePhysics.SABLE) return;
        scenes.forComponents(LiftContent.KEEL.get()).addStoryBoard("lift_keel", LiftScenes::keel, ARCANA);
        scenes.forComponents(LiftContent.SKID.get()).addStoryBoard("hover_skid", LiftScenes::skid, ARCANA);
        scenes.forComponents(DefenseContent.VEIL.get()).addStoryBoard("veil_projector", DefenseScenes::veil, ARCANA);
    }

    @Override
    public void registerTags(PonderTagRegistrationHelper<ResourceLocation> helper) {
        helper.registerTag(ARCANA).addToIndex().item(SoulCoreContent.SOUL_CORE.get(), true, false)
                .title("Arcana Machines").description("Machines that make, carry or run on live Arcana").register();
        PonderTagRegistrationHelper<ItemLike> tags = helper.withKeyFunction(ArcanaPonders::id);
        MultiTagBuilder.Tag<ItemLike> arcana = tags.addToTag(ARCANA)
                .add(SoulCoreContent.SOUL_CORE.get()).add(SoulCoreContent.SOUL_CORE_MARK_2.get()).add(SoulCoreContent.SOUL_CORE_MARK_3.get())
                .add(MachineContent.ARCANA_PIPE.get()).add(MagitekContent.CONDUIT_PLATE.get())
                .add(CreateContent.ARCANA_DYNO.get()).add(CreateContent.ARCANA_COMBUSTER.get())
                .add(MachineContent.SOUL_COLLECTOR.get()).add(MachineContent.EXTRACTOR.get()).add(MachineContent.LEYLINE_COMPASS.get())
                .add(FuelContent.REFINER.get()).add(FuelContent.REFINERY.get())
                .add(DefenseContent.BARRIER.get()).add(DefenseContent.INTERCEPTOR.get())
                .add(WeaponContent.FIRE_CONTROL.get()).add(WeaponContent.REPEATER.get()).add(WeaponContent.LANCE.get()).add(WeaponContent.MORTAR.get());
        if (VehiclePhysics.SABLE) arcana.add(LiftContent.KEEL.get()).add(LiftContent.SKID.get()).add(DefenseContent.VEIL.get());
        tags.addToTag(AllCreatePonderTags.KINETIC_SOURCES).add(CreateContent.ARCANA_DYNO.get());
        tags.addToTag(AllCreatePonderTags.KINETIC_APPLIANCES).add(MachineContent.EXTRACTOR.get());
    }

    private static ResourceLocation id(ItemLike item) {
        return BuiltInRegistries.ITEM.getKey(item.asItem());
    }
}
