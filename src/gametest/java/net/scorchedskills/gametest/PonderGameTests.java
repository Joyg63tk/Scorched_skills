package net.scorchedskills.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.scorchedskills.ScorchedSkills;
import net.scorchedskills.fuel.FuelContent;
import net.scorchedskills.fuel.RefineryPartBlock;
import net.scorchedskills.fuel.RefineryShape;
import net.scorchedskills.machine.MachineContent;
import net.scorchedskills.machine.PylonBlock;
import net.scorchedskills.machine.RigPartBlock;
import net.scorchedskills.machine.RigShape;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Checks the structures that the ponder scenes start from. The scenes themselves need a client: gradlew runPonderDemo */
@GameTestHolder(ScorchedSkills.MODID)
@PrefixGameTestTemplate(false)
public final class PonderGameTests {
    private static final String TEMPLATE = "igloo/top";
    private static final String NS = "minecraft";
    private static final List<String> SCENES = List.of("soul_core", "soul_core_vehicle", "arcana_pipe", "arcana_dyno", "dyno_turbine", "arcana_combuster", "combuster_bed",
            "soul_collector", "collector_pylons", "arcana_extractor", "extractor_rig", "leyline_compass", "arcana_refiner", "arcanojet_refinery", "lift_keel", "hover_skid",
            "barrier_projector", "interceptor", "veil_projector", "fire_control", "soul_repeater", "arcana_lance", "gravity_mortar");

    private static CompoundTag structure(String name) {
        try (InputStream in = ScorchedSkills.class.getResourceAsStream("/assets/scorched_skills/ponder/" + name + ".nbt")) {
            return NbtIo.readCompressed(in, NbtAccounter.unlimitedHeap());
        } catch (Exception e) {
            throw new IllegalStateException("cannot read ponder structure " + name, e);
        }
    }

    static Map<BlockPos, BlockState> blocks(String name) {
        CompoundTag structure = structure(name);
        ListTag palette = structure.getList("palette", Tag.TAG_COMPOUND);
        Map<BlockPos, BlockState> blocks = new HashMap<>();
        for (Tag t : structure.getList("blocks", Tag.TAG_COMPOUND)) {
            ListTag pos = ((CompoundTag) t).getList("pos", Tag.TAG_INT);
            blocks.put(new BlockPos(pos.getInt(0), pos.getInt(1), pos.getInt(2)),
                    NbtUtils.readBlockState(BuiltInRegistries.BLOCK.asLookup(), palette.getCompound(((CompoundTag) t).getInt("state"))));
        }
        return blocks;
    }

    /** A block or property that was renamed would only leave a hole in a scene, or a machine in the wrong state. */
    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void ponderStructuresUseRealBlocks(GameTestHelper t) {
        List<String> problems = new ArrayList<>();
        for (String scene : SCENES) {
            for (Tag entry : structure(scene).getList("palette", Tag.TAG_COMPOUND)) {
                CompoundTag state = (CompoundTag) entry;
                ResourceLocation id = ResourceLocation.parse(state.getString("Name"));
                if (!BuiltInRegistries.BLOCK.containsKey(id)) {
                    // Create's own blocks, and those of ours that need it.
                    if (MachineContent.CREATE) problems.add(scene + ": no block " + id);
                    continue;
                }
                Block block = BuiltInRegistries.BLOCK.get(id);
                CompoundTag properties = state.getCompound("Properties");
                for (String key : properties.getAllKeys()) {
                    var property = block.getStateDefinition().getProperty(key);
                    if (property == null || property.getValue(properties.getString(key)).isEmpty()) problems.add(scene + ": " + id + " has no " + key + "=" + properties.getString(key));
                }
            }
        }
        t.assertTrue(problems.isEmpty(), String.join("; ", problems));
        t.succeed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void ponderedMultiblocksAreRight(GameTestHelper t) {
        List<String> problems = new ArrayList<>();
        Map<BlockPos, BlockState> rig = blocks("extractor_rig"), refinery = blocks("arcanojet_refinery");
        BlockPos extractor = new BlockPos(3, 4, 3), middle = new BlockPos(3, 1, 3);
        check(problems, rig, extractor, MachineContent.EXTRACTOR.get());
        RigShape.forEach(extractor, Direction.DOWN, (pos, part) -> check(problems, rig, pos, RigPartBlock.original(part)));
        check(problems, refinery, middle, FuelContent.REFINERY.get());
        RefineryShape.forEach(middle, (pos, part) -> check(problems, refinery, pos, RefineryPartBlock.original(part)));
        Map<BlockPos, BlockState> pylons = blocks("collector_pylons");
        BlockPos collector = new BlockPos(3, 1, 3);
        check(problems, pylons, collector, MachineContent.SOUL_COLLECTOR.get());
        PylonBlock.plan(collector).forEach((pos, wanted) -> check(problems, pylons, pos, wanted));
        t.assertTrue(problems.isEmpty(), String.join("; ", problems));
        t.succeed();
    }

    private static void check(List<String> problems, Map<BlockPos, BlockState> blocks, BlockPos pos, Block wanted) {
        BlockState there = blocks.get(pos);
        if (there == null || !there.is(wanted)) problems.add(wanted + " should be at " + pos.toShortString() + ", there is " + there);
    }
}
