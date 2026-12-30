package net.scorchedskills.gametest;

import com.hollingsworth.arsnouveau.setup.registry.ItemsRegistry;
import com.hollingsworth.arsnouveau.api.util.SourceUtil;
import com.hollingsworth.arsnouveau.setup.registry.CapabilityRegistry;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.scorchedskills.ScorchedSkills;
import net.scorchedskills.arcana.Mana;
import net.scorchedskills.core.CoreShield;
import net.scorchedskills.core.CoreState;
import net.scorchedskills.core.HullDamage;
import net.scorchedskills.core.SoulCoreBlock;
import net.scorchedskills.core.SoulCoreBlockEntity;
import net.scorchedskills.core.SoulCoreBlockEntity.LinkStatus;
import net.scorchedskills.core.SoulCoreBlockEntity.Status;
import net.scorchedskills.core.SoulCoreContent;
import net.scorchedskills.core.SoulLinkItem;
import net.scorchedskills.machine.PowerPriority;
import net.scorchedskills.machine.MachineContent;
import net.scorchedskills.material.MagitekContent;

import java.util.List;
import java.util.UUID;

/** The Soul Core by itself. VehicleGameTests has the parts that need a vehicle. */
@GameTestHolder(ScorchedSkills.MODID)
@PrefixGameTestTemplate(false)
public final class SoulCoreGameTests {
    private static final String TEMPLATE = "igloo/top";
    private static final String NS = "minecraft";
    private static final BlockPos AT = new BlockPos(2, 2, 2);
    private static final int FUEL = SoulCoreBlockEntity.FUEL, EFFICIENCY = SoulCoreBlockEntity.EFFICIENCY, UPGRADE = SoulCoreBlockEntity.FIRST_UPGRADE;

    static void near(GameTestHelper t, double actual, double expected, String what) {
        t.assertTrue(Math.abs(actual - expected) < 0.01, what + ": expected " + expected + ", got " + actual);
    }

    static void same(GameTestHelper t, Object actual, Object expected, String what) {
        t.assertTrue(actual.equals(expected), what + ": expected " + expected + ", got " + actual);
    }

    static ItemStack gems(int n) {
        return new ItemStack(ItemsRegistry.SOURCE_GEM.get(), n);
    }

    private static SoulCoreBlockEntity core(GameTestHelper t) {
        t.setBlock(AT, SoulCoreContent.SOUL_CORE.get());
        return t.getBlockEntity(AT);
    }

    private static void put(SoulCoreBlockEntity core, int slot, net.neoforged.neoforge.registries.DeferredItem<? extends Item> item) {
        core.items().setStackInSlot(slot, new ItemStack(item.get()));
    }

    /** A player in the level who can be sent anything. */
    static ServerPlayer player(GameTestHelper t) {
        FakePlayer p = new FakePlayer(t.getLevel(), new GameProfile(UUID.randomUUID(), "tester"));
        t.getLevel().addNewPlayer(p);
        return p;
    }

