package net.scorchedskills.keyword;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Skill text in the player's language, with keyword markup. Descriptions mark keywords as {fire}, which
 * shows the keyword's own name, or {fire|burning}, which shows "burning". The keyword id is carried in
 * the text's insertion so the screen can find it under the mouse.
 */
public final class KeywordText {
    public static final Pattern MARKUP = Pattern.compile("\\{([a-z0-9_:./-]+)(?:\\|([^{}]*))?}");
    private static final Style KEYWORD = Style.EMPTY.withColor(0x7FD4FF).withUnderlined(true);
    private static final String KEY = "keyword.scorched_skills.";

    private KeywordText() {}

    /**
     * A tree or node text: a translation key, or plain text from a datapack. Read straight from the
     * language, because "%" in these texts is a percent sign and not a format code.
     */
    public static String text(String keyOrText) {
        return Language.getInstance().getOrDefault(keyOrText, keyOrText);
    }

    /** Like {@link #text}, but empty when the default key for a missing description or lore line has no translation. */
    public static String description(String keyOrText) {
        boolean missing = keyOrText.startsWith("skill.") && !keyOrText.contains(" ") && !Language.getInstance().has(keyOrText);
        return missing ? "" : text(keyOrText);
    }

    /** Turns marked-up text into a component with highlighted keywords. */
    public static Component parse(String text) {
        MutableComponent out = Component.empty();
        Matcher m = MARKUP.matcher(text);
        int at = 0;
        while (m.find()) {
            out.append(text.substring(at, m.start()));
            MutableComponent word = m.group(2) == null ? name(m.group(1)).copy() : Component.literal(m.group(2));
            out.append(word.withStyle(KEYWORD.withInsertion(m.group(1))));
            at = m.end();
        }
        return out.append(text.substring(at));
    }

    public static boolean hasKeywords(String text) {
        return MARKUP.matcher(text).find();
    }

    /** The keyword's display name. */
    public static Component name(String keyword) {
        int colon = keyword.indexOf(':');
        if (colon > 0) {
            String value = keyword.substring(colon + 1);
            switch (keyword.substring(0, colon)) {
                case "gun", "ammo" -> {
                    return itemName(value);
                }
                case "advantage" -> {
                    return Component.translatableWithFallback(KEY + "advantage." + value + ".name", plain(value));
                }
                case "enchantment" -> {
                    return Component.translatableWithFallback(enchantmentKey(value), plain(value));
                }
                default -> {}
            }
        }
        return Component.translatableWithFallback(KEY + keyword + ".name", plain(keyword));
    }

    /** What the keyword means, or an empty component if nothing describes it. */
    public static Component definition(String keyword) {
        int colon = keyword.indexOf(':');
        String key = KEY + keyword + ".desc";
        if (colon > 0) {
            switch (keyword.substring(0, colon)) {
                case "gun" -> key = KEY + "specific_gun.desc";
                case "ammo" -> key = KEY + "specific_ammo.desc";
                case "advantage" -> key = KEY + "advantage.desc";
                case "enchantment" -> key = enchantmentKey(keyword.substring(colon + 1)) + ".desc";
                default -> {}
            }
        }
        return Component.literal(Language.getInstance().getOrDefault(key, ""));
    }

    private static String enchantmentKey(String id) {
        ResourceLocation rl = ResourceLocation.tryParse(id);
        return rl == null ? id : rl.toLanguageKey("enchantment");
    }

    /** gun: and ammo: keywords only hold the item's path, which is nearly always a Scorched Guns item. */
    private static Component itemName(String path) {
        for (String namespace : new String[]{"scguns", "minecraft"}) {
            ResourceLocation id = ResourceLocation.tryBuild(namespace, path);
            if (id != null && BuiltInRegistries.ITEM.containsKey(id)) return BuiltInRegistries.ITEM.get(id).getDescription();
        }
        return Component.literal(plain(path));
    }

    /** "close_range" to "close range", for keywords nobody has translated. */
    private static String plain(String keyword) {
        return keyword.substring(keyword.lastIndexOf(':') + 1).replace('_', ' ');
    }
}
