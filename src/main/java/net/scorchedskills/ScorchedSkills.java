package net.scorchedskills;

import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.scorchedskills.network.ModNetwork;
import net.scorchedskills.player.ModAttachments;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Mod(ScorchedSkills.MODID)
public class ScorchedSkills {
    public static final String MODID = "scorched_skills";
    public static final Logger LOGGER = LoggerFactory.getLogger(MODID);

    public ScorchedSkills(IEventBus modBus, ModContainer container) {
        ModAttachments.ATTACHMENT_TYPES.register(modBus);
        modBus.addListener(ModNetwork::register);
        container.registerConfig(ModConfig.Type.SERVER, SkillsConfig.SPEC);
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MODID, path);
    }
}
