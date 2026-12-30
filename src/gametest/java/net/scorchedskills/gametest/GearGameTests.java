package net.scorchedskills.gametest;

import com.hollingsworth.arsnouveau.api.perk.PerkAttributes;
import com.hollingsworth.arsnouveau.common.crafting.recipes.EnchantingApparatusRecipe;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.scorchedskills.ScorchedSkills;
import net.scorchedskills.arcana.Mana;
import net.scorchedskills.compat.ScorchedGunsCompat;
import net.scorchedskills.element.Element;
import net.scorchedskills.event.PlayerEvents;
import net.scorchedskills.gear.GearContent;
import net.scorchedskills.gear.SoulExoSuitCoreItem;
import net.scorchedskills.gun.ArcanaRounds;
import top.ribs.scguns.common.Gun;
import top.ribs.scguns.common.ReloadTracker;
import top.ribs.scguns.common.exosuit.ExoSuitData;
import top.ribs.scguns.common.exosuit.ExoSuitPowerManager;
import top.ribs.scguns.common.network.ServerPlayHandler;
import top.ribs.scguns.init.ModSyncedDataKeys;
import top.ribs.scguns.item.GunItem;
import top.ribs.scguns.network.message.C2SMessageShoot;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;

/** The magitek guns that reload with mana, and the ExoSuit core that runs on it. */
@GameTestHolder(ScorchedSkills.MODID)
@PrefixGameTestTemplate(false)
public final class GearGameTests {
    private static final String TEMPLATE = "igloo/top";
    private static final String NS = "minecraft";

    private static FakePlayer player(GameTestHelper t, ItemStack held, float mana) {
        FakePlayer p = new FakePlayer(t.getLevel(), new GameProfile(UUID.randomUUID(), "tester"));
        p.setPos(t.absoluteVec(new Vec3(2, 2, 2)));
        p.setItemInHand(InteractionHand.MAIN_HAND, held);
        PlayerEvents.refreshAttributes(p);
        p.getAttribute(PerkAttributes.MAX_MANA).setBaseValue(900);
        Mana.set(p, mana);
        return p;
    }

