package net.scorchedskills.gametest;

import com.google.gson.JsonParser;
import com.mojang.authlib.GameProfile;
import dev.shadowsoffire.apotheosis.affix.Affix;
import dev.shadowsoffire.apotheosis.affix.AffixHelper;
import dev.shadowsoffire.apotheosis.affix.AffixInstance;
import dev.shadowsoffire.apotheosis.affix.AffixRegistry;
import dev.shadowsoffire.apotheosis.loot.AffixLootRegistry;
import dev.shadowsoffire.apotheosis.loot.LootCategory;
import dev.shadowsoffire.apotheosis.loot.LootController;
import dev.shadowsoffire.apotheosis.loot.LootRarity;
import dev.shadowsoffire.apotheosis.loot.RarityRegistry;
import dev.shadowsoffire.apotheosis.socket.gem.GemRegistry;
import dev.shadowsoffire.apotheosis.socket.gem.Purity;
import dev.shadowsoffire.apotheosis.tiers.GenContext;
import dev.shadowsoffire.placebo.reload.DynamicHolder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.scorchedskills.ScorchedSkills;
import net.scorchedskills.arcana.PlayerArcana;
import net.scorchedskills.compat.ScorchedGunsCompat;
import net.scorchedskills.compat.apotheosis.ApotheosisCompat;
import net.scorchedskills.event.PlayerEvents;
import net.scorchedskills.gun.GunAttributes;
import top.ribs.scguns.attributes.SCAttributes;
import top.ribs.scguns.item.GunItem;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;

/** The Apotheosis checks themselves (see ApotheosisGameTests). */
final class ApotheosisChecks {
    private ApotheosisChecks() {}

