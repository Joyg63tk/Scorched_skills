package net.scorchedskills.gametest;

import com.mojang.authlib.GameProfile;
import net.minecraft.network.Connection;
import net.minecraft.network.PacketSendListener;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.level.GameType;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.scorchedskills.ScorchedSkills;
import net.scorchedskills.core.SoulCoreBlockEntity;
import net.scorchedskills.core.SoulCoreContent;
import net.scorchedskills.core.Vehicles;
import net.scorchedskills.defense.BarrierBlock;
import net.scorchedskills.defense.BarrierBlockEntity;
import net.scorchedskills.defense.DefenseContent;
import net.scorchedskills.machine.ArcanaPort;
import net.scorchedskills.machine.MachineContent;
import net.scorchedskills.machine.DeviceBlockEntity.Status;
import net.scorchedskills.machine.PowerPriority;
import net.scorchedskills.player.PlayerSkills;
import net.scorchedskills.weapon.Crew;
import net.scorchedskills.weapon.FireControlBlock;
import net.scorchedskills.weapon.GunnerSeat;
import net.scorchedskills.weapon.LanceBlock;
import net.scorchedskills.weapon.LanceBlockEntity;
import net.scorchedskills.weapon.MortarBlock;
import net.scorchedskills.weapon.MortarBlockEntity;
import net.scorchedskills.weapon.MortarShell;
import net.scorchedskills.weapon.RepeaterBlock;
import net.scorchedskills.weapon.RepeaterBlockEntity;
import net.scorchedskills.weapon.WeaponContent;

import org.jetbrains.annotations.Nullable;
import java.util.List;
import java.util.UUID;

import static net.scorchedskills.gametest.MachineGameTests.core;
import static net.scorchedskills.gametest.SoulCoreGameTests.near;
import static net.scorchedskills.gametest.SoulCoreGameTests.same;

/** Soul Repeaters, Arcana Lances, Gravity Mortars and the Fire Control. The test on a vehicle skips itself without Sable. */
@GameTestHolder(ScorchedSkills.MODID)
@PrefixGameTestTemplate(false)
public final class WeaponGameTests {
    private static final String TEMPLATE = "igloo/top";
    private static final String NS = "minecraft";
    private static final float HEALTH = 200;

