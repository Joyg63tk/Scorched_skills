#!/usr/bin/env python3
"""Writes the GeckoLib models and textures of the elemental armor sets, the icons of their pieces, and the trinket slot's icon.

Run from the repository's root: python3 tools/armor_models.py (needs Pillow)

Space is that of the player: feet at y = 0, the head from 24 to 32, the front at -z and the right hand at -x.
"""
import json
import random

from PIL import Image

import gun_models
from gun_models import ASSETS, Gun, MATERIALS

OUT = ASSETS / 'scorched_skills'
MATERIALS['ivory'] = [(120, 104, 98), (168, 152, 138), (206, 194, 176), (234, 226, 208)]
MATERIALS['gold'] = [(236, 158, 44), (255, 192, 74), (255, 222, 132), (255, 246, 214)]
gun_models.GLOWING += ('gold',)
# GeckoLib finds the parts by these names and shows only those of the worn pieces.
PIVOTS = {'armorHead': [0, 24, 0], 'armorBody': [0, 24, 0], 'armorRightArm': [-5, 22, 0], 'armorLeftArm': [5, 22, 0],
          'armorRightLeg': [-2, 12, 0], 'armorLeftLeg': [2, 12, 0], 'armorRightBoot': [-2, 12, 0], 'armorLeftBoot': [2, 12, 0]}


class Armor(Gun):
    size = 256
    noise = 0.04

    def __init__(self, name):
        self.name = name
        self.random = random.Random(name)
        self.bones = [{'name': bone, 'pivot': pivot, 'cubes': []} for bone, pivot in PIVOTS.items()]
        self.parts = {b['name']: b for b in self.bones}
        self.image = Image.new('RGBA', (self.size, self.size))
        self.x = self.y = self.row = 0

    def sides(self, part, x, y, z, w, h, d, material, turn=None):
        """The same cube on the right and, mirrored, on the left limb. "x" counts for the right one."""
        self.cube(self.parts['armorRight' + part], x, y, z, w, h, d, material, turn)
        self.cube(self.parts['armorLeft' + part], -x - w, y, z, w, h, d, material, turn and [turn[0], -turn[1], -turn[2]])

    def save(self):
        geo = OUT / f'geo/armor/{self.name}.geo.json'
        geo.parent.mkdir(parents=True, exist_ok=True)
        geo.write_text(json.dumps({'format_version': '1.12.0', 'minecraft:geometry': [{'description': {
            'identifier': 'geometry.' + self.name, 'texture_width': self.size, 'texture_height': self.size, 'visible_bounds_width': 3,
            'visible_bounds_height': 3, 'visible_bounds_offset': [0, 1, 0]}, 'bones': self.bones}]}, separators=(',', ':')) + '\n')
        # The glowmask holds the pixels that shine in the dark.
        mask = Image.new('RGBA', self.image.size)
        shining = {c + (255,) for m in gun_models.GLOWING for c in MATERIALS[m]}
        for x in range(self.size):
            for y in range(self.size):
                if self.image.getpixel((x, y)) in shining: mask.putpixel((x, y), self.image.getpixel((x, y)))
        textures = OUT / 'textures/armor'
        textures.mkdir(parents=True, exist_ok=True)
        self.image.save(textures / f'{self.name}.png')
        mask.save(textures / f'{self.name}_glowmask.png')


