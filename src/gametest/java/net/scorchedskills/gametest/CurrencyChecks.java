package net.scorchedskills.gametest;

import com.mojang.authlib.GameProfile;
import dev.shadowsoffire.apotheosis.Apoth;
import dev.shadowsoffire.apotheosis.affix.AffixHelper;
import dev.shadowsoffire.apotheosis.affix.AffixInstance;
import dev.shadowsoffire.apotheosis.affix.AffixRegistry;
import dev.shadowsoffire.apotheosis.affix.augmenting.AugmentingMenu;
import dev.shadowsoffire.apotheosis.affix.reforging.ReforgingMenu;
import dev.shadowsoffire.apotheosis.loot.LootController;
import dev.shadowsoffire.apotheosis.loot.LootRarity;
import dev.shadowsoffire.apotheosis.loot.RarityRegistry;
import dev.shadowsoffire.apotheosis.tiers.GenContext;
import dev.shadowsoffire.apotheosis.tiers.WorldTier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.scorchedskills.ScorchedSkills;
import net.scorchedskills.compat.ScorchedGunsCompat;
import net.scorchedskills.compat.apotheosis.BloodedAffix;
import net.scorchedskills.compat.apotheosis.crafting.Card;
import net.scorchedskills.compat.apotheosis.crafting.CraftingContent;
import net.scorchedskills.compat.apotheosis.crafting.CurrencyDrops;
import net.scorchedskills.compat.apotheosis.crafting.GearCrafting;
import net.scorchedskills.compat.apotheosis.crafting.Mark;
import net.scorchedskills.compat.apotheosis.crafting.StampingBench;
import net.scorchedskills.compat.apotheosis.crafting.Stamps;
import net.scorchedskills.event.Triggers;
import net.scorchedskills.gun.Shots;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;

/** The checks of the crafting currency (see CurrencyGameTests). */
final class CurrencyChecks {
    private static final BlockPos TABLE = new BlockPos(3, 2, 3);
    private static final String[] RARITIES = {"common", "uncommon", "rare", "epic", "mythic"};

    private CurrencyChecks() {}

    private static void none(GameTestHelper t, List<String> problems) {
        t.assertTrue(problems.isEmpty(), String.join("; ", problems));
        t.succeed();
    }

    private static Item item(String id) {
        ResourceLocation name = ResourceLocation.parse(id);
        if (!BuiltInRegistries.ITEM.containsKey(name)) throw new IllegalStateException("no such item: " + id);
        return BuiltInRegistries.ITEM.get(name);
    }

    private static LootRarity rarity(String id) {
        return RarityRegistry.INSTANCE.getValue(ResourceLocation.fromNamespaceAndPath("apotheosis", id));
    }

    private static ItemStack card(Card card, int count) {
        return new ItemStack(CraftingContent.CARDS.get(card).get(), count);
    }

    private static ItemStack mark(Mark mark, int count) {
        return new ItemStack(CraftingContent.MARKS.get(mark).get(), count);
    }

    private static FakePlayer player(GameTestHelper t, WorldTier tier) {
        FakePlayer p = new FakePlayer(t.getLevel(), new GameProfile(UUID.randomUUID(), "crafter"));
        p.setPos(t.absoluteVec(new Vec3(2, 2, 2)));
        p.setData(Apoth.Attachments.WORLD_TIER, tier);
        p.experienceLevel = 100;
        return p;
    }

    private static GenContext ctx(GameTestHelper t) {
        return GenContext.forPlayer(t.getLevel().random, player(t, WorldTier.PINNACLE));
    }

    private static ItemStack made(GameTestHelper t, String item, String rarity) {
        return LootController.createLootItem(new ItemStack(item(item)), rarity(rarity), ctx(t));
    }

    private static Map<ResourceLocation, Float> affixes(ItemStack stack) {
        Map<ResourceLocation, Float> out = new HashMap<>();
        AffixHelper.streamAffixes(stack).forEach(inst -> out.put(inst.affix().getId(), inst.level()));
        return out;
    }

