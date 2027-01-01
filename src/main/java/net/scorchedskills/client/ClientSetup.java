package net.scorchedskills.client;

import com.hollingsworth.arsnouveau.api.spell.Spell;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.client.settings.KeyModifier;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.scorchedskills.ScorchedSkills;
import net.scorchedskills.arcana.ArcanaParticles;
import net.scorchedskills.arcana.SkillSlots;
import net.scorchedskills.armor.ArmorContent;
import net.scorchedskills.armor.ArmorSets;
import net.scorchedskills.armor.SetCharges;
import net.scorchedskills.compat.create.CreateClient;
import net.scorchedskills.core.SoulCoreContent;
import net.scorchedskills.enchant.EnchantBonuses;
import net.minecraft.util.Mth;
import net.scorchedskills.compat.ScorchedGunsCompat;
import net.scorchedskills.gun.ArcanaRounds;
import net.scorchedskills.gun.GunSpells;
import net.scorchedskills.fuel.FuelContent;
import net.scorchedskills.machine.MachineContent;
import org.lwjgl.glfw.GLFW;


public final class ClientSetup {
    public static final KeyMapping OPEN_SKILLS = new KeyMapping(
            "key.scorched_skills.open", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_K, "key.categories.scorched_skills");

    /** Held in the skill tree to keep a tooltip in place while the mouse moves onto its keywords. */
    public static final KeyMapping PIN_TOOLTIP = new KeyMapping(
            "key.scorched_skills.pin_tooltip", KeyConflictContext.GUI,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_LEFT_SHIFT, "key.categories.scorched_skills");

    /** Switches a gun between talent full auto and semi-auto. */
    public static final KeyMapping FIRE_MODE = new KeyMapping(
            "key.scorched_skills.fire_mode", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_G, "key.categories.scorched_skills");

    /** One per skill slot: Alt with 1 to 4, since Scorched Guns already uses most of the letters nearby. */
    public static final KeyMapping[] USE_SKILL = new KeyMapping[SkillSlots.SLOTS];

    /** The power of the worn set chestplate, next to the skill slots. */
    public static final KeyMapping USE_ARMOR_POWER = new KeyMapping("key.scorched_skills.use_armor_power", KeyConflictContext.IN_GAME, KeyModifier.ALT,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_5, "key.categories.scorched_skills");

    static {
        for (int i = 0; i < USE_SKILL.length; i++) {
            USE_SKILL[i] = new KeyMapping("key.scorched_skills.use_skill_" + (i + 1), KeyConflictContext.IN_GAME, KeyModifier.ALT,
                    InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_1 + i, "key.categories.scorched_skills");
        }
    }

    private ClientSetup() {}

    /** Key mappings do not track presses while a screen is open, so ask the window. */
    public static boolean isPinHeld() {
        InputConstants.Key key = PIN_TOOLTIP.getKey();
        long window = Minecraft.getInstance().getWindow().getWindow();
        if (key.getValue() < 0) return false;
        if (key.getType() == InputConstants.Type.MOUSE) return GLFW.glfwGetMouseButton(window, key.getValue()) == GLFW.GLFW_PRESS;
        return key.getType() == InputConstants.Type.KEYSYM && InputConstants.isKeyDown(window, key.getValue());
    }

