package net.scorchedskills.gametest;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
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
import net.neoforged.neoforge.client.settings.KeyModifier;
import net.scorchedskills.ScorchedSkills;
import net.scorchedskills.arcana.PlayerArcana;
import net.scorchedskills.client.ClientArcana;
import net.scorchedskills.client.ClientSetup;
import net.scorchedskills.client.SkillTreeScreen;
import net.scorchedskills.event.PlayerEvents;
import net.scorchedskills.item.ModItems;
import net.scorchedskills.network.ModNetwork;
import net.scorchedskills.player.PlayerSkills;
import org.lwjgl.glfw.GLFW;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Drives a real client: fills the skill slots, uses skills with key presses, checks the Arcana that comes back
 * from the server, and saves pictures of the bar and the skill screen. Only runs under: gradlew runArcanaDemo
 */
@EventBusSubscriber(modid = ScorchedSkills.MODID, value = Dist.CLIENT)
public final class ArcanaDemo {
    private static final boolean ON = "arcana".equals(System.getProperty("scorched_skills.demo"));

    private record Step(int delay, Runnable run) {}

    private static final List<Step> STEPS = new ArrayList<>();
    private static final List<String> FAILURES = new ArrayList<>();
    private static boolean started, prepared;
    private static int step, waited, settle;

    private ArcanaDemo() {}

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
        String[][] skills = {{"precision", "ace_in_the_hole"}, {"assault", "overdrive"}, {"demolition", "backblast"}, {"engineering", "field_fabricator"}};
        then(30, () -> server(p -> {
            for (int i = 0; i < skills.length; i++) {
                String key = PlayerSkills.key(ScorchedSkills.id(skills[i][0]), skills[i][1]);
                PlayerSkills.get(p).ranks().put(key, 1);
                PlayerArcana.get(p).setSlot(i, key);
            }
            PlayerEvents.refreshAttributes(p);
            ModNetwork.syncSkills(p);
            ItemStack gun = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("scguns", "defender_pistol")));
            CustomData.update(DataComponents.CUSTOM_DATA, gun, tag -> tag.putInt("AmmoCount", 1));
            p.setItemInHand(InteractionHand.MAIN_HAND, gun);
            p.getInventory().add(new ItemStack(ModItems.ARCANA_GEM.get(), 3));
        }));
        then(40, () -> {
            expect("full Arcana", ClientArcana.amount() >= 100);
            expect("four slots", ClientArcana.slots().stream().noneMatch(String::isEmpty));
            picture("hud_full");
        });
        // Alt is read from the real keyboard, so the demo moves the key to J without Alt.
        then(1, () -> {
            ClientSetup.USE_SKILL[3].setKeyModifierAndCode(KeyModifier.NONE, InputConstants.Type.KEYSYM.getOrCreate(GLFW.GLFW_KEY_J));
            KeyMapping.resetMapping();
            press();
        });
        then(10, () -> {
            expect("Field Fabricator spent 50 Arcana (" + ClientArcana.amount() + ")", ClientArcana.amount() >= 50 && ClientArcana.amount() < 53);
            expect("on cooldown", ClientArcana.cooldownLeft(ClientArcana.slots().get(3), Minecraft.getInstance().level.getGameTime()) > 800);
            picture("hud_used");
        });
        then(1, () -> { ClientSetup.USE_SKILL[3].setToDefault(); KeyMapping.resetMapping(); });
        // Same layouts as GUI scales 1 to 4 on a 1080p screen, and the narrowest one Minecraft allows, with a full chat.
        double[] scales = {480 / 1080.0, 960 / 1080.0, 1440 / 1080.0, 1920 / 1080.0, 854 / 320.0};
        for (int i = 0; i < scales.length; i++) {
            double scale = scales[i];
            String name = "scale_" + (i + 1);
            then(1, () -> {
                Minecraft.getInstance().getWindow().setGuiScale(scale);
                for (int line = 0; line < 12; line++) Minecraft.getInstance().gui.getChat().addMessage(Component.literal("Chat line " + line + " that is long enough to reach across the screen"));
            });
            then(5, () -> picture(name));
        }
        then(1, () -> {
            Minecraft.getInstance().resizeDisplay();
            Minecraft.getInstance().gui.getChat().clearMessages(true);
            Minecraft.getInstance().setScreen(new SkillTreeScreen());
        });
        then(20, () -> picture("skill_screen"));
        then(20, () -> {
            ScorchedSkills.LOGGER.info("DEMO RESULT: {}", FAILURES.isEmpty() ? "PASS" : "FAIL " + FAILURES);
            Minecraft.getInstance().stop();
        });
    }

    private static void press() {
        Minecraft mc = Minecraft.getInstance();
        for (int action : new int[]{1, 0}) mc.keyboardHandler.keyPress(mc.getWindow().getWindow(), GLFW.GLFW_KEY_J, 0, action, 0);
    }

    private static void then(int wait, Runnable run) {
        STEPS.add(new Step(wait, run));
    }

    private static void server(Consumer<ServerPlayer> action) {
        var id = Minecraft.getInstance().player.getUUID();
        var server = Minecraft.getInstance().getSingleplayerServer();
        server.execute(() -> action.accept(server.getPlayerList().getPlayer(id)));
    }

    private static void expect(String what, boolean ok) {
        ScorchedSkills.LOGGER.info("DEMO {} {}", ok ? "ok  " : "FAIL", what);
        if (!ok) FAILURES.add(what);
    }

    private static void picture(String name) {
        File file = new File(Minecraft.getInstance().gameDirectory, "frames/arcana/" + name + ".png");
        file.getParentFile().mkdirs();
        try (NativeImage image = Screenshot.takeScreenshot(Minecraft.getInstance().getMainRenderTarget())) {
            image.writeToFile(file);
        } catch (Exception e) {
            expect("save " + file, false);
        }
    }
}
