package net.scorchedskills.compat.apotheosis.crafting;

/** What a card does in a reforging table. */
public enum Card {
    /** One rarity higher; the affixes stay and the new slots are filled. */
    RAISE("raise_card"),
    /** Swaps one affix for another. */
    WILD("wild_card"),
    /** Adds an affix. */
    ACE("ace_card"),
    /** Removes an affix. */
    FOLD("fold_card"),
    /** Rolls the strength of every affix again. */
    REDEAL("redeal_card");

    private final String item;

    Card(String item) {
        this.item = item;
    }

    public String item() {
        return item;
    }
}
