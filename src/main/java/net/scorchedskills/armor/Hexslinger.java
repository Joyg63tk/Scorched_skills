package net.scorchedskills.armor;

import com.hollingsworth.arsnouveau.api.event.SpellDamageEvent;
import com.hollingsworth.arsnouveau.api.perk.PerkAttributes;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.scorchedskills.ScorchedSkills;
import net.scorchedskills.arcana.Mana;
import net.scorchedskills.armor.SetPiece.Part;
import net.scorchedskills.compat.ScorchedGunsCompat;
import net.scorchedskills.element.HolyDamage;
import net.scorchedskills.event.Triggers;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/** The magic set, which casts through guns. The helmet's outlines are drawn on the client. */
@EventBusSubscriber(modid = ScorchedSkills.MODID)
public final class Hexslinger {
    public static final int MAX_PHRASES = 6, OVERFLOW_SHOTS = 5;
    /** What makes the player hover, while they do. Their client slows their fall once it sees it. */
    public static final String HOVER = "lightfoot";
    private static final ResourceKey<DamageType> MAGIC = ResourceKey.create(Registries.DAMAGE_TYPE, ScorchedSkills.id("magic"));
    private static final float WARDED = 0.2f, WARD_MANA = 3;
    private static final float HOVER_MANA = 4 / 20f;
    private static final double RING_WAIT = 0.75;
    private static final float RING_DAMAGE = 1.15f;
    private static final float VIAL_SHARE = 0.08f;
    private static final double MAX_MANA = 60, MANA_REGEN = 2;
    private static final float MANA_PER_OVERFLOW = 50, OVERFLOW_SHARE = 0.2f;
    private static final int PHRASES = 3, PHRASE_LASTS = 300;

    /** Only touched on the server thread. */
    private static final class State {
        Set<Part> parts = Set.of();
        double y = Double.NaN;
        boolean hovering;
        float mana, maxMana, spent;
        int overflow, phrases;
        long overflowShot = Long.MIN_VALUE, phraseShot = Long.MIN_VALUE, phrasesUntil;
        /** Damage of this tick's hits that Overflow adds to at its end. */
        final Map<LivingEntity, Float> hits = new HashMap<>();
    }

    private static final Map<Player, State> STATES = new WeakHashMap<>();

    private Hexslinger() {}

    private static State state(Player player) {
        return STATES.computeIfAbsent(player, p -> new State());
    }