    private static int shared(Map<ResourceLocation, Float> a, Map<ResourceLocation, Float> b) {
        return (int) a.keySet().stream().filter(b::containsKey).count();
    }

    static void cardsDoWhatTheySay(GameTestHelper t) {
        List<String> problems = new ArrayList<>();
        GenContext ctx = ctx(t);
        for (String what : List.of("scguns:m3_carabine", "scguns:boomstick", "minecraft:diamond_chestplate", "minecraft:iron_sword")) {
            for (int roll = 0; roll < 10; roll++) {
                // From nothing to mythic.
                ItemStack stack = new ItemStack(item(what));
                int[] atLeast = {1, 2, 3, 5, 7}, cost = {1, 1, 2, 4, 8};
                for (int r = 0; r < RARITIES.length; r++) {
                    if (GearCrafting.cost(Card.RAISE, stack) != cost[r]) problems.add("raising to " + RARITIES[r] + " costs " + GearCrafting.cost(Card.RAISE, stack));
                    var before = affixes(stack);
                    ItemStack raised = GearCrafting.play(Card.RAISE, stack, ctx);
                    var after = affixes(raised);
                    if (GearCrafting.rarity(raised) != rarity(RARITIES[r])) problems.add(what + " did not become " + RARITIES[r]);
                    if (after.size() < Math.min(atLeast[r], 5)) problems.add(RARITIES[r] + " " + what + " has " + after.size());
                    if (shared(before, after) < before.size() - 1) problems.add(what + " lost affixes: " + before + " to " + after);
                    stack = raised;
                }
                if (!GearCrafting.play(Card.RAISE, stack, ctx).isEmpty()) problems.add("raised a mythic item");

                var before = affixes(stack);
                var after = affixes(GearCrafting.play(Card.WILD, stack, ctx));
                if (after.size() != before.size() || shared(before, after) != before.size() - 1) problems.add("Wild Card: " + before + " to " + after);
                ItemStack folded = GearCrafting.play(Card.FOLD, stack, ctx);
                after = affixes(folded);
                if (after.size() != before.size() - 1 || shared(before, after) != after.size()) problems.add("Fold: " + before + " to " + after);
                ItemStack again = GearCrafting.play(Card.ACE, folded, ctx);
                if (affixes(again).size() != before.size() || shared(after, affixes(again)) != after.size()) problems.add("Ace: " + after + " to " + affixes(again));
                after = affixes(GearCrafting.play(Card.REDEAL, stack, ctx));
                if (!after.keySet().equals(before.keySet()) || after.equals(before)) problems.add("Redeal: " + before + " to " + after);
            }
        }
        ItemStack plain = new ItemStack(Items.IRON_SWORD);
        for (Card card : List.of(Card.WILD, Card.ACE, Card.FOLD, Card.REDEAL)) {
            if (GearCrafting.problem(card, plain) == null) problems.add(card + " works on a plain sword");
        }
        if (GearCrafting.problem(Card.RAISE, new ItemStack(Items.STICK)) == null) problems.add("a stick can be raised");
        none(t, problems);
    }

    private static ItemStack stamp(ItemStack stack, AffixInstance inst, Mark mark) {
        ItemStack out = stack.copy();
        Stamps.of(out).with(inst.affix().getId(), mark).save(out);
        return out;
    }

