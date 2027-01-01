package net.scorchedskills.gametest;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.scorchedskills.ScorchedSkills;

import java.util.function.Consumer;

/** The unique gems, which need Apotheosis. Without it in run/mods these tests pass without checking anything, and say so. */
@GameTestHolder(ScorchedSkills.MODID)
@PrefixGameTestTemplate(false)
public final class UniqueGemGameTests {
    private static final String TEMPLATE = "igloo/top";
    private static final String NS = "minecraft";

    /** The checks are in another class because this one is loaded without Apotheosis too. */
    private static void withApotheosis(GameTestHelper t, Runnable test) {
        if (ModList.get().isLoaded("apotheosis")) {
            test.run();
            return;
        }
        ScorchedSkills.LOGGER.warn("Apotheosis is not installed: test skipped");
        t.succeed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void uniqueGemsLoadAndFit(GameTestHelper t) {
        withApotheosis(t, () -> UniqueGemChecks.loadAndFit(t));
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void uniqueGemsDrop(GameTestHelper t) {
        withApotheosis(t, () -> UniqueGemChecks.drop(t));
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void bloodwellShields(GameTestHelper t) {
        withApotheosis(t, () -> UniqueGemChecks.bloodwell(t));
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void lastStandLimitsHealing(GameTestHelper t) {
        withApotheosis(t, () -> UniqueGemChecks.lastStand(t));
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void conductorChills(GameTestHelper t) {
        withApotheosis(t, () -> UniqueGemChecks.conductor(t));
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void bloodPriceTakesHealth(GameTestHelper t) {
        withApotheosis(t, () -> UniqueGemChecks.bloodPrice(t));
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void glassChamberCountsEveryRound(GameTestHelper t) {
        withApotheosis(t, () -> UniqueGemChecks.glassChamber(t));
    }
}
