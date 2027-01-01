#!/usr/bin/env python3
"""Draws the icons of the crafting currency: python3 tools/currency_icons.py (needs Pillow)."""
from pathlib import Path

from PIL import Image

OUT = Path(__file__).resolve().parent.parent / "src/main/resources/assets/scorched_skills/textures/item"

# A worn playing card with a brass edge. '.' clear, 'o' outline, 'b' brass, 'B' light brass, 'c' paper, 'C' shaded paper
CARD = """
................
...oooooooooo...
..oBBbbbbbbbbo..
..oBccccccccbo..
..obccccccccbo..
..obccccccccbo..
..obccccccccbo..
..obccccccccbo..
..obccccccccbo..
..obccccccccbo..
..obcccccccCbo..
..obccccccCCbo..
..obcccccCCCbo..
..obbbbbbbbbBo..
...oooooooooo...
................"""
CARD_COLORS = {"o": (44, 32, 26), "b": (168, 122, 58), "B": (224, 182, 98), "c": (232, 220, 192), "C": (206, 188, 154)}

# What is printed on each card, 8 x 9 pixels: '#' main color, '+' light
CARDS = {
    "raise_card": ((196, 142, 32), (240, 196, 84), """
...##...
..####..
.##++##.
##.##.##
...##...
..####..
.##++##.
##....##
........"""),
    "wild_card": ((122, 62, 168), (180, 120, 224), """
........
#..##..#
##.##.##
.######.
.#++++#.
.######.
..#..#..
.##..##.
........"""),
    "ace_card": ((34, 34, 42), (92, 92, 110), """
...##...
..####..
.##++##.
.#++###.
########
########
.##..##.
...##...
..####.."""),
    "fold_card": ((176, 42, 42), (226, 96, 86), """
........
##....##
.##..##.
..####..
...++...
..####..
.##..##.
##....##
........"""),
    "redeal_card": ((36, 104, 168), (96, 168, 224), """
..####..
.#....##
#....###
#...+...
........
...+...#
###....#
##....#.
..####.."""),
}

# A steel punch, lying at an angle, whose head has the color of the mark.
MARK = """
................
...........ooo..
..........oHhho.
.........oHhhso.
........oshhsso.
.......oSsosso..
......oSmsdoo...
.....oSmmdo.....
....oSmmdo......
...oSmmdo.......
..ohmmdo........
.oHhhdo.........
.ohhhso.........
.oshso..........
..ooo...........
................"""
STEEL = {"o": (30, 30, 38), "S": (214, 220, 230), "m": (150, 158, 172), "d": (98, 104, 120), "s": None}
MARKS = {
    "proof_mark": ((236, 178, 112), (196, 116, 62), (132, 70, 38)),
    "greater_proof_mark": ((246, 250, 255), (176, 200, 220), (104, 130, 160)),
    "perfect_proof_mark": ((255, 244, 150), (240, 190, 50), (172, 114, 22)),
    "armorers_mark": ((168, 226, 190), (78, 160, 120), (40, 98, 78)),
    "blood_mark": ((255, 120, 110), (200, 28, 40), (112, 10, 26)),
}


def draw(rows, colors):
    icon = Image.new("RGBA", (16, 16))
    for y, row in enumerate(rows.strip("\n").split("\n")):
        assert len(row) == 16, row
        for x, key in enumerate(row):
            if key != ".":
                icon.putpixel((x, y), (*colors[key], 255))
    return icon


def main():
    for name, (main_color, light, rows) in CARDS.items():
        icon = draw(CARD, CARD_COLORS)
        for y, row in enumerate(rows.strip("\n").split("\n")):
            assert len(row) == 8, (name, row)
            for x, key in enumerate(row):
                if key != ".":
                    icon.putpixel((x + 4, y + 3), (*(main_color if key == "#" else light), 255))
        icon.save(OUT / f"{name}.png")
    for name, (light, middle, dark) in MARKS.items():
        draw(MARK, {**STEEL, "H": light, "h": middle, "s": dark}).save(OUT / f"{name}.png")


if __name__ == "__main__":
    main()