    static void marksHitOnlyTheirAffix(GameTestHelper t) {
        List<String> problems = new ArrayList<>();
        GenContext ctx = ctx(t);
        for (int roll = 0; roll < 30; roll++) {
            ItemStack stack = made(t, roll % 2 == 0 ? "scguns:m3_carabine" : "minecraft:diamond_chestplate", "mythic");
            var before = affixes(stack);
            List<AffixInstance> all = AugmentingMenu.computeItemAffixes(stack);
            for (Mark mark : Mark.values()) {
                for (AffixInstance inst : all) {
                    if (GearCrafting.problem(mark, stack, inst, ctx) != null) continue;
                    ResourceLocation id = inst.affix().getId();
                    ItemStack result = GearCrafting.reforge(stamp(stack, inst, mark), ctx);
                    var after = affixes(result);
                    Set<ResourceLocation> others = new HashSet<>(before.keySet());
                    others.remove(id);
                    for (ResourceLocation other : others) if (!before.get(other).equals(after.get(other))) problems.add(mark + " on " + id + " changed " + other);
                    Set<ResourceLocation> fresh = new HashSet<>(after.keySet());
                    fresh.removeAll(others);
                    if (fresh.size() != 1) {
                        problems.add(mark + " on " + id + " made " + fresh);
                        continue;
                    }
                    ResourceLocation got = fresh.iterator().next();
                    float level = after.get(got);
                    boolean blooded = AffixRegistry.INSTANCE.getValue(got) instanceof BloodedAffix;
                    if (blooded != (mark == Mark.BLOOD)) problems.add(mark + " gave " + got);
                    if (mark == Mark.ARMORER ? !got.equals(id) || Math.abs(level - Math.min(1, before.get(id) + 0.25f)) > 0.001f : got.equals(id)) problems.add(mark + " made " + got + " of " + id);
                    if (mark == Mark.GREATER && level < 0.5f || mark == Mark.PERFECT && level < 0.8f) problems.add(mark + " rolled " + level);
                    if (!Stamps.of(result).protects(got) || GearCrafting.isStamped(result)) problems.add(got + " is not locked");
                    // Cards leave it alone, and there is no second reforge with marks.
                    ItemStack played = GearCrafting.play(Card.WILD, GearCrafting.play(Card.REDEAL, result, ctx), ctx);
                    if (!Float.valueOf(level).equals(affixes(played).get(got))) problems.add("cards changed the locked " + got);
                    if (GearCrafting.problem(Mark.PROOF, result, AugmentingMenu.computeItemAffixes(result).getFirst(), ctx) == null) problems.add("marks work twice");
                    // An ordinary reforge clears it.
                    LootController.createLootItem(result, rarity("mythic"), ctx);
                    if (!Stamps.of(result).locked().isEmpty()) problems.add("locks survive an ordinary reforge");
                }
            }
            // Several marks at once.
            ItemStack many = stack.copy();
            for (AffixInstance inst : all) if (GearCrafting.problem(Mark.PROOF, many, inst, ctx) == null) Stamps.of(many).with(inst.affix().getId(), Mark.PROOF).save(many);
            int marks = Stamps.of(many).marks().size();
            ItemStack result = GearCrafting.reforge(many, ctx);
            if (affixes(result).size() != before.size() || Stamps.of(result).locked().size() != marks) problems.add(marks + " marks at once: " + before + " to " + affixes(result));
        }
        none(t, problems);
    }

    private static int count(ServerPlayer p, ReforgingMenu menu, int slot) {
        return menu.getSlot(slot).getItem().getCount();
    }