def paladin():
    a = Armor('paladin')
    head, body = a.parts['armorHead'], a.parts['armorBody']
    # A closed helmet: light behind a cross of brass.
    a.mid(head, 23.7, -4.6, 9.2, 8.9, 9.2, 'iron')
    a.mid(head, 27.4, -5.0, 7.0, 1.2, 0.6, 'gold')
    a.pair(head, 0.9, 23.4, -5.4, 3.6, 3.8, 1.0, 'iron')           # cheeks
    a.mid(head, 28.8, -5.4, 9.6, 1.2, 4.0, 'brass')                # brow
    a.mid(head, 23.2, -5.9, 1.2, 9.0, 0.9, 'brass')                # nose guard
    a.mid(head, 32.2, -5.4, 1.2, 1.3, 9.6, 'brass')                # crest
    a.mid(head, 33.2, -3.6, 0.8, 1.2, 7.6, 'ivory')
    a.mid(head, 25.6, 4.2, 1.2, 7.0, 0.9, 'brass')
    a.mid(head, 23.0, 2.4, 9.8, 2.6, 2.6, 'iron')                  # neck
    a.pair(head, 4.5, 26.2, -1.6, 0.8, 3.2, 3.2, 'brass')
    a.pair(head, 5.0, 27.0, -0.8, 0.6, 1.6, 1.6, 'gold')

    a.mid(body, 11.6, -2.35, 8.5, 12.3, 4.7, 'ivory')
    a.mid(body, 16.2, -3.0, 9.0, 7.6, 6.0, 'iron')
    a.pair(body, 0.9, 18.4, -3.6, 3.4, 4.6, 0.9, 'iron')
    a.mid(body, 23.4, -3.2, 9.4, 1.1, 6.4, 'brass')                # collar
    a.mid(body, 15.4, -3.2, 8.8, 0.9, 6.4, 'brass')
    a.mid(body, 13.8, -2.7, 8.7, 1.5, 5.4, 'dark')
    a.mid(body, 11.4, -3.0, 9.0, 1.7, 6.0, 'leather')              # belt
    a.mid(body, 11.1, -3.4, 2.6, 2.2, 0.6, 'brass')
    a.mid(body, 18.3, -4.0, 4.2, 4.2, 1.0, 'brass')                # core
    a.mid(body, 19.2, -4.3, 2.4, 2.4, 1.0, 'gold')
    a.mid(body, 16.4, -3.6, 0.7, 2.0, 0.8, 'gold')
    a.mid(body, 17.0, 2.8, 5.4, 6.0, 1.3, 'dark')                  # back
    a.pair(body, 0.9, 16.6, 3.6, 1.2, 6.6, 1.2, 'brass')
    a.mid(body, 17.4, 3.4, 1.0, 5.0, 1.0, 'gold')

    a.sides('Arm', -8.25, 14.0, -2.25, 4.4, 9.6, 4.5, 'ivory')
    a.sides('Arm', -9.3, 21.2, -3.2, 5.4, 3.9, 6.4, 'iron', [0, 0, -8])    # pauldron
    a.sides('Arm', -9.9, 20.6, -3.5, 5.6, 1.0, 7.0, 'brass', [0, 0, -8])
    a.sides('Arm', -8.9, 18.8, -2.8, 4.6, 2.2, 5.6, 'iron')
    a.sides('Arm', -7.4, 24.7, -1.2, 2.4, 1.0, 2.4, 'brass')
    a.sides('Arm', -7.0, 25.3, -0.8, 1.6, 0.7, 1.6, 'gold')
    a.sides('Arm', -8.5, 11.7, -2.5, 4.9, 4.3, 5.0, 'iron')               # gauntlet
    a.sides('Arm', -8.7, 15.6, -2.7, 5.2, 0.9, 5.4, 'brass')
    a.sides('Arm', -8.9, 12.8, -0.9, 0.6, 1.8, 1.8, 'gold')

    a.sides('Leg', -4.2, 3.0, -2.2, 4.15, 9.0, 4.4, 'dark')
    a.sides('Leg', -4.2, 6.6, -2.8, 3.9, 4.6, 0.9, 'iron')
    a.sides('Leg', -3.9, 4.6, -3.3, 3.4, 2.4, 1.3, 'brass')               # knee
    a.sides('Leg', -3.0, 5.2, -3.5, 1.6, 1.2, 0.5, 'gold')
    a.sides('Leg', -5.0, 7.0, -2.3, 1.0, 5.0, 4.6, 'iron', [0, 0, -7])     # hips
    a.sides('Leg', -5.3, 6.6, -2.5, 1.1, 0.7, 5.0, 'brass', [0, 0, -7])
    a.sides('Leg', -2.3, 5.0, -3.8, 2.25, 6.9, 0.4, 'ivory')              # tabard, one half per leg
    a.sides('Leg', -2.35, 4.4, -3.9, 2.3, 0.8, 0.6, 'brass')
    a.sides('Leg', -3.6, 4.0, 2.4, 3.55, 7.9, 0.4, 'ivory')
    a.sides('Leg', -3.65, 3.4, 2.3, 3.6, 0.8, 0.6, 'brass')

    a.sides('Boot', -4.4, 0.0, -2.5, 4.3, 5.0, 5.0, 'iron')
    a.sides('Boot', -4.2, 0.0, -3.9, 3.9, 2.4, 1.6, 'iron')
    a.sides('Boot', -4.3, 0.0, -4.1, 4.1, 0.8, 1.0, 'brass')
    a.sides('Boot', -4.6, 4.5, -2.75, 4.5, 0.9, 5.5, 'brass')
    a.sides('Boot', -4.8, 1.8, -0.8, 0.6, 1.6, 1.6, 'gold')
    a.sides('Boot', -2.8, 2.4, -2.9, 1.1, 2.2, 0.6, 'brass')
    a.save()


KEYS = {'.': None, 'k': (34, 28, 44), 'd': (58, 50, 72), 'm': (84, 75, 102), 'l': (116, 105, 140), 'h': (160, 148, 186), 'b': (110, 72, 34),
        'n': (160, 112, 48), 'g': (232, 186, 104), 'i': (168, 152, 138), 'j': (206, 194, 176), 'w': (234, 226, 208),
        'o': (236, 158, 44), 'y': (255, 192, 74), 'z': (255, 246, 214), 'e': (55, 55, 55)}
