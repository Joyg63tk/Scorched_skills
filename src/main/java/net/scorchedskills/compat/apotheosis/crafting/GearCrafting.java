package net.scorchedskills.compat.apotheosis.crafting;

import dev.shadowsoffire.apotheosis.Apoth;
import dev.shadowsoffire.apotheosis.affix.Affix;
import dev.shadowsoffire.apotheosis.affix.AffixHelper;
import dev.shadowsoffire.apotheosis.affix.AffixInstance;
import dev.shadowsoffire.apotheosis.affix.AffixRegistry;
import dev.shadowsoffire.apotheosis.affix.AffixType;
import dev.shadowsoffire.apotheosis.affix.ItemAffixes;
import dev.shadowsoffire.apotheosis.loot.LootCategory;
import dev.shadowsoffire.apotheosis.loot.LootController;
import dev.shadowsoffire.apotheosis.loot.LootRarity;
import dev.shadowsoffire.apotheosis.loot.LootRule;
import dev.shadowsoffire.apotheosis.loot.RarityRegistry;
import dev.shadowsoffire.apotheosis.tiers.GenContext;
import dev.shadowsoffire.placebo.reload.DynamicHolder;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.random.WeightedEntry;
import net.minecraft.util.random.WeightedRandom;
import net.minecraft.world.item.ItemStack;
import net.scorchedskills.compat.apotheosis.BloodedAffix;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** What cards and Proof Marks do to an item. Nothing here takes the items that pay for it: that is up to the tables. */
public final class GearCrafting {
    private GearCrafting() {}

    // What an item has

    @Nullable
    public static LootRarity rarity(ItemStack stack) {
        return AffixHelper.getRarity(stack).getOptional().orElse(null);
    }

    /** The rarity after this one, the lowest for an item without one, or null if there is none. */
    @Nullable
    public static LootRarity nextRarity(ItemStack stack) {
        List<LootRarity> all = RarityRegistry.getSortedRarities();
        int next = all.indexOf(rarity(stack)) + 1;
        return next < all.size() ? all.get(next) : null;
    }

    private static List<AffixInstance> affixes(ItemStack stack) {
        // In a fixed order, so that the same seed always gives the same result.
        return AffixHelper.streamAffixes(stack).sorted(Comparator.comparing(inst -> inst.affix().getId())).toList();
    }

    private static List<AffixInstance> unprotected(ItemStack stack) {
        Stamps stamps = Stamps.of(stack);
        return affixes(stack).stream().filter(inst -> !stamps.protects(inst.affix().getId())).toList();
    }

    /** The type of affix that this one counts as, which for a locked one is the type it replaced. */
    private static AffixType slot(Stamps stamps, AffixInstance inst) {
        return stamps.locked().getOrDefault(inst.affix().getId(), inst.getAffix().definition().type());
    }

    private static Map<AffixType, Integer> used(ItemStack stack) {
        Stamps stamps = Stamps.of(stack);
        Map<AffixType, Integer> out = new EnumMap<>(AffixType.class);
        for (AffixInstance inst : affixes(stack)) out.merge(slot(stamps, inst), 1, Integer::sum);
        return out;
    }

    /** The most affixes of each type that an item can have, going by its rarity's loot rules. */
    private static Map<AffixType, Integer> room(ItemStack stack, LootRarity rarity) {
        Map<AffixType, Integer> out = new EnumMap<>(AffixType.class);
        for (LootRule rule : rarity.getRules(LootCategory.forItem(stack))) most(rule).forEach((type, n) -> out.merge(type, n, Integer::sum));
        return out;
    }

    private static Map<AffixType, Integer> most(LootRule rule) {
        Map<AffixType, Integer> out = new EnumMap<>(AffixType.class);
        switch (rule) {
            case LootRule.AffixLootRule affix -> out.put(affix.type(), 1);
            case LootRule.ChancedLootRule chanced -> out.putAll(most(chanced.rule()));
            case LootRule.CombinedLootRule combined -> combined.rules().forEach(r -> most(r).forEach((type, n) -> out.merge(type, n, Integer::sum)));
            case LootRule.SelectLootRule select -> {
                out.putAll(most(select.ifTrue()));
                most(select.ifFalse()).forEach((type, n) -> out.merge(type, n, Math::max));
            }
            default -> {}
        }
        return out;
    }

