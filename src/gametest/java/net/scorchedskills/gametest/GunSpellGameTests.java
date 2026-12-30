package net.scorchedskills.gametest;

import com.hollingsworth.arsnouveau.api.spell.AbstractSpellPart;
import com.hollingsworth.arsnouveau.api.spell.Spell;
import com.hollingsworth.arsnouveau.api.spell.SpellCaster;
import com.hollingsworth.arsnouveau.common.crafting.recipes.ApparatusRecipeInput;
import com.hollingsworth.arsnouveau.common.crafting.recipes.EnchantingApparatusRecipe;
import com.hollingsworth.arsnouveau.common.event.ReactiveEvents;
import com.hollingsworth.arsnouveau.common.items.data.ReactiveCasterData;
import com.hollingsworth.arsnouveau.common.spell.effect.EffectHarm;
import com.hollingsworth.arsnouveau.common.spell.effect.EffectHeal;
import com.hollingsworth.arsnouveau.common.spell.method.MethodProjectile;
import com.hollingsworth.arsnouveau.common.spell.method.MethodSelf;
import com.hollingsworth.arsnouveau.setup.registry.DataComponentRegistry;
import com.hollingsworth.arsnouveau.setup.registry.EnchantmentRegistry;
import com.hollingsworth.arsnouveau.setup.registry.ItemsRegistry;
import com.mojang.authlib.GameProfile;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.scorchedskills.ScorchedSkills;
import net.scorchedskills.arcana.Mana;
import net.scorchedskills.compat.ScorchedGunsCompat;
import net.scorchedskills.gun.GunSpells;
import net.scorchedskills.player.PlayerSkills;
import top.ribs.scguns.common.network.ServerPlayHandler;
import top.ribs.scguns.network.message.C2SMessageShoot;

import java.util.List;
import java.util.UUID;

import static net.scorchedskills.gametest.SoulCoreGameTests.near;
import static net.scorchedskills.gametest.SoulCoreGameTests.same;

/** Guns with Ars Nouveau's Reactive enchantment and a spell. Run with: gradlew runGameTestServer */
@GameTestHolder(ScorchedSkills.MODID)
@PrefixGameTestTemplate(false)
public final class GunSpellGameTests {
    private static final String TEMPLATE = "igloo/top";
    private static final String NS = "minecraft";

    static ItemStack reactive(GameTestHelper t, ItemStack stack, int level, AbstractSpellPart... parts) {
        return reactive(t.getLevel(), stack, level, parts);
    }

    static ItemStack reactive(Level world, ItemStack stack, int level, AbstractSpellPart... parts) {
        stack.enchant(world.registryAccess().holderOrThrow(EnchantmentRegistry.REACTIVE_ENCHANTMENT), level);
        stack.set(DataComponentRegistry.REACTIVE_CASTER, new ReactiveCasterData(0, "", false, "", 1).setSpell(new Spell(parts)));
        return stack;
    }