ICONS = {
    'item/vigil_helm': ['.......gg.......', '.....kkgnkk.....', '....klhgnmdk....', '...klhlgnmmdk...', '...klllgnmmdk...', '..kgggggnnnnbk..', '..kmyyzgnyyodk..', '..kmoyygnyoodk..',
                        '..kgmddgnddmbk..', '...klmmgnmmdk...', '...klmkgnkmdk...', '...kmmkgnkddk...', '....kmmgnmdk....', '.....kkgnkk.....', '................', '................'],
    'item/bulwark_plate': ['..kk........kk..', '.klhkk....kklmk.', 'klhlgggkkgggmmdk', 'kllmkgggggnkmmdk', 'kgnnkmlmmmdknnbk', '.kk.klgggnmk.kk.', '....klgyynmk....', '....kmgyznmk....',
                           '....kmnnnnmk....', '....kdmyymdk....', '....kgggnnbk....', '....kjwjjiik....', '....kbbgnbbk....', '....kjwjjiik....', '.....kkkkkk.....', '................'],
    'item/oath_greaves': ['................', '...kkkkkkkkkk...', '...kbbbggbbbk...', '..klmwjggjimdk..', '..klmwjjjjimdk..', '..kgnwjjjjinbk..', '...kmwjjjjidk...', '...kmggnnnndk...',
                          '...kmmk..kmdk...', '...kgyk..kynk...', '...kgnk..kgnk...', '...kmdk..kmdk...', '...kmdk..kmdk...', '...kddk..kddk...', '....kk....kk....', '................'],
    'item/pilgrim_sabatons': ['................', '................', '................', '...kkkk..kkkk...', '..kgggnkkgggnk..', '..klmmdkklmmdk..', '..klymdkklymdk..', '..kloydkkloydk..',
                              '..klmmdkklmmdk..', '.klhmmdkklmmhlk.', 'klhlmmdkklmmlhlk', 'kgggnnbkkgggnnbk', '.kkkkkk..kkkkkk.', '................', '................', '................'],
    'item/oath_ring': ['................', '......kkkk......', '.....kgyygk.....', '.....kyzyok.....', '.....kgyonk.....', '....kkgnnbkk....', '...kgnkkkkgnk...', '..kgnk....kgnk..',
                       '..kgk......knk..', '..kgk......knk..', '..kgk......kbk..', '..kgnk....knbk..', '...kgnkkkknbk...', '....kggnnbbk....', '.....kkkkkk.....', '................'],
    'item/sworn_seal': ['......kkkk......', '.....kg..nk.....', '......kggk......', '....kkgggnkk....', '...kgglmmmnnk...', '..kglmmyymmdnk..', '..kgmmmyymmdnk..', '.kglmyyzzyymdnk.',
                        '.kgmmyyzzyomdbk.', '..kgmmmyymmdbk..', '..kgmmmyommdbk..', '...kgnmmddnbk...', '....kkggnbkk....', '....kwjkkjik....', '....kwjk.kik....', '.....kk...k.....'],
    'slot/empty_trinket_slot': ['................', '.......ee.......', '......e..e......', '.......ee.......', '.....eeeeee.....', '....e......e....', '...e...ee...e...', '...e...ee...e...',
                                '...e.eeeeee.e...', '...e...ee...e...', '...e...ee...e...', '....e......e....', '.....eeeeee.....', '....e.e..e.e....', '....ee....ee....', '................'],
}


def icons():
    for name, rows in ICONS.items():
        image = Image.new('RGBA', (16, 16))
        for y, row in enumerate(rows):
            assert len(row) == 16, (name, y, len(row))
            for x, key in enumerate(row):
                if KEYS[key]: image.putpixel((x, y), KEYS[key] + (255,))
        path = OUT / f'textures/{name}.png'
        path.parent.mkdir(parents=True, exist_ok=True)
        image.save(path)
        if name.startswith('item/'):
            (OUT / f'models/{name}.json').write_text(json.dumps({'parent': 'minecraft:item/generated', 'textures': {'layer0': 'scorched_skills:' + name}}, indent=2) + '\n')


def pane():
    """The Aegis dome: four panes with lines between them. Its color comes from the game."""
    image = Image.new('RGBA', (32, 32))
    for x in range(32):
        for y in range(32):
            edge = min(x % 16, 15 - x % 16, y % 16, 15 - y % 16)
            image.putpixel((x, y), (255, 255, 255, 255 if edge == 0 else 130 if edge == 1 else 80))
    image.save(OUT / 'textures/entity/aegis.png')


if __name__ == '__main__':
    paladin()
    icons()
    pane()
