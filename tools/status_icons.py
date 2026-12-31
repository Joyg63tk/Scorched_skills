#!/usr/bin/env python3
"""Draws the status icons for nameplates, in the order of the Element enum: python3 tools/status_icons.py"""
import struct
import zlib
from pathlib import Path

OUT = Path(__file__).parent.parent / "src/main/resources/assets/scorched_skills/textures/gui/status_icons.png"
SIZE = 11  # 9 x 9 pixels and an outline
OUTLINE = (16, 14, 20, 255)

# '#' main color, '+' light, '-' dark
ICONS = [
    ("cold", 0x7FD8FF, """
....+....
.+..#..+.
..#.#.#..
...###...
+##.+.##+
...###...
..#.#.#..
.+..#..+.
....+...."""),
    ("fire", 0xFF8A2A, """
....#....
...##....
...###.#.
.#.####..
.#######.
.##++###.
.##+++##.
..#+++#..
...-+-..."""),
    ("holy", 0xFFE98A, """
....+....
....#....
....#....
.+##+##+.
....#....
....#....
....#....
....#....
....-...."""),
    ("toxic", 0x7ED957, """
....#....
....#....
...###...
..+###...
..+####..
.+######.
.+######.
.######-.
..####-.."""),
    ("laceration", 0xE0364C, """
.......+.
..+...+#.
.+#..+#..
.#..+#..+
...+#..+#
..+#..+#.
.+#..+#..
.#..+#...
....#...."""),
    ("plasma", 0xFF4FB0, """
...###...
.##...##.
.#.....#.
#..+++..#
#..+++..#
#..+++..#
.#.....#.
.##...##.
...###..."""),
    ("lightning", 0xFFE23A, """
....+###.
...+###..
..+###...
.+#####..
...+##...
..+##....
..##.....
.##......
.#......."""),
    ("concussion", 0xD9A56B, """
#...+...#
.#..+..#.
..#.+.#..
...+++...
++++.++++
...+++...
..#.+.#..
.#..+..#.
#...+...#"""),
    ("magic", 0xB06CF0, """
..#####..
.#######.
.#..#..#.
.#..#..#.
.###.###.
..#####..
..#.#.#..
..#.#.#..
........."""),
]


def shade(rgb, mark):
    part = [rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255]
    if mark == "+":
        part = [c + (255 - c) * 6 // 10 for c in part]
    if mark == "-":
        part = [c * 6 // 10 for c in part]
    return (*part, 255)


def main():
    width = SIZE * len(ICONS)
    pixels = [[(0, 0, 0, 0)] * width for _ in range(SIZE)]
    for i, (name, rgb, art) in enumerate(ICONS):
        rows = art.strip("\n").split("\n")
        assert len(rows) == 9 and all(len(r) == 9 for r in rows), name
        filled = {(x + 1, y + 1): m for y, r in enumerate(rows) for x, m in enumerate(r) if m != "."}
        for y in range(SIZE):
            for x in range(SIZE):
                if (x, y) in filled:
                    pixels[y][i * SIZE + x] = shade(rgb, filled[x, y])
                elif any((x + dx, y + dy) in filled for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                    pixels[y][i * SIZE + x] = OUTLINE
    raw = b"".join(b"\0" + b"".join(bytes(p) for p in row) for row in pixels)

    def chunk(kind, data):
        return struct.pack(">I", len(data)) + kind + data + struct.pack(">I", zlib.crc32(kind + data))

    OUT.write_bytes(b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">IIBBBBB", width, SIZE, 8, 6, 0, 0, 0))
                    + chunk(b"IDAT", zlib.compress(raw, 9)) + chunk(b"IEND", b""))


if __name__ == "__main__":
    main()