    private static ItemStack empty(Supplier<Item> gun) {
        ItemStack stack = new ItemStack(gun.get());
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putInt(ScorchedGunsCompat.AMMO_TAG, 0));
        return stack;
    }

    private static void same(GameTestHelper t, double actual, double expected, String what) {
        t.assertTrue(Math.abs(actual - expected) < 0.01, what + ": expected " + expected + ", got " + actual);
    }

    /** Each gun loads its whole magazine for its price, fires, and gives the mana of the rest back. */
    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void manaGunsReloadWithMana(GameTestHelper t) {
        Map<Supplier<Item>, int[]> guns = Map.of(GearContent.VESPER, new int[]{6, 8}, GearContent.COVENANT, new int[]{8, 7}, GearContent.RELIQUARY, new int[]{4, 20});
        guns.forEach((gun, want) -> {
            FakePlayer p = player(t, empty(gun), 900);
            ItemStack stack = p.getMainHandItem();
            String name = gun.get().toString();
            int size = want[0], price = want[1];
            same(t, ScorchedGunsCompat.magazineSize(stack), size, name + " magazine");
            t.assertFalse(Gun.hasAmmo(stack), name + " can't fire while empty");
            ReloadTracker tracker = new ReloadTracker(p);
            t.assertFalse(tracker.hasNoAmmo(p), name + " can reload");
            if (gun == GearContent.RELIQUARY) tracker.increaseMagAmmo(p);
            else {
                ModSyncedDataKeys.RELOADING.setValue(p, true);
                tracker.increaseAmmo(p);
                same(t, ScorchedGunsCompat.loadedAmmo(stack), 1, name + " loads one round at a time");
                for (int i = 1; i < size; i++) tracker.increaseAmmo(p);
            }
            same(t, ScorchedGunsCompat.loadedAmmo(stack), size, name + " after the reload");
            same(t, Mana.amount(p), 900 - size * price, name + ": mana after the reload");
            ModSyncedDataKeys.RELOADING.setValue(p, false);
            ServerPlayHandler.handleShoot(new C2SMessageShoot(0f, 0f), p);
            same(t, ScorchedGunsCompat.loadedAmmo(stack), size - 1, name + " after a shot");
            ServerPlayHandler.handleUnload(p);
            same(t, ScorchedGunsCompat.loadedAmmo(stack), 0, name + " after unloading");
            same(t, Mana.amount(p), 900 - price, name + ": mana after unloading");
            same(t, p.getInventory().countItem(GearContent.MANA_CHARGE.get()), 0, name + ": unloading gives no items");
        });
        t.succeed();
    }

    /** With little mana as many rounds go in as it pays for. Items never count as ammo. */
    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void manaGunsLoadWhatTheManaPaysFor(GameTestHelper t) {
        FakePlayer p = player(t, empty(GearContent.RELIQUARY), 50);
        ItemStack stack = p.getMainHandItem();
        p.getInventory().add(new ItemStack(GearContent.MANA_CHARGE.get(), 10));
        same(t, Gun.getReserveAmmoCount(p, stack, ((GunItem) stack.getItem()).getModifiedGun(stack)), 2, "rounds that the ammo counter shows");
        new ReloadTracker(p).increaseMagAmmo(p);
        same(t, ScorchedGunsCompat.loadedAmmo(stack), 2, "rounds for 50 mana");
        same(t, Mana.amount(p), 10, "mana left");
        t.assertTrue(ArcanaRounds.lacksMana(p, stack), "10 mana is too little for a round");
        t.assertTrue(new ReloadTracker(p).hasNoAmmo(p), "no reload");
        new ReloadTracker(p).increaseMagAmmo(p);
        same(t, ScorchedGunsCompat.loadedAmmo(stack), 2, "rounds without mana");
        same(t, p.getInventory().countItem(GearContent.MANA_CHARGE.get()), 10, "items left alone");
        t.succeed();
    }

    /** Arcana Feed is not wasted on them: rounds get cheaper. */
    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void arcanaFeedDiscountsManaGuns(GameTestHelper t) {
        ItemStack stack = empty(GearContent.VESPER);
        var feed = t.getLevel().registryAccess().holderOrThrow(ArcanaRounds.ENCHANTMENT);
        t.assertTrue(feed.value().canEnchant(stack), "Arcana Feed fits the Vesper");
        stack.enchant(feed, 2);
        same(t, ArcanaRounds.roundCost(stack, null), 4, "mana per round at level II");
        t.succeed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void manaGunsHaveTheirElement(GameTestHelper t) {
        var husk = t.spawn(EntityType.HUSK, 3, 2, 3);
        husk.setNoAi(true);
        var type = t.getLevel().registryAccess().holderOrThrow(ScorchedGunsCompat.BULLET);
        Map.of(GearContent.VESPER, Element.MAGIC, GearContent.COVENANT, Element.HOLY, GearContent.RELIQUARY, Element.PLASMA).forEach((gun, element) -> {
            Set<Element> got = Element.of(new DamageSource(type, null, player(t, new ItemStack(gun.get()), 0)), husk);
            t.assertTrue(got.equals(Set.of(element)), gun.getId() + " is " + got);
        });
        t.succeed();
    }

    /** The Covenant heals an ally by 4 and doesn't hurt them. */
    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void covenantHealsAllies(GameTestHelper t) {
        FakePlayer p = player(t, ItemStack.EMPTY, 0);
        ItemStack gun = new ItemStack(GearContent.COVENANT.get());
        p.setItemInHand(InteractionHand.MAIN_HAND, gun);
        // Fake players don't tick, so nothing else applies what they hold.
        gun.forEachModifier(EquipmentSlot.MAINHAND, (attribute, modifier) -> p.getAttribute(attribute).addOrUpdateTransientModifier(modifier));
        Wolf pet = t.spawn(EntityType.WOLF, 2, 2, 3);
        pet.setNoAi(true);
        pet.tame(p);
        pet.setHealth(5);
        pet.hurt(new DamageSource(t.getLevel().registryAccess().holderOrThrow(ScorchedGunsCompat.BULLET), null, p), 12);
        same(t, pet.getHealth(), 9, "health of an ally after a hit");
        t.succeed();
    }

    /** The core fills up from the wearer's mana, feeds the suit's modules, and stops when the mana is gone. */
    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void soulCoreRunsTheExoSuit(GameTestHelper t) {
        FakePlayer p = player(t, ItemStack.EMPTY, 100);
        ItemStack suit = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("scguns", "exo_suit_chestplate")));
        ExoSuitData.setUpgradeInSlot(suit, 0, new ItemStack(GearContent.SOUL_EXO_SUIT_CORE.get()));
        p.setItemSlot(EquipmentSlot.CHEST, suit);
        t.assertFalse(ScorchedGunsCompat.exoSuitCore(p).isEmpty(), "the suit takes it as a power core");
        same(t, energy(p), 0, "energy of a new core");
        SoulExoSuitCoreItem.charge(p);
        same(t, energy(p), 160, "energy after a second");
        same(t, Mana.amount(p), 84, "mana after a second");
        t.assertTrue(ExoSuitPowerManager.consumeEnergy(p, "jetpack", 80), "the jetpack runs");
        same(t, energy(p), 80, "energy after the jetpack");
        for (int i = 0; i < 5; i++) SoulExoSuitCoreItem.charge(p);
        same(t, energy(p), SoulExoSuitCoreItem.CAPACITY, "energy of a full core");
        same(t, Mana.amount(p), 52, "a full core takes no mana");
        ExoSuitPowerManager.consumeEnergy(p, "jetpack", 400);
        Mana.set(p, 3);
        for (int i = 0; i < 3; i++) SoulExoSuitCoreItem.charge(p);
        same(t, energy(p), 30, "energy from the last 3 mana");
        t.assertFalse(ExoSuitPowerManager.consumeEnergy(p, "jetpack", 80), "the jetpack stops");
        t.succeed();
    }

    private static int energy(Player p) {
        return ScorchedGunsCompat.exoSuitCore(p).getCapability(Capabilities.EnergyStorage.ITEM).getEnergyStored();
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void gearHasRecipes(GameTestHelper t) {
        for (String name : new String[]{"vesper", "covenant", "reliquary", "soul_exo_suit_core"}) {
            var recipe = t.getLevel().getRecipeManager().byKey(ScorchedSkills.id(name));
            t.assertTrue(recipe.isPresent(), "a recipe for " + name);
            t.assertTrue(recipe.get().value().getResultItem(t.getLevel().registryAccess()).is(BuiltInRegistries.ITEM.get(ScorchedSkills.id(name))), "it makes " + name);
            var apparatus = (EnchantingApparatusRecipe) recipe.get().value();
            t.assertTrue(apparatus.pedestalItems().size() == 8 && apparatus.pedestalItems().stream().noneMatch(i -> i.isEmpty()) && !apparatus.reagent().isEmpty(), "all ingredients of " + name + " exist");
        }
        t.succeed();
    }
}
