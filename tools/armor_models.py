#!/usr/bin/env python3
"""Writes the GeckoLib models, textures and animations of the elemental armor sets and of what they add on the back and over the head, the icons of their pieces, and the trinket slot's icon.
The Paladin is here, the other sets are in armor_sets.py.

Run from the repository's root: python3 tools/armor_models.py (needs Pillow)

Space is that of the player: feet at y = 0, the head from 24 to 32, the front at -z and the right hand at -x.

Who mixes sets shows the back pieces of all of them, so each has a place of its own. With six places for pieces of two sets at most
two of them have four pieces, and next to a whole set others only have two. All are close to the body, so their middles may touch.
  Paladin        shoulders, outward and up      z 3 to 7
  Dragoon        wings on struts at y 20        z 5 to 13, through the clear ring of the circle, and open behind it
  Stormrider     a ring of drums at y 20        z 7 to 10, just in front of the circle and turning with it
  Frost Witch    beside and above the shoulders z -8 to 5, four icicles in rings that point forward
  Plague Doctor  a coat against the back        z 3 to 4, and its train on the ground behind the feet
  Hexslinger     a circle at y 20               z 10 to 12
Only a whole set has a headpiece, so all of those share one place, around y = 38.5.
"""
import json
import math
import random

from PIL import Image

import gun_models
from gun_models import ASSETS, Gun, MATERIALS

OUT = ASSETS / 'scorched_skills'
TIERS = 3  # bonuses of a set, each of which adds the bones named tier_1 to tier_3 to its back piece
SWEEP = -14
HEAD = 38.5  # height of the headpieces
MATERIALS['ivory'] = [(120, 104, 98), (168, 152, 138), (206, 194, 176), (234, 226, 208)]
MATERIALS['gold'] = [(236, 158, 44), (255, 192, 74), (255, 222, 132), (255, 246, 214)]
MATERIALS['ember'] = [(222, 78, 22), (255, 122, 36), (255, 172, 74), (255, 234, 176)]
MATERIALS['copper'] = [(104, 50, 34), (158, 82, 52), (200, 112, 72), (238, 162, 116)]
MATERIALS['storm'] = [(28, 48, 84), (42, 72, 120), (62, 104, 160), (104, 152, 204)]
MATERIALS['shroud'] = [(24, 32, 42), (38, 50, 62), (58, 74, 88), (90, 112, 128)]
MATERIALS['tatter'] = [(44, 56, 68), (66, 84, 98), (94, 116, 130), (132, 156, 168)]
MATERIALS['fur'] = [(84, 146, 172), (120, 188, 208), (164, 220, 234), (222, 247, 252)]
MATERIALS['rime'] = [(104, 126, 146), (158, 182, 198), (206, 224, 234), (242, 250, 255)]
MATERIALS['silver'] = [(112, 120, 140), (172, 182, 202), (220, 228, 240), (255, 255, 255)]
MATERIALS['gilt'] = [(118, 78, 26), (184, 134, 48), (230, 186, 88), (255, 234, 164)]
MATERIALS['void'] = [(6, 8, 14), (8, 11, 18), (10, 14, 22), (14, 19, 28)]
MATERIALS['waxed'] = [(30, 34, 28), (46, 52, 38), (66, 74, 52), (96, 106, 76)]
MATERIALS['mantle'] = [(40, 26, 62), (62, 40, 94), (88, 58, 130), (128, 92, 178)]
MATERIALS['crow'] = [(16, 18, 22), (28, 32, 36), (44, 52, 52), (78, 98, 84)]
MATERIALS['ice'] = [(96, 168, 200), (144, 206, 228), (194, 234, 246), (244, 254, 255)]
MATERIALS['plague'] = [(92, 146, 26), (148, 196, 44), (196, 230, 92), (240, 255, 190)]
MATERIALS['lacquer'] = [(66, 16, 26), (106, 26, 34), (150, 42, 42), (214, 92, 70)]
MATERIALS['indigo'] = [(16, 26, 60), (26, 44, 98), (42, 72, 150), (98, 142, 212)]
MATERIALS['cord'] = [(150, 150, 164), (190, 192, 204), (222, 224, 232), (246, 248, 252)]
MATERIALS['raven'] = [(16, 22, 26), (32, 42, 46), (52, 68, 70), (104, 130, 124)]
MATERIALS['skin'] = MATERIALS['ivory']
MATERIALS['mark'] = [(20, 34, 92)] * 4
HORN = [(20, 18, 34), (24, 34, 84), (36, 70, 170), (70, 140, 255), (150, 215, 255), (244, 252, 255)]  # from the root of a demon's horn to its tip
HORN_PIECES = 10
CLOTH = ('ivory', 'storm', 'shroud', 'waxed', 'mantle')
gun_models.GLOWING += ('gold', 'ember', 'ice', 'plague')
# GeckoLib finds the parts by these names and shows only those of the worn pieces.
PIVOTS = {'armorHead': [0, 24, 0], 'armorBody': [0, 24, 0], 'armorRightArm': [-5, 22, 0], 'armorLeftArm': [5, 22, 0],
          'armorRightLeg': [-2, 12, 0], 'armorLeftLeg': [2, 12, 0], 'armorRightBoot': [-2, 12, 0], 'armorLeftBoot': [2, 12, 0]}