    static ItemStack pistol() {
        ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("scguns", "defender_pistol")));
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putInt(ScorchedGunsCompat.AMMO_TAG, 6));
        return stack;
    }

    private static FakePlayer player(GameTestHelper t, ItemStack held) {
        for (BlockPos pos : BlockPos.betweenClosed(0, 2, 0, 6, 5, 7)) t.setBlock(pos, Blocks.AIR);
        for (BlockPos pos : BlockPos.betweenClosed(0, 1, 0, 6, 1, 7)) t.setBlock(pos, Blocks.STONE);
        FakePlayer p = new FakePlayer(t.getLevel(), new GameProfile(UUID.randomUUID(), "tester"));
        p.setPos(t.absoluteVec(new Vec3(2, 2, 2)));
        p.setItemInHand(InteractionHand.MAIN_HAND, held);
        Mana.set(p, 100);
        return p;
    }

    /** A husk with 100 health and no armor that stands still. */
    private static Zombie husk(GameTestHelper t) {
        Zombie z = t.spawn(EntityType.HUSK, 5, 2, 2);
        z.setNoAi(true);
        z.getAttribute(Attributes.ARMOR).setBaseValue(0);
        z.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100);
        z.setHealth(100);
        return z;
    }

    /** One bullet for 10 damage. Returns the health the husk lost, to the spell too. */
    private static float shoot(FakePlayer p, Zombie z) {
        float before = z.getHealth();
        z.invulnerableTime = 0;
        z.hurt(new DamageSource(p.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(ScorchedGunsCompat.BULLET), p), 10);
        return before - z.getHealth();
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS, timeoutTicks = 120)
    public static void hitsCastTheSpellThenWait(GameTestHelper t) {
        ItemStack gun = reactive(t, pistol(), 2, MethodProjectile.INSTANCE, EffectHarm.INSTANCE);
        FakePlayer p = player(t, gun);
        Zombie z = husk(t);
        near(t, GunSpells.seconds(gun), 2, "seconds between casts at level II");
        int cost = GunSpells.spell(gun).getCost();
        t.assertTrue(cost > 0, "the spell is free");
        near(t, shoot(p, z), 15, "damage of the bullet and Harm");
        near(t, Mana.amount(p), 100 - cost, "mana after a cast");
        near(t, shoot(p, z), 10, "damage of a shot right after");
        near(t, Mana.amount(p), 100 - cost, "mana after a shot without a cast");
        t.runAfterDelay(30, () -> near(t, shoot(p, z), 10, "damage after a second and a half"));
        t.runAfterDelay(41, () -> {
            Mana.set(p, 100);
            near(t, shoot(p, z), 15, "damage after two seconds");
            t.succeed();
        });
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void spellsNeedManaAndALivingTarget(GameTestHelper t) {
        FakePlayer p = player(t, reactive(t, pistol(), 1, EffectHarm.INSTANCE));
        Zombie z = husk(t);
        Mana.set(p, 1);
        near(t, shoot(p, z), 10, "damage without mana");
        near(t, Mana.amount(p), 1, "mana that was not enough");
        Mana.set(p, 100);
        near(t, shoot(p, z), 15, "damage once there is mana, of a spell without a form");
        FakePlayer other = player(t, reactive(t, pistol(), 1, MethodProjectile.INSTANCE, EffectHarm.INSTANCE));
        z.setHealth(5);
        shoot(other, z);
        t.assertTrue(z.isDeadOrDying(), "the bullet did not kill");
        near(t, Mana.amount(other), 100, "mana after a bullet that killed");
        t.succeed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void selfSpellsActOnTheShooter(GameTestHelper t) {
        FakePlayer p = player(t, reactive(t, pistol(), 1, MethodSelf.INSTANCE, EffectHeal.INSTANCE));
        Zombie z = husk(t);
        p.setHealth(5);
        near(t, shoot(p, z), 10, "damage of the bullet alone");
        t.assertTrue(p.getHealth() > 5, "the shooter was not healed");
        t.assertTrue(Mana.amount(p) < 100, "it cost no mana");
        t.succeed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void spellKillsGiveSkillXp(GameTestHelper t) {
        FakePlayer p = player(t, reactive(t, pistol(), 1, MethodProjectile.INSTANCE, EffectHarm.INSTANCE));
        Zombie z = husk(t);
        z.setHealth(12);
        int level = PlayerSkills.get(p).level();
        int xp = PlayerSkills.get(p).xp();
        shoot(p, z);
        t.assertTrue(z.isDeadOrDying(), "the spell did not kill");
        t.assertTrue(PlayerSkills.get(p).level() > level || PlayerSkills.get(p).xp() > xp, "no skill XP");
        t.succeed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void leftClicksCastFromOtherItemsOnly(GameTestHelper t) {
        FakePlayer p = player(t, reactive(t, pistol(), 4, MethodSelf.INSTANCE, EffectHeal.INSTANCE));
        p.setHealth(5);
        ReactiveEvents.castSpell(p, p.getMainHandItem());
        near(t, p.getHealth(), 5, "health after a click with a gun");
        p.setItemInHand(InteractionHand.MAIN_HAND, reactive(t, new ItemStack(Items.IRON_SWORD), 4, MethodSelf.INSTANCE, EffectHeal.INSTANCE));
        ReactiveEvents.castSpell(p, p.getMainHandItem());
        t.assertTrue(p.getHealth() > 5, "a sword does not cast any more");
        t.succeed();
    }

    /** With a real bullet, which carries its own copy of the gun. */
    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void bulletsBringTheSpell(GameTestHelper t) {
        FakePlayer p = player(t, reactive(t, pistol(), 1, MethodProjectile.INSTANCE, EffectHarm.INSTANCE));
        Zombie z = husk(t);
        p.lookAt(EntityAnchorArgument.Anchor.EYES, z.position().add(0, 1, 0));
        p.setOldPosAndRot();
        ServerPlayHandler.handleShoot(new C2SMessageShoot(p.getYRot(), p.getXRot()), p);
        t.succeedWhen(() -> {
            t.assertTrue(z.getHealth() < 100, "the bullet has not hit");
            t.assertTrue(Mana.amount(p) < 100, "the bullet cast nothing");
        });
    }

    /** Ars Nouveau's own recipes put the enchantment and the spell on a gun, and change the spell. */
    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void theApparatusWritesSpellsOnGuns(GameTestHelper t) {
        ItemStack gun = pistol();
        ItemStack first = apparatus(t, "reactive_1", gun, List.of(parchment(EffectHarm.INSTANCE), new ItemStack(Items.LAPIS_BLOCK),
                new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("ars_nouveau", "source_gem_block")))));
        same(t, GunSpells.spell(first).unsafeList(), List.of(EffectHarm.INSTANCE), "the spell on the gun");
        same(t, ScorchedGunsCompat.loadedAmmo(first), 6, "rounds still in the gun");
        ItemStack second = apparatus(t, "spell_write", first, List.of(parchment(MethodSelf.INSTANCE, EffectHeal.INSTANCE)));
        same(t, GunSpells.spell(second).unsafeList(), List.of(MethodSelf.INSTANCE, EffectHeal.INSTANCE), "the new spell");
        same(t, GunSpells.spell(gun).isEmpty(), true, "no spell on a plain gun");
        t.succeed();
    }

    private static ItemStack parchment(AbstractSpellPart... parts) {
        ItemStack stack = new ItemStack(ItemsRegistry.SPELL_PARCHMENT.get());
        stack.set(DataComponentRegistry.SPELL_CASTER, new SpellCaster().setSpell(new Spell(parts)));
        return stack;
    }

    private static ItemStack apparatus(GameTestHelper t, String recipe, ItemStack gun, List<ItemStack> pedestals) {
        var found = t.getLevel().getRecipeManager().byKey(ResourceLocation.fromNamespaceAndPath("ars_nouveau", recipe));
        t.assertTrue(found.isPresent(), "Ars Nouveau has no recipe " + recipe);
        EnchantingApparatusRecipe r = (EnchantingApparatusRecipe) found.get().value();
        ApparatusRecipeInput input = new ApparatusRecipeInput(gun, pedestals, null);
        t.assertTrue(r.matches(input, t.getLevel()), recipe + " does not take the gun");
        return r.assemble(input, t.getLevel().registryAccess());
    }
}
