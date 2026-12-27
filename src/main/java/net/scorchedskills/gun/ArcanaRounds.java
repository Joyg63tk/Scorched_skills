package net.scorchedskills.gun;

import com.mojang.serialization.Codec;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.registries.datamaps.DataMapType;
import net.neoforged.neoforge.registries.datamaps.RegisterDataMapTypesEvent;
import net.scorchedskills.ScorchedSkills;
import net.scorchedskills.SkillsConfig;
import net.scorchedskills.arcana.PlayerArcana;
import net.scorchedskills.client.ClientArcana;
import net.scorchedskills.compat.ScorchedGunsCompat;
import net.scorchedskills.dualwield.OffHandReload;
import net.scorchedskills.enchant.EnchantBonuses;
import net.scorchedskills.network.ModNetwork;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * The Arcana Feed enchantment: reloading takes Arcana instead of ammo. Every missing round costs Arcana by
 * its damage and the type of ammo. If the player can't pay for all of them, the reload uses ammo as usual.
 * The gun remembers how many of its rounds came from Arcana, so that these can't be unloaded as items.
 */
@EventBusSubscriber(modid = ScorchedSkills.MODID)
public final class ArcanaRounds {
    public static final ResourceKey<Enchantment> ENCHANTMENT = ResourceKey.create(Registries.ENCHANTMENT, ScorchedSkills.id("arcana_feed"));

    /** How strong each type of ammo is beyond its damage: data/scorched_skills/data_maps/item/arcana_ammo.json. */
    public static final DataMapType<Item, Float> AMMO_COST = DataMapType.builder(ScorchedSkills.id("arcana_ammo"), Registries.ITEM, Codec.floatRange(0f, 10_000f))
            .synced(Codec.FLOAT, false).build();
    private static final float DEFAULT_AMMO_COST = 1.5f;
    /** Rounds that deal little or no damage, such as syringes, cost as much as this damage. */
    private static final float LEAST_DAMAGE = 5f;

    /** What each reloading player's reload runs on, decided when it starts. A client and its own server share no map, because their players are equal. */
    private static final Map<Player, Reload> SERVER = new WeakHashMap<>(), CLIENT = new WeakHashMap<>();

    private record Reload(Item gun, boolean arcana) {}

    /** The player whose Arcana is turning into rounds right now. Only touched on the server thread. */
    private static Player loading;
    /** Whether the shot being fired is a round from Arcana. Only touched on the server thread. */
    private static boolean arcanaShot;

    private ArcanaRounds() {}

    public static void registerDataMap(RegisterDataMapTypesEvent event) {
        event.register(AMMO_COST);
    }

    public static int level(ItemStack stack) {
        int level = 0;
        for (Holder<Enchantment> enchantment : stack.getEnchantments().keySet()) {
            if (enchantment.is(ENCHANTMENT)) level = stack.getEnchantments().getLevel(enchantment);
        }
        return EnchantBonuses.apply(level, stack, ENCHANTMENT);
    }

    /** Arcana for one round of this ammo in this gun, or 0 if the gun does not reload with Arcana. */
    public static float roundCost(ItemStack stack, Item ammo) {
        int level = ScorchedGunsCompat.baseMagazineSize(stack) > 0 ? level(stack) : 0;
        if (level <= 0 || ammo == null) return 0;
        Float strength = ammo.builtInRegistryHolder().getData(AMMO_COST);
        double share = Math.max(0.1, 1 - SkillsConfig.ARCANA_FEED_LESS_PER_LEVEL.get() * (level - 1));
        return (float) (SkillsConfig.ARCANA_FEED_PER_DAMAGE.get() * share * (strength == null ? DEFAULT_AMMO_COST : strength)
                * Math.max(LEAST_DAMAGE, ScorchedGunsCompat.roundDamage(stack, ammo)));
    }

    /** Arcana to fill the empty gun with the ammo it is set to, or 0 if it does not reload with Arcana. */
    public static float fullCost(ItemStack stack) {
        return roundCost(stack, ScorchedGunsCompat.reloadAmmo(stack)) * ScorchedGunsCompat.magazineSize(stack);
    }

    /** Arcana for the rounds missing now. */
    public static float missingCost(ItemStack stack) {
        return roundCost(stack, ScorchedGunsCompat.reloadAmmo(stack)) * missing(stack);
    }

    private static int missing(ItemStack stack) {
        return Math.max(0, ScorchedGunsCompat.magazineSize(stack) - ScorchedGunsCompat.loadedAmmo(stack));
    }

    private static float arcana(Player player) {
        return player.level().isClientSide ? ClientArcana.amount() : PlayerArcana.get(player).amount(player);
    }

    private static boolean usesArcana(Player player, ItemStack stack) {
        return level(stack) > 0 && ScorchedGunsCompat.baseMagazineSize(stack) > 0 && !ScorchedGunsCompat.hasFreeAmmo(player);
    }

    /** Whether this gun has Arcana Feed and its holder lacks the Arcana for all of the missing rounds. */
    public static boolean lacksArcana(Player player, ItemStack stack) {
        return usesArcana(player, stack) && arcana(player) < missingCost(stack);
    }