    @EventBusSubscriber(modid = ScorchedSkills.MODID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
    public static final class ModBus {
        @SubscribeEvent
        public static void onKeys(RegisterKeyMappingsEvent event) {
            event.register(OPEN_SKILLS);
            event.register(PIN_TOOLTIP);
            event.register(FIRE_MODE);
            for (KeyMapping key : USE_SKILL) event.register(key);
            event.register(USE_ARMOR_POWER);
        }

        @SubscribeEvent
        public static void onScreens(RegisterMenuScreensEvent event) {
            event.register(SoulCoreContent.SOUL_CORE_MENU.get(), SoulCoreScreen::new);
        }

        /** Mobs aim at it, but there is nothing to see. */
        @SubscribeEvent
        public static void onRenderers(EntityRenderersEvent.RegisterRenderers event) {
            event.registerEntityRenderer(SoulCoreContent.ATTACK_TARGET.get(), NoopRenderer::new);
            GadgetRenderers.register(event);
            event.registerEntityRenderer(ArmorContent.AEGIS.get(), AegisRenderer::new);
            event.registerEntityRenderer(ArmorContent.MIASMA.get(), NoopRenderer::new);
            MachineRenderers.register(event);
            FuelRenderers.register(event);
            LiftRenderers.register(event);
            DefenseRenderers.register(event);
            WeaponRenderers.register(event);
            event.registerBlockEntityRenderer(MachineContent.LEYLINE_COMPASS_ENTITY.get(), LeylineCompassRenderer::new);
            if (MachineContent.CREATE) CreateClient.registerRenderers(event);
        }

        /** On both player models, the one with wide arms and the one with slim arms. */
        @SubscribeEvent
        public static void onLayers(EntityRenderersEvent.AddLayers event) {
            for (var skin : event.getSkins()) {
                if (event.getSkin(skin) instanceof PlayerRenderer players) players.addLayer(new RegaliaLayer(players));
            }
        }

        /** Models that belong to no block or item. */
        @SubscribeEvent
        public static void onModels(ModelEvent.RegisterAdditional event) {
            event.register(LeylineCompassRenderer.NEEDLE);
            GadgetRenderers.registerModels(event);
            MachineRenderers.registerModels(event);
            FuelRenderers.registerModels(event);
            LiftRenderers.registerModels(event);
            DefenseRenderers.registerModels(event);
            WeaponRenderers.registerModels(event);
        }

        @SubscribeEvent
        public static void onParticles(RegisterParticleProvidersEvent event) {
            event.registerSpriteSet(ArcanaParticles.MOTE.get(), ArcanaMoteParticle.Provider::new);
            event.registerSpriteSet(ArcanaParticles.FOG.get(), GraveFog.Provider::new);
        }

        @SubscribeEvent
        public static void onClientExtensions(RegisterClientExtensionsEvent event) {
            for (FuelContent.Fuel fuel : FuelContent.FUELS) event.registerFluidType(new FuelLook(0xF0000000 | fuel.color()), fuel.type().get());
        }

        @SubscribeEvent
        public static void onSetup(FMLClientSetupEvent event) {
            event.enqueueWork(() -> {
                GearRenderers.setUp();
                if (MachineContent.CREATE) CreateClient.setUp();
                for (FuelContent.Fuel fuel : FuelContent.FUELS) {
                    ItemBlockRenderTypes.setRenderLayer(fuel.still().get(), RenderType.translucent());
                    ItemBlockRenderTypes.setRenderLayer(fuel.flowing().get(), RenderType.translucent());
                }
            });
        }

        @SubscribeEvent
        public static void onGuiLayers(RegisterGuiLayersEvent event) {
            event.registerAbove(VanillaGuiLayers.HOTBAR, ScorchedSkills.id("arcana"), ArcanaHud::render);
            event.registerBelowAll(ScorchedSkills.id("scope_tint"), ScopeVision::renderTint);
            event.registerAbove(VanillaGuiLayers.CROSSHAIR, ScorchedSkills.id("stalkers"), SetVision::renderStalkers);
            event.registerAbove(VanillaGuiLayers.CROSSHAIR, ScorchedSkills.id("marked"), SetVision::renderMark);
        }
    }

    @EventBusSubscriber(modid = ScorchedSkills.MODID, value = Dist.CLIENT)
    public static final class GameBus {
        @SubscribeEvent
        public static void onTick(ClientTickEvent.Post event) {
            Minecraft mc = Minecraft.getInstance();
            ScopeVision.tick(mc);
            DoubleJump.tick(mc);
            Hover.tick(mc);
            while (OPEN_SKILLS.consumeClick()) {
                if (mc.player != null && mc.screen == null) mc.setScreen(new SkillTreeScreen());
            }
            while (FIRE_MODE.consumeClick()) {
                if (mc.player != null && mc.screen == null) net.scorchedskills.network.ModNetwork.sendToggleFireMode();
            }
            while (USE_ARMOR_POWER.consumeClick()) {
                if (mc.player != null && mc.screen == null && ArmorSets.power(mc.player) != null) net.scorchedskills.network.ModNetwork.sendUseArmorPower();
            }
            for (int i = 0; i < USE_SKILL.length; i++) {
                while (USE_SKILL[i].consumeClick()) {
                    if (mc.player != null && mc.screen == null && !ClientSkillSlots.slots().get(i).isEmpty()) {
                        net.scorchedskills.network.ModNetwork.sendUseSkill(i);
                    }
                }
            }
        }

        /** Respawning and changing dimension replace the player, so point the bonus at the new one. */
        @SubscribeEvent
        public static void onClone(ClientPlayerNetworkEvent.Clone event) {
            EnchantBonuses.clientPlayerReplaced(event.getNewPlayer());
        }

        @SubscribeEvent
        public static void onDisconnect(ClientPlayerNetworkEvent.LoggingOut event) {
            EnchantBonuses.clearClient();
            ClientSkillSlots.clear();
            ScopeVision.clear();
            ArmorVision.clear();
            SetCharges.setClient(java.util.List.of());
        }

        /** Lists talent enchantment levels on the held gun, since they are not stored on the item. */
        @SubscribeEvent
        public static void onTooltip(ItemTooltipEvent event) {
            ItemStack stack = event.getItemStack();
            SetTooltip.add(stack, event.getToolTip());
            float arcana = ArcanaRounds.fullCost(stack);
            if (ArcanaRounds.takesHealth(stack)) {
                event.getToolTip().add(Component.translatable("tooltip.scorched_skills.blood_price", ItemAttributeModifiers.ATTRIBUTE_MODIFIER_FORMAT.format(arcana),
                        new ItemStack(ScorchedGunsCompat.reloadAmmo(stack)).getHoverName()).withStyle(ChatFormatting.RED));
            } else if (ArcanaRounds.isManaGun(stack)) {
                event.getToolTip().add(1, Component.translatable(stack.getDescriptionId() + ".desc").withStyle(ChatFormatting.GRAY));
                float round = ArcanaRounds.roundCost(stack, null);
                event.getToolTip().add(2, Component.translatable("tooltip.scorched_skills.mana_gun", ItemAttributeModifiers.ATTRIBUTE_MODIFIER_FORMAT.format(round),
                        Mth.ceil(round * ScorchedGunsCompat.magazineSize(stack))).withStyle(ChatFormatting.AQUA));
            } else if (arcana > 0) {
                event.getToolTip().add(Component.translatable("tooltip.scorched_skills.arcana_feed",
                        Mth.ceil(arcana), new ItemStack(ScorchedGunsCompat.reloadAmmo(stack)).getHoverName()).withStyle(ChatFormatting.AQUA));
            }
            Spell spell = GunSpells.castable(GunSpells.spell(stack));
            if (!spell.isEmpty()) {
                event.getToolTip().add(Component.translatable("tooltip.scorched_skills.gun_spell", spell.getCost(),
                        ItemAttributeModifiers.ATTRIBUTE_MODIFIER_FORMAT.format(GunSpells.seconds(stack))).withStyle(ChatFormatting.AQUA));
            }
            var bonuses = EnchantBonuses.forStack(stack);
            var registries = event.getContext().registries();
            if (bonuses.isEmpty() || registries == null) return;
            var lookup = registries.lookupOrThrow(Registries.ENCHANTMENT);
            bonuses.forEach((id, bonus) -> lookup.get(ResourceKey.create(Registries.ENCHANTMENT, id)).ifPresent(h -> {
                int stored = EnchantmentHelper.getTagEnchantmentLevel(h, stack);
                int extra = bonus.applyTo(stored) - stored;
                if (extra > 0) {
                    event.getToolTip().add(Component.translatable("tooltip.scorched_skills.talent_enchantment",
                            h.value().description(), extra).withStyle(ChatFormatting.AQUA));
                }
            }));
        }
    }
}
