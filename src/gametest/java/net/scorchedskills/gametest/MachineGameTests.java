package net.scorchedskills.gametest;

import com.hollingsworth.arsnouveau.common.block.tile.RelayTile;
import com.hollingsworth.arsnouveau.setup.registry.BlockRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.scorchedskills.ScorchedSkills;
import net.scorchedskills.SkillsConfig;
import net.scorchedskills.arcana.Mana;
import net.scorchedskills.core.SoulCoreBlockEntity;
import net.scorchedskills.core.SoulCoreContent;
import net.scorchedskills.item.ModItems;
import net.scorchedskills.machine.PowerPriority;
import net.scorchedskills.machine.ArcanaInput;
import net.scorchedskills.machine.ArcanaPipeBlock;
import net.scorchedskills.machine.Extractor;
import net.scorchedskills.machine.LeylineBlock;
import net.scorchedskills.machine.LeylineCompassBlockEntity;
import net.scorchedskills.machine.LeylineIndex;
import net.scorchedskills.machine.Leylines;
import net.scorchedskills.machine.MachineContent;
import net.scorchedskills.machine.PylonBlock;
import net.scorchedskills.machine.RigPartBlock;
import net.scorchedskills.machine.RigShape;
import net.scorchedskills.machine.SoulCollectorBlock;
import net.scorchedskills.machine.SoulCollectorBlockEntity;
import net.scorchedskills.material.MagitekContent;
import org.joml.Vector3f;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static net.scorchedskills.gametest.SoulCoreGameTests.gems;
import static net.scorchedskills.gametest.SoulCoreGameTests.near;
import static net.scorchedskills.gametest.SoulCoreGameTests.same;

/** Arcana Pipes, the Soul Collector, leylines and the Arcana Extractor, without Create. CreateGameTests has the rest. */
@GameTestHolder(ScorchedSkills.MODID)
@PrefixGameTestTemplate(false)
public final class MachineGameTests {
    private static final String TEMPLATE = "igloo/top";
    private static final String NS = "minecraft";
    /** Far enough above other tests that a frenzy does not reach their mobs. */
    static final int HIGH = 60;
    /** mB in a whole leyline. */
    static final int FULL = 7_776_000;

    static SoulCoreBlockEntity core(GameTestHelper t, BlockPos at, int fuel) {
        t.setBlock(at, SoulCoreContent.SOUL_CORE.get());
        SoulCoreBlockEntity core = t.getBlockEntity(at);
        core.items().setStackInSlot(SoulCoreBlockEntity.FUEL, gems(fuel));
        return core;
    }

    static BlockState facing(Block block, Direction facing) {
        return block.defaultBlockState().setValue(BlockStateProperties.FACING, facing);
    }

