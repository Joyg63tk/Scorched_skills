package net.scorchedskills.gametest;

import com.hollingsworth.arsnouveau.setup.registry.ItemsRegistry;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item;
import com.hollingsworth.arsnouveau.common.spell.method.MethodProjectile;
import com.hollingsworth.arsnouveau.common.spell.effect.EffectHarm;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.core.Rotations;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.scorchedskills.compat.ScorchedGunsCompat;
import net.scorchedskills.gear.GearContent;
import com.hollingsworth.arsnouveau.api.perk.PerkAttributes;
import top.ribs.scguns.client.KeyBinds;
import top.ribs.scguns.common.exosuit.ExoSuitData;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.client.CameraType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.Mob;
import net.scorchedskills.lift.KeelBlockEntity;
import net.scorchedskills.SkillsConfig;
import net.scorchedskills.weapon.WeaponContent;
import net.scorchedskills.weapon.RepeaterBlock;
import net.scorchedskills.weapon.MortarBlock;
import net.scorchedskills.weapon.LanceBlock;
import net.scorchedskills.weapon.GunnerSeat;
import net.scorchedskills.weapon.FireControlBlock;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.screens.AccessibilityOnboardingScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.options.controls.KeyBindsList;
import net.minecraft.client.gui.screens.options.controls.KeyBindsScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.LargeFireball;
import net.scorchedskills.defense.BarrierBlock;
import net.scorchedskills.defense.Barriers;
import net.scorchedskills.defense.DefenseContent;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.scorchedskills.ScorchedSkills;
import net.scorchedskills.arcana.Mana;
import net.scorchedskills.arcana.SkillSlots;
import net.scorchedskills.client.ClientSkillSlots;
import net.scorchedskills.client.ClientSetup;
import net.scorchedskills.client.SkillTreeScreen;
import net.scorchedskills.client.SoulCoreScreen;
import net.scorchedskills.core.SoulCoreBlockEntity;
import net.scorchedskills.core.SoulCoreContent;
import net.scorchedskills.fuel.FuelContent;
import net.scorchedskills.fuel.RefinerBlockEntity;
import net.scorchedskills.fuel.RefineryBlockEntity;
import net.scorchedskills.fuel.RefineryPartBlock;
import net.scorchedskills.fuel.RefineryShape;
import net.scorchedskills.event.PlayerEvents;
import net.scorchedskills.lift.LiftContent;
import net.neoforged.fml.ModList;
import net.scorchedskills.machine.Extractor;
import net.scorchedskills.machine.MachineContent;
import net.scorchedskills.machine.RigPartBlock;
import net.scorchedskills.machine.RigShape;
import net.scorchedskills.machine.SoulCollectorBlockEntity;
import net.scorchedskills.machine.SoulCollectorBlock;
import net.scorchedskills.machine.PylonBlock;
import net.scorchedskills.material.MagitekContent;
import net.scorchedskills.network.ModNetwork;
import net.scorchedskills.player.PlayerSkills;
import org.lwjgl.glfw.GLFW;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.Collectors;

/**
 * Drives a real client: fills the skill slots, uses skills with key presses, checks the Arcana that comes back
 * from the server, and saves pictures of the bar and the skill screen. Only runs under: gradlew runArcanaDemo
 */
@EventBusSubscriber(modid = ScorchedSkills.MODID, value = Dist.CLIENT)
public final class ArcanaDemo {
    private static final boolean ON = "arcana".equals(System.getProperty("scorched_skills.demo")), MACHINES = "machines".equals(System.getProperty("scorched_skills.demo")),
            PONDER = "ponder".equals(System.getProperty("scorched_skills.demo")), SCOPES = "scopes".equals(System.getProperty("scorched_skills.demo")),
            ARMOR = "armor".equals(System.getProperty("scorched_skills.demo")),
            BUILDUP = "buildup".equals(System.getProperty("scorched_skills.demo")),
            CURRENCY = "currency".equals(System.getProperty("scorched_skills.demo"));

    /** The parts to play, from -Ponly=a,b. Empty for all of them. */
    static final Set<String> ONLY = Arrays.stream(System.getProperty("scorched_skills.only", "").split(",")).filter(part -> !part.isBlank()).collect(Collectors.toUnmodifiableSet());

    private record Step(int delay, Runnable run) {}

    private static final List<Step> STEPS = new ArrayList<>();
    private static final List<String> FAILURES = new ArrayList<>();
    private static boolean started, prepared;
    private static int step, waited, settle;
    private static SoulCoreBlockEntity soulCore;

