package net.scorchedskills.gun;

import com.mojang.serialization.Codec;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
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
import top.ribs.scguns.common.AmmoContext;
import net.scorchedskills.ScorchedSkills;
import net.scorchedskills.SkillsConfig;
import net.scorchedskills.arcana.Mana;
import net.scorchedskills.compat.ScorchedGunsCompat;
import net.scorchedskills.dualwield.OffHandReload;
import net.scorchedskills.enchant.EnchantBonuses;
import net.scorchedskills.gem.GemEffect;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * The Arcana Feed enchantment: reloading takes Arcana instead of ammo. Every missing round costs Arcana by
 * its damage and the type of ammo. If the player can't pay for all of them, the reload uses ammo as usual.
 * The gun remembers how many of its rounds came from Arcana, so that these can't be unloaded as items.
 * The Blood Price gem makes any gun, mana guns too, take its owner's health in the same way, but never the last of it.
 * Rounds paid with health give nothing back.
 * Mana guns, those in the data map mana_guns, work the same without the enchantment, but never take ammo: they load as
 * many rounds as the player can pay for. Arcana Feed makes their rounds cheaper.
 */
@EventBusSubscriber(modid = ScorchedSkills.MODID)
public final class ArcanaRounds {
    public static final ResourceKey<Enchantment> ENCHANTMENT = ResourceKey.create(Registries.ENCHANTMENT, ScorchedSkills.id("arcana_feed"));

    /** How strong each type of ammo is beyond its damage: data/scorched_skills/data_maps/item/arcana_ammo.json. */
    public static final DataMapType<Item, Float> AMMO_COST = DataMapType.builder(ScorchedSkills.id("arcana_ammo"), Registries.ITEM, Codec.floatRange(0f, 10_000f))
            .synced(Codec.FLOAT, false).build();
    /** Guns that only ever reload with mana, and the mana for one round: data/scorched_skills/data_maps/item/mana_guns.json. */
    public static final DataMapType<Item, Float> MANA_GUNS = DataMapType.builder(ScorchedSkills.id("mana_guns"), Registries.ITEM, Codec.floatRange(0.01f, 10_000f))
            .synced(Codec.FLOAT, false).build();
    private static final float DEFAULT_AMMO_COST = 1.5f;
    /** Rounds that deal little or no damage, such as syringes, cost as much as this damage. */
    private static final float LEAST_DAMAGE = 5f;
    /** Reloading never takes the last half heart. */
    private static final float LEAST_HEALTH = 1f;

    /** What each reloading player's reload runs on, decided when it starts. A client and its own server share no map, because their players are equal. */
    private static final Map<Player, Reload> SERVER = new WeakHashMap<>(), CLIENT = new WeakHashMap<>();

    private record Reload(Item gun, boolean arcana) {}

    /** The player whose Arcana is turning into rounds right now. Only touched on the server thread. */
    private static Player loading;
    /** How many rounds that Arcana pays for. */
    private static int paidRounds;
    /** Whether the shot being fired is a round from Arcana. Only touched on the server thread. */
    private static boolean arcanaShot;

    private ArcanaRounds() {}

    /** Whether health pays for this gun's rounds instead of mana or ammo. */
    public static boolean takesHealth(ItemStack stack) {
        return GemEffect.BLOOD_PRICE.on(stack) > 0 && ScorchedGunsCompat.baseMagazineSize(stack) > 0;
    }

    /** What the player has to pay for this gun's rounds: mana, or the health they can lose and live. */
    private static float funds(Player player, ItemStack stack) {
        return takesHealth(stack) ? Math.max(0, player.getHealth() - LEAST_HEALTH) : Mana.amount(player);
    }

