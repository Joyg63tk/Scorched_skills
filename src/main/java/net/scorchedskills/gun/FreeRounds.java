package net.scorchedskills.gun;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.scorchedskills.compat.ScorchedGunsCompat;
import net.scorchedskills.keyword.KeywordMappings;
import net.scorchedskills.player.PlayerSkills;
import net.scorchedskills.skill.EffectType;
import net.scorchedskills.skill.SkillTrees;
import net.scorchedskills.status.Statuses;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Talents and affixes that let shots leave the magazine as it is. */
public final class FreeRounds {
    private FreeRounds() {}

    /**
     * Whether a shot from this gun uses up no round. Tests what the gun and its loaded ammo really are, without keywords
     * from other talents, so that a talent that counts bullets as explosive does not turn them into rockets here.
     */
    public static boolean covers(Player player, ItemStack gun) {
        // A shot arrow can be picked up again, so free ones would make arrows out of nothing.
        if (!ScorchedGunsCompat.isGun(gun) || ScorchedGunsCompat.shootsArrows(gun)) return false;
        if (Shots.isFree()) return true;
        List<PlayerSkills.ActiveEffect> free = PlayerSkills.get(player).activeEffects(SkillTrees.SERVER).stream()
                .filter(a -> a.effect().type() == EffectType.FREE_AMMO).toList();
        if (free.isEmpty()) return false;
        Set<String> keywords = new HashSet<>(Statuses.of(player).keySet());
        ScorchedGunsCompat.addWeaponKeywords(gun, keywords);
        Item ammo = ScorchedGunsCompat.reloadAmmo(gun);
        if (ammo != null) keywords.addAll(KeywordMappings.forItem(BuiltInRegistries.ITEM.getKey(ammo)));
        return free.stream().anyMatch(a -> a.effect().condition().test(keywords));
    }
}