    /** Whether the reload of this gun takes Arcana. Stays the same until the reload ends, even if the Arcana changes. */
    public static boolean feeds(Player player, ItemStack stack) {
        boolean client = player.level().isClientSide;
        if (!client && loading == player) return true;
        if (!usesArcana(player, stack)) return false;
        boolean enough = !lacksArcana(player, stack);
        if (!isReloading(player)) return enough;

        Map<Player, Reload> reloads = client ? CLIENT : SERVER;
        Reload reload = reloads.get(player);
        if (reload == null || reload.gun() != stack.getItem()) {
            reload = new Reload(stack.getItem(), enough);
            reloads.put(player, reload);
            if (!enough && !client) tellLacking(player, stack, ScorchedGunsCompat.carriesReloadAmmo(player, stack));
        }
        return reload.arcana();
    }

    private static boolean isReloading(Player player) {
        return ScorchedGunsCompat.isReloading(player) || !player.level().isClientSide && OffHandReload.isReloading(player);
    }

    public static void tellLacking(Player player, ItemStack stack, boolean usesAmmo) {
        player.displayClientMessage(Component.translatable(
                usesAmmo ? "message.scorched_skills.arcana_feed.uses_ammo" : "message.scorched_skills.arcana_feed.lacking",
                stack.getHoverName(), Mth.ceil(missingCost(stack)), Mth.floor(arcana(player))).withStyle(ChatFormatting.RED), true);
    }

    /** Whether the player could fill the emptied gun with this ammo from Arcana, for choosing the ammo type. */
    public static boolean couldLoad(Player player, ItemStack stack, Item ammo) {
        return usesArcana(player, stack)
                && arcana(player) + returned(stack, arcanaRounds(stack)) >= roundCost(stack, ammo) * ScorchedGunsCompat.magazineSize(stack);
    }

    /** Scorched Guns puts rounds into the gun in the main hand. Takes the Arcana for them if this reload runs on it. */
    public static void load(ServerPlayer player, Runnable putRounds) {
        ItemStack stack = player.getMainHandItem();
        if (!feeds(player, stack)) {
            putRounds.run();
            return;
        }
        int before = ScorchedGunsCompat.loadedAmmo(stack);
        int fromArcana = arcanaRounds(stack);
        int rounds = Math.min(missing(stack), ScorchedGunsCompat.roundsPerLoad(stack));
        float cost = roundCost(stack, ScorchedGunsCompat.reloadAmmo(stack));
        // Something else, such as a skill, may have used the Arcana since the reload began.
        if (!PlayerArcana.get(player).spend(player, cost * rounds)) {
            SERVER.put(player, new Reload(stack.getItem(), false));
            boolean ammo = ScorchedGunsCompat.carriesReloadAmmo(player, stack);
            tellLacking(player, stack, ammo);
            if (ammo) putRounds.run();
            return;
        }
        loading = player;
        try {
            putRounds.run();
        } finally {
            loading = null;
        }
        int added = Math.max(0, ScorchedGunsCompat.loadedAmmo(stack) - before);
        if (added < rounds) PlayerArcana.get(player).add(player, cost * (rounds - added));
        ScorchedGunsCompat.setArcanaRounds(stack, fromArcana + added);
        ModNetwork.syncArcana(player);
    }

    /** Rounds in this gun that came from Arcana. The others are fired first. */
    public static int arcanaRounds(ItemStack stack) {
        return Math.min(ScorchedGunsCompat.arcanaRounds(stack), ScorchedGunsCompat.loadedAmmo(stack));
    }

    private static float returned(ItemStack stack, int rounds) {
        return rounds <= 0 ? 0 : rounds * roundCost(stack, ScorchedGunsCompat.reloadAmmo(stack));
    }

    /** Turns up to "most" Arcana rounds back into Arcana before Scorched Guns hands out the gun's rounds as items. */
    public static void takeOut(ServerPlayer player, ItemStack stack, int most) {
        int rounds = Math.min(most, arcanaRounds(stack));
        if (rounds <= 0) return;
        PlayerArcana.get(player).add(player, returned(stack, rounds));
        int left = arcanaRounds(stack) - rounds;
        ScorchedGunsCompat.removeRounds(stack, rounds);
        ScorchedGunsCompat.setArcanaRounds(stack, left);
        ModNetwork.syncArcana(player);
    }

    /**
     * The client empties the gun and starts the reload before the server has turned its Arcana rounds back into
     * Arcana. Counts them already, or the reload would fail for lack of Arcana that is on its way.
     */
    public static void expectReturned(Player player, ItemStack stack) {
        ClientArcana.expect(returned(stack, arcanaRounds(stack)), PlayerArcana.max(player));
    }

    public static void beforeShot(ItemStack stack) {
        int rounds = arcanaRounds(stack);
        arcanaShot = rounds > 0 && rounds == ScorchedGunsCompat.loadedAmmo(stack);
    }

    public static void afterShot(ItemStack stack) {
        int rounds = arcanaRounds(stack);
        if (rounds != ScorchedGunsCompat.arcanaRounds(stack)) ScorchedGunsCompat.setArcanaRounds(stack, rounds);
    }

    /** Rounds from Arcana have no cartridge, so they leave no casing to collect. */
    public static boolean isArcanaShot() {
        return arcanaShot;
    }

    @SubscribeEvent
    public static void afterTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (!isReloading(player)) (player.level().isClientSide ? CLIENT : SERVER).remove(player);
    }
}
