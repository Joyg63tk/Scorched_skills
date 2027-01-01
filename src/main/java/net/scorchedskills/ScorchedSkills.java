package net.scorchedskills;

import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.scorchedskills.arcana.ArcanaParticles;
import net.scorchedskills.armor.ArmorContent;
import net.scorchedskills.compat.ScorchedGunsCompat;
import net.scorchedskills.compat.apotheosis.ApotheosisCompat;
import net.scorchedskills.core.CoreShield;
import net.scorchedskills.core.SoulCoreContent;
import net.scorchedskills.element.ElementAttributes;
import net.scorchedskills.element.HolyDamage;
import net.scorchedskills.element.StatusEffects;
import net.scorchedskills.gadget.Gadgets;
import net.scorchedskills.gun.ArcanaRounds;
import net.scorchedskills.gun.GunAttributes;
import net.scorchedskills.defense.DefenseContent;
import net.scorchedskills.defense.VeilBlockEntity;
import net.scorchedskills.fuel.FuelContent;
import net.scorchedskills.item.ModItems;
import net.scorchedskills.lift.LiftContent;
import net.scorchedskills.machine.MachineContent;
import net.scorchedskills.material.MagitekContent;
import net.scorchedskills.network.ModNetwork;
import net.scorchedskills.player.ModAttachments;
import net.scorchedskills.scope.ScopeContent;
import net.scorchedskills.weapon.GunnerSeat;
import net.scorchedskills.weapon.WeaponContent;
import net.scorchedskills.gear.GearContent;

import net.scorchedskills.worldtier.RaidWonTrigger;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Mod(ScorchedSkills.MODID)
public class ScorchedSkills {
    public static final String MODID = "scorched_skills";
    public static final Logger LOGGER = LoggerFactory.getLogger(MODID);

    public ScorchedSkills(IEventBus modBus, ModContainer container) {
        ModAttachments.ATTACHMENT_TYPES.register(modBus);
        ArcanaParticles.PARTICLES.register(modBus);
        GunAttributes.ATTRIBUTES.register(modBus);
        ElementAttributes.ATTRIBUTES.register(modBus);
        StatusEffects.EFFECTS.register(modBus);
        SoulCoreContent.register(modBus);
        Gadgets.register(modBus);
        MagitekContent.register(modBus);
        FuelContent.register(modBus);
        LiftContent.register(modBus);
        DefenseContent.register(modBus);
        WeaponContent.register(modBus);
        GearContent.register(modBus);
        MachineContent.register(modBus);
        ScopeContent.register(modBus);
        ArmorContent.register(modBus);
        ModItems.ITEMS.register(modBus);
        RaidWonTrigger.TRIGGERS.register(modBus);
        modBus.addListener(ModNetwork::register);
        modBus.addListener(GunAttributes::addToPlayers);
        modBus.addListener(ElementAttributes::addToPlayers);
        modBus.addListener(ArcanaRounds::registerDataMap);
        if (ModList.get().isLoaded("apotheosis")) ApotheosisCompat.init(modBus);
        ScorchedGunsCompat.onBlockHit(CoreShield::hullHit);
        ScorchedGunsCompat.onFire(VeilBlockEntity::fired);
        // The trigger is for the mounted weapons then.
        ScorchedGunsCompat.holdFire(player -> player.getVehicle() instanceof GunnerSeat);
        ScorchedGunsCompat.onEntityHit(HolyDamage::bulletHealed);
        container.registerConfig(ModConfig.Type.SERVER, SkillsConfig.SPEC);
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MODID, path);
    }
}
