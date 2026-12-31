package net.scorchedskills.client;

import net.minecraft.client.player.AbstractClientPlayer;
import net.scorchedskills.armor.ArmorSet;
import net.scorchedskills.armor.ArmorSets;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;
import software.bernie.geckolib.util.RenderUtil;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.WeakHashMap;

/** What the bonuses of a set add to the look of one player: wings that grow with each of them, or the halo of the whole set. */
final class Regalia implements GeoAnimatable {
    /** All bonuses of a set. */
    static final int COMPLETE = ArmorSet.BONUSES.length;
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle"), MOVE = RawAnimation.begin().thenLoop("move"),
            UNFOLD = RawAnimation.begin().thenPlayAndHold("unfold");

    private record Worn(Regalia wings, Regalia halo) {}

    private static final Map<AbstractClientPlayer, Worn> WORN = new WeakHashMap<>();

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final boolean halo;
    @Nullable
    private ArmorSet set;
    private int bonuses;
    private boolean moving;
    private int checked = -1;

    private Regalia(boolean halo) {
        this.halo = halo;
    }

    static Regalia wings(AbstractClientPlayer player) {
        return of(player).wings.check(player);
    }

    static Regalia halo(AbstractClientPlayer player) {
        return of(player).halo.check(player);
    }

    private static Worn of(AbstractClientPlayer player) {
        return WORN.computeIfAbsent(player, p -> new Worn(new Regalia(false), new Regalia(true)));
    }

    /** Looks at what the player wears, once per tick. */
    private Regalia check(AbstractClientPlayer player) {
        if (checked == player.tickCount) return this;
        checked = player.tickCount;
        set = ArmorSets.shown(player);
        bonuses = set == null ? 0 : ArmorSets.bonuses(player, set);
        moving = player.isSprinting() || !player.onGround() && !player.isPassenger();
        return this;
    }

    /** Whether there is anything to draw. */
    boolean shows() {
        return bonuses >= (halo ? COMPLETE : 1);
    }

    @Nullable
    ArmorSet set() {
        return set;
    }

    int bonuses() {
        return bonuses;
    }

    boolean isHalo() {
        return halo;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "move", 8, state -> state.setAndContinue(moving && !halo ? MOVE : IDLE)));
        if (halo) {
            controllers.add(unfold("unfold", COMPLETE, UNFOLD));
            return;
        }
        for (int part = 1; part <= COMPLETE; part++) {
            controllers.add(unfold("unfold_" + part, part, RawAnimation.begin().thenPlayAndHold("unfold_" + part)));
        }
    }

    /** Plays once whenever this bonus is gained. */
    private AnimationController<Regalia> unfold(String name, int needed, RawAnimation animation) {
        return new AnimationController<>(this, name, 0, state -> {
            if (bonuses >= needed) return state.setAndContinue(animation);
            state.getController().forceAnimationReset();
            return PlayState.STOP;
        });
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }

    @Override
    public double getTick(Object object) {
        return RenderUtil.getCurrentTick();
    }
}
