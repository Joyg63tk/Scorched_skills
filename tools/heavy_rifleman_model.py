"""Writes the undead heavy rifleman: GeckoLib geometry, texture, glowmask and animations.

    python3 tools/heavy_rifleman_model.py [output folder]

Space used here: x = the mob's right, y = up, -z = where it faces, 16 units to a block. That is the
space GeckoLib renders in. Bedrock files mirror x, so the export flips x and the x/y rotations.
Poses are solved here (feet and hands by inverse kinematics) and written as plain keyframes.
"""
import json
import math
import os
import sys

import numpy as np
from PIL import Image

NAME = "heavy_rifleman"
DENSITY = 2          # texture pixels per model unit, as on the armor sets
TEX_W, TEX_H = 512, 256
rad, deg = math.radians, math.degrees


# ---------------------------------------------------------------- bones and cubes

BONES = {}   # name -> (parent, pivot)
CUBES = []


def bone(name, parent, pivot):
    BONES[name] = (parent, np.array(pivot, float))


def cube(b, mat, a, c, rot=None, pivot=None, inflate=0.0, **opts):
    a, c = np.array(a, float), np.array(c, float)
    lo, hi = np.minimum(a, c), np.maximum(a, c)
    if rot is not None and pivot is None:
        pivot = (lo + hi) / 2
    CUBES.append(dict(bone=b, mat=mat, lo=lo, hi=hi, rot=rot, pivot=pivot, inflate=inflate, opts=opts))


def box(b, mat, center, size, rot=None, **opts):
    center, size = np.array(center, float), np.array(size, float)
    cube(b, mat, center - size / 2, center + size / 2, rot, **opts)


SHOULDER = np.array([9.4, 53.5, 0.4])
ELBOW_Y, WRIST_Y = 38.5, 24.5
HIP = np.array([3.9, 34.0, 0.0])
KNEE_Y, ANKLE_Y = 18.5, 3.2
GUN = np.array([0.9, 56.3, 6.8])     # the point of the rifle that rests on the back
MAG = GUN + (-6.6, 5.9, 0)           # middle of the magazine in the rifle
SPARE = np.array([-3.6, 33.0, 7.6])  # middle of the spare magazine in its pocket


def build():
    bone("root", None, (0, 0, 0))
    bone("hips", "root", (0, 35, 0))
    bone("waist", "hips", (0, 37, 0.5))
    bone("chest", "waist", (0, 43.5, 0.8))
    bone("neck", "chest", (0, 54.5, 0.3))
    bone("head", "neck", (0, 58, -0.4))
    bone("jaw", "head", (0, 59.2, 0.4))
    bone("veil", "head", (0, 62, 3.9))
    bone("veil_tip", "veil", (0, 56.5, 4.6))

    torso()
    head()
    for s, side in ((1, "right"), (-1, "left")):
        arm(s, side)
        leg(s, side)
    skirt()
    rifle()
    turn_rifle()


def torso():
    # pelvis and the cartridge belt around it
    cube("hips", "cloth", (-5, 30.8, -3.2), (5, 36, 3.3))
    cube("hips", "leather", (-5.5, 35.4, -3.7), (5.5, 36.4, 3.8))
    cube("hips", "bullets", (-5.8, 36.2, -4.0), (5.8, 38.6, 4.1), upright=True)
    cube("hips", "steel", (-1.6, 35.2, -4.7), (1.6, 38.8, -3.9), decal="buckle")
    # starved waist
    cube("waist", "skin", (-3.5, 37, -2.1), (3.5, 41, 2.3), decal="belly")
    cube("waist", "skin", (-4.1, 40.5, -2.5), (4.1, 44.5, 2.7), decal="belly")
    for i in range(4):
        box("waist", "bone", (0, 38.2 + i * 1.8, 2.7), (1.6, 1.1, 1.2))
    # rib cage
    cube("chest", "skin", (-5.2, 43.5, -2.9), (5.2, 47, 3.0), decal="ribs")
    cube("chest", "skin", (-6.3, 46.5, -3.5), (6.3, 52, 3.4), decal="autopsy")
    cube("chest", "skin", (-7.6, 51, -2.9), (7.6, 55, 3.0), decal="collar")
    for s in (1, -1):
        for i in range(4):
            box("chest", "rib", (s * (3.3 - i * 0.1), 44.6 + i * 1.75, -3.35 - min(i, 2) * 0.22),
                (5.0 + i * 0.3, 0.8, 0.9), (0, s * -8, s * (16 - i * 2)))
            box("chest", "rib", (s * (5.5 + min(i, 3) * 0.33), 44.5 + i * 1.75, 0), (0.7, 0.8, 5.0), (s * 0 + 8, 0, 0))
        box("chest", "skin", (s * 4.4, 54.2, -2.6), (7.4, 1.0, 1.2), (0, s * 7, s * 7))       # collarbone
        box("chest", "skin", (s * 4.1, 50.5, 3.5), (4.2, 5.4, 1.1), (0, s * 10, s * 12))      # shoulder blade
        cube("chest", "skin", (s * 1.4, 54, -0.8), (s * 6.2, 56.2, 2.4), (0, 0, s * -17))     # trapezius
    box("chest", "bone", (0, 48.2, -3.9), (1.2, 7.4, 0.7))
    for i in range(6):
        box("chest", "bone", (0, 44.6 + i * 1.95, 3.75), (1.7, 1.2, 1.5), (-14, 0, 0))
    # harness straps, and a padded roll across the shoulders that the rifle lies on
    for s in (1, -1):
        cube("chest", "leather", (s * 4.9, 46.6, -3.95), (s * 6.7, 55.5, -3.2), (0, 0, s * 9), strap=True)
        cube("chest", "leather", (s * 4.6, 55.0, -3.7), (s * 6.8, 56.0, 3.4), (0, 0, s * -9), strap=True)
        cube("chest", "leather", (s * 4.9, 45.6, 3.3), (s * 6.7, 53.4, 4.0), (0, 0, s * 9), strap=True)
    cube("chest", "leather", (-7.4, 51.8, 2.8), (7.4, 54.2, 5.0), strap=True)
    cube("neck", "skin", (-1.8, 53.8, -1.5), (1.8, 59.5, 2.0), decal="neck")
    for s in (1, -1):
        box("neck", "skin", (s * 1.5, 56.4, -1.3), (0.9, 5.2, 0.9), (0, 0, s * -11))
    for i in range(2):
        box("neck", "bone", (0, 55.3 + i * 2, 2.1), (1.5, 1.1, 1.0))


def head():
    cube("head", "bone", (-3.1, 58.6, -3.9), (3.1, 65, 2.8), decal="skull")
    cube("head", "teeth", (-2.2, 58.0, -4.1), (2.2, 59.3, -1.0))
    # the jaw hangs open below the visor
    cube("jaw", "bone", (-2.5, 56.6, -4.3), (2.5, 57.6, -0.8))
    cube("jaw", "teeth", (-2.1, 57.5, -4.1), (2.1, 58.3, -1.2))
    for s in (1, -1):
        cube("jaw", "bone", (s * 1.9, 56.8, -1.9), (s * 2.8, 60.0, 0.9))
    # helmet: a dome, a visor with one slit, a long neck guard
    cube("head", "helm", (-4.0, 62.0, -4.6), (4.0, 66.3, 3.6), decal="dome")
    cube("head", "helm", (-3.3, 66.2, -3.7), (3.3, 67.7, 2.8))
    cube("head", "helm", (-2.1, 67.6, -2.6), (2.1, 68.3, 1.7))
    cube("head", "iron", (-0.5, 64.4, -5.2), (0.5, 68.8, 3.4))                                  # crest
    cube("head", "helm", (-3.7, 58.9, -5.3), (3.7, 64.4, -4.5), (-5, 0, 0), decal="visor")
    cube("head", "helm", (-4.5, 63.7, -6.2), (4.5, 64.6, -3.9), (14, 0, 0))                     # brow
    for s in (1, -1):
        cube("head", "helm", (s * 3.5, 58.5, -4.7), (s * 4.3, 63.2, 1.8), (0, 0, s * 4), decal="cheek")
        box("head", "brass", (s * 4.35, 62.8, -2.9), (0.7, 1.5, 1.5))
    cube("head", "helm", (-4.3, 60.2, 2.1), (4.3, 63.4, 3.2), (-12, 0, 0))
    cube("head", "helm", (-4.7, 58.4, 2.8), (4.7, 60.8, 3.7), (-20, 0, 0))
    # torn burial veil behind the helmet, in front of the rifle's line
    cube("veil", "rag", (-3.9, 55.4, 3.9), (3.9, 61.6, 4.3))
    cube("veil_tip", "rag", (-3.6, 49.6, 4.0), (3.6, 56.0, 4.3), tatter=5)


def arm(s, side):
    sx, sy, sz = SHOULDER * (s, 1, 1)
    u, f, h = f"arm_{side}", f"forearm_{side}", f"hand_{side}"
    bone(u, "chest", (sx, sy, sz))
    bone(f, u, (sx, ELBOW_Y, sz))
    bone(h, f, (sx, WRIST_Y, sz))
    bone(f"fingers_{side}", h, (sx + s * 0.3, WRIST_Y - 3.6, sz))
    bone(f"fingertips_{side}", f"fingers_{side}", (sx + s * 0.3, WRIST_Y - 5.9, sz))
    bone(f"thumb_{side}", h, (sx - s * 0.6, WRIST_Y - 1.4, sz - 1.5))

    box(u, "skin", (sx, sy - 0.4, sz), (4.6, 4.6, 4.6))
    box(u, "skin", (sx, sy - 4.9, sz), (3.9, 6.0, 4.0), decal="stitch" if s < 0 else None)
    box(u, "skin", (sx, sy - 10.6, sz), (3.1, 6.8, 3.2))
    box(f, "skin", (sx, ELBOW_Y, sz), (3.5, 3.0, 3.6))
    box(f, "bone", (sx, ELBOW_Y, sz + 1.8), (1.5, 1.9, 0.9))
    box(f, "wrap", (sx, ELBOW_Y - 4.2, sz), (3.7, 6.4, 3.8))
    box(f, "wrap", (sx, ELBOW_Y - 10.0, sz), (2.9, 6.6, 3.0))
    box(f, "wrap", (sx + s * 0.4, ELBOW_Y - 8.6, sz + 2.6), (1.5, 5.0, 0.2), (18, 0, 0), tatter=3)  # loose end
    box(h, "skin", (sx, WRIST_Y - 1.9, sz), (1.9, 4.0, 3.6))
    for i in range(3):
        z = sz - 1.25 + i * 1.25
        d = (0.0, 0.35, -0.1)[i]
        box(f"fingers_{side}", "skin", (sx + s * 0.3, WRIST_Y - 4.7 - d / 2, z), (1.1, 2.6 + d, 1.0))
        box(f"fingertips_{side}", "claw", (sx + s * 0.3, WRIST_Y - 7.1 - d, z), (0.9, 2.6, 0.8))
    box(f"thumb_{side}", "skin", (sx - s * 0.8, WRIST_Y - 2.9, sz - 2.0), (1.0, 3.6, 1.1), (18, 0, 0))

    if s < 0:   # the barrel side wears the padded shoulder
        cube(u, "leather", (sx + 2.6, sy + 1.2, sz - 3.0), (sx - 2.9, sy + 2.7, sz + 3.0), (0, 0, 6), strap=True)
        cube(u, "plate", (sx - 2.2, sy - 3.4, sz - 3.1), (sx - 3.2, sy + 2.0, sz + 3.1), (0, 0, -7), trim="brass", decal="mark")
        cube(u, "plate", (sx - 2.0, sy - 6.6, sz - 2.6), (sx - 2.9, sy - 2.9, sz + 2.6), (0, 0, -10), trim="brass")
    else:       # the other is bound with a chain and a tag
        cube(u, "iron", (sx - 2.3, sy - 7.4, sz - 2.3), (sx + 2.3, sy - 6.3, sz + 2.3), rivets=True)
        box(u, "brass", (sx, sy - 8.4, sz - 2.35), (1.5, 2.2, 0.4))