    private ArcanaDemo() {}

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Pre event) {
        if (!ON && !MACHINES && !PONDER && !SCOPES && !ARMOR && !BUILDUP && !CURRENCY) return;
        Minecraft mc = Minecraft.getInstance();
        if (!started) {
            if (mc.screen instanceof AccessibilityOnboardingScreen) {
                // What a new game folder starts with.
                mc.options.onboardAccessibility = false;
                mc.setScreen(new TitleScreen());
            }
            if (mc.screen instanceof TitleScreen && mc.getOverlay() == null) {
                started = true;
                GameRules rules = new GameRules();
                rules.getRule(GameRules.RULE_DOMOBSPAWNING).set(false, null);
                rules.getRule(GameRules.RULE_DAYLIGHT).set(false, null);
                mc.createWorldOpenFlows().createFreshLevel("arcana_" + System.currentTimeMillis(),
                        new LevelSettings("Arcana demo", GameType.SURVIVAL, false, Difficulty.PEACEFUL, true, rules, WorldDataConfiguration.DEFAULT),
                        new WorldOptions(1L, false, false),
                        r -> r.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions(),
                        mc.screen);
            }
            return;
        }
        if (mc.player == null || mc.level == null || mc.getSingleplayerServer() == null) return;
        mc.setWindowActive(true);
        if (!prepared) {
            if (mc.screen != null || mc.getOverlay() != null) {
                if (settle++ > 100 && mc.screen != null) mc.setScreen(null);
                return;
            }
            prepared = true;
            plan();
        }
        if (step >= STEPS.size() || waited++ < STEPS.get(step).delay()) return;
        waited = 0;
        STEPS.get(step++).run().run();
    }

    private static void plan() {
        if (MACHINES) {
            machines();
            return;
        }
        if (ARMOR) {
            ArmorDemo.plan();
            finish();
            return;
        }
        if (SCOPES) {
            ScopeDemo.plan();
            finish();
            return;
        }
        if (CURRENCY) {
            if (net.neoforged.fml.ModList.get().isLoaded("apotheosis")) CurrencyDemo.plan();
            else expect("Apotheosis is installed", false);
            finish();
            return;
        }
        if (BUILDUP) {
            BuildupDemo.plan();
            finish();
            return;
        }
        if (PONDER) {
            if (MachineContent.CREATE) PonderDemo.plan();
            else expect("Create is installed", false);
            finish();
            return;
        }
        String[][] skills = {{"precision", "ace_in_the_hole"}, {"assault", "overdrive"}, {"demolition", "backblast"}, {"engineering", "field_fabricator"}};
        then(30, () -> server(p -> {
            for (int i = 0; i < skills.length; i++) {
                String key = PlayerSkills.key(ScorchedSkills.id(skills[i][0]), skills[i][1]);
                PlayerSkills.get(p).ranks().put(key, 1);
                SkillSlots.get(p).setSlot(i, key);
            }
            PlayerEvents.refreshAttributes(p);
            Mana.set(p, 100);
            ModNetwork.syncSkills(p);
            ItemStack gun = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("scguns", "defender_pistol")));
            CustomData.update(DataComponents.CUSTOM_DATA, gun, tag -> tag.putInt("AmmoCount", 1));
            p.setItemInHand(InteractionHand.MAIN_HAND, gun);
            p.getInventory().add(new ItemStack(ItemsRegistry.SOURCE_GEM.get(), 3));
        }));
        then(40, () -> {
            expect("full mana", Mana.amount(Minecraft.getInstance().player) >= 100);
            expect("four slots", ClientSkillSlots.slots().stream().noneMatch(String::isEmpty));
            picture("hud_full");
        });
        // Alt is read from the real keyboard, so the demo moves the key to J without Alt, as a player would.
        then(1, () -> {
            KeyBindsScreen keys = new KeyBindsScreen(null, Minecraft.getInstance().options);
            Minecraft.getInstance().setScreen(keys);
            keys.selectedKey = ClientSetup.USE_SKILL[3];
            keys.keyPressed(GLFW.GLFW_KEY_J, 0, 0);
            keys.keyReleased(GLFW.GLFW_KEY_J, 0, 0);
            expect("slot 4 rebound to " + ClientSetup.USE_SKILL[3].getTranslatedKeyMessage().getString(),
                    ClientSetup.USE_SKILL[3].getTranslatedKeyMessage().getString().equals("J"));
            Minecraft.getInstance().setScreen(new DemoSkillScreen());
        });
        then(10, () -> {
            picture("rebound_key");
            Minecraft.getInstance().setScreen(null);
        });
        then(1, () -> {
            Minecraft mc = Minecraft.getInstance();
            ItemStack gun = GunSpellGameTests.reactive(mc.level, GunSpellGameTests.pistol(), 2, MethodProjectile.INSTANCE, EffectHarm.INSTANCE);
            var lines = gun.getTooltipLines(Item.TooltipContext.of(mc.level), mc.player, TooltipFlag.NORMAL).stream().map(Component::getString).toList();
            expect("a Reactive gun's tooltip tells its cost and wait: " + lines, lines.stream().anyMatch(l -> l.contains("25 mana, every 2 s")));
        });
        then(2, ArcanaDemo::press);
        then(10, () -> {
            float left = Mana.amount(Minecraft.getInstance().player);
            expect("Field Fabricator spent 70 mana (" + left + ")", left >= 30 && left < 45);
            expect("on cooldown", ClientSkillSlots.cooldownLeft(ClientSkillSlots.slots().get(3), Minecraft.getInstance().level.getGameTime()) > 800);
            picture("hud_used");
        });
        then(1, () -> { ClientSetup.USE_SKILL[3].setToDefault(); KeyMapping.resetMapping(); Minecraft.getInstance().options.save(); });
        // GUI scales 1 to 4 on a 1080p screen, then the shortest layout Minecraft allows (720p with Force Unicode
        // Font rounds scale 3 up to 4), all with a full chat.
        for (int i = 1; i <= 5; i++) {
            int scale = Math.min(i, 4), width = i == 5 ? 1280 : 1920, height = i == 5 ? 720 : 1080;
            String name = "scale_" + i;
            then(1, () -> {
                resize(width, height, scale);
                for (int line = 0; line < 12; line++) Minecraft.getInstance().gui.getChat().addMessage(Component.literal("Chat line " + line + " that is long enough to reach across the screen"));
            });
            // Scorched Guns only looks at the screen size again every 60 frames, and places its ammo counter by it.
            then(60, () -> picture(name));
        }
        then(1, () -> {
            resize(854, 480, 2);
            Minecraft.getInstance().gui.getChat().clearMessages(true);
            Minecraft.getInstance().setScreen(new DemoSkillScreen());
        });
        then(20, () -> picture("skill_screen"));
        then(1, () -> {
            var screen = Minecraft.getInstance().screen;
            screen.mouseScrolled(screen.width / 2.0, screen.height / 2.0, -100, 0);
        });
        then(5, () -> picture("skill_screen_scrolled"));
        // A tooltip from each tree, and a tree's own, in this small window.
        String[][] tooltips = {{"precision", "tactician"}, {"assault", "advanced_thermals"}, {"demolition", "body_armor"}, {"engineering", "singularity"}, {"engineering", ""}};
        for (String[] at : tooltips) {
            then(1, () -> Minecraft.getInstance().setScreen(new HoverScreen(at[0], at[1])));
            then(10, () -> {
                expect("tooltip of " + at[0] + " " + at[1], ((HoverScreen) Minecraft.getInstance().screen).found);
                picture("tooltip_" + at[0] + "_" + (at[1].isEmpty() ? "tree" : at[1]));
            });
        }
        then(1, () -> {
            Minecraft.getInstance().setScreen(new DemoSkillScreen());
            resize(1920, 1080, 2);
        });
        then(20, () -> picture("skill_screen_large"));
        for (int scale : new int[]{3, 4}) {
            then(1, () -> resize(1920, 1080, scale));
            then(20, () -> picture("skill_screen_scale_" + scale));
        }
        // Slot 1's menu: pick what is in slot 3, then empty the slot, each with real clicks.
        for (int[] size : new int[][]{{1920, 1080, 2}, {1920, 1080, 4}, {854, 480, 2}}) {
            String name = "menu_" + size[0] + "_scale_" + size[2];
            then(1, () -> resize(size[0], size[1], size[2]));
            then(20, () -> clickOn(skillScreen().slotArea(0)));
            then(5, () -> picture(name));
            then(1, () -> hover(skillScreen().optionArea(1)));
            then(5, () -> picture(name + "_details"));
            then(1, () -> { hover(null); clickOn(skillScreen().slotArea(3)); });
            then(5, () -> picture(name + "_right"));
            then(1, () -> hover(skillScreen().optionArea(4)));
            then(5, () -> { picture(name + "_right_details"); hover(null); });
            then(1, () -> skillScreen().keyPressed(GLFW.GLFW_KEY_ESCAPE, 0, 0));
            then(1, () -> expect("Escape only closes the menu", Minecraft.getInstance().screen instanceof SkillTreeScreen));
        }
        String blast = PlayerSkills.key(ScorchedSkills.id("demolition"), "backblast");
        then(1, () -> clickOn(skillScreen().slotArea(0)));
        then(2, () -> clickOn(skillScreen().optionArea(skillScreen().menuOptions().indexOf(blast))));
        then(10, () -> {
            expect("Backblast moved to slot 1 " + ClientSkillSlots.slots(), ClientSkillSlots.slots().get(0).equals(blast) && ClientSkillSlots.slots().get(2).isEmpty());
            picture("menu_picked");
            clickOn(skillScreen().slotArea(0));
        });
        then(2, () -> clickOn(skillScreen().optionArea(0)));
        then(10, () -> expect("slot 1 emptied " + ClientSkillSlots.slots(), ClientSkillSlots.slots().get(0).isEmpty()));
        // The slot keys in Minecraft's own Key Binds screen.
        then(1, () -> Minecraft.getInstance().setScreen(new KeyBindsScreen(null, Minecraft.getInstance().options)));
        then(5, () -> {
            for (var child : Minecraft.getInstance().screen.children()) {
                if (!(child instanceof KeyBindsList list)) continue;
                for (int i = 0; i < list.children().size(); i++) {
                    if (list.children().get(i).children().stream().anyMatch(c -> c instanceof AbstractWidget w
                            && w.getMessage().getString().contains(ClientSetup.USE_SKILL[0].getTranslatedKeyMessage().getString()))) {
                        list.setScrollAmount(Math.max(0, i * 20 - 60));
                    }
                }
            }
        });
        then(5, () -> picture("key_binds"));
        // A Soul Core in front of the player, working and then disabled, with its screen.
        then(1, () -> {
            Minecraft.getInstance().setScreen(null);
            resize(1280, 720, 3);
            server(p -> {
                BlockPos at = p.blockPosition().relative(p.getDirection(), 2);
                p.setXRot(25);
                p.connection.teleport(p.getX(), p.getY(), p.getZ(), p.getDirection().toYRot(), 25);
                p.level().setBlockAndUpdate(at, SoulCoreContent.SOUL_CORE.get().defaultBlockState());
                p.level().setBlockAndUpdate(at.relative(p.getDirection().getClockWise(), 2), SoulCoreContent.LIQUID_SOURCE_BLOCK.get().defaultBlockState());
                soulCore = (SoulCoreBlockEntity) p.level().getBlockEntity(at);
                soulCore.items().setStackInSlot(SoulCoreBlockEntity.FUEL, new ItemStack(ItemsRegistry.SOURCE_GEM.get(), 12));
                soulCore.items().setStackInSlot(SoulCoreBlockEntity.EFFICIENCY, new ItemStack(SoulCoreContent.EFFICIENCY_UPGRADE.get()));
                soulCore.items().setStackInSlot(SoulCoreBlockEntity.FIRST_UPGRADE, new ItemStack(SoulCoreContent.LINK_UPGRADE.get()));
                soulCore.items().setStackInSlot(SoulCoreBlockEntity.FIRST_UPGRADE + 1, new ItemStack(SoulCoreContent.ARMOR_UPGRADE.get()));
                soulCore.items().setStackInSlot(SoulCoreBlockEntity.FIRST_UPGRADE + 2, new ItemStack(SoulCoreContent.INVENTORY_UPGRADE.get()));
                soulCore.items().setStackInSlot(SoulCoreBlockEntity.EXTRA_FUEL, new ItemStack(ItemsRegistry.SOURCE_GEM.get(), 64));
                soulCore.liquidInput().fill(new FluidStack(SoulCoreContent.LIQUID_SOURCE.get(), 2500), IFluidHandler.FluidAction.EXECUTE);
                soulCore.damage(40);
                p.getInventory().add(new ItemStack(SoulCoreContent.SOUL_LINK.get()));
                p.getInventory().add(new ItemStack(SoulCoreContent.REPAIR_UPGRADE.get()));
                p.getInventory().add(new ItemStack(SoulCoreContent.CAPACITY_UPGRADE.get()));
                p.getInventory().add(new ItemStack(SoulCoreContent.LIQUID_SOURCE_BUCKET.get()));
            });
        });
        then(40, () -> {
            picture("soul_core_block");
            server(p -> p.openMenu(soulCore));
        });
        // The tank tooltip would cover the output line, wherever the real mouse happens to be.
        then(18, ArcanaDemo::mouseAway);
        then(2, () -> {
            expect("the Soul Core screen opened", Minecraft.getInstance().screen instanceof SoulCoreScreen);
            if (Minecraft.getInstance().screen instanceof SoulCoreScreen s) {
                expect("it shows 110 of 150 health", s.getMenu().data(0) == 110 && s.getMenu().data(1) == 150);
                expect("it shows 2500 mB", s.getMenu().data(2) == 2500);
            }
            picture("soul_core_screen");
            server(p -> soulCore.damage(1000));
        });
        then(20, () -> {
            picture("soul_core_disabled");
            Minecraft.getInstance().setScreen(null);
        });
        then(10, () -> picture("soul_core_block_disabled"));
        // The machines: leyline, extractor, core, collector and, with Create, a Dyno.
        then(1, () -> server(p -> {
            // Level enough to have the Combusters on top in the picture.
            p.connection.teleport(p.getX(), p.getY(), p.getZ(), p.getDirection().toYRot(), 5);
            BlockPos at = p.blockPosition().relative(p.getDirection(), 4).above();
            Direction right = p.getDirection().getClockWise();
            for (int i = -3; i <= 3; i++) {
                for (int up = -1; up <= 2; up++) p.level().setBlockAndUpdate(at.relative(right, i).above(up), Blocks.AIR.defaultBlockState());
                p.level().setBlockAndUpdate(at.relative(right, i).below(2), MachineContent.LEYLINE.get().defaultBlockState());
            }
            p.level().setBlockAndUpdate(at, SoulCoreContent.SOUL_CORE.get().defaultBlockState());
            ((SoulCoreBlockEntity) p.level().getBlockEntity(at)).items().setStackInSlot(SoulCoreBlockEntity.FUEL, new ItemStack(ItemsRegistry.SOURCE_GEM.get(), 12));
            p.level().setBlockAndUpdate(at.relative(right, -1), MachineGameTests.facing(MachineContent.EXTRACTOR.get(), Direction.DOWN));
            p.level().setBlockAndUpdate(at.relative(right, -2), MachineContent.SOUL_COLLECTOR.get().defaultBlockState());
            p.level().setBlockAndUpdate(at.relative(right, -2).above(), MachineContent.LEYLINE_COMPASS.get().defaultBlockState().setValue(BlockStateProperties.FACING, p.getDirection().getOpposite()));
            BlockPos dyno = at.relative(right, 3);
            if (MachineContent.CREATE) {
                Block block = BuiltInRegistries.BLOCK.get(ScorchedSkills.id("arcana_dyno"));
                p.level().setBlockAndUpdate(dyno, MachineGameTests.facing(block, Direction.UP));
                p.level().setBlockAndUpdate(dyno.above(), BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath("create", "shaft")).defaultBlockState());
                // One Combuster on each core: plain heat, superheat on a core of its own.
                Block combuster = BuiltInRegistries.BLOCK.get(ScorchedSkills.id("arcana_combuster"));
                p.level().setBlockAndUpdate(at.relative(right, 1), combuster.defaultBlockState());
                BlockPos hot = at.relative(right, -3);
                p.level().setBlockAndUpdate(hot, SoulCoreContent.SOUL_CORE.get().defaultBlockState());
                SoulCoreBlockEntity hotCore = (SoulCoreBlockEntity) p.level().getBlockEntity(hot);
                hotCore.items().setStackInSlot(SoulCoreBlockEntity.FUEL, new ItemStack(ItemsRegistry.SOURCE_GEM.get(), 12));
                hotCore.items().setStackInSlot(SoulCoreBlockEntity.EFFICIENCY, new ItemStack(SoulCoreContent.SUPERHEAT_UPGRADE.get()));
                p.level().setBlockAndUpdate(hot.above(), combuster.defaultBlockState());
            }
        }));
        then(60, () -> picture("machines"));
        // An empty hand, so that the gun does not cover the lamp.
        then(1, () -> Minecraft.getInstance().player.getInventory().selected = 8);
        // The hull blocks in two rows, with the better cores.
        then(1, () -> server(p -> {
            BlockPos at = p.blockPosition().relative(p.getDirection(), 4);
            Direction right = p.getDirection().getClockWise();
            for (int i = -4; i <= 4; i++) {
                for (int up = 0; up <= 3; up++) p.level().setBlockAndUpdate(at.relative(right, i).above(up), Blocks.AIR.defaultBlockState());
            }
            List<Block> row = List.of(MagitekContent.SOUL_IRON_CASING.get(), MagitekContent.WARPLATE.get(), MagitekContent.CONDUIT_PLATE.get(), MagitekContent.ARCANA_GLASS.get(),
                    MagitekContent.SOUL_IRON_GRATE.get(), MagitekContent.SOUL_IRON_LAMP.get(), MagitekContent.SOUL_IRON_PANEL.get());
            for (int i = 0; i < row.size(); i++) p.level().setBlockAndUpdate(at.relative(right, i - 3), row.get(i).defaultBlockState());
            BlockPos up = at.above(1);
            p.level().setBlockAndUpdate(up.relative(right, -3), MagitekContent.WARPLATE_STAIRS.get().defaultBlockState());
            p.level().setBlockAndUpdate(up.relative(right, -2), MagitekContent.WARPLATE_SLAB.get().defaultBlockState());
            p.level().setBlockAndUpdate(up.relative(right, -1), MagitekContent.CONDUIT_PLATE.get().defaultBlockState().setValue(BlockStateProperties.LIT, true));
            for (Block block : List.of(SoulCoreContent.SOUL_CORE_MARK_2.get(), SoulCoreContent.SOUL_CORE_MARK_3.get())) {
                BlockPos to = up.relative(right, block == SoulCoreContent.SOUL_CORE_MARK_2.get() ? 1 : 3);
                p.level().setBlockAndUpdate(to, block.defaultBlockState());
                ((SoulCoreBlockEntity) p.level().getBlockEntity(to)).items().setStackInSlot(SoulCoreBlockEntity.FUEL, new ItemStack(ItemsRegistry.SOURCE_GEM.get(), 12));
            }
        }));
        then(40, () -> picture("hull_blocks"));
        finish();
    }

    /** The machines at night, idle and then running, from close by. Only runs under: gradlew runMachinesDemo */
    private static void machines() {
        if (!ONLY.isEmpty()) {
            BlockPos[] at = new BlockPos[1];
            then(30, () -> {
                resize(1920, 1080, 2);
                Minecraft.getInstance().options.hideGui = true;
                server(p -> {
                    p.setGameMode(GameType.SPECTATOR);
                    at[0] = p.blockPosition().north(4).above();
                });
            });
            then(10, () -> {});
            others(at);
            finish();
            return;
        }
        SoulCoreBlockEntity[] core = new SoulCoreBlockEntity[1];
        BlockPos[] at = new BlockPos[1];
        then(30, () -> {
            resize(1920, 1080, 2);
            Minecraft.getInstance().options.hideGui = true;
            server(p -> {
                p.serverLevel().setDayTime(18000);
                p.setGameMode(GameType.SPECTATOR);
                p.connection.teleport(p.getX(), p.getY() + 1, p.getZ(), 180, 12);
                BlockPos c = at[0] = p.blockPosition().north(4).above();
                for (int x = -5; x <= 5; x++) for (int y = -3; y <= 3; y++) for (int z = -2; z <= 2; z++) p.level().setBlockAndUpdate(c.offset(x, y, z), Blocks.AIR.defaultBlockState());
                for (int x = -5; x <= 5; x++) for (int z = -2; z <= 1; z++) p.level().setBlockAndUpdate(c.offset(x, -3, z), Blocks.POLISHED_DEEPSLATE.defaultBlockState());
                p.level().setBlockAndUpdate(c.offset(-3, -2, 0), MachineContent.LEYLINE.get().defaultBlockState());
                p.level().setBlockAndUpdate(c.offset(-3, 0, 0), MachineGameTests.facing(MachineContent.EXTRACTOR.get(), Direction.DOWN));
                p.level().setBlockAndUpdate(c.offset(4, -1, 0), MachineContent.SOUL_COLLECTOR.get().defaultBlockState());
                p.level().setBlockAndUpdate(c, SoulCoreContent.SOUL_CORE.get().defaultBlockState());
                core[0] = (SoulCoreBlockEntity) p.level().getBlockEntity(c);
                if (!MachineContent.CREATE) return;
                p.level().setBlockAndUpdate(c.offset(3, 0, 0), MachineGameTests.facing(BuiltInRegistries.BLOCK.get(ScorchedSkills.id("arcana_dyno")), Direction.EAST));
                p.level().setBlockAndUpdate(c.offset(1, 0, 0), BuiltInRegistries.BLOCK.get(ScorchedSkills.id("arcana_combuster")).defaultBlockState());
            });
        });
        then(60, () -> {
            picture("machines_idle");
            server(p -> core[0].items().setStackInSlot(SoulCoreBlockEntity.FUEL, new ItemStack(ItemsRegistry.SOURCE_GEM.get(), 32)));
        });
        for (int i = 1; i <= 3; i++) {
            String name = "machines_running_" + i;
            then(i == 1 ? 60 : 9, () -> picture(name));
        }
        then(1, () -> server(p -> p.connection.teleport(at[0].getX() + 0.5, at[0].getY() - 0.6, at[0].getZ() + 2.6, 180, 15)));
        then(20, () -> picture("core_close"));
        then(1, () -> server(p -> p.connection.teleport(at[0].getX() - 1.5, at[0].getY() - 1.3, at[0].getZ() + 2.4, 140, 15)));
        then(20, () -> picture("extractor_close"));
        // The three marks side by side, working.
        then(1, () -> server(p -> {
            BlockPos c = at[0].above(4);
            Block[] marks = {SoulCoreContent.SOUL_CORE.get(), SoulCoreContent.SOUL_CORE_MARK_2.get(), SoulCoreContent.SOUL_CORE_MARK_3.get()};
            for (int i = 0; i < 3; i++) {
                BlockPos to = c.east(i * 2 - 2);
                p.level().setBlockAndUpdate(to, marks[i].defaultBlockState());
                ((SoulCoreBlockEntity) p.level().getBlockEntity(to)).items().setStackInSlot(SoulCoreBlockEntity.FUEL, new ItemStack(ItemsRegistry.SOURCE_GEM.get(), 12));
            }
            p.connection.teleport(c.getX() + 0.5, c.getY() - 0.6, c.getZ() + 4, 180, 12);
        }));
        then(50, () -> picture("core_marks"));
        // An Extractor rig, first as a plan around a half-built frame, then whole, idle and working.
        then(1, () -> server(p -> {
            BlockPos c = at[0].offset(0, 1, 12);
            for (BlockPos b : BlockPos.betweenClosed(c.offset(-5, -4, -4), c.offset(5, 5, 6))) p.level().setBlockAndUpdate(b, Blocks.AIR.defaultBlockState());
            for (BlockPos b : BlockPos.betweenClosed(c.offset(-5, -4, -4), c.offset(5, -4, 6))) p.level().setBlockAndUpdate(b, Blocks.POLISHED_DEEPSLATE.defaultBlockState());
            p.level().setBlockAndUpdate(c.below(3), MachineContent.LEYLINE.get().defaultBlockState());
            p.level().setBlockAndUpdate(c, MachineGameTests.facing(MachineContent.EXTRACTOR.get(), Direction.DOWN));
            RigShape.forEach(c, Direction.DOWN, (b, part) -> {
                if (b.getY() < c.getY()) p.level().setBlockAndUpdate(b, RigPartBlock.original(part).defaultBlockState());
            });
            p.setGameMode(GameType.CREATIVE);
            p.getAbilities().flying = true;
            p.onUpdateAbilities();
            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(MagitekContent.SOUL_IRON_CASING.asItem()));
            p.connection.teleport(c.getX() + 0.5, c.getY() - 0.1, c.getZ() + 4.3, 180, 15);
        }));
        then(40, () -> picture("rig_plan"));
        then(1, () -> server(p -> {
            BlockPos c = at[0].offset(0, 1, 12);
            RigShape.forEach(c, Direction.DOWN, (b, part) -> p.level().setBlockAndUpdate(b, RigPartBlock.original(part).defaultBlockState()));
            p.setGameMode(GameType.SPECTATOR);
            p.connection.teleport(c.getX() + 3.6, c.getY() + 0.2, c.getZ() + 4.6, 142, 18);
        }));
        then(60, () -> {
            picture("rig_idle");
            server(p -> {
                BlockPos c = at[0].offset(0, 1, 12);
                expect("the frame joined", p.level().getBlockState(c).getValue(Extractor.FORMED));
                p.level().setBlockAndUpdate(c.above(2), SoulCoreContent.SOUL_CORE_MARK_2.get().defaultBlockState());
                ((SoulCoreBlockEntity) p.level().getBlockEntity(c.above(2))).items().setStackInSlot(SoulCoreBlockEntity.FUEL, new ItemStack(ItemsRegistry.SOURCE_GEM.get(), 12));
            });
        });
        for (int i = 1; i <= 3; i++) {
            String name = "rig_running_" + i;
            then(i == 1 ? 60 : 9, () -> picture(name));
        }
        then(1, () -> server(p -> {
            BlockPos c = at[0].offset(0, 1, 12);
            p.connection.teleport(c.getX() + 1.9, c.getY() - 3.2, c.getZ() + 3.2, 150, -12);
        }));
        then(20, () -> picture("rig_claw"));
        // A Soul Collector: alone with a plan of its pylons, then with all four, and while something dies nearby.
        then(1, () -> server(p -> {
            BlockPos c = at[0].offset(0, 1, 12);
            for (BlockPos b : BlockPos.betweenClosed(c.offset(-5, -3, -4), c.offset(5, 5, 6))) p.level().setBlockAndUpdate(b, Blocks.AIR.defaultBlockState());
            BlockPos collector = c.below(3);
            p.level().setBlockAndUpdate(collector, MachineContent.SOUL_COLLECTOR.get().defaultBlockState());
            ((SoulCollectorBlockEntity) p.level().getBlockEntity(collector)).output().make(2500);
            p.level().setBlockAndUpdate(collector.offset(-2, 0, -2), MagitekContent.SOUL_IRON_CASING.get().defaultBlockState());
            p.setGameMode(GameType.CREATIVE);
            p.getAbilities().flying = true;
            p.onUpdateAbilities();
            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(MagitekContent.SOUL_IRON_LAMP.asItem()));
            // Close enough to look at the Collector.
            p.connection.teleport(collector.getX() + 0.5, collector.getY() + 0.9, collector.getZ() + 4.2, 180, 28);
        }));
        then(40, () -> picture("collector_plan"));
        then(1, () -> server(p -> {
            BlockPos collector = at[0].offset(0, -2, 12);
            PylonBlock.plan(collector).forEach((b, block) -> p.level().setBlockAndUpdate(b, block.defaultBlockState()));
            p.setGameMode(GameType.SPECTATOR);
            p.connection.teleport(collector.getX() + 3.6, collector.getY() + 1.2, collector.getZ() + 5, 145, 24);
        }));
        then(60, () -> {
            picture("collector_pylons_1");
            server(p -> {
                BlockPos collector = at[0].offset(0, -2, 12);
                expect("the pylons joined", p.level().getBlockState(collector).getValue(SoulCollectorBlock.FORMED));
                p.connection.teleport(collector.getX() + 1.9, collector.getY() + 0.3, collector.getZ() + 2.1, 138, 32);
            });
        });
        then(20, () -> picture("collector_close"));
        if (MachineContent.CREATE) {
            // A single Dyno next to a turbine of three, idle and then turning a shaft.
            then(1, () -> server(p -> {
                BlockPos c = at[0].offset(0, 1, 12);
                for (BlockPos b : BlockPos.betweenClosed(c.offset(-5, -3, -4), c.offset(5, 5, 6))) p.level().setBlockAndUpdate(b, Blocks.AIR.defaultBlockState());
                Block dyno = BuiltInRegistries.BLOCK.get(ScorchedSkills.id("arcana_dyno")), shaft = BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath("create", "shaft"));
                for (int x : new int[]{-4, -1, 0, 1}) p.level().setBlockAndUpdate(c.offset(x, -2, 0), MachineGameTests.facing(dyno, Direction.EAST));
                for (int x : new int[]{-3, 2, 3}) p.level().setBlockAndUpdate(c.offset(x, -2, 0), shaft.defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.X));
                p.connection.teleport(c.getX() + 0.5, c.getY() - 1.9, c.getZ() + 4.4, 180, 16);
            }));
            then(40, () -> {
                picture("turbine_idle");
                server(p -> {
                    BlockPos c = at[0].offset(0, 1, 12);
                    for (int x : new int[]{-4, 0}) {
                        p.level().setBlockAndUpdate(c.offset(x, -2, -1), SoulCoreContent.SOUL_CORE.get().defaultBlockState());
                        ((SoulCoreBlockEntity) p.level().getBlockEntity(c.offset(x, -2, -1))).items().setStackInSlot(SoulCoreBlockEntity.FUEL, new ItemStack(ItemsRegistry.SOURCE_GEM.get(), 12));
                    }
                });
            });
            for (int i = 1; i <= 3; i++) {
                String name = "turbine_running_" + i;
                then(i == 1 ? 60 : 1, () -> picture(name));
            }
            then(1, () -> server(p -> {
                BlockPos c = at[0].offset(0, 1, 12);
                p.connection.teleport(c.getX() - 1.6, c.getY() - 2.2, c.getZ() + 2.4, 215, 18);
            }));
            then(20, () -> picture("turbine_back"));
            // A Combuster under a basin next to nine under a boiler, cold, then burning, then with superheat.
            then(1, () -> server(p -> {
                BlockPos c = at[0].offset(0, 1, 12);
                for (BlockPos b : BlockPos.betweenClosed(c.offset(-5, -3, -4), c.offset(5, 5, 6))) p.level().setBlockAndUpdate(b, Blocks.AIR.defaultBlockState());
                Block combuster = BuiltInRegistries.BLOCK.get(ScorchedSkills.id("arcana_combuster")), tank = BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath("create", "fluid_tank"));
                p.level().setBlockAndUpdate(c.offset(-3, -2, 1), combuster.defaultBlockState());
                p.level().setBlockAndUpdate(c.offset(-3, -1, 1), BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath("create", "basin")).defaultBlockState());
                for (BlockPos b : BlockPos.betweenClosed(c.offset(0, -2, -1), c.offset(2, -2, 1))) {
                    p.level().setBlockAndUpdate(b, combuster.defaultBlockState());
                    p.level().setBlockAndUpdate(b.above(), tank.defaultBlockState());
                }
                p.connection.teleport(c.getX() - 1.3, c.getY() - 1.9, c.getZ() + 4.6, 207, 22);
            }));
            then(40, () -> {
                picture("combusters_idle");
                server(p -> {
                    BlockPos c = at[0].offset(0, 1, 12);
                    p.level().setBlockAndUpdate(c.offset(-3, -3, 1), SoulCoreContent.SOUL_CORE.get().defaultBlockState());
                    for (BlockPos b : BlockPos.betweenClosed(c.offset(0, -3, -1), c.offset(2, -3, 1))) p.level().setBlockAndUpdate(b, SoulCoreContent.SOUL_CORE.get().defaultBlockState());
                    for (BlockPos b : BlockPos.betweenClosed(c.offset(-3, -3, -1), c.offset(2, -3, 1))) {
                        if (p.level().getBlockEntity(b) instanceof SoulCoreBlockEntity soul) soul.items().setStackInSlot(SoulCoreBlockEntity.FUEL, new ItemStack(ItemsRegistry.SOURCE_GEM.get(), 12));
                    }
                });
            });
            for (int i = 1; i <= 2; i++) {
                String name = "combusters_burning_" + i;
                then(i == 1 ? 60 : 9, () -> picture(name));
            }
            // Superheat from close by, and then what is left without the tanks: single Combusters.
            then(1, () -> server(p -> {
                BlockPos c = at[0].offset(0, 1, 12);
                for (BlockPos b : BlockPos.betweenClosed(c.offset(-3, -3, -1), c.offset(2, -3, 1))) {
                    if (p.level().getBlockEntity(b) instanceof SoulCoreBlockEntity soul) soul.items().setStackInSlot(SoulCoreBlockEntity.EFFICIENCY, new ItemStack(SoulCoreContent.SUPERHEAT_UPGRADE.get()));
                }
                p.connection.teleport(c.getX() + 3.6, c.getY() - 2.6, c.getZ() + 3.2, 135, 12);
            }));
            then(40, () -> picture("combusters_superheat"));
            then(1, () -> server(p -> {
                BlockPos c = at[0].offset(0, 1, 12);
                for (BlockPos b : BlockPos.betweenClosed(c.offset(-3, -1, -1), c.offset(2, -1, 1))) p.level().setBlockAndUpdate(b, Blocks.AIR.defaultBlockState());
                p.connection.teleport(c.getX() - 0.5, c.getY() - 0.4, c.getZ() + 4.2, 195, 38);
            }));
            then(40, () -> picture("combusters_apart"));
        }
        // The fuel machines: a Refiner next to a Refinery, first with blocks missing, then at work.
        then(1, () -> server(p -> {
            BlockPos c = at[0].above(9);
            p.serverLevel().setDayTime(6000);
            for (int x = -4; x <= 4; x++) for (int z = -3; z <= 3; z++) p.level().setBlockAndUpdate(c.offset(x, -1, z), Blocks.POLISHED_DEEPSLATE.defaultBlockState());
            p.level().setBlockAndUpdate(c.west(), FuelContent.REFINERY.get().defaultBlockState());
            RefineryShape.forEach(c.west(), (pos, part) -> {
                if (pos.getY() == c.getY() && pos.getZ() <= c.getZ()) p.level().setBlockAndUpdate(pos, RefineryPartBlock.original(part).defaultBlockState());
            });
            p.level().setBlockAndUpdate(c.east(3), FuelContent.REFINER.get().defaultBlockState());
            p.level().setBlockAndUpdate(c.east(3).above(), FuelContent.REFINER.get().defaultBlockState().setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.UPPER));
            for (int x : new int[]{1, 2}) {
                p.level().setBlockAndUpdate(c.east(x), SoulCoreContent.SOUL_CORE_MARK_2.get().defaultBlockState());
                ((SoulCoreBlockEntity) p.level().getBlockEntity(c.east(x))).items().setStackInSlot(SoulCoreBlockEntity.FUEL, new ItemStack(ItemsRegistry.SOURCE_GEM.get(), 32));
            }
            // Close enough to look at the Refinery block, which shows what is missing. Spectators only see the first picture of it that way.
            p.setGameMode(GameType.CREATIVE);
            p.getAbilities().flying = true;
            p.onUpdateAbilities();
            p.connection.teleport(c.getX() - 0.5, c.getY(), c.getZ() + 4.5, 180, 17);
        }));
        then(30, () -> picture("refinery_plan"));
        then(1, () -> server(p -> {
            BlockPos c = at[0].above(9);
            RefineryShape.forEach(c.west(), (pos, part) -> p.level().setBlockAndUpdate(pos, RefineryPartBlock.original(part).defaultBlockState()));
            ((RefineryBlockEntity) p.level().getBlockEntity(c.west())).tanks().fill(new FluidStack(FuelContent.ARCANOJET.still().get(), 12000), IFluidHandler.FluidAction.EXECUTE);
            ((RefineryBlockEntity) p.level().getBlockEntity(c.west())).output().make(7000);
            ((RefinerBlockEntity) p.level().getBlockEntity(c.east(3))).output().make(4500);
            p.setGameMode(GameType.SPECTATOR);
            p.connection.teleport(c.getX() + 3.5, c.getY() + 2, c.getZ() + 6.5, 150, 18);
        }));
        for (int i = 1; i <= 3; i++) {
            String name = "refinery_running_" + i;
            then(i == 1 ? 80 : 9, () -> picture(name));
        }
        then(1, () -> server(p -> {
            p.serverLevel().setDayTime(18000);
            p.connection.teleport(at[0].getX() + 3.5, at[0].getY() + 8.6, at[0].getZ() + 3.2, 180, 10);
        }));
        then(30, () -> picture("refiner_close"));
        others(at);
        finish();
    }

    /** The parts that need nothing from before them. Each has a name for -Ponly. */
    private static void others(BlockPos[] at) {
        if (ModList.get().isLoaded("sable") && plays("lifts")) lifts(at);
        if (plays("defense")) defense(at);
        if (plays("weapons")) weapons(at);
        if (plays("gear")) gear(at);
    }

    private static boolean plays(String part) {
        return ONLY.isEmpty() || ONLY.contains(part);
    }

    /** A ship on a Lift Keel and a sled on Hover Skids, both in the air. */
    private static void lifts(BlockPos[] at) {
        then(1, () -> server(p -> {
            BlockPos c = at[0].above(20);
            p.serverLevel().setDayTime(6000);
            for (int x = -8; x <= 8; x++) for (int z = -5; z <= 5; z++) p.level().setBlockAndUpdate(c.offset(x, -1, z), Blocks.POLISHED_DEEPSLATE.defaultBlockState());
            for (BlockPos pos : BlockPos.betweenClosed(c.offset(-6, 1, -1), c.offset(-2, 1, 1))) p.level().setBlockAndUpdate(pos, Blocks.SPRUCE_PLANKS.defaultBlockState());
            for (int x = -6; x <= -2; x++) p.level().setBlockAndUpdate(c.offset(x, 0, 0), LiftContent.KEEL.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST));
            p.level().setBlockAndUpdate(c.offset(-4, 0, -1), Blocks.REDSTONE_BLOCK.defaultBlockState());
            // So that it stays where it is on a full signal.
            SkillsConfig.KEEL_HEIGHT.set(Mth.clamp((c.getY() + 0.5 - KeelBlockEntity.seaLevel(p.level())) / 5, 0.1, 1000));
            for (BlockPos pos : BlockPos.betweenClosed(c.offset(2, 1, -1), c.offset(5, 1, 1))) p.level().setBlockAndUpdate(pos, MagitekContent.CONDUIT_PLATE.get().defaultBlockState());
            for (int x : new int[]{2, 5}) for (int z : new int[]{-1, 1}) p.level().setBlockAndUpdate(c.offset(x, 0, z), LiftContent.SKID.get().defaultBlockState());
            for (BlockPos to : new BlockPos[]{c.offset(-4, 1, 0), c.offset(3, 2, 0)}) {
                p.level().setBlockAndUpdate(to, SoulCoreContent.SOUL_CORE.get().defaultBlockState());
                ((SoulCoreBlockEntity) p.level().getBlockEntity(to)).items().setStackInSlot(SoulCoreBlockEntity.FUEL, new ItemStack(ItemsRegistry.SOURCE_GEM.get(), 32));
            }
            p.connection.teleport(c.getX() + 0.5, c.getY() + 1.5, c.getZ() + 8.5, 180, 10);
        }));
        then(20, () -> server(p -> {
            BlockPos c = at[0].above(20);
            for (BlockPos[] ship : new BlockPos[][]{{c.offset(-6, 0, -1), c.offset(-1, 1, 1)}, {c.offset(2, 0, -1), c.offset(5, 2, 1)}}) {
                p.server.getCommands().performPrefixedCommand(p.createCommandSourceStack().withPermission(4), "sable assemble area %d %d %d %d %d %d".formatted(
                        ship[0].getX(), ship[0].getY(), ship[0].getZ(), ship[1].getX(), ship[1].getY(), ship[1].getZ()));
            }
        }));
        // Out from under the keel, so that it can be seen to hold its ship up.
        then(20, () -> server(p -> {
            for (int x = -8; x <= -1; x++) for (int z = -5; z <= 5; z++) p.level().setBlockAndUpdate(at[0].offset(x, 19, z), Blocks.AIR.defaultBlockState());
        }));
        for (int i = 1; i <= 2; i++) {
            String name = "lifts_" + i;
            then(i == 1 ? 80 : 9, () -> picture(name));
        }
        then(1, () -> server(p -> p.connection.teleport(at[0].getX() - 1.5, at[0].getY() + 17.5, at[0].getZ() + 3.5, 140, 0)));
        for (int i = 1; i <= 3; i++) {
            String name = "lift_keel_close" + (i == 1 ? "" : "_" + i);
            then(i == 1 ? 20 : 7, () -> picture(name));
        }
        // Its two ends.
        then(1, () -> server(p -> p.connection.teleport(at[0].getX() + 1.6, at[0].getY() + 18.9, at[0].getZ() + 2.0, 125, 0)));
        then(20, () -> picture("lift_keel_front"));
        then(1, () -> server(p -> p.connection.teleport(at[0].getX() - 7.9, at[0].getY() + 18.9, at[0].getZ() + 0.5, -90, 0)));
        then(20, () -> picture("lift_keel_back"));
        then(1, () -> server(p -> p.connection.teleport(at[0].getX() + 1.5, at[0].getY() + 19.2, at[0].getZ() + 3.8, 215, 0)));
        then(20, () -> picture("hover_skid_close"));
        then(1, () -> server(p -> SkillsConfig.KEEL_HEIGHT.set(SkillsConfig.KEEL_HEIGHT.getDefault())));
    }

    /** A wall that is hit and breaks, an Interceptor that shoots, and a Veil Projector. */
    private static void defense(BlockPos[] at) {
        then(1, () -> server(p -> {
            BlockPos c = at[0].above(40);
            p.serverLevel().setDayTime(6000);
            for (int x = -8; x <= 8; x++) for (int z = -5; z <= 14; z++) p.level().setBlockAndUpdate(c.offset(x, -1, z), Blocks.POLISHED_DEEPSLATE.defaultBlockState());
            for (int x = -1; x <= 1; x++) {
                p.level().setBlockAndUpdate(c.offset(x, 0, 0), BarrierBlock.facing(DefenseContent.BARRIER.get().defaultBlockState(), Direction.SOUTH, Direction.Axis.X));
            }
            p.level().setBlockAndUpdate(c.offset(3, 0, -1), DefenseContent.INTERCEPTOR.get().defaultBlockState());
            p.level().setBlockAndUpdate(c.offset(-3, 0, -1), DefenseContent.VEIL.get().defaultBlockState());
            for (int x : new int[]{0, 3, -3}) {
                BlockPos to = c.offset(x, 0, x == 0 ? -1 : -2);
                p.level().setBlockAndUpdate(to, SoulCoreContent.SOUL_CORE.get().defaultBlockState());
                ((SoulCoreBlockEntity) p.level().getBlockEntity(to)).items().setStackInSlot(SoulCoreBlockEntity.FUEL, new ItemStack(ItemsRegistry.SOURCE_GEM.get(), 32));
            }
            p.connection.teleport(c.getX() + 5.5, c.getY() + 2.5, c.getZ() + 10.5, 150, 5);
        }));
        then(60, () -> picture("barrier_up"));
        then(1, () -> server(p -> wallHit(p, at[0].above(40), 45)));
        then(5, () -> picture("barrier_hit"));
        then(1, () -> server(p -> p.connection.teleport(at[0].getX() + 2.5, at[0].getY() + 40.5, at[0].getZ() + 5.5, 155, 10)));
        then(20, () -> picture("barrier_close"));
        then(1, () -> server(p -> p.connection.teleport(at[0].getX() + 5.5, at[0].getY() + 40.2, at[0].getZ() + 2.5, 145, 15)));
        then(20, () -> server(p -> {
            LargeFireball ball = EntityType.FIREBALL.create(p.level());
            ball.setPos(at[0].getX() + 0.5, at[0].getY() + 44, at[0].getZ() - 5.5);
            ball.setDeltaMovement(0.02, -0.02, 0.05);
            p.level().addFreshEntity(ball);
        }));
        then(3, () -> picture("interceptor_shot"));
        then(1, () -> server(p -> p.connection.teleport(at[0].getX() - 4.5, at[0].getY() + 40.2, at[0].getZ() + 2, 205, 20)));
        then(20, () -> picture("veil_close"));
        then(1, () -> server(p -> p.connection.teleport(at[0].getX() + 5.5, at[0].getY() + 42.5, at[0].getZ() + 10.5, 150, 5)));
        then(20, () -> server(p -> wallHit(p, at[0].above(40), 1000)));
        then(4, () -> picture("barrier_breaks"));
        then(40, () -> picture("barrier_down"));
    }

    /** All mounted weapons at work, with the player as the gunner. */
    private static void weapons(BlockPos[] at) {
        then(1, () -> server(p -> {
            Level level = p.level();
            BlockPos c = at[0].above(60);
            p.getAbilities().flying = true;
            p.onUpdateAbilities();
            for (int x = -8; x <= 8; x++) for (int z = -8; z <= 30; z++) level.setBlockAndUpdate(c.offset(x, -1, z), Blocks.POLISHED_DEEPSLATE.defaultBlockState());
            for (int x : new int[]{-2, 2}) level.setBlockAndUpdate(c.offset(x, 0, 0), WeaponContent.REPEATER.get().defaultBlockState().setValue(RepeaterBlock.FRONT, Direction.SOUTH));
            for (int i = 0; i < 5; i++) level.setBlockAndUpdate(c.offset(5, 0, -i), WeaponContent.LANCE.get().defaultBlockState().setValue(LanceBlock.FACING, Direction.SOUTH));
            for (BlockPos to : BlockPos.betweenClosed(c.offset(-7, 0, -2), c.offset(-6, 0, -1))) level.setBlockAndUpdate(to, WeaponContent.MORTAR.get().defaultBlockState().setValue(MortarBlock.FACING, Direction.SOUTH));
            level.setBlockAndUpdate(c.offset(0, 0, -2), WeaponContent.FIRE_CONTROL.get().defaultBlockState().setValue(FireControlBlock.FACING, Direction.SOUTH));
            for (int[] to : new int[][]{{-2, 0}, {2, 0}, {5, -4}, {-6, -2}, {0, -2}}) {
                // In the floor, since weapons take Arcana from below.
                level.setBlockAndUpdate(c.offset(to[0], -1, to[1]), SoulCoreContent.SOUL_CORE.get().defaultBlockState());
                ((SoulCoreBlockEntity) level.getBlockEntity(c.offset(to[0], -1, to[1]))).items().setStackInSlot(SoulCoreBlockEntity.FUEL, new ItemStack(ItemsRegistry.SOURCE_GEM.get(), 64));
            }
            p.connection.teleport(c.getX() + 7.5, c.getY() + 3, c.getZ() + 6.5, 135, 12);
            // Their undersides, high above.
            Block[] weapons = {WeaponContent.REPEATER.get(), WeaponContent.FIRE_CONTROL.get(), WeaponContent.MORTAR.get(), WeaponContent.LANCE.get()};
            for (int i = 0; i < weapons.length; i++) level.setBlockAndUpdate(c.offset(i * 2 - 3, 14, 0), weapons[i].defaultBlockState());
        }));
        then(100, () -> picture("weapons"));
        then(1, () -> server(p -> p.connection.teleport(at[0].getX() + 0.5, at[0].getY() + 69, at[0].getZ() + 3.5, 180, -48)));
        then(20, () -> picture("weapons_from_below"));
        int[][] close = {{-1, 1, 3, 155, 15}, {8, 1, 1, 110, 10}, {-3, 2, 2, 135, 25}, {2, 1, -4, 50, 15}};
        String[] names = {"soul_repeater_close", "arcana_lance_close", "gravity_mortar_close", "fire_control_close"};
        for (int i = 0; i < close.length; i++) {
            int[] from = close[i];
            String name = names[i];
            then(1, () -> server(p -> p.connection.teleport(at[0].getX() + from[0] + 0.5, at[0].getY() + 60.2 + from[1] - 1, at[0].getZ() + from[2] + 0.5, from[3], from[4])));
            then(20, () -> picture(name));
        }
        // From the side, all of them on a signal.
        then(1, () -> server(p -> p.connection.teleport(at[0].getX() + 8.5, at[0].getY() + 64, at[0].getZ() + 9.5, 125, 20)));
        then(20, () -> server(p -> {
            for (int[] to : new int[][]{{-2, 0, -1}, {2, 0, -1}, {5, -1, -2}, {-6, -1, -1}}) p.level().setBlockAndUpdate(at[0].offset(to[0], 60 + to[1], to[2]), Blocks.REDSTONE_BLOCK.defaultBlockState());
        }));
        then(5, () -> picture("weapons_firing"));
        then(35, () -> picture("arcana_lance_charging"));
        for (int i = 0; i < 6; i++) {
            int shot = i;
            then(i == 0 ? 20 : 3, () -> picture("arcana_lance_shot_" + shot));
        }
        // In the seat: the attack button is held, as if by the player.
        then(1, () -> server(p -> {
            // Husks vanish on peaceful, and of a spectator only the head shows.
            p.server.setDifficulty(Difficulty.EASY, true);
            p.setGameMode(GameType.CREATIVE);
            BlockPos station = at[0].offset(0, 60, -2);
            p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            for (int x : new int[]{-3, 0, 3}) {
                Mob husk = EntityType.HUSK.create(p.level());
                husk.setPos(Vec3.atBottomCenterOf(at[0].offset(x, 60, 22)));
                husk.setNoAi(true);
                husk.getAttribute(Attributes.MAX_HEALTH).setBaseValue(400);
                husk.setHealth(400);
                p.level().addFreshEntity(husk);
            }
            p.level().getBlockState(station).useWithoutItem(p.level(), p, new BlockHitResult(Vec3.atCenterOf(station), Direction.UP, station, false));
        }));
        then(20, () -> {
            Minecraft.getInstance().player.setXRot(2);
            picture("gunner_view");
            expect("the player sits at the Fire Control", Minecraft.getInstance().player.getVehicle() instanceof GunnerSeat);
        });
        then(1, () -> Minecraft.getInstance().options.keyAttack.setDown(true));
        for (int i = 0; i < 4; i++) {
            int shot = i;
            then(i == 0 ? 15 : 35, () -> picture("gunner_fires_" + shot));
        }
        then(1, () -> {
            Minecraft.getInstance().options.keyAttack.setDown(false);
            Minecraft.getInstance().options.setCameraType(CameraType.THIRD_PERSON_BACK);
        });
        then(10, () -> picture("gunner_from_behind"));
        then(1, () -> {
            Minecraft.getInstance().options.setCameraType(CameraType.FIRST_PERSON);
            server(p -> {
                p.stopRiding();
                p.setGameMode(GameType.SPECTATOR);
                p.server.setDifficulty(Difficulty.PEACEFUL, true);
            });
        });
    }

    /** The three guns in the hand: held, aimed, fired and reloaded with the player's own mana, then the ExoSuit on its core. */
    private static void gear(BlockPos[] at) {
        then(1, () -> server(p -> {
            BlockPos c = at[0].above(90);
            for (int x = -10; x <= 10; x++) for (int z = -10; z <= 20; z++) p.level().setBlockAndUpdate(c.offset(x, -1, z), Blocks.POLISHED_DEEPSLATE.defaultBlockState());
            p.serverLevel().setDayTime(6000);
            p.setGameMode(GameType.SURVIVAL);
            p.getInventory().clearContent();
            p.getAttribute(PerkAttributes.MAX_MANA).setBaseValue(900);
            p.connection.teleport(c.getX() + 0.5, c.getY(), c.getZ() - 4.5, 0, 0);
        }));
        // The hand only shows together with the rest of the screen.
        then(1, () -> Minecraft.getInstance().options.hideGui = false);
        Item[] guns = {GearContent.VESPER.get(), GearContent.COVENANT.get(), GearContent.RELIQUARY.get()};
        for (Item gun : guns) {
            String name = BuiltInRegistries.ITEM.getKey(gun).getPath();
            then(1, () -> server(p -> {
                ItemStack stack = new ItemStack(gun);
                CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putInt("AmmoCount", 2));
                p.setItemInHand(InteractionHand.MAIN_HAND, stack);
                Mana.set(p, 500);
            }));
            then(40, () -> picture(name + "_held"));
            then(1, () -> hold(false, true));
            then(20, () -> picture(name + "_aimed"));
            then(1, () -> hold(false, false));
            boolean charged = gun == guns[2];
            then(20, () -> hold(true, true));
            if (charged) then(20, () -> picture(name + "_charging"));
            for (int i = 0; i < 5; i++) {
                int frame = i;
                then(i == 0 ? charged ? 4 : 0 : 2, () -> {
                    if (frame == 1) hold(true, false);
                    picture(name + "_shot_" + frame);
                });
            }
            then(30, () -> expect(name + " fired once", ScorchedGunsCompat.loadedAmmo(Minecraft.getInstance().player.getMainHandItem()) == 1));
            then(1, () -> reloadKey(1));
            then(1, () -> reloadKey(0));
            for (int i = 0; i < 8; i++) {
                int frame = i;
                then(6, () -> picture(name + "_reload_" + frame));
            }
            then(110, () -> {
                ItemStack stack = Minecraft.getInstance().player.getMainHandItem();
                expect(name + " is full again: " + ScorchedGunsCompat.loadedAmmo(stack), ScorchedGunsCompat.loadedAmmo(stack) == ScorchedGunsCompat.magazineSize(stack));
                expect(name + " took mana: " + Mana.amount(Minecraft.getInstance().player), Mana.amount(Minecraft.getInstance().player) < 560); // It has come back in part since.
                picture(name + "_loaded");
                Minecraft.getInstance().options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            });
            then(10, () -> {
                picture(name + "_third_person");
                Minecraft.getInstance().options.setCameraType(CameraType.THIRD_PERSON_BACK);
                // Turned away from the camera's side, to show the gun.
                Minecraft.getInstance().player.setXRot(20);
            });
            then(10, () -> {
                picture(name + "_from_behind");
                Minecraft.getInstance().player.setXRot(0);
                Minecraft.getInstance().options.setCameraType(CameraType.FIRST_PERSON);
            });
        }
        then(1, () -> server(p -> {
            p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            Item[] shown = {guns[0], guns[1], guns[2], GearContent.SOUL_EXO_SUIT_CORE.get(), GearContent.MANA_CHARGE.get()};
            for (int i = 0; i < shown.length; i++) {
                p.getInventory().setItem(i + 1, new ItemStack(shown[i]));
                // On the wall ahead, in item frames.
                BlockPos wall = at[0].offset(2 - i, 91, 0);
                p.level().setBlockAndUpdate(wall, Blocks.SMOOTH_STONE.defaultBlockState());
                ItemFrame frame = new ItemFrame(p.level(), wall.north(), Direction.NORTH);
                frame.setItem(new ItemStack(shown[i]));
                p.level().addFreshEntity(frame);
                if (i >= guns.length) continue;
                ArmorStand holder = new ArmorStand(p.level(), wall.getX() + 0.5 + 2 * (1 - i), wall.getY() - 1, wall.getZ() - 2.5);
                holder.setShowArms(true);
                holder.setYRot(60);
                holder.setRightArmPose(new Rotations(-90, 0, 0));
                holder.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(shown[i]));
                p.level().addFreshEntity(holder);
            }
            ItemStack suit = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("scguns", "exo_suit_chestplate")));
            ExoSuitData.setUpgradeInSlot(suit, 0, new ItemStack(GearContent.SOUL_EXO_SUIT_CORE.get()));
            p.setItemSlot(EquipmentSlot.CHEST, suit);
            Mana.set(p, 500);
        }));
        then(100, () -> {
            expect("the ExoSuit is charged", ScorchedGunsCompat.exoSuitCore(Minecraft.getInstance().player).getBarWidth() == 13);
            picture("gear_icons");
            Minecraft.getInstance().setScreen(new InventoryScreen(Minecraft.getInstance().player));
        });
        then(10, () -> picture("gear_inventory"));
        for (int i = 0; i < 4; i++) {
            ItemStack stack = new ItemStack(i < 3 ? guns[i] : GearContent.SOUL_EXO_SUIT_CORE.get());
            String name = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
            then(1, () -> Minecraft.getInstance().setScreen(new Screen(Component.empty()) {
                @Override
                public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
                    super.render(g, mouseX, mouseY, partialTick);
                    g.renderTooltip(font, stack, 10, 30);
                }
            }));
            then(12, () -> picture(name + "_tooltip"));
        }
        then(1, () -> {
            Minecraft.getInstance().setScreen(null);
            Minecraft.getInstance().options.hideGui = true;
            server(p -> p.setGameMode(GameType.SPECTATOR));
        });
    }

    private static void hold(boolean left, boolean down) {
        var options = Minecraft.getInstance().options;
        var key = (left ? options.keyAttack : options.keyUse).getKey();
        KeyMapping.set(key, down);
        if (down) KeyMapping.click(key);
    }

    private static void reloadKey(int action) {
        Minecraft mc = Minecraft.getInstance();
        mc.keyboardHandler.keyPress(mc.getWindow().getWindow(), KeyBinds.KEY_RELOAD.getKey().getValue(), 0, action, 0);
    }

    private static void wallHit(ServerPlayer p, BlockPos c, float damage) {
        Vec3 from = Vec3.atCenterOf(c).add(1, 1.5, 6);
        Barriers.Crossing wall = Barriers.between(p.level(), from, from.add(0, 0, -6));
        if (wall != null) wall.absorb(damage);
        else ScorchedSkills.LOGGER.error("DEMO there is no wall to hit");
    }

    private static void finish() {
        then(20, () -> {
            ScorchedSkills.LOGGER.info("DEMO RESULT: {}", FAILURES.isEmpty() ? "PASS" : "FAIL " + FAILURES);
            Minecraft.getInstance().stop();
        });
    }

    /** The skill screen with the mouse held over one talent, or over a tree's name when the talent is empty. */
    private static final class HoverScreen extends SkillTreeScreen {
        private final String want;
        private boolean found;
        private int atX, atY;

        HoverScreen(String tree, String node) {
            want = "Target[tree=" + ScorchedSkills.id(tree) + ", node=" + (node.isEmpty() ? "null" : node) + "]";
        }

        @Override
        public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
            if (!found) find();
            super.render(g, atX, atY, partialTick);
        }

        private void find() {
            try {
                var targetAt = SkillTreeScreen.class.getDeclaredMethod("targetAt", double.class, double.class);
                targetAt.setAccessible(true);
                for (int y = 0; y < height; y += 4) {
                    for (int x = 0; x < width; x += 4) {
                        if (!want.equals(String.valueOf(targetAt.invoke(this, (double) x, (double) y)))) continue;
                        atX = x;
                        atY = y;
                        found = true;
                        return;
                    }
                }
                // Not in view yet: scroll on and look again next frame.
                mouseScrolled(width / 2.0, height / 2.0, -2, 0);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
        }
    }

    /** Where the skill screen thinks the mouse is, so the real one can neither spoil a picture nor has to move. */
    private static int hoverX = -1, hoverY = -1;

    private static final class DemoSkillScreen extends SkillTreeScreen {
        @Override
        public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
            super.render(g, hoverX, hoverY, partialTick);
        }
    }

    /** Points at the middle of an area, or away from everything with null. */
    private static void hover(ScreenRectangle area) {
        hoverX = area == null ? -1 : area.left() + area.width() / 2;
        hoverY = area == null ? -1 : area.top() + area.height() / 2;
    }

    private static SkillTreeScreen skillScreen() {
        return (SkillTreeScreen) Minecraft.getInstance().screen;
    }

    private static void clickOn(ScreenRectangle area) {
        skillScreen().mouseClicked(area.left() + area.width() / 2.0, area.top() + area.height() / 2.0, 0);
    }

    /** Tells the game that the mouse is in the corner, without moving the real one. */
    private static void mouseAway() {
        Minecraft mc = Minecraft.getInstance();
        try {
            var onMove = MouseHandler.class.getDeclaredMethod("onMove", long.class, double.class, double.class);
            onMove.setAccessible(true);
            onMove.invoke(mc.mouseHandler, mc.getWindow().getWindow(), 1.0, 1.0);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void press() {
        Minecraft mc = Minecraft.getInstance();
        for (int action : new int[]{1, 0}) mc.keyboardHandler.keyPress(mc.getWindow().getWindow(), GLFW.GLFW_KEY_J, 0, action, 0);
    }

    static void resize(int width, int height, int guiScale) {
        Minecraft mc = Minecraft.getInstance();
        var window = mc.getWindow();
        GLFW.glfwSetWindowSize(window.getWindow(), width, height);
        mc.options.guiScale().set(guiScale);
        mc.options.forceUnicodeFont().set(false);
        mc.resizeDisplay();
        // The one Minecraft would only pick with Force Unicode Font on.
        if (window.getGuiScale() != guiScale) window.setGuiScale(guiScale);
        expect("window " + width + "x" + height + " at scale " + guiScale + " (" + window.getWidth() + "x" + window.getHeight() + ")",
                window.getWidth() == width && window.getHeight() == height);
    }

    static void then(int wait, Runnable run) {
        STEPS.add(new Step(wait, run));
    }

    static void server(Consumer<ServerPlayer> action) {
        var id = Minecraft.getInstance().player.getUUID();
        var server = Minecraft.getInstance().getSingleplayerServer();
        server.execute(() -> action.accept(server.getPlayerList().getPlayer(id)));
    }

    static void expect(String what, boolean ok) {
        ScorchedSkills.LOGGER.info("DEMO {} {}", ok ? "ok  " : "FAIL", what);
        if (!ok) FAILURES.add(what);
    }

    static void picture(String name) {
        File file = new File(Minecraft.getInstance().gameDirectory, "frames/arcana/" + name + ".png");
        file.getParentFile().mkdirs();
        try (NativeImage image = Screenshot.takeScreenshot(Minecraft.getInstance().getMainRenderTarget())) {
            image.writeToFile(file);
        } catch (Exception e) {
            expect("save " + file, false);
        }
    }
}