    private static void fill(SoulCoreBlockEntity core, int mb) {
        core.liquidInput().fill(new FluidStack(SoulCoreContent.LIQUID_SOURCE.get(), mb), FluidAction.EXECUTE);
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void coreBurnsLiquidThenGems(GameTestHelper t) {
        SoulCoreBlockEntity core = core(t);
        same(t, core.status(), Status.NO_FUEL, "an empty core");
        near(t, core.draw(10, false), 0, "power from an empty core");
        fill(core, 1000);
        core.items().setStackInSlot(FUEL, gems(2));
        near(t, core.draw(10000, true), 2000, "a bucket and two gems hold");
        near(t, core.draw(400, false), 400, "power drawn");
        same(t, core.tank().getFluidAmount(), 600, "liquid left");
        near(t, core.draw(800, false), 800, "power drawn");
        same(t, core.tank().getFluidAmount(), 0, "liquid left");
        same(t, core.items().getStackInSlot(FUEL).getCount(), 1, "gems left");
        near(t, core.draw(10000, false), 800, "all that was left");
        same(t, core.status(), Status.NO_FUEL, "after burning everything");
        t.succeed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void coreSlotsTakeTheRightUpgrades(GameTestHelper t) {
        var items = core(t).items();
        same(t, items.isItemValid(FUEL, gems(1)), true, "gem in the fuel slot");
        same(t, items.isItemValid(FUEL, new ItemStack(Items.COAL)), false, "coal in the fuel slot");
        ItemStack efficiency = new ItemStack(SoulCoreContent.EFFICIENCY_UPGRADE.get()), link = new ItemStack(SoulCoreContent.LINK_UPGRADE.get()),
                armor = new ItemStack(SoulCoreContent.ARMOR_UPGRADE.get(), 5);
        same(t, items.isItemValid(EFFICIENCY, efficiency), true, "efficiency in its own slot");
        same(t, items.isItemValid(UPGRADE, efficiency), false, "efficiency in a general slot");
        same(t, items.isItemValid(EFFICIENCY, armor), false, "armor in the efficiency slot");
        same(t, items.insertItem(UPGRADE, armor, false).getCount(), 4, "armor upgrades that did not fit in one slot");
        same(t, items.isItemValid(UPGRADE + 1, armor), true, "a second armor upgrade");
        same(t, items.insertItem(UPGRADE + 1, link, false).isEmpty(), true, "a link upgrade goes in");
        same(t, items.isItemValid(UPGRADE + 2, link), false, "a second link upgrade");
        t.succeed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void pipesAndFunnelsOnlyAddFuel(GameTestHelper t) {
        SoulCoreBlockEntity core = core(t);
        BlockPos pos = t.absolutePos(AT);
        var items = t.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, pos, Direction.UP);
        var liquid = t.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, pos, Direction.NORTH);
        t.assertTrue(items != null && liquid != null, "the core offers no item or fluid input");
        same(t, items.insertItem(0, gems(3), false).isEmpty(), true, "gems go in");
        same(t, items.insertItem(0, new ItemStack(SoulCoreContent.ARMOR_UPGRADE.get()), false).isEmpty(), false, "upgrades stay out");
        same(t, items.extractItem(0, 1, false).isEmpty(), true, "nothing comes out");
        same(t, liquid.fill(new FluidStack(net.minecraft.world.level.material.Fluids.WATER, 1000), FluidAction.EXECUTE), 0, "water");
        same(t, liquid.fill(new FluidStack(SoulCoreContent.LIQUID_SOURCE.get(), 19000), FluidAction.EXECUTE), 10000, "liquid Source");
        same(t, liquid.drain(1000, FluidAction.EXECUTE).isEmpty(), true, "no liquid comes out");
        same(t, core.tank().getFluidAmount(), 10000, "in the tank");
        core.draw(1000, false);
        var source = t.getLevel().getCapability(CapabilityRegistry.SOURCE_CAPABILITY, pos, null);
        t.assertTrue(source != null, "Ars Nouveau's relays find no Source input");
        same(t, source.receiveSource(5000, true), 1000, "Source a relay could bring");
        same(t, source.receiveSource(600, false), 600, "Source from a relay");
        same(t, source.getSource(), 9600 + 3 * 500, "Source in the core, with that of its gems");
        same(t, source.extractSource(9700, false), 9700, "Source a relay takes");
        same(t, core.gems(), 2, "gems after that");
        same(t, source.getSource(), 1400, "Source left");
        t.succeed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void upgradesChangeTheCore(GameTestHelper t) {
        SoulCoreBlockEntity core = core(t);
        put(core, EFFICIENCY, SoulCoreContent.EFFICIENCY_UPGRADE);
        core.items().setStackInSlot(FUEL, gems(1));
        near(t, core.draw(10000, true), 625, "a gem with an Efficiency Upgrade");
        put(core, UPGRADE, SoulCoreContent.ARMOR_UPGRADE);
        put(core, UPGRADE + 1, SoulCoreContent.ARMOR_UPGRADE);
        put(core, UPGRADE + 2, SoulCoreContent.CAPACITY_UPGRADE);
        near(t, core.maxHealth(), 200, "health with two Armor Upgrades");
        near(t, core.health(), 200, "an unused core is full");
        near(t, core.armor(), 2, "armor with two Armor Upgrades");
        same(t, core.tank().getCapacity(), 20000, "tank with a Capacity Upgrade");
        fill(core, 18000);
        core.items().setStackInSlot(UPGRADE + 2, ItemStack.EMPTY);
        fill(core, 1000);
        same(t, core.tank().getFluidAmount(), 18000, "liquid kept without the upgrade");
        t.succeed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void inventoryUpgradesAddGemSlots(GameTestHelper t) {
        SoulCoreBlockEntity core = core(t);
        var input = core.fuelInput();
        int extra = SoulCoreBlockEntity.EXTRA_FUEL;
        same(t, input.insertItem(1, gems(64), false).getCount(), 64, "gems an extra slot refuses without the upgrade");
        put(core, UPGRADE, SoulCoreContent.INVENTORY_UPGRADE);
        for (int slot = 0; slot < 3; slot++) same(t, input.insertItem(slot, gems(64), false).isEmpty(), true, "gems go in slot " + slot);
        same(t, input.insertItem(3, gems(1), false).getCount(), 1, "gems for a second upgrade's slot");
        same(t, core.items().isItemValid(extra, new ItemStack(SoulCoreContent.ARMOR_UPGRADE.get())), false, "upgrades in a gem slot");
        near(t, core.draw(1_000_000, true), 192 * 500, "Source in three stacks");
        core.items().setStackInSlot(UPGRADE, ItemStack.EMPTY);
        same(t, core.gems(), 192, "gems kept without the upgrade");
        same(t, input.insertItem(1, gems(1), false).getCount(), 1, "but no more go in");
        near(t, core.draw(70 * 500, false), 70 * 500, "Source out of several slots");
        same(t, core.gems(), 122, "gems left");
        same(t, core.items().getStackInSlot(FUEL).getCount(), 64, "the first slot is used last");
        t.succeed();
    }

    /** Cores saved before the Inventory Upgrade had five slots, and gems that were our own. */
    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void oldCoresAndGemsLoad(GameTestHelper t) {
        SoulCoreBlockEntity core = core(t);
        core.items().setStackInSlot(FUEL, gems(7));
        var registries = t.getLevel().registryAccess();
        CompoundTag saved = core.saveWithFullMetadata(registries);
        saved.getCompound("items").putInt("Size", 5);
        saved.getCompound("items").getList("Items", 10).getCompound(0).putString("id", "scorched_skills:arcana_gem");
        SoulCoreBlockEntity loaded = new SoulCoreBlockEntity(t.absolutePos(AT), t.getBlockState(AT));
        loaded.loadWithComponents(saved, registries);
        same(t, loaded.items().getSlots(), SoulCoreBlockEntity.SLOTS, "slots");
        same(t, loaded.gems(), 7, "gems");
        t.succeed();
    }

    /** What an Efficiency Upgrade adds stays with the machines, or a core and an Imbuement Chamber would make fuel out of nothing. */
    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void arsBlocksUseTheCoreLikeAJar(GameTestHelper t) {
        SoulCoreBlockEntity core = core(t);
        put(core, EFFICIENCY, SoulCoreContent.EFFICIENCY_UPGRADE);
        core.items().setStackInSlot(FUEL, gems(2));
        BlockPos near = t.absolutePos(AT.east(2));
        t.assertTrue(SourceUtil.takeSourceMultiple(near, t.getLevel(), 3, 500) != null, "Ars Nouveau finds no Source");
        same(t, core.gems(), 1, "gems after taking 500 Source");
        near(t, core.draw(10000, true), 625, "Source left for machines");
        t.assertTrue(SourceUtil.takeSourceMultiple(near, t.getLevel(), 3, 600) == null, "Ars Nouveau took more than there is");
        fill(core, 10000);
        core.items().setStackInSlot(FUEL, gems(3));
        t.assertTrue(SourceUtil.takeSourceMultiple(near, t.getLevel(), 3, 20000) == null, "Ars Nouveau took more than a full core holds");
        near(t, core.draw(100000, true), 11500 * 1.25, "Source in a full core that could not give enough");
        core.damage(1000);
        t.assertTrue(SourceUtil.takeSourceMultiple(near, t.getLevel(), 3, 100) == null, "Ars Nouveau took Source from a disabled core");
        t.succeed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void hardHullsTakeLess(GameTestHelper t) {
        near(t, HullDamage.ofHit(10, 0, 0), 10, "on a block of no hardness");
        near(t, HullDamage.ofHit(10, 5, 0), 4.875, "on iron");
        near(t, HullDamage.ofHit(3, 5, 0), 0, "a zombie on iron");
        near(t, HullDamage.ofHit(10, 5, 2), 3.375, "on iron with two Armor Upgrades");
        near(t, HullDamage.ofBlast(40, 2, 0), 68, "a blast on planks");
        near(t, HullDamage.ofBlast(40, 5, 0), 50, "a blast on iron");
        near(t, HullDamage.ofBlast(40, 10, 0), 20, "a blast on obsidian");
        t.setBlock(AT, Blocks.OBSIDIAN);
        near(t, HullDamage.hardness(t.getLevel(), t.absolutePos(AT)), 10, "hardness of obsidian");
        t.setBlock(AT, Blocks.BEDROCK);
        near(t, HullDamage.hardness(t.getLevel(), t.absolutePos(AT)), 10, "hardness of bedrock");
        t.succeed();
    }

    /** Uses an item on a block the way a player does, and returns whether anything happened. */
    static boolean use(GameTestHelper t, ServerPlayer p, ItemStack stack, BlockPos at, Direction side) {
        p.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockPos pos = t.absolutePos(at);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos).relative(side, 0.5), side, pos, false);
        return p.gameMode.useItemOn(p, t.getLevel(), stack, InteractionHand.MAIN_HAND, hit).consumesAction();
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void itemsKeepTheirUseOnMachines(GameTestHelper t) {
        core(t);
        ServerPlayer p = player(t);
        p.setPos(t.absoluteVec(Vec3.atCenterOf(AT.above(4))));
        for (Block machine : List.of(SoulCoreContent.SOUL_CORE.get(), MachineContent.SOUL_COLLECTOR.get(), MachineContent.LEYLINE_COMPASS.get(), MachineContent.EXTRACTOR.get())) {
            t.setBlock(AT, machine);
            t.setBlock(AT.above(), Blocks.AIR);
            use(t, p, new ItemStack(Items.STONE), AT, Direction.UP);
            same(t, t.getBlockState(AT.above()).is(Blocks.STONE), true, "a block placed against " + machine);
            same(t, use(t, p, new ItemStack(Items.STICK), AT, Direction.UP), machine == SoulCoreContent.SOUL_CORE.get(), "a stick opens " + machine);
        }
        p.discard();
        t.succeed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void deadCoreStaysOffUntilRepaired(GameTestHelper t) {
        SoulCoreBlockEntity core = core(t);
        core.items().setStackInSlot(FUEL, gems(5));
        core.damage(30);
        near(t, core.health(), 70, "after a hit");
        same(t, core.isWorking(), true, "a damaged core still works");
        core.damage(500);
        same(t, core.status(), Status.DISABLED, "at no health");
        near(t, core.draw(10, false), 0, "power from a disabled core");
        ServerPlayer p = player(t);
        p.setItemInHand(InteractionHand.MAIN_HAND, gems(3));
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(t.absolutePos(AT)), Direction.UP, t.absolutePos(AT), false);
        t.getBlockState(AT).useItemOn(p.getMainHandItem(), t.getLevel(), p, InteractionHand.MAIN_HAND, hit);
        near(t, core.health(), 25, "after one gem");
        same(t, core.status(), Status.DISABLED, "below half health");
        t.getBlockState(AT).useItemOn(p.getMainHandItem(), t.getLevel(), p, InteractionHand.MAIN_HAND, hit);
        same(t, core.status(), Status.WORKING, "at half health");
        same(t, p.isCreative() || p.getMainHandItem().getCount() == 1, true, "each repair uses a gem");
        p.discard();
        t.succeed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS, timeoutTicks = 100)
    public static void repairUpgradeOnlyHealsAWorkingCore(GameTestHelper t) {
        SoulCoreBlockEntity core = core(t);
        put(core, UPGRADE, SoulCoreContent.REPAIR_UPGRADE);
        core.items().setStackInSlot(FUEL, gems(1));
        core.damage(50);
        t.runAfterDelay(45, () -> {
            t.assertTrue(core.health() >= 52 && core.health() <= 53, "after two seconds: " + core.health());
            t.assertTrue(t.getBlockState(AT).getValue(SoulCoreBlock.LIT), "a working core glows");
            core.damage(500);
        });
        t.runAfterDelay(90, () -> {
            near(t, core.health(), 0, "a dead core does not heal itself");
            t.assertTrue(!t.getBlockState(AT).getValue(SoulCoreBlock.LIT), "a dead core is dark");
            t.succeed();
        });
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void coreSurvivesSavingAndDropping(GameTestHelper t) {
        SoulCoreBlockEntity core = core(t);
        core.items().setStackInSlot(FUEL, gems(7));
        put(core, UPGRADE, SoulCoreContent.CAPACITY_UPGRADE);
        fill(core, 6000);
        core.damage(40);
        var registries = t.getLevel().registryAccess();
        CompoundTag saved = core.saveWithFullMetadata(registries);
        List<ItemStack> drops = Block.getDrops(t.getBlockState(AT), t.getLevel(), t.absolutePos(AT), core, null, new ItemStack(Items.DIAMOND_PICKAXE));
        same(t, drops.size(), 1, "stacks dropped by the block");

        // What Sable does to the old block when it assembles a vehicle.
        core.clearContent();
        t.assertTrue(core.items().getStackInSlot(FUEL).isEmpty() && core.items().getStackInSlot(UPGRADE).isEmpty() && core.tank().isEmpty(), "cleared");

        SoulCoreBlockEntity loaded = new SoulCoreBlockEntity(t.absolutePos(AT), t.getBlockState(AT));
        loaded.loadWithComponents(saved, registries);
        same(t, loaded.coreId(), core.coreId(), "id");
        same(t, loaded.items().getStackInSlot(FUEL).getCount(), 7, "gems");
        same(t, loaded.tank().getFluidAmount(), 6000, "liquid");
        same(t, loaded.tank().getCapacity(), 20000, "tank");
        near(t, loaded.health(), 60, "health");

        SoulCoreBlockEntity placed = new SoulCoreBlockEntity(t.absolutePos(AT), t.getBlockState(AT));
        placed.applyComponentsFromItemStack(drops.get(0));
        near(t, placed.health(), 60, "health after picking it up");
        same(t, placed.tank().getFluidAmount(), 6000, "liquid after picking it up");
        t.succeed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void coreSurgeRepairsAndProtects(GameTestHelper t) {
        SoulCoreBlockEntity core = core(t);
        ServerPlayer p = player(t);
        p.setPos(t.absoluteVec(new Vec3(3, 2, 3)));
        ItemStack link = new ItemStack(SoulCoreContent.SOUL_LINK.get());
        p.setItemInHand(InteractionHand.MAIN_HAND, link);
        same(t, SoulCoreBlockEntity.linkedTo(p) == null, true, "no core before linking");
        put(core, UPGRADE, SoulCoreContent.LINK_UPGRADE);
        core.bind(p, link);
        same(t, SoulCoreBlockEntity.linkedTo(p) == core, true, "the linked core");
        float max = core.maxHealth();
        core.damage(max / 2);
        core.surge(0.25f, 160);
        near(t, core.health(), max * 0.75, "health after a surge");
        core.damage(10);
        near(t, core.health(), max * 0.75 - 5, "health after 10 damage during it");
        p.discard();
        t.succeed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void soulLinkFeedsTheCore(GameTestHelper t) {
        SoulCoreBlockEntity core = core(t);
        ServerPlayer p = player(t);
        p.setPos(t.absoluteVec(new Vec3(3, 2, 3)));
        ItemStack link = new ItemStack(SoulCoreContent.SOUL_LINK.get());
        p.setItemInHand(InteractionHand.MAIN_HAND, link);
        same(t, core.bind(p, link), false, "binding without a Link Upgrade");
        put(core, UPGRADE, SoulCoreContent.LINK_UPGRADE);
        same(t, core.linkStatus(), LinkStatus.UNBOUND, "with a Link Upgrade");
        same(t, core.bind(p, link), true, "binding");
        same(t, core.linkStatus(), LinkStatus.LINKED, "bound");
        same(t, SoulLinkItem.coreOf(p), core.coreId(), "the player's core");
        Mana.set(p, 50);
        near(t, core.draw(20, false), 20, "power from the player");
        near(t, Mana.amount(p), 30, "the player's mana");
        same(t, CoreShield.canHurt(core, p), false, "the linked player hurting the core");
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        core.checkLink();
        same(t, core.linkStatus(), LinkStatus.AWAY, "without the link item");
        near(t, core.draw(20, false), 0, "power without the link item");
        core.items().setStackInSlot(UPGRADE, ItemStack.EMPTY);
        same(t, core.linkStatus(), LinkStatus.NO_UPGRADE, "without the upgrade");
        t.assertTrue(core.linkedPlayer() == null, "taking the upgrade out unbinds the player");
        p.discard();
        t.succeed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS, timeoutTicks = 60)
    public static void coreInABaseIsNoTarget(GameTestHelper t) {
        SoulCoreBlockEntity core = core(t);
        core.items().setStackInSlot(FUEL, gems(1));
        t.runAfterDelay(30, () -> {
            same(t, core.isWorking(), true, "working");
            t.assertTrue(core.target() == null, "mobs have nothing to aim at");
            near(t, core.draw(10000, true), 500, "no upkeep in a base");
            CoreShield.hullHit(t.getLevel(), t.absolutePos(AT), t.spawn(net.minecraft.world.entity.EntityType.ARROW, AT.above()), null, 50);
            near(t, core.health(), 100, "health after a hit in a base");
            t.succeed();
        });
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void betterCoresGiveAndTakeMore(GameTestHelper t) {
        float[][] expected = {{100, 100}, {200, 250}, {400, 500}};
        int i = 0;
        for (Block block : List.of(SoulCoreContent.SOUL_CORE.get(), SoulCoreContent.SOUL_CORE_MARK_2.get(), SoulCoreContent.SOUL_CORE_MARK_3.get())) {
            t.setBlock(AT, Blocks.AIR);
            t.setBlock(AT, block);
            SoulCoreBlockEntity core = t.getBlockEntity(AT);
            core.items().setStackInSlot(FUEL, gems(5));
            near(t, core.supply(AT, 1000, 20, PowerPriority.MACHINES, true), expected[i][0], "Source in a second from " + block);
            near(t, core.maxHealth(), expected[i][1], "health of " + block);
            t.assertTrue(HullDamage.hardness(t.getLevel(), t.absolutePos(AT)) > 0, "hardness of " + block);
            i++;
        }
        t.setBlock(AT, MagitekContent.WARPLATE.get());
        near(t, HullDamage.hardness(t.getLevel(), t.absolutePos(AT)), 8, "hardness of a Warplate");
        t.succeed();
    }

    /** What crafting a Mark II around this core gives. */
    private static CoreState craftedFrom(GameTestHelper t, CoreState state) {
        ItemStack core = new ItemStack(SoulCoreContent.SOUL_CORE.get());
        core.set(SoulCoreContent.CORE_STATE.get(), state);
        ItemStack iron = new ItemStack(MagitekContent.SOUL_IRON_INGOT.get()), coil = new ItemStack(MagitekContent.ARCANA_COIL.get());
        ItemStack regulator = new ItemStack(MagitekContent.REGULATOR.get());
        CraftingInput input = CraftingInput.of(3, 3, List.of(iron, coil, iron, regulator, core, regulator, iron, coil, iron));
        var recipe = t.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, t.getLevel());
        t.assertTrue(recipe.isPresent(), "no recipe matches");
        ItemStack made = recipe.get().value().assemble(input, t.getLevel().registryAccess());
        same(t, made.is(SoulCoreContent.SOUL_CORE_MARK_2.get().asItem()), true, "a Mark II");
        return made.get(SoulCoreContent.CORE_STATE.get());
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void craftingABetterCoreKeepsItsState(GameTestHelper t) {
        same(t, craftedFrom(t, new CoreState(60, false, 3000, 12)), new CoreState(210, false, 3000, 12), "from a damaged core");
        same(t, craftedFrom(t, new CoreState(-1, false, 0, 0)), new CoreState(-1, false, 0, 0), "from a new core");
        same(t, craftedFrom(t, new CoreState(0, true, 500, 0)), new CoreState(0, true, 500, 0), "from a disabled core");
        t.succeed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void soulCoreRecipesLoad(GameTestHelper t) {
        for (String name : List.of("soul_core", "soul_link", "efficiency_upgrade", "link_upgrade", "capacity_upgrade", "repair_upgrade",
                "armor_upgrade", "inventory_upgrade", "liquid_source_bucket")) {
            t.assertTrue(t.getLevel().getRecipeManager().byKey(ScorchedSkills.id(name)).isPresent(), "no recipe " + name);
        }
        t.succeed();
    }
}
