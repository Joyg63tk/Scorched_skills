package net.scorchedskills.gametest;

import com.mojang.authlib.GameProfile;
import dev.shadowsoffire.apotheosis.Apoth;
import dev.shadowsoffire.apotheosis.socket.SocketHelper;
import dev.shadowsoffire.apotheosis.socket.gem.Gem;
import dev.shadowsoffire.apotheosis.socket.gem.GemItem;
import dev.shadowsoffire.apotheosis.socket.gem.GemRegistry;
import dev.shadowsoffire.apotheosis.socket.gem.Purity;
import dev.shadowsoffire.apotheosis.tiers.GenContext;
import dev.shadowsoffire.apotheosis.tiers.WorldTier;
import dev.shadowsoffire.apothic_attributes.api.ALObjects;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.scorchedskills.ScorchedSkills;
import net.scorchedskills.compat.ScorchedGunsCompat;
import net.scorchedskills.compat.apotheosis.UniqueBonus;
import net.scorchedskills.compat.apotheosis.crafting.CurrencyDrops;
import net.scorchedskills.element.Buildup;
import net.scorchedskills.element.Element;
import net.scorchedskills.gem.GemEffect;
import net.scorchedskills.gun.ArcanaRounds;
import net.scorchedskills.gun.Shots;
import top.ribs.scguns.common.ReloadTracker;
import top.ribs.scguns.common.network.ServerPlayHandler;

import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;

/** The checks of the unique gems (see UniqueGemGameTests). */
final class UniqueGemChecks {
    private UniqueGemChecks() {}

    static ItemStack gem(GemEffect effect, Purity purity) {
        Gem gem = GemRegistry.INSTANCE.getValue(ScorchedSkills.id("unique/" + effect.getSerializedName()));
        if (gem == null) throw new IllegalStateException("no gem " + effect);
        return gem.toStack(purity);
    }