def leg(s, side):
    x, y, z = HIP * (s, 1, 1)
    t, c, f = f"leg_{side}", f"shin_{side}", f"foot_{side}"
    bone(t, "hips", (x, y, z))
    bone(c, t, (x, KNEE_Y, z))
    bone(f, c, (x, ANKLE_Y, z))
    bone(f"toes_{side}", f, (x, 0.8, z - 3.6))
    box(t, "cloth", (x, 29.6, z), (5.6, 9.2, 6.2))
    box(t, "cloth", (x, 22.0, z), (4.8, 7.6, 5.3))
    cube(t, "plate", (x - 2.9, 21.6, z - 3.7), (x + 2.9, 30.0, z - 2.8), (2, 0, 0), trim="iron")
    cube(t, "plate", (x + s * 2.5, 20.8, z - 2.9), (x + s * 3.3, 28.0, z + 1.8), trim="iron")
    cube(t, "leather", (x - 2.7, 24.6, z - 3.0), (x + 2.7, 25.9, z + 3.0), strap=True)
    # knee
    box(c, "iron", (x, KNEE_Y + 0.2, z - 2.1), (5.4, 4.8, 2.8), rivets=True)
    box(c, "plate", (x, KNEE_Y + 0.7, z - 3.9), (3.4, 3.8, 1.2), trim="brass", decal="knee")
    box(c, "plate", (x + s * 3.1, KNEE_Y + 0.4, z - 0.5), (0.8, 5.6, 5.0), (0, 0, s * 8), trim="brass")
    box(c, "cloth", (x, KNEE_Y - 0.4, z + 0.5), (4.0, 4.0, 3.9))
    # greave
    cube(c, "plate", (x - 2.7, 9.4, z - 2.9), (x + 2.7, 16.8, z + 2.7), trim="iron", decal="battered")
    cube(c, "plate", (x - 2.2, 2.8, z - 2.3), (x + 2.2, 10.0, z + 2.3), trim="iron", decal="battered")
    cube(c, "iron", (x - 0.5, 4.6, z - 3.4), (x + 0.5, 16.4, z - 2.5), (-3, 0, 0))
    cube(c, "leather", (x - 2.9, 12.4, z - 1.8), (x + 2.9, 13.6, z + 3.0), strap=True)
    # sabaton
    cube(f, "iron", (x - 2.4, 0, z - 2.9), (x + 2.4, 3.9, z + 3.1))
    cube(f, "plate", (x - 2.6, 1.6, z - 4.2), (x + 2.6, 4.3, z - 0.6), (18, 0, 0), trim="brass")
    cube(f, "iron", (x - 1.3, 0, z + 2.8), (x + 1.3, 2.4, z + 4.0))
    cube(f"toes_{side}", "iron", (x - 2.2, 0, z - 6.0), (x + 2.2, 2.5, z - 2.7))
    cube(f"toes_{side}", "iron", (x - 1.3, 0, z - 8.0), (x + 1.3, 1.6, z - 5.9))


def skirt():
    # hanging ammunition belts
    for i, (x, ln, name) in enumerate(((-2.7, 16.5, "belt_left"), (0.15, 20.5, "belt_middle"), (2.9, 14.5, "belt_right"))):
        z = -4.5 - (0.5 if i == 1 else 0)
        half = ln * 0.5
        bone(name, "hips", (x, 36.6, z))
        bone(name + "_end", name, (x, 36.6 - half, z))
        cube(name, "bullets", (x - 1.35, 36.6 - half, z - 0.5), (x + 1.35, 36.9, z + 0.5))
        cube(name + "_end", "bullets", (x - 1.35, 36.6 - ln, z - 0.5), (x + 1.35, 36.6 - half, z + 0.5), loose=True)
    for s, side in ((1, "right"), (-1, "left")):
        bone(f"tasset_{side}", "hips", (s * 5.2, 36.6, 0))
        b = f"tasset_{side}"
        cube(b, "plate", (s * 5.4, 31.0, -3.6), (s * 6.3, 36.9, 3.8), (0, 0, s * 15), pivot=(s * 5.6, 36.9, 0), trim="brass")
        cube(b, "plate", (s * 5.7, 24.4, -4.3), (s * 6.6, 32.0, 4.5), (0, 0, s * 19), pivot=(s * 5.6, 36.9, 0), trim="brass", decal="mark")
        bone(f"fauld_{side}", "hips", (s * 5.0, 36.6, -3.8))
        b = f"fauld_{side}"
        cube(b, "plate", (s * 4.1, 25.6, -5.0), (s * 7.6, 36.4, -4.1), (-10, s * -24, s * 6), pivot=(s * 5.4, 36.6, -4.2), trim="brass")
    bone("backcloth", "hips", (0, 36.4, 3.9))
    bone("backcloth_end", "backcloth", (0, 27.5, 4.1))
    cube("backcloth", "rag", (-5.0, 27.5, 3.9), (5.0, 36.4, 4.3))
    cube("backcloth_end", "rag", (-4.8, 17.5, 3.9), (4.8, 27.5, 4.3), tatter=8)


RIFLE_BONES = ("rifle", "magazine", "bolt", "bipod", "muzzle")
TURN = np.diag([-1.0, 1.0, -1.0])


def turn_rifle():
    """He carries it with the muzzle to his left: half a turn from how rifle() lays it out."""
    about = lambda v: GUN + TURN @ (v - GUN)
    for c in CUBES:
        if c["bone"] in RIFLE_BONES:
            a, b = about(c["lo"]), about(c["hi"])
            c["lo"], c["hi"] = np.minimum(a, b), np.maximum(a, b)
            if c["rot"] is not None:
                c["pivot"] = about(c["pivot"])
                c["rot"] = (-c["rot"][0], c["rot"][1], -c["rot"][2])
    for b in RIFLE_BONES:
        BONES[b] = (BONES[b][0], about(BONES[b][1]))


def rifle():
    """Laid out upside down across the shoulders, muzzle to the mob's right. turn_rifle() then turns it round.

    g() takes rifle coordinates: along (muzzle = +), up (sights = +), side.
    """
    bone("rifle_mount", "chest", GUN)
    bone("rifle", "rifle_mount", GUN)

    def g(b, mat, l0, l1, u0, u1, w0, w1, rot=None, **o):
        a = GUN + (l0, -u0, w0)
        c = GUN + (l1, -u1, w1)
        cube(b, mat, a, c, rot, **o)

    r = "rifle"
    # barrel, jacket, muzzle brake
    g(r, "gunmetal", 12, 37, -0.9, 0.9, -0.9, 0.9)
    g(r, "gunmetal", 12, 26.5, -1.7, 1.7, -1.7, 1.7, decal="vents")
    g(r, "iron", 25.5, 27.5, -2.1, 2.1, -2.1, 2.1)
    g(r, "iron", 11.4, 13.4, -2.2, 2.2, -2.2, 2.2)
    g(r, "gunmetal", 35, 40.5, -1.7, 1.7, -1.9, 1.9, decal="brake")
    g(r, "iron", 38.0, 39.0, -2.0, 2.0, -2.3, 2.3)
    g(r, "iron", 35.6, 36.5, 1.7, 3.6, -0.3, 0.3)                       # front sight
    # wooden fore-end with brass bands
    g(r, "wood", -3.5, 11.6, -2.3, 1.2, -2.0, 2.0)
    g(r, "gunmetal", -3.5, 11.6, 1.1, 2.1, -1.3, 1.3)
    for l in (-1.4, 8.6):
        g(r, "brass", l, l + 1.2, -2.5, 1.5, -2.2, 2.2)
    # receiver
    g(r, "gunmetal", -17, -3.3, -2.5, 2.5, -2.2, 2.2, decal="receiver")
    g(r, "iron", -15.5, -4.5, 2.4, 3.2, -1.3, 1.3)
    g(r, "iron", -17.6, -16.2, -2.8, 2.8, -2.5, 2.5, rivets=True)
    g(r, "iron", -4.4, -3.0, -2.8, 2.7, -2.5, 2.5, rivets=True)
    g(r, "iron", -13.6, -12.4, 3.1, 4.6, -0.9, 0.9)                     # rear sight
    for s in (1, -1):
        g(r, "glass", -9.0, -5.6, -0.6, 0.9, s * 2.15, s * 2.45)        # soulfire gauge
        g(r, "brass", -9.5, -5.1, 0.8, 1.4, s * 2.1, s * 2.6)
        g(r, "brass", -9.5, -5.1, -1.1, -0.5, s * 2.1, s * 2.6)
    # Once raised, the handle is on the right hand side.
    bone("bolt", r, GUN + (-12, 0, -2.2))
    g("bolt", "iron", -12.6, -11.4, 0.2, 1.3, -4.6, -2.0)
    g("bolt", "iron", -12.9, -11.1, -0.1, 1.6, -5.9, -4.4)
    # grip and trigger guard
    g(r, "wood", -16.2, -13.6, -8.0, -2.2, -1.1, 1.1, (0, 0, -12))
    g(r, "iron", -13.3, -9.9, -4.4, -3.9, -0.5, 0.5)
    g(r, "iron", -10.4, -9.9, -4.2, -2.4, -0.5, 0.5)
    g(r, "iron", -12.0, -11.5, -3.9, -2.4, -0.3, 0.3)
    # magazine box
    bone("magazine", r, GUN + (-6.5, 2.5, 0))
    g("magazine", "gunmetal", -9.6, -3.8, -9.4, -2.3, -1.9, 1.9, (0, 0, 4), decal="mag")
    g("magazine", "iron", -10.0, -3.4, -10.1, -9.1, -2.2, 2.2, (0, 0, 4))
    # a spare one in a pocket on the back of the left hip, feed end up
    bone("spare_magazine", "hips", SPARE)
    for mat, a, c, o in (("gunmetal", (-2.9, -3.6, -1.9), (2.9, 3.5, 1.9), dict(decal="mag")), ("iron", (-3.3, -4.3, -2.2), (3.3, -3.3, 2.2), {})):
        cube("spare_magazine", mat, SPARE + a, SPARE + c, (0, 0, 4), **o)
    x, y, z = SPARE
    cube("hips", "leather", (x - 3.9, y - 5.0, z + 2.3), (x + 3.9, y + 0.6, z + 3.0), strap=True)
    cube("hips", "leather", (x - 3.9, y - 5.0, z - 2.9), (x + 3.9, y + 1.2, z - 2.3))
    for s in (1, -1):
        cube("hips", "leather", (x + s * 3.4, y - 5.0, z - 2.4), (x + s * 4.0, y + 0.6, z + 2.4))
    cube("hips", "leather", (x - 3.6, y - 5.4, z - 2.5), (x + 3.6, y - 4.6, z + 2.6))
    cube("hips", "brass", (x - 0.7, y - 1.6, z + 2.9), (x + 0.7, y - 0.2, z + 3.4))
    # stock: two struts, wooden cheek rest, coil-sprung butt pad
    g(r, "gunmetal", -27, -17, 0.2, 1.5, -0.7, 0.7)
    g(r, "gunmetal", -27, -17, -2.1, -0.8, -0.7, 0.7)
    g(r, "wood", -25.0, -19.0, 1.3, 2.7, -1.2, 1.2)
    g(r, "iron", -28.0, -26.6, -4.2, 2.9, -1.6, 1.6)
    for u in (-3.2, -1.3, 0.6):
        g(r, "brass", -29.1, -27.9, u - 0.1, u + 1.1, -1.0, 1.0)
    g(r, "leather", -30.5, -29.0, -4.8, 3.4, -1.8, 1.8, strap=True)
    # folded bipod
    bone("bipod", r, GUN + (26, 2.0, 0))
    for s in (1, -1):
        g("bipod", "iron", 13.5, 26.0, -3.0, -2.1, s * 0.7, s * 1.5)
        g("bipod", "iron", 12.3, 13.8, -3.4, -1.9, s * 0.5, s * 1.9)
    bone("muzzle", r, GUN + (40.5, 0, 0))                              # empty: where shots and flash start


