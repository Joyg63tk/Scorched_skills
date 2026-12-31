package net.scorchedskills.armor;

/** An item that counts toward an armor set. */
public interface SetPiece {
    enum Part { HELMET, CHESTPLATE, LEGGINGS, BOOTS, RING, TRINKET }

    ArmorSet set();

    Part part();
}
