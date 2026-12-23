package net.scorchedskills.gametest;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.scorchedskills.ScorchedSkills;
import net.scorchedskills.client.DualWieldClient;
import net.scorchedskills.event.PlayerEvents;
import net.scorchedskills.network.ModNetwork;
import net.scorchedskills.player.PlayerSkills;
import software.bernie.geckolib.animatable.GeoItem;
import top.ribs.scguns.client.KeyBinds;
import top.ribs.scguns.client.handler.AimingHandler;
import top.ribs.scguns.common.Gun;
import top.ribs.scguns.init.ModSyncedDataKeys;
import top.ribs.scguns.item.GunItem;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * Drives a real client with real key presses: makes a flat world, left and right clicks with a gun in each hand
 * without and with the Akimbo and Akimbo SMGs talents, checks which gun lost ammo after every click, and saves frames for a GIF.
 * Only runs under: gradlew runDualWieldDemo
 */
@EventBusSubscriber(modid = ScorchedSkills.MODID, value = Dist.CLIENT)
public final class DualWieldDemo {
    private static final boolean ON = "dual_wield".equals(System.getProperty("scorched_skills.demo"));
    private static final int AMMO = 6;

    private record Step(int delay, Runnable run) {}

    private static final List<Step> STEPS = new ArrayList<>();
    private static final List<String> FAILURES = new ArrayList<>();
    private static boolean started, prepared;
    private static int step, waited, settle;
    private static File frames;
    private static int frame;
    private static long nextFrame;