# ---------------------------------------------------------------- texture

def ramp(*hexes):
    return np.array([[int(h[i:i + 2], 16) for i in (0, 2, 4)] for h in hexes], float)


PAL = {
    "skin": ramp("1c2120", "2b312e", "3d4540", "515a51", "677064", "818777", "9c9f8b"),
    "bone": ramp("2c271f", "443c2d", "62573f", "837553", "a3946d", "beb18b"),
    "helm": ramp("121416", "1b1f21", "272c2e", "363c3d", "494f4e", "626863", "858a80"),
    "iron": ramp("141516", "1f2122", "2d2f30", "3e403f", "535450", "6e6e66"),
    "gunmetal": ramp("0f1215", "181c21", "23292f", "30383f", "434c53", "5d676c"),
    "plate": ramp("0e0e10", "16171a", "202125", "2c2d31", "3b3b3e", "52504f"),
    "brass": ramp("2a1e10", "463319", "674c24", "8a6a35", "ae8c4d", "d3b778"),
    "wood": ramp("1e120d", "301c13", "45281a", "5b3623", "70462e", "8a5c3f"),
    "leather": ramp("15100d", "211812", "30231a", "423124", "574231", "6e5641"),
    "cloth": ramp("111111", "191918", "232221", "2e2c2a", "3b3834"),
    "rag": ramp("121110", "1c1a18", "292522", "37322d", "48413a", "5b5248"),
    "wrap": ramp("2e2a22", "464034", "615948", "7c735d", "968c73", "ada388"),
    "copper": ramp("2e1710", "4f2a1c", "74422b", "96603f", "b5835c"),
    "rust": ramp("2a1a13", "41271a", "593520", "6e4628"),
}
PAL["rib"] = PAL["claw"] = PAL["skin"]
PAL["teeth"] = PAL["bone"]
PAL["steel"] = PAL["iron"]
SOUL = ramp("0b3a3f", "15707a", "2fb9bd", "8df0e4", "e6fffa")


def _hash(i, seed):
    i = i.astype(np.int64)
    n = (i[..., 0] * 73856093) ^ (i[..., 1] * 19349663) ^ (i[..., 2] * 83492791) ^ (seed * 2654435761 % (1 << 31))
    n = (n ^ (n >> 13)) * 1274126177 & 0x7FFFFFFF
    return ((n ^ (n >> 16)) & 0xFFFF) / 65535.0


def noise(p, scale, seed=0):
    p = p / scale
    i = np.floor(p)
    f = p - i
    f = f * f * (3 - 2 * f)
    out = 0
    for dx in (0, 1):
        for dy in (0, 1):
            for dz in (0, 1):
                w = np.abs(1 - dx - f[..., 0]) * np.abs(1 - dy - f[..., 1]) * np.abs(1 - dz - f[..., 2])
                out = out + w * _hash(i + (dx, dy, dz), seed)
    return out


def pick(pal, v):
    return pal[np.clip((v * len(pal)).astype(int), 0, len(pal) - 1)]


def face_positions(c, face, w, h):
    """Where each pixel of a face sits in the model, matching how GeckoLib lays out the corners."""
    lo, hi = c["lo"], c["hi"]
    u, v = np.meshgrid((np.arange(w) + .5) / w, (np.arange(h) + .5) / h)
    L = lambda a, b, t: a + (b - a) * t
    x0, y0, z0 = lo
    x1, y1, z1 = hi
    f = lambda k: np.full_like(u, k)
    P = {"north": (L(x1, x0, u), L(y1, y0, v), f(z0)), "south": (L(x0, x1, u), L(y1, y0, v), f(z1)),
         "east": (f(x1), L(y1, y0, v), L(z1, z0, u)), "west": (f(x0), L(y1, y0, v), L(z0, z1, u)),
         "up": (L(x1, x0, u), f(y1), L(z1, z0, v)), "down": (L(x1, x0, u), f(y0), L(z0, z1, v))}[face]
    return np.stack(P, -1)


