package net.scorchedskills.gametest;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.scorchedskills.ScorchedSkills;
import net.scorchedskills.machine.MachineContent;

/** What needs Create. Without it in run/mods these tests pass without checking anything, and say so. */
@GameTestHolder(ScorchedSkills.MODID)
@PrefixGameTestTemplate(false)
public final class CreateGameTests {
    private static final String TEMPLATE = "igloo/top";
    private static final String NS = "minecraft";

    /** The checks are in another class because this one is loaded without Create too. */
    private static void withCreate(GameTestHelper t, Runnable test) {
        if (MachineContent.CREATE) {
            test.run();
            return;
        }
        ScorchedSkills.LOGGER.warn("Create is not installed: test skipped");
        t.succeed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS, timeoutTicks = 200)
    public static void dynoTurnsShafts(GameTestHelper t) {
        withCreate(t, () -> CreateChecks.dynoTurnsShafts(t));
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS, timeoutTicks = 300)
    public static void dynosJoinIntoTurbines(GameTestHelper t) {
        withCreate(t, () -> CreateChecks.dynosJoinIntoTurbines(t));
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS, timeoutTicks = 200)
    public static void rotationDrivesTheExtractor(GameTestHelper t) {
        withCreate(t, () -> CreateChecks.rotationDrivesTheExtractor(t));
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS, timeoutTicks = 400)
    public static void rotationDrivesARig(GameTestHelper t) {
        withCreate(t, () -> CreateChecks.rotationDrivesARig(t));
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS, timeoutTicks = 200)
    public static void extractorLeavesClicksToCreate(GameTestHelper t) {
        withCreate(t, () -> CreateChecks.extractorLeavesClicksToCreate(t));
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS, timeoutTicks = 200)
    public static void gogglesAndWrenchesWorkOnMachines(GameTestHelper t) {
        withCreate(t, () -> CreateChecks.gogglesAndWrenchesWorkOnMachines(t));
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS, timeoutTicks = 200)
    public static void wrenchesTurnMachines(GameTestHelper t) {
        withCreate(t, () -> CreateChecks.wrenchesTurnMachines(t));
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS, timeoutTicks = 200)
    public static void wrenchesTurnJoinedMachines(GameTestHelper t) {
        withCreate(t, () -> CreateChecks.wrenchesTurnJoinedMachines(t));
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS, timeoutTicks = 200)
    public static void gogglesReadFuelMachines(GameTestHelper t) {
        withCreate(t, () -> CreateChecks.gogglesReadFuelMachines(t));
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS, timeoutTicks = 200)
    public static void casingsGoOnPipes(GameTestHelper t) {
        withCreate(t, () -> CreateChecks.casingsGoOnPipes(t));
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS, timeoutTicks = 600)
    public static void pressMakesGems(GameTestHelper t) {
        withCreate(t, () -> CreateChecks.pressMakesGems(t));
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS, timeoutTicks = 400)
    public static void combusterHeats(GameTestHelper t) {
        withCreate(t, () -> CreateChecks.combusterHeats(t));
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void combustersJoinUnderABoiler(GameTestHelper t) {
        withCreate(t, () -> CreateChecks.combustersJoinUnderABoiler(t));
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS, timeoutTicks = 600)
    public static void combusterRunsASteamEngine(GameTestHelper t) {
        withCreate(t, () -> CreateChecks.combusterRunsASteamEngine(t));
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS, timeoutTicks = 900)
    public static void mixerMeltsGems(GameTestHelper t) {
        withCreate(t, () -> CreateChecks.mixerMeltsGems(t));
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS, timeoutTicks = 1000)
    public static void superheatedMixerMeltsCrystals(GameTestHelper t) {
        withCreate(t, () -> CreateChecks.superheatedMixerMeltsCrystals(t));
    }
}
