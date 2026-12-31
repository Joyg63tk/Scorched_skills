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

import java.util.Collection;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * What the bonuses of one set add to the look of a player: a back piece that grows with each of them, or the headpiece of
 * the whole set. A player can have back pieces of several sets, so each is modeled in a place of its own: see tools/armor_models.py.
 * Only one set can be whole, so all headpieces share theirs.
 */
final class Regalia implements GeoAnimatable {
    /** All bonuses of a set. */
    static final int COMPLETE = ArmorSet.BONUSES.length;
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle"), MOVE = RawAnimation.begin().thenLoop("move"),
            UNFOLD = RawAnimation.begin().thenPlayAndHold("unfold");

    /** What one player can show. */
    static final class Worn {
        private final Map<ArmorSet, Regalia> backs = new EnumMap<>(ArmorSet.class), heads = new EnumMap<>(ArmorSet.class);
        private int checked = -1;

        private Worn() {
            for (ArmorSet set : ArmorSet.values()) {
                backs.put(set, new Regalia(set, false));
                heads.put(set, new Regalia(set, true));
            }
        }

        Collection<Regalia> backs() {
            return backs.values();
        }

        Collection<Regalia> heads() {
            return heads.values();
        }
    }

    private static final Map<AbstractClientPlayer, Worn> WORN = new WeakHashMap<>();

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final ArmorSet set;
    private final boolean head;
    private int bonuses;
    private boolean moving;

    private Regalia(ArmorSet set, boolean head) {
        this.set = set;
        this.head = head;
    }

    /** Looks at what the player wears, once per tick. */
    static Worn of(AbstractClientPlayer player) {
        Worn worn = WORN.computeIfAbsent(player, p -> new Worn());
        if (worn.checked == player.tickCount) return worn;
        worn.checked = player.tickCount;
        boolean moving = player.isSprinting() || !player.onGround() && !player.isPassenger();
        for (ArmorSet set : ArmorSet.values()) {
            int bonuses = ArmorSets.bonuses(player, set);
            for (Regalia regalia : List.of(worn.backs.get(set), worn.heads.get(set))) {
                regalia.bonuses = bonuses;
                regalia.moving = moving;
            }
        }
        return worn;
    }

    /** Whether there is anything to draw. */
    boolean shows() {
        return bonuses >= (head ? COMPLETE : 1);
    }

    ArmorSet set() {
        return set;
    }

    int bonuses() {
        return bonuses;
    }

    boolean isHead() {
        return head;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "move", 8, state -> state.setAndContinue(moving && !head ? MOVE : IDLE)));
        if (head) {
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