    private static boolean pay(Player player, ItemStack stack, float cost) {
        if (!takesHealth(stack)) return Mana.spend(player, cost);
        if (cost > funds(player, stack) + 1e-3f) return false;
        player.setHealth(Math.max(LEAST_HEALTH, player.getHealth() - cost));
        if (player.level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.DAMAGE_INDICATOR, player.getX(), player.getY(0.6), player.getZ(), 3, 0.2, 0.2, 0.2, 0.05);
        }
        return true;
    }

    /** For rounds that were paid for, but did not fit. */
    private static void payBack(Player player, ItemStack stack, float cost) {
        if (takesHealth(stack)) player.setHealth(player.getHealth() + cost);
        else Mana.add(player, cost);
    }

    public static void registerDataMap(RegisterDataMapTypesEvent event) {
        event.register(AMMO_COST);
        event.register(MANA_GUNS);
    }

    public static int level(ItemStack stack) {
        return EnchantBonuses.level(stack, ENCHANTMENT);
    }

    /** Whether this gun has no other ammo than mana. */
    public static boolean isManaGun(ItemStack stack) {
        return stack.getItemHolder().getData(MANA_GUNS) != null;
    }

    /** Arcana, or health if takesHealth, for one round of this ammo in this gun. 0 if the gun reloads with neither. */
    public static float roundCost(ItemStack stack, Item ammo) {
        if (takesHealth(stack)) {
            // The same for any full magazine of equally strong ammo, so that guns with big magazines can be paid for too.
            Item round = ammo == null ? ScorchedGunsCompat.reloadAmmo(stack) : ammo;
            Float strength = round == null ? null : round.builtInRegistryHolder().getData(AMMO_COST);
            return GemEffect.BLOOD_PRICE.on(stack) * (strength == null ? DEFAULT_AMMO_COST : strength) / ScorchedGunsCompat.baseMagazineSize(stack);
        }
        Float own = stack.getItemHolder().getData(MANA_GUNS);
        if (own != null) return (float) (own * Math.max(0.1, 1 - SkillsConfig.MANA_FEED_LESS_PER_LEVEL.get() * level(stack)));
        int level = ScorchedGunsCompat.baseMagazineSize(stack) > 0 ? level(stack) : 0;
        if (level <= 0 || ammo == null) return 0;
        Float strength = ammo.builtInRegistryHolder().getData(AMMO_COST);
        double share = Math.max(0.1, 1 - SkillsConfig.MANA_FEED_LESS_PER_LEVEL.get() * (level - 1));
        return (float) (SkillsConfig.MANA_FEED_PER_DAMAGE.get() * share * (strength == null ? DEFAULT_AMMO_COST : strength)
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

    private static boolean usesArcana(Player player, ItemStack stack) {
        return (level(stack) > 0 || isManaGun(stack) || takesHealth(stack)) && ScorchedGunsCompat.baseMagazineSize(stack) > 0 && !ScorchedGunsCompat.hasFreeAmmo(player);
    }

    /** Whether this gun has Arcana Feed and its holder lacks the Arcana for all of the missing rounds, or for even one if it is a mana gun. */
    public static boolean lacksMana(Player player, ItemStack stack) {
        return usesArcana(player, stack) && funds(player, stack) < neededCost(stack);
    }

    private static float neededCost(ItemStack stack) {
        return isManaGun(stack) ? missing(stack) > 0 ? roundCost(stack, null) : 0 : missingCost(stack);
    }

    /** Rounds of a mana gun that the player has the mana for. */
    public static int affordable(Player player, ItemStack stack) {
        return (int) (funds(player, stack) / roundCost(stack, null) + 1e-3);
    }

    /** The ammo that a reload with Arcana finds: enough for any gun, or while it is being loaded what has been paid for. */
    public static AmmoContext supply(Player player, Item ammo) {
        return ScorchedGunsCompat.ammo(ammo, loading == player ? paidRounds : Integer.MAX_VALUE);
    }

    /** Whether nothing but mana may load this gun now: a mana gun, unless its holder reloads for free. */
    public static boolean refusesAmmo(Player player, ItemStack stack) {
        return isManaGun(stack) && !ScorchedGunsCompat.hasFreeAmmo(player);
    }

    /** Whether the reload of this gun takes Arcana. Stays the same until the reload ends, even if the Arcana changes. */
    public static boolean feeds(Player player, ItemStack stack) {
        boolean client = player.level().isClientSide;
        if (!client && loading == player) return true;
        if (!usesArcana(player, stack)) return false;
        boolean enough = !lacksMana(player, stack);
        if (!isReloading(player)) return enough;

        Map<Player, Reload> reloads = client ? CLIENT : SERVER;
        Reload reload = reloads.get(player);
        if (reload == null || reload.gun() != stack.getItem()) {
            reload = new Reload(stack.getItem(), enough);
            reloads.put(player, reload);
            if (!enough && !client) tellLacking(player, stack, !isManaGun(stack) && ScorchedGunsCompat.carriesReloadAmmo(player, stack));
        }
        return reload.arcana();
    }

    private static boolean isReloading(Player player) {
        return ScorchedGunsCompat.isReloading(player) || !player.level().isClientSide && OffHandReload.isReloading(player);
    }

    public static void tellLacking(Player player, ItemStack stack, boolean usesAmmo) {
        String key = "message.scorched_skills." + (takesHealth(stack) ? "blood_price" : "arcana_feed") + (usesAmmo ? ".uses_ammo" : ".lacking");
        player.displayClientMessage(Component.translatable(key,
                stack.getHoverName(), Mth.ceil(neededCost(stack)), Mth.floor(funds(player, stack))).withStyle(ChatFormatting.RED), true);
    }

    /** Whether the player could fill the emptied gun with this ammo from Arcana, for choosing the ammo type. */
    public static boolean couldLoad(Player player, ItemStack stack, Item ammo) {
        return usesArcana(player, stack)
                && funds(player, stack) + returned(stack, arcanaRounds(stack)) >= roundCost(stack, ammo) * ScorchedGunsCompat.magazineSize(stack);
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
        if (isManaGun(stack)) rounds = Math.min(rounds, Math.max(1, affordable(player, stack)));
        // Something else, such as a skill, may have used the Arcana since the reload began.
        if (!pay(player, stack, cost * rounds)) {
            SERVER.put(player, new Reload(stack.getItem(), false));
            boolean ammo = ScorchedGunsCompat.carriesReloadAmmo(player, stack);
            tellLacking(player, stack, ammo);
            if (ammo) putRounds.run();
            return;
        }
        loading = player;
        paidRounds = rounds;
        try {
            putRounds.run();
        } finally {
            loading = null;
        }
        int added = Math.max(0, ScorchedGunsCompat.loadedAmmo(stack) - before);
        if (added < rounds) payBack(player, stack, cost * (rounds - added));
        ScorchedGunsCompat.setArcanaRounds(stack, fromArcana + added);
    }

    /** Rounds in this gun that came from Arcana. The others are fired first. */
    public static int arcanaRounds(ItemStack stack) {
        return Math.min(ScorchedGunsCompat.arcanaRounds(stack), ScorchedGunsCompat.loadedAmmo(stack));
    }

    private static float returned(ItemStack stack, int rounds) {
        return rounds <= 0 || takesHealth(stack) ? 0 : rounds * roundCost(stack, ScorchedGunsCompat.reloadAmmo(stack));
    }

    /** Loads up to this many rounds into a mana gun at once, for the usual mana. */
    public static int loadPaid(Player player, ItemStack stack, int rounds) {
        rounds = Math.min(rounds, affordable(player, stack));
        if (rounds <= 0 || !pay(player, stack, roundCost(stack, null) * rounds)) return 0;
        int fromArcana = arcanaRounds(stack);
        rounds = ScorchedGunsCompat.loadRounds(stack, rounds);
        ScorchedGunsCompat.setArcanaRounds(stack, fromArcana + rounds);
        return rounds;
    }

    /** Turns up to "most" Arcana rounds back into Arcana before Scorched Guns hands out the gun's rounds as items. */
    public static void takeOut(ServerPlayer player, ItemStack stack, int most) {
        int rounds = Math.min(most, arcanaRounds(stack));
        // The free rounds that talents put into a mana gun are worth nothing outside of it.
        if (isManaGun(stack)) ScorchedGunsCompat.removeRounds(stack, Math.max(0, Math.min(most, ScorchedGunsCompat.loadedAmmo(stack)) - rounds));
        if (rounds <= 0) return;
        Mana.add(player, returned(stack, rounds));
        int left = arcanaRounds(stack) - rounds;
        ScorchedGunsCompat.removeRounds(stack, rounds);
        ScorchedGunsCompat.setArcanaRounds(stack, left);
    }

    /**
     * The client empties the gun and starts the reload before the server has turned its Arcana rounds back into
     * Arcana. Counts them already, or the reload would fail for lack of Arcana that is on its way.
     */
    public static void expectReturned(Player player, ItemStack stack) {
        Mana.add(player, returned(stack, arcanaRounds(stack)));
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