    /** Affixes of this type that the item could get now, without those that never roll in the player's world tier. */
    private static List<WeightedEntry.Wrapper<Affix>> choices(ItemStack stack, AffixType type, Set<ResourceLocation> not, GenContext ctx) {
        return LootController.getWeightedAffixes(stack, rarity(stack), type, ctx).stream()
                .filter(w -> w.getWeight().asInt() > 0 && !not.contains(w.data().id()))
                .sorted(Comparator.comparing(w -> w.data().id())).toList();
    }

    // Changing it

    private static void set(ItemStack stack, ResourceLocation affix, float level) {
        ItemAffixes now = stack.getOrDefault(Apoth.Components.AFFIXES, ItemAffixes.EMPTY);
        AffixHelper.setAffixes(stack, now.toBuilder().put(AffixRegistry.INSTANCE.holder(affix), level).build());
    }

    private static void remove(ItemStack stack, DynamicHolder<Affix> affix) {
        ItemAffixes now = stack.getOrDefault(Apoth.Components.AFFIXES, ItemAffixes.EMPTY);
        AffixHelper.setAffixes(stack, now.toBuilder().remove(affix).build());
    }

    /** Adds a random affix of one of these types. Returns null if none fits. */
    @Nullable
    private static ResourceLocation add(ItemStack stack, List<AffixType> types, Set<ResourceLocation> not, float leastLevel, GenContext ctx) {
        List<WeightedEntry.Wrapper<Affix>> choices = new ArrayList<>();
        for (AffixType type : types) choices.addAll(choices(stack, type, not, ctx));
        Affix chosen = WeightedRandom.getRandomItem(ctx.rand(), choices).map(WeightedEntry.Wrapper::data).orElse(null);
        if (chosen == null) return null;
        set(stack, chosen.id(), Mth.lerp(ctx.rand().nextFloat(), leastLevel, Affix.STANDARD_MAX_LEVEL));
        return chosen.id();
    }

    /** Names the item after its affixes, as Apotheosis does when it makes one. A name without affixes only changes its color. */
    private static void rename(ItemStack stack, GenContext ctx) {
        LootRarity rarity = rarity(stack);
        Component name = AffixHelper.getName(stack);
        if (rarity == null || name == null) return;
        Style style = Style.EMPTY.withColor(rarity.color()).withItalic(false);
        String key = name.getContents() instanceof TranslatableContents contents ? contents.getKey() : "";
        List<AffixInstance> affixes = new ArrayList<>(affixes(stack));
        if (!affixes.isEmpty() && (key.equals("misc.apotheosis.affix_name.two") || key.equals("misc.apotheosis.affix_name.three"))) {
            net.minecraft.Util.shuffle(affixes, ctx.rand());
            boolean two = affixes.size() > 1;
            name = Component.translatable(two ? "misc.apotheosis.affix_name.three" : "misc.apotheosis.affix_name.two",
                    affixes.get(0).getName(true), "", two ? affixes.get(1).getName(false) : "");
        }
        AffixHelper.setName(stack, ((MutableComponent) name.copy()).withStyle(style));
    }

    // Cards

    /** Why this card can do nothing for this item, or null if it can. */
    @Nullable
    public static Component problem(Card card, ItemStack stack) {
        if (LootCategory.forItem(stack).isNone()) return text("no_affixes");
        if (card == Card.RAISE) return nextRarity(stack) == null ? text("highest_rarity") : null;
        LootRarity rarity = rarity(stack);
        if (rarity == null) return text("no_affixes");
        if (card == Card.ACE) return freeTypes(stack, rarity).isEmpty() ? text("no_room") : null;
        List<AffixInstance> free = unprotected(stack);
        if (free.isEmpty()) return text(affixes(stack).isEmpty() ? "no_affixes" : "all_locked");
        if (card == Card.FOLD && affixes(stack).size() < 2) return text("last_affix");
        if (card == Card.REDEAL && free.stream().allMatch(AffixInstance::isLevelIndependent)) return text("nothing_to_redeal");
        return null;
    }

    private static Component text(String key) {
        return Component.translatable("text.scorched_skills.crafting." + key);
    }

    private static List<AffixType> freeTypes(ItemStack stack, LootRarity rarity) {
        Map<AffixType, Integer> used = used(stack);
        return room(stack, rarity).entrySet().stream().filter(e -> used.getOrDefault(e.getKey(), 0) < e.getValue()).map(Map.Entry::getKey).toList();
    }

