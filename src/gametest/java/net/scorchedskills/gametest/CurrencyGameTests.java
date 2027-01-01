package net.scorchedskills.gametest;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.scorchedskills.ScorchedSkills;

/** The crafting currency, which needs Apotheosis. Without it in run/mods these tests pass without checking anything, and say so. */
@GameTestHolder(ScorchedSkills.MODID)
@PrefixGameTestTemplate(false)
public final class CurrencyGameTests {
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
    public static void cardsDoWhatTheySay(GameTestHelper t) {
        withApotheosis(t, () -> CurrencyChecks.cardsDoWhatTheySay(t));
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void marksHitOnlyTheirAffix(GameTestHelper t) {
        withApotheosis(t, () -> CurrencyChecks.marksHitOnlyTheirAffix(t));
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void tablesTakeTheCurrency(GameTestHelper t) {
        withApotheosis(t, () -> CurrencyChecks.tablesTakeTheCurrency(t));
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void rewardsFollowTheWorldTier(GameTestHelper t) {
        withApotheosis(t, () -> CurrencyChecks.rewardsFollowTheWorldTier(t));
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void raidPaysItsWinners(GameTestHelper t) {
        withApotheosis(t, () -> CurrencyChecks.raidPaysItsWinners(t));
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void recipesExist(GameTestHelper t) {
        withApotheosis(t, () -> CurrencyChecks.recipesExist(t));
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void bloodedAffixesWork(GameTestHelper t) {
        withApotheosis(t, () -> CurrencyChecks.bloodedAffixesWork(t));
    }
}
