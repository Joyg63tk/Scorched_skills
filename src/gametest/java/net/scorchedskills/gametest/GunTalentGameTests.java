package net.scorchedskills.gametest;

import com.google.gson.JsonParser;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.scorchedskills.ScorchedSkills;
import net.scorchedskills.compat.ScorchedGunsCompat;
import net.scorchedskills.event.PlayerEvents;
import net.scorchedskills.event.Triggers;
import net.scorchedskills.gun.FireModes;
import net.scorchedskills.gun.FireRates;
import net.scorchedskills.player.PlayerSkills;
import net.scorchedskills.skill.SkillEffect;
import net.scorchedskills.skill.Trigger;
import top.ribs.scguns.common.FireMode;
import top.ribs.scguns.common.Gun;
import top.ribs.scguns.init.ModSyncedDataKeys;
import top.ribs.scguns.item.GunItem;
import top.ribs.scguns.util.GunModifierHelper;

import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Triggers, ammo on kill, fire rate and full auto. Run with: gradlew runGameTestServer */
@GameTestHolder(ScorchedSkills.MODID)
@PrefixGameTestTemplate(false)
public final class GunTalentGameTests {
    private static final String TEMPLATE = "igloo/top";
    private static final String NS = "minecraft";

    private static ItemStack gun(String id) {
        ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("scguns", id)));
        if (!(stack.getItem() instanceof GunItem)) throw new IllegalStateException("no such gun: " + id);
        return stack;
    }

    private static FakePlayer player(GameTestHelper t, ItemStack held) {
        FakePlayer p = new FakePlayer(t.getLevel(), new GameProfile(UUID.randomUUID(), "tester"));
        p.setPos(t.absoluteVec(new Vec3(2, 2, 2)));
        p.setItemInHand(InteractionHand.MAIN_HAND, held);
        return p;
    }

    private static void learn(FakePlayer p, String tree, String node, int rank) {
        PlayerSkills.get(p).ranks().put(PlayerSkills.key(ScorchedSkills.id(tree), node), rank);
        PlayerEvents.refreshAttributes(p);
    }

    private static SkillEffect effect(String json) {
        return SkillEffect.parse(JsonParser.parseString(json).getAsJsonObject());
    }

    private static void setAmmo(ItemStack stack, int ammo) {
        CompoundTag tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        tag.putInt(ScorchedGunsCompat.AMMO_TAG, ammo);
        CustomData.set(DataComponents.CUSTOM_DATA, stack, tag);
    }

    private static FireMode mode(ItemStack stack) {
        return ((GunItem) stack.getItem()).getModifiedGun(stack).getGeneral().getFireMode();
    }

    private static void same(GameTestHelper t, Object actual, Object expected, String what) {
        t.assertTrue(actual.equals(expected), what + ": expected " + expected + ", got " + actual);
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void effectsParseWithTheRightDefaults(GameTestHelper t) {
        SkillEffect ammo = effect("{\"type\": \"load_ammo\"}");
        same(t, ammo.trigger(), Trigger.ON_KILL, "load_ammo trigger");
        same(t, (int) ammo.value(), 1, "load_ammo rounds");
        SkillEffect hit = effect("{\"type\": \"apply_effect\", \"effect\": \"minecraft:slowness\"}");
        same(t, hit.trigger(), Trigger.ON_HIT, "apply_effect trigger");
        t.assertFalse(hit.self(), "apply_effect on hit should hit the target");
        t.assertTrue(effect("{\"type\": \"apply_effect\", \"effect\": \"minecraft:speed\", \"trigger\": \"on_kill\"}").self(),
                "apply_effect on kill should default to the player");
        t.assertTrue(effect("{\"type\": \"damage_percent\", \"value\": 0.1}").trigger() == null, "passive effects have no trigger");
        for (String bad : List.of(
                "{\"type\": \"damage_percent\", \"value\": 0.1, \"trigger\": \"on_kill\"}",
                "{\"type\": \"apply_effect\", \"effect\": \"minecraft:speed\", \"trigger\": \"on_reload\", \"target\": \"target\"}",
                "{\"type\": \"fire_mode\", \"mode\": \"burst\"}",
                "{\"type\": \"load_ammo\", \"value\": 0}")) {
            boolean refused = false;
            try {
                effect(bad);
            } catch (IllegalArgumentException e) {
                refused = true;
            }
            t.assertTrue(refused, "should be refused: " + bad);
        }
        t.succeed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void loadAmmoStopsAtMagazineSize(GameTestHelper t) {
        ItemStack pistol = gun("defender_pistol");
        FakePlayer p = player(t, pistol);
        Gun stats = ((GunItem) pistol.getItem()).getModifiedGun(pistol);
        int capacity = GunModifierHelper.getModifiedAmmoCapacity(pistol, stats);
        t.assertTrue(capacity > 3, "pistol capacity " + capacity);
        setAmmo(pistol, capacity - 3);
        List<PlayerSkills.ActiveEffect> effects = List.of(new PlayerSkills.ActiveEffect(
                effect("{\"type\": \"load_ammo\", \"value\": 2, \"when\": [\"pistol\"]}"), 1));
        Zombie z = t.spawn(EntityType.ZOMBIE, 3, 2, 3);

        Triggers.fire(Trigger.ON_KILL, p, Set.of("gun", "pistol"), z, pistol, effects, p.getRandom());
        same(t, ScorchedGunsCompat.loadedAmmo(pistol), capacity - 1, "after one kill");
        Triggers.fire(Trigger.ON_KILL, p, Set.of("gun", "pistol"), z, pistol, effects, p.getRandom());
        same(t, ScorchedGunsCompat.loadedAmmo(pistol), capacity, "after two kills");
        Triggers.fire(Trigger.ON_KILL, p, Set.of("gun", "rifle"), z, pistol, effects, p.getRandom());
        Triggers.fire(Trigger.ON_HIT, p, Set.of("gun", "pistol"), z, pistol, effects, p.getRandom());
        same(t, ScorchedGunsCompat.loadedAmmo(pistol), capacity, "at capacity, wrong keywords or wrong trigger");

        // A kill made with a gun the player has since put away loads nothing.
        setAmmo(pistol, 0);
        Triggers.fire(Trigger.ON_KILL, p, Set.of("gun", "pistol"), z, gun("krauser"), effects, p.getRandom());
        same(t, ScorchedGunsCompat.loadedAmmo(pistol), 0, "kill with another gun");
        t.succeed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void showdownLoadsRoundsOnRealKills(GameTestHelper t) {
        ItemStack pistol = gun("defender_pistol");
        FakePlayer p = player(t, pistol);
        learn(p, "precision", "showdown", 3);
        setAmmo(pistol, 0);
        // 45% a kill: across 30 gun-bash kills, none loading would happen about once in 60 million runs.
        for (int i = 0; i < 30; i++) {
            Zombie z = t.spawn(EntityType.ZOMBIE, 3, 2, 3);
            z.hurt(p.damageSources().playerAttack(p), 1000f);
            t.assertTrue(z.isDeadOrDying(), "zombie survived");
            z.discard();
        }
        int loaded = ScorchedGunsCompat.loadedAmmo(pistol);
        t.assertTrue(loaded >= 1 && loaded <= 30, "rounds loaded by 30 kills: " + loaded);
        t.succeed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void onHitCanTargetThePlayer(GameTestHelper t) {
        ItemStack pistol = gun("defender_pistol");
        FakePlayer p = player(t, pistol);
        Zombie z = t.spawn(EntityType.ZOMBIE, 3, 2, 3);
        List<PlayerSkills.ActiveEffect> effects = List.of(
                new PlayerSkills.ActiveEffect(effect("{\"type\": \"apply_effect\", \"target\": \"self\", \"effect\": \"minecraft:regeneration\", \"when\": [\"gun\"]}"), 1),
                new PlayerSkills.ActiveEffect(effect("{\"type\": \"apply_effect\", \"effect\": \"minecraft:slowness\", \"when\": [\"gun\"]}"), 1));
        Triggers.fire(Trigger.ON_HIT, p, Set.of("gun"), z, pistol, effects, p.getRandom());
        t.assertTrue(p.hasEffect(MobEffects.REGENERATION), "player should regenerate");
        t.assertFalse(z.hasEffect(MobEffects.REGENERATION), "target should not regenerate");
        t.assertTrue(z.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "target should be slowed");
        t.succeed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void fastHandsTriggersOnFinishedReloads(GameTestHelper t) {
        ItemStack smg = gun("greaser_smg");
        FakePlayer p = player(t, smg);
        learn(p, "assault", "fast_hands", 3);
        int sped = 0;
        for (int i = 0; i < 25; i++) {
            p.removeAllEffects();
            setAmmo(smg, 0);
            ModSyncedDataKeys.RELOADING.setValue(p, true);
            Triggers.watchReload(p);
            setAmmo(smg, 10);
            ModSyncedDataKeys.RELOADING.setValue(p, false);
            Triggers.watchReload(p);
            if (p.hasEffect(MobEffects.MOVEMENT_SPEED)) sped++;
        }
        // 60% a reload: none in 25 would happen about once in 10^10 runs.
        t.assertTrue(sped > 0 && sped < 25, "reloads that gave Speed: " + sped + " of 25");

        // A reload that was cancelled, or loaded nothing, does not count.
        for (int i = 0; i < 25; i++) {
            p.removeAllEffects();
            ModSyncedDataKeys.RELOADING.setValue(p, true);
            Triggers.watchReload(p);
            ModSyncedDataKeys.RELOADING.setValue(p, false);
            Triggers.watchReload(p);
            t.assertFalse(p.hasEffect(MobEffects.MOVEMENT_SPEED), "Speed from a reload that loaded nothing");
        }
        t.succeed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void fanTheHammerFiresFaster(GameTestHelper t) {
        ItemStack pistol = gun("defender_pistol");
        FakePlayer p = player(t, pistol);
        same(t, GunModifierHelper.getModifiedRate(pistol, 4), 4, "before the talent");
        learn(p, "precision", "fan_the_hammer", 3);
        // +24%: 4 ticks becomes 3.23, which the server rounds down so it never refuses a shot.
        same(t, GunModifierHelper.getModifiedRate(pistol, 4), 3, "with the talent");
        same(t, GunModifierHelper.getModifiedRate(pistol, 1), 1, "never below one tick");
        same(t, GunModifierHelper.getModifiedRate(gun("defender_pistol"), 4), 4, "a pistol nobody holds");
        p.setItemInHand(InteractionHand.MAIN_HAND, gun("greaser_smg"));
        PlayerEvents.refreshAttributes(p);
        same(t, GunModifierHelper.getModifiedRate(p.getMainHandItem(), 4), 4, "an SMG");

        // The client carries the leftover so the average comes out right.
        double exact = FireRates.exact(4, 0.24);
        double carry = 0;
        int total = 0;
        for (int i = 0; i < 100; i++) {
            int[] step = FireRates.step(carry, exact);
            t.assertTrue(step[0] == 3 || step[0] == 4, "wait " + step[0]);
            total += step[0];
            carry = step[1] / 1_000_000.0;
        }
        t.assertTrue(Math.abs(total - exact * 100) < 1.0, "100 shots took " + total + " ticks, expected about " + exact * 100);
        same(t, FireRates.step(0, 0.8)[0], 1, "never below one tick on the client");
        t.succeed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void leadStormMakesPistolsFullAuto(GameTestHelper t) {
        ItemStack pistol = gun("defender_pistol");
        FakePlayer p = player(t, pistol);
        same(t, mode(pistol), FireMode.SEMI_AUTO, "before the talent");
        learn(p, "assault", "lead_storm", 1);
        same(t, mode(pistol), FireMode.AUTOMATIC, "with the talent");
        same(t, ((GunItem) pistol.getItem()).getGun().getGeneral().getFireMode(), FireMode.SEMI_AUTO, "the pistol's own stats");
        same(t, mode(gun("defender_pistol")), FireMode.SEMI_AUTO, "a pistol nobody holds");
        t.assertTrue(pistol.get(DataComponents.CUSTOM_DATA) == null || !pistol.get(DataComponents.CUSTOM_DATA).copyTag().contains("Gun"),
                "the talent wrote to the pistol");

        FireModes.toggle(p);
        same(t, mode(pistol), FireMode.SEMI_AUTO, "after switching to semi-auto");
        FireModes.toggle(p);
        same(t, mode(pistol), FireMode.AUTOMATIC, "after switching back");

        p.setItemInHand(InteractionHand.MAIN_HAND, gun("marlin"));
        PlayerEvents.refreshAttributes(p);
        same(t, mode(p.getMainHandItem()), FireMode.SEMI_AUTO, "a rifle (not covered)");
        p.setItemInHand(InteractionHand.MAIN_HAND, gun("micina"));
        PlayerEvents.refreshAttributes(p);
        same(t, mode(p.getMainHandItem()), FireMode.BURST, "a burst gun keeps its mode");
        FireModes.forget(p);
        t.succeed();
    }
}