    private static ItemStack gun(String id) {
        ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("scguns", id)));
        if (!(stack.getItem() instanceof GunItem)) throw new IllegalStateException("no such gun: " + id);
        return stack;
    }

    private static LootRarity rarity(String id) {
        return RarityRegistry.INSTANCE.getValue(ResourceLocation.fromNamespaceAndPath("apotheosis", id));
    }

    /** A gun with one affix at full power. */
    private static ItemStack withAffix(String gun, String affix, String rarity) {
        ItemStack stack = gun(gun);
        DynamicHolder<Affix> holder = AffixRegistry.INSTANCE.holder(ScorchedSkills.id("gun/" + affix));
        AffixHelper.setRarity(stack, rarity(rarity));
        AffixHelper.applyAffix(stack, new AffixInstance(holder, 1f, RarityRegistry.INSTANCE.holder(rarity(rarity)), stack));
        if (AffixHelper.getAffixes(stack).isEmpty()) throw new IllegalStateException(affix + " does not fit " + gun);
        return stack;
    }

    /** Holds the gun with its attributes applied. Fake players never tick, so equipment changes go unnoticed. */
    private static FakePlayer holding(GameTestHelper t, ItemStack stack) {
        FakePlayer p = new FakePlayer(t.getLevel(), new GameProfile(UUID.randomUUID(), "tester"));
        p.setPos(t.absoluteVec(new Vec3(2, 2, 2)));
        p.setItemInHand(InteractionHand.MAIN_HAND, stack);
        stack.forEachModifier(EquipmentSlot.MAINHAND, (attribute, modifier) -> {
            var instance = p.getAttribute(attribute);
            if (instance != null) instance.addOrUpdateTransientModifier(modifier);
        });
        PlayerEvents.refreshAttributes(p);
        return p;
    }

    /** What a beam from the held gun deals: a bullet hit with no projectile. */
    private static DamageSource shot(FakePlayer p) {
        return new DamageSource(p.registryAccess().holderOrThrow(ScorchedGunsCompat.BULLET), null, p);
    }

    private static void none(GameTestHelper t, List<String> problems) {
        t.assertTrue(problems.isEmpty(), String.join("; ", problems));
        t.succeed();
    }

    static void everyGunHasItsCategory(GameTestHelper t) {
        List<String> problems = new ArrayList<>();
        Set<String> seen = new TreeSet<>();
        for (Item item : BuiltInRegistries.ITEM) {
            if (!(item instanceof GunItem)) continue;
            ItemStack stack = new ItemStack(item);
            ResourceLocation category = LootCategory.forItem(stack).getKey();
            seen.add(category.getPath());
            if (!category.equals(ScorchedSkills.id(ScorchedGunsCompat.weaponType(stack)))) problems.add(item + " is " + category);
        }
        if (!seen.equals(new TreeSet<>(ApotheosisCompat.TYPES))) problems.add("categories with guns: " + seen);
        ItemStack sword = new ItemStack(net.minecraft.world.item.Items.IRON_SWORD);
        if (!LootCategory.forItem(sword).getKey().getNamespace().equals("apotheosis")) problems.add("a sword is no longer a sword");
        none(t, problems);
    }

    static void affixDataLoads(GameTestHelper t) {
        List<String> problems = new ArrayList<>();
        var lang = JsonParser.parseReader(new InputStreamReader(
                ScorchedSkills.class.getResourceAsStream("/assets/scorched_skills/lang/en_us.json"), StandardCharsets.UTF_8)).getAsJsonObject();
        int affixes = 0, loot = 0;
        for (ResourceLocation id : AffixRegistry.INSTANCE.getKeys()) {
            if (!id.getNamespace().equals(ScorchedSkills.MODID)) continue;
            affixes++;
            if (!lang.has("affix." + id) || !lang.has("affix." + id + ".suffix")) problems.add(id + " has no name");
        }
        for (ResourceLocation id : AffixLootRegistry.INSTANCE.getKeys()) if (id.getNamespace().equals(ScorchedSkills.MODID)) loot++;
        if (affixes != 44) problems.add(affixes + " affixes loaded, not 44");
        if (loot != 40) problems.add(loot + " guns in the loot, not 40");
        for (String type : ApotheosisCompat.TYPES) {
            if (!lang.has("loot_category.scorched_skills." + type) || !lang.has("loot_category.scorched_skills." + type + ".plural")) problems.add(type + " has no name");
        }
        none(t, problems);
    }

    /** Rolls every rarity on a gun of every type and counts what the rarity promises. */
    static void everyRarityFillsEveryCategory(GameTestHelper t) {
        List<String> problems = new ArrayList<>();
        GenContext ctx = GenContext.dummy(t.getLevel().random);
        Set<String> done = new TreeSet<>();
        for (Item item : BuiltInRegistries.ITEM) {
            if (!(item instanceof GunItem) || !done.add(ScorchedGunsCompat.weaponType(new ItemStack(item)))) continue;
            int[] atLeast = {1, 2, 3, 5, 7};
            String[] rarities = {"common", "uncommon", "rare", "epic", "mythic"};
            for (int i = 0; i < rarities.length; i++) {
                for (int roll = 0; roll < 10; roll++) {
                    ItemStack made = LootController.createLootItem(new ItemStack(item), rarity(rarities[i]), ctx);
                    int got = AffixHelper.getAffixes(made).size();
                    if (got < atLeast[i]) problems.add(rarities[i] + " " + item + " has " + got + " affixes");
                }
            }
        }
        none(t, problems);
    }

    static void spreadGoesTheRightWay(GameTestHelper t) {
        FakePlayer rifle = holding(t, withAffix("m3_carabine", "attribute/stabilized", "mythic"));
        FakePlayer sniper = holding(t, withAffix("iron_spear", "attribute/surgical", "mythic"));
        FakePlayer shotgun = holding(t, withAffix("boomstick", "attribute/scattering", "mythic"));
        FakePlayer lmg = holding(t, withAffix("gattaler", "attribute/saturating", "mythic"));
        FakePlayer pistol = holding(t, withAffix("defender_pistol", "attribute/nimble", "mythic"));
        near(t, rifle.getAttributeValue(SCAttributes.SPREAD_MULTIPLIER), 0.5, "rifle spread");
        near(t, sniper.getAttributeValue(SCAttributes.SPREAD_MULTIPLIER), 0.3, "sniper spread");
        near(t, shotgun.getAttributeValue(SCAttributes.SPREAD_MULTIPLIER), 1.45, "shotgun spread");
        near(t, shotgun.getAttributeValue(SCAttributes.BULLET_DAMAGE_MULTIPLIER), 1.42, "shotgun damage");
        near(t, lmg.getAttributeValue(SCAttributes.SPREAD_MULTIPLIER), 1.45, "LMG spread");
        near(t, lmg.getAttributeValue(GunAttributes.FIRE_RATE), 1.36, "LMG fire rate");
        near(t, net.scorchedskills.enchant.EnchantBonuses.get(lmg).fireRate(), 0.36, "the fire rate the LMG gets");
        t.assertTrue(pistol.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED)
                > pistol.getAttributeBaseValue(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED) * 1.2, "pistol movement speed");
        t.succeed();
    }

    private static void near(GameTestHelper t, double got, double want, String what) {
        t.assertTrue(Math.abs(got - want) < 0.005, what + ": expected " + want + ", got " + got);
    }

    static void bulletsTriggerHitAffixes(GameTestHelper t) {
        FakePlayer p = holding(t, withAffix("defender_pistol", "mob_effect/marking", "mythic"));
        Zombie z = t.spawn(EntityType.ZOMBIE, 3, 2, 3);
        t.assertTrue(z.hurt(shot(p), 1f), "the hit counts");
        t.assertTrue(z.hasEffect(MobEffects.GLOWING), "a bullet marks its target");
        Zombie other = t.spawn(EntityType.ZOMBIE, 4, 2, 3);
        other.hurt(p.damageSources().magic(), 1f);
        t.assertFalse(other.hasEffect(MobEffects.GLOWING), "other damage does not");
        t.succeed();
    }

    static void abilitiesWork(GameTestHelper t) {
        FakePlayer finisher = holding(t, withAffix("iron_spear", "ability/merciless", "mythic"));
        // A crit of Apotheosis' would change the damage at random.
        finisher.getAttribute(dev.shadowsoffire.apothic_attributes.api.ALObjects.Attributes.CRIT_CHANCE).setBaseValue(0);
        float healthy = damageTo(t, finisher, 1f), wounded = damageTo(t, finisher, 0.4f);
        near(t, wounded / healthy, 1.4, "damage to a wounded target");

        ItemStack scavenger = withAffix("greaser_smg", "ability/scavenging", "mythic");
        FakePlayer p = holding(t, scavenger);
        t.spawn(EntityType.ZOMBIE, 3, 2, 3).hurt(shot(p), 1000f);
        t.assertTrue(ScorchedGunsCompat.loadedAmmo(scavenger) == Math.round(0.35f * ScorchedGunsCompat.magazineSize(scavenger)),
                "a kill loaded " + ScorchedGunsCompat.loadedAmmo(scavenger));

        FakePlayer drinker = holding(t, withAffix("defender_pistol", "ability/soul_drinking", "mythic"));
        PlayerArcana.get(drinker).set(20);
        t.spawn(EntityType.ZOMBIE, 3, 2, 3).hurt(shot(drinker), 1000f);
        near(t, PlayerArcana.get(drinker).amount(drinker), 30, "Arcana after a kill");
        t.succeed();
    }

    private static float damageTo(GameTestHelper t, FakePlayer p, float health) {
        Zombie z = t.spawn(EntityType.ZOMBIE, 3, 2, 3);
        z.setHealth(z.getMaxHealth() * health);
        float before = z.getHealth();
        z.hurt(shot(p), 2f);
        float dealt = before - z.getHealth();
        z.discard();
        return dealt;
    }

    /** A husk that stays put and doesn't burn in the sun. */
    private static net.minecraft.world.entity.monster.Husk husk(GameTestHelper t, int x) {
        var husk = t.spawn(EntityType.HUSK, x, 2, 3);
        husk.setNoAi(true);
        return husk;
    }

    static void bulletsBurnFreezeAndDrain(GameTestHelper t) {
        FakePlayer fire = holding(t, withAffix("musket", "attribute/incendiary", "mythic"));
        FakePlayer cold = holding(t, withAffix("musket", "attribute/cryogenic", "mythic"));
        FakePlayer giant = holding(t, withAffix("iron_spear", "attribute/colossal", "mythic"));
        for (FakePlayer p : List.of(fire, cold, giant)) p.getAttribute(dev.shadowsoffire.apothic_attributes.api.ALObjects.Attributes.CRIT_CHANCE).setBaseValue(0);
        var burned = husk(t, 1);
        var frozen = husk(t, 3);
        var big = husk(t, 5);
        for (int pellet = 0; pellet < 3; pellet++) {
            burned.invulnerableTime = 0;
            burned.hurt(shot(fire), 1f);
        }
        frozen.hurt(shot(cold), 1f);
        big.hurt(shot(giant), 1f);
        float burnedHealth = burned.getHealth(), frozenHealth = frozen.getHealth(), bigHealth = big.getHealth();
        t.assertTrue(burned.getRemainingFireTicks() <= 0, "the extra damage waits for the end of the tick");

        FakePlayer thief = holding(t, withAffix("greaser_smg", "attribute/bloodthirsty", "mythic"));
        thief.setHealth(5);
        var victim = husk(t, 2);
        float before = victim.getHealth();
        victim.hurt(shot(thief), 10f);
        near(t, thief.getHealth() - 5, (before - victim.getHealth()) * 0.1, "life stolen");

        float[] bigLeft = {0};
        // Fast guns: fire and cold count with every shot, current health damage twice a second.
        t.runAfterDelay(1, () -> {
            burned.hurt(shot(fire), 1f);
            big.invulnerableTime = 0;
            big.hurt(shot(giant), 1f);
            bigLeft[0] = big.getHealth();
        });
        t.runAfterDelay(2, () -> {
            float lost = burnedHealth - burned.getHealth();
            t.assertTrue(lost > 14.5 && lost <= 15, "7 fire damage for three pellets, 7 for a second shot right after and up to 1 of that shot, not " + lost);
            t.assertTrue(burned.getRemainingFireTicks() > 0, "the target burns");
            near(t, frozenHealth - frozen.getHealth(), 7, "cold damage");
            t.assertTrue(frozen.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "the target is slowed");
            t.assertTrue(bigHealth - big.getHealth() > 0.5f, "damage by current health");
            near(t, bigLeft[0] - big.getHealth(), 0, "current health damage of a second shot right after");
            t.succeed();
        });
    }

    /** Mythic elemental affixes at full power add 7, times the multiplier of the gun type. */
    static void slowGunsGetMoreElementalDamage(GameTestHelper t) {
        near(t, elemental(t, "greaser_smg", "incendiary", "apothic_attributes:fire_damage"), 3.5, "fire damage of an SMG");
        near(t, elemental(t, "laser_musket", "galvanic", "scorched_skills:lightning_damage"), 8.75, "lightning damage of a laser that fires single shots");
        near(t, elemental(t, "shard_culler", "galvanic", "scorched_skills:lightning_damage"), 2.625, "lightning damage of a continuous beam");
        near(t, elemental(t, "musket", "incendiary", "apothic_attributes:fire_damage"), 7, "fire damage of a rifle");
        near(t, elemental(t, "boomstick", "incendiary", "apothic_attributes:fire_damage"), 12.25, "fire damage of a shotgun");
        near(t, elemental(t, "iron_spear", "cryogenic", "apothic_attributes:cold_damage"), 17.5, "cold damage of a sniper");
        near(t, elemental(t, "defender_pistol", "envenomed", "scorched_skills:toxic_damage"), 7, "toxic damage of a pistol");
        near(t, elemental(t, "boomstick", "serrated", "scorched_skills:laceration_damage"), 12.25, "laceration damage of a shotgun");
        near(t, elemental(t, "plasgun", "ionized", "scorched_skills:plasma_damage"), 7, "plasma damage of a plasma gun");
        near(t, elemental(t, "arc_worker", "galvanic", "scorched_skills:lightning_damage"), 7, "lightning damage of a shock gun");
        near(t, elemental(t, "iron_spear", "haunted", "scorched_skills:magic_damage"), 17.5, "magic damage of a sniper");
        t.succeed();
    }

    private static double elemental(GameTestHelper t, String gun, String affix, String attribute) {
        FakePlayer p = holding(t, withAffix(gun, "attribute/" + affix, "mythic"));
        return p.getAttributeValue(BuiltInRegistries.ATTRIBUTE.getHolder(ResourceLocation.parse(attribute)).orElseThrow());
    }

    static void hallowedGunsDealHolyDamage(GameTestHelper t) {
        FakePlayer p = holding(t, withAffix("defender_pistol", "attribute/hallowed", "mythic"));
        var target = husk(t, 3);
        target.hurt(shot(p), 1f);
        float before = target.getHealth();
        t.runAfterDelay(2, () -> {
            near(t, before - target.getHealth(), 10.5, "holy damage to the undead, with its critical hit");
            t.assertTrue(target.hasEffect(MobEffects.GLOWING), "the target glows");
            t.succeed();
        });
    }

    /** A target finished off by the fire damage dies once, and counts for the gun's kill effects. */
    static void burningToDeathIsOneGunKill(GameTestHelper t) {
        ItemStack stack = withAffix("boomstick", "attribute/incendiary", "mythic");
        AffixHelper.applyAffix(stack, new AffixInstance(AffixRegistry.INSTANCE.holder(ScorchedSkills.id("gun/ability/soul_drinking")), 1f,
                RarityRegistry.INSTANCE.holder(rarity("mythic")), stack));
        FakePlayer p = holding(t, stack);
        PlayerArcana.get(p).set(20);
        var target = husk(t, 3);
        target.setHealth(4);
        target.hurt(shot(p), 1f);
        t.assertTrue(target.isAlive(), "the shot alone does not kill");
        t.runAfterDelay(2, () -> {
            t.assertTrue(target.isDeadOrDying(), "the fire damage kills");
            near(t, PlayerArcana.get(p).amount(p), 30, "Arcana after one kill");
            t.succeed();
        });
    }

    static void storiedGunsGiveMoreExperience(GameTestHelper t) {
        int plain = experienceFrom(t, gun("defender_pistol")), storied = experienceFrom(t, withAffix("defender_pistol", "attribute/storied", "mythic"));
        t.assertTrue(plain > 0 && storied == (int) (plain * 1.45), "experience from a kill: " + plain + ", and with the affix " + storied);
        t.succeed();
    }

    private static int experienceFrom(GameTestHelper t, ItemStack gun) {
        FakePlayer p = holding(t, gun);
        var target = husk(t, 3);
        target.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        target.hurt(shot(p), 1000f);
        var orbs = t.getEntities(EntityType.EXPERIENCE_ORB);
        int value = 0;
        for (var orb : orbs) {
            // Orbs of the same value can merge into one that counts several times.
            value += orb.value * orb.saveWithoutId(new net.minecraft.nbt.CompoundTag()).getShort("Count");
            orb.discard();
        }
        return value;
    }

    /** Each way through armor and protection makes the same shot hurt an armored target more. */
    static void bulletsPierceArmorAndProtection(GameTestHelper t) {
        float armor = armoredHit(t, gun("iron_spear")), shotgun = armoredHit(t, gun("boomstick"));
        t.assertTrue(armoredHit(t, withAffix("iron_spear", "attribute/piercing", "mythic")) > armor + 0.05f, "armor pierce");
        t.assertTrue(armoredHit(t, withAffix("iron_spear", "attribute/ward_breaking", "mythic")) > armor + 0.05f, "protection pierce");
        t.assertTrue(armoredHit(t, withAffix("boomstick", "attribute/shredding", "mythic")) > shotgun + 0.05f, "armor shred");
        t.assertTrue(armoredHit(t, withAffix("boomstick", "attribute/corrosive", "mythic")) > shotgun + 0.05f, "protection shred");
        t.succeed();
    }

    private static float armoredHit(GameTestHelper t, ItemStack gun) {
        FakePlayer p = holding(t, gun);
        p.getAttribute(dev.shadowsoffire.apothic_attributes.api.ALObjects.Attributes.CRIT_CHANCE).setBaseValue(0);
        var target = husk(t, 3);
        ItemStack chest = new ItemStack(net.minecraft.world.item.Items.DIAMOND_CHESTPLATE);
        chest.enchant(t.getLevel().registryAccess().holderOrThrow(net.minecraft.world.item.enchantment.Enchantments.PROTECTION), 4);
        target.setItemSlot(EquipmentSlot.CHEST, chest);
        target.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR).setBaseValue(10);
        float before = target.getHealth();
        target.hurt(shot(p), 10f);
        float dealt = before - target.getHealth();
        target.discard();
        return dealt;
    }

    static void gemsFitGuns(GameTestHelper t) {
        List<String> problems = new ArrayList<>();
        for (String id : List.of("combatant", "breach", "samurai", "warlord", "slipstream", "splendor")) {
            var gem = GemRegistry.INSTANCE.getValue(ResourceLocation.fromNamespaceAndPath("apotheosis", "core/" + id));
            for (String type : ApotheosisCompat.TYPES) {
                LootCategory category = dev.shadowsoffire.apotheosis.Apoth.BuiltInRegs.LOOT_CATEGORY.get(ScorchedSkills.id(type));
                if (gem.getBonus(category, Purity.PERFECT).isEmpty()) problems.add(id + " has no bonus for " + type);
            }
        }
        none(t, problems);
    }
}
