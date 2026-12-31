package net.scorchedskills.armor;

import net.minecraft.world.item.Item;

/** The ring or trinket of a set. Which Curios slot takes it is up to the item tags curios:ring and curios:trinket. */
public class SetCurioItem extends Item implements SetPiece {
    private final ArmorSet set;
    private final Part part;

    public SetCurioItem(ArmorSet set, Part part, Properties properties) {
        super(properties);
        this.set = set;
        this.part = part;
    }

    @Override
    public ArmorSet set() {
        return set;
    }

    @Override
    public Part part() {
        return part;
    }
}
