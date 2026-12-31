#!/usr/bin/env python3
"""Writes the GeckoLib models, textures and animations of the magitek guns, and the item icons that go with them.

Run from the repository's root: python3 tools/gun_models.py (needs Pillow)

Space is as in Scorched Guns' own models: the barrel points to -z at y = -4, the right hand holds the grip near z = 6.
"""
import json
import math
import random
from pathlib import Path

from PIL import Image

ASSETS = Path('src/main/resources/assets')
PX = 2  # texture pixels per unit
SIZE = 128

# Dark to light.
MATERIALS = {
    'iron': [(34, 28, 44), (58, 50, 72), (84, 75, 102), (116, 105, 140)],
    'dark': [(22, 18, 30), (34, 28, 44), (46, 39, 58), (58, 50, 72)],
    'brass': [(110, 72, 34), (160, 112, 48), (196, 146, 66), (232, 186, 104)],
    'leather': [(44, 26, 30), (66, 40, 42), (84, 54, 52), (104, 70, 62)],
    'violet': [(150, 80, 230), (190, 110, 255), (214, 165, 255), (244, 226, 255)],
    'teal': [(30, 160, 160), (60, 205, 195), (130, 235, 220), (226, 255, 248)],
    'blue': [(90, 150, 255), (130, 195, 255), (180, 225, 255), (240, 250, 255)],
}
GLOWING = ('violet', 'teal', 'blue')