class GeoModel(Gun):
    """A model of plates: big faces of armor get a brass edge, rivets, and an engraved mark."""
    size = 256
    noise = 0.02

    def __init__(self, name, folder, parts):
        self.name, self.folder = name, folder
        self.random = random.Random(name + folder)
        self.bones = [{'name': bone, 'pivot': pivot, 'cubes': []} for bone, pivot in parts.items()]
        self.parts = {b['name']: b for b in self.bones}
        self.image = Image.new('RGBA', (self.size, self.size))
        self.x = self.y = self.row = 0
        self.animations = {}
        self.faces = {}
        self.shining = set()  # more colors that glow

    def bone(self, name, pivot, parent=None, turn=None):
        bone = {'name': name, 'pivot': pivot, 'cubes': []}
        if parent: bone['parent'] = parent
        if turn: bone['rotation'] = turn
        self.bones.append(bone)
        self.parts[name] = bone
        return bone

    def face(self, w, h, material, light):
        """Sides of the same size and material share their pixels."""
        w, h = max(1, round(w * gun_models.PX)), max(1, round(h * gun_models.PX))
        key = w, h, material, light
        if key not in self.faces:
            x, y = self.place(w, h)
            for i in range(w):
                for j in range(h): self.image.putpixel((x + i, y + j), (self.pixel(i, j, w, h, material, light) + (255,))[:4])
            self.faces[key] = {'uv': [x, y], 'uv_size': [w, h]}
        return self.faces[key]

    def pixel(self, i, j, w, h, material, light):
        edge = min(i, j, w - 1 - i, h - 1 - j)
        if material in gun_models.GLOWING:
            # White-hot in the middle.
            return MATERIALS[material][min(3, 1 + round(2 * edge / max(1, (min(w, h) - 1) / 2)))] if min(w, h) > 2 else MATERIALS[material][2]
        if material.startswith('horn_'):
            # A gradient that runs on from piece to piece and begins to shine on the way.
            along = (int(material[5:]) + 1 - (j / max(1, h - 1) if h > 3 else 0.5)) / HORN_PIECES * (len(HORN) - 1)
            low = min(len(HORN) - 2, int(along))
            color = tuple(round(a + (b - a) * (along - low)) for a, b in zip(HORN[low], HORN[low + 1]))
            if along > 1.6: self.shining.add(color + (255,))
            return color
        if material in ('feather', 'quill', 'raven'):
            # A pale vane with barbs, that gets darker towards its root.
            shade = 3 if edge == 0 and j else 2 - ((j + abs(i - w // 2)) % 4 == 0)
            return MATERIALS[{'feather': 'ivory', 'quill': 'crow'}.get(material, material)][max(0, min(3, shade - (j < h * 0.2) + light - 1))]
        if material == 'tatter':
            # A torn sheet: frayed at its lower end, with a few holes. Its thin edges can't be seen.
            if min(w, h) <= 1 or j >= h - (0, 3, 1, 4, 2, 0, 5, 1, 3, 2, 6)[(i * 3 + w) % 11] * h / 18: return 0, 0, 0, 0
            if j > h * 0.45 and (i * 7 + j * 3) % 41 < 2 and 0 < i < w - 1: return 0, 0, 0, 0
            return MATERIALS[material][max(0, min(3, light + 1 - (i % 4 == 1) - (j > h * 0.75) + (i % 7 == 3 and j < h * 0.5)))]
        if material == 'fur':
            # Tufts with bright tips.
            return MATERIALS[material][3 if (j + 2 * i) % 5 == 0 else 1 if (i + j // 2) % 3 == 0 else 2 if j < h * 0.6 else 0]
        if material == 'silver':
            # Polished: a bright streak along each side, with glints.
            across = i / (w - 1) if w > 1 else 0.5
            return MATERIALS[material][max(0, min(3, (3 if 0.25 <= across <= 0.6 else 2 if across < 0.25 else 1) - (light == 0) - ((j + 2 * i) % 11 == 5)))]
        name, shade = material, light
        if material in ('plate', 'panel'):
            name = 'iron'
            if min(w, h) >= 7:
                corner = min(i, w - 1 - i) + min(j, h - 1 - j)
                if edge == 0: return MATERIALS['brass'][3 if j == 0 else 1 if j == h - 1 else 2]
                if edge == 1: return MATERIALS['iron'][0]
                if corner == 4 and edge == 2: return MATERIALS['brass'][3]
                # A cross in the middle.
                x, y = abs(i - (w - 1) / 2), abs(j - (h - 1) / 2)
                if material == 'plate' and min(w, h) >= 11 and (x < 1 and y < h * 0.24 or y < 1 and x < w * 0.18): return MATERIALS['brass'][2 if j < h / 2 else 1]
                return MATERIALS['iron'][max(0, min(3, light + (edge == 2 and j == 2) + (j < h * 0.4) - (j > h * 0.8)))]
        elif material == 'indigo' and min(w, h) >= 5:
            # Blue plates with a brass edge.
            if edge == 0: return MATERIALS['brass'][3 if j == 0 else 2 if j < h / 2 else 1]
            return MATERIALS[material][max(0, min(3, light + (edge == 1 and j == 1) + (j < h * 0.4) - (j > h * 0.75)))]
        elif material == 'lacing':
            # Rows of small plates, tied together with white cord.
            if j % 4 == 3: return MATERIALS['indigo'][0]
            if i % 6 == 2 and j % 4 < 2: return MATERIALS['cord'][0 if j % 4 else 1]
            return MATERIALS['indigo'][3 if j % 4 == 0 else 1 if i % 3 == 2 else 2]
        elif material == 'cord' and min(w, h) >= 3:
            return MATERIALS['cord'][0 if (i + j) % 4 == 0 else 3 if (i + j) % 4 == 2 else 2]
        elif material == 'lacquer' and min(w, h) >= 5:
            # Red plates with a copper edge that is lighter above.
            if edge == 0: return MATERIALS['copper'][3 if j == 0 else 2 if j < h / 2 else 1]
            return MATERIALS[material][max(0, min(3, light + (edge == 1 and j == 1) + (j < h * 0.4) - (j > h * 0.75)))]
        elif material == 'scales':
            # Rows of round scales, each shifted by half of one.
            row, x = j // 3, (i + 2 * (j // 3 % 2)) % 4
            if j % 3 == 2: return MATERIALS['lacquer'][2 if x in (1, 2) else 0]
            return MATERIALS['lacquer'][3 if j % 3 == 0 and x == 1 and row % 2 else 1 if x else 0]
        elif material == 'membrane':
            # Thin plates with hot seams.
            if j == h - 1: return MATERIALS['iron'][0]
            if j == 0 and i % 7 != 3: return MATERIALS['lacquer'][2]
            if (i + j // 3) % 9 == 6: return MATERIALS['ember'][1 if j % 4 else 0]
            return MATERIALS['lacquer'][1 if (i // 3 + j // 4) % 3 else 0]
        elif material in CLOTH:
            # Folds of cloth.
            return MATERIALS[material][max(0, min(3, light + 1 - (i % 5 == 0) - (j == h - 1)))]
        if min(w, h) > 2:
            shade += (j == 0) - (j == h - 1) + (j < h * 0.3) * (name == 'iron')
        if self.random.random() < self.noise: shade += self.random.choice((-1, 1))
        return MATERIALS[name][max(0, min(3, shade))]

    def circle(self, bone, center, radius, thick, depth, count, material, axis='z', start=0.0, part=1.0):
        """A ring of boxes around an axis. "part" below 1 leaves gaps between them."""
        cx, cy, cz = center
        length = 2 * (radius + thick) * math.tan(math.pi / count) * part
        for i in range(count):
            turn = start + 360 * i / count
            if axis == 'z': self.cube(bone, cx - length / 2, cy + radius, cz - depth / 2, length, thick, depth, material, [0, 0, turn], [cx, cy, cz])
            else: self.cube(bone, cx - length / 2, cy - depth / 2, cz - radius - thick, length, depth, thick, material, [0, turn, 0], [cx, cy, cz])

    def drum(self, bone, center, length, width, material, axis='x'):
        """An eight-sided cylinder."""
        cx, cy, cz = center
        for i in range(4):
            long, side = length - 0.02 * i, width * 0.414
            size = {'x': (long, width, side), 'y': (width, long, side), 'z': (width, side, long)}[axis]
            turn = [45 * i if a == axis else 0 for a in 'xyz']
            self.cube(bone, cx - size[0] / 2, cy - size[1] / 2, cz - size[2] / 2, *size, material, turn if i else None, [cx, cy, cz])

    def sides(self, part, x, y, z, w, h, d, material, turn=None, pivot=None):
        """The same cube on the right and, mirrored, on the left limb. "x" counts for the right one. A "%" in the name is the side."""
        right, left = (part.replace('%', s) if '%' in part else 'armor' + s + part for s in ('Right', 'Left'))
        self.cube(self.parts[right], x, y, z, w, h, d, material, turn, pivot)
        self.cube(self.parts[left], -x - w, y, z, w, h, d, material, turn and [turn[0], -turn[1], -turn[2]], pivot and [-pivot[0], *pivot[1:]])

    def bones_on_sides(self, name, pivot, parent, turn=None):
        """A pair of bones, named with a "%" for the side."""
        for side, k in (('Right', 1), ('Left', -1)):
            self.bone(name.replace('%', side), [k * pivot[0], *pivot[1:]], parent.replace('%', side), turn and [turn[0], k * turn[1], k * turn[2]])

    def loop(self, name, length, channels):
        """An endless animation. Each bone has a function from 0..1 to its value for each channel, or a full turn as a number of degrees."""
        bones = {}
        for bone, parts in channels.items():
            bones[bone] = {}
            for channel, value in parts.items():
                steps = 8
                bones[bone][channel] = {f'{length * i / steps:.4g}': {'post': [round(v, 3) for v in value(i / steps)], 'lerp_mode': 'linear' if channel == 'rotation' and value(1) != value(0) else 'catmullrom'}
                                        for i in range(steps + 1)}
        self.animations[name] = {'loop': True, 'animation_length': length, 'bones': bones}

    def unfold(self):
        """A part that has just been earned unfolds. Later ones of a numbered row follow the first."""
        for tier in range(1, TIERS + 1):
            bones = {}
            for bone in self.bones:
                if not bone['name'].startswith(f'tier_{tier}'): continue
                parts = bone['name'].split('_')
                late = 0.12 * int(parts[3]) if len(parts) > 3 and parts[3].isdigit() else 0
                bones[bone['name']] = {'scale': {'0.0': [0.02, 0.02, 0.02], f'{late + 0.02:.4g}': [0.02, 0.02, 0.02],
                                                 f'{late + 0.4:.4g}': {'post': [1.12, 1.12, 1.12], 'lerp_mode': 'catmullrom'}, f'{late + 0.6:.4g}': [1, 1, 1]}}
            self.animations[f'unfold_{tier}'] = {'animation_length': 1.3, 'bones': bones}

    def appear(self, bone):
        """How a headpiece comes."""
        self.animations['unfold'] = {'animation_length': 1.0, 'bones': {bone: {'scale': {'0.0': [0.02, 0.02, 0.02], '0.7': {'post': [1.2, 1.2, 1.2], 'lerp_mode': 'catmullrom'}, '1.0': [1, 1, 1]}}}}

    def save(self):
        geo = OUT / f'geo/{self.folder}/{self.name}.geo.json'
        geo.parent.mkdir(parents=True, exist_ok=True)
        geo.write_text(json.dumps({'format_version': '1.12.0', 'minecraft:geometry': [{'description': {
            'identifier': 'geometry.' + self.name, 'texture_width': self.size, 'texture_height': self.size, 'visible_bounds_width': 3,
            'visible_bounds_height': 3, 'visible_bounds_offset': [0, 1, 0]}, 'bones': self.bones}]}, separators=(',', ':')) + '\n')
        moves = OUT / f'animations/{self.folder}/{self.name}.animation.json'
        moves.parent.mkdir(parents=True, exist_ok=True)
        moves.write_text(json.dumps({'format_version': '1.8.0', 'animations': self.animations}, separators=(',', ':')) + '\n')
        # The glowmask holds the pixels that shine in the dark.
        mask = Image.new('RGBA', self.image.size)
        shining = {c + (255,) for m in gun_models.GLOWING for c in MATERIALS[m]} | self.shining
        for x in range(self.size):
            for y in range(self.size):
                if self.image.getpixel((x, y)) in shining: mask.putpixel((x, y), self.image.getpixel((x, y)))
        textures = OUT / f'textures/{self.folder}'
        textures.mkdir(parents=True, exist_ok=True)
        self.image.save(textures / f'{self.name}.png')
        mask.save(textures / f'{self.name}_glowmask.png')


def wave(*size, phase=0.0, start=(0, 0, 0)):
    """There and back once per loop."""
    return lambda t: [a + s * math.sin(2 * math.pi * (t + phase)) for a, s in zip(start, size)]


def spin(axis, degrees):
    return lambda t: [degrees * t if i == axis else 0 for i in range(3)]


def closer(model, by):
    """Moves a whole back piece toward the body."""
    for bone in model.bones:
        if 'pivot' in bone: bone['pivot'] = [*bone['pivot'][:2], round(bone['pivot'][2] - by, 3)]
        for cube in bone['cubes']:
            for key in ('origin', 'pivot'):
                if key in cube: cube[key] = [*cube[key][:2], round(cube[key][2] - by, 3)]


def paladin():
    a = GeoModel('paladin', 'armor', PIVOTS)
    head, body = a.parts['armorHead'], a.parts['armorBody']

    # Helmet: a pointed visor below a crowned brow, winged at the temples, with a plume.
    a.mid(head, 24.2, -4.6, 9.2, 8.3, 9.2, 'plate')
    a.mid(head, 32.3, -3.9, 7.4, 0.8, 7.8, 'iron')
    a.mid(head, 33.0, -2.9, 5.2, 0.5, 6.0, 'iron')
    a.mid(head, 27.7, -4.85, 7.4, 1.3, 0.5, 'gold')                         # eyes
    a.mid(head, 23.4, -4.8, 8.4, 4.0, 0.4, 'dark')
    for k in (1, -1):
        x = -4.5 if k > 0 else 0.1
        a.cube(head, x, 23.2, -6.1, 4.4, 4.4, 0.9, 'plate', [0, 16 * k, 0], [0, 25, -6.0])       # visor
        for i in range(3): a.cube(head, (-1.9 - i * 0.9 if k > 0 else 1.4 + i * 0.9), 24.4, -6.5, 0.4, 1.8 - 0.3 * i, 0.5, 'gold', [0, 16 * k, 0], [0, 25, -6.0])
        a.cube(head, (-5.1 if k > 0 else 0.1), 29.0, -5.5, 5.0, 1.3, 1.4, 'brass', [0, 0, 9 * k], [0, 29.5, -5])      # brow
        a.cube(head, (-3.9 if k > 0 else 3.0), 30.2, -5.3, 0.9, 2.0, 0.6, 'brass', [0, 0, 14 * k])                     # crown
        a.cube(head, (-2.4 if k > 0 else 1.5), 30.2, -5.4, 0.9, 2.9, 0.6, 'brass', [0, 0, 6 * k])
    a.mid(head, 23.0, -6.9, 0.9, 6.4, 1.0, 'brass')                         # nose
    a.mid(head, 28.9, -6.2, 1.6, 5.4, 1.0, 'brass')
    a.mid(head, 30.4, -6.5, 0.8, 1.6, 0.6, 'gold')
    for i in range(3): a.mid(head, 24.6 - i * 1.0, 3.6 + i * 0.7, 9.0 + i * 0.5, 1.5, 1.6, 'iron' if i % 2 else 'brass', turn=[-12 - 6 * i, 0, 0])   # neck
    for i in range(4):
        plume = a.bone(f'plume_{i + 1}', [0, 33.2, -2.6 + i * 1.9], 'armorHead', [-8 - 14 * i, 0, 0])
        a.mid(plume, 32.8, -3.4 + i * 1.9, 0.9, 4.0 - 0.45 * i, 1.9, 'ivory')
        a.mid(plume, 36.6 - 0.45 * i, -3.2 + i * 1.9, 0.6, 0.8, 1.5, 'gold')
    a.mid(head, 32.6, -4.6, 1.3, 1.2, 8.6, 'brass')
    a.bones_on_sides('helm_wing_%', [-4.7, 28.4, -0.4], 'armorHead', [0, 22, 0])
    a.sides('helm_wing_%', -5.5, 27.0, -1.9, 0.9, 3.0, 3.0, 'brass')
    a.sides('helm_wing_%', -5.8, 27.7, -1.2, 0.5, 1.6, 1.6, 'gold')
    for i, (up, length) in enumerate(((62, 5.6), (38, 5.0), (14, 4.0))):
        a.sides('helm_wing_%', -5.3 - 0.08 * i, 27.6, 0.4, 0.4, 1.5, length, 'feather', [-up, 0, 0], [-5, 28.4, -0.2])

    # Cuirass: angled chest plates around a turning core, over laminated plates.
    a.mid(body, 11.6, -2.4, 8.8, 12.7, 4.8, 'dark')
    a.mid(body, 16.8, -2.9, 8.8, 7.0, 5.8, 'iron')
    for i in range(3): a.mid(body, 12.6 + i * 1.5, -3.0 - 0.15 * i, 8.0 + 0.3 * i, 1.7, 6.0 + 0.2 * i, 'iron' if i % 2 else 'brass')
    for k in (1, -1):
        a.cube(body, (-4.5 if k > 0 else 0.2), 17.0, -4.1, 4.3, 6.3, 1.4, 'plate', [0, 13 * k, 0], [0, 20, -3.6])
        a.cube(body, (-4.9 if k > 0 else 0.5), 22.6, -3.7, 4.4, 1.3, 7.2, 'brass', [0, 0, 8 * k], [0, 23, 0])          # collar
        a.cube(body, (-4.3 if k > 0 else 3.5), 23.0, 1.4, 0.8, 3.6, 2.4, 'plate', [0, 0, 14 * k])
        a.cube(body, (-3.6 if k > 0 else 3.0), 21.4, -4.8, 0.6, 0.6, 1.6, 'gold')
    a.mid(body, 23.2, 2.9, 7.6, 2.8, 0.8, 'plate', turn=[-14, 0, 0])
    a.circle(body, (0, 20.0, -4.9), 1.9, 0.7, 1.0, 8, 'brass', start=22.5)
    ring = a.bone('core_ring', [0, 20, -5.2], 'armorBody')
    a.circle(ring, (0, 20.0, -5.35), 1.35, 0.45, 0.5, 6, 'iron', part=0.6)
    a.circle(ring, (0, 20.0, -5.2), 2.7, 0.7, 0.45, 4, 'brass', part=0.22)
    core = a.bone('core', [0, 20, -5.0], 'armorBody')
    for turn in (None, [0, 0, 45]): a.mid(core, 19.0, -5.5 + (0.03 if turn else 0), 2.0, 2.0, 1.2, 'gold', turn=turn)
    a.mid(body, 13.0, -3.75, 0.8, 4.0, 0.5, 'gold')
    a.mid(body, 10.7, -3.1, 9.0, 1.9, 6.2, 'leather')                       # belt
    a.mid(body, 10.4, -3.7, 3.0, 2.5, 0.8, 'brass')
    a.mid(body, 11.0, -3.9, 1.3, 1.3, 0.5, 'gold')
    a.mid(body, 15.4, 2.7, 6.4, 7.2, 1.0, 'plate')                          # back, where the wings sit
    a.pair(body, 2.4, 14.6, 3.2, 0.9, 7.6, 0.9, 'brass')
    a.pair(body, 1.2, 16.0, 3.5, 0.6, 5.4, 0.5, 'gold')
    # A tome on the hip.
    a.cube(body, 3.9, 8.6, -1.7, 1.6, 3.2, 3.0, 'leather', [0, 0, -6])
    a.cube(body, 4.2, 8.8, -1.8, 1.0, 2.8, 2.9, 'ivory', [0, 0, -6])
    a.cube(body, 5.4, 9.6, -0.7, 0.3, 1.1, 1.1, 'gold', [0, 0, -6])

    # Arms: pauldrons of three plates, the top one afloat.
    a.sides('Arm', -8.4, 14.0, -2.4, 4.7, 10.4, 4.8, 'ivory')
    a.sides('Arm', -8.8, 17.4, -2.9, 4.6, 2.6, 5.8, 'iron', [0, 0, -10])
    a.sides('Arm', -9.6, 19.4, -3.4, 5.2, 2.8, 6.8, 'plate', [0, 0, -14])
    a.sides('Arm', -9.8, 18.9, -3.6, 5.4, 0.8, 7.2, 'brass', [0, 0, -14])
    a.bones_on_sides('pauldron_%', [-7, 23, 0], 'armor%Arm')
    a.sides('pauldron_%', -10.6, 22.6, -3.8, 6.8, 2.6, 7.6, 'plate', [0, 0, -20])
    a.sides('pauldron_%', -10.9, 22.1, -4.0, 7.2, 0.8, 8.0, 'brass', [0, 0, -20])
    a.sides('pauldron_%', -11.0, 23.0, -1.0, 0.8, 2.0, 2.0, 'gold', [0, 0, -20], [-7.2, 23.9, 0])
    a.sides('pauldron_%', -6.0, 24.9, -2.6, 0.9, 2.8, 5.2, 'brass', [0, 0, 12])          # guard beside the neck
    a.sides('pauldron_%', -6.2, 25.6, -1.6, 0.4, 1.3, 3.2, 'gold', [0, 0, 12])
    a.sides('Arm', -8.9, 14.8, -1.4, 1.0, 2.2, 2.8, 'brass')                             # elbow
    a.sides('Arm', -9.1, 15.4, -0.6, 0.6, 1.1, 1.2, 'gold')
    a.sides('Arm', -8.5, 11.7, -2.5, 4.9, 3.6, 5.0, 'plate')
    a.sides('Arm', -8.9, 14.2, -2.8, 5.4, 1.0, 5.6, 'brass', [0, 0, -5])
    a.sides('Arm', -9.1, 11.3, -1.9, 0.9, 3.6, 3.8, 'iron', [0, 0, -5])
    a.sides('Arm', -9.4, 12.2, -0.3, 0.5, 2.2, 0.6, 'gold', [0, 0, -5])

    # Legs: tassets, a tabard in front and behind.
    a.sides('Leg', -4.3, 3.0, -2.35, 4.25, 9.0, 4.7, 'dark')
    a.sides('Leg', -4.3, 6.8, -2.9, 3.8, 4.4, 1.0, 'plate', [4, 0, 0])
    a.sides('Leg', -4.0, 4.4, -3.4, 3.5, 2.7, 1.6, 'brass', [0, 0, 0])
    a.sides('Leg', -3.0, 6.7, -3.6, 1.5, 1.6, 0.8, 'brass', [-14, 0, 0])
    a.sides('Leg', -2.9, 5.1, -3.7, 1.3, 1.3, 0.5, 'gold')
    a.sides('Leg', -5.3, 6.4, -2.7, 1.0, 3.6, 5.4, 'plate', [0, 0, 12])
    a.sides('Leg', -5.1, 8.9, -2.9, 1.1, 3.4, 5.8, 'plate', [0, 0, 7])
    a.sides('Leg', -5.7, 6.0, -2.8, 1.1, 0.7, 5.6, 'brass', [0, 0, 12])
    a.sides('Leg', -2.0, 3.4, -4.3, 1.95, 8.2, 0.35, 'ivory', [-3, 0, 0], [-1, 11.6, -3.4])
    a.sides('Leg', -2.1, 2.8, -4.4, 2.05, 0.8, 0.55, 'brass', [-3, 0, 0], [-1, 11.6, -3.4])
    a.sides('Leg', -0.5, 5.6, -4.45, 0.45, 4.4, 0.3, 'gold', [-3, 0, 0], [-1, 11.6, -3.4])
    a.sides('Leg', -1.4, 8.0, -4.45, 0.9, 0.7, 0.3, 'gold', [-3, 0, 0], [-1, 11.6, -3.4])
    a.sides('Leg', -4.2, 2.2, 2.6, 4.15, 9.4, 0.35, 'ivory', [5, 0, 0], [-2, 11.6, 2.6])
    a.sides('Leg', -4.3, 1.6, 2.5, 4.25, 0.8, 0.55, 'brass', [5, 0, 0], [-2, 11.6, 2.6])

    # Boots: overlapping plates, a pointed toe, and small wings at the ankles.
    a.sides('Boot', -4.35, 0.0, -2.5, 4.25, 5.2, 5.0, 'iron')
    a.sides('Boot', -4.5, 4.4, -2.9, 4.4, 1.6, 5.8, 'brass', [3, 0, 0])
    a.sides('Boot', -3.4, 1.8, -3.1, 2.4, 4.4, 0.8, 'plate')
    a.sides('Boot', -2.5, 3.2, -3.4, 0.6, 2.0, 0.5, 'gold')
    a.sides('Boot', -4.15, 0.0, -3.7, 3.85, 2.6, 1.5, 'iron')
    a.sides('Boot', -3.8, 0.0, -4.8, 3.15, 1.9, 1.4, 'brass')
    a.sides('Boot', -3.0, 0.0, -5.6, 1.6, 1.2, 1.0, 'iron')
    a.sides('Boot', -4.45, 0.0, -2.6, 4.4, 0.7, 5.2, 'dark')
    a.sides('Boot', -3.3, 0.0, 2.3, 2.2, 2.2, 1.0, 'brass')
    a.bones_on_sides('ankle_wing_%', [-4.5, 3.0, 0.6], 'armor%Boot', [0, 18, 0])
    a.sides('ankle_wing_%', -5.0, 2.2, -0.3, 0.7, 1.7, 1.7, 'gold')
    for i, (up, length) in enumerate(((52, 4.2), (24, 3.4))):
        a.sides('ankle_wing_%', -4.95 - 0.08 * i, 2.5, 0.9, 0.35, 1.2, length, 'feather', [-up, 0, 0], [-4.8, 3.1, 0.6])

    moves = {'core_ring': {'rotation': spin(2, 360)}, 'core': {'rotation': spin(2, -90), 'scale': wave(0.14, 0.14, 0.2, start=(1, 1, 1))}}
    for side, k in (('Right', 1), ('Left', -1)):
        moves['pauldron_' + side] = {'position': wave(0, 0.35, 0, phase=0.1 * k), 'rotation': wave(0, 0, 2.5 * k, phase=0.2)}
        moves['helm_wing_' + side] = {'rotation': wave(3, 7 * k, 0, phase=0.3)}
        moves['ankle_wing_' + side] = {'rotation': wave(4, 9 * k, 0)}
    for i in range(4): moves[f'plume_{i + 1}'] = {'rotation': wave(3 + i, 0, 1.5, phase=-0.1 * i)}
    a.loop('idle', 4.0, moves)
    a.save()


def paladin_wings():
    """What a Paladin wears on the back: more of it with each bonus. The parts are the bones named tier_1 to tier_3."""
    w = GeoModel('paladin_back', 'regalia', {'root': [0, 20, 4]})
    for tier in range(1, TIERS + 1): w.bone(f'tier_{tier}', [0, 19.5, 5], 'root')
    pack = w.parts['tier_1']
    w.mid(pack, 16.4, 3.8, 5.0, 6.4, 1.6, 'plate')
    w.pair(pack, 2.2, 17.4, 3.9, 1.4, 4.4, 1.9, 'brass')
    w.circle(pack, (0, 19.6, 5.6), 1.7, 0.7, 0.9, 8, 'brass', start=22.5)
    for turn in (None, [0, 0, 45]): w.mid(pack, 18.6, 5.0 + (0.03 if turn else 0), 2.0, 2.0, 1.0, 'gold', turn=turn)
    gear = w.bone('gear', [0, 19.6, 6.2], 'tier_1')
    w.circle(gear, (0, 19.6, 6.3), 2.1, 0.5, 0.4, 8, 'iron')
    w.circle(gear, (0, 19.6, 6.3), 2.6, 0.8, 0.4, 8, 'brass', part=0.35)
    outer = w.bone('gear_2', [0, 19.6, 6.8], 'tier_2')
    w.circle(outer, (0, 19.6, 6.9), 3.9, 0.45, 0.35, 12, 'brass')
    w.circle(outer, (0, 19.6, 6.9), 4.3, 0.9, 0.35, 6, 'gold', part=0.16)

    moves = {'gear': {'rotation': spin(2, 360)}, 'gear_2': {'rotation': spin(2, -120)}}
    fast = {'gear': {'rotation': spin(2, 360)}, 'gear_2': {'rotation': spin(2, -360)}}

    def blade(name, x, y, z, length, wide, parent, base, angle, phase):
        """A feather that hangs from (x, y) at an angle outward from straight down. "base" is the angle of its parent."""
        w.bones_on_sides(name, [-x, y, z], parent, [0, 0, angle - base])
        w.sides(name, -x - wide / 2, y - length * 0.62, z - 0.2, wide, length * 0.62, 0.4, 'feather')
        w.sides(name, -x - wide * 0.36, y - length * 0.88, z - 0.17, wide * 0.72, length * 0.28, 0.34, 'feather')
        w.sides(name, -x - wide * 0.2, y - length, z - 0.14, wide * 0.4, length * 0.16, 0.28, 'gold')
        w.sides(name, -x - 0.22, y - length * 0.8, z + 0.12, 0.44, length * 0.8, 0.3, 'brass')
        w.sides(name, -x - 0.5, y - length * 0.2, z - 0.35, 1.0, length * 0.14, 0.8, 'gold')
        for side, k in (('Right', 1), ('Left', -1)):
            moves[name.replace('%', side)] = {'rotation': wave(1.5, 0, 2.2 * k, phase=phase)}
            fast[name.replace('%', side)] = {'rotation': wave(3, 0, 5 * k, phase=phase, start=(0, 0, 6 * k))}

    def arm(name, x, y, z, length, thick, parent, base, angle):
        """A strut with a joint at its root. Returns nothing: its end is "length" below (x, y) before it is turned."""
        w.bones_on_sides(name, [-x, y, z], parent, [0, 0, angle - base])
        w.sides(name, -x - thick / 2, y - length, z - 0.6, thick, length, 1.2, 'iron')
        w.sides(name, -x - thick / 2 - 0.25, y - length * 0.9, z - 0.35, 0.5, length * 0.8, 0.7, 'gold')
        w.sides(name, -x + thick / 2 - 0.2, y - length * 0.95, z - 0.8, 0.6, length * 0.9, 1.6, 'brass')
        w.sides(name, -x - 1.0, y - 1.0, z - 0.9, 2.0, 2.0, 1.8, 'brass')
        w.sides(name, -x - 0.6, y - 0.6, z - 1.15, 1.2, 1.2, 2.3, 'gold')

    # Swept back a little. Everything on the wing is built hanging straight down and then turned.
    w.bones_on_sides('wing_%', [-2.4, 21, 4.8], 'root', [0, SWEEP, 0])
    # A tier's own bone can't hold what hangs on the wing before it, so the names carry the tier.
    arm('tier_1_arm_%', 2.4, 21.0, 5.2, 6.5, 1.1, 'wing_%', 0, 128)
    for i, (along, length, angle) in enumerate(((2.0, 7.5, 16), (3.9, 9.0, 27), (5.8, 10.5, 38))):
        blade(f'tier_1_feather_{i + 1}_%', 2.4, 21.0 - along, 5.7 + 0.22 * i, length, 2.3, 'tier_1_arm_%', 128, angle, -0.06 * i)
    arm('tier_2_arm_%', 2.4, 14.5, 5.2, 8.0, 1.0, 'tier_1_arm_%', 128, 104)
    for i, (along, length, angle) in enumerate(((1.4, 12.0, 46), (3.4, 13.4, 54), (5.4, 14.6, 62), (7.4, 15.4, 70))):
        blade(f'tier_2_feather_{i + 1}_%', 2.4, 14.5 - along, 6.4 + 0.22 * i, length, 2.5, 'tier_2_arm_%', 104, angle, -0.2 - 0.06 * i)
    for i, along in enumerate((0.8, 2.8, 4.8, 6.8)):                          # coverts
        blade(f'tier_2_covert_{i + 1}_%', 2.4, 14.5 - along, 4.5 - 0.1 * i, 5.6, 2.1, 'tier_2_arm_%', 104, 48 + 7 * i, -0.1 * i)
    arm('tier_3_arm_%', 2.4, 6.5, 5.2, 6.5, 0.9, 'tier_2_arm_%', 104, 136)
    for i, (along, length, angle) in enumerate(((1.2, 16.4, 79), (2.8, 17.0, 89), (4.4, 16.6, 100), (6.0, 15.0, 112), (6.6, 12.0, 126))):
        blade(f'tier_3_feather_{i + 1}_%', 2.4, 6.5 - along, 7.3 + 0.2 * i, length, 2.5, 'tier_3_arm_%', 136, angle, -0.45 - 0.06 * i)
    arm('tier_3_low_%', 2.4, 17.0, 5.6, 4.5, 0.9, 'wing_%', 0, 74)             # a second, smaller pair
    for i, (along, length, angle) in enumerate(((1.4, 8.0, 14), (2.9, 10.0, 30), (4.4, 11.5, 46))):
        blade(f'tier_3_low_feather_{i + 1}_%', 2.4, 17.0 - along, 6.0 + 0.2 * i, length, 2.0, 'tier_3_low_%', 74, angle, 0.4 - 0.06 * i)

    for side, k in (('Right', 1), ('Left', -1)):
        moves['wing_' + side] = {'rotation': wave(0, 5 * k, 0, phase=0.25)}
        fast['wing_' + side] = {'rotation': wave(0, 13 * k, 0, phase=0.25, start=(0, 10 * k, 0))}
        for tier, size, phase in ((1, 3, 0), (2, 3.5, -0.12), (3, 4.5, -0.24)):
            moves[f'tier_{tier}_arm_{side}'] = {'rotation': wave(0, 0, size * k, phase=phase)}
            fast[f'tier_{tier}_arm_{side}'] = {'rotation': wave(0, 0, 2.2 * size * k, phase=phase, start=(0, 0, 4 * k))}
        moves[f'tier_3_low_{side}'] = {'rotation': wave(0, 0, 5 * k, phase=0.5)}
        fast[f'tier_3_low_{side}'] = {'rotation': wave(0, 0, 10 * k, phase=0.5)}
    w.loop('idle', 5.0, moves)
    w.loop('move', 1.6, fast)
    closer(w, 0.8)
    w.unfold()
    w.save()


def paladin_halo():
    """Above the head, for the whole set: a ring of light, a crown of rays that turns the other way, and motes between them."""
    h = GeoModel('paladin_head', 'regalia', {'halo': [0, 38.5, 0]})
    h.parts['halo']['rotation'] = [-8, 0, 0]
    inner = h.bone('inner', [0, 38.5, 0], 'halo')
    h.circle(inner, (0, 38.5, 0), 4.6, 0.7, 0.55, 16, 'gold', 'y')
    h.circle(inner, (0, 38.5, 0), 4.35, 1.2, 0.9, 4, 'brass', 'y', part=0.16)
    outer = h.bone('outer', [0, 38.5, 0], 'halo')
    h.circle(outer, (0, 38.5, 0), 6.0, 0.35, 0.35, 16, 'brass', 'y')
    h.circle(outer, (0, 38.5, 0), 6.2, 2.0, 0.4, 8, 'gold', 'y', part=0.1)
    h.circle(outer, (0, 38.5, 0), 6.2, 1.1, 0.35, 8, 'gold', 'y', start=22.5, part=0.13)
    motes = h.bone('motes', [0, 39.9, 0], 'halo')
    h.circle(motes, (0, 39.9, 0), 3.2, 0.6, 0.6, 4, 'gold', 'y', part=0.09)
    h.loop('idle', 8.0, {'halo': {'position': wave(0, 0.4, 0)}, 'inner': {'rotation': spin(1, 360)}, 'outer': {'rotation': spin(1, -360)},
                         'motes': {'rotation': spin(1, 720), 'position': wave(0, 0.5, 0, phase=0.4)}})
    h.appear('halo')
    h.save()


KEYS = {'.': None, 'k': (34, 28, 44), 'd': (58, 50, 72), 'm': (84, 75, 102), 'l': (116, 105, 140), 'h': (160, 148, 186), 'b': (110, 72, 34),
        'n': (160, 112, 48), 'g': (232, 186, 104), 'i': (168, 152, 138), 'j': (206, 194, 176), 'w': (234, 226, 208),
        'o': (236, 158, 44), 'y': (255, 192, 74), 'z': (255, 246, 214), 'e': (55, 55, 55),
        'r': (158, 82, 52), 'c': (200, 112, 72), 'C': (238, 162, 116), 'f': (222, 78, 22), 'F': (255, 122, 36), 'E': (255, 172, 74), 'W': (255, 234, 176),
        's': (42, 72, 120), 'S': (62, 104, 160), 'T': (104, 152, 204), 'u': (90, 150, 255), 'U': (130, 195, 255), 'V': (240, 250, 255),
        'p': (66, 40, 42), 'P': (104, 70, 62),
        'a': (110, 178, 205), 'A': (170, 222, 238), 'I': (232, 250, 255), 'q': (44, 62, 70), 'Q': (70, 96, 104), 'R': (102, 132, 138),
        't': (98, 150, 30), 'G': (156, 204, 50), 'Y': (226, 250, 140), 'K': (40, 46, 34), 'L': (62, 70, 48), 'M': (88, 98, 66),
        '1': (66, 16, 26), '2': (106, 26, 34), '3': (150, 42, 42), '4': (214, 92, 70),
        'v': (128, 74, 190), 'X': (181, 123, 238), 'Z': (238, 214, 255), 'D': (50, 32, 78), 'H': (78, 50, 116), 'J': (110, 76, 156)}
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


def icons(all_rows):
    for name, rows in all_rows.items():
        image = Image.new('RGBA', (16, 16))
        assert len(rows) == 16, name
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
    paladin_wings()
    paladin_halo()
    icons(ICONS)
    pane()
    import armor_sets
    armor_sets.write()
