package net.scorchedskills.client;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.HashMap;
import java.util.Map;

/** Item icons for trees and talents. An unknown item shows as paper. */
final class SkillIcons {
    private static final Map<String, ItemStack> CACHE = new HashMap<>();

    private SkillIcons() {}

    static ItemStack get(String id) {
        return CACHE.computeIfAbsent(id, k -> {
            ResourceLocation rl = ResourceLocation.tryParse(k);
            var item = rl == null ? Items.PAPER : BuiltInRegistries.ITEM.get(rl);
            return new ItemStack(item == Items.AIR ? Items.PAPER : item);
        });
    }
}