def paint(c, face, w, h, seed):
    mat, o = c["mat"], c["opts"]
    decal = o.get("decal")
    P = face_positions(c, face, w, h)
    X, Y = np.meshgrid(np.arange(w), np.arange(h))
    edge = np.minimum.reduce([X, Y, w - 1 - X, h - 1 - Y])
    big = min(w, h) >= 4
    pal = PAL.get(mat, PAL["iron"])
    n1, n2, n3 = noise(P, 3.1, 1), noise(P, 1.1, 2), noise(P, 0.5, 3)
    side = {"north": .03, "south": -.04, "up": .10, "down": -.20}.get(face, 0)
    glow = np.zeros((h, w, 4))
    alpha = np.full((h, w), 255.0)
    front = face == "north"

    if mat in ("bullets",):
        rgb = np.zeros((h, w, 3))
        along = X if o.get("upright") and face not in ("up", "down") else Y
        across = Y if along is X else X
        span = h if along is X else w
        k = along % 3
        t = across / max(span - 1, 1)
        if face in ("east", "west") and not o.get("upright"):
            t = np.full_like(t, .5)
        if along is X:
            t = 1 - t                                      # tips down on the waist belt
        lum = np.where(k == 0, .42, np.where(k == 1, .74, .06)) + (n3 - .5) * .22
        brass, cop = pick(PAL["brass"], lum), pick(PAL["copper"], lum)
        rgb = np.where((t > .70)[..., None], cop, brass)
        link = (t > .28) & (t < .46)
        rgb = np.where(link[..., None], pick(PAL["iron"], lum * .8), rgb)
        rgb = np.where((k == 2)[..., None], PAL["leather"][0], rgb)
        if o.get("loose"):
            alpha[(Y >= h - 3) & (X >= w // 2) & (face in ("north", "south"))] = 0
        return rgb, alpha, glow

    if mat == "glass":
        v = np.clip(.45 + .5 * (1 - abs(Y - (h - 1) / 2) / max(h / 2, 1)) + (n2 - .5) * .5, 0, .99)
        rgb = pick(SOUL, v)
        if face in ("north", "south"):
            glow[..., :3], glow[..., 3] = rgb, 255
        return rgb, alpha, glow

    # body of the material
    val = .42 + side + (n1 - .5) * .42 + (n2 - .5) * .24
    if mat in ("helm", "iron", "gunmetal", "steel", "plate"):
        val = .40 + side + (n1 - .5) * .30 + (n3 - .5) * .14
        if big:
            val += np.where(Y == 0, .22, 0) + np.where(X == 0, .09, 0) - np.where(Y == h - 1, .16, 0) - np.where(X == w - 1, .07, 0)
    elif mat in ("skin", "rib", "claw"):
        val = .50 + side + (n1 - .5) * .42 + (n2 - .5) * .16
        if mat == "rib":
            val += .20 - .22 * (Y / max(h - 1, 1))
        if mat == "claw":
            val -= .12 + .25 * (Y / max(h - 1, 1)) * (face not in ("up", "down"))
        if big:
            val -= np.where(Y >= h - 1, .12, 0)
    elif mat == "wood":
        grain = noise(P * (0.18, 1.6, 1.6), 0.8, 5)
        val = .46 + side + (grain - .5) * .7
        if big:
            val += np.where(Y == 0, .15, 0) - np.where(Y == h - 1, .18, 0)
    elif mat == "bone" or mat == "teeth":
        val = .58 + side + (n1 - .5) * .3 + (n3 - .5) * .22 - (np.where(Y == h - 1, .2, 0) if h > 2 else 0)
    elif mat == "brass":
        val = .52 + side + (n2 - .5) * .45 + np.where(Y == 0, .2, 0) - np.where(Y == h - 1, .18, 0)
    elif mat == "leather":
        val = .44 + side + (n2 - .5) * .4 + np.where(Y == 0, .1, 0)
    elif mat in ("cloth", "rag"):
        fold = np.sin(P[..., 0] * 1.9 + n1 * 3) * .16 + np.sin(P[..., 2] * 1.7 + n1 * 2) * .08
        val = .45 + side + fold + (n3 - .5) * .22
    elif mat == "wrap":
        slope = {"north": .22, "south": -.22, "east": .1, "west": -.1}.get(face, 0)
        band = (Y + X * slope + n1 * 1.4) % 4
        val = .60 + side + (n2 - .5) * .36 - np.where(band < 1, .36, 0) + np.where((band >= 1) & (band < 2), .1, 0)
    rgb = pick(pal, np.clip(val, 0, .999))

    # wear: rust in the hollows, bright nicks on the edges, grave dirt low on the body
    if mat in ("helm", "iron", "gunmetal", "plate", "steel"):
        r = noise(P, 2.3, 9) + (n3 - .5) * .35
        lim = {"gunmetal": .93, "plate": .90, "helm": .84}.get(mat, .86)
        rgb = np.where((r > lim)[..., None], pick(PAL["rust"], np.clip(val + .15, 0, .99)), rgb)
        if big:
            nick = (edge == 0) & (_hash(np.stack([X, Y, 0 * X], -1), seed) > .93)
            rgb = np.where(nick[..., None], pal[-1], rgb)
    if mat == "skin":
        blot = noise(P, 1.9, 11)
        rgb = np.where((blot > .74)[..., None], rgb * (1.02, .84, .84), rgb)
        vein = np.abs(noise(P, 2.4, 13) - .5) < .022
        rgb = np.where(vein[..., None], rgb * (.66, .74, .80), rgb)
    if mat == "wrap":
        stain = noise(P, 2.7, 15)
        rgb = np.where((stain > .68)[..., None], rgb * (.74, .58, .48), rgb)
    if c["bone"].startswith(("shin", "foot", "toes", "backcloth_end")):
        mud = np.clip((9 - P[..., 1]) / 12, 0, .6) * (n2 > .42)
        rgb = rgb * (1 - mud[..., None]) + np.array([62, 52, 40]) * mud[..., None]

    def put(mask, colour):
        nonlocal rgb
        rgb = np.where(np.asarray(mask)[..., None], colour, rgb)

    trim = o.get("trim")
    if trim and min(w, h) >= 5:
        line = (edge == 0) | ((Y == h - 2) & (h > 9))
        if face in ("north", "south", "east", "west"):
            put(line, pick(PAL[trim], np.clip(.42 + (n2 - .5) * .7 + np.where(Y == 0, .2, 0), 0, .99)))
            put((edge == 1) & (Y == 1), pal[0])
    if o.get("rivets") and w >= 5 and h >= 2:
        m = h // 2
        put((Y == m) & (X % 4 == 1), PAL["iron"][5])
        if m + 1 < h:
            put((Y == m + 1) & (X % 4 == 1), PAL["iron"][0])
    if o.get("strap") and min(w, h) >= 3:
        ends = (X == 0) | (X == w - 1) if h > w else (Y == 0) | (Y == h - 1)
        run = Y if h > w else X
        put(ends & (run % 3 == 1), PAL["wrap"][3])
    if o.get("tatter") and face in ("north", "south", "east", "west"):
        t = o["tatter"]
        col = np.round(P[..., 0] * DENSITY).astype(int)
        cut = _hash(np.stack([col // 2, 0 * X, 0 * X], -1), 31) * t + _hash(np.stack([col, 0 * X, 0 * X], -1), 32) * 2
        alpha[Y >= h - cut] = 0
        if h > 12:
            alpha[(noise(P, 1.3, 33) > .80) & (Y > h * .45)] = 0
    if o.get("tatter") and face == "down":
        alpha[:] = 0

    cx = (w - 1) / 2
    if decal == "ribs" and face in ("north", "south"):
        put((Y % 4 == 3) & (np.abs(X - cx) > 1.5), PAL["skin"][0])
    if decal == "belly" and front:
        put((np.abs(X - cx) < .9) & (n3 > .25), PAL["skin"][1])
        put((Y % 4 == 3) & (np.abs(X - cx) < 4) & (n3 > .3), PAL["skin"][1])
        put((edge == 0) & (X % (w - 1) == 0), PAL["skin"][0])
    if decal == "autopsy" and front:
        cut = np.abs(np.abs(X - cx) - (h - 1 - Y) * .55 - 1.6) < .6
        put(cut, np.array([58, 22, 24]))
        put((np.abs(np.abs(X - cx) - (h - 1 - Y) * .55 - 1.6) < 1.7) & (Y % 3 == 0), PAL["bone"][1])
    if decal == "autopsy" and face in ("north", "south"):
        for hx, hy in ((5, 3), (w - 5, 6)):                # bullet holes
            put((np.abs(X - hx) + np.abs(Y - hy) <= 2), PAL["skin"][1])
            put((np.abs(X - hx) + np.abs(Y - hy) <= 1), np.array([34, 10, 12]))
    if decal == "collar" and front:
        # lines of a burial prayer, inked before the mob was buried
        ink = (Y % 3 == 1) & (Y < h - 1) & (_hash(np.stack([X // 1, Y, 0 * X], -1), 41) > .34) & (np.abs(X - cx) > 2)
        put(ink, PAL["skin"][1])
    if decal == "stitch" and face in ("east", "north"):
        put(np.abs(X - cx - np.sin(Y * .5) * .8) < .6, np.array([52, 24, 25]))
        put((np.abs(X - cx - np.sin(Y * .5) * .8) < 1.6) & (Y % 3 == 1), PAL["bone"][2])
    if decal == "neck":
        put((X % 3 == 1) & (n3 > .2), PAL["skin"][1])
    if decal == "visor" and front:
        eye = (Y >= 2) & (Y <= 4) & (X >= 1) & (X <= w - 2)
        put(eye, np.array([5, 7, 8]))
        for ex in (cx - 3.2, cx + 3.2):
            core = (np.abs(X - ex) < 1.1) & (Y == 3)
            halo = (np.abs(X - ex) < 2.1) & (Y == 3) & ~core
            put(halo, SOUL[1])
            put(core, SOUL[4])
            glow[halo] = (*SOUL[1], 255)
            glow[core] = (*SOUL[4], 255)
        put((Y == 1) & (X >= 1) & (X <= w - 2), PAL["helm"][6])
        for k in range(3):                                 # breathing holes
            put((Y == 7 + k % 2) & ((X == 2 + k * 2) | (X == w - 3 - k * 2)), np.array([6, 7, 8]))
        put((np.abs(X - cx) < .9) & (Y > 5), PAL["helm"][5])
    if decal == "skull" and front:
        put((Y < h - 2) & (edge > 0), np.array([12, 14, 14]))
    if decal == "dome" and face in ("east", "west", "south"):
        put((Y == h - 2) & (X % 4 == 1), PAL["helm"][6])
        put((np.abs(X - Y * 1.3 - 3) < .6) & (face == "east"), PAL["helm"][0])    # a sword cut
    if decal == "cheek" and face in ("east", "west"):
        put((Y >= 5) & (Y <= 7) & (X % 3 == 1) & (edge > 0), np.array([7, 8, 9]))
    if decal == "mark" and face in ("east", "west") and w >= 9 and h >= 9:
        art = ["...#...", "..##...", "..###.#", "#.#####", "#######", "##.#.##", "##.#.##", ".#####.", "..#.#.."]   # a skull in flames
        gx, gy = (w - 7) // 2, max((h - 9) // 2, 1)
        for j, line in enumerate(art):
            for i, ch in enumerate(line):
                if ch == "#" and gy + j < h:
                    rgb[gy + j, gx + i] = PAL["brass"][4 if j < 4 else 3]
    if decal == "knee" and front:
        put((np.abs(X - cx) + np.abs(Y - (h - 1) / 2) < 1.6), PAL["brass"][4])
    if decal == "battered" and face in ("north", "east", "west") and h > 10:
        put(np.abs(X - Y * .5 - 1) < .5, PAL["plate"][5])
        put(np.abs(X - Y * .5 - 2) < .5, PAL["plate"][0])
    if decal == "buckle" and front:
        put((edge == 0), PAL["brass"][3])
        put((edge == 2), PAL["brass"][2])
    if decal == "vents" and face not in ("east", "west"):
        put((X % 5 < 3) & (Y >= 2) & (Y <= h - 3), np.array([7, 9, 11]))
        put((X % 5 < 3) & (Y == h - 3), PAL["gunmetal"][4])
    if decal == "brake":
        if face in ("north", "south", "up", "down"):
            put((X % 3 == 1) & (Y >= 1) & (Y <= h - 2), np.array([6, 7, 8]))
        elif face == "west":
            put((np.abs(X - cx) < 1.6) & (np.abs(Y - (h - 1) / 2) < 1.6), np.array([4, 4, 5]))
    if decal == "receiver" and face in ("north", "south"):
        put((Y == 2) | (Y == h - 3), PAL["gunmetal"][1])
        put(((Y == 1) | (Y == h - 2)) & (X % 5 == 2), PAL["gunmetal"][5])
        if face == "south":
            put((X >= 3) & (X <= 9) & (Y >= 4) & (Y <= 6), np.array([8, 9, 11]))
    if decal == "mag" and face in ("north", "south"):
        put((X % 4 == 1) & (edge > 0), PAL["gunmetal"][1])
        put((X % 4 == 2) & (edge > 0), PAL["gunmetal"][4])
    if decal == "mag" and face in ("east", "west"):
        put((Y > 3) & (Y < h - 3) & (np.abs(X - cx) < 1), PAL["brass"][3])
    return rgb, alpha, glow


FACES = {"north": (0, 1), "south": (0, 1), "east": (2, 1), "west": (2, 1), "up": (0, 2), "down": (0, 2)}


def make_texture():
    jobs = []
    for i, c in enumerate(CUBES):
        size = c["hi"] - c["lo"]
        c["uv"] = {}
        for face, (a, b) in FACES.items():
            w, h = (max(1, int(round(size[k] * DENSITY))) for k in (a, b))
            jobs.append((h, w, i, face))
    jobs.sort(key=lambda j: (-j[0], -j[1]))
    img, glowimg = np.zeros((TEX_H, TEX_W, 4)), np.zeros((TEX_H, TEX_W, 4))
    x = y = shelf = 0
    seen = {}
    for h, w, i, face in jobs:
        rgb, alpha, glow = paint(CUBES[i], face, w, h, i)
        px = np.dstack([np.clip(rgb, 0, 255), alpha]).round()
        key = (w, h, px.tobytes())
        if key not in seen:
            if x + w > TEX_W:
                x, y, shelf = 0, y + shelf, 0
            shelf = max(shelf, h)
            assert y + h <= TEX_H, "texture is full"
            img[y:y + h, x:x + w] = px
            glowimg[y:y + h, x:x + w] = glow
            seen[key] = (x, y)
            x += w
        CUBES[i]["uv"][face] = {"uv": list(seen[key]), "uv_size": [w, h]}
    print("texture rows used:", y + shelf, "of", TEX_H)
    return Image.fromarray(img.astype(np.uint8), "RGBA"), Image.fromarray(glowimg.astype(np.uint8), "RGBA")


def r3(v):
    v = round(float(v), 3)
    return int(v) if v == int(v) else v


def geo_json():
    bones = []
    for name, (parent, p) in BONES.items():
        b = {"name": name}
        if parent:
            b["parent"] = parent
        b["pivot"] = [r3(-p[0]), r3(p[1]), r3(p[2])]
        cs = []
        for c in CUBES:
            if c["bone"] != name:
                continue
            size = c["hi"] - c["lo"]
            e = {"origin": [r3(-c["hi"][0]), r3(c["lo"][1]), r3(c["lo"][2])], "size": [r3(s) for s in size]}
            if c["rot"] is not None:
                q = c["pivot"]
                e["pivot"] = [r3(-q[0]), r3(q[1]), r3(q[2])]
                e["rotation"] = [r3(-c["rot"][0]), r3(-c["rot"][1]), r3(c["rot"][2])]
            e["uv"] = c["uv"]
            cs.append(e)
        if cs:
            b["cubes"] = cs
        bones.append(b)
    return {"format_version": "1.12.0", "minecraft:geometry": [{
        "description": {"identifier": f"geometry.{NAME}", "texture_width": TEX_W, "texture_height": TEX_H,
                        "visible_bounds_width": 7, "visible_bounds_height": 6, "visible_bounds_offset": [0, 2, 0]},
        "bones": bones}]}


# ---------------------------------------------------------------- posing

def Rx(a):
    c, s = math.cos(rad(a)), math.sin(rad(a))
    return np.array([[1, 0, 0], [0, c, -s], [0, s, c]])


def Ry(a):
    c, s = math.cos(rad(a)), math.sin(rad(a))
    return np.array([[c, 0, s], [0, 1, 0], [-s, 0, c]])


def Rz(a):
    c, s = math.cos(rad(a)), math.sin(rad(a))
    return np.array([[c, -s, 0], [s, c, 0], [0, 0, 1]])


def euler(e):
    return Rz(e[2]) @ Ry(e[1]) @ Rx(e[0])


def to_euler(R):
    y = math.asin(max(-1, min(1, -R[2, 0])))
    return np.array([deg(math.atan2(R[2, 1], R[2, 2])), deg(y), deg(math.atan2(R[1, 0], R[0, 0]))])


def unit(v):
    return v / (np.linalg.norm(v) + 1e-9)


def orth(R):
    x = unit(R[:, 0])
    y = unit(R[:, 1] - x * (x @ R[:, 1]))
    return np.stack([x, y, np.cross(x, y)], 1)


def cols(x, y, z):
    return np.array([x, y, z], float).T


class Rig:
    """One posed frame: local rotation (euler) and offset for each bone."""

    def __init__(self):
        self.rot, self.pos, self.world = {}, {}, {}

    def set(self, name, rot=(0, 0, 0), pos=(0, 0, 0)):
        self.rot[name], self.pos[name] = np.array(rot, float), np.array(pos, float)

    def frame(self, name):
        """(R, t): a point p of the unposed model moves to R p + t."""
        if name is None:
            return np.eye(3), np.zeros(3)
        if name not in self.world:
            parent, pv = BONES[name]
            R0, t0 = self.frame(parent)
            R = euler(self.rot.get(name, (0, 0, 0)))
            off = self.pos.get(name, np.zeros(3))
            self.world[name] = (R0 @ R, R0 @ (pv + off - R @ pv) + t0)
        return self.world[name]

    def rifle(self):
        """Where the rifle is, for points written the way rifle() lays them out."""
        R, t = self.frame("rifle")
        return R @ TURN, t + R @ (GUN - TURN @ GUN)

    def at(self, name, p):
        R, t = self.frame(name)
        return R @ p + t

    def place(self, name, R, t):
        """Puts a bone at a world transform, whatever its parent does."""
        R0, t0 = self.frame(BONES[name][0])
        pv = BONES[name][1]
        self.set(name, to_euler(R0.T @ R), R0.T @ (R @ pv + t - t0) - pv)
        self.world.pop(name, None)

    def limb(self, upper, lower, end, target, pole, bend):
        """Two-bone reach. bend=+1 folds forward (elbow), -1 folds back (knee). pole: where the joint points."""
        parent, a = BONES[upper]
        j, e = BONES[lower][1], BONES[end][1]
        l1, l2 = a[1] - j[1], j[1] - e[1]
        R0, _ = self.frame(parent)
        d = R0.T @ (target - self.at(parent, a))
        pole = R0.T @ np.array(pole, float)
        full = np.linalg.norm(d)
        dist = min(full, (l1 + l2) * .9985)
        self.stretch = max(getattr(self, "stretch", 0), full - dist)
        u = unit(d)
        side = unit(pole - u * (u @ pole))
        ca = (l1 * l1 + dist * dist - l2 * l2) / (2 * l1 * dist)
        sa = math.sqrt(max(0, 1 - ca * ca))
        d1 = u * ca + side * sa                      # towards the joint
        y = -d1
        rest = unit(u * dist - d1 * l1)              # from the joint to the end
        fold = rest - d1 * (rest @ d1)
        fold = unit(fold) if np.linalg.norm(fold) > 1e-4 else -side
        z = -fold * bend
        R = cols(np.cross(y, z), y, z)
        self.set(upper, to_euler(R))
        self.set(lower, (bend * deg(math.acos(max(-1, min(1, rest @ d1)))), 0, 0))

    def orient(self, name, Rworld):
        R0, _ = self.frame(BONES[name][0])
        self.set(name, to_euler(R0.T @ Rworld))


def smooth(t):
    t = max(0.0, min(1.0, t))
    return t * t * (3 - 2 * t)


def span(t, a, b):
    return smooth((t - a) / (b - a))


def track(t, *keys):
    """A smooth curve through (time, value) keys that does not overshoot."""
    ts = [k[0] for k in keys]
    vs = np.array([np.asarray(k[1], float) for k in keys])
    if t <= ts[0]:
        return vs[0]
    if t >= ts[-1]:
        return vs[-1]
    i = max(k for k in range(len(ts) - 1) if ts[k] <= t)
    d = [(vs[k + 1] - vs[k]) / (ts[k + 1] - ts[k]) for k in range(len(ts) - 1)]

    def slope(k):
        if k in (0, len(ts) - 1):
            return np.zeros_like(vs[0])
        a, b = d[k - 1], d[k]
        return np.where(a * b > 0, 2 * a * b / np.where(a + b == 0, 1, a + b), 0)
    h = ts[i + 1] - ts[i]
    u = (t - ts[i]) / h
    return ((1 + 2 * u) * (1 - u) ** 2 * vs[i] + u * (1 - u) ** 2 * h * slope(i)
            + u * u * (3 - 2 * u) * vs[i + 1] + u * u * (u - 1) * h * slope(i + 1))


def mix(a, b, t):
    if isinstance(a, dict):
        return {k: mix(a[k], b[k], t) for k in a}
    return np.asarray(a, float) * (1 - t) + np.asarray(b, float) * t


# Hand frames in the rifle's own (unrolled, as modelled) space. Thumb = -z, fingers = -y, palm = inner side.
RIGHT_STOCK = dict(p=np.array([-22.5, 0.2, 0.0]), R=cols((0, 0, 1), (0, -1, 0), (1, 0, 0)))
# Under the fore-end when raised. Modelled upside down, so "under" is +y here and the muzzle is +x.
LEFT_FORE = dict(p=np.array([1.5, 1.0, 0.0]), R=cols((0, -1, 0), (0, 0, 1), (-1, 0, 0)))
LEFT_MAG = dict(p=np.array([-6.6, 9.0, 0.0]), R=cols((0, -1, 0), (0, 0, 1), (-1, 0, 0)))
# On the outer side of a magazine, fingers down.
LEFT_SIDE = dict(p=np.array([-6.6, 5.0, 1.0]), R=cols((0, 0, -1), (0, -1, 0), (-1, 0, 0)))
RIGHT_GRIP = dict(p=np.array([-14.7, 4.6, 0.0]), R=cols((0, 0, -1), (-1, 0, 0), (0, 1, 0)))
RIGHT_BOLT = dict(p=np.array([-12.0, -0.8, -5.0]), R=cols((0, 0, -1), (-1, 0, 0), (0, 1, 0)))

CARRY = dict(
    hips=[0, -3.0, 0.8], hips_r=[-4, 0, 0], waist=[-11, 0, -2], chest=[-13, 0, -3], neck=[1, 0, 2], head=[17, 0, 3],
    jaw=6, foot_r=[4.8, 0, 2.5, -8, 0], foot_l=[-5.2, 0, -1.5, 8, 0],   # x, lift, z, toe-out, pitch
    aim=0, mount_p=[0, 0, 0], mount_r=[0, 0, 0], recoil=0,
    fore=0, grip=0, bolt=0, mag=0, hang=[1.0, 0, -1.5], curl_r=62, curl_l=16, pole_r=[.55, -1, -.15], pole_l=[-.35, 0, 1],
    bolt_z=0, under=0, reach=[0, 0, 0], catch=[-5, -2, -7], knee=[0, 0, -1], sway=[0, 0, 0], veil=4,
)
AIM = mix(CARRY, CARRY, 0)
AIM.update(
    hips=[0, -4.6, 1.0], hips_r=[-3, -16, 0], waist=[-9, -8, 0], chest=[-13, -12, 0], neck=[4, 14, 0], head=[17, 20, 6],
    jaw=12, foot_r=[6.4, 0, 6.0, -24, 0], foot_l=[-5.6, 0, -6.0, 6, 0], aim=1, fore=1, grip=1, curl_r=58, curl_l=60,
    pole_r=[.35, -.7, .9], pole_l=[-.75, -1, .1],
)
FALL = .46                                  # seconds the empty magazine falls
GUN_AIM = np.array([11.2, 41.5, -19.0])      # where the rifle's rest point goes, braced under the right arm


MAG_TURNED = GUN + TURN @ (MAG - GUN)
IN_POCKET = Rz(180)        # turns a magazine from how it sits in the carried rifle to how it sits in the pocket


def mags(g, q):
    """The magazine in the rifle can fall to the ground, the spare can travel from the pocket into the rifle."""
    Rr, tr = g.frame("root")
    Rg, tg = g.rifle()
    fell = q.get("fell")                                  # seconds since it was let go
    if fell is not None:
        R0, c0 = q["let_go"]
        u = min(1, fell / FALL)
        c = np.array([c0[0] + 1.5 * u, c0[1] + (2.2 - c0[1]) * u * u, c0[2] - 2.0 * u])
        late = max(0.0, fell - FALL)
        c[1] += 2.2 * max(0, math.sin(math.pi * min(1, late / .22)))          # one small bounce
        c[2] -= 1.5 * min(1, late / .3)
        R = Ry(-28 * min(1, (fell / (FALL + .25)))) @ Rz(90 * smooth(fell / (FALL + .06))) @ R0
        g.place("magazine", Rr @ R, Rr @ (c - R @ MAG_TURNED) + tr)
    k = q.get("spare")
    if k is not None:                                     # 0 in the pocket, 1 in the rifle
        Rh, th = g.frame("hips")
        home, seat = Rh @ SPARE + th, Rg @ MAG + tg
        below = Rg @ (MAG + np.array([0, 6.5, 0])) + tg
        c = track(k, (0, home), (.18, home + Rh @ np.array([-.5, 7.5, 1.5])), (.42, Rr @ np.array([-15.5, 34, 3.0]) + tr),
                  (.66, Rr @ np.array([-8, 30, -12]) + tr), (.86, below), (1, seat))
        b = span(k, .16, .80)
        R = orth(Rh * (1 - b) + (Rg @ IN_POCKET.T) * b) if b < 1 else Rg @ IN_POCKET.T
        g.place("spare_magazine", R, c - R @ SPARE)


def rest_hand(to, p, R, Rr, tr):
    if to is None or to[2] <= 0:
        return p, R
    p2, R2, k = to
    return p * (1 - k) + (Rr @ np.asarray(p2, float) + tr) * k, R * (1 - k) + Rr @ R2 * k


def solve(q):
    g = Rig()
    g.set("root", q.get("root_r", (0, 0, 0)), q.get("root", (0, 0, 0)))
    g.set("hips", q["hips_r"], q["hips"])
    for b in ("waist", "chest", "neck", "head"):
        g.set(b, q[b])
    g.set("jaw", (-float(q["jaw"]), 0, 0))

    # rifle: carried in the chest's space, otherwise placed in the body's space
    a = float(q["aim"])
    Rc, tc = g.frame("chest")
    Rr, tr = g.frame("root")
    w = q.get("gun") or dict(p=GUN_AIM + (0, 0, float(q["recoil"])), yaw=-90, roll=-180, pitch=float(q.get("pitch", 0)), bank=0)
    want_p = Rr @ np.asarray(w["p"], float) + tr
    aim_p = Rc.T @ (want_p - tc) - GUN
    aim_r = to_euler(Rc.T @ Rr @ Rz(w["bank"]) @ Rx(w["pitch"]))
    g.set("rifle_mount", aim_r * a + np.asarray(q["mount_r"]), aim_p * a + np.asarray(q["mount_p"]))
    g.set("rifle", (w["roll"] * a, w["yaw"] * a, 0))
    g.set("bolt", pos=(float(q["bolt_z"]), 0, 0))
    mags(g, q)

    def grip(h, s):
        R, t = g.rifle()
        Rw = R @ h["R"]
        return R @ (GUN + h["p"]) + t - Rw @ np.array([-s * 1.9, -3.2, 0]), Rw

    def hanging(s, swing):
        """An arm that hangs from the shoulder, knuckles on the ground at the lowest."""
        p = g.at("chest", SHOULDER * (s, 1, 1)) + np.array([s * swing[0], -28.2 + swing[1], swing[2]])
        p[1] = max(p[1], 8.8 + tr[1])
        return p, Rx(-swing[2] * 1.2) @ Ry(s * 8)

    # left hand: hanging, fore-end, magazine
    p, R = hanging(-1, q["hang"])
    p2, R2 = grip(LEFT_FORE, -1)
    k = float(q["fore"])
    p, R = p * (1 - k) + p2 * k + np.asarray(q["catch"]) * math.sin(math.pi * k), R * (1 - k) + R2 * k
    k = float(q["mag"])
    if k > 0:                     # holding the spare magazine: by its side, then from below to push it in
        under = float(q["under"])
        Rs, ts = g.frame("spare_magazine")
        Rm, tm = Rs @ IN_POCKET, Rs @ (SPARE - IN_POCKET @ MAG) + ts
        both = []
        for h in (LEFT_SIDE, LEFT_MAG):
            Rw = Rm @ h["R"]
            both.append((Rm @ (GUN + h["p"]) + tm - Rw @ np.array([1.9, -3.2, 0]), Rw))
        p2, R2 = (both[0][i] * (1 - under) + both[1][i] * under for i in (0, 1))
        p, R = p * (1 - k) + p2 * k + Rr @ np.asarray(q["reach"], float) * math.sin(math.pi * k), R * (1 - k) + R2 * k
    limp = float(q.get("limp", 0))
    p2, R2 = hanging(-1, (1.5, 1.0, -1.0))
    p, R = p * (1 - limp) + p2 * limp, R * (1 - limp) + R2 * limp
    p, R = rest_hand(q.get("left_to"), p, R, Rr, tr)
    g.limb("arm_left", "forearm_left", "hand_left", p, q["pole_l"], 1)
    g.orient("hand_left", orth(R))

    # right hand: stock, grip, bolt
    p, R = grip(RIGHT_STOCK, 1)
    p2, R2 = grip(RIGHT_GRIP, 1)
    k = float(q["grip"])
    p, R = p * (1 - k) + p2 * k + np.array([3.0, -2.0, 2.0]) * math.sin(math.pi * k), R * (1 - k) + R2 * k
    k = float(q["bolt"])
    if k > 0:
        p2, R2 = grip(dict(RIGHT_BOLT, p=RIGHT_BOLT["p"] - (float(q["bolt_z"]), 0, 0)), 1)
        p, R = p * (1 - k) + p2 * k, R * (1 - k) + R2 * k
    p2, R2 = hanging(1, (1.5, 1.0, -1.0))
    p, R = p * (1 - limp) + p2 * limp, R * (1 - limp) + R2 * limp
    p, R = rest_hand(q.get("right_to"), p, R, Rr, tr)
    g.limb("arm_right", "forearm_right", "hand_right", p, q["pole_r"], 1)
    g.orient("hand_right", orth(R))
    for s, side in ((1, "right"), (-1, "left")):
        c = float(q["curl_" + side[0]])
        g.set(f"fingers_{side}", (0, 0, -s * c))
        g.set(f"fingertips_{side}", (0, 0, -s * c * 1.1))
        g.set(f"thumb_{side}", (0, 0, -s * c * .5))

    # legs: ankles follow the feet
    for s, side in ((1, "right"), (-1, "left")):
        x, lift, z, toe, pitch = np.asarray(q["foot_" + side[0]], float)
        F = Ry(toe) @ Rx(pitch)
        ball = np.array([x, lift, z]) + Ry(toe) @ np.array([0, 0, -3.6])     # feet roll over the ball
        ankle = ball + F @ np.array([0, ANKLE_Y, 3.6])
        g.limb(f"leg_{side}", f"shin_{side}", f"foot_{side}", Rr @ ankle + tr, Rr @ Ry(toe) @ (np.asarray(q["knee"], float) * (s, 1, 1)), -1)
        g.orient(f"foot_{side}", Rr @ F)
        g.set(f"toes_{side}", (-min(pitch, 0), 0, 0))

    # loose parts hang down, and give way to the thighs
    Rh, _ = g.frame("hips")
    down = to_euler(Rh.T @ Rr)
    sx, sz, lag = q["sway"]
    lift_r = (g.frame("leg_right")[0] @ np.array([0, -1, 0]))
    lift_l = (g.frame("leg_left")[0] @ np.array([0, -1, 0]))
    fr, fl = (max(0.0, deg(math.atan2(-(Rr.T @ v)[2], -(Rr.T @ v)[1]))) for v in (lift_r, lift_l))
    for name, w, push in (("belt_left", .9, fl), ("belt_middle", 1.0, max(fr, fl) * .55), ("belt_right", .9, fr)):
        g.set(name, (down[0] + push * .80 + sx * w, 0, sz * w))
        g.set(name + "_end", (-push * .55 + lag * w, 0, sz * .6))
    for s, side, push in ((1, "right", fr), (-1, "left", fl)):
        g.set(f"tasset_{side}", (push * .35 + sx * .3, 0, s * (push * .10) + sz * .3))
        g.set(f"fauld_{side}", (push * .85 + down[0] * .4, 0, 0))
    br = min((deg(math.atan2((Rr.T @ v)[2], -(Rr.T @ v)[1])) for v in (lift_r, lift_l)), key=lambda v: -v)
    g.set("backcloth", (down[0] - max(0, br) * .75 + sx * .6, 0, sz * .5))
    g.set("backcloth_end", (max(0, br) * .3 + lag, 0, sz * .4))
    v = float(q["veil"])
    # the veil lies along the back, so it undoes the lift of the head
    g.set("veil", (-(float(q["neck"][0]) + float(q["head"][0])) - 4 - v, 0, sz * .5))
    g.set("veil_tip", (10 - v * .8, 0, sz * .7))
    return g


# ---------------------------------------------------------------- animations

def but(q, **kw):
    q = dict(q)
    for k, v in kw.items():
        q[k] = np.asarray(q[k], float) + np.asarray(v, float)
    return q


S = lambda t, n=1, ph=0.0: math.sin(2 * math.pi * (t * n + ph))

WALK_STRIDE = 21.0       # units each planted foot slides back; speed = 2 * stride / length
WALK_LENGTH = 1.8


def idle(t):
    """t: 0..1. Slow breath, and every so often it shrugs the rifle back into place."""
    b = S(t, 2)
    shrug = span(t, .58, .66) * (1 - span(t, .68, .80))
    return but(CARRY, hips=[0, b * .25 - shrug * .9, 0], waist=[b * .7, 0, 0], chest=[b * 1.3 - shrug * 4, 0, S(t) * .8],
               neck=[-b * .8, S(t, 1, .1) * 4, 0], head=[-b * .8 + shrug * 5, S(t, 1, .05) * 7, S(t) * 1.5], jaw=(b + 1) * 2,
               mount_p=[0, shrug * 1.5, 0], mount_r=[0, 0, S(t, 1, .2) * .6 + shrug * 1.5], hang=[0, 0, S(t, 1, .3) * .7],
               curl_l=S(t, 2, .2) * 5, sway=[b * .6, S(t) * .8, -b], veil=S(t, 1, .4) * 2)


def foot(t, s):
    """Planted for 64% of the cycle, then dragged forward with little lift."""
    t %= 1
    plant = .64
    if t < plant:
        k = t / plant
        z = -WALK_STRIDE / 2 + WALK_STRIDE * k
        pitch = 9 * (1 - span(k, 0, .14)) - 20 * span(k, .74, 1)
        lift = 0.0
    else:
        k = (t - plant) / (1 - plant)
        z = WALK_STRIDE / 2 - WALK_STRIDE * smooth(k)
        pitch = -20 * (1 - span(k, 0, .6)) + 9 * span(k, .55, 1)
        lift = 3.0 * math.sin(math.pi * k) ** 1.3
    if pitch > 0:                                     # resting on the heel keeps the ball off the ground
        lift += 6.7 * math.sin(rad(pitch))
    return [s * (4.3 + (.5 * lift if lift < 3 else 1.5) * .3), lift, z + .8, -s * 7, pitch]


def walk(t):
    """Right foot lands at 0, left at half. The weight drops hard on each step and the rifle follows late."""
    two = S(t, 2, -.09)
    drop = math.cos(2 * math.pi * (2 * t - .16))      # lowest just after each footfall
    side = S(t, 1, -.02)                              # + while the right leg carries
    q = dict(CARRY)
    q.update(foot_r=foot(t, 1), foot_l=foot(t + .5, -1))
    return but(q, hips=[side * 1.5, -1.7 - drop * .85, -.6], hips_r=[-2, S(t, 1, .25) * 5, -side * 2.6],
               waist=[-3 - drop * .9, -S(t, 1, .23) * 3, side * 1.6], chest=[-4 - drop * 1.8, -S(t, 1, .20) * 5, side * 2.6],
               neck=[2, S(t, 1, .2) * 2, 0], head=[6 + S(t, 2, -.25) * 2.2, S(t, 1, .2) * 2, -side * 2.4],
               jaw=3 + S(t, 2, -.2) * 3, mount_p=[0, S(t, 2, -.42) * .45 + .3, 0], mount_r=[0, S(t, 1, .1) * 1.5, -S(t, 1, -.12) * 2.2],
               hang=[.6, .5, -S(t, 1, .25) * 6.5 - 1], curl_l=8, sway=[two * 4, side * 3, S(t, 2, -.3) * 6], veil=S(t, 2, -.3) * 4)


def raise_rifle(t):
    """Dip, swing the rifle up over the head with the right arm so that the muzzle comes round to the front,
    catch the fore-end with the left, drop into the stance. The stock stays on the right side all along."""
    q = mix(CARRY, AIM, span(t, .50, .84))
    up = span(t, .13, .36) * (1 - span(t, .46, .74))       # body stretched under the rifle
    dip = span(t, 0, .10) * (1 - span(t, .12, .26))
    slam = span(t, .76, .84) * (1 - span(t, .85, 1))
    caught = span(t, .60, .65) * (1 - span(t, .66, .76))
    q["aim"] = span(t, .11, .22)
    path = track(t, (.11, (-1.0, 53.5, -.5, 0, 0, -3)), (.24, (-1.5, 66, 5.0, 0, 0, -17)), (.37, (-2, 79, 1, -6, -8, -20)),
                 (.48, (4, 74, -13, -38, -60, -10)), (.61, (11, 57, -22, -80, -150, 0)), (.72, (12.8, 46, -20, -89, -178, 0)),
                 (.82, (*GUN_AIM, -90, -180, 0)))
    q["gun"] = dict(p=path[:3] + (1.6 * slam, 0, 0), yaw=path[3], roll=path[4], bank=path[5], pitch=-5 * caught - 4 * slam)
    q["fore"], q["grip"] = span(t, .36, .62), span(t, .64, .80)
    q["catch"] = [-4, -3, -6]
    q["pole_r"] = track(t, (0, CARRY["pole_r"]), (.3, (1, -.35, -.2)), (.6, (1, -.7, .3)), (.8, AIM["pole_r"]))
    q["pole_l"] = track(t, (0, CARRY["pole_l"]), (.45, (-1, -.6, .2)), (.62, (-.9, -.9, .1)), (.82, AIM["pole_l"]))
    q["curl_r"] = 62 - 30 * math.sin(math.pi * q["grip"])
    q["curl_l"] = track(t, (0, 16), (.45, -4), (.59, 0), (.65, 60))
    q["foot_r"] = mix(CARRY["foot_r"], AIM["foot_r"], span(t, .40, .58)) + np.array([0, 2.2 * math.sin(math.pi * span(t, .40, .58)), 0, 0, 0])
    q["foot_l"] = mix(CARRY["foot_l"], AIM["foot_l"], span(t, .58, .76)) + np.array([0, 2.6 * math.sin(math.pi * span(t, .58, .76)), 0, 0, 0])
    return but(q, hips=[.8 * up, up * 2.0 - dip * 2.2 - slam * 1.7 - caught * .8, 0], waist=[up * 8 - dip * 2, 0, -up * 3],
               chest=[up * 13 - dip * 7 - slam * 5 - caught * 4, up * 6, -up * 4], neck=[-up * 7, 0, 0],
               head=[dip * 5 + slam * 4 - up * 8, 0, 0], sway=[slam * 7 - dip * 4 + up * 3, 0, slam * 8 - up * 5], jaw=slam * 8 + up * 9, veil=slam * 10)


def lower_rifle(t):
    return raise_rifle(1 - t) if t < 1 else raise_rifle(0)


def aim(t):
    b = S(t, 1)
    return but(AIM, hips=[0, b * .2, 0], chest=[b * .9, 0, 0], head=[-b * .6, S(t, 1, .3) * 1.5, 0], jaw=b * 2, sway=[b * .5, b * .5, -b * .6])


def fire(t):
    k = (1 - math.exp(-t * 60)) * math.exp(-t * 6.5) * (1 - span(t, .75, 1)) if t > 0 else 0.0
    late = span(t, .02, .16) * math.exp(-max(0, t - .1) * 6) * (1 - span(t, .8, 1))
    cyc = span(t, .08, .16) * (1 - span(t, .22, .34))
    return but(dict(AIM, pitch=8.0 * late), recoil=k * 6.5, hips=[0, -late * 1.0, k * 2.4], hips_r=[late * 3, -k * 4, 0],
               waist=[late * 5, -k * 3, 0], chest=[late * 8, -k * 6, 0], head=[-late * 9, k * 5, late * 4],
               jaw=late * 16, bolt_z=cyc * 4, sway=[-late * 12, late * 3, -late * 14], veil=late * 22)


RELOAD = 4.2
SWAP = .985        # the spare becomes the magazine again, unseen: same place, same look


def reload(t):
    """The empty magazine drops to the ground, the left hand takes a full one from the back pocket, the right racks the bolt."""
    s = t * RELOAD
    tip = span(t, 0, .06) * (1 - span(t, .64, .74))
    shake = math.sin(math.pi * span(t, .045, .095))
    hand = span(t, .07, .25) * (1 - span(t, .70, .80))
    back = span(t, .08, .24) * (1 - span(t, .34, .50))
    move = track(t, (.27, 0), (.36, .18), (.46, .42), (.55, .66), (.62, .86), (.655, .88), (.69, 1))
    seat = span(t, .675, .695) * (1 - span(t, .70, .77))
    rack = span(t, .76, .81) * (1 - span(t, .93, .985))
    pull = span(t, .83, .87) * (1 - span(t, .89, .915))
    q = but(dict(AIM, pitch=7 * tip - 5 * shake - 3 * seat), mag=hand, grip=0, bolt=rack, bolt_z=pull * 5,
            under=span(t, .55, .64), reach=[-9, -2, 3] if t < .5 else [-4, -4, 0], recoil=pull * 2 - seat * .8,
            neck=[-2 * tip, -5 * tip, 0], head=[-7 * tip - 4 * back, -5 * tip - 10 * back, 3 * tip],
            waist=[0, 3 * back, 0], chest=[-2 * back, 9 * back, -3 * back], hips=[0, -back * .8, 0],
            pole_r=[0, .2 * rack, 0], sway=[back * 2 + seat * 5, 0, seat * 6], jaw=4 * back + 6 * seat)
    q["pole_l"] = track(t, (.05, AIM["pole_l"]), (.20, (-1, .1, .9)), (.34, (-1, .1, .9)), (.44, (-.7, -.5, .9)), (.55, (-.9, -.6, .6)), (.75, AIM["pole_l"]))
    q["curl_l"] = track(t, (.06, 60), (.14, 10), (.25, 6), (.28, 26), (.55, 26), (.64, 8), (.70, 4), (.80, 60))
    if t < SWAP:
        q["spare"] = float(move)
        let_go = .07 * RELOAD
        if s > let_go:
            g = solve(reload(.07))
            R, tt = g.frame("rifle")
            q["let_go"], q["fell"] = (R, R @ MAG_TURNED + tt), s - let_go
    return q


DEATH = 4.0
KNEEL, TOPPLE, HIT = .78, 1.40, 2.05      # seconds: knees on the ground, falling over, chest on the ground
ROLL = (HIT + .42, 3.75)                   # the rifle touches the ground, and lies still


def collapse(s, stand, feet, heading):
    """The knees buckle, the trunk slumps, then the body pitches over the knees and lands face down.
    The balls of the feet never move, so nothing slides. feet: how far behind the usual place they are. heading: way it falls."""
    jolt = span(s, KNEEL - .06, KNEEL + .04) * (1 - span(s, KNEEL + .06, KNEEL + .32))
    hit = span(s, HIT - .03, HIT + .06) * (1 - span(s, HIT + .08, HIT + .30))
    fall, turn = span(s, TOPPLE + .15, HIT), span(s, .15, HIT)
    q = dict(stand)
    q["death"] = s
    first = [stand[k][i] for k, i in (("hips", 1), ("hips", 2), ("hips_r", 0), ("waist", 0), ("chest", 0), ("neck", 0), ("head", 0))]
    y, z, hr, wa, ch, ne, he = track(s, (0, first), (.16, (-3.9, 1.6, 0, -6, -7, 4, 24)), (.45, (-9, -3.2, 3, -9, -9, 2, 12)),
                                     (KNEEL, (-15.9, -11.2, 6, -12, -9, -2, 4)), (KNEEL + .32, (-15.9, -12.0, -4, -21, -22, -12, -16)),
                                     (TOPPLE, (-15.7, -13.2, -10, -25, -27, -14, -20)), (TOPPLE + .25, (-14.9, -19.6, -34, -22, -20, -6, -4)),
                                     (TOPPLE + .46, (-19.6, -28.0, -64, -10, -8, 2, 6)), (HIT, (-29.3, -34.6, -89, 1, 4, 5, 6)))
    z += feet * span(s, .2, HIT)
    side = lambda k, i: stand[k][i] * (1 - turn)
    q["hips"], q["hips_r"] = np.array([0, y + hit * .8, z]), np.array([hr, side("hips_r", 1) + heading * turn, 0])
    q["waist"], q["chest"] = np.array([wa, side("waist", 1), side("waist", 2)]), np.array([ch + hit * 5 - jolt * 8, side("chest", 1), side("chest", 2)])
    q["neck"] = np.array([ne, side("neck", 1), side("neck", 2)])
    q["head"] = np.array([he + hit * 3 - jolt * 12, side("head", 1) + fall * (-30 if heading else 30), side("head", 2)])
    pitch = track(s, (.10, 0), (KNEEL, -62), (HIT, -80))
    for k in ("foot_r", "foot_l"):
        f = np.array(stand[k], float)
        f[4], f[1] = pitch, -pitch / 62 * .5
        q[k] = f
    q["knee"] = track(s, (TOPPLE, (0, 0, -1)), (HIT, (1, -.05, -.2)))
    q["jaw"] = float(stand["jaw"]) + 14 * span(s, .05, .4)
    q["sway"], q["veil"] = [jolt * 8, 0, jolt * 10], -jolt * 6
    # hands end flat on the ground, the right one ahead, the left one beside the hip
    H, hip = Ry(heading), np.array([0, 0, -34.6 + feet])
    q["right_to"] = (hip + H @ np.array([20, 2, -31.4]), H @ cols((0, 1, 0), (0, 0, 1), (1, 0, 0)), span(s, TOPPLE + .10, HIT + .05))
    q["left_to"] = (hip + H @ np.array([-18.5, 2, -3.4]), H @ cols((0, -1, 0), (0, 0, -1), (1, 0, 0)), span(s, TOPPLE + .15, HIT + .08))
    q["pole_r"] = track(s, (TOPPLE, stand["pole_r"]), (HIT, (1, .25, .2)))
    q["pole_l"] = track(s, (TOPPLE, stand["pole_l"]), (HIT, (-1, .15, -.2)))
    q["fall"] = span(s, TOPPLE + .10, TOPPLE + .50)
    return q


def death(t):
    """Dies with the rifle on his shoulders: it stays there until he hits the ground, then rolls off ahead."""
    s = t * DEATH
    q = collapse(s, CARRY, 0, 0)
    q["curl_l"], q["curl_r"] = track(s, (.1, 16), (.6, 6), (HIT, 14)), track(s, (TOPPLE, 62), (TOPPLE + .3, 12), (HIT, 10))
    return q


DROP, LAND, STILL = .22, .66, 2.3       # seconds: fingers open, rifle on the ground, rifle lies still
DEATH_AIMING = 3.2


def death_aiming(t):
    """Dies with the rifle in his hands: it slips out of his arm, lands beside him and rolls to his right, while he falls to the left."""
    s = t * DEATH_AIMING
    q = collapse(s, AIM, 3.6, 13)
    q["limp"] = span(s, DROP - .04, DROP + .5)
    q["curl_r"], q["curl_l"] = track(s, (DROP - .1, 58), (DROP + .12, 8), (HIT, 12)), track(s, (DROP - .1, 60), (DROP + .12, 8), (HIT, 12))
    if s < KNEEL:
        b = (s / KNEEL)
        q["pole_r"], q["pole_l"] = mix(AIM["pole_r"], (.5, 0, 1), smooth(b)), mix(AIM["pole_l"], (-.5, 0, 1), smooth(b))
    elif s < TOPPLE:
        q["pole_r"], q["pole_l"] = np.array([.5, 0, 1]), np.array([-.5, 0, 1])
    else:
        q["pole_r"] = track(s, (TOPPLE, (.5, 0, 1)), (HIT, (1, .25, .2)))
        q["pole_l"] = track(s, (TOPPLE, (-.5, 0, 1)), (HIT, (-1, .15, -.2)))
    q["dropped"] = s
    return q


def rifle_drops(g, s):
    """Falls out of the arm, lands on the magazine, tips over to the right and rolls one more half turn."""
    R0, t0 = solve(death_aiming(DROP / DEATH_AIMING)).frame("rifle")
    start = R0 @ GUN + t0
    u, v = min(1, (s - DROP) / (LAND - DROP)), max(0, min(1, (s - LAND) / (STILL - LAND)))
    out = 1 - (1 - v) ** 2.2
    ang = -14 * u - 256 * out                               # mag from straight down to flat on the ground, pointing away
    R = Ry(4 * u + 9 * out) @ Rx(-3 * math.sin(math.pi * u)) @ Rz(ang) @ R0
    ground = -lowest_of(R, GUN)
    fall = start[1] + (ground - start[1]) * u * u
    bounce = 1.6 * math.sin(math.pi * min(1, max(0, s - LAND) / .16)) if s > LAND else 0
    c = np.array([start[0] + 13.5 * u + 17 * out, max(fall, ground) + bounce, start[2] + 1.5 * u])
    g.place("rifle_mount", R @ euler(g.rot["rifle"]).T, np.zeros(3))
    R1 = R @ euler(g.rot["rifle"]).T
    g.place("rifle_mount", R1, c - R1 @ GUN)


def solve_death(q):
    s, fall, dropped = q["death"], q["fall"], q.get("dropped")
    g = solve(q)
    if fall > 0:            # skirt and belts settle around the legs
        flat = {"tasset_right": 0, "tasset_left": 0, "fauld_right": 8, "fauld_left": 8, "backcloth": 2, "backcloth_end": 2}
        flat.update({f"belt_{b}{e}": -3 for b in ("left", "middle", "right") for e in ("", "_end")})
        for b, x in flat.items():
            g.rot[b] = g.rot[b] * (1 - fall) + np.array([x, 0, 0]) * fall
        g.world = {}
    if dropped is not None:
        if s > DROP:
            g.world = {}
            rifle_drops(g, s)
            g.world = {}
    elif s > HIT:           # the rifle leaves the back, hops over the helmet and rolls to a stop
        q0 = death(HIT / DEATH)
        R0, t0 = solve_death(q0).frame("rifle")
        start = R0 @ GUN + t0
        pitch0 = -93.0
        u, v = min(1, (s - HIT) / (ROLL[0] - HIT)), max(0, min(1, (s - ROLL[0]) / (ROLL[1] - ROLL[0])))
        out = 1 - (1 - v) ** 2
        z = start[2] + (-79 - start[2]) * u - 29 * out
        ang = pitch0 - 100 * u - 257 * out              # ends flat on its side, one turn later
        R = Ry(-4 * u - 13 * out) @ Rx(ang)
        ground = -lowest_of(R, GUN)          # height at which this angle touches the ground
        y = ground if u >= 1 else start[1] * (1 - u) + ground * u + 4 * 11.5 * u * (1 - u)
        c = np.array([start[0] + 2 * u + 5 * out, y, z])
        g.place("rifle_mount", R, c - R @ GUN)
        g.world = {}
    return g


def corners(c):
    x = np.array([[(c["lo"], c["hi"])[i >> k & 1][k] for k in range(3)] for i in range(8)])
    return x if c["rot"] is None else (x - c["pivot"]) @ euler(c["rot"]).T + c["pivot"]


def lowest_of(R, about):
    """Lowest point of the rifle, turned by R about a point, relative to that point."""
    y = 0.0
    for c in CUBES:
        if c["bone"] in RIFLE_BONES:
            y = min(y, float(((corners(c) - about) @ R.T)[:, 1].min()))
    return y


ANIMS = {   # name: (function, seconds, loops, samples per second)
    "idle": (idle, 5.0, True, 10),
    "walk": (walk, WALK_LENGTH, True, 20),
    "raise_rifle": (raise_rifle, 2.0, False, 24),
    "aim": (aim, 3.0, True, 8),
    "fire": (fire, 1.1, False, 30),
    "reload": (reload, RELOAD, False, 24),
    "lower_rifle": (lower_rifle, 2.0, False, 24),
    "death": (death, DEATH, False, 24),
    "death_aiming": (death_aiming, DEATH_AIMING, False, 24),
}


STEP = .0001          # seconds between two keys that stand for a jump
NEXT = {"raise_rifle": "aim", "fire": "aim", "reload": "aim", "lower_rifle": "idle"}


def near(e, prev):
    """The same rotation written as the angles closest to the last key, so it never spins the long way."""
    best = None
    for alt in (e, np.array([e[0] + 180, 180 - e[1], e[2] + 180])):
        alt = prev + (alt - prev + 180) % 360 - 180
        if best is None or np.abs(alt - prev).sum() < np.abs(best - prev).sum():
            best = alt
    return best


def thin(ts, vs, tol):
    """Drops keys that a straight line between their neighbours already gives."""
    keep = [0, len(ts) - 1]
    stack = [(0, len(ts) - 1)]
    while stack:
        a, b = stack.pop()
        if b - a < 2:
            continue
        k = (ts[a + 1:b] - ts[a]) / (ts[b] - ts[a])
        err = np.abs(vs[a + 1:b] - (vs[a] + (vs[b] - vs[a]) * k[:, None])).max(1)
        i = int(err.argmax())
        if err[i] > tol:
            m = a + 1 + i
            keep.append(m)
            stack += [(a, m), (m, b)]
    return sorted(keep)


def bake(name):
    fn, length, loop, rate = ANIMS[name]
    n = int(round(length * rate))
    ts = np.linspace(0, length, n + 1)
    if name == "reload":                              # both sides of the swap, a moment apart
        ts = np.sort(np.append(ts[np.abs(ts - SWAP * length) > .01], [SWAP * length - STEP, SWAP * length]))
    follows = solve(ANIMS[NEXT[name]][0](0)) if name in NEXT else None
    if follows:
        ts = np.append(ts[:-1], [length - STEP, length])
    rows = []
    worst = 0
    for s in ts:
        q = fn(s / length)
        g = solve_death(q) if "death" in q else solve(q)
        worst = max(worst, g.stretch)
        rows.append(g)
    bones = {}
    for b in BONES:
        rot, pos, prev = [], [], np.zeros(3)
        for g in rows:
            prev = near(np.array(g.rot.get(b, np.zeros(3)), float), prev)
            rot.append(prev)
            pos.append(g.pos.get(b, np.zeros(3)))
        if follows:       # the last key writes the same turn with the angles the next animation starts from
            rot[-1] = near(rot[-1], near(np.array(follows.rot.get(b, np.zeros(3)), float), np.zeros(3)))
        rot, pos = np.array(rot), np.array(pos)
        if loop:
            rot[-1], pos[-1] = rot[0], pos[0]
        e = {}
        for key, vals, sign, tol in (("rotation", rot, (-1, -1, 1), .12), ("position", pos, (-1, 1, 1), .02)):
            if np.abs(vals).max() < .01:
                continue
            idx = thin(ts, vals, tol)
            if np.abs(vals - vals[0]).max() < .01:
                idx = [0]
            e[key] = {f"{round(float(ts[i]), 5)}": {"vector": [r3(v) + 0 for v in vals[i] * sign]} for i in idx}
        if e:
            bones[b] = e
    print(f"{name}: reach short by at most {worst:.2f} units")
    out = {"animation_length": length, "bones": bones}
    if loop:
        out = {"loop": True, **out}
    elif name in ("raise_rifle", "death", "death_aiming"):
        out = {"loop": "hold_on_last_frame", **out}
    return out


def main():
    here = os.path.dirname(os.path.abspath(__file__))
    out = sys.argv[1] if len(sys.argv) > 1 else os.path.join(here, "../src/main/resources/assets/scorched_skills")
    build()
    tex, glow = make_texture()
    for sub in ("geo/entity", "animations/entity", "textures/entity"):
        os.makedirs(os.path.join(out, sub), exist_ok=True)
    tex.save(os.path.join(out, f"textures/entity/{NAME}.png"), optimize=True)
    glow.save(os.path.join(out, f"textures/entity/{NAME}_glowmask.png"), optimize=True)
    with open(os.path.join(out, f"geo/entity/{NAME}.geo.json"), "w") as f:
        json.dump(geo_json(), f, separators=(",", ":"))
    anims = {"format_version": "1.8.0", "animations": {n: bake(n) for n in ANIMS}}
    with open(os.path.join(out, f"animations/entity/{NAME}.animation.json"), "w") as f:
        json.dump(anims, f, separators=(",", ":"))
    print(len(CUBES), "cubes,", len(BONES), "bones; walk speed",
          round(WALK_STRIDE / .64 / WALK_LENGTH / 16, 2), "blocks per second")


if __name__ == "__main__":
    main()
