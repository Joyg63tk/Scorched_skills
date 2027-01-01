package net.scorchedskills.compat.apotheosis;

import dev.shadowsoffire.apotheosis.Apoth;
import dev.shadowsoffire.apotheosis.affix.AffixHelper;
import dev.shadowsoffire.apotheosis.affix.AffixRegistry;
import dev.shadowsoffire.apotheosis.loot.LootCategory;
import dev.shadowsoffire.apotheosis.socket.SocketHelper;
import dev.shadowsoffire.apotheosis.socket.gem.bonus.GemBonus;
import dev.shadowsoffire.apotheosis.tiers.WorldTier;
import dev.shadowsoffire.apotheosis.tiers.augments.TierAugmentRegistry;
import dev.shadowsoffire.apothic_attributes.api.ALObjects;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.scorchedskills.ScorchedSkills;
import net.scorchedskills.arcana.Mana;
import net.scorchedskills.compat.ScorchedGunsCompat;
import net.scorchedskills.compat.apotheosis.crafting.CraftingContent;
import net.scorchedskills.compat.apotheosis.crafting.CurrencyDrops;
import net.scorchedskills.compat.apotheosis.crafting.StampTooltip;
import net.scorchedskills.event.Triggers;
import net.scorchedskills.gem.GemEffect;
import net.scorchedskills.gun.Shots;
import net.scorchedskills.worldtier.WorldTiers;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * Apotheosis on guns: one loot category per Scorched Guns weapon type, so guns drop with affixes, can be
 * reforged and take gems. The affixes, gem bonuses and loot are data under data/scorched_skills. Only
 * loaded when Apotheosis is installed.
 */
public final class ApotheosisCompat {
    /** Every weapon type of Scorched Guns, which is also the id of its category. */
    public static final List<String> TYPES = List.of("pistol", "magnum", "smg", "rifle", "lmg", "shotgun", "sniper",
            "heavy", "flamethrower", "shock", "plasma", "laser", "special");

    /** Before Apotheosis' own categories (1000 and up), some of which would take guns as melee weapons. */
    private static final int PRIORITY = 500;

    /** Whom each shooter hit in the last tick they hit anyone, so that a shotgun blast counts as one hit per target. */
    private static final Map<Player, LastHits> LAST_HITS = new WeakHashMap<>();

    private record LastHits(long tick, ItemStack weapon, Set<Integer> targets) {}

    private ApotheosisCompat() {}

