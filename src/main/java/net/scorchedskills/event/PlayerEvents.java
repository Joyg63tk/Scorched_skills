package net.scorchedskills.event;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.scorchedskills.ScorchedSkills;
import net.scorchedskills.command.SkillCommands;
import net.scorchedskills.worldtier.MobArsenal;
import net.scorchedskills.compat.ScorchedGunsCompat;
import net.scorchedskills.dualwield.DualWield;
import net.scorchedskills.enchant.EnchantBonuses;
import net.scorchedskills.keyword.KeywordMappings;
import net.scorchedskills.keyword.Keywords;
import net.scorchedskills.network.ModNetwork;
import net.scorchedskills.player.PlayerSkills;
import net.scorchedskills.skill.EffectType;
import net.scorchedskills.skill.SkillEffect;
import net.scorchedskills.skill.SkillTreeLoader;
import net.scorchedskills.skill.SkillTrees;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/** Login sync, datapack reloads, commands, and skill attribute modifiers (refreshed twice a second). */
@EventBusSubscriber(modid = ScorchedSkills.MODID)
public final class PlayerEvents {
    /** Attribute modifiers currently applied to each player, so they can be removed on refresh. */
    private static final Map<Player, List<Applied>> APPLIED = new WeakHashMap<>();

    /** The main-hand item at the last refresh, so switching weapons refreshes at once. */
    private static final Map<Player, Item> LAST_HELD = new WeakHashMap<>();
    private static final ResourceLocation SPREAD = ResourceLocation.fromNamespaceAndPath("scguns", "spread_multiplier");
    private static final Map<Player, Boolean> LAST_AIM = new WeakHashMap<>();

    private PlayerEvents() {}

    @SubscribeEvent
    public static void onReloadListeners(AddReloadListenerEvent event) {
        event.addListener(new SkillTreeLoader());
        event.addListener(new KeywordMappings());
        event.addListener(new MobArsenal());
    }

    @SubscribeEvent
    public static void onDatapackSync(OnDatapackSyncEvent event) {
        if (event.getPlayer() != null) {
            ModNetwork.syncTrees(event.getPlayer());
            ModNetwork.syncSkills(event.getPlayer());
        } else {
            for (ServerPlayer p : event.getPlayerList().getPlayers()) {
                ModNetwork.syncTrees(p);
                ModNetwork.syncSkills(p);
            }
        }
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        SkillCommands.register(event.getDispatcher());
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) {
            PlayerSkills.get(p).ensureInitialized();
            PlayerSkills.get(p).refundRemovedTrees(SkillTrees.SERVER);
            ModNetwork.syncSkills(p);
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) {
            APPLIED.remove(p);
            ModNetwork.syncSkills(p);
        }
    }

    @SubscribeEvent
    public static void onChangeDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) ModNetwork.syncSkills(p);
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide) return;
        boolean aiming = ScorchedGunsCompat.isAiming(player);
        if (player.tickCount % 10 != 0 && LAST_HELD.get(player) == player.getMainHandItem().getItem()
                && Boolean.valueOf(aiming).equals(LAST_AIM.get(player))) return;
        LAST_AIM.put(player, aiming);
        refreshAttributes(player);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        EnchantBonuses.forget(event.getEntity());
        net.scorchedskills.gun.FireModes.forget(event.getEntity());
    }

    /**
     * Re-applies ATTRIBUTE effects (unconditional ones always, keyword ones only while a matching gun is
     * held) and ENCHANTMENT effects for the held gun.
     */
    public static void refreshAttributes(Player player) {
        List<PlayerSkills.ActiveEffect> effects = PlayerSkills.get(player).activeEffects(SkillTrees.SERVER);
        Set<String> held = ScorchedGunsCompat.isGun(player.getMainHandItem())
                ? Keywords.forHeld(player, player.getMainHandItem(), effects) : Set.of();
        LAST_HELD.put(player, player.getMainHandItem().getItem());
        if (player instanceof ServerPlayer p) DualWield.separateAnimations(p);
        if (EnchantBonuses.refresh(player, effects, held) && player instanceof ServerPlayer p) ModNetwork.syncEnchantBonus(p);

        // Sum the wanted amount per (attribute, operation).
        Map<String, double[]> wanted = new java.util.LinkedHashMap<>();
        Map<String, Holder<Attribute>> holders = new HashMap<>();
        Map<String, AttributeModifier.Operation> ops = new HashMap<>();
        // Firm Grip: while aiming, spread increases that only apply when hip firing turn into decreases.
        boolean flipHipSpread = held.contains("aiming") && effects.stream().anyMatch(a -> a.effect().type() == EffectType.FLIP_HIP_SPREAD);
        Set<String> asHipFire = new java.util.HashSet<>(held);
        asHipFire.remove("aiming");
        asHipFire.add("hip_fire");
        for (PlayerSkills.ActiveEffect a : effects) {
            SkillEffect e = a.effect();
            if (e.type() != EffectType.ATTRIBUTE) continue;
            double sign = 1;
            if (!e.condition().isAlways() && !e.condition().test(held)) {
                boolean flips = flipHipSpread && e.value() > 0 && e.id().equals(SPREAD) && e.condition().all().contains("hip_fire")
                        && e.condition().test(asHipFire);
                if (!flips) continue;
                sign = -1;
            }
            var holder = BuiltInRegistries.ATTRIBUTE.getHolder(e.id());
            if (holder.isEmpty()) continue;
            String key = e.id() + "/" + e.operation().name();
            wanted.computeIfAbsent(key, k -> new double[1])[0] += sign * e.value() * a.rank();
            holders.put(key, holder.get());
            ops.put(key, e.operation());
        }

        List<Applied> next = new ArrayList<>();
        for (Map.Entry<String, double[]> e : wanted.entrySet()) {
            AttributeModifier.Operation op = ops.get(e.getKey());
            ResourceLocation id = ScorchedSkills.id("skill_bonus/" + op.name().toLowerCase(Locale.ROOT));
            next.add(new Applied(holders.get(e.getKey()), id, e.getValue()[0], op));
        }
        List<Applied> previous = APPLIED.getOrDefault(player, List.of());
        if (previous.equals(next)) return;

        for (Applied old : previous) {
            AttributeInstance inst = player.getAttribute(old.attribute());
            if (inst != null) inst.removeModifier(old.id());
        }
        for (Applied a : next) {
            AttributeInstance inst = player.getAttribute(a.attribute());
            if (inst == null) continue;
            inst.removeModifier(a.id());
            inst.addTransientModifier(new AttributeModifier(a.id(), a.amount(), a.operation()));
        }
        APPLIED.put(player, next);
    }

    private record Applied(Holder<Attribute> attribute, ResourceLocation id, double amount, AttributeModifier.Operation operation) {}
}