class Gun:
    size = SIZE
    noise = 0.12

    def __init__(self, name):
        self.name = name
        self.random = random.Random(name)
        self.bones = [{'name': 'gun_body', 'pivot': [0, -5.75, 0], 'cubes': []}]
        self.image = Image.new('RGBA', (self.size, self.size))
        self.x = self.y = 2  # The corner stays empty for the arms, which are drawn as the player's own.
        self.row = 0
        self.animations = {}
        for side, x, y in (('left', 6, -2.7432), ('right', -6, -4.7432)):
            self.bone(side + '_arm', [x, y, 6])['cubes'].append({'origin': [x - 1.25, -8.5432, 4.75], 'size': [2.5, 10, 2.5], 'uv': {
                f: {'uv': [0, 0], 'uv_size': [0.5, 0.5]} for f in ('north', 'east', 'south', 'west', 'up', 'down')}})

    def bone(self, name, pivot, parent='gun_body'):
        bone = {'name': name, 'parent': parent, 'pivot': pivot, 'cubes': []}
        self.bones.append(bone)
        return bone

    def place(self, w, h):
        if self.x + w > self.size:
            self.x, self.y, self.row = 0, self.y + self.row, 0
        assert self.y + h <= self.size, self.name + ': texture is full'
        spot = self.x, self.y
        self.x += w
        self.row = max(self.row, h)
        return spot

    def face(self, w, h, material, light):
        """One side of a cube: lit edge on top, shaded edge below, and a little noise."""
        w, h = max(1, round(w * PX)), max(1, round(h * PX))
        x, y = self.place(w, h)
        colors = MATERIALS[material]
        for i in range(w):
            for j in range(h):
                if material in GLOWING:
                    shade = 1 + (self.random.random() < 0.3) + ((i + j) % 7 == 0)
                else:
                    shade = light
                    if min(w, h) > 2:
                        if j == 0 or i == 0: shade += 1
                        elif j == h - 1 or i == w - 1: shade -= 1
                        elif material == 'leather' and (i + j) % 3 == 0: shade -= 1
                    if self.random.random() < self.noise: shade += self.random.choice((-1, 1))
                self.image.putpixel((x + i, y + j), colors[max(0, min(3, shade))] + (255,))
        return {'uv': [x, y], 'uv_size': [w, h]}

    def cube(self, bone, x, y, z, w, h, d, material, turn=None, pivot=None):
        cube = {'origin': [round(v, 3) for v in (x, y, z)], 'size': [w, h, d]}
        if turn:
            cube['pivot'] = pivot or [x + w / 2, y + h / 2, z + d / 2]
            cube['rotation'] = turn
        cube['uv'] = {'north': self.face(w, h, material, 1), 'south': self.face(w, h, material, 1), 'east': self.face(d, h, material, 1),
                      'west': self.face(d, h, material, 1), 'up': self.face(w, d, material, 2), 'down': self.face(w, d, material, 0)}
        bone['cubes'].append(cube)

    def mid(self, bone, y, z, w, h, d, material, **more):
        """A cube centered from left to right."""
        self.cube(bone, -w / 2, y, z, w, h, d, material, **more)

    def pair(self, bone, x, y, z, w, h, d, material):
        """The same cube on both sides."""
        self.cube(bone, x, y, z, w, h, d, material)
        self.cube(bone, -x - w, y, z, w, h, d, material)

    def rod(self, bone, y, z, width, d, material, x=0):
        """Eight-sided: two boxes, one turned by 45 degrees. "y" is the axis."""
        side = width * 0.924
        for turn in (None, [0, 0, 45]):
            self.cube(bone, x - side / 2, y - side / 2, z, side, side, d, material, turn, [x, y, z])
            d -= 0.02  # So that the ends don't flicker.

    def ring(self, bone, y, z, inner, thick, d, material):
        """A square frame around the axis at height "y"."""
        half = inner / 2
        self.mid(bone, y + half, z, inner + 2 * thick, thick, d, material)
        self.mid(bone, y - half - thick, z, inner + 2 * thick, thick, d, material)
        self.pair(bone, half, y - half, z, thick, inner, d, material)

    def animate(self, name, length, bones, sounds=None, loop=False, effects=None):
        out = {}
        if loop: out['loop'] = True
        if length: out['animation_length'] = length
        out['bones'] = {}
        for bone, channels in ({**REST[self.name], **bones}).items():
            channels = {**REST[self.name].get(bone, {}), **channels}
            out['bones'][bone] = {c: ({f'{t:.4f}'.rstrip('0').ljust(3, '0'): {'post': v, 'lerp_mode': 'catmullrom'} for t, v in keys.items()} if isinstance(keys, dict) else keys)
                                  for c, keys in channels.items()}
        if sounds: out['sound_effects'] = {str(t): {'effect': s} for t, s in sounds.items()}
        if effects: out['particle_effects'] = {str(t): {'effect': s} for t, s in effects.items()}
        self.animations[name] = out

    def save(self):
        base = ASSETS / 'scguns'
        files = {
            f'geo/item/gun/scorched_skills/{self.name}.geo.json': {'format_version': '1.12.0', 'minecraft:geometry': [{'description': {
                'identifier': 'geometry.' + self.name, 'texture_width': SIZE, 'texture_height': SIZE, 'visible_bounds_width': 4, 'visible_bounds_height': 4,
                'visible_bounds_offset': [0, 0, 0]}, 'bones': self.bones}]},
            f'animations/item/scorched_skills/{self.name}.animation.json': {'format_version': '1.8.0', 'animations': self.animations},
        }
        for path, content in files.items():
            (base / path).parent.mkdir(parents=True, exist_ok=True)
            (base / path).write_text(json.dumps(content, separators=(',', ':')) + '\n')
        texture = base / f'textures/animated/gun/scorched_skills/{self.name}.png'
        texture.parent.mkdir(parents=True, exist_ok=True)
        self.image.save(texture)


# How the arms hold each gun while nothing else happens. Rotation and position are relative to the arm's own bone.
RIGHT = {'rotation': [90, 0, -180], 'position': [5.75, -2.2, 6]}
LEFT_TURN = [73.95, -26.2, -129.7]
HIDDEN = {'rotation': LEFT_TURN, 'position': [-3.9, -6.5, -2.8], 'scale': [0, 0, 0]}
REST = {
    'vesper': {'right_arm': {'rotation': [90, 0, -180], 'position': [5.95, -2.95, 6]}, 'left_arm': HIDDEN},
    'covenant': {'right_arm': RIGHT, 'left_arm': {'rotation': LEFT_TURN, 'position': [-3.2, -5.4, -2.6]}},
    'reliquary': {'right_arm': RIGHT, 'left_arm': {'rotation': LEFT_TURN, 'position': [-3.0, -6.4, -3.2]}},
}
OUT_OF_VIEW = [7, -9, 5]