    public static void init(IEventBus modBus) {
        DeferredRegister<LootCategory> categories = DeferredRegister.create(Apoth.BuiltInRegs.LOOT_CATEGORY.key(), ScorchedSkills.MODID);
        for (String type : TYPES) {
            categories.register(type, () -> new LootCategory(stack -> type.equals(ScorchedGunsCompat.weaponType(stack)),
                    ALObjects.EquipmentSlotGroups.MAINHAND, PRIORITY));
        }
        categories.register(modBus);
        CraftingContent.register(modBus);
        modBus.addListener(FMLCommonSetupEvent.class, event -> event.enqueueWork(() -> {
            AffixRegistry.INSTANCE.registerCodec(ScorchedSkills.id("gun_ability"), GunAbilityAffix.CODEC);
            AffixRegistry.INSTANCE.registerCodec(ScorchedSkills.id("gun_damage"), GunDamageAffix.CODEC);
            AffixRegistry.INSTANCE.registerCodec(ScorchedSkills.id("blooded"), BloodedAffix.CODEC);
            GemBonus.CODEC.register(ScorchedSkills.id("unique"), UniqueBonus.CODEC);
            TierAugmentRegistry.INSTANCE.registerCodec(ScorchedSkills.id("enemy_health"), EnemyHealthAugment.CODEC);
            TierAugmentRegistry.INSTANCE.registerCodec(ScorchedSkills.id("mob_traits"), MobTraitsAugment.CODEC);
            ScorchedGunsCompat.showLessSpreadAsGood();
        }));
        WorldTiers.source(player -> WorldTier.getTier(player).ordinal());
        GemEffect.source(UniqueBonus::of);
        NeoForge.EVENT_BUS.addListener(ApotheosisCompat::beforeHit);
        NeoForge.EVENT_BUS.addListener(UniqueBonus::refuseUseless);
        NeoForge.EVENT_BUS.addListener(UniqueEffects::onHit);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, UniqueEffects::onHeal);
        NeoForge.EVENT_BUS.addListener(ApotheosisCompat::afterHit);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOW, ApotheosisCompat::onKill);
        NeoForge.EVENT_BUS.addListener(BonusDamage::afterTick);
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, BloodedEffects::secondWind);
        NeoForge.EVENT_BUS.addListener(CurrencyDrops::onDrops);
        WorldTiers.raidReward(CurrencyDrops::onRaidWon);
        Triggers.onReload(BloodedEffects::reloaded);
        Shots.freeChance(gun -> BloodedAffix.of(gun, BloodedAffix.Effect.FREE_ROUND));
        if (FMLEnvironment.dist.isClient()) {
            NeoForge.EVENT_BUS.addListener(StampTooltip::add);
            NeoForge.EVENT_BUS.addListener(UniqueBonus::addTier);
        }
    }

    /** The gun behind this hit, as it was when it fired, or empty. Extra damage from talents and attributes is no hit of its own. */
    private static ItemStack weapon(DamageSource source, LivingEntity target) {
        return Triggers.isSecondary() ? ItemStack.EMPTY : anyWeapon(source, target);
    }

    /** Like weapon, but extra damage counts too: a target that burns to death from a shot is still a kill. */
    private static ItemStack anyWeapon(DamageSource source, LivingEntity target) {
        if (target.level().isClientSide || !(source.getEntity() instanceof ServerPlayer shooter) || shooter == target) return ItemStack.EMPTY;
        return ScorchedGunsCompat.weaponFor(source, shooter);
    }

    private static float ability(ItemStack weapon, GunAbilityAffix.Ability ability) {
        return (float) AffixHelper.streamAffixes(weapon)
                .filter(inst -> inst.getAffix() instanceof GunAbilityAffix affix && affix.ability() == ability)
                .mapToDouble(inst -> ((GunAbilityAffix) inst.getAffix()).value(inst)).sum();
    }

    private static void beforeHit(LivingIncomingDamageEvent event) {
        LivingEntity target = event.getEntity();
        ItemStack weapon = weapon(event.getSource(), target);
        if (weapon.isEmpty()) return;
        float bonus = target.getHealth() < target.getMaxHealth() * 0.5f ? ability(weapon, GunAbilityAffix.Ability.FINISHER) : 0;
        if (Shots.wasLastRound(event.getSource())) bonus += BloodedAffix.of(weapon, BloodedAffix.Effect.LAST_ROUND) + GemEffect.GLASS_CHAMBER.on(weapon);
        if (bonus > 0) event.setAmount(event.getAmount() * (1 + bonus));
    }

    /**
     * Scorched Guns' bullets are not vanilla projectiles and never reach Apotheosis' "on hit" hooks, so
     * affixes and gems that act on hits are told here. Gun melee is an ordinary attack, which Apotheosis sees.
     */
    private static void afterHit(LivingDamageEvent.Post event) {
        LivingEntity target = event.getEntity();
        ItemStack weapon = weapon(event.getSource(), target);
        if (weapon.isEmpty()) return;
        ServerPlayer shooter = (ServerPlayer) event.getSource().getEntity();
        if (ScorchedGunsCompat.isGunMelee(event.getSource(), shooter)) return;
        BonusDamage.lifeSteal(shooter, Math.min(event.getNewDamage(), target.getData(ALObjects.Attachments.PRE_DAMAGE_HEALTH)));
        if (!firstHit(shooter, weapon, target)) return;
        BonusDamage.queue(shooter, target, event.getSource().getDirectEntity());
        SocketHelper.getGems(weapon).doPostAttack(shooter, target);
        AffixHelper.streamAffixes(weapon).forEach(inst -> inst.doPostAttack(shooter, target));
    }

    private static boolean firstHit(ServerPlayer shooter, ItemStack weapon, LivingEntity target) {
        long now = target.level().getGameTime();
        LastHits last = LAST_HITS.get(shooter);
        if (last == null || last.tick() != now || !ItemStack.isSameItem(last.weapon(), weapon)) {
            last = new LastHits(now, weapon, new HashSet<>());
            LAST_HITS.put(shooter, last);
        }
        return last.targets().add(target.getId());
    }

    private static void onKill(LivingDeathEvent event) {
        ItemStack weapon = anyWeapon(event.getSource(), event.getEntity());
        if (weapon.isEmpty()) return;
        ServerPlayer shooter = (ServerPlayer) event.getSource().getEntity();
        BloodedEffects.spread(shooter, event.getEntity(), weapon);
        float arcana = ability(weapon, GunAbilityAffix.Ability.KILL_ARCANA);
        if (arcana > 0) Mana.add(shooter, arcana);
        float share = ability(weapon, GunAbilityAffix.Ability.KILL_RELOAD);
        ItemStack held = ItemStack.isSameItem(shooter.getMainHandItem(), weapon) ? shooter.getMainHandItem() : shooter.getOffhandItem();
        if (share > 0 && ItemStack.isSameItem(held, weapon)) {
            ScorchedGunsCompat.loadRounds(held, Math.max(1, Math.round(share * ScorchedGunsCompat.magazineSize(held))));
        }
    }
}
