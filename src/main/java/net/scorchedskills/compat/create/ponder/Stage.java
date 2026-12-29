package net.scorchedskills.compat.create.ponder;

import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.element.ElementLink;
import net.createmod.ponder.api.element.EntityElement;
import net.createmod.ponder.api.element.WorldSectionElement;
import net.createmod.ponder.api.level.PonderLevel;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.createmod.ponder.foundation.PonderScene;
import net.createmod.ponder.foundation.instruction.TickingInstruction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.scorchedskills.arcana.ArcanaParticles;

/** What the scenes have in common. Nothing in a ponder world connects, lights up or joins by itself, so scenes set all of that. */
final class Stage {
    /** Ticks between a text and the next one. */
    private static final int PAUSE = 12;
    /** One in so many ticks for the motes of each block. More than in the world, where they are easy to miss. */
    private static final int MOTES = 8;

    final CreateSceneBuilder scene;
    final SceneBuildingUtil util;

    Stage(SceneBuilder builder, SceneBuildingUtil util, String id, String title, int size) {
        scene = new CreateSceneBuilder(builder);
        this.util = util;
        scene.title(id, title);
        scene.configureBasePlate(0, 0, size);
        scene.showBasePlate();
        scene.idle(10);
    }

    BlockPos at(int x, int y, int z) {
        return util.grid().at(x, y, z);
    }

    Selection only(BlockPos pos) {
        return util.select().position(pos);
    }

    void show(Selection what, Direction towards) {
        scene.world().showSection(what, towards);
        scene.idle(8);
    }

    void show(BlockPos pos) {
        show(only(pos), Direction.DOWN);
    }

    /** Shows a text that points at a place, and waits until it was read. */
    void say(int ticks, Vec3 at, String text) {
        scene.overlay().showText(ticks).text(text).pointAt(at).placeNearTarget().attachKeyFrame();
        scene.idle(ticks + PAUSE);
    }

    /** With an outline around what it is about. */
    void say(int ticks, Selection what, PonderPalette color, Vec3 at, String text) {
        scene.overlay().showOutlineWithText(what, ticks).colored(color).text(text).pointAt(at).placeNearTarget().attachKeyFrame();
        scene.idle(ticks + PAUSE);
    }

    void click(Vec3 at, Pointing from, ItemLike with, int ticks) {
        scene.overlay().showControls(at, from, ticks).rightClick().withItem(new ItemStack(with));
        scene.idle(7);
    }

    static ItemLike create(String item) {
        return BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("create", item));
    }

    /** An item in hand, without a click. */
    void hold(Vec3 at, ItemLike item, int ticks) {
        scene.overlay().showControls(at, Pointing.DOWN, ticks).withItem(new ItemStack(item));
        scene.idle(7);
    }

    void lit(Selection what, boolean on) {
        scene.world().modifyBlocks(what, state -> lit(state, on), false);
    }

    static BlockState lit(BlockState state, boolean on) {
        return state.hasProperty(BlockStateProperties.LIT) ? state.setValue(BlockStateProperties.LIT, on) : state;
    }

    void lever(BlockPos pos) {
        lever(pos, 0);
    }

    /** On a section that was raised by so many blocks. */
    void lever(BlockPos pos, int raised) {
        scene.world().toggleRedstonePower(only(pos));
        scene.effects().indicateRedstone(pos.above(raised));
    }

    /** Minecraft gives blocks their motes around the player only, so this does it for a scene. It does not hold the scene up. */
    void motes(Selection from, int ticks) {
        scene.addInstruction(new TickingInstruction(false, ticks) {
            @Override
            public void tick(PonderScene scene) {
                super.tick(scene);
                PonderLevel level = scene.getWorld();
                from.forEach(pos -> {
                    if (level.random.nextInt(MOTES) != 0) return;
                    BlockState state = level.getBlockState(pos);
                    state.getBlock().animateTick(state, level, pos.immutable(), level.random);
                });
            }
        });
    }

    /** The same for a section that moves, whose blocks are not where the scene's world has them. */
    void motes(ElementLink<WorldSectionElement> section, Selection from, int ticks) {
        scene.addInstruction(new TickingInstruction(false, ticks) {
            @Override
            public void tick(PonderScene scene) {
                super.tick(scene);
                PonderLevel level = scene.getWorld();
                Vec3 moved = scene.resolve(section).getAnimatedOffset();
                from.forEach(pos -> {
                    if (level.random.nextInt(MOTES) != 0 || !level.getBlockState(pos).getOptionalValue(BlockStateProperties.LIT).orElse(false)) return;
                    Vec3 at = Vec3.atCenterOf(pos).add(moved).offsetRandom(level.random, 1.3f);
                    ArcanaParticles.mote(level, at.x, at.y, at.z, 0, 0.02, 0);
                });
            }
        });
    }

    void puff(Vec3 at, ParticleOptions particle, Vec3 motion, float each, int ticks) {
        scene.effects().emitParticles(at, scene.effects().simpleParticleEmitter(particle, motion), each, ticks);
    }

    /** Fills a tank bit by bit while the scene goes on. */
    void fill(BlockPos tank, Fluid fluid, int each, int times) {
        for (int i = 0; i < times; i++) {
            scene.world().modifyBlockEntity(tank, FluidTankBlockEntity.class,
                    be -> be.getTankInventory().fill(new FluidStack(fluid, each), IFluidHandler.FluidAction.EXECUTE));
            scene.idle(5);
        }
    }

    /** Stands still and looks the given way, in degrees. */
    ElementLink<EntityElement> mob(EntityType<? extends LivingEntity> type, Vec3 at, float yaw) {
        return scene.world().createEntity(level -> {
            LivingEntity mob = type.create(level);
            mob.setPos(at);
            mob.xo = mob.xOld = at.x;
            mob.yo = mob.yOld = at.y;
            mob.zo = mob.zOld = at.z;
            mob.setYRot(yaw);
            mob.yRotO = mob.yBodyRot = mob.yBodyRotO = mob.yHeadRot = mob.yHeadRotO = yaw;
            return mob;
        });
    }

    /** Moves an entity in a straight line and waits until it is there. */
    void fly(ElementLink<EntityElement> entity, Vec3 from, Vec3 to, int ticks) {
        for (int i = 1; i <= ticks; i++) {
            Vec3 at = from.lerp(to, (double) i / ticks);
            scene.world().modifyEntity(entity, e -> e.setPos(at));
            scene.idle(1);
        }
    }

    /** Something that was shot. It only moves with fly. */
    ElementLink<EntityElement> shot(EntityType<?> type, Vec3 at) {
        return scene.world().createEntity(level -> {
            Entity shot = type.create(level);
            shot.setPos(at);
            shot.setNoGravity(true);
            return shot;
        });
    }

    void remove(ElementLink<EntityElement> entity) {
        scene.world().modifyEntity(entity, Entity::discard);
    }

    void end() {
        scene.markAsFinished();
    }
}