def vesper():
    g = Gun('vesper')
    body = g.bones[0]
    g.mid(body, -3.1, -2.4, 1.2, 0.5, 7.0, 'iron')                 # top strap
    g.mid(body, -6.1, -2.4, 1.2, 0.5, 6.6, 'iron')
    g.mid(body, -6.0, 2.7, 1.7, 3.2, 2.0, 'iron')                  # behind the cylinder
    g.mid(body, -5.9, -2.7, 1.7, 3.1, 0.8, 'iron')
    g.mid(body, -5.2, 3.1, 1.9, 1.3, 1.1, 'brass')
    barrel = g.bone('barrel', [0, -4, -2.7])
    g.rod(barrel, -4, -10.6, 1.35, 8, 'iron')
    g.rod(barrel, -4, -11.2, 1.8, 0.9, 'brass')
    g.rod(barrel, -4, -11.22, 0.7, 0.3, 'dark')
    g.mid(barrel, -3.35, -10.4, 0.6, 0.45, 7.8, 'iron')            # rib and front sight
    g.mid(barrel, -2.95, -10.2, 0.25, 0.6, 0.8, 'brass')
    for z in (-9.6, -7.4, -5.2, -3.2): g.mid(barrel, -6.0, z, 1.25, 1.5, 0.45, 'brass')
    g.mid(g.bone('glow', [0, -5.3, -6], 'barrel'), -5.75, -9.4, 0.75, 0.75, 6.6, 'violet')
    cylinder = g.bone('cylinder', [0, -4.5, 0.4])
    g.rod(cylinder, -4.5, -1.85, 2.55, 0.9, 'iron')
    g.rod(cylinder, -4.5, 1.75, 2.55, 0.9, 'iron')
    g.rod(cylinder, -4.5, 0.15, 2.6, 0.5, 'brass')
    g.rod(g.bone('glow_2', [0, -4.5, 0.4], 'cylinder'), -4.5, -1.0, 2.25, 2.8, 'violet')
    g.pair(body, 0.2, -2.65, 3.6, 0.25, 0.5, 0.6, 'iron')          # rear sight
    hammer = g.bone('hammer', [0, -4, 4.6])
    g.mid(hammer, -4.6, 4.6, 0.5, 1.5, 0.6, 'brass', turn=[25, 0, 0])
    grip = {'turn': [24, 0, 0], 'pivot': [0, -5.6, 4.2]}
    g.mid(body, -9.4, 3.0, 1.35, 4.2, 2.0, 'leather', **grip)
    g.mid(body, -9.8, 2.8, 1.55, 0.6, 2.4, 'brass', **grip)
    g.mid(body, -7.4, 0.0, 0.45, 0.35, 3.2, 'brass')               # trigger guard
    g.mid(body, -7.3, -0.2, 0.45, 1.4, 0.35, 'brass')
    g.mid(body, -7.0, 1.6, 0.3, 1.0, 0.35, 'dark')

    turned = lambda t: {'cylinder': {'rotation': t}}
    g.animate('idle', None, {}, loop=True)
    for name, k in (('shoot', 1), ('aim_shoot', 0.45)):
        g.animate(name, 0.45, {
            'gun_body': {'rotation': {0: [-15 * k, 0, 0.9 * k], 0.08: [-9 * k, 0, 0], 0.2: [5 * k, 0, 0], 0.35: [0, 0, 0], 0.45: [0, 0, 0]},
                         'position': {0: [0, 1.6 * k, 2.0 * k], 0.1: [0, 0.5 * k, 1.2 * k], 0.25: [0, -0.4 * k, 0], 0.45: [0, 0, 0]}},
            'hammer': {'rotation': {0: [-40, 0, 0], 0.2: [-40, 0, 0], 0.35: [0, 0, 0], 0.45: [0, 0, 0]}},
            **turned({0: [0, 0, 0], 0.1: [0, 0, 0], 0.35: [0, 0, 45], 0.45: [0, 0, 45]})}, loop=True)
    g.animate('draw', 0.6, {'gun_body': {'rotation': {0: [25, 0, 0], 0.4: [-5, 0, 0], 0.6: [0, 0, 0]}, 'position': {0: [0, -8, 0], 0.4: [0, 0.4, 0], 0.6: [0, 0, 0]}},
                            **turned({0: [0, 0, 0], 0.5: [0, 0, 360], 0.6: [0, 0, 360]})})
    tilt, at = [-16, -6, 28], [-0.8, 0.6, 0.6]
    palm, palm_turn = [-1.7, -4.6, 1.8], [64, -16, -112]
    g.animate('reload_start', 0.5, {
        'gun_body': {'rotation': {0: [0, 0, 0], 0.4: tilt, 0.5: tilt}, 'position': {0: [0, 0, 0], 0.4: at, 0.5: at}},
        'left_arm': {'rotation': {0: palm_turn, 0.5: palm_turn}, 'position': {0: OUT_OF_VIEW, 0.45: palm, 0.5: palm}, 'scale': [1, 1, 1]}}, {0.1: 'gun_rustle', 0.35: 'rack'})
    # The hand stays over the cylinder while it turns and drinks mana.
    g.animate('reload_loop', 0.6, {
        'gun_body': {'rotation': {0: tilt, 0.25: [-14, -6, 31], 0.6: tilt}, 'position': {0: at, 0.6: at}},
        'left_arm': {'rotation': {0: palm_turn, 0.3: [66, -13, -108], 0.6: palm_turn}, 'position': {0: palm, 0.3: [-1.9, -4.3, 1.4], 0.6: palm}, 'scale': [1, 1, 1]},
        'glow': {'scale': {0: [1, 1, 1], 0.3: [1.6, 1.6, 1.02], 0.6: [1, 1, 1]}},
        **turned({0: [0, 0, 0], 0.15: [0, 0, 0], 0.45: [0, 0, 45], 0.6: [0, 0, 45]})}, {0.3: 'reload_mag_in'}, loop=True, effects={0.45: 'loaded'})
    g.animate('reload_stop', 0.6, {
        'gun_body': {'rotation': {0: tilt, 0.35: [-6, 0, -4], 0.6: [0, 0, 0]}, 'position': {0: at, 0.35: [0, 0.4, 0.4], 0.6: [0, 0, 0]}},
        'left_arm': {'rotation': {0: palm_turn, 0.6: palm_turn}, 'position': {0: palm, 0.3: OUT_OF_VIEW, 0.6: OUT_OF_VIEW}, 'scale': {0: [1, 1, 1], 0.4: [1, 1, 1], 0.6: [0, 0, 0]}},
        **turned({0: [0, 0, 0], 0.45: [0, 0, 720], 0.6: [0, 0, 720]})}, {0.05: 'reload_end', 0.4: 'bolt'})
    g.animate('inspect', 3.0, {
        'gun_body': {'rotation': {0: [0, 0, 0], 0.5: [-20, 35, 25], 1.4: [-18, 38, 22], 1.9: [-14, -30, -30], 2.6: [-12, -28, -32], 3.0: [0, 0, 0]},
                     'position': {0: [0, 0, 0], 0.5: [1.5, 1.4, 0], 1.4: [1.5, 1.3, 0], 1.9: [-1, 1.2, 0], 2.6: [-1, 1.2, 0], 3.0: [0, 0, 0]}},
        **turned({0: [0, 0, 0], 0.6: [0, 0, 0], 1.6: [0, 0, 1080], 3.0: [0, 0, 1080]})}, {0.4: 'gun_rustle', 0.7: 'rack', 1.6: 'bolt_release', 2.7: 'gun_rustle'})
    g.save()