    /** The rarity that a table must be able to reforge for this card to work there. */
    @Nullable
    public static LootRarity rarityNeeded(Card card, ItemStack stack) {
        return card == Card.RAISE ? nextRarity(stack) : rarity(stack);
    }

    /** Cards for the first result. Raising costs more the higher the new rarity: 1, 1, 2, 4 and 8. */
    public static int cost(Card card, ItemStack stack) {
        if (card != Card.RAISE) return 1;
        int next = RarityRegistry.getSortedRarities().indexOf(nextRarity(stack));
        return 1 << Mth.clamp(next - 1, 0, 5);
    }

    /** The item after this card, or empty if it can do nothing. */
    public static ItemStack play(Card card, ItemStack input, GenContext ctx) {
        if (input.isEmpty() || problem(card, input) != null) return ItemStack.EMPTY;
        ItemStack stack = input.copy();
        boolean done = switch (card) {
            case RAISE -> raise(stack, ctx);
            case WILD -> swapOne(stack, ctx);
            case ACE -> add(stack, freeTypes(stack, rarity(stack)), Set.of(), 0, ctx) != null;
            case FOLD -> {
                List<AffixInstance> free = unprotected(stack);
                remove(stack, free.get(ctx.rand().nextInt(free.size())).affix());
                yield true;
            }
            case REDEAL -> {
                for (AffixInstance inst : unprotected(stack)) {
                    if (!inst.isLevelIndependent()) set(stack, inst.affix().getId(), ctx.rand().nextFloat());
                }
                yield true;
            }
        };
        if (!done) return ItemStack.EMPTY;
        rename(stack, ctx);
        return stack;
    }

    private static boolean swapOne(ItemStack stack, GenContext ctx) {
        Stamps stamps = Stamps.of(stack);
        List<AffixInstance> free = new ArrayList<>(unprotected(stack));
        net.minecraft.Util.shuffle(free, ctx.rand());
        // The first that has an alternative.
        for (AffixInstance old : free) {
            remove(stack, old.affix());
            if (add(stack, List.of(slot(stamps, old)), Set.of(old.affix().getId()), 0, ctx) != null) return true;
            set(stack, old.affix().getId(), old.level());
        }
        return false;
    }

    private static boolean raise(ItemStack stack, GenContext ctx) {
        LootRarity next = nextRarity(stack);
        if (rarity(stack) == null) {
            LootController.createLootItem(stack, next, ctx);
            return true;
        }
        Map<ResourceLocation, AffixInstance> before = new HashMap<>();
        for (AffixInstance inst : affixes(stack)) before.put(inst.affix().getId(), inst);
        AffixHelper.setRarity(stack, next);
        // An affix that does not exist in the new rarity makes room for another.
        for (AffixInstance inst : before.values()) {
            if (!inst.getAffix().canApplyTo(stack, LootCategory.forItem(stack), next)) remove(stack, inst.affix());
        }
        Map<AffixType, Integer> wanted = new EnumMap<>(AffixType.class);
        for (LootRule rule : next.getRules(LootCategory.forItem(stack))) runRule(rule, stack, next, ctx, wanted);
        Map<AffixType, Integer> used = used(stack);
        wanted.forEach((type, n) -> {
            for (int i = used.getOrDefault(type, 0); i < n; i++) add(stack, List.of(type), Set.of(), 0, ctx);
        });
        return true;
    }

    /** Counts the affixes a rule would give, and lets it do everything else, such as sockets. */
    private static void runRule(LootRule rule, ItemStack stack, LootRarity rarity, GenContext ctx, Map<AffixType, Integer> wanted) {
        switch (rule) {
            case LootRule.AffixLootRule affix -> wanted.merge(affix.type(), 1, Integer::sum);
            case LootRule.ChancedLootRule chanced -> {
                if (ctx.rand().nextFloat() <= chanced.chance()) runRule(chanced.rule(), stack, rarity, ctx, wanted);
            }
            case LootRule.CombinedLootRule combined -> combined.rules().forEach(r -> runRule(r, stack, rarity, ctx, wanted));
            case LootRule.SelectLootRule select -> runRule(ctx.rand().nextFloat() <= select.chance() ? select.ifTrue() : select.ifFalse(), stack, rarity, ctx, wanted);
            default -> rule.execute(stack, rarity, ctx);
        }
    }

