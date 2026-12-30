package net.scorchedskills.gametest;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.scorchedskills.arcana.Mana;
import net.scorchedskills.client.ScopeVision;
import net.scorchedskills.scope.ScopeContent;
import top.ribs.scguns.client.KeyBinds;

import java.util.List;
import java.util.stream.StreamSupport;

import static net.scorchedskills.gametest.ArcanaDemo.expect;
import static net.scorchedskills.gametest.ArcanaDemo.picture;
import static net.scorchedskills.gametest.ArcanaDemo.server;
import static net.scorchedskills.gametest.ArcanaDemo.then;

/** Aims through each vision scope at night with the real aim key. Only runs under: gradlew runScopeDemo */
final class ScopeDemo {
    private static final String[] GUNS = {"m3_carabine", "whistler"};

    private ScopeDemo() {}

    private static void aim(boolean on) {
        KeyMapping.set(KeyBinds.getAimMapping().getKey(), on);
    }

    private static long outlined() {
        Minecraft mc = Minecraft.getInstance();
        return StreamSupport.stream(mc.level.entitiesForRendering().spliterator(), false).filter(mc::shouldEntityAppearGlowing).count();
    }

    private static void hold(ItemStack scope, String gun, float mana) {
        server(p -> {
            p.setItemInHand(InteractionHand.MAIN_HAND, ScopeGameTests.gun(gun, scope, p.registryAccess()));
            Mana.set(p, mana);
        });
    }

    static void plan() {
        Minecraft mc = Minecraft.getInstance();
        then(30, () -> server(p -> {
            p.server.setDifficulty(Difficulty.NORMAL, true);
            p.serverLevel().setDayTime(18000);
            BlockPos at = p.blockPosition();
            p.connection.teleport(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 180, 2);
            List<EntityType<? extends Mob>> types = List.of(EntityType.HUSK, EntityType.COW, EntityType.VILLAGER, EntityType.HUSK, EntityType.HUSK);
            for (int i = 0; i < types.size(); i++) {
                Mob mob = types.get(i).create(p.level());
                mob.setNoAi(true);
                mob.setPersistenceRequired();
                mob.moveTo(at.getX() + 0.5 + (i - 2) * 1.6, at.getY(), at.getZ() - 22, 0, 0);
                p.level().addFreshEntity(mob);
                // The last one is invisible, the one before it is behind a wall.
                if (i == 4) mob.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, -1, 0, false, false));
            }
            for (int up = 0; up < 3; up++) for (int x = 0; x < 2; x++) p.level().setBlockAndUpdate(at.offset(1 + x, up, -20), Blocks.STONE_BRICKS.defaultBlockState());
        }));
        for (String gun : GUNS) {
            then(20, () -> mc.gui.getChat().clearMessages(true));
            then(1, () -> hold(new ItemStack(ScopeContent.SEEKER_SCOPE.get()), gun, 100));
            then(20, () -> {
                expect("nothing outlined without aiming", outlined() == 0);
                picture("seeker_hip_" + gun);
                aim(true);
            });
            then(30, () -> {
                expect("four of five creatures outlined: " + outlined(), outlined() == 4);
                float left = Mana.amount(mc.player);
                expect("1.5 s of aiming took 10 to 20 mana, less what comes back: " + left, left < 98 && left > 78);
                picture("seeker_aim_" + gun);
                aim(false);
            });
            then(10, () -> {
                expect("outlines gone", outlined() == 0);
                hold(new ItemStack(ScopeContent.NIGHTWATCH_SCOPE.get()), gun, 100);
            });
            then(20, () -> {
                picture("nightwatch_hip_" + gun);
                aim(true);
            });
            then(30, () -> {
                expect("night vision at full strength", ScopeVision.nightStrength(1) == 1 && mc.player.hasEffect(MobEffects.NIGHT_VISION));
                expect("nothing outlined", outlined() == 0);
                expect("no effect icon", mc.player.getActiveEffects().isEmpty());
                picture("nightwatch_aim_" + gun);
                aim(false);
            });
            then(10, () -> expect("night vision gone", !mc.player.hasEffect(MobEffects.NIGHT_VISION)));
        }
        // The same view through the plain scope, to compare with.
        then(1, () -> hold(new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("scguns", "medium_scope"))), GUNS[0], 100));
        then(20, () -> aim(true));
        then(30, () -> {
            picture("plain_scope");
            aim(false);
        });
        // Not enough mana to last.
        then(5, () -> hold(new ItemStack(ScopeContent.SEEKER_SCOPE.get()), GUNS[0], 8));
        then(20, () -> server(p -> Mana.set(p, 8)));
        then(2, () -> aim(true));
        then(50, () -> {
            expect("the scope went out with " + Mana.amount(mc.player) + " mana", outlined() == 0);
            picture("no_mana");
            aim(false);
        });
        then(5, () -> server(p -> {
            p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            p.getInventory().setItem(0, new ItemStack(ScopeContent.SEEKER_SCOPE.get()));
            p.getInventory().setItem(1, new ItemStack(ScopeContent.NIGHTWATCH_SCOPE.get()));
            p.getInventory().setItem(2, new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("scguns", "medium_scope"))));
            p.getInventory().selected = 5;
        }));
        then(5, () -> {
            mc.player.getInventory().selected = 5;
            mc.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player));
        });
        then(10, () -> {
            picture("inventory");
            mc.setScreen(null);
        });
    }
}
