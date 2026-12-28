package net.scorchedskills.gametest;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.scorchedskills.ScorchedSkills;

/** What needs Apotheosis. Without it in run/mods these tests pass without checking anything, and say so. */
@GameTestHolder(ScorchedSkills.MODID)
@PrefixGameTestTemplate(false)
public final class ApotheosisGameTests {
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
    public static void everyGunHasItsCategory(GameTestHelper t) {
        withApotheosis(t, () -> ApotheosisChecks.everyGunHasItsCategory(t));
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void affixDataLoads(GameTestHelper t) {
        withApotheosis(t, () -> ApotheosisChecks.affixDataLoads(t));
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void everyRarityFillsEveryCategory(GameTestHelper t) {
        withApotheosis(t, () -> ApotheosisChecks.everyRarityFillsEveryCategory(t));
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void spreadGoesTheRightWay(GameTestHelper t) {
        withApotheosis(t, () -> ApotheosisChecks.spreadGoesTheRightWay(t));
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void bulletsTriggerHitAffixes(GameTestHelper t) {
        withApotheosis(t, () -> ApotheosisChecks.bulletsTriggerHitAffixes(t));
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void abilitiesWork(GameTestHelper t) {
        withApotheosis(t, () -> ApotheosisChecks.abilitiesWork(t));
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void bulletsBurnFreezeAndDrain(GameTestHelper t) {
        withApotheosis(t, () -> ApotheosisChecks.bulletsBurnFreezeAndDrain(t));
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void slowGunsGetMoreElementalDamage(GameTestHelper t) {
        withApotheosis(t, () -> ApotheosisChecks.slowGunsGetMoreElementalDamage(t));
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void burningToDeathIsOneGunKill(GameTestHelper t) {
        withApotheosis(t, () -> ApotheosisChecks.burningToDeathIsOneGunKill(t));
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void storiedGunsGiveMoreExperience(GameTestHelper t) {
        withApotheosis(t, () -> ApotheosisChecks.storiedGunsGiveMoreExperience(t));
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void bulletsPierceArmorAndProtection(GameTestHelper t) {
        withApotheosis(t, () -> ApotheosisChecks.bulletsPierceArmorAndProtection(t));
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void gemsFitGuns(GameTestHelper t) {
        withApotheosis(t, () -> ApotheosisChecks.gemsFitGuns(t));
    }

    @GameTest(template = TEMPLATE, templateNamespace = NS)
    public static void hallowedGunsDealHolyDamage(GameTestHelper t) {
        withApotheosis(t, () -> ApotheosisChecks.hallowedGunsDealHolyDamage(t));
    }
}