    /** With the menus that players use. */
    static void tablesTakeTheCurrency(GameTestHelper t) {
        FakePlayer p = player(t, WorldTier.PINNACLE);
        ItemStack gun = made(t, "scguns:m3_carabine", "rare");

        t.setBlock(TABLE, net.minecraft.world.level.block.Block.byItem(item("apotheosis:augmenting_table")));
        AugmentingMenu augment = new AugmentingMenu(1, p.getInventory(), t.absolutePos(TABLE));
        p.getInventory().setItem(0, mark(Mark.PROOF, 2));
        int slot = augment.slots.stream().filter(s -> s.container == p.getInventory() && s.getContainerSlot() == 0).findFirst().orElseThrow().index;
        augment.quickMoveStack(p, slot);
        t.assertTrue(CraftingContent.mark(augment.getSigils()) == Mark.PROOF, "a shift click puts marks in the table");
        augment.getSlot(0).set(gun);
        List<AffixInstance> all = AugmentingMenu.computeItemAffixes(gun);
        int pick = -1;
        for (int i = 0; i < all.size(); i++) if (StampingBench.problem(augment, p, all.get(i)) == null) pick = i;
        t.assertTrue(pick >= 0, "no affix can be stamped");
        t.assertFalse(augment.clickMenuButton(p, AugmentingMenu.REROLL | pick << 1), "marks pay for a sigil's work");
        t.assertTrue(augment.clickMenuButton(p, StampingBench.BUTTON + pick), "stamping");
        t.assertTrue(augment.getSigils().getCount() == 1, "one mark is used, left: " + augment.getSigils().getCount());
        t.assertFalse(augment.clickMenuButton(p, StampingBench.BUTTON + pick), "stamping the same affix again");
        ResourceLocation stamped = all.get(pick).affix().getId();
        ItemStack marked = augment.getMainItem().copy();
        t.assertTrue(Stamps.of(marked).protects(stamped), "the mark is on the gun");
        augment.getSlot(1).set(new ItemStack(item("apotheosis:sigil_of_enhancement"), 64));
        t.assertFalse(augment.clickMenuButton(p, AugmentingMenu.REROLL | pick << 1), "sigils change a stamped affix");
        augment.getSlot(0).set(ItemStack.EMPTY);
        augment.getSlot(1).set(ItemStack.EMPTY);

        t.setBlock(TABLE, net.minecraft.world.level.block.Block.byItem(item("apotheosis:reforging_table")));
        ReforgingMenu reforge = new ReforgingMenu(2, p.getInventory(), t.absolutePos(TABLE));
        reforge.getSlot(1).set(new ItemStack(item("apotheosis:luminous_crystal_shard"), 64));
        reforge.getSlot(2).set(new ItemStack(item("apotheosis:sigil_of_rebirth"), 64));
        reforge.getSlot(0).set(marked.copy());
        ItemStack result = reforge.getSlot(3).getItem().copy();
        t.assertTrue(Stamps.of(result).locked().size() == 1 && !affixes(result).containsKey(stamped), "the marks take effect");
        reforge.getSlot(0).set(ItemStack.EMPTY);
        reforge.getSlot(0).set(marked.copy());
        t.assertTrue(ItemStack.isSameItemSameComponents(result, reforge.getSlot(3).getItem()), "putting it in again shows the same results");
        t.assertTrue(reforge.getSlot(3).mayPickup(p), "the first result can be taken");
        int cost = reforge.getMatCost(0);
        reforge.getSlot(3).onTake(p, result);
        t.assertTrue(cost > 0 && count(p, reforge, 1) == 64 - cost && reforge.getSlot(0).getItem().isEmpty(), "the usual material pays: " + count(p, reforge, 1));

        // The same gun with the material of another rarity is an ordinary reforge.
        reforge.getSlot(1).set(new ItemStack(item("apotheosis:arcane_sands"), 64));
        reforge.getSlot(0).set(marked.copy());
        t.assertTrue(GearCrafting.rarity(reforge.getSlot(3).getItem()) == rarity("epic") && Stamps.of(reforge.getSlot(3).getItem()).equals(Stamps.NONE), "an ordinary reforge starts anew");
        reforge.getSlot(0).set(ItemStack.EMPTY);

        // Cards.
        reforge.getSlot(1).set(ItemStack.EMPTY);
        p.getInventory().setItem(0, card(Card.RAISE, 5));
        slot = reforge.slots.stream().filter(s -> s.container == p.getInventory() && s.getContainerSlot() == 0).findFirst().orElseThrow().index;
        reforge.quickMoveStack(p, slot);
        t.assertTrue(count(p, reforge, 1) == 5, "a shift click puts cards in the table");
        reforge.getSlot(0).set(gun.copy());
        ItemStack raised = reforge.getSlot(3).getItem().copy();
        t.assertTrue(GearCrafting.rarity(raised) == rarity("epic"), "Raise makes an epic gun");
        t.assertTrue(reforge.getSlot(3).mayPickup(p) && !reforge.getSlot(4).mayPickup(p), "5 cards pay for the first result, which costs 4, and not for the second");
        int levels = p.experienceLevel;
        reforge.getSlot(3).onTake(p, raised);
        t.assertTrue(count(p, reforge, 1) == 1 && p.experienceLevel == levels, "cards left: " + count(p, reforge, 1) + ", levels: " + p.experienceLevel);

        t.setBlock(TABLE, net.minecraft.world.level.block.Block.byItem(item("apotheosis:simple_reforging_table")));
        ReforgingMenu simple = new ReforgingMenu(3, p.getInventory(), t.absolutePos(TABLE));
        simple.getSlot(1).set(card(Card.RAISE, 64));
        simple.getSlot(0).set(gun.copy());
        t.assertTrue(simple.getSlot(3).getItem().isEmpty(), "the simple table makes an epic gun");
        simple.getSlot(1).set(card(Card.WILD, 64));
        t.assertFalse(simple.getSlot(3).getItem().isEmpty(), "the simple table takes no cards for a rare gun");
        simple.getSlot(0).set(ItemStack.EMPTY);
        simple.getSlot(1).set(ItemStack.EMPTY);
        t.setBlock(TABLE, net.minecraft.world.level.block.Blocks.AIR);
        t.succeed();
    }

