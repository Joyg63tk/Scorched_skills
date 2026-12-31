package net.scorchedskills.gametest;

import net.createmod.ponder.foundation.PonderIndex;
import net.createmod.ponder.foundation.PonderScene;
import net.createmod.ponder.foundation.ui.PonderTagScreen;
import net.createmod.ponder.foundation.ui.PonderUI;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.scorchedskills.ScorchedSkills;
import net.scorchedskills.compat.create.ponder.ArcanaPonders;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Opens every ponder scene, saves a picture at each of its texts, and compares the texts with the language file. Only loaded with Create. */
final class PonderDemo {
    /** After a text appears: long enough for it, and what the scene does meanwhile, to show. */
    private static final int LOOK_AFTER = 30;

    /** Scenes in which things are shot or die, which takes a closer look. */
    private static final Set<String> MOVING = Set.of("soul_collector", "soul_core_vehicle", "barrier_projector", "interceptor");

    /** Only these, such as in: gradlew runPonderDemo -Ponly=lift_keel,hover_skid. All of them without it. */
    private static final Set<String> ONLY = ArcanaDemo.ONLY;

    private PonderDemo() {}

    static void plan() {
        ArcanaDemo.then(30, () -> {
            ArcanaDemo.resize(1280, 720, 2);
            PonderIndex.getLangAccess().provideLang(ScorchedSkills.MODID, (key, text) -> ArcanaDemo.expect(key + " is \"" + text + "\"", I18n.get(key).equals(text)));
            Minecraft.getInstance().setScreen(new PonderTagScreen(ArcanaPonders.ARCANA));
        });
        ArcanaDemo.then(30, () -> ArcanaDemo.picture("ponder/tag"));
        Set<ResourceLocation> seen = new HashSet<>();
        for (ResourceLocation item : BuiltInRegistries.ITEM.keySet()) {
            if (!item.getNamespace().equals(ScorchedSkills.MODID) || !PonderIndex.getSceneAccess().doScenesExistForId(item)) continue;
            for (PonderScene scene : PonderIndex.getSceneAccess().compile(item)) {
                if ((ONLY.isEmpty() || ONLY.contains(scene.getId().getPath())) && seen.add(scene.getId())) play(scene);
            }
        }
        int count = ONLY.isEmpty() ? 22 : ONLY.size();
        ArcanaDemo.then(1, () -> ArcanaDemo.expect(count + " scenes, there are " + seen.size(), seen.size() == count));
    }

    private static void play(PonderScene scene) {
        String name = scene.getId().getPath();
        // Minecraft leaves out blocks that could not stay where a structure has them, such as a lever on nothing.
        PonderGameTests.blocks(name).forEach((pos, state) -> {
            if (!scene.getWorld().getBlockState(pos).is(state.getBlock())) ArcanaDemo.expect(name + " has " + state + " at " + pos.toShortString(), false);
        });
        PonderUI[] ui = new PonderUI[1];
        ArcanaDemo.then(5, () -> Minecraft.getInstance().setScreen(ui[0] = new PonderUI(List.of(scene)) {}));
        for (int i = 0; i < scene.getKeyframeCount(); i++) {
            // What happens just before the text, such as a death or an explosion.
            for (int before : i == 0 ? new int[0] : MOVING.contains(name) ? new int[]{80, 72, 64, 56, 48, 40, 32, 24, 16, 8} : new int[]{55, 5}) {
                int text = i + 1, time = scene.getKeyframeTime(i) - before;
                ArcanaDemo.then(1, () -> ui[0].seekToTime(time));
                ArcanaDemo.then(5, () -> ArcanaDemo.picture("ponder/" + name + "_" + text + "_before_" + before));
            }
            int text = i + 1, time = scene.getKeyframeTime(i) + LOOK_AFTER;
            ArcanaDemo.then(i == 0 ? 10 : 1, () -> ui[0].seekToTime(time));
            ArcanaDemo.then(5, () -> ArcanaDemo.picture("ponder/" + name + "_" + text));
        }
        // To the end, and from the start again as after a click on replay.
        ArcanaDemo.then(1, () -> ui[0].seekToTime(scene.getTotalTime()));
        ArcanaDemo.then(5, () -> ArcanaDemo.picture("ponder/" + name + "_end"));
        ArcanaDemo.then(1, () -> ui[0].seekToTime(20));
        ArcanaDemo.then(5, () -> ArcanaDemo.expect(name + " plays again", ui[0].getActiveScene().getCurrentTime() < 40));
    }
}