    private static ItemStack gun(String id) {
        return new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("scguns", id)));
    }

    static ItemStack with(ItemStack stack, GemEffect effect, Purity purity) {
        if (SocketHelper.getSockets(stack) == 0) SocketHelper.setSockets(stack, 2);
        ItemStack gem = gem(effect, purity);
        if (!SocketHelper.canSocketGemInItem(stack, gem)) throw new IllegalStateException(effect + " does not fit " + stack);
        return SocketHelper.socketGemInItem(stack, gem);
    }

    private static void empty(ItemStack gun) {
        CompoundTag tag = new CompoundTag();
        tag.putInt(ScorchedGunsCompat.AMMO_TAG, 0);
        CustomData.set(DataComponents.CUSTOM_DATA, gun, tag);
    }

    private static FakePlayer player(GameTestHelper t) {
        FakePlayer p = new FakePlayer(t.getLevel(), new GameProfile(UUID.randomUUID(), "jeweler"));
        p.setPos(t.absoluteVec(new Vec3(2, 2, 2)));
        // A crit of Apotheosis' would change the damage at random.
        p.getAttribute(ALObjects.Attributes.CRIT_CHANCE).setBaseValue(0);
        return p;
    }

    private static DamageSource beam(FakePlayer p) {
        return new DamageSource(p.registryAccess().holderOrThrow(ScorchedGunsCompat.BULLET), null, p);
    }

    private static void near(GameTestHelper t, double got, double want, String what) {
        t.assertTrue(Math.abs(got - want) < 0.02, what + ": expected " + want + ", got " + got);
    }

    /** What one hit takes off an unarmored husk with 200 health. */
    private static float dealt(GameTestHelper t, DamageSource source, float damage) {
        LivingEntity husk = husk(t);
        float before = husk.getHealth();
        husk.hurt(source, damage);
        float taken = before - husk.getHealth();
        husk.discard();
        return taken;
    }

    private static LivingEntity husk(GameTestHelper t) {
        LivingEntity husk = t.spawnWithNoFreeWill(EntityType.HUSK, 3, 2, 3);
        husk.getAttribute(Attributes.ARMOR).setBaseValue(0);
        husk.getAttribute(Attributes.MAX_HEALTH).setBaseValue(200);
        husk.setHealth(200);
        return husk;
    }

    static void loadAndFit(GameTestHelper t) {
        for (GemEffect effect : GemEffect.values()) {
            t.assertTrue(gem(effect, Purity.CRACKED).get(Apoth.Components.PURITY) == Purity.FLAWED, effect + " starts at flawed");
            t.assertTrue(net.minecraft.locale.Language.getInstance().has(gem(effect, Purity.FLAWED).getDescriptionId()), effect + " has a name");
        }
        ItemStack rifle = with(gun("m3_carabine"), GemEffect.GLASS_CHAMBER, Purity.NORMAL);
        t.assertFalse(SocketHelper.canSocketGemInItem(rifle, gem(GemEffect.GLASS_CHAMBER, Purity.PERFECT)), "a second Glass Chamber");
        t.assertTrue(SocketHelper.canSocketGemInItem(rifle, gem(GemEffect.BLOOD_PRICE, Purity.PERFECT)), "another gem beside it");
        t.assertFalse(SocketHelper.canSocketGemInItem(rifle, gem(GemEffect.LAST_STAND, Purity.PERFECT)), "an armor gem in a gun");
        int small = 0;
        for (Item item : BuiltInRegistries.ITEM) {
            ItemStack gun = new ItemStack(item);
            int rounds = ScorchedGunsCompat.baseMagazineSize(gun);
            if (rounds < 1) continue;
            SocketHelper.setSockets(gun, 1);
            boolean charge = ScorchedGunsCompat.runsOnCharge(gun);
            t.assertTrue(SocketHelper.canSocketGemInItem(gun, gem(GemEffect.GLASS_CHAMBER, Purity.PERFECT)) == (rounds >= 4 && !charge), "a Glass Chamber in " + item + " with " + rounds + " rounds");
            t.assertTrue(SocketHelper.canSocketGemInItem(gun, gem(GemEffect.BLOOD_PRICE, Purity.PERFECT)) != charge, "a Blood Price in " + item);
            if (rounds < 4) small++;
        }
        t.assertTrue(small > 0, "there are guns with small magazines");
        GenContext ctx = GenContext.forPlayer(t.getLevel().random, player(t));
        for (int i = 0; i < 500; i++) {
            ItemStack random = GemRegistry.createRandomGemStack(ctx);
            t.assertTrue(random.isEmpty() || !GemItem.getGem(random).getId().getNamespace().equals(ScorchedSkills.MODID), "found by chance: " + random);
        }
        t.succeed();
    }

    static void drop(GameTestHelper t) {
        // By world tier, for gems of tier 1, 2 and 3.
        double[][] invader = {{0, 0, 0}, {0, 0, 0.01}, {0, 0.005, 0.015}, {0.0025, 0.01, 0.02}, {0.005, 0.015, 0.03}};
        double[][] raid = {{0, 0, 0}, {0, 0, 0.02}, {0, 0.0075, 0.025}, {0.004, 0.015, 0.03}, {0.0075, 0.0225, 0.05}};
        String[] purities = {"[]", "[flawed]", "[flawed, normal]", "[flawless, normal]", "[flawless, perfect]"};
        int[] kinds = {0, 2, 3, 5, 5};
        for (WorldTier tier : WorldTier.values()) {
            FakePlayer p = player(t);
            p.setData(Apoth.Attachments.WORLD_TIER, tier);
            int i = tier.ordinal(), rolls = 20_000;
            Set<String> gems = new TreeSet<>(), seen = new TreeSet<>();
            for (String source : new String[]{"invader", "raid"}) {
                int[] found = new int[3];
                for (int k = 0; k < rolls; k++) {
                    for (ItemStack stack : CurrencyDrops.roll(source, p)) {
                        if (!stack.is(Apoth.Items.GEM)) continue;
                        found[UniqueBonus.tier(stack) - 1]++;
                        gems.add(GemItem.getGem(stack).getId().getPath());
                        seen.add(GemItem.getPurity(stack).getSerializedName());
                    }
                }
                for (int rank = 0; rank < 3; rank++) {
                    double want = (source.equals("raid") ? raid : invader)[i][rank];
                    // Five standard deviations, so that chance alone never fails this.
                    t.assertTrue(Math.abs(found[rank] - want * rolls) <= 5 * Math.sqrt(want * rolls), source + " in " + tier + " gave " + found[rank] + " gems of tier " + (rank + 1) + " in " + rolls);
                }
            }
            t.assertTrue(gems.size() == kinds[i], tier + " gives " + gems);
            t.assertTrue(seen.toString().equals(purities[i]), tier + " gives " + seen);
        }
        t.succeed();
    }

    static void bloodwell(GameTestHelper t) {
        FakePlayer p = player(t);
        p.setItemInHand(InteractionHand.MAIN_HAND, gun("m3_carabine"));
        p.getAttribute(ALObjects.Attributes.LIFE_STEAL).setBaseValue(0.5);
        dealt(t, beam(p), 8);
        near(t, p.getAbsorptionAmount(), 0, "shield without the gem");

        p.setItemSlot(EquipmentSlot.CHEST, with(new ItemStack(Items.IRON_CHESTPLATE), GemEffect.BLOODWELL, Purity.NORMAL));
        p.heal(5);
        near(t, p.getAbsorptionAmount(), 0, "shield from healing that is no leech");
        float gun = dealt(t, beam(p), 8) / 2;
        t.assertTrue(gun > 1, "the shot hit");
        near(t, p.getAbsorptionAmount(), Math.min(6, gun), "shield from a gun at full health");

        // Only what health has no room for, and never more than the gem allows.
        p.setAbsorptionAmount(0);
        p.setHealth(19);
        near(t, p.getAbsorptionAmount(), 0, "no shield");
        gun = dealt(t, beam(p), 8) / 2;
        near(t, p.getHealth(), 20, "health is filled first");
        near(t, p.getAbsorptionAmount(), gun - 1, "the rest is a shield");
        for (int i = 0; i < 5; i++) dealt(t, beam(p), 8);
        near(t, p.getAbsorptionAmount(), 6, "30% of 20 health");

        // Melee life steal is Apothic Attributes' own.
        p.setAbsorptionAmount(0);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
        float melee = dealt(t, p.damageSources().playerAttack(p), 8) / 2;
        near(t, p.getAbsorptionAmount(), Math.min(6, melee), "shield from melee");

        // With Last Stand, half health is as full as it gets.
        p.setAbsorptionAmount(0);
        p.setItemSlot(EquipmentSlot.HEAD, with(new ItemStack(Items.IRON_HELMET), GemEffect.LAST_STAND, Purity.NORMAL));
        p.setHealth(10);
        dealt(t, p.damageSources().playerAttack(p), 4);
        near(t, p.getHealth(), 10, "health with Last Stand");
        t.assertTrue(p.getAbsorptionAmount() > 1, "shield with Last Stand: " + p.getAbsorptionAmount());
        t.succeed();
    }

    static void lastStand(GameTestHelper t) {
        FakePlayer p = player(t);
        p.setItemInHand(InteractionHand.MAIN_HAND, gun("m3_carabine"));
        float normal = dealt(t, beam(p), 10);
        p.setItemSlot(EquipmentSlot.HEAD, with(new ItemStack(Items.IRON_HELMET), GemEffect.LAST_STAND, Purity.PERFECT));
        near(t, dealt(t, beam(p), 10), normal, "damage at full health");
        p.setHealth(8);
        near(t, dealt(t, beam(p), 10) / normal, 1.6, "damage below half health");
        p.heal(5);
        near(t, p.getHealth(), 10, "health after healing");
        p.setHealth(15);
        p.heal(5);
        near(t, p.getHealth(), 15, "health above half stays");

        // Regeneration that can do nothing uses up no food.
        p.getFoodData().setFoodLevel(20);
        p.getFoodData().setSaturation(5);
        p.getFoodData().setExhaustion(0);
        for (int i = 0; i < 100; i++) p.getFoodData().tick(p);
        near(t, p.getFoodData().getExhaustionLevel(), 0, "exhaustion at the limit");
        p.setHealth(5);
        for (int i = 0; i < 20; i++) p.getFoodData().tick(p);
        t.assertTrue(p.getHealth() > 5, "regeneration below the limit");
        t.succeed();
    }

    static void conductor(GameTestHelper t) {
        FakePlayer p = player(t);
        DamageSource shock = new DamageSource(t.getLevel().registryAccess().holderOrThrow(DamageTypes.LIGHTNING_BOLT), null, p);
        LivingEntity husk = husk(t);
        husk.hurt(shock, 10);
        near(t, Buildup.get(husk).fill(husk, Element.COLD), 0, "cold without the gem");
        p.setItemSlot(EquipmentSlot.FEET, with(new ItemStack(Items.IRON_BOOTS), GemEffect.CONDUCTOR, Purity.FLAWED));
        LivingEntity other = husk(t);
        other.hurt(shock, 10);
        double lightning = Buildup.get(other).fill(other, Element.LIGHTNING);
        t.assertTrue(lightning > 0.1, "lightning builds up");
        near(t, Buildup.get(other).fill(other, Element.COLD), lightning / 2, "cold at 50%");
        t.succeed();
    }

    static void bloodPrice(GameTestHelper t) {
        FakePlayer p = player(t);
        ItemStack pistol = with(gun("defender_pistol"), GemEffect.BLOOD_PRICE, Purity.NORMAL);
        p.setItemInHand(InteractionHand.MAIN_HAND, pistol);
        empty(pistol);
        int size = ScorchedGunsCompat.magazineSize(pistol);
        float full = ArcanaRounds.fullCost(pistol);
        near(t, full, 5 * 1.25, "health for a full reload");
        near(t, ArcanaRounds.fullCost(with(gun("dozier_rl"), GemEffect.BLOOD_PRICE, Purity.PERFECT)), 15, "health for a rocket");
        p.getInventory().add(new ItemStack(ScorchedGunsCompat.reloadAmmo(pistol), 20));
        t.assertFalse(new ReloadTracker(p).hasNoAmmo(p), "the reload can start");
        new ReloadTracker(p).increaseMagAmmo(p);
        t.assertTrue(ScorchedGunsCompat.loadedAmmo(pistol) == size, "loaded " + ScorchedGunsCompat.loadedAmmo(pistol));
        near(t, p.getHealth(), 20 - full, "health after the reload");
        t.assertTrue(p.getInventory().countItem(ScorchedGunsCompat.reloadAmmo(pistol)) == 20, "the ammo is left alone");

        // No ammo and no health out of it.
        ServerPlayHandler.handleUnload(p);
        t.assertTrue(ScorchedGunsCompat.loadedAmmo(pistol) == 0, "unloaded");
        t.assertTrue(p.getInventory().countItem(ScorchedGunsCompat.reloadAmmo(pistol)) == 20, "unloading gives no ammo");
        near(t, p.getHealth(), 20 - full, "health after unloading");

        // Too little health: ammo instead, and the player lives.
        p.setHealth(4);
        new ReloadTracker(p).increaseMagAmmo(p);
        t.assertTrue(ScorchedGunsCompat.loadedAmmo(pistol) == size, "loaded with ammo");
        near(t, p.getHealth(), 4, "health after a reload with ammo");
        t.assertTrue(p.getInventory().countItem(ScorchedGunsCompat.reloadAmmo(pistol)) == 20 - size, "ammo was used");

        // Mana guns load what there is health for.
        ItemStack reliquary = with(new ItemStack(BuiltInRegistries.ITEM.get(ScorchedSkills.id("reliquary"))), GemEffect.BLOOD_PRICE, Purity.NORMAL);
        t.assertTrue(ArcanaRounds.isManaGun(reliquary), "the Reliquary is a mana gun");
        empty(reliquary);
        p.setItemInHand(InteractionHand.MAIN_HAND, reliquary);
        float round = ArcanaRounds.roundCost(reliquary, null);
        p.setHealth(1 + round * 2.5f);
        new ReloadTracker(p).increaseMagAmmo(p);
        t.assertTrue(ScorchedGunsCompat.loadedAmmo(reliquary) == 2, "rounds for the health there is: " + ScorchedGunsCompat.loadedAmmo(reliquary));
        near(t, p.getHealth(), 1 + round * 0.5, "health left");
        t.succeed();
    }

    static void glassChamber(GameTestHelper t) {
        FakePlayer p = player(t);
        int size = ScorchedGunsCompat.magazineSize(gun("m3_carabine"));
        ItemStack rifle = with(gun("m3_carabine"), GemEffect.GLASS_CHAMBER, Purity.PERFECT);
        t.assertTrue(ScorchedGunsCompat.magazineSize(rifle) == (size + 1) / 2, "the magazine holds " + ScorchedGunsCompat.magazineSize(rifle) + " of " + size);
        p.setItemInHand(InteractionHand.MAIN_HAND, rifle);
        empty(rifle);
        t.assertTrue(ScorchedGunsCompat.loadRounds(rifle, 100) == (size + 1) / 2, "it fills up to that");
        float[] dealt = new float[1];
        Shots.fire(p, rifle, () -> dealt[0] = dealt(t, beam(p), 8));
        ItemStack plain = gun("m3_carabine");
        ScorchedGunsCompat.loadRounds(plain, 3);
        p.setItemInHand(InteractionHand.MAIN_HAND, plain);
        float[] other = new float[1];
        Shots.fire(p, plain, () -> other[0] = dealt(t, beam(p), 8));
        near(t, dealt[0] / other[0], 1.25, "damage of a round that is not the last");
        t.succeed();
    }
}
