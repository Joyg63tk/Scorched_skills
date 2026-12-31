package net.scorchedskills.gametest;

import com.hollingsworth.arsnouveau.api.perk.PerkAttributes;
import com.hollingsworth.arsnouveau.common.crafting.recipes.EnchantingApparatusRecipe;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.scorchedskills.ScorchedSkills;
import net.scorchedskills.arcana.ActiveSkills.Result;
import net.scorchedskills.arcana.Mana;
import net.scorchedskills.armor.Aegis;
import net.scorchedskills.armor.ArmorContent;
import net.scorchedskills.armor.ArmorSet;
import net.scorchedskills.armor.ArmorSets;
import net.scorchedskills.armor.Paladin;
import net.scorchedskills.armor.SetArmorItem;
import net.scorchedskills.element.Element;
import net.scorchedskills.element.ElementAttributes;
import top.ribs.scguns.common.exosuit.ExoSuitData;
import top.theillusivec4.curios.api.CuriosApi;

import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

/** The elemental armor sets. The players here don't tick by themselves. */
@GameTestHolder(ScorchedSkills.MODID)
@PrefixGameTestTemplate(false)
public final class ArmorGameTests {
    private static final String TEMPLATE = "igloo/top";
    private static final String NS = "minecraft";

    /** A fake player that can be hurt and killed like a real one. */
    private static final class Mortal extends FakePlayer {
        Mortal(GameTestHelper t) {
            super(t.getLevel(), new GameProfile(UUID.randomUUID(), "tester"));
            t.getLevel().addNewPlayer(this);
            try {
                var field = ServerPlayer.class.getDeclaredField("spawnInvulnerableTime");
                field.setAccessible(true);
                field.setInt(this, 0);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
        }

        @Override
        public boolean isInvulnerableTo(DamageSource source) {
            return false;
        }

        @Override
        public void die(DamageSource source) {
            CommonHooks.onLivingDeath(this, source);
        }
    }

    private static void near(GameTestHelper t, double actual, double expected, String what) {
        t.assertTrue(Math.abs(actual - expected) < 0.02, what + ": expected " + expected + ", got " + actual);
    }

    @SafeVarargs
    private static ServerPlayer player(GameTestHelper t, Supplier<Item>... pieces) {
        ServerPlayer p = new Mortal(t);
        p.setPos(t.absoluteVec(new Vec3(3, 2, 3)));
        p.getAttribute(PerkAttributes.MAX_MANA).setBaseValue(500);
        p.getAttribute(Attributes.ARMOR).setBaseValue(0);
        wear(p, pieces);
        Mana.set(p, 200);
        Paladin.tick(p);
        return p;
    }

    @SafeVarargs
    static void wear(ServerPlayer p, Supplier<Item>... pieces) {
        for (Supplier<Item> piece : pieces) {
            ItemStack stack = new ItemStack(piece.get());
            if (piece.get() instanceof ArmorItem armor) p.setItemSlot(armor.getEquipmentSlot(), stack);
            else put(p, stack, 0);
        }
    }

    private static void put(ServerPlayer p, ItemStack stack, int slot) {
        var inv = CuriosApi.getCuriosInventory(p).orElseThrow();
        inv.setEquippedCurio(stack.is(ArmorContent.OATH_RING.get()) ? "ring" : "trinket", slot, stack);
    }

    /** A villager, which counts as an ally of everyone. */
    private static Mob villager(GameTestHelper t, double x) {
        Mob mob = t.spawn(EntityType.VILLAGER, new Vec3(x, 2, 3));
        mob.setNoAi(true);
        return mob;
    }

    private static float hurt(LivingEntity target, float amount) {
        float before = target.getHealth();
        target.invulnerableTime = 0;
        target.hurt(target.damageSources().magic(), amount);
        return before - target.getHealth();
    }

