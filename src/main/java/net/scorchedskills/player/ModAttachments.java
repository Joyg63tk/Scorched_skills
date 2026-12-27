package net.scorchedskills.player;

import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import net.scorchedskills.ScorchedSkills;
import net.scorchedskills.arcana.PlayerArcana;
import net.scorchedskills.element.Buildup;

import java.util.function.Supplier;

public final class ModAttachments {
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENT_TYPES =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, ScorchedSkills.MODID);

    public static final Supplier<AttachmentType<PlayerSkills>> SKILLS = ATTACHMENT_TYPES.register("skills",
            () -> AttachmentType.builder(PlayerSkills::new).serialize(PlayerSkills.CODEC).copyOnDeath().build());

    public static final Supplier<AttachmentType<PlayerArcana>> ARCANA = ATTACHMENT_TYPES.register("arcana",
            () -> AttachmentType.builder(PlayerArcana::new).serialize(PlayerArcana.CODEC).copyOnDeath().build());

    public static final Supplier<AttachmentType<Buildup>> BUILDUP = ATTACHMENT_TYPES.register("buildup",
            () -> AttachmentType.builder(Buildup::new).build());

    private ModAttachments() {}
}