def covenant():
    g = Gun('covenant')
    body = g.bones[0]
    g.mid(body, -5.9, 1.0, 1.7, 3.1, 5.6, 'iron')                  # receiver
    g.mid(body, -5.4, 1.7, 1.9, 2.0, 4.0, 'brass')
    g.mid(body, -2.95, 1.2, 1.1, 0.35, 3.0, 'iron')
    g.mid(g.bone('glow_2', [0, -4.4, 3.6]), -4.75, 2.3, 2.0, 0.7, 2.8, 'teal')
    g.pair(body, 0.92, -4.9, 3.5, 0.13, 1.0, 0.4, 'brass')          # bars over the window
    barrel = g.bone('barrel', [0, -4, 1])
    g.rod(barrel, -4, -14, 1.15, 15.2, 'iron')
    g.rod(barrel, -4, -14.6, 1.6, 1.3, 'brass')
    g.rod(barrel, -4, -14.62, 0.6, 0.3, 'dark')
    for z in (-12.6, -10.4, -8.2): g.mid(barrel, -5.9, z, 1.25, 1.75, 0.45, 'brass')
    g.mid(g.bone('glow', [0, -5.3, -6], 'barrel'), -5.7, -12.8, 0.75, 0.75, 14, 'teal')
    g.mid(barrel, -6.1, -7.4, 1.75, 1.75, 7.2, 'leather')          # forend
    g.mid(barrel, -6.2, -0.4, 1.9, 2.0, 0.6, 'brass')
    g.mid(barrel, -3.45, -13.2, 0.25, 0.9, 0.6, 'brass')           # sights
    g.pair(body, 0.2, -2.65, 1.5, 0.22, 0.45, 0.6, 'iron')
    stock = {'turn': [-20, 0, 0], 'pivot': [0, -4.6, 6.2]}
    g.mid(body, -5.8, 6.0, 1.4, 2.0, 2.4, 'leather', **stock)
    g.mid(body, -6.5, 7.8, 1.5, 2.8, 2.6, 'leather', **stock)
    g.mid(body, -6.7, 10.4, 1.7, 3.1, 0.5, 'brass', **stock)
    lever = g.bone('lever', [0, -5.8, 2.6])
    g.mid(lever, -7.7, 2.4, 0.4, 2.0, 0.4, 'brass')
    g.mid(lever, -7.9, 2.4, 0.4, 0.4, 4.6, 'brass')
    g.mid(lever, -7.7, 6.6, 0.4, 1.6, 0.4, 'brass')
    g.mid(body, -6.8, 3.6, 0.3, 1.0, 0.35, 'dark')
    bolt = g.bone('bolt', [0, -3, 4])
    g.mid(bolt, -3.0, 4.3, 0.9, 0.5, 2.0, 'iron')
    hammer = g.bone('hammer', [0, -3.6, 6.2])
    g.mid(hammer, -4.2, 6.2, 0.45, 1.3, 0.5, 'brass', turn=[20, 0, 0])

    def cycle(start, k):
        """Works the lever: down and up again from this time on."""
        a, b, c, d = start, start + 0.14, start + 0.2, start + 0.34
        return {'lever': {'rotation': {0: [0, 0, 0], a: [0, 0, 0], b: [-62, 0, 0], c: [-62, 0, 0], d: [0, 0, 0]}},
                'bolt': {'position': {0: [0, 0, 0], a: [0, 0, 0], b: [0, 0, 1.8], c: [0, 0, 1.8], d: [0, 0, 0]}},
                'right_arm': {'position': {0: RIGHT['position'], a: RIGHT['position'], b: [5.6, -3.5, 3.6], c: [5.6, -3.5, 3.6], d: RIGHT['position']}},
                'hammer': {'rotation': {0: [-45, 0, 0], a: [-45, 0, 0], b: [0, 0, 0], d: [0, 0, 0]}}}

    g.animate('idle', None, {}, loop=True)
    for name, k in (('shoot', 1), ('aim_shoot', 0.35)):
        g.animate(name, 0.65, {
            **cycle(0.22, k),
            'gun_body': {'rotation': {0: [-5 * k, 0.5, 1.5 * k], 0.12: [-3 * k, 0, 6 * k], 0.3: [-7 * k, 1.5 * k, 22 * k], 0.42: [-6 * k, 1.5 * k, 22 * k], 0.65: [0, 0, 0]},
                         'position': {0: [0, 0.2 * k, 2.3 * k], 0.12: [0, 0, 1.0 * k], 0.3: [-0.2 * k, -0.2 * k, 1.2 * k], 0.65: [0, 0, 0]}}}, {0.24: 'lever'}, loop=True)
    g.animate('draw', 0.6, {'gun_body': {'rotation': {0: [22, 0, 12], 0.4: [-4, 0, 0], 0.6: [0, 0, 0]}, 'position': {0: [0, -9, 0], 0.4: [0, 0.4, 0], 0.6: [0, 0, 0]}}})
    rest, rest_turn = REST['covenant']['left_arm']['position'], LEFT_TURN
    tilt, at = [-9, 6, 28], [-1.1, 0.7, 0.2]
    palm, palm_turn = [-1.6, -4.1, 1.8], [64, -16, -104]
    g.animate('reload_start', 0.45, {
        'gun_body': {'rotation': {0: [0, 0, 0], 0.4: tilt, 0.45: tilt}, 'position': {0: [0, 0, 0], 0.4: at, 0.45: at}},
        'left_arm': {'rotation': {0: rest_turn, 0.4: palm_turn, 0.45: palm_turn}, 'position': {0: rest, 0.2: [-0.5, -8, 0], 0.4: palm, 0.45: palm}}}, {0.1: 'gun_rustle'})
    g.animate('reload_loop', 0.55, {
        'gun_body': {'rotation': {0: tilt, 0.25: [-11, 5, 25], 0.55: tilt}, 'position': {0: at, 0.25: [-1.3, 0.6, -0.4], 0.55: at}},
        'left_arm': {'rotation': {0: palm_turn, 0.55: palm_turn}, 'position': {0: palm, 0.25: [-2.0, -3.7, 1.4], 0.55: palm}},
        'glow': {'scale': {0: [1, 1, 1], 0.28: [1.5, 1.5, 1], 0.55: [1, 1, 1]}},
        'glow_2': {'scale': {0: [1, 1, 1], 0.28: [1.04, 1.7, 1.15], 0.55: [1, 1, 1]}}}, {0.25: 'reload_mag_in'}, loop=True, effects={0.42: 'loaded'})
    work = cycle(0.25, 1)
    work['hammer'] = {}
    g.animate('reload_stop', 0.7, {
        **work,
        'gun_body': {'rotation': {0: tilt, 0.3: [-7, 1.5, 20], 0.45: [-6, 1.5, 20], 0.7: [0, 0, 0]}, 'position': {0: at, 0.3: [-0.3, 0, 0.8], 0.7: [0, 0, 0]}},
        'left_arm': {'rotation': {0: palm_turn, 0.3: rest_turn, 0.7: rest_turn}, 'position': {0: palm, 0.3: rest, 0.7: rest}}}, {0.27: 'lever'})
    g.animate('inspect', 3.0, {
        **{b: c for b, c in cycle(1.8, 1).items() if b != 'hammer'},
        'gun_body': {'rotation': {0: [0, 0, 0], 0.5: [-14, 32, 20], 1.4: [-13, 34, 18], 1.8: [-8, 2, 24], 2.3: [-8, 2, 24], 3.0: [0, 0, 0]},
                     'position': {0: [0, 0, 0], 0.5: [1.5, 1, 0], 1.4: [1.5, 1, 0], 1.8: [0, 0.4, 0.8], 2.3: [0, 0.4, 0.8], 3.0: [0, 0, 0]}}}, {0.4: 'gun_rustle', 1.82: 'lever'})
    g.save()