    static void rewardsFollowTheWorldTier(GameTestHelper t) {
        List<String> problems = new ArrayList<>();
        double[] chance = {0, 0.01, 0.015, 0.02, 0.03}, raidBlood = {0, 0, 0.1, 0.15, 0.2}, invaderBlood = {0.1, 0.1, 0.15, 0.2, 0.3};
        int[] kinds = {2, 5, 7, 8, 9};
        Item blood = CraftingContent.MARKS.get(Mark.BLOOD).get();
        for (WorldTier tier : WorldTier.values()) {
            FakePlayer p = player(t, tier);
            int i = tier.ordinal(), n = 20_000, monsters = 0;
            for (int k = 0; k < n; k++) monsters += CurrencyDrops.roll("monster", p).size();
            if (Math.abs(monsters / (double) n - chance[i]) > 0.005) problems.add("monsters in " + tier + " drop " + monsters + " of " + n);
            for (boolean raid : new boolean[]{false, true}) {
                Set<String> seen = new TreeSet<>();
                int bloods = 0, rolls = 3000;
                for (int k = 0; k < rolls; k++) {
                    int normal = 0;
                    for (ItemStack stack : CurrencyDrops.roll(raid ? "raid" : "invader", p)) {
                        if (stack.is(blood)) bloods++;
                        else if (stack.is(dev.shadowsoffire.apotheosis.Apoth.Items.GEM)) continue; // See UniqueGemChecks.
                        else {
                            normal += stack.getCount();
                            seen.add(stack.getItem().toString());
                        }
                    }
                    if (raid ? normal < 2 || normal > 4 : normal != 1) problems.add((raid ? "raid" : "Invader") + " gave " + normal);
                }
                if (seen.size() != kinds[i]) problems.add(tier + " gives " + seen);
                if (Math.abs(bloods / (double) rolls - (raid ? raidBlood : invaderBlood)[i]) > 0.04) problems.add((raid ? "raids" : "Invaders") + " in " + tier + " gave " + bloods + " Blood Marks of " + rolls);
            }
        }
        none(t, problems);
    }

