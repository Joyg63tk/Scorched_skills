package net.scorchedskills.gametest;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.scorchedskills.ScorchedSkills;
import net.scorchedskills.event.PlayerEvents;
import net.scorchedskills.network.ModNetwork;
import net.scorchedskills.player.PlayerSkills;
import software.bernie.geckolib.animatable.GeoItem;
import top.ribs.scguns.common.Gun;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * Drives a real client with real key presses: makes a flat world, clicks with a gun in each hand without and with
 * the Akimbo talent, checks which gun lost ammo after every click, and saves frames for a GIF.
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
        then(40, () -> checkAmmo("holding two pistols", AMMO, AMMO));
        click();
        click();
        then(6, () -> checkAmmo("2 clicks without the talent", AMMO - 2, AMMO));

        pair("defender_pistol", "defender_pistol", "pistols");
        pair("sequoia", "sequoia", "magnums");
        pair("greaser_smg", "greaser_smg", "smgs");
        pair("m22_waltz", "defender_pistol", "mixed");
        // An SMG pair fires for as long as the button is held.
        then(5, () -> server(p -> give(p, "greaser_smg", "greaser_smg")));
        then(35, () -> { record("smgs_held"); hold(true); });
        then(16, () -> hold(false));
        then(14, () -> {
            record(null);
            int main = ammo(InteractionHand.MAIN_HAND), off = ammo(InteractionHand.OFF_HAND);
            expect("held trigger drains both (" + main + ", " + off + ")", main < AMMO && off < AMMO && Math.abs(main - off) <= 1);
        });
        then(5, () -> {
            ScorchedSkills.LOGGER.info("DEMO RESULT: {}", FAILURES.isEmpty() ? "PASS" : "FAIL " + FAILURES);
            Minecraft.getInstance().stop();
        });
    }

    private static void pair(String main, String off, String name) {
        then(5, () -> server(p -> {
            PlayerSkills.get(p).ranks().put(PlayerSkills.key(ScorchedSkills.id("precision"), "akimbo"), 1);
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
        for (int i = 1; i <= 6; i++) {
            int n = i;
            click();
            then(9, () -> checkAmmo(name + " click " + n, AMMO - (n + 1) / 2, AMMO - n / 2));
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

    /** Presses the attack key the way the mouse handler does, and lets go the next tick. */
    private static void click() {
        then(2, () -> hold(true));
        then(0, () -> hold(false));
    }

    private static void hold(boolean down) {
        InputConstants.Key key = Minecraft.getInstance().options.keyAttack.getKey();
        KeyMapping.set(key, down);
        if (down) KeyMapping.click(key);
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