def reliquary():
    g = Gun('reliquary')
    body = g.bones[0]
    g.mid(body, -6.3, -1.0, 2.8, 3.7, 6.6, 'iron')
    g.mid(body, -6.5, -1.3, 3.2, 4.1, 0.8, 'brass')
    g.mid(body, -6.4, 5.2, 3.0, 3.9, 0.6, 'brass')
    g.mid(body, -2.8, 0.2, 1.4, 0.5, 4.2, 'dark')
    g.pair(body, 1.35, -5.4, 0.7, 0.25, 1.9, 3.4, 'brass')          # frame of the side windows
    g.mid(g.bone('glow_2', [0, -4.4, 2.4]), -5.0, 1.1, 3.3, 1.1, 2.6, 'blue')
    barrel = g.bone('barrel', [0, -4.4, -1])
    for y in (-3.3, -5.95):
        g.pair(barrel, 0.95, y, -10.8, 0.45, 0.45, 9.8, 'iron')    # four rails
    for i, z in enumerate((-9.2, -6.6, -4.0)):
        coil = g.bone(f'coil_{i + 1}', [0, -4.4, z + 0.4], 'barrel')
        g.ring(coil, -4.4, z, 2.6, 0.45, 0.8, 'brass')
    g.ring(barrel, -4.4, -11.6, 2.4, 0.7, 1.0, 'brass')
    g.pair(barrel, 1.2, -4.75, -13.0, 0.5, 0.7, 1.6, 'iron')       # prongs
    g.mid(barrel, -2.9, -13.0, 0.7, 0.5, 1.6, 'iron')
    g.mid(barrel, -6.4, -13.0, 0.7, 0.5, 1.6, 'iron')
    core = g.bone('glow', [0, -4.4, -6], 'barrel')
    g.rod(core, -4.4, -10.8, 1.1, 10, 'blue')
    g.rod(core, -4.4, -11.4, 1.9, 0.4, 'blue')
    g.mid(barrel, -8.6, -5.4, 1.2, 2.4, 1.3, 'leather')            # front grip
    g.mid(barrel, -6.5, -6.4, 1.6, 0.5, 3.2, 'iron')
    cell = g.bone('cell', [0, -7.4, 1.6])
    g.rod(cell, -7.5, -0.5, 1.9, 0.7, 'brass')
    g.rod(cell, -7.5, 2.9, 1.9, 0.7, 'brass')
    g.pair(cell, 0.75, -7.7, 0.1, 0.25, 0.4, 2.9, 'iron')
    g.rod(g.bone('glow_3', [0, -7.5, 1.6], 'cell'), -7.5, 0.15, 1.45, 2.8, 'blue')
    grip = {'turn': [20, 0, 0], 'pivot': [0, -6.2, 5.6]}
    g.mid(body, -9.6, 4.8, 1.3, 3.7, 1.7, 'leather', **grip)
    g.mid(body, -9.9, 4.6, 1.5, 0.5, 2.1, 'brass', **grip)
    g.mid(body, -5.6, 5.8, 1.3, 1.6, 4.0, 'iron')
    g.mid(body, -6.9, 9.4, 1.5, 3.6, 0.9, 'leather')
    g.mid(body, -2.4, -0.6, 0.25, 0.7, 0.5, 'brass')               # sights
    g.pair(body, 0.25, -2.4, 3.8, 0.25, 0.6, 0.5, 'brass')

    g.animate('idle', None, {}, loop=True)
    pulse = {f'coil_{i + 1}': {'scale': {0: [1.12, 1.12, 1], 0.08 + 0.06 * i: [1.0, 1.0, 1], 0.5: [1, 1, 1]}} for i in range(3)}
    for name, k in (('shoot', 1), ('aim_shoot', 0.45)):
        g.animate(name, 0.5, {
            **pulse,
            'gun_body': {'rotation': {0: [-9 * k, 0, -2 * k], 0.12: [-6 * k, 0, -1 * k], 0.32: [2 * k, 0, 0], 0.5: [0, 0, 0]},
                         'position': {0: [0, 0.5 * k, 3.4 * k], 0.12: [0, 0.2 * k, 2.4 * k], 0.32: [0, 0, 0.2 * k], 0.5: [0, 0, 0]}},
            'glow': {'scale': {0: [0.3, 0.3, 1], 0.25: [0.7, 0.7, 1], 0.5: [1, 1, 1]}}}, loop=True)
    g.animate('draw', 0.65, {'gun_body': {'rotation': {0: [22, 0, -10], 0.45: [-3, 0, 0], 0.65: [0, 0, 0]}, 'position': {0: [0, -9, 0], 0.45: [0, 0.3, 0], 0.65: [0, 0, 0]}}})
    rest = REST['reliquary']['left_arm']['position']
    up, up_at = [-24, -8, -9], [0.4, 1.6, 0.6]
    under, under_turn = [-1.6, -7.6, 2.4], [80, -20, -128]
    # The empty cell comes down, fills with light in the hand and goes back in.
    g.animate('reload', 2.5, {
        'gun_body': {'rotation': {0: [0, 0, 0], 0.4: up, 1.7: up, 1.85: [-27, -6, -5], 2.1: [-8, 0, 4], 2.5: [0, 0, 0]},
                     'position': {0: [0, 0, 0], 0.4: up_at, 1.7: up_at, 1.85: [0.3, 2.1, 0.6], 2.1: [0, 0.4, 0], 2.5: [0, 0, 0]}},
        'left_arm': {'rotation': {0: LEFT_TURN, 0.5: under_turn, 1.8: under_turn, 2.3: LEFT_TURN, 2.5: LEFT_TURN},
                     'position': {0: rest, 0.25: [-1.5, -9.5, -1], 0.5: under, 0.8: [-1.2, -11.6, 2.6], 1.5: [-1.2, -11.6, 2.6], 1.75: under, 2.3: rest, 2.5: rest}},
        'cell': {'position': {0: [0, 0, 0], 0.5: [0, 0, 0], 0.8: [0.4, -4, 0.2], 1.5: [0.4, -4, 0.2], 1.75: [0, 0, 0], 2.5: [0, 0, 0]},
                 'rotation': {0: [0, 0, 0], 0.5: [0, 0, 0], 0.8: [0, 0, 0], 1.5: [0, 0, 360], 2.5: [0, 0, 360]}},
        'glow_3': {'scale': {0: [1, 1, 1], 0.6: [0.2, 0.2, 1], 0.85: [0.2, 0.2, 1], 1.45: [1.15, 1.15, 1], 1.7: [1, 1, 1], 2.5: [1, 1, 1]}},
        'glow': {'scale': {0: [1, 1, 1], 0.55: [0.3, 0.3, 1], 1.75: [0.3, 0.3, 1], 2.1: [1.1, 1.1, 1], 2.5: [1, 1, 1]}}},
        {0.05: 'reload_end', 0.55: 'reload_mag_out', 1.7: 'reload_mag_in', 2.05: 'rack'}, effects={2.15: 'loaded'})
    g.animate('inspect', 3.2, {
        'gun_body': {'rotation': {0: [0, 0, 0], 0.5: [-14, 34, 16], 1.5: [-12, 36, 14], 2.0: [-10, -22, -24], 2.7: [-9, -20, -25], 3.2: [0, 0, 0]},
                     'position': {0: [0, 0, 0], 0.5: [1.6, 1, 0], 1.5: [1.6, 1, 0], 2.0: [-0.8, 1, 0], 2.7: [-0.8, 1, 0], 3.2: [0, 0, 0]}}}, {0.4: 'gun_rustle', 2.0: 'gun_rustle', 2.9: 'bolt'})
    g.save()


