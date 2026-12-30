package net.scorchedskills.gametest;

import com.mojang.authlib.GameProfile;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.scorchedskills.ScorchedSkills;
import net.scorchedskills.arcana.Mana;
import net.scorchedskills.material.MagitekContent;
import net.scorchedskills.scope.ScopeContent;
import net.scorchedskills.scope.ScopePower;
import net.scorchedskills.scope.Vision;
import net.scorchedskills.scope.VisionScopeItem;
import top.ribs.scguns.common.Gun;
import top.ribs.scguns.init.ModSyncedDataKeys;
import top.ribs.scguns.item.attachment.IAttachment;

import java.util.List;
import java.util.UUID;

import static net.scorchedskills.gametest.SoulCoreGameTests.near;
import static net.scorchedskills.gametest.SoulCoreGameTests.same;

/** The Seeker and Nightwatch Scopes: mana while aiming, and their recipes. Run with: gradlew runGameTestServer */
@GameTestHolder(ScorchedSkills.MODID)
@PrefixGameTestTemplate(false)
public final class ScopeGameTests {
    private static final String TEMPLATE = "igloo/top";
    private static final String NS = "minecraft";

    /** Not in ScopeDemo, which only loads on a client. */
    static ItemStack gun(String name, ItemStack scope, RegistryAccess registries) {
        ItemStack gun = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("scguns", name)));
        if (!scope.isEmpty()) Gun.setAttachment(gun, IAttachment.Type.SCOPE, scope, registries);
        return gun;
    }

    private static FakePlayer player(GameTestHelper t, ItemStack scope, float mana) {
        FakePlayer p = new FakePlayer(t.getLevel(), new GameProfile(UUID.randomUUID(), "tester"));
        p.setPos(t.absoluteVec(new Vec3(2, 2, 2)));
        p.setItemInHand(InteractionHand.MAIN_HAND, gun("m3_carabine", scope, t.getLevel().registryAccess()));
        Mana.set(p, mana);
        return p;
    }

    private static void aim(FakePlayer p, boolean on, int ticks) {
        ModSyncedDataKeys.AIMING.setValue(p, on);
        for (int i = 0; i < ticks; i++) ScopePower.tick(p);
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void aimingTakesMana(GameTestHelper t) {
        FakePlayer p = player(t, new ItemStack(ScopeContent.SEEKER_SCOPE.get()), 100);
        aim(p, false, 40);
        near(t, Mana.amount(p), 100, "mana without aiming");
        aim(p, true, 40);
        t.assertTrue(ScopePower.isOn(p), "the scope is off while aiming");
        near(t, Mana.amount(p), 80, "mana after 2 s through a Seeker Scope");
        aim(p, false, 1);
        t.assertFalse(ScopePower.isOn(p), "the scope is on without aiming");
        p.setItemInHand(InteractionHand.MAIN_HAND, gun("m3_carabine", new ItemStack(ScopeContent.NIGHTWATCH_SCOPE.get()), t.getLevel().registryAccess()));
        aim(p, true, 40);
        near(t, Mana.amount(p), 66, "mana after 2 s through a Nightwatch Scope");
        t.succeed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void plainScopesAndCreativeAreFree(GameTestHelper t) {
        FakePlayer p = player(t, new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("scguns", "medium_scope"))), 100);
        aim(p, true, 40);
        t.assertFalse(ScopePower.isOn(p), "a plain scope has power");
        near(t, Mana.amount(p), 100, "mana after a plain scope");
        FakePlayer creative = player(t, new ItemStack(ScopeContent.SEEKER_SCOPE.get()), 100);
        creative.setGameMode(GameType.CREATIVE);
        creative.getAbilities().instabuild = true;
        aim(creative, true, 40);
        t.assertTrue(ScopePower.isOn(creative), "the scope is off in creative");
        near(t, Mana.amount(creative), 100, "mana in creative");
        t.succeed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void anEmptyScopeStaysOffUntilAimingAnew(GameTestHelper t) {
        FakePlayer p = player(t, new ItemStack(ScopeContent.SEEKER_SCOPE.get()), 8);
        aim(p, true, ScopePower.INTERVAL);
        t.assertTrue(ScopePower.isOn(p), "the scope is off with mana left");
        aim(p, true, 1);
        t.assertFalse(ScopePower.isOn(p), "the scope is on without mana");
        near(t, Mana.amount(p), 3, "what is left is not taken");
        Mana.set(p, 100);
        aim(p, true, 40);
        t.assertFalse(ScopePower.isOn(p), "the scope came back on its own");
        near(t, Mana.amount(p), 100, "mana while the scope is off");
        aim(p, false, 1);
        aim(p, true, 1);
        t.assertTrue(ScopePower.isOn(p), "the scope stays off after aiming anew");
        t.succeed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void madeFromScorchedGunsScopes(GameTestHelper t) {
        ItemStack light = glyph("glyph_light"), sense = glyph("glyph_sense_magic");
        ItemStack lens = new ItemStack(MagitekContent.FOCUS_LENS.get()), coil = new ItemStack(MagitekContent.ARCANA_COIL.get()), iron = new ItemStack(MagitekContent.SOUL_IRON_INGOT.get());
        ItemStack named = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("scguns", "long_scope")));
        named.set(DataComponents.CUSTOM_NAME, Component.literal("Old Faithful"));
        ItemStack seeker = GunSpellGameTests.apparatus(t, "scorched_skills:seeker_scope", named, List.of(light, sense, lens, lens, coil, iron, iron));
        same(t, seeker.getItem(), ScopeContent.SEEKER_SCOPE.get(), "what the long scope became");
        same(t, seeker.getHoverName().getString(), "Old Faithful", "the name kept from the long scope");
        ItemStack night = GunSpellGameTests.apparatus(t, "scorched_skills:nightwatch_scope",
                new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("scguns", "medium_scope"))), List.of(light, lens, lens, coil, iron, iron));
        same(t, night.getItem(), ScopeContent.NIGHTWATCH_SCOPE.get(), "what the medium scope became");
        ItemStack gun = gun("m3_carabine", seeker, t.getLevel().registryAccess());
        same(t, VisionScopeItem.on(gun), Vision.HIGHLIGHT, "what the gun's scope shows");
        t.succeed();
    }

    private static ItemStack glyph(String name) {
        ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("ars_nouveau", name)));
        if (stack.isEmpty()) throw new IllegalStateException("no glyph " + name);
        return stack;
    }
}