    private static boolean wears(LivingEntity who, Part part) {
        return who instanceof Player player && ArmorSets.parts(player, ArmorSet.HEXSLINGER).contains(part);
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player) tick(player, ScorchedGunsCompat.isAiming(player));
    }

    public static void tick(ServerPlayer player, boolean aiming) {
        State state = state(player);
        strikeOut(player, state);
        Set<Part> parts = ArmorSets.parts(player, ArmorSet.HEXSLINGER);
        if (parts.isEmpty() && state.parts.isEmpty()) return;
        state.parts = parts;
        ArmorSets.setBonus(player, PerkAttributes.MAX_MANA, "hexslinger_2", MAX_MANA, Operation.ADD_VALUE, parts.size() >= 2);
        ArmorSets.setBonus(player, PerkAttributes.MANA_REGEN_BONUS, "hexslinger_2", MANA_REGEN, Operation.ADD_VALUE, parts.size() >= 2);
        if (parts.contains(Part.HELMET)) {
            player.removeEffect(MobEffects.BLINDNESS);
            player.removeEffect(MobEffects.DARKNESS);
        }
        hover(player, state, aiming && parts.contains(Part.BOOTS));
        countMana(player, state, parts.size() >= 4);
        if (state.phrases > 0 && (player.level().getGameTime() > state.phrasesUntil || !parts.contains(Part.CHESTPLATE))) state.phrases = 0;
    }

    // Seer's Brim

    @SubscribeEvent
    public static void onEffect(MobEffectEvent.Applicable event) {
        var effect = event.getEffectInstance().getEffect();
        if ((effect.is(MobEffects.BLINDNESS) || effect.is(MobEffects.DARKNESS)) && wears(event.getEntity(), Part.HELMET)) event.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY);
    }

    // Warded Chaps

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onDamage(LivingDamageEvent.Pre event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || event.getNewDamage() <= 0
                || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY) || !wears(player, Part.LEGGINGS)) return;
        float blocked = Math.min(event.getNewDamage() * WARDED, Mana.amount(player) / WARD_MANA);
        if (blocked <= 0) return;
        Mana.set(player, Mana.amount(player) - blocked * WARD_MANA);
        event.setNewDamage(event.getNewDamage() - blocked);
        player.serverLevel().sendParticles(ParticleTypes.WITCH, player.getX(), player.getY(0.4), player.getZ(), 6, 0.3, 0.4, 0.3, 0);
    }

    // Lightfoot Boots

    /** Starts when the player falls, so that it does not cut a jump short. Without gravity the server doesn't take it for flying either. */
    private static void hover(ServerPlayer player, State state, boolean wanted) {
        boolean falls = player.getY() < state.y;
        state.y = player.getY();
        boolean can = wanted && !player.onGround() && !player.isPassenger() && !player.isInWater() && !player.isInLava() && !player.onClimbable()
                && !player.getAbilities().flying && !player.isFallFlying() && !player.isSpectator();
        state.hovering = can && (state.hovering || falls) && Mana.spend(player, HOVER_MANA);
        ArmorSets.setBonus(player, Attributes.GRAVITY, HOVER, -1, Operation.ADD_MULTIPLIED_TOTAL, state.hovering);
        if (!state.hovering) return;
        player.resetFallDistance();
        if (player.tickCount % 2 == 0) player.serverLevel().sendParticles(ParticleTypes.WITCH, player.getX(), player.getY(), player.getZ(), 2, 0.25, 0, 0.25, 0);
    }

    // Cartridge Ring

    /** What the wait between two spells of this player's gun is multiplied by. */
    public static double spellWait(Player player) {
        return wears(player, Part.RING) ? RING_WAIT : 1;
    }

    @SubscribeEvent
    public static void onSpellDamage(SpellDamageEvent.Pre event) {
        if (wears(event.caster, Part.RING) && event.context != null && ScorchedGunsCompat.isGun(event.context.getCasterTool())) event.damage *= RING_DAMAGE;
    }

    // Soul Vial, and the kills of Speak in Tongues

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onDeath(LivingDeathEvent event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer player) || player == event.getEntity() || HolyDamage.isAlly(player, event.getEntity())) return;
        if (wears(player, Part.TRINKET)) Mana.add(player, Mana.max(player) * VIAL_SHARE);
        State state = STATES.get(player);
        if (state != null && state.phrases > 0 && ArmorSets.hasBonus(player, ArmorSet.HEXSLINGER, 6)) state.phrases = Math.min(MAX_PHRASES, state.phrases + 1);
    }

    // Overflow

    /** Watches the mana itself, so that spells from a book, guns and powers all count. Losing it with the maximum does not. */
    private static void countMana(ServerPlayer player, State state, boolean counts) {
        float now = Mana.amount(player), max = Mana.max(player);
        if (counts && max >= state.maxMana && now < state.mana) state.spent += state.mana - now;
        state.mana = now;
        state.maxMana = max;
        if (!counts) {
            state.spent = 0;
            state.overflow = 0;
        }
        if (state.spent < MANA_PER_OVERFLOW) return;
        state.spent %= MANA_PER_OVERFLOW;
        state.overflow = OVERFLOW_SHOTS;
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.8f, 0.7f);
    }

    /** How many shots Overflow still adds to. */
    public static int overflow(Player player) {
        State state = STATES.get(player);
        return state == null ? 0 : state.overflow;
    }

    static void onShotHit(Player attacker, LivingEntity target, long shot, float damage) {
        State state = STATES.get(attacker);
        if (state == null) return;
        if (shot != state.overflowShot) {
            if (state.overflow <= 0) return;
            state.overflow--;
            state.overflowShot = shot;
        }
        state.hits.merge(target, damage, Float::sum);
    }

    private static void strikeOut(ServerPlayer player, State state) {
        if (state.hits.isEmpty()) return;
        Map<LivingEntity, Float> hits = Map.copyOf(state.hits);
        state.hits.clear();
        DamageSource source = new DamageSource(player.registryAccess().holderOrThrow(MAGIC), null, player);
        hits.forEach((target, damage) -> {
            if (!target.isAlive() || target.level() != player.level()) return;
            Triggers.asSecondary(() -> HolyDamage.hurtBesides(target, source, damage * OVERFLOW_SHARE));
            player.serverLevel().sendParticles(ParticleTypes.WITCH, target.getX(), target.getY(0.5), target.getZ(), 10, 0.3, 0.4, 0.3, 0);
        });
    }

    // Unbound Phrase and Speak in Tongues

    static void speak(ServerPlayer player) {
        State state = state(player);
        state.phrases = PHRASES;
        state.phraseShot = Long.MIN_VALUE;
        state.phrasesUntil = player.level().getGameTime() + PHRASE_LASTS;
        Vec3 at = player.position();
        for (int i = 0; i < 24; i++) {
            double turn = Math.PI * i / 12;
            player.serverLevel().sendParticles(ParticleTypes.WITCH, at.x + Math.cos(turn), at.y + 1, at.z + Math.sin(turn), 1, 0, 0.1, 0, 0);
        }
        player.level().playSound(null, at.x, at.y, at.z, SoundEvents.ILLUSIONER_CAST_SPELL, SoundSource.PLAYERS, 0.8f, 1.2f);
    }

    /** How many shots of Unbound Phrase are left. */
    public static int phrases(Player player) {
        State state = STATES.get(player);
        return state == null ? 0 : state.phrases;
    }

    /** Whether this shot casts for Unbound Phrase. Its other pellets don't cast again. */
    public static boolean isPhrase(Player player, long shot) {
        State state = STATES.get(player);
        return state != null && state.phrases > 0 && shot != state.phraseShot;
    }

    /** After the spell of such a shot was cast. */
    public static void spoken(Player player, long shot) {
        State state = state(player);
        state.phraseShot = shot;
        state.phrases--;
    }

    /** Whether those spells strike a second enemy too. */
    public static boolean speaksInTongues(Player player) {
        return ArmorSets.hasBonus(player, ArmorSet.HEXSLINGER, 6);
    }
}