    private DualWieldDemo() {}

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Pre event) {
        if (!ON) return;
        Minecraft mc = Minecraft.getInstance();
        if (!started) {
            if (mc.screen instanceof TitleScreen && mc.getOverlay() == null) {
                started = true;
                GameRules rules = new GameRules();
                rules.getRule(GameRules.RULE_DOMOBSPAWNING).set(false, null);
                rules.getRule(GameRules.RULE_DAYLIGHT).set(false, null);
                rules.getRule(GameRules.RULE_WEATHER_CYCLE).set(false, null);
                mc.createWorldOpenFlows().createFreshLevel("dual_wield_" + System.currentTimeMillis(),
                        new LevelSettings("Dual wield demo", GameType.SURVIVAL, false, Difficulty.PEACEFUL, true, rules, WorldDataConfiguration.DEFAULT),
                        new WorldOptions(1L, false, false),
                        r -> r.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions(),
                        mc.screen);
            }
            return;
        }
        if (mc.player == null || mc.level == null || mc.getSingleplayerServer() == null) return;
        // The window may be in the background; Scorched Guns ignores the trigger unless it looks focused.
        mc.setWindowActive(true);
        if (mc.screen != null || mc.getOverlay() != null) {
            if (settle > 100 && mc.screen != null) mc.setScreen(null);
            settle++;
            return;
        }
        if (!mc.mouseHandler.isMouseGrabbed()) mc.mouseHandler.grabMouse();
        if (!prepared) {
            prepared = true;
            plan();
        }
        if (step >= STEPS.size()) return;
        if (waited++ < STEPS.get(step).delay()) return;
        waited = 0;
        STEPS.get(step++).run().run();
    }

    private static void plan() {
        then(30, () -> server(p -> {
            p.getServer().getCommands().performPrefixedCommand(p.createCommandSourceStack().withPermission(4).withSuppressedOutput(), "time set noon");
            p.getServer().getCommands().performPrefixedCommand(p.createCommandSourceStack().withPermission(4).withSuppressedOutput(), "fill ~-6 ~-1 ~9 ~6 ~5 ~9 minecraft:deepslate_bricks");
            p.connection.teleport(p.getX(), p.getY(), p.getZ(), 0f, 0f);
            give(p, "defender_pistol", "defender_pistol");
        }));
        // Without the talent only the main hand fires.
        then(40, () -> { checkAmmo("holding two pistols", AMMO, AMMO); record("no_talent"); });
        then(3, () -> record(null));
        click(true);
        click(true);
        click(false);
        then(6, () -> checkAmmo("2 left clicks and a right without the talent", AMMO - 2, AMMO));

        pair("defender_pistol", "defender_pistol", "pistols");
        pair("sequoia", "sequoia", "magnums");
        pair("greaser_smg", "greaser_smg", "smgs");
        pair("m22_waltz", "defender_pistol", "mixed");
        // Right click still works a lever, unless sneaking.
        then(5, () -> server(p -> {
            give(p, "defender_pistol", "defender_pistol");
            p.serverLevel().setBlockAndUpdate(lever(p).below(), Blocks.STONE.defaultBlockState());
            p.serverLevel().setBlockAndUpdate(lever(p), Blocks.LEVER.defaultBlockState().setValue(LeverBlock.FACE, AttachFace.FLOOR));
            p.connection.teleport(p.getX(), p.getY(), p.getZ(), 0f, 13f);
        }));
        then(20, () -> expect("looking at the lever", Minecraft.getInstance().hitResult instanceof BlockHitResult h
                && Minecraft.getInstance().level.getBlockState(h.getBlockPos()).is(Blocks.LEVER)));
        click(false);
        then(6, () -> {
            checkAmmo("right click on a lever", AMMO, AMMO);
            LocalPlayer p = Minecraft.getInstance().player;
            expect("lever flipped", p.level().getBlockState(lever(p)).getValue(LeverBlock.POWERED));
        });
        then(1, () -> server(p -> {
            p.serverLevel().setBlockAndUpdate(lever(p), Blocks.AIR.defaultBlockState());
            p.serverLevel().setBlockAndUpdate(lever(p).below(), Blocks.AIR.defaultBlockState());
            p.connection.teleport(p.getX(), p.getY(), p.getZ(), 0f, 0f);
            give(p, "defender_pistol", "greaser_smg");
            CustomData.update(DataComponents.CUSTOM_DATA, p.getOffhandItem(), tag -> tag.putInt("AmmoCount", 0));
        }));
        // An empty left gun only clicks: nothing else fires or reloads.
        then(30, () -> {});
        click(true);
        then(6, () -> checkAmmo("left click with an empty left gun", AMMO, 0));
        // Reload with a full right gun fills the left one, and the right one still reloads first when it can.
        then(5, () -> server(p -> {
            give(p, "defender_pistol", "defender_pistol");
            setAmmo(p.getMainHandItem(), 12);
            setAmmo(p.getOffhandItem(), 1);
            ItemStack gun = p.getMainHandItem();
            p.getInventory().add(new ItemStack(Gun.getSelectedProjectileItem(gun, ((GunItem) gun.getItem()).getModifiedGun(gun)), 40));
        }));
        then(35, () -> record("reload"));
        click(true);
        then(12, () -> checkAmmo("left gun emptied", 12, 0));
        pressReload();
        then(20, () -> checkAmmo("halfway through the left reload", 12, 0));
        then(45, () -> {
            checkAmmo("reload with a full right gun", 12, 12);
            expect("reload took 12 rounds", rounds() == 28);
        });
        click(true);
        click(false);
        then(12, () -> { checkAmmo("both fire after the reload", 11, 11); record(null); });
        pressReload();
        then(80, () -> checkAmmo("reload with a right gun that is not full", 12, 11));
        // The left ammo counter stays clear of a full chat and the exosuit text. The window is 480 pixels high, so
        // these give the same layouts as GUI scales 1 to 4 on a 1080p screen, then the narrowest one Minecraft allows.
        then(1, () -> server(p -> p.setItemSlot(EquipmentSlot.CHEST,
                new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("scguns", "exo_suit_chestplate"))))));
        double[] scales = {480 / 1080.0, 960 / 1080.0, 1440 / 1080.0, 1920 / 1080.0, 854 / 320.0};
        for (int i = 0; i < scales.length; i++) {
            double scale = scales[i];
            String name = "scale_" + (i + 1);
            then(1, () -> {
                Minecraft mc = Minecraft.getInstance();
                mc.getWindow().setGuiScale(scale);
                for (int line = 0; line < 12; line++) mc.gui.getChat().addMessage(Component.literal("Chat line " + line + " that is long enough to reach across the left ammo counter"));
            });
            then(30, () -> record(name));
            then(3, () -> { record(null); DualWieldClient.setOffHandReloading(true); });
            then(6, () -> record(name + "_reloading"));
            then(3, () -> { record(null); DualWieldClient.setOffHandReloading(false); });
        }
        then(1, () -> {
            Minecraft.getInstance().resizeDisplay();
            Minecraft.getInstance().gui.getChat().clearMessages(true);
            server(p -> p.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY));
        });
        // Both buttons held at once.
        then(5, () -> server(p -> give(p, "greaser_smg", "greaser_smg")));
        then(35, () -> { record("smgs_held"); hold(true, true); hold(false, true); });
        then(16, () -> { hold(true, false); hold(false, false); });
        then(14, () -> {
            record(null);
            int main = ammo(InteractionHand.MAIN_HAND), off = ammo(InteractionHand.OFF_HAND);
            expect("both buttons held drain both (" + main + ", " + off + ")", main < AMMO - 1 && off < AMMO - 1);
        });
        then(5, () -> {
            ScorchedSkills.LOGGER.info("DEMO RESULT: {}", FAILURES.isEmpty() ? "PASS" : "FAIL " + FAILURES);
            Minecraft.getInstance().stop();
        });
    }

    private static void pair(String main, String off, String name) {
        then(5, () -> server(p -> {
            PlayerSkills.get(p).ranks().put(PlayerSkills.key(ScorchedSkills.id("precision"), "akimbo"), 1);
            PlayerSkills.get(p).ranks().put(PlayerSkills.key(ScorchedSkills.id("assault"), "akimbo_smgs"), 1);
            PlayerEvents.refreshAttributes(p);
            ModNetwork.syncSkills(p);
            give(p, main, off);
        }));
        then(35, () -> {
            LocalPlayer p = Minecraft.getInstance().player;
            expect(name + " animate separately", !main.equals(off)
                    || GeoItem.getId(p.getMainHandItem()) != GeoItem.getId(p.getOffhandItem()));
            record(name);
        });
        // Right, left, then twice each: the button picks the gun, not the order.
        int m = AMMO, o = AMMO;
        for (char side : "RLRRLL".toCharArray()) {
            click(side == 'L');
            if (side == 'L') o--;
            else m--;
            int mainLeft = m, offLeft = o;
            then(3, () -> expect(name + " not aiming", !ModSyncedDataKeys.AIMING.getValue(Minecraft.getInstance().player)
                    && AimingHandler.get().getNormalisedAdsProgress() == 0));
            then(9, () -> checkAmmo(name + " " + side + " click", mainLeft, offLeft));
        }
        then(12, () -> record(null));
    }

    private static void give(ServerPlayer p, String main, String off) {
        p.setItemInHand(InteractionHand.MAIN_HAND, loaded(main));
        p.setItemInHand(InteractionHand.OFF_HAND, loaded(off));
    }

    private static ItemStack loaded(String id) {
        ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("scguns", id)));
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putInt("AmmoCount", AMMO));
        return stack;
    }

    private static void then(int wait, Runnable run) {
        STEPS.add(new Step(wait, run));
    }

    /** Presses a mouse button the way the mouse handler does, and lets go the next tick. */
    private static void click(boolean left) {
        then(2, () -> hold(left, true));
        then(0, () -> hold(left, false));
    }

    private static void hold(boolean left, boolean down) {
        var options = Minecraft.getInstance().options;
        InputConstants.Key key = (left ? options.keyAttack : options.keyUse).getKey();
        KeyMapping.set(key, down);
        if (down) KeyMapping.click(key);
    }

    /** Goes through the keyboard handler, since Scorched Guns listens for the key event. */
    private static void pressReload() {
        then(2, () -> key(1));
        then(1, () -> key(0));
    }

    private static void key(int action) {
        Minecraft mc = Minecraft.getInstance();
        mc.keyboardHandler.keyPress(mc.getWindow().getWindow(), KeyBinds.KEY_RELOAD.getKey().getValue(), 0, action, 0);
    }

    private static int rounds() {
        LocalPlayer p = Minecraft.getInstance().player;
        ItemStack gun = p.getMainHandItem();
        return p.getInventory().countItem(Gun.getSelectedProjectileItem(gun, ((GunItem) gun.getItem()).getModifiedGun(gun)));
    }

    private static void setAmmo(ItemStack gun, int ammo) {
        CustomData.update(DataComponents.CUSTOM_DATA, gun, tag -> tag.putInt("AmmoCount", ammo));
    }

    private static BlockPos lever(Player p) {
        return p.blockPosition().offset(0, 1, 2);
    }

    private static void server(java.util.function.Consumer<ServerPlayer> action) {
        LocalPlayer local = Minecraft.getInstance().player;
        var server = Minecraft.getInstance().getSingleplayerServer();
        server.execute(() -> action.accept(server.getPlayerList().getPlayer(local.getUUID())));
    }

    private static int ammo(InteractionHand hand) {
        var server = Minecraft.getInstance().getSingleplayerServer();
        return Gun.getAmmoCount(server.getPlayerList().getPlayer(Minecraft.getInstance().player.getUUID()).getItemInHand(hand));
    }

    private static void checkAmmo(String what, int main, int off) {
        int m = ammo(InteractionHand.MAIN_HAND), o = ammo(InteractionHand.OFF_HAND);
        expect(what + ": main " + m + "/" + main + ", off " + o + "/" + off, m == main && o == off);
    }

    private static void expect(String what, boolean ok) {
        ScorchedSkills.LOGGER.info("DEMO {} {}", ok ? "ok  " : "FAIL", what);
        if (!ok) FAILURES.add(what);
    }

    private static void record(String name) {
        frames = name == null ? null : new File(Minecraft.getInstance().gameDirectory, "frames/" + name);
        if (frames != null) frames.mkdirs();
        frame = 0;
        nextFrame = 0;
    }

    /** 25 frames a second, which is a whole number of GIF time units. */
    @SubscribeEvent
    public static void onFrame(RenderFrameEvent.Post event) {
        if (!ON || frames == null) return;
        long now = System.nanoTime();
        if (now < nextFrame) return;
        nextFrame = Math.max(nextFrame + 40_000_000L, now + 20_000_000L);
        NativeImage image = Screenshot.takeScreenshot(Minecraft.getInstance().getMainRenderTarget());
        File file = new File(frames, String.format("%04d.png", frame++));
        net.minecraft.Util.ioPool().execute(() -> {
            try (image) {
                image.writeToFile(file);
            } catch (Exception e) {
                ScorchedSkills.LOGGER.error("could not save {}", file, e);
            }
        });
    }
}
