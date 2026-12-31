package net.scorchedskills.element;

import net.minecraft.core.Holder;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrownPotion;
import net.scorchedskills.ScorchedSkills;
import net.scorchedskills.compat.Headshots;
import net.scorchedskills.compat.ScorchedGunsCompat;
import net.scorchedskills.keyword.Keywords;
import net.scorchedskills.player.PlayerSkills;
import net.scorchedskills.skill.SkillTrees;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import java.util.EnumSet;
import java.util.HashSet;
import java.util.Set;

/**
 * The kinds of damage that leave a status on their target. Damage types belong to an element through the
 * tags scorched_skills:element/&lt;id&gt;. Scorched Guns has one damage type for every bullet, so gun hits
 * without an element of their own take it from their keywords, which also lets talents change it.
 */
public enum Element {
    // A type in several tags belongs to the first element here. Magic is last: other mods tag much of their elemental damage as magic too.
    COLD("cold", 0x7FD8FF, MobEffects.MOVEMENT_SLOWDOWN, 1, ParticleTypes.SNOWFLAKE),
    FIRE("fire", 0xFF8A2A, null, 0, ParticleTypes.FLAME),
    HOLY("holy", 0xFFE98A, MobEffects.GLOWING, 0, ParticleTypes.END_ROD),
    TOXIC("toxic", 0x7ED957, MobEffects.POISON, 0, ParticleTypes.ITEM_SLIME),
    LACERATION("laceration", 0xC2263A, StatusEffects.LACERATED, 0, new DustParticleOptions(new Vector3f(0.55f, 0.02f, 0.04f), 1)),
    PLASMA("plasma", 0xFF4FB0, StatusEffects.MELTDOWN, 0, ParticleTypes.LAVA),
    LIGHTNING("lightning", 0xFFE23A, null, 0, ParticleTypes.ELECTRIC_SPARK),
    CONCUSSION("concussion", 0xC9A27A, StatusEffects.CONCUSSED, 0, ParticleTypes.CRIT),
    MAGIC("magic", 0xA45CE6, MobEffects.WITHER, 0, ParticleTypes.WITCH);

    /** Damage that never adds to a status, such as the damage the statuses themselves deal. */
    public static final TagKey<DamageType> NO_BUILDUP = TagKey.create(Registries.DAMAGE_TYPE, ScorchedSkills.id("no_buildup"));

    private final String id;
    private final int color;
    @Nullable
    private final Holder<MobEffect> effect;
    private final int amplifier;
    private final ParticleOptions particle;
    private final TagKey<DamageType> tag;

    Element(String id, int color, @Nullable Holder<MobEffect> effect, int amplifier, ParticleOptions particle) {
        this.id = id;
        this.color = color;
        this.effect = effect;
        this.amplifier = amplifier;
        this.particle = particle;
        this.tag = TagKey.create(Registries.DAMAGE_TYPE, ScorchedSkills.id("element/" + id));
    }

    /** The damage type of the attribute that adds this element's damage to hits. Fire and cold have none here. */
    ResourceKey<DamageType> addedType() {
        return ResourceKey.create(Registries.DAMAGE_TYPE, ScorchedSkills.id(id));
    }

    /** Also the keyword of this element. */
    public String id() {
        return id;
    }

    public Component displayName() {
        return Component.translatable("keyword.scorched_skills." + id + ".name");
    }

    /** RGB color of its buildup bar. */
    public int color() {
        return color;
    }

    /** The mob effect it leaves; null for fire, which ignites, and for lightning, which calls down a strike. */
    @Nullable
    public Holder<MobEffect> effect() {
        return effect;
    }

    /** Level of that effect without extra potency, counted from 0. */
    public int amplifier() {
        return amplifier;
    }

    public ParticleOptions particle() {
        return particle;
    }

    /** The element of a damage type itself, whatever dealt it. */
    @Nullable
    public static Element ofType(DamageSource source) {
        for (Element e : values()) if (source.is(e.tag)) return e;
        return null;
    }

    /** The elements of this damage to this target. Usually none or one; a gun hit can have several through its keywords. */
    public static Set<Element> of(DamageSource source, LivingEntity target) {
        // What heals the living and hurts the undead is holy, although the game calls it magic.
        if (target.getType().is(EntityTypeTags.UNDEAD) && source.getDirectEntity() instanceof ThrownPotion) return EnumSet.of(HOLY);
        if (source.is(DamageTypes.MAGIC) && source.getEntity() == null) {
            // Effects that a bullet gives on impact deal plain magic damage in the middle of its hit.
            var shot = Headshots.currentShot();
            if (shot != null) {
                Set<String> keywords = new HashSet<>();
                ScorchedGunsCompat.addWeaponKeywords(ScorchedGunsCompat.weaponOf(shot), keywords);
                Set<Element> found = named(keywords);
                if (!found.isEmpty()) return found;
            }
            if (ScorchedGunsCompat.isToxicMagic(target)) return EnumSet.of(TOXIC);
        }
        Element own = ofType(source);
        if (own != null) return EnumSet.of(own);
        Set<String> keywords = gunKeywords(source, target);
        Set<Element> found = named(keywords);
        // Every explosion shakes its victims, whatever else it does to them. Those who blow themselves up on purpose expected it.
        if (source.getEntity() != target && (source.is(DamageTypeTags.IS_EXPLOSION) || keywords.contains("explosive"))) found.add(CONCUSSION);
        return found;
    }

    private static Set<String> gunKeywords(DamageSource source, LivingEntity target) {
        if (source.getEntity() instanceof Player shooter) {
            if (ScorchedGunsCompat.isGunMelee(source, shooter)) return Set.of();
            return Keywords.forAttack(shooter, target, source, PlayerSkills.get(shooter).activeEffects(SkillTrees.SERVER));
        }
        // Mobs with guns.
        Set<String> out = new HashSet<>();
        if (source.getDirectEntity() != null) ScorchedGunsCompat.addWeaponKeywords(ScorchedGunsCompat.weaponOf(source.getDirectEntity()), out);
        return out;
    }

    private static Set<Element> named(Set<String> keywords) {
        Set<Element> out = EnumSet.noneOf(Element.class);
        for (Element e : values()) if (keywords.contains(e.id)) out.add(e);
        return out;
    }
}