def icons():
    """The mana charge, which the ammo counter shows, and the core for the ExoSuit."""
    out = ASSETS / 'scorched_skills/textures/item'
    keys = {'.': None, 'k': (34, 28, 44), 'd': (58, 50, 72), 'm': (84, 75, 102), 'l': (116, 105, 140), 'h': (160, 148, 186), 'b': (110, 72, 34),
            'n': (160, 112, 48), 'g': (232, 186, 104), 'v': (130, 60, 210), 'p': (190, 110, 255), 'q': (214, 165, 255), 'w': (244, 226, 255)}
    drawings = {
        'mana_charge': ['................', '.......p........', '.......p........', '......vpp.......', '......vqp.......', '.....vpqpp......', '.....vpwqp......', '....vpqwqpp.....',
                        '....vpqwwqp.....', '...vppqwwqpp....', '...vppqwwqpp....', '...vppqqqqpp....', '....vppqqpp.....', '.....vvppv......', '................', '................'],
        'soul_exo_suit_core': ['................', '....kmmmmmmk....', '...kmlhhhllmk...', '...kdmmmmmmdk...', '....bngggnnb....', '.....kvppvk.....', '....nvpqqpvn....', '....gpqwwqpg....',
                               '....gpqwwqpn....', '....nvpqqpvb....', '.....kvppvk.....', '....bngggnnb....', '...kmlhhhllmk...', '...kdmmmmmmdk...', '....kddddddk....', '................'],
    }
    for name, rows in drawings.items():
        image = Image.new('RGBA', (16, 16))
        for y, row in enumerate(rows):
            for x, key in enumerate(row):
                if keys[key]: image.putpixel((x, y), keys[key] + (255,))
        image.save(out / f'{name}.png')


def flashes():
    """Muzzle flashes: Scorched Guns takes the left half, and the right one for enchanted guns."""
    out = ASSETS / 'scguns/textures/effect/scorched_skills'
    out.mkdir(parents=True, exist_ok=True)
    for color in GLOWING:
        image = Image.new('RGBA', (64, 32))
        dark, mid, light, white = MATERIALS[color]
        for half, grow in ((0, 1.0), (32, 1.12)):
            for x in range(32):
                for y in range(32):
                    dx, dy = x - 15.5, y - 15.5
                    angle, away = math.atan2(dy, dx), math.hypot(dx, dy)
                    # Four long rays with short ones between them.
                    reach = grow * (4.5 + 9.5 * abs(math.cos(2 * angle)) ** 6 + 4.5 * abs(math.sin(2 * angle)) ** 8)
                    near = away / reach
                    if near < 1: image.putpixel((half + x, y), (white if near < 0.5 else light if near < 0.7 else mid if near < 0.87 else dark) + (255,))
        image.save(out / f'soul_flash_{color}.png')


if __name__ == '__main__':
    vesper()
    covenant()
    reliquary()
    icons()
    flashes()