    // Proof Marks

    /** Why this mark can't be stamped on this affix, or null if it can. */
    @Nullable
    public static Component problem(Mark mark, ItemStack stack, AffixInstance inst, GenContext ctx) {
        Stamps stamps = Stamps.of(stack);
        ResourceLocation id = inst.affix().getId();
        if (!stamps.locked().isEmpty()) return text("already_reforged");
        if (stamps.marks().containsKey(id)) return text("already_stamped");
        if (mark == Mark.ARMORER) return inst.isLevelIndependent() || inst.level() >= Affix.STANDARD_MAX_LEVEL ? text("full_strength") : null;
        if (mark == Mark.BLOOD) {
            if (stamps.marks().containsValue(Mark.BLOOD)) return text("one_blood_mark");
            return blooded(stack).isEmpty() ? text("no_blooded") : null;
        }
        ItemStack without = stack.copy();
        remove(without, inst.affix());
        return choices(without, inst.getAffix().definition().type(), Set.of(id), ctx).isEmpty() ? text("no_alternative") : null;
    }

    /** The Blooded affixes that fit an item, which nothing but a Blood Mark gives. */
    private static List<BloodedAffix> blooded(ItemStack stack) {
        LootCategory category = LootCategory.forItem(stack);
        LootRarity rarity = rarity(stack);
        if (rarity == null) return List.of();
        ItemAffixes now = stack.getOrDefault(Apoth.Components.AFFIXES, ItemAffixes.EMPTY);
        return AffixRegistry.INSTANCE.getValues().stream().filter(BloodedAffix.class::isInstance).map(BloodedAffix.class::cast)
                .filter(affix -> affix.canApplyTo(stack, category, rarity) && affix.isCompatibleWith(now))
                .sorted(Comparator.comparing(Affix::id)).toList();
    }

    /** Whether an item has marks that wait for a reforge. */
    public static boolean isStamped(ItemStack stack) {
        return !marked(stack).isEmpty();
    }

    private static List<AffixInstance> marked(ItemStack stack) {
        Stamps stamps = Stamps.of(stack);
        if (stamps.marks().isEmpty()) return List.of();
        return affixes(stack).stream().filter(inst -> stamps.marks().containsKey(inst.affix().getId())).toList();
    }

    /** Lets every mark on the item take effect and locks what comes out. */
    public static ItemStack reforge(ItemStack input, GenContext ctx) {
        List<AffixInstance> marked = marked(input);
        if (marked.isEmpty()) return ItemStack.EMPTY;
        ItemStack stack = input.copy();
        Stamps stamps = Stamps.of(stack);
        Map<ResourceLocation, AffixType> locked = new HashMap<>(stamps.locked());
        Set<ResourceLocation> gone = new HashSet<>();
        // All make way first, so that none of them rules out what replaces another.
        for (AffixInstance inst : marked) {
            if (stamps.marks().get(inst.affix().getId()) == Mark.ARMORER) continue;
            remove(stack, inst.affix());
            gone.add(inst.affix().getId());
        }
        for (AffixInstance inst : marked) {
            ResourceLocation id = inst.affix().getId();
            Mark mark = stamps.marks().get(id);
            AffixType type = inst.getAffix().definition().type();
            ResourceLocation result = switch (mark) {
                case ARMORER -> null;
                case BLOOD -> {
                    List<BloodedAffix> choices = blooded(stack);
                    if (choices.isEmpty()) yield null;
                    BloodedAffix chosen = choices.get(ctx.rand().nextInt(choices.size()));
                    set(stack, chosen.id(), ctx.rand().nextFloat());
                    yield chosen.id();
                }
                default -> add(stack, List.of(type), gone, mark.leastLevel(), ctx);
            };
            if (result == null) {
                // An Armorer's Mark, or nothing else fits: the affix stays and gets stronger.
                set(stack, id, Math.max(inst.level(), Math.min(Affix.STANDARD_MAX_LEVEL, inst.level() + Mark.ARMORER_GAIN)));
                result = id;
            }
            locked.put(result, type);
        }
        new Stamps(Map.of(), locked).save(stack);
        rename(stack, ctx);
        return stack;
    }
}