    /** Stands in the air and takes a lot. */
    private static <T extends Mob> T target(GameTestHelper t, EntityType<T> type, Vec3 feet) {
        T mob = type.create(t.getLevel());
        mob.setPos(feet);
        mob.setNoAi(true);
        mob.setNoGravity(true);
        mob.setPersistenceRequired();
        mob.getAttribute(Attributes.MAX_HEALTH).setBaseValue(HEALTH);
        mob.setHealth(HEALTH);
        // Undead burn at noon.
        mob.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET));
        t.getLevel().addFreshEntity(mob);
        return mob;
    }

    private static float lost(LivingEntity mob) {
        return HEALTH - mob.getHealth();
    }

    private static Vec3 at(GameTestHelper t, BlockPos relative) {
        return Vec3.atBottomCenterOf(t.absolutePos(relative));
    }

    /** Looks south. */
    private static BlockPos repeater(GameTestHelper t, BlockPos at) {
        t.setBlock(at, WeaponContent.REPEATER.get().defaultBlockState().setValue(RepeaterBlock.FRONT, Direction.SOUTH));
        return at;
    }

    private static void lance(GameTestHelper t, BlockPos muzzle) {
        for (int i = 0; i < LanceBlockEntity.LENGTH; i++) t.setBlock(muzzle.north(i), WeaponContent.LANCE.get().defaultBlockState().setValue(LanceBlock.FACING, Direction.SOUTH));
    }

    /** A player who can sit down, which NeoForge's fake players never do. Nothing is sent to them. */
    private static ServerPlayer gunner(GameTestHelper t) {
        GameProfile profile = new GameProfile(UUID.randomUUID(), "gunner");
        ServerPlayer p = new ServerPlayer(t.getLevel().getServer(), t.getLevel(), profile, ClientInformation.createDefault());
        p.setGameMode(GameType.SURVIVAL);
        p.connection = new ServerGamePacketListenerImpl(t.getLevel().getServer(), new Connection(PacketFlow.SERVERBOUND), p, CommonListenerCookie.createInitial(profile, false)) {
            @Override
            public void send(Packet<?> packet) {}

            @Override
            public void send(Packet<?> packet, @Nullable PacketSendListener listener) {}
        };
        return p;
    }

    /** Uses a Fire Control as a player would, by its position in the level. */
    private static GunnerSeat sit(GameTestHelper t, ServerPlayer p, BlockPos station) {
        Level level = t.getLevel();
        level.getBlockState(station).useWithoutItem(level, p, new BlockHitResult(Vec3.atCenterOf(station), Direction.UP, station, false));
        t.assertTrue(p.getVehicle() instanceof GunnerSeat, "the gunner does not sit but rides " + p.getVehicle());
        return (GunnerSeat) p.getVehicle();
    }

    private static void look(ServerPlayer p, Vec3 at) {
        p.lookAt(EntityAnchorArgument.Anchor.EYES, at);
        p.setYHeadRot(p.getYRot());
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS, timeoutTicks = 300)
    public static void repeaterFiresAheadOnASignal(GameTestHelper t) {
        VehicleGameTests.onSite(t, floor -> {
            BlockPos at = repeater(t, floor.offset(4, 2, 0));
            SoulCoreBlockEntity core = core(t, at.below(), 20);
            Mob first = target(t, EntityType.HUSK, at(t, at.south(5))), behind = target(t, EntityType.HUSK, at(t, at.south(8)));
            RepeaterBlockEntity repeater = t.getBlockEntity(at);
            t.startSequence()
                    .thenWaitUntil(() -> same(t, repeater.status(), Status.READY, "status without a signal"))
                    .thenExecuteAfter(20, () -> {
                        near(t, lost(first), 0, "damage without a signal");
                        near(t, core.load(), 0, "Source it takes while idle");
                        t.setBlock(at.north(), Blocks.REDSTONE_BLOCK);
                    })
                    .thenExecuteAfter(41, () -> {
                        same(t, repeater.status(), Status.FIRING, "status with a signal");
                        near(t, core.load(), 30, "Source per second while it fires");
                        // Ten shots of 5, give or take one. A leather helmet takes a little off.
                        t.assertTrue(lost(first) > 35 && lost(first) < 70, "damage in 2 seconds: " + lost(first));
                        near(t, lost(behind), 0, "damage to the one behind");
                        t.assertTrue(first.getLastHurtByMob() == null, "it blames " + first.getLastHurtByMob());
                    })
                    .thenSucceed();
        });
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS, timeoutTicks = 300)
    public static void barriersStopMountedShots(GameTestHelper t) {
        VehicleGameTests.onSite(t, floor -> {
            BlockPos at = repeater(t, floor.offset(4, 2, 0)), wall = at.south(8);
            core(t, at.below(), 20);
            for (int x = -1; x <= 1; x++) t.setBlock(wall.offset(x, 2, 0), BarrierBlock.facing(DefenseContent.BARRIER.get().defaultBlockState(), Direction.NORTH, Direction.Axis.X));
            core(t, wall.above(3), 20);
            BarrierBlockEntity barrier = t.getBlockEntity(wall.above(2));
            Mob hidden = target(t, EntityType.HUSK, at(t, wall));
            t.startSequence()
                    .thenWaitUntil(() -> t.assertTrue(barrier.isUp(), "the wall is not up"))
                    .thenExecuteAfter(5, () -> t.setBlock(at.north(), Blocks.REDSTONE_BLOCK))
                    .thenExecuteAfter(20, () -> {
                        near(t, lost(hidden), 0, "damage behind the wall");
                        t.assertTrue(barrier.health() <= 85, "health of the wall: " + barrier.health());
                    })
                    .thenSucceed();
        });
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS, timeoutTicks = 400)
    public static void lanceJoinsChargesAndPierces(GameTestHelper t) {
        VehicleGameTests.onSite(t, floor -> {
            BlockPos muzzle = floor.offset(4, 2, 0);
            lance(t, muzzle);
            SoulCoreBlockEntity core = core(t, muzzle.north(4).below(), 20);
            Mob first = target(t, EntityType.HUSK, at(t, muzzle.south(5)).subtract(0, 0.5, 0)), second = target(t, EntityType.HUSK, at(t, muzzle.south(9)).subtract(0, 0.5, 0));
            second.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.NETHERITE_CHESTPLATE));
            LanceBlockEntity lance = t.getBlockEntity(muzzle);
            t.startSequence()
                    .thenWaitUntil(() -> same(t, lance.status(), Status.READY, "status without a signal"))
                    .thenExecute(() -> {
                        same(t, t.getBlockState(muzzle).getValue(LanceBlock.PART), LanceBlock.Part.MUZZLE, "the front");
                        same(t, t.getBlockState(muzzle.north(4)).getValue(LanceBlock.PART), LanceBlock.Part.BREECH, "the back");
                        // On the middle one, which passes it on.
                        t.setBlock(muzzle.north(2).above(), Blocks.REDSTONE_BLOCK);
                    })
                    .thenExecuteAfter(40, () -> {
                        same(t, lance.status(), Status.CHARGING, "status with a signal");
                        near(t, core.load(), 80, "Source per second while it charges");
                        near(t, lost(first), 0, "damage before it is charged");
                    })
                    .thenExecuteAfter(35, () -> {
                        near(t, lost(first), 60, "damage of the beam");
                        near(t, lost(second), 60, "damage to one with armor, behind the first");
                        t.setBlock(muzzle.north(2), Blocks.AIR);
                    })
                    .thenExecuteAfter(30, () -> {
                        same(t, t.getBlockState(muzzle).getValue(LanceBlock.PART), LanceBlock.Part.NONE, "the front without its middle");
                        same(t, t.getBlockState(muzzle.north(4)).getValue(LanceBlock.PART), LanceBlock.Part.NONE, "the back without its middle");
                        same(t, lance.status(), Status.INCOMPLETE, "status without its middle");
                    })
                    .thenSucceed();
        });
    }

    /** Follows shells on their way to points near and far, high and low. */
    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void mortarArcsHitWhatTheyAimAt(GameTestHelper t) {
        for (Vec3 goal : new Vec3[]{new Vec3(3, 0, 0), new Vec3(20, 0, 5), new Vec3(-40, 6, 10), new Vec3(10, -25, -30), new Vec3(0, 12, 45)}) {
            Vec3 pos = Vec3.ZERO, speed = MortarShell.arc(goal).scale(MortarShell.SPEED).subtract(0, 0.03, 0);
            double closest = 1000;
            for (int i = 0; i < 200; i++) {
                for (int part = 0; part < 20; part++) closest = Math.min(closest, pos.add(speed.scale(part / 20.0)).distanceTo(goal));
                pos = pos.add(speed);
                speed = speed.subtract(0, 0.06, 0);
            }
            t.assertTrue(closest < 0.25, "a shell for " + goal + " misses by " + closest);
        }
        Vec3 far = MortarShell.arc(new Vec3(500, 0, 0));
        near(t, (float) far.x, (float) far.y, "the farthest shot, at 45 degrees");
        t.succeed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS, timeoutTicks = 400)
    public static void mortarJoinsLoadsAndFires(GameTestHelper t) {
        VehicleGameTests.onSite(t, floor -> {
            BlockPos at = floor.offset(4, 1, 1);
            for (BlockPos p : BlockPos.betweenClosed(at, at.offset(1, 0, 1))) t.setBlock(p, WeaponContent.MORTAR.get().defaultBlockState().setValue(MortarBlock.FACING, Direction.SOUTH));
            SoulCoreBlockEntity core = core(t, at.south().below(), 20);
            // Facing south, left is east.
            BlockPos corner = at.east();
            MortarBlockEntity mortar = t.getBlockEntity(corner);
            t.startSequence()
                    .thenWaitUntil(() -> same(t, mortar.status(), Status.CHARGING, "status while it loads"))
                    .thenExecuteAfter(10, () -> {
                        same(t, t.getBlockState(corner).getValue(MortarBlock.PART), MortarBlock.Part.BACK_LEFT, "the back left block");
                        same(t, t.getBlockState(at.south()).getValue(MortarBlock.PART), MortarBlock.Part.FRONT_RIGHT, "the front right block");
                        near(t, core.load(), 40, "Source per second while it loads");
                    })
                    .thenWaitUntil(() -> same(t, mortar.status(), Status.READY, "status once it is loaded"))
                    .thenExecuteAfter(15, () -> {
                        near(t, core.load(), 0, "Source it takes to stay loaded");
                        t.setBlock(corner.east(), Blocks.REDSTONE_BLOCK);
                    })
                    .thenExecuteAfter(3, () -> {
                        var shells = t.getLevel().getEntitiesOfClass(MortarShell.class, new AABB(t.absolutePos(at)).inflate(20));
                        same(t, shells.size(), 1, "shells in the air");
                        t.assertTrue(shells.getFirst().getDeltaMovement().y > 1 && shells.getFirst().getDeltaMovement().z > 0.4, "it flies " + shells.getFirst().getDeltaMovement());
                        shells.getFirst().discard();
                    })
                    .thenSucceed();
        });
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS, timeoutTicks = 300)
    public static void shellsPullEnemiesAndBreakNoBlocks(GameTestHelper t) {
        VehicleGameTests.onSite(t, floor -> {
            BlockPos middle = floor.offset(5, 1, 5);
            for (BlockPos p : BlockPos.betweenClosed(floor, floor.offset(10, 0, 10))) t.setBlock(p, Blocks.GLASS);
            ServerPlayer gunner = gunner(t);
            Mob enemy = target(t, EntityType.HUSK, at(t, middle.east(4))), villager = target(t, EntityType.VILLAGER, at(t, middle.north()));
            double before = enemy.distanceToSqr(at(t, middle));
            MortarShell shell = new MortarShell(WeaponContent.MORTAR_SHELL.get(), t.getLevel());
            shell.launch(new Crew(null, null, gunner), at(t, middle.above(6)), new Vec3(0, -1, 0));
            t.getLevel().addFreshEntity(shell);
            t.startSequence()
                    .thenWaitUntil(() -> t.assertTrue(shell.isPulling(), "it has not come down"))
                    .thenExecuteAfter(5, () -> t.assertTrue(enemy.getDeltaMovement().x < -0.1, "the enemy is pulled by " + enemy.getDeltaMovement()))
                    // Without a mind of its own it does not move, so move it.
                    .thenExecute(() -> enemy.setPos(at(t, middle.east())))
                    .thenWaitUntil(() -> t.assertTrue(shell.isRemoved(), "it has not burst"))
                    .thenExecuteAfter(1, () -> {
                        t.assertTrue(before > 15, "the enemy started close by");
                        t.assertTrue(lost(enemy) > 15, "damage to the enemy: " + lost(enemy));
                        same(t, enemy.getLastHurtByMob(), gunner, "who the enemy blames");
                        near(t, lost(villager), 0, "damage to a villager");
                        for (BlockPos p : BlockPos.betweenClosed(floor, floor.offset(10, 0, 10))) t.assertBlockPresent(Blocks.GLASS, p);
                    })
                    .thenSucceed();
        });
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS, timeoutTicks = 400)
    public static void gunnersAimAndFire(GameTestHelper t) {
        VehicleGameTests.onSite(t, floor -> {
            BlockPos at = repeater(t, floor.offset(4, 2, 4)), station = at.north(3);
            t.setBlock(station, WeaponContent.FIRE_CONTROL.get().defaultBlockState().setValue(FireControlBlock.FACING, Direction.SOUTH));
            core(t, at.below(), 20);
            core(t, station.below(), 20);
            // To the side of where it would shoot by itself, with a friend in front.
            Mob enemy = target(t, EntityType.HUSK, at(t, at.east(8))), friend = target(t, EntityType.VILLAGER, at(t, at.east(4)));
            ServerPlayer gunner = gunner(t);
            gunner.setPos(at(t, station.above()));
            RepeaterBlockEntity repeater = t.getBlockEntity(at);
            GunnerSeat[] seat = new GunnerSeat[1];
            int[] xp = {0};
            t.startSequence()
                    .thenWaitUntil(() -> same(t, repeater.status(), Status.READY, "status of the repeater"))
                    .thenExecute(() -> seat[0] = sit(t, gunner, t.absolutePos(station)))
                    .thenExecuteAfter(5, () -> look(gunner, enemy.getBoundingBox().getCenter()))
                    .thenExecuteAfter(25, () -> {
                        t.assertTrue(repeater.aim().x > 0.99, "it points " + repeater.aim());
                        near(t, lost(enemy), 0, "damage before the trigger is pulled");
                        // A signal does nothing while someone aims.
                        t.setBlock(at.west(), Blocks.REDSTONE_BLOCK);
                    })
                    .thenExecuteAfter(10, () -> {
                        near(t, lost(enemy), 0, "damage from a signal while someone aims");
                        seat[0].setFiring(true);
                    })
                    .thenExecuteAfter(20, () -> {
                        t.assertTrue(lost(enemy) > 15, "damage while the trigger is held: " + lost(enemy));
                        near(t, lost(friend), 0, "damage to a villager in the way");
                        same(t, enemy.getLastHurtByMob(), gunner, "who the enemy blames");
                        PlayerSkills skills = PlayerSkills.get(gunner);
                        xp[0] = skills.xp() + 1000 * skills.level();
                        enemy.setHealth(1);
                    })
                    .thenExecuteAfter(10, () -> {
                        t.assertTrue(enemy.isDeadOrDying(), "the enemy lives");
                        PlayerSkills skills = PlayerSkills.get(gunner);
                        t.assertTrue(skills.xp() + 1000 * skills.level() > xp[0], "no skill XP for the kill");
                        gunner.stopRiding();
                        t.setBlock(at.west(), Blocks.AIR);
                    })
                    .thenExecuteAfter(40, () -> {
                        t.assertTrue(seat[0].isRemoved(), "the empty seat is still there");
                        t.assertTrue(repeater.aim().z > 0.99, "without a gunner it points " + repeater.aim());
                    })
                    .thenSucceed();
        });
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS, timeoutTicks = 300)
    public static void weaponsGoWithoutFirst(GameTestHelper t) {
        VehicleGameTests.onSite(t, floor -> {
            BlockPos muzzle = floor.offset(4, 2, 0);
            lance(t, muzzle);
            SoulCoreBlockEntity core = core(t, muzzle.north(4).below(), 20);
            LanceBlockEntity lance = t.getBlockEntity(muzzle);
            t.setBlock(muzzle.below(), Blocks.REDSTONE_BLOCK);
            // A machine that starts later than the lance. The core gives 100 per second, and the lance takes 80.
            BlockPos machine = t.absolutePos(floor.offset(0, 10, 0));
            boolean[] on = {false};
            t.onEachTick(() -> {
                if (on[0] && t.getLevel().getGameTime() % 10 == 0) near(t, core.supply(machine, 25, 10, PowerPriority.MACHINES, false), 25, "what the machine gets");
            });
            t.startSequence()
                    .thenWaitUntil(() -> same(t, lance.status(), Status.CHARGING, "status of the lance"))
                    .thenExecuteAfter(5, () -> on[0] = true)
                    .thenExecuteAfter(25, () -> same(t, lance.status(), Status.NO_ARCANA, "status of the lance next to a machine that needs 50"))
                    .thenExecute(() -> on[0] = false)
                    .thenWaitUntil(() -> same(t, lance.status(), Status.CHARGING, "status of the lance after the machine stopped"))
                    .thenSucceed();
        });
    }

    /** Aims from a ship that hangs in the air at an angle. */
    @GameTest(template = TEMPLATE, templateNamespace = NS, timeoutTicks = 600)
    public static void gunnersHitFromTiltedShips(GameTestHelper t) {
        LiftGameTests.onVehicle(t, new BlockPos(-2, 0, -2), new BlockPos(2, 2, 2), at -> {
            for (BlockPos p : BlockPos.betweenClosed(at.offset(-2, 0, -2), at.offset(2, 0, 2))) t.setBlock(p, Blocks.IRON_BLOCK);
            repeater(t, at.offset(0, 1, 1));
            // In the deck, from the core to the bases of the repeater and the Fire Control.
            for (BlockPos p : List.of(at.offset(0, 0, -1), at, at.offset(0, 0, 1), at.offset(1, 0, -1))) t.setBlock(p, MachineContent.ARCANA_PIPE.get());
            t.setBlock(at.offset(1, 1, -1), WeaponContent.FIRE_CONTROL.get().defaultBlockState().setValue(FireControlBlock.FACING, Direction.SOUTH));
        }, new BlockPos(0, 1, -1), SoulCoreContent.SOUL_CORE.get(), ship -> {
            Level level = t.getLevel();
            t.setBlock(ship.floor(), Blocks.AIR);
            BlockPos station = ship.origin().offset(1, 1, -1);
            t.assertTrue(level.getBlockEntity(ship.origin().offset(0, 1, 1)) instanceof RepeaterBlockEntity, "the repeater is not on the ship");
            RepeaterBlockEntity repeater = (RepeaterBlockEntity) level.getBlockEntity(ship.origin().offset(0, 1, 1));
            ServerPlayer gunner = gunner(t);
            gunner.setPos(ship.world(1, 2, -1));
            GunnerSeat seat = sit(t, gunner, station);
            Vec3 hangs = ship.world(0, 0, 0).add(0, 8, 0);
            // Beside the bow and a little higher, so that it takes both angles.
            Mob enemy = target(t, EntityType.HUSK, hangs.add(7, 2, 9));
            float health = ship.core().health();
            var server = t.getLevel().getServer();
            t.onEachTick(() -> {
                server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withLevel(t.getLevel()).withPosition(ship.world(0, 0, 0)).withPermission(4),
                        "sable teleport @n %.3f %.3f %.3f 30 25".formatted(hangs.x, hangs.y, hangs.z));
                if (!(gunner.getVehicle() instanceof GunnerSeat)) return;
                // The gunner's own view is that of the ship.
                Vec3 eye = gunner.position().add(0, gunner.getEyeHeight(), 0), goal = enemy.getBoundingBox().getCenter();
                Vec3 way = Vehicles.toVehicle(level, station, ship.world(1, 1, -1).add(goal.subtract(eye))).subtract(Vec3.atCenterOf(station));
                gunner.setXRot((float) -Math.toDegrees(Math.atan2(way.y, way.horizontalDistance())));
                gunner.setYRot((float) Math.toDegrees(Math.atan2(-way.x, way.z)));
                gunner.setYHeadRot(gunner.getYRot());
            });
            t.startSequence()
                    .thenExecuteAfter(40, () -> {
                        t.assertTrue(ship.level() < 0.95, "the ship is level: " + ship.level());
                        t.assertTrue(gunner.position().distanceTo(ship.world(1, 1, -1)) < 2, "the gunner is not on the ship but at " + gunner.position() + ", the seat at " + ship.world(1, 1, -1));
                        t.assertTrue(seat.target() != null && seat.target().distanceTo(enemy.getBoundingBox().getCenter()) < 1.5, "the gunner sees " + seat.target() + ", the enemy is at " + enemy.position());
                        seat.setFiring(true);
                    })
                    .thenExecuteAfter(30, () -> {
                        t.assertTrue(repeater.shots() > 4, "shots: " + repeater.shots());
                        t.assertTrue(lost(enemy) > 15, "damage from the ship: " + lost(enemy) + ", the last shot went to " + repeater.target());
                        near(t, ship.core().health(), health, "health of the ship's own core");
                    })
                    .thenSucceed();
        });
    }

    /** Weapons only connect under their base, and to the blocks they are joined to. */
    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void weaponsConnectUnderTheirBase(GameTestHelper t) {
        for (Direction side : Direction.values()) {
            ports(t, WeaponContent.FIRE_CONTROL.get().defaultBlockState(), side, side == Direction.DOWN);
            for (Direction facing : Direction.values()) {
                ports(t, WeaponContent.REPEATER.get().defaultBlockState().setValue(RepeaterBlock.FACING, facing), side, side == facing.getOpposite());
                BlockState lance = WeaponContent.LANCE.get().defaultBlockState().setValue(LanceBlock.FACING, facing);
                boolean under = side == (facing.getAxis().isVertical() ? facing.getOpposite() : Direction.DOWN);
                ports(t, lance, side, under);
                ports(t, lance.setValue(LanceBlock.PART, LanceBlock.Part.BREECH), side, under || side == facing);
                ports(t, lance.setValue(LanceBlock.PART, LanceBlock.Part.MUZZLE), side, under || side == facing.getOpposite());
            }
            // Facing north, the front left block has the others behind it and to its right.
            BlockState mortar = WeaponContent.MORTAR.get().defaultBlockState();
            ports(t, mortar, side, side == Direction.DOWN);
            ports(t, mortar.setValue(MortarBlock.PART, MortarBlock.Part.FRONT_LEFT), side, side == Direction.DOWN || side == Direction.SOUTH || side == Direction.EAST);
        }
        t.succeed();
    }

    private static void ports(GameTestHelper t, BlockState state, Direction side, boolean expected) {
        same(t, ((ArcanaPort) state.getBlock()).hasArcanaPort(state, side), expected, "a port at the " + side + " of " + state);
    }
}
