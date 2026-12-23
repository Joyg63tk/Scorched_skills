package net.scorchedskills.event;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.scorchedskills.ScorchedSkills;
import net.scorchedskills.compat.ScorchedGunsCompat;
import net.scorchedskills.keyword.Keywords;
import net.scorchedskills.player.PlayerSkills;
import net.scorchedskills.skill.SkillEffect;
import net.scorchedskills.skill.SkillTrees;
import net.scorchedskills.skill.Trigger;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Runs action effects (apply_effect, ignite, load_ammo) when their trigger happens: a gun hit, a gun
 * kill, or a finished reload. Hits and kills are reported by CombatEvents; reloads are watched here.
 */
@EventBusSubscriber(modid = ScorchedSkills.MODID)
public final class Triggers {
    private record ReloadStart(Item item, int ammo) {}

    private static final Map<UUID, ReloadStart> RELOADS = new ConcurrentHashMap<>();

    private Triggers() {}

    /**
     * Fires every effect with this trigger whose keywords match, each with its own "chance" per rank.
     *
     * @param target the entity that was hit or killed; null for reloads
     * @param weapon the gun involved; load_ammo only loads it if it is still in the player's main hand
     */
    public static void fire(Trigger trigger, Player player, Set<String> keywords, @Nullable LivingEntity target,
                            ItemStack weapon, List<PlayerSkills.ActiveEffect> effects, RandomSource random) {
        for (PlayerSkills.ActiveEffect a : effects) {
            SkillEffect e = a.effect();
            if (e.trigger() != trigger || !e.condition().test(keywords)) continue;
            if (random.nextDouble() >= e.chance() * a.rank()) continue;
            LivingEntity who = e.self() ? player : target;
            switch (e.type()) {
                case APPLY_EFFECT -> {
                    if (who != null && who.isAlive()) {
                        BuiltInRegistries.MOB_EFFECT.getHolder(e.id()).ifPresent(h ->
                                who.addEffect(new MobEffectInstance(h, e.duration(), e.amplifier()), player));
                    }
                }
                case IGNITE -> {
                    if (who != null && who.isAlive()) who.igniteForSeconds((float) e.seconds());
                }
                case LOAD_AMMO -> {
                    ItemStack held = player.getMainHandItem();
                    if (!weapon.isEmpty() && held.getItem() == weapon.getItem()) {
                        ScorchedGunsCompat.loadRounds(held, (int) e.value());
                    }
                }
                default -> {}
            }
        }
    }

    /** Called when a reload of the held gun finishes with more rounds than it started with. */
    public static void reloadFinished(Player player) {
        List<PlayerSkills.ActiveEffect> effects = PlayerSkills.get(player).activeEffects(SkillTrees.SERVER);
        if (effects.isEmpty()) return;
        ItemStack held = player.getMainHandItem();
        fire(Trigger.ON_RELOAD, player, Keywords.forHeld(player, held, effects), null, held, effects, player.getRandom());
    }

    /**
     * Scorched Guns reloads on the server while the player's "reloading" flag is set. A reload counts
     * when the flag goes off with the same gun in hand and more rounds loaded than when it went on.
     */
    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!event.getEntity().level().isClientSide) watchReload(event.getEntity());
    }

    /** One tick of reload watching for a server player. */
    public static void watchReload(Player player) {
        boolean reloading = ScorchedGunsCompat.isReloading(player);
        ReloadStart start = RELOADS.get(player.getUUID());
        if (reloading && start == null) {
            ItemStack held = player.getMainHandItem();
            if (ScorchedGunsCompat.isGun(held)) {
                RELOADS.put(player.getUUID(), new ReloadStart(held.getItem(), ScorchedGunsCompat.loadedAmmo(held)));
            }
        } else if (!reloading && start != null) {
            RELOADS.remove(player.getUUID());
            ItemStack held = player.getMainHandItem();
            if (held.getItem() == start.item() && ScorchedGunsCompat.loadedAmmo(held) > start.ammo()) {
                reloadFinished(player);
            }
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        RELOADS.remove(event.getEntity().getUUID());
    }
}