    private static Aegis dome(ServerPlayer p) {
        List<Aegis> all = p.level().getEntitiesOfClass(Aegis.class, p.getBoundingBox().inflate(3));
        return all.isEmpty() ? null : all.getFirst();
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void setCountsDifferentPieces(GameTestHelper t) {
        ServerPlayer p = player(t);
        var inv = CuriosApi.getCuriosInventory(p).orElseThrow();
        near(t, inv.getStacksHandler("trinket").orElseThrow().getSlots(), 2, "trinket slots");
        near(t, inv.getStacksHandler("ring").orElseThrow().getSlots(), 2, "ring slots");
        t.assertTrue(CuriosApi.getItemStackSlots(new ItemStack(ArmorContent.SWORN_SEAL.get()), p).keySet().equals(java.util.Set.of("trinket")), "the seal is a trinket");
        t.assertTrue(CuriosApi.getItemStackSlots(new ItemStack(ArmorContent.OATH_RING.get()), p).containsKey("ring"), "the ring is a ring");
        near(t, ArmorSets.parts(p, ArmorSet.PALADIN).size(), 0, "pieces at first");
        put(p, new ItemStack(ArmorContent.OATH_RING.get()), 0);
        put(p, new ItemStack(ArmorContent.OATH_RING.get()), 1);
        Paladin.tick(p);
        near(t, ArmorSets.parts(p, ArmorSet.PALADIN).size(), 1, "pieces with two rings");
        near(t, p.getAttributeValue(ElementAttributes.HOLY_DAMAGE), 3, "holy damage with two rings");
        near(t, p.getAttributeValue(ElementAttributes.thresholdOf(Element.HOLY)), 1, "threshold with one piece");
        wear(p, ArmorContent.VIGIL_HELM, ArmorContent.BULWARK_PLATE, ArmorContent.OATH_GREAVES, ArmorContent.PILGRIM_SABATONS, ArmorContent.SWORN_SEAL);
        Paladin.tick(p);
        near(t, ArmorSets.parts(p, ArmorSet.PALADIN).size(), 6, "pieces of the whole set");
        near(t, p.getAttributeValue(ElementAttributes.thresholdOf(Element.HOLY)), 0.8, "threshold with the set");
        put(p, ItemStack.EMPTY, 0);
        inv.setEquippedCurio("ring", 0, ItemStack.EMPTY);
        inv.setEquippedCurio("ring", 1, ItemStack.EMPTY);
        Paladin.tick(p);
        near(t, p.getAttributeValue(ElementAttributes.HOLY_DAMAGE), 0, "holy damage without a ring");
        p.discard();
        t.succeed();
    }

    /** Each bonus adds to the wings, which only show with one. */
    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void bonusesGrowWithPieces(GameTestHelper t) {
        ServerPlayer p = player(t);
        int[] want = {0, 1, 1, 2, 2, 3};
        for (int i = 0; i < want.length; i++) {
            wear(p, ArmorContent.PIECES.get(i));
            near(t, ArmorSets.bonuses(p, ArmorSet.PALADIN), want[i], "bonuses with " + (i + 1) + " pieces");
            t.assertTrue(ArmorSets.shown(p) == (want[i] > 0 ? ArmorSet.PALADIN : null), "the set shown with " + (i + 1) + " pieces");
        }
        p.discard();
        t.succeed();
    }

    /** Each piece gives mana and holds a thread. */
    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void armorGivesManaAndHoldsThreads(GameTestHelper t) {
        for (var piece : ArmorContent.PIECES) {
            if (!(piece.get() instanceof SetArmorItem)) continue;
            ItemStack stack = new ItemStack(piece.get());
            double[] mana = new double[1];
            stack.forEachModifier(((ArmorItem) piece.get()).getEquipmentSlot(), (attribute, modifier) -> {
                if (attribute.is(PerkAttributes.MAX_MANA)) mana[0] += modifier.amount();
            });
            near(t, mana[0], 25, piece.getId() + " mana");
            var threads = com.hollingsworth.arsnouveau.api.util.PerkUtil.getPerkHolder(stack);
            t.assertTrue(threads != null && threads.getSlotsForTier(stack).size() == 1, piece.getId() + " has one thread slot");
        }
        t.succeed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void aegisProtectsAndHeals(GameTestHelper t) {
        ServerPlayer p = player(t, ArmorContent.BULWARK_PLATE);
        Mob ally = villager(t, 5);
        Mob husk = t.spawn(EntityType.HUSK, new Vec3(4, 2, 5));
        husk.setNoAi(true);
        t.assertTrue(ArmorSets.tryUsePower(p, ArmorSet.PALADIN) == Result.OK, "Aegis");
        near(t, Mana.amount(p), 160, "mana after Aegis");
        t.assertTrue(ArmorSets.tryUsePower(p, ArmorSet.PALADIN) == Result.COOLDOWN, "cooldown");
        near(t, hurt(ally, 10), 7, "damage to an ally inside");
        near(t, hurt(husk, 5), 5, "damage to an enemy inside");
        p.setHealth(10);
        near(t, hurt(p, 5), 3.5, "damage to the owner");
        Aegis dome = dome(p);
        t.assertTrue(dome != null, "there is a dome");
        float before = ally.getHealth();
        for (int i = 0; i < 20; i++) {
            dome.tickCount++;
            dome.tick();
        }
        near(t, ally.getHealth() - before, 1, "healing in a second");
        near(t, p.getHealth(), 7.5, "the owner heals too");
        ally.setPos(p.position().add(7, 0, 0));
        near(t, hurt(ally, 5), 5, "damage outside the dome");
        dome.tickCount = Aegis.LIFE;
        dome.tickCount++;
        dome.tick();
        t.assertTrue(dome.isRemoved(), "the dome ends");
        p.discard();
        t.succeed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void powerNeedsMana(GameTestHelper t) {
        ServerPlayer p = player(t, ArmorContent.BULWARK_PLATE);
        Mana.set(p, 39);
        t.assertTrue(ArmorSets.tryUsePower(p, ArmorSet.PALADIN) == Result.NOT_ENOUGH_MANA, "39 mana is too little");
        t.assertTrue(dome(p) == null, "no dome");
        p.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
        t.assertTrue(ArmorSets.power(p) == null, "no power without the chestplate");
        p.discard();
        t.succeed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void greavesBrace(GameTestHelper t) {
        ServerPlayer p = player(t, ArmorContent.OATH_GREAVES);
        p.setPos(p.position().add(0.1, 0, 0));
        Paladin.tick(p);
        near(t, hurt(p, 10), 10, "damage while moving");
        near(t, p.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE), 0, "knockback resistance while moving");
        p.setHealth(20);
        p.setShiftKeyDown(true);
        Paladin.tick(p);
        near(t, hurt(p, 10), 8.5, "damage while sneaking");
        near(t, p.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE), 1, "knockback resistance while sneaking");
        p.setShiftKeyDown(false);
        p.setHealth(20);
        for (int i = 0; i < 6; i++) Paladin.tick(p);
        near(t, hurt(p, 10), 8.5, "damage while standing still");
        p.setItemSlot(EquipmentSlot.LEGS, ItemStack.EMPTY);
        Paladin.tick(p);
        near(t, p.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE), 0, "knockback resistance without them");
        p.discard();
        t.succeed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void sabatonsRunToTheRescue(GameTestHelper t) {
        ServerPlayer p = player(t, ArmorContent.PILGRIM_SABATONS);
        Mob ally = villager(t, 6);
        double speed = p.getAttributeValue(Attributes.MOVEMENT_SPEED);
        p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 200, 3));
        Paladin.tick(p);
        near(t, p.getAttributeValue(Attributes.MOVEMENT_SPEED), speed, "speed with Slowness");
        p.setSprinting(true);
        double sprint = p.getAttributeValue(Attributes.MOVEMENT_SPEED);
        p.setYRot(-90); // east, where the ally is
        p.tickCount = 5;
        Paladin.tick(p);
        near(t, p.getAttributeValue(Attributes.MOVEMENT_SPEED), sprint, "speed toward a healthy ally");
        ally.setHealth(5);
        Paladin.tick(p);
        t.assertTrue(Math.abs(p.getAttributeValue(Attributes.MOVEMENT_SPEED) / sprint - 1.3) < 0.001, "30% faster toward a hurt ally");
        p.setYRot(90);
        Paladin.tick(p);
        near(t, p.getAttributeValue(Attributes.MOVEMENT_SPEED), sprint, "speed away from them");
        p.setSprinting(false);
        p.setItemSlot(EquipmentSlot.FEET, ItemStack.EMPTY);
        Paladin.tick(p);
        t.assertTrue(p.getAttributeValue(Attributes.MOVEMENT_SPEED) < speed * 0.5, "Slowness is back without the boots");
        p.discard();
        t.succeed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void helmFindsThreats(GameTestHelper t) {
        ServerPlayer p = player(t, ArmorContent.VIGIL_HELM);
        Mob ally = villager(t, 5);
        Mob husk = t.spawn(EntityType.HUSK, new Vec3(4, 2, 5));
        Mob idle = t.spawn(EntityType.HUSK, new Vec3(2, 2, 5));
        husk.setNoAi(true);
        idle.setNoAi(true);
        t.assertTrue(!Paladin.threats(p).contains(husk), "no threat yet");
        husk.setTarget(ally);
        t.assertTrue(Paladin.threats(p).contains(husk), "the husk that attacks a villager");
        t.assertTrue(!Paladin.threats(p).contains(idle), "the other husk");
        husk.setTarget(p);
        t.assertTrue(!Paladin.threats(p).contains(husk), "one that attacks the wearer");
        p.discard();
        t.succeed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void healingBonusAndSeal(GameTestHelper t) {
        ServerPlayer p = player(t, ArmorContent.SWORN_SEAL);
        Mob ally = villager(t, 5);
        ally.setHealth(2);
        near(t, Paladin.heal(p, ally, 2), 2, "healing with one piece");
        near(t, Mana.amount(p), 206, "mana for 2 health");
        Paladin.heal(p, ally, 4);
        near(t, Mana.amount(p), 210, "no more than 10 mana in a second");
        wear(p, ArmorContent.OATH_RING);
        ally.setHealth(2);
        near(t, Paladin.heal(p, ally, 2), 2.5, "healing with two pieces");
        ally.setHealth(ally.getMaxHealth());
        near(t, Paladin.heal(p, ally, 2), 0, "healing someone healthy");
        p.discard();
        t.succeed();
    }

    /** The ring turns a hit on an ally into healing, with the bonus for two pieces. */
    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void ringHealsAllies(GameTestHelper t) {
        ServerPlayer p = player(t, ArmorContent.OATH_RING, ArmorContent.SWORN_SEAL);
        Mob ally = villager(t, 5);
        ally.setHealth(5);
        ally.hurt(p.damageSources().playerAttack(p), 4);
        near(t, ally.getHealth(), 8.75, "health after a hit");
        p.discard();
        t.succeed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void shieldOfTheCompany(GameTestHelper t) {
        ServerPlayer p = player(t, ArmorContent.VIGIL_HELM, ArmorContent.OATH_GREAVES, ArmorContent.PILGRIM_SABATONS);
        Mob ally = villager(t, 5);
        near(t, hurt(ally, 5), 5, "with three pieces");
        wear(p, ArmorContent.OATH_RING);
        near(t, hurt(ally, 5), 4, "with four pieces");
        near(t, Mana.amount(p), 198, "the wearer's mana");
        Mana.set(p, 1);
        ally.setHealth(20);
        near(t, hurt(ally, 5), 4.5, "with mana for half a point");
        ally.setHealth(20);
        Mana.set(p, 200);
        ally.setPos(p.position().add(10, 0, 0));
        near(t, hurt(ally, 5), 5, "10 blocks away");
        p.discard();
        t.succeed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void lastRites(GameTestHelper t) {
        ServerPlayer p = player(t, ArmorContent.VIGIL_HELM, ArmorContent.BULWARK_PLATE, ArmorContent.OATH_GREAVES, ArmorContent.PILGRIM_SABATONS, ArmorContent.OATH_RING);
        Mob ally = villager(t, 5), husk = t.spawn(EntityType.PIGLIN_BRUTE, new Vec3(4, 2, 5));
        husk.setNoAi(true);
        ArmorSets.tryUsePower(p, ArmorSet.PALADIN);
        wear(p, ArmorContent.SWORN_SEAL);
        ally.hurt(ally.damageSources().magic(), 1000);
        near(t, ally.getHealth(), 6, "the ally's health instead of death");
        t.assertTrue(husk.getMaxHealth() - husk.getHealth() > 10, "holy damage to the enemy inside: " + (husk.getMaxHealth() - husk.getHealth()));
        ally.invulnerableTime = 0;
        ally.hurt(ally.damageSources().magic(), 1000);
        t.assertTrue(ally.isDeadOrDying(), "only once in three minutes");
        p.hurt(p.damageSources().magic(), 1000);
        near(t, p.getHealth(), 6, "the wearer's own health");
        p.discard();
        t.succeed();
    }

    /** Without the sixth piece nobody is saved. */
    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void lastRitesNeedsSixPieces(GameTestHelper t) {
        ServerPlayer p = player(t, ArmorContent.VIGIL_HELM, ArmorContent.BULWARK_PLATE, ArmorContent.OATH_GREAVES, ArmorContent.PILGRIM_SABATONS, ArmorContent.OATH_RING);
        Mob ally = villager(t, 5);
        ArmorSets.tryUsePower(p, ArmorSet.PALADIN);
        ally.hurt(ally.damageSources().magic(), 1000);
        t.assertTrue(ally.isDeadOrDying(), "the ally dies");
        p.discard();
        t.succeed();
    }

    /** The ExoSuit piece is used up, but its enchantments stay on and its modules come back. */
    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void craftedFromTheExoSuit(GameTestHelper t) {
        var recipes = t.getLevel().getRecipeManager();
        for (var piece : ArmorContent.PIECES) {
            var recipe = recipes.byKey(piece.getId()).orElse(null);
            t.assertTrue(recipe != null && recipe.value() instanceof EnchantingApparatusRecipe, piece.getId() + " has a recipe");
        }
        var protection = t.getLevel().registryAccess().holderOrThrow(Enchantments.PROTECTION);
        ItemStack suit = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("scguns", "exo_suit_chestplate")));
        suit.enchant(protection, 3);
        ItemStack module = new ItemStack(net.scorchedskills.gear.GearContent.SOUL_EXO_SUIT_CORE.get());
        ExoSuitData.setUpgradeInSlot(suit, 1, module);
        var recipe = (EnchantingApparatusRecipe) recipes.byKey(ArmorContent.BULWARK_PLATE.getId()).orElseThrow().value();
        t.assertTrue(recipe.reagent().test(suit), "an ExoSuit chestplate is the reagent");
        ItemStack plate = suit.transmuteCopy(recipe.result().getItem());
        ServerPlayer p = player(t);
        plate.inventoryTick(p.level(), p, 0, false);
        near(t, p.getInventory().countItem(module.getItem()), 1, "modules given back");
        plate.inventoryTick(p.level(), p, 0, false);
        near(t, p.getInventory().countItem(module.getItem()), 1, "modules after another tick");
        near(t, plate.getEnchantmentLevel(protection), 3, "Protection");
        p.discard();
        t.succeed();
    }
}