    private static void leyline(GameTestHelper t, BlockPos from, int blocks) {
        for (int i = 0; i < blocks; i++) t.setBlock(from.east(i), MachineContent.LEYLINE.get());
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void pipesLeadToEveryCore(GameTestHelper t) {
        BlockPos machine = new BlockPos(0, HIGH, 0);
        t.setBlock(machine, facing(MachineContent.EXTRACTOR.get(), Direction.DOWN));
        for (int i = 1; i <= 4; i++) t.setBlock(machine.east(i), MachineContent.ARCANA_PIPE.get());
        core(t, machine.east(5), 1);
        core(t, machine.east(2).above(), 1);
        same(t, ArcanaInput.findCores(t.getLevel(), t.absolutePos(machine)),
                List.of(t.absolutePos(machine.east(2).above()), t.absolutePos(machine.east(5))), "cores, nearest first");
        BlockState pipe = t.getBlockState(machine.east(2));
        t.assertTrue(pipe.getValue(ArcanaPipeBlock.EAST) && pipe.getValue(ArcanaPipeBlock.WEST) && pipe.getValue(ArcanaPipeBlock.UP)
                && !pipe.getValue(ArcanaPipeBlock.DOWN), "pipe arms: " + pipe);
        near(t, new ArcanaInput().draw(t.getLevel(), t.absolutePos(machine), 150, 20), 150, "power from two cores that give 100 per second");
        near(t, new ArcanaInput().draw(t.getLevel(), t.absolutePos(machine), 300, 20), 200, "all that two cores can give in a second");
        t.setBlock(machine.east(1), Blocks.AIR);
        same(t, ArcanaInput.findCores(t.getLevel(), t.absolutePos(machine)).size(), 0, "cores with the pipe cut");
        // The side the drill is on takes no power.
        core(t, machine.below(), 1);
        same(t, ArcanaInput.findCores(t.getLevel(), t.absolutePos(machine)).size(), 0, "cores in front of the drill");
        t.succeed();
    }

    private static void lit(GameTestHelper t, BlockPos pipe, boolean lit, String when) {
        same(t, t.getBlockState(pipe).getValue(ArcanaPipeBlock.LIT), lit, "glow " + when);
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS, timeoutTicks = 100)
    public static void pipesGlowWhilePowered(GameTestHelper t) {
        BlockPos at = new BlockPos(0, HIGH, 0);
        for (int i = 1; i <= 5; i++) t.setBlock(at.east(i), MachineContent.ARCANA_PIPE.get());
        SoulCoreBlockEntity core = core(t, at, 0);
        t.startSequence()
                .thenExecuteAfter(5, () -> lit(t, at.east(5), false, "without fuel"))
                .thenExecute(() -> core.items().setStackInSlot(SoulCoreBlockEntity.FUEL, gems(1)))
                .thenExecuteAfter(5, () -> {
                    lit(t, at.east(1), true, "next to a working core");
                    lit(t, at.east(5), true, "at the far end");
                    t.setBlock(at.east(3), Blocks.AIR);
                })
                .thenExecuteAfter(5, () -> {
                    lit(t, at.east(2), true, "on the core's side of a cut");
                    lit(t, at.east(4), false, "behind the cut");
                    lit(t, at.east(5), false, "at the end behind the cut");
                    t.setBlock(at.east(3), MachineContent.ARCANA_PIPE.get());
                })
                .thenExecuteAfter(5, () -> {
                    lit(t, at.east(5), true, "after mending it");
                    core.draw(10000, false);
                })
                .thenExecuteAfter(5, () -> {
                    lit(t, at.east(1), false, "once the fuel is gone");
                    lit(t, at.east(5), false, "at the far end once the fuel is gone");
                    core(t, at.east(5).above(), 1);
                })
                .thenExecuteAfter(5, () -> {
                    lit(t, at.east(1), true, "from a second core");
                    t.setBlock(at.east(5).above(), Blocks.AIR);
                })
                .thenExecuteAfter(5, () -> lit(t, at.east(1), false, "after removing that core"))
                .thenSucceed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void conduitPlatesCarryArcana(GameTestHelper t) {
        BlockPos machine = new BlockPos(0, HIGH, 0);
        t.setBlock(machine, facing(MachineContent.EXTRACTOR.get(), Direction.DOWN));
        t.setBlock(machine.east(1), MagitekContent.CONDUIT_PLATE.get());
        t.setBlock(machine.east(2), MachineContent.ARCANA_PIPE.get());
        core(t, machine.east(3), 1);
        same(t, ArcanaInput.findCores(t.getLevel(), t.absolutePos(machine)), List.of(t.absolutePos(machine.east(3))), "cores through a plate and a pipe");
        t.runAfterDelay(5, () -> {
            same(t, t.getBlockState(machine.east(1)).getValue(BlockStateProperties.LIT), true, "the plate glows");
            t.setBlock(machine.east(1), MagitekContent.SOUL_IRON_CASING.get());
            same(t, ArcanaInput.findCores(t.getLevel(), t.absolutePos(machine)).size(), 0, "cores through a casing");
            t.succeed();
        });
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS, timeoutTicks = 100)
    public static void machinesShareWhatACoreGives(GameTestHelper t) {
        SoulCoreBlockEntity core = core(t, new BlockPos(0, HIGH, 0), 10);
        BlockPos a = new BlockPos(1, 0, 0), b = new BlockPos(2, 0, 0), c = new BlockPos(3, 0, 0);
        near(t, core.supply(a, 30, 10, PowerPriority.MACHINES, false), 30, "the first machine, 60 per second");
        near(t, core.supply(b, 30, 10, PowerPriority.MACHINES, false), 20, "the second gets the other 40 per second");
        near(t, core.supply(c, 30, 10, PowerPriority.MACHINES, false), 0, "nothing is left for a third");
        near(t, core.load(), 100, "load");
        near(t, core.supply(a, 50, 10, PowerPriority.MACHINES, false), 30, "the first cannot take from the second");
        near(t, core.supply(b, 10, 10, PowerPriority.MACHINES, false), 10, "the second asks for less");
        near(t, core.supply(c, 30, 10, PowerPriority.MACHINES, true), 10, "that goes to the third");
        near(t, core.draw(100000, true), 9910, "Source left of ten gems");
        t.runAfterDelay(30, () -> {
            near(t, core.load(), 0, "load after all of them stopped");
            near(t, core.supply(c, 90, 10, PowerPriority.MACHINES, false), 50, "then the third gets it all");
            t.succeed();
        });
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void extractorGivesLeylineShards(GameTestHelper t) {
        BlockPos at = new BlockPos(2, HIGH + 3, 2);
        t.setBlock(at, facing(MachineContent.EXTRACTOR.get(), Direction.DOWN));
        t.setBlock(at.east(), Blocks.BARREL);
        leyline(t, new BlockPos(2, HIGH, 2), 1);
        core(t, at.west(), 1);
        BlockEntity entity = t.getBlockEntity(at);
        CompoundTag tag = entity.saveWithoutMetadata(t.getLevel().registryAccess());
        tag.putInt("toward_shard", 89_990);
        entity.loadWithComponents(tag, t.getLevel().registryAccess());
        t.succeedWhen(() -> {
            t.assertContainerContains(at.east(), MagitekContent.LEYLINE_SHARD.get());
            same(t, ((net.minecraft.world.Container) t.getBlockEntity(at.east())).countItem(MagitekContent.LEYLINE_SHARD.get()), 1, "shards");
        });
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS, timeoutTicks = 60)
    public static void collectorTurnsDeathsIntoLiquid(GameTestHelper t) {
        BlockPos at = new BlockPos(2, HIGH, 2);
        t.setBlock(at, MachineContent.SOUL_COLLECTOR.get());
        SoulCollectorBlockEntity collector = t.getBlockEntity(at);
        t.runAfterDelay(5, () -> {
            Zombie near = t.spawn(EntityType.ZOMBIE, at.above());
            near.hurt(t.getLevel().damageSources().genericKill(), 1000);
            // 20% of 20 health is 40 Source.
            same(t, collector.output().amount(), 40, "mB from a zombie");
            Zombie far = t.spawn(EntityType.ZOMBIE, at.above(12));
            far.hurt(t.getLevel().damageSources().genericKill(), 1000);
            same(t, collector.output().amount(), 40, "mB after a zombie out of reach");
            SoulCoreBlockEntity core = core(t, at.east(), 0);
            t.runAfterDelay(15, () -> {
                same(t, collector.output().amount(), 0, "left after filling the core next to it");
                same(t, core.tank().getFluidAmount(), 40, "in the core");
                t.succeed();
            });
        });
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS, timeoutTicks = 120)
    public static void sourceRelaysLinkMachines(GameTestHelper t) {
        BlockPos from = new BlockPos(1, HIGH, 2), relay = new BlockPos(3, HIGH, 2), to = new BlockPos(5, HIGH, 2);
        t.setBlock(from, MachineContent.SOUL_COLLECTOR.get());
        t.setBlock(relay, BlockRegistry.RELAY.get());
        SoulCoreBlockEntity core = core(t, to, 0);
        ((SoulCollectorBlockEntity) t.getBlockEntity(from)).output().make(500);
        RelayTile tile = t.getBlockEntity(relay);
        same(t, tile.setTakeFrom(t.absolutePos(from)) && tile.setSendTo(t.absolutePos(to)), true, "in reach of the relay");
        t.succeedWhen(() -> same(t, core.tank().getFluidAmount(), 500, "Source the relay brought to the core"));
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void oldLiquidArcanaIsLiquidSource(GameTestHelper t) {
        same(t, BuiltInRegistries.FLUID.get(ScorchedSkills.id("liquid_arcana")), SoulCoreContent.LIQUID_SOURCE.get(), "the liquid");
        same(t, BuiltInRegistries.BLOCK.get(ScorchedSkills.id("liquid_arcana")), SoulCoreContent.LIQUID_SOURCE_BLOCK.get(), "the block");
        same(t, BuiltInRegistries.ITEM.get(ScorchedSkills.id("liquid_arcana_bucket")), SoulCoreContent.LIQUID_SOURCE_BUCKET.get(), "the bucket");
        t.succeed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void leylineIsUsedUpAsAWhole(GameTestHelper t) {
        BlockPos at = new BlockPos(0, HIGH, 0);
        leyline(t, at, 3);
        // One step up the hill still counts.
        t.setBlock(at.east(3).above(2), MachineContent.LEYLINE.get());
        BlockPos pos = t.absolutePos(at);
        same(t, Leylines.left(t.getLevel(), pos), FULL, "mB in four blocks");
        same(t, Leylines.drain(t.getLevel(), pos, 2_000_000), 2_000_000, "taken");
        same(t, t.getBlockState(at.east(3).above(2)).getValue(LeylineBlock.CHARGED), false, "the far end runs dry first");
        same(t, t.getBlockState(at).getValue(LeylineBlock.CHARGED), true, "this end still glows");
        same(t, Leylines.left(t.getLevel(), pos), FULL - 2_000_000, "mB left");
        // As if its chunk had not been loaded before.
        t.setBlock(at.south(), MachineContent.LEYLINE.get());
        same(t, Leylines.drain(t.getLevel(), pos, FULL), FULL - 2_000_000, "the rest, with a block that turned up late");
        same(t, Leylines.drain(t.getLevel(), pos, 100), 0, "from a dry leyline");
        same(t, Block.getDrops(t.getBlockState(at), t.getLevel(), pos, null).size(), 0, "drops");
        t.succeed();
    }

    /** Raul's rule for its size, with a core that has no upgrades. */
    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void leylineRunsAFullBoilerForADay(GameTestHelper t) {
        double source = 9 * SkillsConfig.COMBUSTER_SOURCE.get() * 24 * 60 * 60;
        near(t, SkillsConfig.LEYLINE_CAPACITY.get(), source, "mB in a leyline");
        t.succeed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void leylinesAreUnbreakableUntilDry(GameTestHelper t) {
        BlockPos at = new BlockPos(2, HIGH, 2);
        leyline(t, at, 1);
        BlockPos pos = t.absolutePos(at);
        ServerPlayer p = SoulCoreGameTests.player(t);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.NETHERITE_PICKAXE));
        same(t, t.getBlockState(at).getDestroyProgress(p, t.getLevel(), pos), 0f, "mining progress on a full one");
        t.getLevel().explode(null, pos.getX() + 0.5, pos.getY() + 1.5, pos.getZ() + 0.5, 6f, Level.ExplosionInteraction.TNT);
        same(t, t.getBlockState(at).is(MachineContent.LEYLINE.get()), true, "a full one survives an explosion");
        Leylines.drain(t.getLevel(), pos, FULL - 1);
        same(t, t.getBlockState(at).getDestroyProgress(p, t.getLevel(), pos), 0f, "mining progress with 1 mB left");
        Leylines.drain(t.getLevel(), pos, 1);
        t.assertTrue(t.getBlockState(at).getDestroyProgress(p, t.getLevel(), pos) > 0, "a dry one cannot be mined");
        t.getLevel().explode(null, pos.getX() + 0.5, pos.getY() + 1.5, pos.getZ() + 0.5, 6f, Level.ExplosionInteraction.TNT);
        same(t, t.getBlockState(at).isAir(), true, "a dry one is blown up");
        p.discard();
        t.succeed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void crystalsBreakIntoGems(GameTestHelper t) {
        same(t, gemCounts(t, null, 0), Set.of(1, 2, 3, 4), "gems from a crystal");
        same(t, gemCounts(t, Enchantments.FORTUNE, 3), Set.of(1, 2, 3, 4, 5, 6, 7), "gems with Fortune III");
        List<ItemStack> silk = crystalDrops(t, Enchantments.SILK_TOUCH, 1);
        t.assertTrue(silk.size() == 1 && silk.getFirst().is(MachineContent.CRYSTALLIZED_ARCANA_ITEM.get()) && silk.getFirst().getCount() == 1, "with Silk Touch: " + silk);
        t.succeed();
    }

    private static Set<Integer> gemCounts(GameTestHelper t, ResourceKey<Enchantment> enchantment, int enchantLevel) {
        Set<Integer> counts = new HashSet<>();
        for (int i = 0; i < 1000; i++) {
            List<ItemStack> drops = crystalDrops(t, enchantment, enchantLevel);
            t.assertTrue(drops.size() == 1 && drops.getFirst().is(ModItems.ARCANA_GEM.get()), "drops: " + drops);
            counts.add(drops.getFirst().getCount());
        }
        return counts;
    }

    private static List<ItemStack> crystalDrops(GameTestHelper t, ResourceKey<Enchantment> enchantment, int enchantLevel) {
        ItemStack pickaxe = new ItemStack(Items.IRON_PICKAXE);
        if (enchantment != null) {
            pickaxe.enchant(t.getLevel().registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolderOrThrow(enchantment), enchantLevel);
        }
        return Block.getDrops(MachineContent.CRYSTALLIZED_ARCANA.get().defaultBlockState(), t.getLevel(), t.absolutePos(BlockPos.ZERO), null, null, pickaxe);
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void leylinesGiveNothingByHand(GameTestHelper t) {
        BlockPos at = new BlockPos(2, HIGH, 2);
        leyline(t, at, 1);
        ServerPlayer p = SoulCoreGameTests.player(t);
        p.setPos(t.absoluteVec(Vec3.atCenterOf(at.above())));
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(t.absolutePos(at)), Direction.UP, t.absolutePos(at), false);
        Mana.set(p, 10);
        t.getBlockState(at).useWithoutItem(t.getLevel(), p, hit);
        near(t, Mana.amount(p), 10, "mana after using a leyline");
        same(t, Leylines.left(t.getLevel(), t.absolutePos(at)), FULL, "mB left");
        p.discard();
        t.succeed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS, timeoutTicks = 200)
    public static void extractorNeedsPowerAndALeyline(GameTestHelper t) {
        BlockPos at = new BlockPos(2, HIGH + 3, 2);
        t.setBlock(at, facing(MachineContent.EXTRACTOR.get(), Direction.DOWN));
        Extractor extractor = ((Extractor.Holder) t.getBlockEntity(at)).extractor();
        t.runAfterDelay(21, () -> {
            same(t, extractor.status(), Extractor.Status.NO_LEYLINE, "over nothing");
            leyline(t, new BlockPos(2, HIGH, 2), 2);
            t.runAfterDelay(21, () -> {
                same(t, extractor.status(), Extractor.Status.NO_POWER, "without power");
                same(t, extractor.output().amount(), 0, "mB without power");
                // Touching the core, it also hands over what it extracts.
                SoulCoreBlockEntity core = core(t, at.east(), 1);
                t.runAfterDelay(80, () -> {
                    same(t, extractor.status(), Extractor.Status.WORKING, "with power");
                    int left = Leylines.left(t.getLevel(), t.absolutePos(new BlockPos(2, HIGH, 2)));
                    t.assertTrue(left >= FULL - 250 && left <= FULL - 150, "mB left after three to four seconds: " + left);
                    t.assertTrue(core.tank().getFluidAmount() + extractor.output().amount() > 100, "the core got nothing");
                    t.succeed();
                });
            });
        });
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS, timeoutTicks = 600)
    public static void frenziedMonstersBreakTheExtractor(GameTestHelper t) {
        BlockPos floor = new BlockPos(0, HIGH, 0);
        for (BlockPos p : BlockPos.betweenClosed(floor, floor.offset(6, 0, 6))) t.setBlock(p, Blocks.OBSIDIAN);
        leyline(t, floor.offset(3, 0, 3), 1);
        BlockPos at = floor.offset(3, 1, 3);
        t.setBlock(at, facing(MachineContent.EXTRACTOR.get(), Direction.DOWN));
        core(t, at.above(), 5);
        Extractor extractor = ((Extractor.Holder) t.getBlockEntity(at)).extractor();
        Zombie zombie = t.spawn(EntityType.ZOMBIE, floor.offset(0, 1, 0));
        zombie.setPersistenceRequired();
        zombie.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET));
        t.startSequence()
                .thenWaitUntil(() -> {
                    t.assertTrue(zombie.hasEffect(MachineContent.FRENZY), "the zombie is not in a frenzy");
                    t.assertTrue(zombie.getTarget() != null && zombie.getTarget() == extractor.target(), "it goes for " + zombie.getTarget());
                    t.assertTrue(extractor.health() < 100, "it does not hurt the extractor");
                })
                .thenExecute(() -> {
                    extractor.damage(1000);
                    t.assertBlockPresent(Blocks.AIR, at);
                    t.assertItemEntityPresent(MachineContent.EXTRACTOR_ITEM.get(), at, 2);
                })
                .thenIdle(5)
                .thenExecute(() -> t.assertTrue(extractor.target() == null, "mobs still have something to aim at"))
                .thenSucceed();
    }

    /** As in a geode: the floor lies one block lower than the ledge around it, and the machines are stacked. */
    @GameTest(template = TEMPLATE, templateNamespace = NS, timeoutTicks = 600)
    public static void frenziedMonstersStepDownToTheExtractor(GameTestHelper t) {
        // High above the other extractor, which would draw the zombie too.
        BlockPos floor = new BlockPos(0, HIGH + 100, 0), at = floor.offset(3, 1, 3);
        for (BlockPos p : BlockPos.betweenClosed(floor, floor.offset(6, 1, 6))) {
            if (p.getY() == floor.getY() || Math.max(Math.abs(p.getX() - at.getX()), Math.abs(p.getZ() - at.getZ())) > 1) t.setBlock(p, Blocks.OBSIDIAN);
        }
        leyline(t, at.below(), 1);
        t.setBlock(at, facing(MachineContent.EXTRACTOR.get(), Direction.DOWN));
        core(t, at.above(), 5);
        t.setBlock(at.above(2), Blocks.OBSIDIAN);
        Extractor extractor = ((Extractor.Holder) t.getBlockEntity(at)).extractor();
        Zombie zombie = t.spawn(EntityType.ZOMBIE, floor.offset(0, 2, 3));
        zombie.setPersistenceRequired();
        zombie.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET));
        t.succeedWhen(() -> t.assertTrue(extractor.health() < 100, "the zombie, " + Math.sqrt(zombie.distanceToSqr(t.absoluteVec(at.getBottomCenter()))) + " blocks away, does not hurt the extractor"));
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS, timeoutTicks = 1200)
    public static void frenziedPhantomsAttack(GameTestHelper t) {
        flierAttacks(t, EntityType.PHANTOM, HIGH + 140);
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS, timeoutTicks = 1200)
    public static void frenziedVexesAttack(GameTestHelper t) {
        flierAttacks(t, EntityType.VEX, HIGH + 180);
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS, timeoutTicks = 1200)
    public static void frenziedBlazesAttack(GameTestHelper t) {
        flierAttacks(t, EntityType.BLAZE, HIGH + 220);
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS, timeoutTicks = 1200)
    public static void frenziedGhastsAttack(GameTestHelper t) {
        flierAttacks(t, EntityType.GHAST, HIGH + 260);
    }

    /** Each kind has its own height, too far from the others for their extractors to draw it. */
    private static void flierAttacks(GameTestHelper t, EntityType<? extends Mob> type, int y) {
        BlockPos at = new BlockPos(3, y, 3);
        // Fliers roam far. In a chunk that does not tick they would hang still.
        ChunkPos chunk = new ChunkPos(t.absolutePos(at));
        for (int x = -4; x <= 4; x++) for (int z = -4; z <= 4; z++) t.getLevel().getChunk(chunk.x + x, chunk.z + z);
        for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) t.getLevel().setChunkForced(chunk.x + x, chunk.z + z, true);
        // One block would run dry before the time is up.
        leyline(t, at.below(), 3);
        t.setBlock(at, facing(MachineContent.EXTRACTOR.get(), Direction.DOWN));
        core(t, at.east(), 20);
        Extractor extractor = ((Extractor.Holder) t.getBlockEntity(at)).extractor();
        Mob mob = t.spawn(type, at.offset(-8, 6, 0));
        mob.setPersistenceRequired();
        // Phantoms burn by day.
        mob.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 2000));
        t.startSequence()
                .thenWaitUntil(() -> {
                    t.assertTrue(mob.hasEffect(MachineContent.FRENZY), "it is not in a frenzy");
                    t.assertTrue(extractor.health() < 100, "it does not hurt the extractor from " + mob.position().distanceTo(t.absoluteVec(at.getCenter())) + " blocks away, target " + mob.getTarget());
                })
                .thenExecute(mob::discard)
                .thenSucceed();
    }

    /** Deep in stone with caves and ore in it: closed, hollow, and with room for an extractor under a core. */
    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void buriedLeylinesLieInClosedGeodes(GameTestHelper t) {
        t.assertTrue(t.getLevel().registryAccess().registryOrThrow(Registries.PLACED_FEATURE).containsKey(ScorchedSkills.id("buried_leyline")), "no placed feature");
        int y = HIGH + 75;
        BlockPos from = new BlockPos(-17, y - 7, -17), to = new BlockPos(23, y + 18, 23);
        for (BlockPos p : BlockPos.betweenClosed(from, to)) t.setBlock(p, p.getX() % 7 == 0 ? Blocks.CAVE_AIR : p.getZ() % 5 == 0 ? Blocks.DIAMOND_ORE : Blocks.STONE);
        for (BlockPos p : BlockPos.betweenClosed(from.atY(y + 18), to)) t.setBlock(p, Blocks.STONE);
        BlockPos middle = new BlockPos(3, y, 3);
        t.assertTrue(MachineContent.BURIED_LEYLINE_FEATURE.get().place(NoneFeatureConfiguration.INSTANCE, t.getLevel(),
                t.getLevel().getChunkSource().getGenerator(), t.getLevel().getRandom(), t.absolutePos(middle)), "nothing was placed");
        same(t, t.getBlockState(middle).is(MachineContent.LEYLINE.get()), true, "a leyline in the middle");
        // Everything that can be reached from inside without digging.
        Set<BlockPos> inside = new HashSet<>();
        Deque<BlockPos> open = new ArrayDeque<>(List.of(middle.above(2)));
        int leylines = 0, clusters = 0;
        while (!open.isEmpty()) {
            BlockPos p = open.poll();
            if (!inside.add(p)) continue;
            t.assertTrue(inside.size() < 3000, "the geode is open");
            BlockState state = t.getBlockState(p);
            if (state.getBlock() instanceof AmethystClusterBlock) {
                clusters++;
                t.assertTrue(state.canSurvive(t.getLevel(), t.absolutePos(p)), "amethyst grows on nothing");
            }
            for (Direction d : Direction.values()) {
                BlockState next = t.getBlockState(p.relative(d));
                if (!next.blocksMotion() || next.getBlock() instanceof AmethystClusterBlock) open.add(p.relative(d));
                else t.assertTrue(next.is(MachineContent.LEYLINE.get()) || next.is(MachineContent.CRYSTALLIZED_ARCANA.get()) || next.is(Blocks.AMETHYST_BLOCK), "in the wall: " + next);
            }
        }
        for (BlockPos p : BlockPos.betweenClosed(from, to)) {
            if (!t.getBlockState(p).is(MachineContent.LEYLINE.get())) continue;
            leylines++;
            for (int up = 1; up <= 3; up++) t.assertTrue(!t.getBlockState(p.above(up)).isSolidRender(t.getLevel(), t.absolutePos(p.above(up))), "no room above the leyline");
        }
        t.assertTrue(leylines >= 13 && leylines <= 23, "blocks in the leyline: " + leylines);
        t.assertTrue(clusters > 10, "amethyst: " + clusters);
        same(t, Leylines.left(t.getLevel(), t.absolutePos(middle)), FULL, "mB in the leyline, all of it connected");
        for (BlockPos p : BlockPos.betweenClosed(from, to)) t.getLevel().setBlock(t.absolutePos(p), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        t.succeed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void leylinesLieInGeodes(GameTestHelper t) {
        var registries = t.getLevel().registryAccess();
        t.assertTrue(registries.registryOrThrow(Registries.PLACED_FEATURE).containsKey(ScorchedSkills.id("arcane_leyline")), "no placed feature");
        // The floor reaches over the tests around this one, so it goes above them.
        placeLeyline(t, HIGH + 30, Blocks.GRASS_BLOCK);
        placeLeyline(t, HIGH + 50, Blocks.PACKED_ICE);
        t.succeed();
    }

    private static void placeLeyline(GameTestHelper t, int y, Block ground) {
        BlockPos floor = new BlockPos(-18, y, -18), end = floor.offset(42, 0, 42);
        for (BlockPos p : BlockPos.betweenClosed(floor, end)) t.setBlock(p, ground);
        boolean placed = MachineContent.LEYLINE_FEATURE.get().place(NoneFeatureConfiguration.INSTANCE, t.getLevel(),
                t.getLevel().getChunkSource().getGenerator(), t.getLevel().getRandom(), t.absolutePos(new BlockPos(3, y + 1, 3)));
        t.assertTrue(placed, "nothing was placed");
        List<Block> shell = List.of(MachineContent.LEYLINE.get(), MachineContent.CRYSTALLIZED_ARCANA.get(), Blocks.AMETHYST_BLOCK);
        int blocks = 0, crystals = 0, clusters = 0;
        BlockPos any = null;
        for (BlockPos p : BlockPos.betweenClosed(floor.below(4), end.above(4))) {
            BlockState state = t.getBlockState(p);
            if (state.is(MachineContent.CRYSTALLIZED_ARCANA.get())) crystals++;
            if (state.is(Blocks.AMETHYST_CLUSTER) || state.is(Blocks.LARGE_AMETHYST_BUD) || state.is(Blocks.MEDIUM_AMETHYST_BUD)) {
                clusters++;
                t.assertTrue(state.canSurvive(t.getLevel(), t.absolutePos(p)), "amethyst grows on nothing");
            }
            if (!state.is(MachineContent.LEYLINE.get())) continue;
            blocks++;
            any = p.immutable();
            same(t, p.getY(), y - 1, "height of the leyline");
            t.assertTrue(t.getBlockState(p.above()).isAir() && t.getBlockState(p.above(2)).isAir(), "something lies on the leyline");
            for (BlockPos next : BlockPos.betweenClosed(p.offset(-1, 0, -1), p.offset(1, 0, 1))) {
                t.assertTrue(shell.contains(t.getBlockState(next).getBlock()), "next to the leyline: " + t.getBlockState(next));
            }
            t.assertTrue(shell.contains(t.getBlockState(p.below()).getBlock()), "under the leyline: " + t.getBlockState(p.below()));
        }
        t.assertTrue(blocks >= 12 && blocks <= 27, "blocks in the leyline: " + blocks);
        t.assertTrue(crystals > blocks * 3, "crystals: " + crystals);
        t.assertTrue(clusters > 5, "amethyst clusters and buds: " + clusters);
        same(t, Leylines.left(t.getLevel(), t.absolutePos(any)), FULL, "mB in the leyline, all of it connected");
        for (BlockPos p : BlockPos.betweenClosed(floor.below(4), end.above(4))) if (!t.getBlockState(p).isAir()) t.setBlock(p, Blocks.AIR);
    }

    /** High up, so that the leylines of other tests are farther away. */
    @GameTest(template = TEMPLATE, templateNamespace = NS, timeoutTicks = 200)
    public static void compassPointsToTheNearestFullLeyline(GameTestHelper t) {
        BlockPos at = new BlockPos(3, HIGH + 290, 3), east = at.offset(3, -1, 0), west = at.offset(-5, -1, 0);
        t.setBlock(at, MachineContent.LEYLINE_COMPASS.get());
        t.setBlock(east, MachineContent.LEYLINE.get());
        leyline(t, west.west(), 2);
        LeylineCompassBlockEntity compass = t.getBlockEntity(at);
        t.runAfterDelay(30, () -> {
            same(t, compass.target(), t.absolutePos(east), "the nearest leyline");
            same(t, t.getLevel().getSignal(t.absolutePos(at), Direction.WEST), 15, "signal on the east side");
            same(t, t.getLevel().getSignal(t.absolutePos(at), Direction.EAST), 0, "signal on the west side");
            same(t, t.getLevel().getSignal(t.absolutePos(at), Direction.UP), 0, "signal below");
            same(t, Leylines.drain(t.getLevel(), t.absolutePos(east), 1), 1, "mB taken");
            t.runAfterDelay(30, () -> {
                same(t, compass.target() != null && compass.target().distManhattan(t.absolutePos(west)) <= 1, true, "it moves on to the full one, not " + compass.target());
                same(t, t.getLevel().getSignal(t.absolutePos(at), Direction.EAST), 15, "signal on the west side");
                // Tapping one end counts for the whole leyline.
                Leylines.drain(t.getLevel(), t.absolutePos(west), 1);
                t.runAfterDelay(30, () -> {
                    same(t, compass.target() == null || compass.target().distManhattan(t.absolutePos(at)) > 10, true, "tapped leylines are gone, but it points to " + compass.target());
                    t.setBlock(east, Blocks.AIR);
                    t.setBlock(west, Blocks.AIR);
                    t.setBlock(west.west(), Blocks.AIR);
                    t.succeed();
                });
            });
        });
    }

    /** Two leylines in one chunk: it points to the closer one, whichever was noticed first. */
    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void compassKnowsEveryLeylineOfAChunk(GameTestHelper t) {
        BlockPos corner = t.absolutePos(new BlockPos(3, HIGH + 312, 3));
        BlockPos a = new ChunkPos(corner).getBlockAt(1, corner.getY(), 8), b = a.offset(12, 0, 0);
        for (BlockPos p : List.of(a, b)) t.getLevel().setBlockAndUpdate(p, MachineContent.LEYLINE.get().defaultBlockState());
        t.runAfterDelay(5, () -> {
            for (BlockPos p : List.of(a, b)) same(t, LeylineIndex.nearestFull(t.getLevel(), Vec3.atCenterOf(p.above())), p, "the closer leyline");
            for (BlockPos p : List.of(a, b)) t.getLevel().setBlockAndUpdate(p, Blocks.AIR.defaultBlockState());
            t.succeed();
        });
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void compassNeedleTurnsToTheHeading(GameTestHelper t) {
        // As its renderer does: the needle points north on a dial that looks up, turns, and the dial is turned to its side.
        for (Direction facing : Direction.values()) {
            for (Direction heading : Direction.values()) {
                if (heading.getAxis() == facing.getAxis()) continue;
                Vector3f needle = new Vector3f(0, 0, -1).rotateY(LeylineCompassBlockEntity.angle(facing, Vec3.atLowerCornerOf(heading.getNormal())));
                facing.getRotation().transform(needle);
                t.assertTrue(needle.distance(heading.step()) < 0.01, "facing " + facing + ", heading " + heading + ": " + needle);
            }
        }
        t.succeed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void machineRecipesLoad(GameTestHelper t) {
        for (String name : List.of("arcana_pipe", "soul_collector", "arcana_extractor", "leyline_compass")) {
            t.assertTrue(t.getLevel().getRecipeManager().byKey(ScorchedSkills.id(name)).isPresent(), "no recipe " + name);
        }
        for (String name : List.of("soul_iron_ingot", "focus_lens", "arcana_coil", "regulator", "soul_iron_casing", "warplate", "warplate_stairs", "warplate_slab",
                "conduit_plate", "arcana_glass", "soul_iron_panel", "soul_iron_stairs", "soul_iron_slab", "soul_iron_grate", "soul_iron_lamp",
                "soul_core_mark_2", "soul_core_mark_3")) {
            t.assertTrue(t.getLevel().getRecipeManager().byKey(ScorchedSkills.id(name)).isPresent(), "no recipe " + name);
        }
        for (String name : List.of("arcana_dyno", "arcana_combuster", "superheat_upgrade", "compacting/arcana_gem", "mixing/liquid_arcana", "mixing/liquid_arcana_from_crystal", "mixing/soul_iron_ingot")) {
            same(t, t.getLevel().getRecipeManager().byKey(ScorchedSkills.id(name)).isPresent(), MachineContent.CREATE, "recipe with Create only: " + name);
        }
        t.succeed();
    }

    private static int pylons(GameTestHelper t, BlockPos collector) {
        int n = 0;
        for (BlockPos p : BlockPos.betweenClosed(collector.offset(-2, 0, -2), collector.offset(2, 1, 2))) if (t.getBlockState(p).is(MachineContent.PYLON)) n++;
        return n;
    }

    private static int death(GameTestHelper t, SoulCollectorBlockEntity collector, BlockPos where) {
        int before = collector.output().amount();
        t.spawn(EntityType.ZOMBIE, where).hurt(t.getLevel().damageSources().genericKill(), 1000);
        return collector.output().amount() - before;
    }

    /** They double its reach while all four stand, and are what they were before when one of them or the Collector is gone. */
    @GameTest(template = TEMPLATE, templateNamespace = NS, timeoutTicks = 400)
    public static void pylonsWidenACollectorsReach(GameTestHelper t) {
        VehicleGameTests.onSite(t, floor -> {
            BlockPos at = floor.offset(3, 3, 3), lamp = at.offset(2, 1, -2), center = t.absolutePos(at);
            t.setBlock(at, MachineContent.SOUL_COLLECTOR.get());
            SoulCollectorBlockEntity collector = t.getBlockEntity(at);
            PylonBlock.plan(center).forEach((pos, block) -> {
                if (!pos.equals(t.absolutePos(lamp))) t.getLevel().setBlockAndUpdate(pos, block.defaultBlockState());
            });
            t.runAfterDelay(15, () -> {
                same(t, pylons(t, at), 0, "blocks of pylons before the last lamp");
                same(t, collector.describe().size(), 2, "lines about it while a lamp is missing");
                same(t, death(t, collector, at.above(12)), 0, "mB from a death 12 blocks away without pylons");
                t.setBlock(lamp, MagitekContent.SOUL_IRON_LAMP.get());
            });
            t.runAfterDelay(30, () -> {
                same(t, pylons(t, at), 8, "blocks of pylons");
                PylonBlock.plan(center).keySet().forEach(pos -> {
                    BlockState part = t.getLevel().getBlockState(pos);
                    same(t, PylonBlock.collector(part, pos), center, "the Collector of a pylon");
                    BlockPos offset = pos.subtract(center);
                    for (Rotation r : Rotation.values()) same(t, PylonBlock.collector(part.rotate(r), offset.rotate(r)), BlockPos.ZERO, "the Collector after " + r);
                    same(t, PylonBlock.collector(part.mirror(Mirror.LEFT_RIGHT), new BlockPos(offset.getX(), offset.getY(), -offset.getZ())), BlockPos.ZERO, "the Collector in a mirror");
                    same(t, PylonBlock.collector(part.mirror(Mirror.FRONT_BACK), new BlockPos(-offset.getX(), offset.getY(), offset.getZ())), BlockPos.ZERO, "the Collector in a mirror");
                });
                same(t, death(t, collector, at.above(12)), 40, "mB from a death 12 blocks away");
                same(t, death(t, collector, at.above(18)), 0, "mB from a death 18 blocks away");
                t.getLevel().destroyBlock(t.absolutePos(lamp), true);
            });
            t.runAfterDelay(45, () -> {
                t.assertItemEntityPresent(MagitekContent.SOUL_IRON_LAMP.asItem(), lamp, 3);
                same(t, pylons(t, at), 0, "blocks of pylons without one lamp");
                same(t, t.getBlockState(at).getValue(SoulCollectorBlock.FORMED), false, "still has pylons");
                t.assertBlockPresent(MagitekContent.SOUL_IRON_CASING.get(), lamp.below());
                same(t, death(t, collector, at.above(12)), 0, "mB from a death 12 blocks away after that");
                t.setBlock(lamp, MagitekContent.SOUL_IRON_LAMP.get());
            });
            t.runAfterDelay(60, () -> {
                same(t, pylons(t, at), 8, "blocks of pylons once the lamp is back");
                t.getLevel().destroyBlock(center, false);
            });
            t.runAfterDelay(65, () -> {
                same(t, pylons(t, at), 0, "blocks of pylons without their Collector");
                t.assertBlockPresent(MagitekContent.SOUL_IRON_LAMP.get(), lamp);
                t.succeed();
            });
        });
    }

    /** An Extractor with all the blocks of its frame around it, which join within half a second. */
    static Extractor rig(GameTestHelper t, BlockPos at, Direction facing) {
        t.setBlock(at, facing(MachineContent.EXTRACTOR.get(), facing));
        RigShape.forEach(t.absolutePos(at), facing, (pos, part) -> t.getLevel().setBlockAndUpdate(pos, RigPartBlock.original(part).defaultBlockState()));
        return ((Extractor.Holder) t.getBlockEntity(at)).extractor();
    }

    private static int parts(GameTestHelper t, BlockPos at) {
        int n = 0;
        for (BlockPos p : BlockPos.betweenClosed(at.offset(-1, -1, -1), at.offset(1, 1, 1))) if (t.getBlockState(p).is(MachineContent.RIG_PART)) n++;
        return n;
    }

    /** In every direction, and each part knows where its Extractor is, also after the whole rig was turned or mirrored. */
    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void framesTurnExtractorsIntoRigs(GameTestHelper t) {
        for (Direction facing : Direction.values()) rig(t, new BlockPos(2, HIGH + 5 * facing.ordinal(), 2), facing);
        t.runAfterDelay(15, () -> {
            for (Direction facing : Direction.values()) {
                BlockPos at = new BlockPos(2, HIGH + 5 * facing.ordinal(), 2), middle = t.absolutePos(at);
                same(t, t.getBlockState(at).getValue(Extractor.FORMED), true, "a rig facing " + facing);
                same(t, parts(t, at), RigShape.BLOCKS, "parts around one facing " + facing);
                t.assertBlockPresent(Blocks.AIR, at.relative(facing));
                t.assertBlockPresent(Blocks.AIR, at.relative(facing.getOpposite()));
                RigShape.forEach(middle, facing, (pos, part) -> {
                    same(t, RigPartBlock.middle(part, pos), middle, "the Extractor of a part");
                    t.assertTrue(!part.getShape(t.getLevel(), pos).isEmpty(), "a part has no shape: " + part);
                    BlockPos offset = pos.subtract(middle);
                    for (Rotation r : Rotation.values()) same(t, RigPartBlock.middle(part.rotate(r), offset.rotate(r)), BlockPos.ZERO, "the Extractor after " + r);
                    same(t, RigPartBlock.middle(part.mirror(Mirror.LEFT_RIGHT), new BlockPos(offset.getX(), offset.getY(), -offset.getZ())), BlockPos.ZERO, "the Extractor in a mirror");
                    same(t, RigPartBlock.middle(part.mirror(Mirror.FRONT_BACK), new BlockPos(-offset.getX(), offset.getY(), offset.getZ())), BlockPos.ZERO, "the Extractor in a mirror");
                });
            }
            t.succeed();
        });
    }

    /** A rig next to a plain Extractor, each on a leyline and a core of its own. The rig gets its power through its frame. */
    @GameTest(template = TEMPLATE, templateNamespace = NS, timeoutTicks = 400)
    public static void rigsWorkLikeFourExtractors(GameTestHelper t) {
        VehicleGameTests.onSite(t, floor -> compareRig(t, floor.offset(2, 20, 2), floor.offset(2, 3, 2)));
    }

    private static void compareRig(GameTestHelper t, BlockPos one, BlockPos four) {
        BlockPos oneLeyline = one.below(2), fourLeyline = four.below(2);
        t.setBlock(one, facing(MachineContent.EXTRACTOR.get(), Direction.DOWN));
        Extractor rig = rig(t, four, Direction.DOWN);
        t.runAfterDelay(15, () -> {
            leyline(t, oneLeyline, 1);
            leyline(t, fourLeyline, 1);
            core(t, one.above(), 2);
            SoulCoreBlockEntity core = core(t, four.offset(2, 1, 1), 2);
            t.runAfterDelay(100, () -> {
                same(t, rig.status(), Extractor.Status.WORKING, "the rig");
                int plain = FULL - Leylines.left(t.getLevel(), t.absolutePos(oneLeyline)), much = FULL - Leylines.left(t.getLevel(), t.absolutePos(fourLeyline));
                t.assertTrue(plain >= 200 && Math.abs(much - 4 * plain) <= 200, "mB drawn by one and by a rig: " + plain + " and " + much);
                t.assertTrue(core.tank().getFluidAmount() > 0, "the core at its corner got no liquid");
                same(t, t.getBlockState(four.east()).getValue(RigPartBlock.LIT), true, "the frame glows");
                near(t, rig.maxHealth(), 400, "its health");
                same(t, rig.tankCapacity(), 32_000, "its tank");
                t.succeed();
            });
        });
    }

    /** Without one of its blocks it is a plain Extractor again, and every block is what it was. */
    @GameTest(template = TEMPLATE, templateNamespace = NS, timeoutTicks = 100)
    public static void rigsComeApart(GameTestHelper t) {
        BlockPos at = new BlockPos(2, HIGH + 3, 2), other = at.above(8), corner = at.offset(1, 1, 1);
        Extractor rig = rig(t, at, Direction.DOWN);
        rig(t, other, Direction.EAST);
        t.runAfterDelay(15, () -> {
            rig.damage(200);
            near(t, rig.health(), 200, "health of a rig after a blow");
            t.getLevel().destroyBlock(t.absolutePos(corner), true);
            t.getLevel().destroyBlock(t.absolutePos(other), true);
            t.runAfterDelay(15, () -> {
                t.assertItemEntityPresent(MagitekContent.SOUL_IRON_CASING.asItem(), corner, 2);
                same(t, t.getBlockState(at).getValue(Extractor.FORMED), false, "still a rig");
                near(t, rig.health(), 50, "health of the Extractor that is left");
                same(t, parts(t, at) + parts(t, other), 0, "parts left");
                t.assertBlockPresent(MagitekContent.SOUL_IRON_GRATE.get(), at.east());
                t.assertBlockPresent(MagitekContent.SOUL_IRON_CASING.get(), at.offset(-1, 1, 1));
                // The missing block makes it whole again.
                t.setBlock(corner, MagitekContent.SOUL_IRON_CASING.get());
                t.runAfterDelay(15, () -> {
                    same(t, t.getBlockState(at).getValue(Extractor.FORMED), true, "a rig again");
                    near(t, rig.health(), 200, "health of the rig after that");
                    t.succeed();
                });
            });
        });
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS, timeoutTicks = 400)
    public static void frenziedMonstersAttackRigs(GameTestHelper t) {
        VehicleGameTests.onSite(t, floor -> attackRig(t, floor));
    }

    private static void attackRig(GameTestHelper t, BlockPos floor) {
        for (BlockPos p : BlockPos.betweenClosed(floor, floor.offset(8, 0, 8))) t.setBlock(p, Blocks.OBSIDIAN);
        BlockPos at = floor.offset(4, 2, 4);
        leyline(t, at.below(2), 1);
        Extractor rig = rig(t, at, Direction.DOWN);
        core(t, at.above(), 5);
        Zombie zombie = t.spawn(EntityType.ZOMBIE, floor.offset(0, 1, 0));
        zombie.setPersistenceRequired();
        zombie.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET));
        t.succeedWhen(() -> {
            t.assertTrue(rig.isRig(), "not a rig");
            t.assertTrue(rig.health() < 400, "the zombie, at " + t.relativeVec(zombie.position()) + ", does not hurt the rig");
        });
    }
}
