package net.scorchedskills.gametest;

import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.tutorial.TutorialSteps;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.scorchedskills.arcana.Mana;
import net.scorchedskills.armor.Aegis;
import net.scorchedskills.armor.ArmorContent;
import net.scorchedskills.armor.ArmorSet;
import net.scorchedskills.armor.ArmorSets;
import net.scorchedskills.client.ArmorVision;
import net.scorchedskills.client.ClientSkillSlots;
import net.scorchedskills.network.ModNetwork;

import java.util.stream.StreamSupport;

import static net.scorchedskills.gametest.ArcanaDemo.expect;
import static net.scorchedskills.gametest.ArcanaDemo.picture;
import static net.scorchedskills.gametest.ArcanaDemo.server;
import static net.scorchedskills.gametest.ArcanaDemo.then;

/** Wears the Paladin set, uses Aegis and looks at everything. Only runs under: gradlew runArmorDemo */
final class ArmorDemo {
    private ArmorDemo() {}

    private static void view(CameraType type, float yaw, float pitch) {
        Minecraft mc = Minecraft.getInstance();
        mc.options.setCameraType(type);
        mc.player.setYRot(yaw);
        mc.player.yBodyRot = mc.player.yBodyRotO = yaw;
        mc.player.setXRot(pitch);
    }

    private static long domes() {
        return StreamSupport.stream(Minecraft.getInstance().level.entitiesForRendering().spliterator(), false).filter(e -> e instanceof Aegis).count();
    }

    @SuppressWarnings("unchecked")
    static void plan() {
        Minecraft mc = Minecraft.getInstance();
        then(30, () -> server(p -> {
            p.server.setDifficulty(Difficulty.NORMAL, true);
            p.serverLevel().setDayTime(4000);
            BlockPos at = p.blockPosition();
            p.connection.teleport(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 180, 0);
            p.getInventory().clearContent();
            ArmorGameTests.wear(p, ArmorContent.VIGIL_HELM, ArmorContent.BULWARK_PLATE, ArmorContent.OATH_GREAVES, ArmorContent.PILGRIM_SABATONS,
                    ArmorContent.OATH_RING, ArmorContent.SWORN_SEAL);
            Mana.set(p, 100);
        }));
        then(30, () -> {
            expect("six pieces on the client", ArmorSets.parts(mc.player, ArmorSet.PALADIN).size() == 6);
            mc.getTutorial().setStep(TutorialSteps.NONE);
            mc.getToasts().clear();
            mc.gui.getChat().clearMessages(true);
            mc.options.hideGui = true;
            mc.options.fov().set(35);
            view(CameraType.THIRD_PERSON_FRONT, 180, 0);
        });
        then(20, () -> {
            picture("paladin_front");
            view(CameraType.THIRD_PERSON_BACK, 180, 0);
        });
        then(10, () -> {
            picture("paladin_back");
            view(CameraType.THIRD_PERSON_FRONT, 140, 20);
        });
        then(10, () -> {
            picture("paladin_side");
            server(p -> p.serverLevel().setDayTime(18000));
            view(CameraType.THIRD_PERSON_FRONT, 180, 0);
        });
        then(40, () -> {
            picture("paladin_night");
            server(p -> p.serverLevel().setDayTime(4000));
            mc.options.hideGui = false;
            mc.options.fov().set(70);
            mc.options.setCameraType(CameraType.FIRST_PERSON);
        });
        then(30, () -> {
            picture("hud");
            ModNetwork.sendUseArmorPower();
        });
        then(20, () -> {
            expect("a dome on the client", domes() == 1);
            expect("the cooldown on the client", ClientSkillSlots.cooldownLeft(ArmorSet.PALADIN.powerKey(), mc.level.getGameTime()) > 300);
            picture("aegis_inside");
            view(CameraType.THIRD_PERSON_BACK, 180, 25);
        });
        then(5, () -> picture("aegis_behind"));
        // From outside, with a stand-in for the camera.
        then(1, () -> server(p -> {
            Mob watcher = EntityType.VILLAGER.create(p.level());
            watcher.setNoAi(true);
            watcher.moveTo(p.getX(), p.getY() + 2, p.getZ() - 11, 0, 8);
            watcher.setYHeadRot(0);
            p.level().addFreshEntity(watcher);
            watcher.setNoGravity(true);
        }));
        then(6, () -> {
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            StreamSupport.stream(mc.level.entitiesForRendering().spliterator(), false).filter(e -> e.getType() == EntityType.VILLAGER)
                    .min(java.util.Comparator.comparingDouble(e -> Math.abs(e.distanceTo(mc.player) - 11))).ifPresent(mc::setCameraEntity);
        });
        then(5, () -> {
            picture("aegis_outside");
            mc.setCameraEntity(mc.player);
        });
        then(110, () -> expect("the dome is gone", domes() == 0));
        then(1, () -> server(p -> {
            BlockPos at = p.blockPosition();
            Mob[] mobs = {EntityType.VILLAGER.create(p.level()), EntityType.HUSK.create(p.level()), EntityType.HUSK.create(p.level())};
            for (int i = 0; i < mobs.length; i++) {
                mobs[i].setNoAi(true);
                mobs[i].moveTo(at.getX() - 1.5 + i * 2, at.getY(), at.getZ() - 6, 0, 0);
                p.level().addFreshEntity(mobs[i]);
            }
            mobs[1].setTarget(mobs[0]);
        }));
        then(5, () -> view(CameraType.FIRST_PERSON, 180, 5));
        then(20, () -> {
            long outlined = StreamSupport.stream(mc.level.entitiesForRendering().spliterator(), false).filter(ArmorVision::isThreat).count();
            expect("one husk outlined: " + outlined, outlined == 1);
            picture("vigil");
            server(p -> {
                for (int i = 0; i < ArmorContent.PIECES.size(); i++) p.getInventory().setItem(i, new ItemStack(ArmorContent.PIECES.get(i).get()));
                p.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
                p.getInventory().selected = 8;
            });
        });
        then(10, () -> {
            expect("outline gone without the helmet", StreamSupport.stream(mc.level.entitiesForRendering().spliterator(), false).noneMatch(ArmorVision::isThreat));
            mc.setScreen(new InventoryScreen(mc.player) {
                @Override
                public void render(net.minecraft.client.gui.GuiGraphics g, int x, int y, float partialTick) {
                    super.render(g, x, y, partialTick);
                    g.renderTooltip(font, new ItemStack(ArmorContent.BULWARK_PLATE.get()), leftPos + 80, 20);
                }
            });
        });
        then(10, () -> {
            picture("inventory");
            mc.setScreen(null);
        });
        then(5, () -> {
            top.theillusivec4.curios.common.network.client.CPacketOpenCurios open = new top.theillusivec4.curios.common.network.client.CPacketOpenCurios(ItemStack.EMPTY);
            net.neoforged.neoforge.network.PacketDistributor.sendToServer(open);
        });
        then(15, () -> {
            picture("curios");
            mc.player.closeContainer();
        });
    }
}
