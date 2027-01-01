package net.scorchedskills.player;

import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import net.scorchedskills.ScorchedSkills;
import net.scorchedskills.arcana.SkillSlots;
import net.scorchedskills.element.Buildup;
import net.scorchedskills.element.BuildupView;
import net.scorchedskills.xp.Fight;
import net.scorchedskills.xp.Healers;

import net.scorchedskills.worldtier.MobTraits;
import net.scorchedskills.worldtier.TraitView;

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

    /** On creatures: who hurt them. */
    public static final Supplier<AttachmentType<Fight>> FIGHT = ATTACHMENT_TYPES.register("fight",
            () -> AttachmentType.builder(Fight::new).build());

    /** On players: who healed them. */
    public static final Supplier<AttachmentType<Healers>> HEALERS = ATTACHMENT_TYPES.register("healers",
            () -> AttachmentType.builder(Healers::new).build());

    /** On mobs: what the world tier gave them. */
    public static final Supplier<AttachmentType<MobTraits>> TRAITS = ATTACHMENT_TYPES.register("traits",
            () -> AttachmentType.builder(() -> new MobTraits()).serialize(MobTraits.CODEC).build());

    /** On the client only: what the server said about the traits of a mob. */
    public static final Supplier<AttachmentType<TraitView>> TRAIT_VIEW = ATTACHMENT_TYPES.register("trait_view",
            () -> AttachmentType.builder(() -> TraitView.NONE).build());

    private ModAttachments() {}
}
