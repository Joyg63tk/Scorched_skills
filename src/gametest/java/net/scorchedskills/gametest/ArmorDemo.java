package net.scorchedskills.gametest;

import com.mojang.authlib.GameProfile;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.tutorial.TutorialSteps;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.scorchedskills.arcana.Mana;
import net.scorchedskills.arcana.SkillSlots;
import net.scorchedskills.armor.Aegis;
import net.scorchedskills.armor.ArmorContent;
import net.scorchedskills.armor.ArmorSet;
import net.scorchedskills.armor.ArmorSets;
import net.scorchedskills.client.ArmorVision;
import net.scorchedskills.client.ClientSkillSlots;
import net.scorchedskills.client.SetVision;
import net.scorchedskills.network.ModNetwork;

import java.util.UUID;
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
            mc.getTutorial().setStep(TutorialSteps.NONE);
            mc.getToasts().clear();
            mc.gui.getChat().clearMessages(true);
            mc.options.hideGui = true;
            mc.options.fov().set(60);
            expect("six pieces on the client", ArmorSets.parts(mc.player, ArmorSet.PALADIN).size() == 6);
            view(CameraType.THIRD_PERSON_FRONT, 180, 0);
        });
        then(40, () -> {
            picture("paladin_front");
            view(CameraType.THIRD_PERSON_BACK, 180, 0);
        });
        then(10, () -> {
            picture("paladin_back");
            // The camera stays behind while the body turns, which shows the side.
            view(CameraType.THIRD_PERSON_BACK, 180, 35);
        });
        then(10, () -> {
            picture("paladin_above");
            mc.options.fov().set(30);
            view(CameraType.THIRD_PERSON_FRONT, 180, 0);
        });
        then(10, () -> {
            picture("paladin_close");
            mc.options.fov().set(60);
            // Someone else, who wears only the armor and not the curios. Only on this client.
            RemotePlayer friend = new RemotePlayer(mc.level, new GameProfile(UUID.randomUUID(), "Friend"));
            for (int i = 0; i < 4; i++) {
                ItemStack stack = new ItemStack(ArmorContent.PIECES.get(i).get());
                friend.setItemSlot(((ArmorItem) stack.getItem()).getEquipmentSlot(), stack);
            }
            friend.moveTo(mc.player.getX() + 3, mc.player.getY(), mc.player.getZ() - 1, 180, 0);
            friend.setYBodyRot(180);
            friend.setYHeadRot(180);
            friend.setId(1_000_000);
            mc.level.addEntity(friend);
            view(CameraType.THIRD_PERSON_BACK, 180, 0);
        });
        then(40, () -> {
            picture("two_players");
            mc.level.removeEntity(1_000_000, Entity.RemovalReason.DISCARDED);
            server(p -> p.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY));
            view(CameraType.THIRD_PERSON_BACK, 180, 0);
        });
        then(30, () -> {
            picture("wings_4");
            server(p -> {
                p.setItemSlot(EquipmentSlot.LEGS, ItemStack.EMPTY);
                p.setItemSlot(EquipmentSlot.FEET, ItemStack.EMPTY);
            });
        });
        then(30, () -> {
            picture("wings_2");
            server(p -> ArmorGameTests.wear(p, ArmorContent.VIGIL_HELM, ArmorContent.OATH_GREAVES, ArmorContent.PILGRIM_SABATONS));
        });
        then(12, () -> server(p -> {
            p.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
            p.setItemSlot(EquipmentSlot.LEGS, ItemStack.EMPTY);
            p.setItemSlot(EquipmentSlot.FEET, ItemStack.EMPTY);
        }));
        then(1, () -> {
            view(CameraType.THIRD_PERSON_BACK, 180, 0);
            server(p -> p.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY));
        });
        then(10, () -> server(p -> ArmorGameTests.wear(p, ArmorContent.VIGIL_HELM)));
        // Halfway through unfolding, then running.
        then(12, () -> picture("wings_unfold"));
        then(30, () -> mc.player.setSprinting(true));
        then(3, () -> {
            net.minecraft.client.KeyMapping.set(mc.options.keyUp.getKey(), true);
            net.minecraft.client.KeyMapping.set(mc.options.keySprint.getKey(), true);
        });
        then(25, () -> {
            picture("wings_run");
            net.minecraft.client.KeyMapping.set(mc.options.keyUp.getKey(), false);
            net.minecraft.client.KeyMapping.set(mc.options.keySprint.getKey(), false);
        });
        then(20, () -> {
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
        otherSets();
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

    /** Takes everything off and puts on these: numbers of ArmorContent.PIECES. */
    private static void dress(int... pieces) {
        server(p -> {
            for (EquipmentSlot slot : EquipmentSlot.values()) if (slot.isArmor()) p.setItemSlot(slot, ItemStack.EMPTY);
            var curios = top.theillusivec4.curios.api.CuriosApi.getCuriosInventory(p).orElseThrow();
            for (String slot : new String[]{"ring", "trinket"}) for (int i = 0; i < 2; i++) curios.setEquippedCurio(slot, i, ItemStack.EMPTY);
            int[] worn = {0, 0};
            for (int i : pieces) {
                ItemStack stack = new ItemStack(ArmorContent.PIECES.get(i).get());
                if (stack.getItem() instanceof ArmorItem armor) p.setItemSlot(armor.getEquipmentSlot(), stack);
                else ArmorGameTests.put(p, stack, worn[i % 6 - 4]++);
            }
        });
    }

    private static void look(String name, int... pieces) {
        then(5, () -> {
            dress(pieces);
            view(CameraType.THIRD_PERSON_BACK, 180, 0);
        });
        then(32, () -> {
            picture(name + "_back");
            view(CameraType.THIRD_PERSON_BACK, 180, 40);
        });
        then(4, () -> {
            picture(name + "_above");
            view(CameraType.THIRD_PERSON_FRONT, 180, 0);
        });
        then(4, () -> picture(name + "_front"));
    }

    /** The Dragoon is 6 to 11, the Stormrider 12 to 17. */
    private static void otherSets() {
        Minecraft mc = Minecraft.getInstance();
        then(5, () -> {
            mc.options.hideGui = true;
            mc.options.fov().set(50);
            server(p -> p.serverLevel().getAllEntities().forEach(e -> {
                if (e instanceof Mob) e.discard();
            }));
        });
        if (Boolean.getBoolean("scorched_skills.demo.reworked")) {
            look("witch", 18, 19, 20, 21, 22, 23);
            look("witch_4", 18, 19, 20, 21);
            look("witch_2", 22, 23);
            look("paladin", 0, 1, 2, 3, 4, 5);
            look("dragoon", 6, 7, 8, 9, 10, 11);
            look("storm", 12, 13, 14, 15, 16, 17);
            look("hex", 30, 31, 32, 33, 34, 35);
            look("mix_paladin4_witch4", 0, 1, 4, 5, 20, 21, 22, 23);
            look("mix_dragoon4_witch4", 6, 7, 10, 11, 20, 21, 22, 23);
            look("mix_witch6_hex2", 18, 19, 20, 21, 22, 23, 34, 35);
            look("mix_witch4_storm4", 18, 19, 20, 21, 16, 17, 14, 15);
            look("mix_witch4_plague4", 18, 19, 22, 23, 26, 27, 28, 29);
            look("mix_storm4_hex4", 12, 13, 16, 17, 32, 33, 34, 35);
            look("mix_dragoon4_hex4", 6, 7, 10, 11, 32, 33, 34, 35);
            look("mix_paladin4_dragoon4", 0, 1, 4, 5, 8, 9, 10, 11);
            look("mix_paladin4_storm4", 0, 1, 4, 5, 14, 15, 16, 17);
            look("mix_plague6_hex2", 24, 25, 26, 27, 28, 29, 34, 35);
            then(1, () -> {
                dress(18, 19, 20, 21, 22, 23);
                mc.options.fov().set(38);
                view(CameraType.THIRD_PERSON_FRONT, 180, 0);
            });
            then(35, () -> {
                picture("witch_near_front");
                view(CameraType.THIRD_PERSON_BACK, 180, 12);
            });
            then(5, () -> picture("witch_near_back"));
            dress(1, 2, 3, 4, 5);
            return;
        }
        if (Boolean.getBoolean("scorched_skills.demo.new_sets")) {
            newSets();
            return;
        }
        look("dragoon", 6, 7, 8, 9, 10, 11);
        look("stormrider", 12, 13, 14, 15, 16, 17);
        look("dragoon_4", 6, 7, 8, 9);
        look("stormrider_4", 12, 13, 14, 15);
        look("mix_paladin4_dragoon4", 0, 1, 4, 5, 8, 9, 10, 11);
        look("mix_paladin4_storm4", 0, 1, 4, 5, 14, 15, 16, 17);
        look("mix_dragoon4_storm4", 6, 7, 10, 11, 14, 15, 16, 17);
        look("mix_paladin6_dragoon2", 0, 1, 2, 3, 4, 5, 10, 11);
        look("mix_paladin6_storm2", 0, 1, 2, 3, 4, 5, 16, 17);
        look("mix_dragoon6_storm2", 6, 7, 8, 9, 10, 11, 16, 17);
        look("mix_dragoon6_paladin2", 6, 7, 8, 9, 10, 11, 4, 5);
        look("mix_storm6_dragoon2", 12, 13, 14, 15, 16, 17, 10, 11);
        look("mix_storm6_paladin2", 12, 13, 14, 15, 16, 17, 4, 5);
        look("mix_three", 0, 1, 4, 5, 8, 9, 16, 17);
        // Overpressure among husks, and what the mask outlines.
        then(5, () -> {
            mc.options.hideGui = false;
            mc.options.fov().set(70);
            dress(6, 7, 8, 9, 10, 11);
            view(CameraType.THIRD_PERSON_BACK, 180, 15);
            server(p -> {
                Mana.set(p, 100);
                SkillSlots.get(p).readyAt().clear();
                for (int i = 0; i < 4; i++) {
                    Mob husk = EntityType.HUSK.create(p.level());
                    husk.moveTo(p.getX() - 3 + 2 * i, p.getY(), p.getZ() - 3.5, 0, 0);
                    p.level().addFreshEntity(husk);
                    husk.setNoAi(true);
                }
            });
        });
        then(20, ModNetwork::sendUseArmorPower);
        then(4, () -> picture("overpressure"));
        then(20, () -> {
            long burning = StreamSupport.stream(mc.level.entitiesForRendering().spliterator(), false).filter(SetVision::isBurningEnemy).count();
            expect("four burning husks outlined: " + burning, burning == 4);
            view(CameraType.FIRST_PERSON, 180, 5);
        });
        then(5, () -> {
            picture("drake_helm");
            dress(12, 13, 14, 15, 16, 17);
            server(p -> {
                p.setInvulnerable(true);
                p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
                p.serverLevel().getAllEntities().forEach(e -> {
                    if (e instanceof Mob mob) mob.setTarget(p);
                });
            });
            // Three of the four are out of view then.
            view(CameraType.FIRST_PERSON, 40, 5);
        });
        double[] from = new double[3];
        then(25, () -> {
            expect("four stalkers on the client: " + ArmorVision.stalkers().size(), ArmorVision.stalkers().size() == 4);
            picture("weathervane");
            view(CameraType.THIRD_PERSON_BACK, 0, 10);
            server(p -> {
                Mana.set(p, 100);
                SkillSlots.get(p).readyAt().clear();
            });
        });
        then(10, () -> {
            from[0] = mc.player.getX();
            from[1] = mc.player.getZ();
            ModNetwork.sendUseArmorPower();
        });
        then(4, () -> picture("arc_dash"));
        then(8, () -> picture("eye_of_the_storm"));
        then(20, () -> {
            double far = Math.hypot(mc.player.getX() - from[0], mc.player.getZ() - from[1]);
            expect("dashed about 8 blocks: " + far, far > 7 && far < 10);
            from[2] = mc.player.getY();
            mc.options.keyJump.setDown(true);
        });
        then(2, () -> mc.options.keyJump.setDown(false));
        then(4, () -> mc.options.keyJump.setDown(true));
        then(6, () -> {
            mc.options.keyJump.setDown(false);
            double high = mc.player.getY() - from[2];
            expect("higher than one jump: " + high, high > 1.6);
            picture("double_jump");
        });
        then(30, () -> {
            expect("no fall damage", mc.player.getHealth() == mc.player.getMaxHealth());
            server(p -> {
                p.setInvulnerable(false);
                p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
                p.serverLevel().getAllEntities().forEach(e -> {
                    if (e instanceof Mob) e.discard();
                });
            });
            dress(1, 2, 3, 4, 5);
        });
    }

    /** The Frost Witch is 18 to 23, the Plague Doctor 24 to 29, the Hexslinger 30 to 35. */
    private static void newSets() {
        Minecraft mc = Minecraft.getInstance();
        look("frost_witch", 18, 19, 20, 21, 22, 23);
        look("plague", 24, 25, 26, 27, 28, 29);
        look("hex", 30, 31, 32, 33, 34, 35);
        look("frost_witch_4", 18, 19, 20, 21);
        look("plague_4", 24, 25, 26, 27);
        look("hex_4", 30, 31, 32, 33);
        look("frost_witch_2", 22, 23);
        look("plague_2", 28, 29);
        look("hex_2", 34, 35);
        look("mix_paladin4_hex4", 0, 1, 4, 5, 32, 33, 34, 35);
        look("mix_dragoon4_witch4", 6, 7, 10, 11, 20, 21, 22, 23);
        look("mix_storm4_plague4", 12, 13, 16, 17, 26, 27, 28, 29);
        look("mix_witch4_hex4", 18, 19, 22, 23, 32, 33, 34, 35);
        look("mix_plague4_hex4", 24, 25, 28, 29, 32, 33, 34, 35);
        look("mix_paladin4_plague4", 0, 1, 4, 5, 26, 27, 28, 29);
        look("mix_hex6_witch2", 30, 31, 32, 33, 34, 35, 22, 23);
        look("mix_witch6_hex2", 18, 19, 20, 21, 22, 23, 34, 35);
        look("mix_paladin6_witch2", 0, 1, 2, 3, 4, 5, 22, 23);
        // Two of four sets each: a helmet and a chestplate, leggings and boots, and two pairs of a ring and a trinket.
        look("mix_four", 18, 19, 26, 27, 34, 35, 10, 11);
        // The skull's mark, and an enemy frozen solid.
        then(5, () -> {
            mc.options.hideGui = false;
            mc.options.fov().set(70);
            dress(18, 19, 20, 21, 22, 23);
            view(CameraType.FIRST_PERSON, 180, 5);
            server(p -> {
                Mana.set(p, 300);
                SkillSlots.get(p).readyAt().clear();
                for (int i = 0; i < 3; i++) {
                    Mob pillager = EntityType.PILLAGER.create(p.level());
                    pillager.moveTo(p.getX() - 3 + 3 * i, p.getY(), p.getZ() - 6, 0, 0);
                    p.level().addFreshEntity(pillager);
                    pillager.setNoAi(true);
                }
                p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, p.position().add(0, 1, -6));
            });
        });
        then(20, () -> {
            view(CameraType.FIRST_PERSON, 180, 5);
            server(p -> {
                for (int i = 0; i < 20; i++) net.scorchedskills.armor.FrostWitch.watch(p, true);
            });
            ModNetwork.sendUseArmorPower();
        });
        then(8, () -> {
            expect("one marked on the client", ArmorVision.marked() >= 0);
            expect("Cold Snap on the client", net.scorchedskills.armor.SetCharges.client(net.scorchedskills.armor.SetCharges.Charge.COLD_SNAP) == 1);
            picture("mark");
            dress(24, 25, 26, 27, 28, 29);
        });
        then(10, ModNetwork::sendUseArmorPower);
        then(50, () -> {
            expect("a cloud on the client", StreamSupport.stream(mc.level.entitiesForRendering().spliterator(), false).anyMatch(e -> e instanceof net.scorchedskills.armor.Miasma));
            expect("no mark without the skull", ArmorVision.marked() < 0);
            picture("miasma");
            dress(30, 31, 32, 33, 34, 35);
            server(p -> p.serverLevel().getAllEntities().forEach(e -> {
                if (e instanceof Mob mob) mob.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.INVISIBILITY, 2000, 0, false, false));
            }));
        });
        then(15, () -> {
            long seen = StreamSupport.stream(mc.level.entitiesForRendering().spliterator(), false).filter(SetVision::isOutlined).count();
            expect("three invisible ones outlined: " + seen, seen == 3);
            picture("seers_brim");
            // Up in the air, aiming with a gun.
            server(p -> {
                p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
                p.setInvulnerable(true);
                p.serverLevel().getAllEntities().forEach(e -> {
                    if (e instanceof Mob) e.discard();
                });
                p.getInventory().selected = 8;
                p.getInventory().setItem(8, GunSpellGameTests.reactive(p.level(), GunSpellGameTests.pistol(), 1, com.hollingsworth.arsnouveau.common.spell.effect.EffectHarm.INSTANCE));
                Mana.set(p, 300);
                p.connection.teleport(p.getX(), p.getY() + 12, p.getZ(), 180, 5);
            });
        });
        double[] from = new double[1];
        then(3, () -> mc.player.getInventory().selected = 8);
        then(6, () -> net.minecraft.client.KeyMapping.set(top.ribs.scguns.client.KeyBinds.getAimMapping().getKey(), true));
        then(20, () -> {
            from[0] = mc.player.getY();
            view(CameraType.THIRD_PERSON_BACK, 180, 10);
        });
        then(100, () -> {
            double fell = from[0] - mc.player.getY();
            expect("hovers for five seconds: fell " + fell, fell < 0.5 && !mc.player.onGround());
            picture("hover");
            net.minecraft.client.KeyMapping.set(top.ribs.scguns.client.KeyBinds.getAimMapping().getKey(), false);
        });
        then(40, () -> {
            expect("falls after aiming", mc.player.onGround());
            server(p -> {
                p.setInvulnerable(false);
                p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
            });
            dress(1, 2, 3, 4, 5);
        });
    }
}
