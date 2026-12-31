package net.scorchedskills.element;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.event.entity.EntityAttributeModificationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.scorchedskills.ScorchedSkills;
import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.Map;

/**
 * Player attributes for holy damage and for the statuses their damage leaves. Each element has its own
 * threshold and potency, which multiply the ones that count for all elements.
 */
public final class ElementAttributes {
    public static final DeferredRegister<Attribute> ATTRIBUTES = DeferredRegister.create(Registries.ATTRIBUTE, ScorchedSkills.MODID);

    /** Extra holy damage of each hit. */
    public static final DeferredHolder<Attribute, Attribute> HOLY_DAMAGE = damage(Element.HOLY);

    /** 0.5 = lightning strikes deal at least half of all the damage that filled the bar. */
    public static final DeferredHolder<Attribute, Attribute> STRIKE_BUILDUP_SHARE = ATTRIBUTES.register("strike_buildup_share",
            () -> new RangedAttribute("attribute.scorched_skills.strike_buildup_share", 0.0, 0.0, 10.0).setSyncable(true));

    /** How much of the extra bleeding of moving targets those that stand still get too: 1 = all of it. */
    public static final DeferredHolder<Attribute, Attribute> BLEED_WHILE_STILL = ATTRIBUTES.register("bleed_while_still",
            () -> new RangedAttribute("attribute.scorched_skills.bleed_while_still", 0.0, 0.0, 1.0).setSyncable(true));

    /** Blocks around a melting target within which its attacker's other enemies melt too. */
    public static final DeferredHolder<Attribute, Attribute> MELTDOWN_RADIUS = ATTRIBUTES.register("meltdown_radius",
            () -> new RangedAttribute("attribute.scorched_skills.meltdown_radius", 0.0, 0.0, 32.0).setSyncable(true));

    /** 0.8 = statuses need 20% less damage. */
    public static final DeferredHolder<Attribute, Attribute> STATUS_THRESHOLD = threshold("status");
    /** 1.5 = statuses are 50% stronger. */
    public static final DeferredHolder<Attribute, Attribute> STATUS_POTENCY = potency("status");

    /** Extra damage of each hit, for the elements that Apothic Attributes doesn't have. */
    static final Map<Element, Holder<Attribute>> DAMAGE = new EnumMap<>(Element.class);
    private static final Map<Element, Holder<Attribute>> THRESHOLDS = new EnumMap<>(Element.class);
    private static final Map<Element, Holder<Attribute>> POTENCIES = new EnumMap<>(Element.class);

    static {
        DAMAGE.put(Element.HOLY, HOLY_DAMAGE);
        for (Element e : new Element[]{Element.TOXIC, Element.LACERATION, Element.PLASMA, Element.LIGHTNING, Element.CONCUSSION, Element.MAGIC}) DAMAGE.put(e, damage(e));
        for (Element e : Element.values()) {
            THRESHOLDS.put(e, threshold(e.id()));
            POTENCIES.put(e, potency(e.id()));
        }
    }

    private ElementAttributes() {}

    private static DeferredHolder<Attribute, Attribute> damage(Element element) {
        String name = element.id() + "_damage";
        return ATTRIBUTES.register(name, () -> new RangedAttribute("attribute.scorched_skills." + name, 0.0, 0.0, 1000.0).setSyncable(true));
    }

    private static DeferredHolder<Attribute, Attribute> threshold(String name) {
        return ATTRIBUTES.register(name + "_threshold", () -> new RangedAttribute("attribute.scorched_skills." + name + "_threshold", 1.0, 0.1, 10.0)
                .setSyncable(true).setSentiment(Attribute.Sentiment.NEGATIVE));
    }

    private static DeferredHolder<Attribute, Attribute> potency(String name) {
        return ATTRIBUTES.register(name + "_potency", () -> new RangedAttribute("attribute.scorched_skills." + name + "_potency", 1.0, 0.0, 10.0)
                .setSyncable(true));
    }

    public static void addToPlayers(EntityAttributeModificationEvent event) {
        ATTRIBUTES.getEntries().forEach(attribute -> event.add(EntityType.PLAYER, attribute));
    }

    /** The attribute for how much damage an element needs to leave its status. */
    public static Holder<Attribute> thresholdOf(Element element) {
        return THRESHOLDS.get(element);
    }

    /** The attribute for how strong the status of an element is. */
    public static Holder<Attribute> potencyOf(Element element) {
        return POTENCIES.get(element);
    }

    /** What the damage this attacker needs for a status is multiplied by. */
    public static double threshold(@Nullable Entity attacker, Element element) {
        return attacker instanceof Player p ? p.getAttributeValue(STATUS_THRESHOLD) * p.getAttributeValue(THRESHOLDS.get(element)) : 1;
    }

    public static double strikeBuildupShare(@Nullable Entity attacker) {
        return attacker instanceof Player p ? p.getAttributeValue(STRIKE_BUILDUP_SHARE) : 0;
    }

    public static double bleedWhileStill(@Nullable Entity attacker) {
        return attacker instanceof Player p ? p.getAttributeValue(BLEED_WHILE_STILL) : 0;
    }

    public static double potency(@Nullable Entity attacker, Element element) {
        return attacker instanceof Player p ? p.getAttributeValue(STATUS_POTENCY) * p.getAttributeValue(POTENCIES.get(element)) : 1;
    }
}
