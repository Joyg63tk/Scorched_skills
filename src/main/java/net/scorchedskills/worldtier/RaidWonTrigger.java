package net.scorchedskills.worldtier;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.advancements.CriterionTrigger;
import net.minecraft.advancements.critereon.ContextAwarePredicate;
import net.minecraft.advancements.critereon.EntityPredicate;
import net.minecraft.advancements.critereon.SimpleCriterionTrigger;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.scorchedskills.ScorchedSkills;

import java.util.Optional;

/** Advancement criterion for winning a raid of Scorched Guns of some level or higher. */
public class RaidWonTrigger extends SimpleCriterionTrigger<RaidWonTrigger.Instance> {
    public static final DeferredRegister<CriterionTrigger<?>> TRIGGERS = DeferredRegister.create(Registries.TRIGGER_TYPE, ScorchedSkills.MODID);
    public static final DeferredHolder<CriterionTrigger<?>, RaidWonTrigger> INSTANCE = TRIGGERS.register("raid_won", RaidWonTrigger::new);

    public record Instance(Optional<ContextAwarePredicate> player, int minLevel) implements SimpleInstance {
        static final Codec<Instance> CODEC = RecordCodecBuilder.create(i -> i.group(
                EntityPredicate.ADVANCEMENT_CODEC.optionalFieldOf("player").forGetter(Instance::player),
                Codec.INT.optionalFieldOf("min_level", 1).forGetter(Instance::minLevel)).apply(i, Instance::new));
    }

    @Override
    public Codec<Instance> codec() {
        return Instance.CODEC;
    }

    public void trigger(ServerPlayer player, int raidLevel) {
        trigger(player, instance -> raidLevel >= instance.minLevel());
    }
}
