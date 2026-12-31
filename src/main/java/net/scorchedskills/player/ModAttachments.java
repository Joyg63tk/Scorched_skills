package net.scorchedskills.player;

import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import net.scorchedskills.ScorchedSkills;
import net.scorchedskills.arcana.SkillSlots;
import net.scorchedskills.element.Buildup;
import net.scorchedskills.element.BuildupView;

import java.util.function.Supplier;

public final class ModAttachments {
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENT_TYPES =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, ScorchedSkills.MODID);

    public static final Supplier<AttachmentType<PlayerSkills>> SKILLS = ATTACHMENT_TYPES.register("skills",
            () -> AttachmentType.builder(PlayerSkills::new).serialize(PlayerSkills.CODEC).copyOnDeath().build());

    /** Named "arcana" since the slots were saved with a player's Arcana, before the mod used Ars Nouveau's mana. */
    public static final Supplier<AttachmentType<SkillSlots>> SKILL_SLOTS = ATTACHMENT_TYPES.register("arcana",
            () -> AttachmentType.builder(SkillSlots::new).serialize(SkillSlots.CODEC).copyOnDeath().build());

    public static final Supplier<AttachmentType<Buildup>> BUILDUP = ATTACHMENT_TYPES.register("buildup",
            () -> AttachmentType.builder(Buildup::new).build());

    /** On the client only: what the server said about the buildup of a creature. */
    public static final Supplier<AttachmentType<BuildupView>> BUILDUP_VIEW = ATTACHMENT_TYPES.register("buildup_view",
            () -> AttachmentType.builder(BuildupView::new).build());

    private ModAttachments() {}
}