    /** A raid pays each winner on the spot, in items only they can pick up. */
    static void raidPaysItsWinners(GameTestHelper t) {
        FakePlayer p = player(t, WorldTier.SUMMIT);
        CurrencyDrops.onRaidWon(p);
        var drops = t.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(p.blockPosition()).inflate(3), e -> p.getUUID().equals(e.getTarget()));
        t.assertTrue(drops.size() >= 2, drops.size() + " rewards");
        drops.forEach(ItemEntity::discard);
        t.succeed();
    }

    static void recipesExist(GameTestHelper t) {
        List<String> problems = new ArrayList<>();
        var recipes = t.getLevel().getRecipeManager();
        for (String id : List.of("armorers_mark", "raise_card", "fold_card", "wild_card", "proof_mark", "augmenting_table")) {
            if (recipes.byKey(ScorchedSkills.id(id)).isEmpty()) problems.add("no recipe " + id);
        }
        none(t, problems);
    }

    private static ItemStack with(String item, String affix, float level) {
        ItemStack stack = new ItemStack(item(item));
        AffixHelper.setRarity(stack, rarity("mythic"));
        AffixHelper.applyAffix(stack, new AffixInstance(AffixRegistry.INSTANCE.holder(ScorchedSkills.id(affix)), level, RarityRegistry.INSTANCE.holder(rarity("mythic")), stack));
        if (AffixHelper.getAffixes(stack).isEmpty()) throw new IllegalStateException(affix + " does not fit " + item);
        return stack;
    }

    static void bloodedAffixesWork(GameTestHelper t) {
        // Bottomless: about 28% of shots are free, and the last round is known while it is fired.
        FakePlayer p = player(t, WorldTier.PINNACLE);
        p.getAttribute(dev.shadowsoffire.apothic_attributes.api.ALObjects.Attributes.CRIT_CHANCE).setBaseValue(0);
        DamageSource beam = new DamageSource(p.registryAccess().holderOrThrow(ScorchedGunsCompat.BULLET), null, p);
        ItemStack last = with("scguns:m3_carabine", "gun/blooded/last_word", 1);
        p.setItemInHand(InteractionHand.MAIN_HAND, last);
        float[] dealt = new float[2];
        for (int rounds = 1; rounds <= 2; rounds++) {
            last.remove(net.minecraft.core.component.DataComponents.CUSTOM_DATA);
            ScorchedGunsCompat.loadRounds(last, rounds);
            t.assertTrue(ScorchedGunsCompat.loadedAmmo(last) == rounds, "loaded " + ScorchedGunsCompat.loadedAmmo(last));
            var target = t.spawnWithNoFreeWill(EntityType.HUSK, 3, 2, 3);
            float before = target.getHealth();
            Shots.fire(p, last, () -> target.hurt(beam, 4));
            dealt[rounds - 1] = before - target.getHealth();
            target.discard();
        }
        t.assertTrue(Math.abs(dealt[0] / dealt[1] - 2.25) < 0.02, "the last round dealt " + dealt[0] + ", another " + dealt[1]);

        // Contagious: a kill passes poison on.
        p.setItemInHand(InteractionHand.MAIN_HAND, with("scguns:m3_carabine", "gun/blooded/contagious", 1));
        var sick = t.spawnWithNoFreeWill(EntityType.PILLAGER, 3, 2, 3);
        var near = t.spawnWithNoFreeWill(EntityType.PILLAGER, 5, 2, 3);
        sick.addEffect(new MobEffectInstance(MobEffects.WITHER, 400, 0));
        sick.hurt(beam, 1000);
        t.assertTrue(near.hasEffect(MobEffects.WITHER), "the statuses spread");
        near.discard();

        // Restless boots.
        p.setItemSlot(EquipmentSlot.FEET, with("minecraft:iron_boots", "armor/blooded/restless", 1));
        Triggers.reloadFinished(p);
        MobEffectInstance speed = p.getEffect(MobEffects.MOVEMENT_SPEED);
        t.assertTrue(speed != null && speed.getAmplifier() == 1 && speed.getDuration() == 110, "speed after a reload: " + speed);

        // Undying: once.
        ServerPlayer real = new ServerPlayer(t.getLevel().getServer(), t.getLevel(), new GameProfile(UUID.randomUUID(), "survivor"),
                net.minecraft.server.level.ClientInformation.createDefault());
        real.connection = p.connection;
        real.setPos(p.position());
        real.setItemSlot(EquipmentSlot.CHEST, with("minecraft:iron_chestplate", "armor/blooded/undying", 1));
        real.die(real.damageSources().generic());
        t.assertTrue(real.getHealth() == 1 && !real.isDeadOrDying(), "a deadly hit is survived");
        var again = new net.neoforged.neoforge.event.entity.living.LivingDeathEvent(real, real.damageSources().generic());
        t.assertFalse(net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(again).isCanceled(), "a second one right after is not");
        t.succeed();
    }
}
