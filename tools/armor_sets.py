"""The models and icons of the armor sets after the Paladin. Run armor_models.py, which calls this and says where everything goes."""
import math

from armor_models import HEAD, PIVOTS, TIERS, GeoModel, icons, spin, wave


DRAKE_SWEEP = 16


def back(name):
    """A back piece with a bone for each bonus."""
    m = GeoModel(name + '_back', 'regalia', {'root': [0, 14, 4]})
    for tier in range(1, TIERS + 1): m.bone(f'tier_{tier}', [0, 12, 5], 'root')
    return m


def flicker(size, phase):
    """Flames that jump up and down, several times per loop."""
    return lambda t: [1 - size * 0.3 * math.sin(2 * math.pi * (2 * t + phase)), 1 + size * math.sin(2 * math.pi * (3 * t + phase)), 1 - size * 0.3 * math.sin(2 * math.pi * (2 * t + phase))]


# Dragoon

def dragoon():
    a = GeoModel('dragoon', 'armor', PIVOTS)
    head, body = a.parts['armorHead'], a.parts['armorBody']

    # Drake Helm: a dragon's skull of plates, with the wearer behind its teeth.
    a.mid(head, 24.0, -4.5, 9.0, 8.4, 9.1, 'lacquer')
    a.mid(head, 32.2, -3.8, 6.6, 0.9, 8.2, 'iron')
    a.mid(head, 23.6, -4.8, 8.2, 5.0, 0.5, 'dark')
    a.mid(head, 27.6, -4.9, 7.6, 1.7, 0.5, 'dark')
    for k in (1, -1):
        a.cube(head, -3.5 if k > 0 else 0.7, 27.8, -5.15, 2.8, 1.1, 0.4, 'ember', [0, 0, 12 * k])                       # eyes
        a.cube(head, -5.1 if k > 0 else 0.2, 29.2, -6.2, 4.9, 1.3, 2.4, 'lacquer', [0, 14 * k, 13 * k], [0, 29.5, -5])    # brow
        a.cube(head, -5.2 if k > 0 else 0.3, 30.3, -6.0, 4.9, 0.5, 2.0, 'copper', [0, 14 * k, 13 * k], [0, 29.5, -5])
        a.cube(head, -2.9 if k > 0 else 0.1, 25.6, -8.4, 2.8, 1.9, 4.2, 'lacquer', [-8, 9 * k, 0], [0, 26.5, -4.6])        # snout
        a.cube(head, -2.4 if k > 0 else 1.3, 27.2, -8.0, 1.1, 0.7, 1.6, 'iron', [-8, 9 * k, 0], [0, 26.5, -4.6])          # nostrils
        a.cube(head, -2.15 if k > 0 else 1.55, 27.4, -8.2, 0.6, 0.4, 0.5, 'ember', [-8, 9 * k, 0], [0, 26.5, -4.6])
        for i in range(3): a.cube(head, -2.8 + 0.1 * i if k > 0 else 2.3 - 0.1 * i, 24.5 + 0.1 * i, -8.0 + 1.35 * i, 0.5, 1.3 - 0.2 * i, 0.5, 'ivory', [-8, 9 * k, 0], [0, 26.5, -4.6])
        a.cube(head, -1.5 if k > 0 else 1.0, 24.6, -8.3, 0.5, 1.1, 0.5, 'ivory', [-8, 0, 0], [0, 26.5, -4.6])
        a.cube(head, -5.3 if k > 0 else 4.3, 23.4, -4.2, 1.0, 5.4, 4.6, 'iron')                                           # cheeks
        a.cube(head, -5.6 if k > 0 else 4.9, 24.2, -3.4, 0.7, 0.5, 2.8, 'ember')
        a.cube(head, -5.6 if k > 0 else 4.9, 25.4, -3.2, 0.7, 0.5, 2.4, 'ember')
        for i, (up, long) in enumerate(((-32, 6.4), (-12, 5.6), (10, 4.4))):                                               # fins behind the cheeks
            a.cube(head, -5.4 if k > 0 else 4.9, 27.9 - 1.5 * i, -0.6, 0.5, 1.5, long, 'lacquer', [up, -16 * k, 0], [-5.1 * k, 28.6 - 1.5 * i, -0.4])
            a.cube(head, -5.5 if k > 0 else 4.8, 29.2 - 1.5 * i, -0.6, 0.7, 0.4, long + 0.8, 'copper', [up, -16 * k, 0], [-5.1 * k, 28.6 - 1.5 * i, -0.4])
    a.mid(head, 29.2, -7.2, 1.3, 2.4, 3.2, 'copper', turn=[-24, 0, 0])                                                    # ridge
    a.mid(head, 27.2, -8.3, 0.9, 0.8, 3.8, 'copper', turn=[-8, 0, 0])
    for i in range(4): a.mid(head, 31.9 - 0.75 * i * i * 0.4, -3.6 + 2.2 * i, 1.1, 2.3 - 0.25 * i, 2.0, 'copper' if i % 2 else 'iron', turn=[34 + 9 * i, 0, 0])
    a.mid(head, 25.4, 4.4, 1.3, 6.4, 1.0, 'copper')
    for i in range(3): a.mid(head, 25.6 + 2.1 * i, 4.6, 0.9, 1.9, 2.6, 'iron', turn=[38, 0, 0])
    for i in range(3): a.pair(head, 1.5, 26.2 + 1.6 * i, 4.5, 2.0, 0.5, 0.4, 'ember')
    jaw = a.bone('jaw', [0, 24.8, -3.6], 'armorHead')
    a.mid(jaw, 22.9, -7.4, 4.6, 1.0, 3.8, 'iron')
    a.mid(jaw, 22.6, -7.9, 2.6, 0.9, 1.4, 'copper')
    a.pair(jaw, 2.0, 23.8, -7.4, 0.5, 1.0, 0.5, 'ivory')
    a.pair(jaw, 2.2, 23.0, -5.0, 1.8, 1.2, 1.4, 'iron')
    a.mid(jaw, 23.7, -6.6, 2.8, 0.4, 2.6, 'ember')                                                                        # fire in the throat
    for i in range(3): a.mid(head, 23.4 - i * 0.8, 3.4 + i * 0.7, 8.6 - i * 0.6, 1.5, 1.7, 'copper' if i % 2 else 'lacquer', turn=[-14 - 6 * i, 0, 0])

    # Furnaceheart Cuirass: a reactor held by claws, over a belly of scales.
    a.mid(body, 11.6, -2.4, 8.8, 12.7, 4.8, 'dark')
    a.mid(body, 17.0, -3.0, 9.0, 6.8, 6.0, 'iron')
    for i in range(4): a.mid(body, 11.8 + 1.45 * i, -3.5 - 0.12 * i, 6.0 + 0.5 * i, 1.6, 1.2, 'copper' if i % 2 else 'iron', turn=[-9, 0, 0])
    for k in (1, -1):
        a.cube(body, -4.8 if k > 0 else 1.0, 17.2, -4.5, 3.8, 6.4, 1.7, 'lacquer', [0, 17 * k, -5 * k], [0, 20, -3.6])
        a.cube(body, -5.0 if k > 0 else 0.8, 16.7, -4.7, 4.2, 0.7, 2.0, 'copper', [0, 17 * k, -5 * k], [0, 20, -3.6])
        for i in range(3): a.cube(body, -4.9 if k > 0 else 4.1, 12.2 + 1.7 * i, -2.7, 0.8, 1.6, 5.4, 'scales', [0, 0, 8 * k])
        a.cube(body, -4.8 if k > 0 else 0.4, 22.8, -3.8, 4.4, 1.3, 7.4, 'copper', [0, 0, 9 * k], [0, 23, 0])               # collar
        a.cube(body, -5.0 if k > 0 else 4.1, 23.2, -1.0, 0.9, 3.4, 4.2, 'lacquer', [-10, 0, 16 * k])
        for turn in (38, 90, 142):                                                                                        # claws around the core
            a.cube(body, -0.45, 21.6, -5.6, 0.9, 1.9, 0.9, 'copper', [0, 0, turn * k], [0, 19.6, -5.2])
            a.cube(body, -0.3, 20.7, -6.1, 0.6, 1.4, 0.6, 'ivory', [0, 0, turn * k], [0, 19.6, -5.2])
    a.drum(body, (0, 19.6, -4.4), 1.4, 5.0, 'iron', 'z')
    a.drum(body, (0, 19.6, -4.7), 1.2, 3.9, 'dark', 'z')
    core = a.bone('core', [0, 19.6, -5.2], 'armorBody')
    a.drum(core, (0, 19.6, -5.0), 1.1, 2.8, 'ember', 'z')
    shutter = a.bone('shutter', [0, 19.6, -5.6], 'armorBody')
    a.circle(shutter, (0, 19.6, -5.5), 1.5, 0.5, 0.5, 6, 'copper', part=0.6)
    for turn in (0, 60, 120): a.mid(shutter, 17.9, -5.65, 0.35, 3.4, 0.25, 'iron', turn=[0, 0, turn])
    for i in range(3): a.pair(body, 2.4, 13.4 + 1.3 * i, -4.0, 1.2, 0.35, 0.5, 'ember')                                   # vents
    a.mid(body, 10.5, -3.2, 9.2, 1.9, 6.4, 'leather')
    a.mid(body, 10.0, -3.9, 3.4, 2.6, 0.9, 'copper')
    a.mid(body, 10.6, -4.1, 1.8, 1.0, 0.4, 'ember')
    a.mid(body, 14.6, 2.6, 6.6, 8.2, 1.1, 'lacquer')
    for i in range(4): a.mid(body, 13.2 + 2.6 * i, 3.4, 1.5, 1.9, 1.4, 'copper', turn=[30, 0, 0])                         # spine

    # Arms: a dragon's head on each shoulder, whose jaw moves, over scales and clawed gauntlets.
    a.sides('Arm', -8.4, 14.0, -2.4, 4.7, 10.4, 4.8, 'scales')
    a.sides('Arm', -8.9, 18.6, -3.0, 4.9, 2.8, 6.0, 'iron', [0, 0, -10])
    a.bones_on_sides('drake_%', [-7, 23, 0], 'armor%Arm', [0, 10, -12])
    a.sides('drake_%', -10.2, 21.6, -3.2, 6.2, 3.6, 6.8, 'lacquer')                       # skull
    a.sides('drake_%', -9.2, 22.4, -6.4, 4.2, 2.0, 3.4, 'lacquer')                        # snout
    a.sides('drake_%', -8.9, 24.2, -5.8, 3.6, 0.6, 2.8, 'copper')
    a.sides('drake_%', -8.8, 22.9, -6.6, 0.8, 0.7, 0.3, 'ember')
    a.sides('drake_%', -6.2, 22.9, -6.6, 0.8, 0.7, 0.3, 'ember')
    a.sides('drake_%', -10.45, 23.4, -2.8, 0.4, 0.8, 2.0, 'ember', [-14, 0, 0])           # eye
    a.sides('drake_%', -10.6, 24.5, -3.4, 6.6, 0.9, 3.6, 'copper', [-12, 0, 0])
    for z in (-6.2, -4.9): a.sides('drake_%', -9.35, 21.5, z, 0.45, 1.1, 0.5, 'ivory')
    for x in (-9.4, -5.6):
        a.sides('drake_%', x, 24.4, 1.4, 1.1, 1.1, 3.6, 'iron', [-34, 0, 0])                # horns
        a.sides('drake_%', x + 0.2, 26.4, 3.8, 0.7, 0.7, 2.8, 'copper', [-52, 0, 0])
    a.sides('drake_%', -7.7, 25.0, -0.4, 0.8, 1.8, 3.0, 'copper', [30, 0, 0])
    a.bones_on_sides('drake_jaw_%', [-7.1, 21.6, -2.2], 'drake_%')
    a.sides('drake_jaw_%', -9.0, 20.4, -5.8, 3.8, 1.0, 4.6, 'iron')
    a.sides('drake_jaw_%', -8.6, 21.3, -5.0, 3.0, 0.4, 3.6, 'ember')
    a.sides('drake_jaw_%', -9.0, 21.2, -5.7, 0.4, 0.8, 0.5, 'ivory')
    a.sides('drake_jaw_%', -5.6, 21.2, -5.7, 0.4, 0.8, 0.5, 'ivory')
    a.sides('Arm', -8.7, 11.8, -2.7, 5.2, 4.8, 5.4, 'lacquer')
    a.sides('Arm', -8.9, 16.0, -2.9, 5.6, 0.9, 5.8, 'copper')
    a.sides('Arm', -9.2, 12.6, -1.0, 0.6, 3.0, 0.6, 'ember')
    for i in range(3):
        a.sides('Arm', -9.8 - 0.5 * i, 13.0 + 1.3 * i, 1.0 + 0.2 * i, 1.6, 1.0, 2.4 + 0.5 * i, 'iron', [-36, 0, 0])         # blades on the forearm
        a.sides('Arm', -8.6 + 1.6 * i, 10.4, -3.2, 0.8, 2.0, 0.9, 'ivory', [10, 0, 0])                                      # talons
        a.sides('Arm', -8.7 + 1.6 * i, 12.1, -3.2, 1.0, 1.0, 1.0, 'copper')

    # Legs and boots: tassets of scales, a horned knee, and talons that glow from below.
    a.sides('Leg', -4.3, 3.0, -2.35, 4.25, 9.0, 4.7, 'dark')
    a.sides('Leg', -4.5, 6.6, -2.75, 4.4, 5.0, 5.4, 'scales')
    for i in range(3): a.sides('Leg', -5.0 - 0.25 * i, 9.8 - 1.7 * i, -2.7, 1.0, 2.4, 5.4, 'copper' if i == 2 else 'lacquer', [0, 0, 9 + 3 * i])
    a.sides('Leg', -4.1, 7.6, -3.4, 3.8, 3.8, 0.9, 'lacquer', [6, 0, 0])
    a.sides('Leg', -4.0, 4.4, -3.6, 3.5, 2.9, 1.6, 'copper')
    a.sides('Leg', -2.8, 5.4, -5.0, 1.1, 1.1, 2.2, 'ivory', [28, 0, 0])
    a.sides('Leg', -3.9, 3.2, -3.0, 3.3, 1.2, 0.9, 'iron')
    a.sides('Boot', -4.4, 0.0, -2.6, 4.3, 5.4, 5.2, 'iron')
    a.sides('Boot', -4.6, 4.5, -2.9, 4.5, 1.4, 5.8, 'copper', [4, 0, 0])
    a.sides('Boot', -3.7, 1.8, -3.3, 2.9, 3.0, 1.0, 'lacquer')
    a.sides('Boot', -4.5, 0.0, -3.4, 4.45, 0.8, 6.2, 'dark')
    a.sides('Boot', -4.65, 0.25, -2.8, 4.6, 0.35, 5.4, 'ember')
    for i in range(3):
        a.sides('Boot', -4.3 + 1.45 * i, 0.3, -5.0, 1.2, 1.7, 2.4, 'lacquer')
        a.sides('Boot', -4.1 + 1.45 * i, 0.0, -6.4, 0.8, 1.0, 1.8, 'ivory', [-12, 0, 0])
    a.sides('Boot', -2.7, 1.2, 2.2, 1.0, 1.0, 2.8, 'ivory', [-24, 0, 0])
    a.bones_on_sides('ankle_%', [-4.6, 3.4, 0.4], 'armor%Boot', [0, 16, 0])
    for i, (up, long) in enumerate(((-48, 4.0), (-22, 3.4))): a.sides('ankle_%', -4.95 - 0.1 * i, 2.9, 0.6, 0.4, 1.2, long, 'copper' if i else 'lacquer', [up, 0, 0], [-4.8, 3.4, 0.4])

    moves = {'core': {'scale': wave(0.1, 0.1, 0.1, start=(1, 1, 1))}, 'shutter': {'rotation': spin(2, 360)},
             'jaw': {'rotation': wave(5, 0, 0, start=(4, 0, 0))}}
    for side, k in (('Right', 1), ('Left', -1)):
        moves['drake_' + side] = {'rotation': wave(2, 3 * k, 0, phase=0.2 * k)}
        moves['drake_jaw_' + side] = {'rotation': wave(9, 0, 0, phase=0.15 + 0.2 * k, start=(8, 0, 0))}
        moves['ankle_' + side] = {'rotation': wave(3, 7 * k, 0)}
    a.loop('idle', 4.0, moves)
    a.save()


def dragoon_back():
    """Mechanical dragon wings. Their struts pass behind the Paladin's wings and through the clear ring in the middle of the
    Hexslinger's circle, between the cylinder and the first line, and only then open to the sides."""
    m = back('dragoon')
    one = m.parts['tier_1']
    x, y, near, far = 2.75, 20.0, 5.6, 13.0
    moves, fast = {}, {}

    # The harness, and a jet between the struts.
    m.mid(one, 17.6, 4.8, 4.4, 4.8, 1.3, 'lacquer')
    m.drum(one, (0, 20.0, 6.3), 2.0, 3.0, 'iron', 'z')
    m.drum(one, (0, 20.0, 7.3), 0.6, 2.2, 'ember', 'z')

    m.bones_on_sides('strut_%', [-x, y, near], 'root')
    m.sides('strut_%', -x - 0.55, y - 0.55, near, 1.1, 1.1, far - near, 'iron')
    m.sides('strut_%', -x - 0.2, y - 0.7, near + 1, 0.4, 1.4, far - near - 2, 'ember')
    for z in (near - 0.2, near + 2.4, far - 1.6): m.sides('strut_%', -x - 0.75, y - 0.75, z, 1.5, 1.5, 1.0, 'copper')
    m.bones_on_sides('piston_%', [-x + 0.9, y - 0.9, near + 1], 'strut_%')
    m.sides('piston_%', -x + 0.5, y - 1.3, near + 1.4, 0.7, 0.7, 3.4, 'copper')

    # Everything on the wing is built hanging straight down from (x, height) and then turned outward by an angle.
    m.bones_on_sides('fold_%', [-x, y, far], 'strut_%', [0, DRAKE_SWEEP, 0])
    m.sides('fold_%', -x - 1.2, y - 1.2, far - 1.1, 2.4, 2.4, 2.2, 'iron')
    m.sides('fold_%', -x - 0.7, y - 0.7, far - 1.4, 1.4, 1.4, 2.8, 'ember')

    def limb(name, top, length, thick, parent, base, angle):
        m.bones_on_sides(name, [-x, top, far], parent, [0, 0, angle - base])
        m.sides(name, -x - thick / 2, top - length, far - 0.7, thick, length, 1.4, 'iron')
        m.sides(name, -x - thick / 2 - 0.3, top - length * 0.88, far - 0.95, thick + 0.1, length * 0.7, 1.9, 'lacquer')
        m.sides(name, -x + thick / 2 - 0.1, top - length * 0.9, far - 0.35, 0.6, length * 0.76, 0.7, 'copper')       # a rod along it
        m.sides(name, -x - 0.25, top - length * 0.8, far - 1.1, 0.5, length * 0.55, 2.2, 'ember')
        m.sides(name, -x - 1.05, top - 1.05, far - 1.0, 2.1, 2.1, 2.0, 'copper')
        m.sides(name, -x - 0.55, top - 0.55, far - 1.25, 1.1, 1.1, 2.5, 'ember')

    def finger(name, top, length, parent, base, angle, gap, layer, phase):
        """A bony rod with a sheet of plates that reaches toward the next one below it, "gap" degrees away."""
        z = far + 0.28 * layer
        m.bones_on_sides(name, [-x, top, z], parent, [0, 0, angle - base])
        m.sides(name, -x - 0.45, top - length * 0.6, z - 0.45, 0.9, length * 0.6, 0.9, 'iron')
        m.sides(name, -x - 0.3, top - length * 0.94, z - 0.3, 0.6, length * 0.36, 0.6, 'copper')
        m.sides(name, -x - 0.65, top - length * 0.62, z - 0.65, 1.3, 1.1, 1.3, 'copper')
        m.sides(name, -x - 0.3, top - length - 0.9, z - 0.3, 0.6, 1.6, 0.6, 'ivory', [0, 0, 14])
        steps = 5
        for i in range(steps):
            low, high = 0.08 + 0.84 * i / steps, 0.08 + 0.84 * (i + 1) / steps
            wide = length * (low + high) / 2 * math.tan(math.radians(gap)) * 1.06
            if i == steps - 1: wide *= 0.6                                       # the scalloped edge
            m.sides(name, -x, top - length * high, z - 0.1 - 0.02 * (i % 2), round(wide, 1), round(length * (high - low) + 0.15, 1), 0.2, 'membrane')
        for side, k in (('Right', 1), ('Left', -1)):
            moves[name.replace('%', side)] = {'rotation': wave(0, 0, 1.6 * k, phase=phase)}
            fast[name.replace('%', side)] = {'rotation': wave(0, 0, 4 * k, phase=phase, start=(0, 0, 3 * k))}

    def jet(name, top, parent, size, phase):
        """A burner on a joint, blowing backward."""
        m.bones_on_sides(name, [-x, top, far + 1.4], parent, [0, -DRAKE_SWEEP - 10, 0])
        m.sides(name, -x - size / 2, top - size / 2, far + 0.8, size, size, 1.8, 'copper')
        m.sides(name, -x - size * 0.35, top - size * 0.35, far + 2.4, size * 0.7, size * 0.7, 0.5, 'ember')
        flame = name.replace('jet', 'flame')
        m.bones_on_sides(flame, [-x, top, far + 2.8], name)
        for part, (wide, at, long) in enumerate(((0.6, 2.8, 1.6), (0.4, 4.3, 1.6), (0.2, 5.8, 1.2))):
            m.sides(flame, -x - size * wide / 2, top - size * wide / 2, far + at, round(size * wide, 2), round(size * wide, 2), long, 'ember')
        for side, k in (('Right', 1), ('Left', -1)):
            still = flicker(0.3, phase + 0.1 * k)
            moves[flame.replace('%', side)] = {'scale': lambda t, f=still: [f(t)[0], f(t)[0], f(t)[1]]}
            fast[flame.replace('%', side)] = {'scale': lambda t, f=still: [f(t)[0] * 1.15, f(t)[0] * 1.15, f(t)[1] * 2.0]}

    # Two pieces: short wings. Four: the forearm and longer fingers. Six: the hand, the full span, and jets.
    limb('tier_1_arm_%', y, 7.0, 1.5, 'fold_%', 0, 132)
    for i, (angle, length, gap) in enumerate(((22, 9.5, 24), (44, 10.5, 23), (66, 11.0, 23))):
        finger(f'tier_1_finger_{i + 1}_%', y - 6.4, length, 'tier_1_arm_%', 132, angle, gap, i + 1, -0.05 * i)
    limb('tier_2_arm_%', y - 7.0, 9.0, 1.3, 'tier_1_arm_%', 132, 112)
    for i, (angle, length, gap) in enumerate(((36, 14.5, 26), (56, 16.0, 21), (76, 16.5, 21))):
        finger(f'tier_2_finger_{i + 1}_%', y - 15.4, length, 'tier_2_arm_%', 112, angle, gap, i + 4, -0.15 - 0.05 * i)
    m.sides('tier_2_arm_%', -x - 0.85, y - 18.8, far - 0.45, 0.9, 3.8, 0.9, 'ivory', [0, 0, 48], [-x - 0.4, y - 15.4, far])                          # thumb
    limb('tier_3_arm_%', y - 16.0, 7.0, 1.1, 'tier_2_arm_%', 112, 134)
    for i, (angle, length, gap) in enumerate(((82, 18.5, 27), (101, 19.0, 20), (120, 17.0, 20), (140, 13.5, 21))):
        finger(f'tier_3_finger_{i + 1}_%', y - 22.4, length, 'tier_3_arm_%', 134, angle, gap, i + 7, -0.3 - 0.05 * i)
    m.sides('tier_3_arm_%', -x - 0.85, y - 25.6, far - 0.45, 0.9, 3.6, 0.9, 'ivory', [0, 0, 44], [-x - 0.4, y - 22.4, far])
    jet('tier_3_jet_1_%', y, 'fold_%', 2.6, 0.0)
    jet('tier_3_jet_2_%', y - 7.0, 'tier_1_arm_%', 2.4, 0.3)
    jet('tier_3_jet_3_%', y - 16.0, 'tier_2_arm_%', 2.0, 0.6)

    for side, k in (('Right', 1), ('Left', -1)):
        # Only the part behind the circle moves far.
        moves['fold_' + side] = {'rotation': wave(0, 5 * k, 0, phase=0.25)}
        fast['fold_' + side] = {'rotation': wave(0, 12 * k, 0, phase=0.25, start=(0, -8 * k, 0))}
        moves['piston_' + side] = {'position': wave(0, 0, 0.7, phase=0.25)}
        fast['piston_' + side] = {'position': wave(0, 0, 1.0, phase=0.25)}
        for tier, size, phase in ((1, 3, 0), (2, 3.5, -0.12), (3, 4, -0.24)):
            moves[f'tier_{tier}_arm_{side}'] = {'rotation': wave(0, 0, size * k, phase=phase)}
            fast[f'tier_{tier}_arm_{side}'] = {'rotation': wave(0, 0, 2.4 * size * k, phase=phase, start=(0, 0, 3 * k))}
    m.loop('idle', 5.0, moves)
    m.loop('move', 1.4, fast)
    m.unfold()
    m.save()


def dragoon_head():
    """Horns that grow out of the helmet, with fire along them and between them."""
    h = GeoModel('dragoon_head', 'regalia', {'crown': [0, 31, 0]})
    moves = {}

    def flame(name, parent, at, size, phase, turn=None):
        x, y, z = at
        h.bones_on_sides(name, [-x, y, z], parent, turn)
        for wide, low, high in ((1.0, 0, 1.3), (0.7, 1.2, 1.3), (0.35, 2.4, 1.2)):
            h.sides(name, -x - size * wide / 2, y + size * low, z - size * wide / 2, round(size * wide, 2), round(size * high, 2), round(size * wide, 2), 'ember')
        for side, k in (('Right', 1), ('Left', -1)): moves[name.replace('%', side)] = {'scale': flicker(0.32, phase + 0.17 * k)}

    # Each piece is turned from the one before it: out, back and then up again.
    x, y, z, parent = 4.4, 31.0, -1.6, 'crown'
    for i, (length, wide, turn) in enumerate(((3.2, 2.8, [26, 0, -58]), (3.4, 2.4, [20, 0, 8]), (3.4, 2.0, [6, 0, 20]), (3.2, 1.5, [-22, 0, 20]), (3.0, 1.0, [-24, 0, 10]))):
        name = f'horn_{i + 1}_%'
        h.bones_on_sides(name, [-x, y, z], parent, turn)
        h.sides(name, -x - wide / 2, y, z - wide / 2, wide, length, wide, 'iron' if i < 4 else 'ivory')
        h.sides(name, -x - wide / 2 - 0.2, y - 0.1, z - wide / 2 - 0.2, round(wide + 0.4, 2), 0.7, round(wide + 0.4, 2), 'copper')
        if i < 4: h.sides(name, -x - wide / 2 - 0.12, y + 0.9, z - 0.25, round(wide + 0.24, 2), length - 1.2, 0.5, 'ember')
        if i in (1, 2, 3): flame(f'fire_{i}_%', name, (x, y + length * 0.5, z + wide / 2), 1.0 + 0.1 * i, 0.31 * i, [38, 0, 0])
        moves.update({name.replace('%', side): {'rotation': wave(0.8, 0, 0.8 * k, phase=-0.08 * i)} for side, k in (('Right', 1), ('Left', -1))})
        y, parent = y + length, name
    flame('fire_4_%', parent, (x, y - 0.4, z), 1.3, 0.9)

    # A mane of fire down the middle, and sparks that rise from the horns and go out.
    for i in range(4):
        size, low, back_ = 1.5 - 0.16 * i, 33.2 - 0.35 * i, -2.2 + 2.0 * i
        name = f'mane_{i + 1}'
        h.bone(name, [0, low, back_], 'crown', [18 + 12 * i, 0, 0])
        for wide, up, high in ((1.0, 0, 1.3), (0.7, 1.2, 1.3), (0.35, 2.4, 1.1)):
            h.mid(h.parts[name], low + size * up, back_ - size * wide / 2, round(size * wide, 2), round(size * high, 2), round(size * wide, 2), 'ember')
        moves[name] = {'scale': flicker(0.3, 0.4 * i)}
    for i in range(6):
        name, k = f'spark_{i + 1}', -1 if i % 2 else 1
        at = [k * (5.5 + 0.5 * i), 35.0 + 0.4 * i, 1.0 + 0.5 * (i % 3)]
        h.bone(name, at, 'crown')
        h.cube(h.parts[name], at[0] - 0.25, at[1] - 0.25, at[2] - 0.25, 0.5, 0.5, 0.5, 'ember')
        rise = lambda t, i=i: (t * 2 + i / 6) % 1
        moves[name] = {'position': lambda t, f=rise, k=k: [0.8 * k * math.sin(6 * f(t)), 7 * f(t), 2 * f(t)], 'scale': lambda t, f=rise: [max(0.02, math.sin(math.pi * f(t)))] * 3}
    h.loop('idle', 3.0, moves)
    h.appear('crown')
    h.save()


# Stormrider

def stormrider():
    a = GeoModel('stormrider', 'armor', PIVOTS)
    head, body = a.parts['armorHead'], a.parts['armorBody']

    # Storm Kabuto: a ribbed bowl, a neck guard of laced plates that flares out, and a demon's mask.
    a.mid(head, 28.4, -4.6, 9.2, 3.6, 9.4, 'indigo')
    a.mid(head, 31.7, -3.9, 7.8, 1.3, 8.0, 'indigo')
    a.mid(head, 32.8, -2.8, 5.4, 0.9, 5.8, 'indigo')
    a.drum(head, (0, 33.9, 0), 0.7, 2.2, 'brass', 'y')
    a.drum(head, (0, 34.4, 0), 0.7, 1.1, 'blue', 'y')
    for x in (-3.0, 0, 3.0): a.mid(head, 28.6, 4.5, 0.6, 3.6, 0.5, 'brass') if not x else a.cube(head, x - 0.25, 28.6, 4.5, 0.5, 3.4, 0.5, 'brass')
    for x in (-2.6, 2.6): a.cube(head, x - 0.25, 31.8, -4.2, 0.5, 1.5, 8.6, 'brass')
    a.mid(head, 28.2, -4.9, 9.8, 0.9, 10.0, 'brass')
    a.mid(head, 28.6, -7.2, 8.8, 0.7, 3.0, 'indigo', turn=[-14, 0, 0])                                              # peak
    a.mid(head, 28.3, -7.5, 9.0, 0.5, 0.6, 'brass', turn=[-14, 0, 0])
    a.drum(head, (0, 30.9, -5.0), 0.8, 2.6, 'brass', 'z')                                                             # crest
    a.drum(head, (0, 30.9, -5.4), 0.5, 1.5, 'blue', 'z')
    a.mid(head, 23.8, -4.4, 8.4, 4.8, 0.7, 'dark')
    for k in (1, -1):
        a.cube(head, -3.4 if k > 0 else 0.9, 26.9, -4.75, 2.5, 0.8, 0.4, 'blue', [0, 0, 11 * k])                      # eyes
        a.cube(head, -3.9 if k > 0 else 0.4, 27.6, -5.3, 3.5, 0.8, 0.9, 'iron', [0, 0, 15 * k])                       # frown
        a.cube(head, -3.7 if k > 0 else 1.5, 25.2, -5.3, 2.2, 1.4, 1.0, 'iron', [0, 0, -10 * k])                      # cheeks
        a.cube(head, -3.9 if k > 0 else 0.6, 24.7, -5.7, 3.3, 0.6, 0.5, 'ivory', [0, 0, -13 * k])                     # moustache
        a.cube(head, -2.3 if k > 0 else 1.8, 23.3, -5.7, 0.5, 1.4, 0.5, 'ivory')                                      # tusks
        a.cube(head, -6.0 if k > 0 else 4.4, 27.7, -4.9, 1.6, 2.8, 0.7, 'indigo', [0, -24 * k, 0])                    # flaps turned back
        a.cube(head, -5.7 if k > 0 else 4.7, 28.5, -5.2, 1.0, 1.0, 0.4, 'blue', [0, -24 * k, 0])
        for i in range(3):
            a.cube(head, -5.2 - 0.9 * i if k > 0 else 4.5 + 0.9 * i, 26.4 - 1.6 * i, -3.0 + 0.3 * i, 0.7, 2.1, 7.6 + 0.6 * i, 'lacing', [0, 0, -24 * k])
    a.mid(head, 24.9, -5.6, 1.3, 1.9, 1.3, 'iron')
    a.mid(head, 23.3, -5.2, 5.0, 1.0, 1.0, 'iron')
    a.mid(head, 23.95, -5.15, 3.4, 0.7, 0.4, 'blue')                                                                  # lightning behind the teeth
    for i in range(3): a.mid(head, 26.4 - 1.6 * i, 4.4 + 0.9 * i, 9.6 + 1.7 * i, 2.1, 0.7, 'lacing', turn=[-24, 0, 0])

    # Dynamo Domaru: a laced cuirass with a coil for its crest, a rope belt and skirt plates.
    a.mid(body, 11.6, -2.3, 8.5, 12.7, 4.6, 'dark')
    a.mid(body, 12.2, -3.0, 9.0, 5.6, 6.0, 'lacing')
    a.mid(body, 17.4, -3.3, 9.0, 5.8, 6.6, 'indigo')
    a.mid(body, 17.0, -3.5, 9.3, 0.7, 7.0, 'brass')
    a.pair(body, 2.2, 22.6, -3.2, 2.0, 1.6, 6.4, 'indigo')                                                            # shoulder straps
    a.pair(body, 2.7, 22.2, -3.7, 1.0, 1.4, 0.6, 'brass')
    a.mid(body, 23.4, 1.8, 7.6, 1.8, 1.4, 'indigo', turn=[-10, 0, 0])
    a.drum(body, (0, 20.0, -3.5), 1.0, 4.4, 'brass', 'z')
    coil = a.bone('coil', [0, 20.0, -4.0], 'armorBody')
    a.drum(coil, (0, 20.0, -3.9), 0.8, 3.4, 'dark', 'z')
    tomoe(a, coil, (0, 20.0, -4.4), 1.5, 0.4, 'blue')
    for i in range(3): a.pair(body, 2.7, 17.9 + 1.1 * i, -3.6, 1.4, 0.35, 0.4, 'blue')
    a.mid(body, 10.7, -3.2, 9.4, 1.8, 6.4, 'cord')                                                                    # rope belt
    a.mid(body, 10.3, -4.1, 2.6, 2.4, 1.2, 'cord')
    for k in (1, -1): a.cube(body, -1.6 if k > 0 else 0.8, 7.6, -4.0, 0.8, 3.2, 0.6, 'cord', [0, 0, 12 * k])
    a.mid(body, 13.2, 2.6, 6.8, 9.6, 1.0, 'indigo')
    a.drum(body, (0, 18.8, 3.6), 0.6, 4.0, 'brass', 'z')
    a.drum(body, (0, 18.8, 3.8), 0.6, 3.2, 'skin', 'z')
    tomoe(a, body, (0, 18.8, 4.1), 1.4, 0.3, 'mark')
    a.cube(body, 4.4, 9.4, -5.4, 0.9, 1.3, 13.0, 'dark', [14, 0, 0])                                                  # sheaths at the hip
    a.cube(body, 4.2, 9.2, -5.8, 1.3, 1.7, 0.7, 'brass', [14, 0, 0])
    a.cube(body, 4.5, 9.5, -9.6, 0.7, 1.1, 3.8, 'cord', [14, 0, 0], [4.85, 10, 1.1])

    # Arms: large laced shoulder plates that sway, and coils on the sleeves.
    a.sides('Arm', -8.3, 14.0, -2.35, 4.5, 10.3, 4.7, 'storm')
    a.sides('Arm', -8.8, 22.6, -2.8, 5.0, 1.8, 5.6, 'indigo', [0, 0, -12])
    a.bones_on_sides('sode_%', [-8.4, 24.0, 0], 'armor%Arm', [0, 0, -10])
    a.sides('sode_%', -9.9, 23.0, -4.0, 1.6, 1.5, 8.0, 'indigo')
    a.sides('sode_%', -10.1, 22.7, -4.2, 2.0, 0.5, 8.4, 'brass')
    for i in range(4): a.sides('sode_%', -9.9 - 0.25 * i, 20.7 - 1.9 * i, -4.0, 0.9, 2.3, 8.0, 'lacing')
    a.sides('sode_%', -10.9, 14.6, -4.1, 1.1, 0.6, 8.2, 'brass')
    a.sides('sode_%', -10.5, 20.0, -1.0, 0.6, 2.0, 2.0, 'brass', [45, 0, 0])
    a.sides('sode_%', -10.7, 20.4, -0.6, 0.6, 1.2, 1.2, 'blue', [45, 0, 0])
    a.sides('Arm', -8.6, 11.8, -2.6, 5.0, 5.2, 5.2, 'indigo')
    a.sides('Arm', -9.0, 12.4, -1.5, 0.7, 4.0, 3.0, 'lacing')
    a.sides('Arm', -9.2, 12.0, -0.3, 0.6, 5.2, 0.6, 'blue')
    for y in (12.2, 15.8): a.sides('Arm', -8.8, y, -2.8, 5.4, 0.7, 5.6, 'brass')

    # Legs: skirt plates that swing over laced thighs. Boots: sandals on springs.
    a.sides('Leg', -4.3, 3.0, -2.35, 4.25, 9.0, 4.7, 'dark')
    a.sides('Leg', -4.4, 4.6, -2.7, 4.35, 4.0, 5.4, 'lacing')
    a.bones_on_sides('skirt_%', [-2.2, 11.4, -2.6], 'armor%Leg')
    for i in range(3): a.sides('skirt_%', -4.5, 9.4 - 1.8 * i, -3.5 - 0.35 * i, 4.4, 2.2, 0.8, 'lacing')
    a.sides('skirt_%', -4.6, 5.4, -4.4, 4.6, 0.5, 1.0, 'brass')
    a.bones_on_sides('skirt_side_%', [-4.4, 11.4, 0], 'armor%Leg', [0, 0, -9])
    for i in range(3): a.sides('skirt_side_%', -5.2 - 0.2 * i, 9.4 - 1.8 * i, -2.8, 0.8, 2.2, 5.6, 'lacing')
    a.sides('skirt_side_%', -5.8, 5.4, -2.9, 1.0, 0.5, 5.8, 'brass')
    a.sides('Leg', -4.4, 8.0, 2.4, 4.3, 3.6, 0.9, 'lacing', [6, 0, 0])
    a.sides('Leg', -3.7, 3.4, -3.3, 2.9, 1.9, 1.0, 'indigo')
    a.sides('Boot', -4.35, 1.4, -2.5, 4.25, 4.2, 5.0, 'dark')
    a.sides('Boot', -4.1, 1.7, -3.2, 3.8, 4.0, 1.0, 'indigo')
    for x in (-3.6, -2.4, -1.2): a.sides('Boot', x, 1.9, -3.5, 0.4, 3.6, 0.5, 'brass')
    a.sides('Boot', -4.6, 4.9, -2.8, 4.5, 0.8, 5.6, 'brass')
    a.sides('Boot', -4.0, 1.4, -4.4, 3.6, 1.6, 2.2, 'dark')
    a.sides('Boot', -4.1, 1.5, -3.7, 3.8, 1.7, 0.6, 'cord')
    a.sides('Boot', -4.5, 0.9, -4.7, 4.45, 0.6, 7.7, 'leather')
    for z in (-3.2, 0.9): a.sides('Boot', -4.4, 0.0, z, 4.2, 0.9, 1.0, 'leather')
    a.bones_on_sides('spring_%', [-2.2, 0.4, -0.9], 'armor%Boot')
    a.sides('spring_%', -3.6, 0.1, -1.9, 2.8, 0.7, 2.2, 'blue')

    moves = {'coil': {'rotation': spin(2, -360)}}
    for side, k in (('Right', 1), ('Left', -1)):
        moves['sode_' + side] = {'rotation': wave(0, 0, 3 * k, phase=0.1 * k, start=(0, 0, -2 * k))}
        moves['skirt_' + side] = {'rotation': wave(3, 0, 0, phase=0.2 * k, start=(-2, 0, 0))}
        moves['skirt_side_' + side] = {'rotation': wave(0, 0, 3 * k, phase=0.3)}
        moves['spring_' + side] = {'scale': wave(0.12, 0.3, 0.12, start=(1, 1, 1))}
    a.loop('idle', 4.0, moves)
    a.save()


def tomoe(m, bone, center, radius, depth, material):
    """Three commas that chase each other, as on the thunder god's drums."""
    cx, cy, cz = center
    for i in range(3):
        for part, (at, turn, size) in enumerate(((0.5, 0, 0.52), (0.74, 36, 0.3), (0.84, 58, 0.18))):
            m.cube(bone, cx - radius * size / 2, cy + radius * at - radius * size / 2, cz - depth / 2 + 0.02 * part,
                   round(radius * size, 2), round(radius * size, 2), depth, material, [0, 0, 120 * i + turn], [cx, cy, cz])


def bolt(m, bone, x, y, z, steps, thick):
    """A jagged line that starts upward from (x, y). Each step is a turn from straight up, to the right as the model counts, and a length."""
    for i, (turn, length) in enumerate(steps):
        wide = round(thick * (1 - 0.6 * i / len(steps)), 2)
        m.cube(bone, x - wide / 2, y - 0.1, z - 0.2 - 0.01 * i, wide, length + 0.2, 0.4, 'blue', [0, 0, turn], [x, y, z])
        x, y = x + length * math.sin(math.radians(turn)), y + length * math.cos(math.radians(turn))


def crackle(seed):
    """Lightning: there, gone, and there again."""
    order = [1, 0.05, 0.8, 0.05, 0.05, 1.1, 0.4, 0.05]
    return lambda t: [[1, 1, 1], [0.7, 1, 1]][round(8 * t) % 2][:1] + [order[(round(8 * t) + seed) % 8], 1]


def stormrider_back():
    """The thunder god's ring of drums. It shares its middle and its pace with the Hexslinger's circle: the bone named "clock" is
    turned by the game, together with the star and the small stars there. The small drums stay between the points of the star,
    and the large ones between the small stars... which only a whole Hexslinger set has, next to small drums alone."""
    m = back('stormrider')
    y, z = 20.0, 8.6
    moves, fast = {}, {}
    m.bone('clock', [0, y, z], 'root')

    def drum(name, turn, out, size, deep, phase):
        """A drum on the ring, built above the middle and then turned to its place."""
        bone = m.bone(name, [0, y, z], 'clock', [0, 0, turn])
        beat = m.bone(name + '_skin', [0, y + out, z], name)
        at = (0, y + out, z)
        m.drum(bone, at, deep, 2 * size, 'indigo', 'z')
        for k in (1, -1): m.drum(bone, (0, y + out, z + k * (deep / 2 - 0.15)), 0.5, 2 * size + 0.5, 'brass', 'z')
        m.drum(beat, at, deep + 0.35, 2 * size - 0.7, 'skin', 'z')
        for k in (1, -1): tomoe(m, beat, (0, y + out, z + k * (deep / 2 + 0.25)), size * 0.82, 0.2, 'mark')
        # Struck one after the other.
        hit = lambda t, p=phase: 1 + 0.16 * max(0, math.sin(2 * math.pi * (t - p))) ** 6
        moves[name + '_skin'] = fast[name + '_skin'] = {'scale': lambda t, h=hit: [h(t), h(t), 1 + 2 * (h(t) - 1)]}
        return bone

    # Six small drums on a ring.
    ring = m.bone('tier_1_ring', [0, y, z], 'clock')
    m.circle(ring, (0, y, z), 7.9, 0.5, 0.6, 24, 'brass')
    m.circle(ring, (0, y, z), 7.3, 0.35, 0.4, 24, 'blue', part=0.6)
    for i in range(6):
        name = f'tier_1_drum_{i + 1}'
        bone = drum(name, 60 * i + 30, 8.2, 1.75, 2.0, i / 6)
        m.mid(bone, y + 10.0, z - 0.5, 1.4, 0.9, 1.0, 'brass')
        m.mid(bone, y + 10.8, z - 0.3, 0.6, 1.0, 0.6, 'blue')

    # Six larger ones around them, with clouds of brass and lightning.
    ring = m.bone('tier_2_ring', [0, y, z], 'clock')
    m.circle(ring, (0, y, z), 13.2, 0.7, 0.8, 32, 'brass')
    m.circle(ring, (0, y, z), 14.2, 0.35, 0.4, 32, 'blue', part=0.6)
    for i in range(12): m.cube(ring, -0.35, y + 9.6, z - 0.3, 0.7, 3.8, 0.6, 'indigo', [0, 0, 30 * i + 15], [0, y, z])
    for i in range(6):
        name = f'tier_2_drum_{i + 1}'
        bone = drum(name, 60 * i, 13.6, 2.7, 2.6, (i + 0.5) / 6)
        for k in (1, -1):
            for wide, up, turn in ((2.0, 1.6, 40), (1.5, 2.6, 66), (1.0, 3.3, 88)): m.cube(bone, -wide / 2, y + 16.0, z - 0.5, wide, 1.0, 1.0, 'brass', [0, 0, k * turn], [0, y + 13.6, z])
        spark = m.bone(f'tier_2_bolt_{i + 1}', [0, y + 16.4, z], name)
        bolt(m, spark, 0, y + 16.4, z, ((24, 1.3), (-32, 1.4), (26, 1.2)), 0.6)
        moves[f'tier_2_bolt_{i + 1}'] = fast[f'tier_2_bolt_{i + 1}'] = {'scale': crackle(3 * i)}

    # Crowns of rays around the large drums, longer bolts, and arcs that leap from drum to drum.
    ring = m.bone('tier_3_ring', [0, y, z], 'clock')
    m.circle(ring, (0, y, z), 11.4, 0.4, 0.5, 28, 'brass', part=0.7)
    for i in range(6):
        crown = m.bone(f'tier_3_crown_{i + 1}', [0, y + 13.6, z], f'tier_2_drum_{i + 1}')
        m.circle(crown, (0, y + 13.6, z), 3.4, 0.5, 0.6, 14, 'brass')
        for j in range(8): m.cube(crown, -0.35, y + 17.4, z - 0.25, 0.7, 1.5 if j % 2 else 0.9, 0.5, 'blue' if j % 2 else 'brass', [0, 0, 45 * j], [0, y + 13.6, z])
        moves[f'tier_3_crown_{i + 1}'] = fast[f'tier_3_crown_{i + 1}'] = {'rotation': spin(2, 45)}
        for k in (1, -1):
            name = f'tier_3_bolt_{2 * i + (k > 0) + 1}'
            spark = m.bone(name, [2.0 * k, y + 16.6, z + 0.5 * k], f'tier_2_drum_{i + 1}', [0, 0, 24 * k])
            bolt(m, spark, 2.0 * k, y + 16.6, z + 0.5 * k, ((-30, 1.6), (34, 1.8), (-28, 1.6), (30, 1.2)), 0.7)
            moves[name] = fast[name] = {'scale': crackle(3 * i + 4 * (k > 0))}
        name = f'tier_3_arc_{i + 1}'
        arc = m.bone(name, [-4.2, y + 13.6, z], 'clock', [0, 0, 60 * i + 30])
        bolt(m, arc, -4.2, y + 13.9, z, ((62, 1.9), (128, 1.8), (50, 1.9), (126, 1.7), (64, 1.9), (110, 1.5)), 0.6)
        moves[name] = fast[name] = {'scale': lambda t, c=crackle(5 * i + 2): [c(t)[1], 1, 1]}
    m.loop('idle', 2.4, moves)
    m.loop('move', 0.9, fast)
    m.unfold()
    m.save()


def stormrider_head():
    """A demon's horns. They leave the back of the helmet, sweep out and up, and go from black to the white of lightning."""
    h = GeoModel('stormrider_head', 'regalia', {'crown': [0, 30, 4]})
    count, moves = 10, {}
    x, y, z, parent = 2.7, 30.0, 3.4, 'crown'
    for i in range(count):
        wide = round(3.0 - 0.27 * i, 2)
        length = 3.0 - 0.06 * i
        turn = [58, 0, -46] if i == 0 else [-13, 0, -9] if i < 3 else [-9, 0, 8] if i < 6 else [-3, 0, 15]
        name = f'horn_{i + 1}_%'
        h.bones_on_sides(name, [-x, y, z], parent, turn)
        # Two boxes make it eight-sided.
        for part, spun in enumerate((None, [0, 45, 0])):
            side = round(wide * 0.924, 2)
            h.sides(name, -x - side / 2, y - 0.25 - 0.01 * part, z - side / 2, side, length + 0.5, side, f'horn_{i}', spun, [-x, y, z] if spun else None)
        if i in (0, 2): h.sides(name, -x - wide / 2 - 0.25, y + 0.3, z - wide / 2 - 0.25, wide + 0.5, 0.8, wide + 0.5, 'brass')
        moves.update({name.replace('%', side): {'rotation': wave(0.5, 0, 0.5 * k, phase=-0.06 * i)} for side, k in (('Right', 1), ('Left', -1))})
        y, parent = y + length, name
    # Lightning at the tips.
    for j, turn in enumerate((-50, 0, 50)):
        name = f'spark_{j + 1}_%'
        h.bones_on_sides(name, [-x, y, z], parent, [0, 0, turn])
        for side, k in (('Right', 1), ('Left', -1)):
            bolt(h, h.parts[name.replace('%', side)], -x * k, y, z, ((26, 1.0), (-34, 1.2), (24, 0.9)), 0.4)
            moves[name.replace('%', side)] = {'scale': crackle(3 * j + 4 * (k > 0))}
    h.loop('idle', 2.4, moves)
    h.appear('crown')
    h.save()


# Frost Witch

def skull(m, bone, x, y, z, s):
    """A small skull that looks forward."""
    box = lambda bx, by, bz, w, h, d, material: m.cube(bone, x + bx * s, y + by * s, z + bz * s, w * s, h * s, d * s, material)
    box(-1, 0.8, -1, 2, 1.8, 2, 'ivory')
    box(-0.65, 0, -0.9, 1.3, 0.9, 1.5, 'ivory')
    for side in (-0.75, 0.2): box(side, 1.2, -1.08, 0.55, 0.6, 0.3, 'void')


def frost_witch():
    a = GeoModel('frost_witch', 'armor', PIVOTS)
    head, body = a.parts['armorHead'], a.parts['armorBody']
    moves = {}

    # Rime Skull: the front of a skull around an empty hood, in which two lights glow.
    a.mid(head, 23.8, -4.2, 8.5, 8.4, 8.5, 'void')
    a.mid(head, 23.4, 4.2, 9.4, 9.0, 1.0, 'shroud')
    a.mid(head, 32.1, -3.6, 9.4, 1.0, 8.8, 'shroud')
    a.pair(head, 1.1, 27.8, -4.5, 1.2, 0.8, 0.4, 'ice')
    a.mid(head, 31.4, -5.3, 8.8, 1.7, 5.0, 'rime')                                            # the skull's roof
    a.mid(head, 32.9, -4.7, 6.4, 0.9, 7.6, 'rime')
    a.mid(head, 33.6, -3.8, 3.4, 0.6, 6.4, 'rime')
    a.mid(head, 30.1, -5.7, 7.6, 1.9, 1.2, 'rime')
    a.mid(head, 28.6, -5.8, 1.3, 2.0, 0.9, 'rime')                                            # nose
    a.mid(head, 27.4, -5.7, 0.7, 1.6, 0.7, 'rime')
    a.mid(head, 23.0, -6.0, 1.7, 1.7, 1.2, 'rime')                                            # chin
    for side in (1, -1):
        at = lambda x, w: x if side > 0 else -x - w
        a.cube(head, at(-5.2, 1.0), 23.2, -4.6, 1.0, 9.4, 9.2, 'shroud')
        a.cube(head, at(-4.9, 1.6), 28.2, -5.4, 1.6, 3.6, 2.2, 'rime')                       # temple
        a.cube(head, at(-3.0, 1.1), 23.4, -5.7, 1.1, 5.8, 0.9, 'rime', [0, 0, -30 * side], [-2.4 * side, 26.2, -5.2])
        a.cube(head, at(-4.5, 1.0), 26.2, -5.3, 1.0, 2.6, 1.0, 'rime', [0, 0, 12 * side])
        a.cube(head, at(-3.3, 1.5), 29.6, -6.0, 1.5, 0.7, 0.6, 'rime', [0, 0, 24 * side])    # brow
        a.drum(head, (-2.9 * side, 33.3, -1.6), 1.3, 2.3, 'silver', 'y')                     # sockets of the antlers
        a.drum(head, (-2.9 * side, 34.1, -1.6), 0.9, 1.5, 'rime', 'y')
    for i, (x, long) in enumerate(((-3.4, 4.6), (-1.1, 6.0), (1.2, 5.2), (3.5, 6.4))):
        name = f'hood_{i + 1}'
        strip = a.bone(name, [x, 25.0, 4.8], 'armorHead')
        a.cube(strip, x - 1.4, 25.4 - long, 5.0 + 0.12 * (i % 2), 2.8, long, 0.3, 'tatter')
        moves[name] = {'rotation': wave(4, 0, 3, start=(4, 0, 0), phase=0.17 * i)}

    # Frostfur Robe: a collar of frozen fur, bandages across the chest, and a belt with skulls and bones.
    a.mid(body, 11.6, -2.4, 8.9, 12.6, 4.8, 'shroud')
    a.mid(body, 12.6, -2.9, 9.1, 10.4, 5.8, 'shroud')
    for i, y in enumerate((13.8, 15.9, 18.0, 20.1)): a.mid(body, y, -3.2 - 0.06 * i, 9.6, 1.5, 0.6, 'tatter' if i % 2 else 'leather', turn=[0, 0, 22 - 5 * i])
    for i in range(18):
        # Two rows of tufts that stand out around the neck.
        turn = 20 * i
        for row, (y, out, long, lean) in enumerate(((21.8, 4.2, 4.4, 64), (23.0, 4.6, 3.8, 38))):
            around = math.radians(turn + 10 * row)
            wide = 1 + 0.2 * abs(math.sin(around))
            x, z = out * wide * math.sin(around), -out * math.cos(around)
            tuft = a.bone(f'tuft_{row}_{i}', [x, y, z], 'armorBody', [0, -turn - 10 * row, 0])
            a.cube(tuft, x - 1.0, y - 0.6, z - 0.9, 2.0, long + 0.5 * (i % 3), 1.0, 'fur', [lean + 6 * (i % 2), 0, 8 * (i % 3 - 1)], [x, y, z])
    a.mid(body, 10.8, -3.3, 9.6, 2.2, 6.6, 'leather')
    a.mid(body, 12.6, -3.45, 9.7, 0.5, 6.9, 'gilt')
    skull(a, body, 0.6, 10.6, -3.9, 1.15)
    for k, (x, y, size) in enumerate(((-3.6, 8.2, 0.8), (-2.5, 6.6, 0.65), (3.9, 7.4, 0.7))):
        name = f'charm_{k + 1}'
        charm = a.bone(name, [x, 11.4, -3.7], 'armorBody')
        a.cube(charm, x - 0.12, y + 2 * size, -3.9, 0.24, 11.4 - y - 2 * size, 0.24, 'cord')
        skull(a, charm, x, y, -3.9, size)
        moves[name] = {'rotation': wave(5, 0, 6, phase=0.21 * k)}
    for k, (x, long, turn) in enumerate(((2.0, 4.6, 26), (2.9, 4.0, -14), (-0.9, 3.8, 10))):
        name = f'bone_{k + 1}'
        bone = a.bone(name, [x, 11.2, -3.8], 'armorBody', [0, 0, turn])
        a.cube(bone, x - 0.25, 11.2 - long, -4.15, 0.5, long, 0.5, 'ivory')
        for end in (-0.5, 0.1): a.cube(bone, x + end, 10.8 - long, -4.2, 0.45, 0.6, 0.6, 'ivory')
        moves[name] = {'rotation': wave(4, 0, 4, phase=0.4 + 0.15 * k)}

    for i, (x, long) in enumerate(((-3.6, 12.5), (-1.2, 15.0), (1.2, 13.5), (3.6, 15.8))):          # a torn cape
        name = f'cape_{i + 1}'
        strip = a.bone(name, [x, 22.4, 2.7], 'armorBody', [7 + 3 * (i % 2), 0, 0])
        a.cube(strip, x - 1.7, 22.4 - long, 2.6 + 0.14 * (i % 2), 3.4, long, 0.3, 'tatter')
        moves[name] = {'rotation': wave(3, 0, 1.5, phase=0.13 * i)}

    # Arms: a torn cape over the shoulders, dark sleeves with bands of ice around the wrists.
    a.sides('Arm', -8.4, 13.8, -2.4, 4.7, 10.6, 4.8, 'shroud')
    a.sides('Arm', -9.6, 21.6, -3.4, 5.8, 2.8, 6.8, 'shroud', [0, 0, -16])
    a.sides('Arm', -9.4, 23.4, -2.8, 4.2, 1.6, 5.6, 'fur', [0, 0, -20])
    a.sides('Arm', -10.3, 13.0, -3.6, 0.3, 9.6, 7.2, 'tatter', [0, 0, 8], [-9.6, 22.4, 0])
    for z, turn in ((-3.7, 6), (3.4, -6)): a.sides('Arm', -9.9, 14.0, z, 6.0, 8.6, 0.3, 'tatter', [turn, 0, 0], [-7, 22.4, z])
    a.sides('Arm', -8.6, 11.6, -2.6, 5.0, 4.6, 5.2, 'void')
    for y in (11.9, 13.2, 14.5): a.sides('Arm', -8.8, y, -2.8, 5.4, 0.6, 5.6, 'rime')
    for z in (-1.8, -0.4, 1.0): a.sides('Arm', -9.6, 12.4, z, 0.8, 2.6, 0.8, 'ice', [0, 0, -24])

    # Legs: strips of cloth around the shins, and a long skirt of torn sheets. Boots with claws of ice.
    a.sides('Leg', -4.3, 2.6, -2.35, 4.25, 9.4, 4.7, 'void')
    for i in range(4): a.sides('Leg', -4.5, 2.8 + 1.7 * i, -2.6, 4.45, 1.1, 5.2, 'leather' if i % 2 else 'shroud', [0, 0, 5])
    for layer, (low, flare) in enumerate(((1.8, 5), (0.4, 9))):
        out = 0.35 * layer
        a.sides('Leg', -4.9 - out, low + 1.4 * layer, -3.2 - out, 5.0, 11.4 - low, 0.3, 'tatter', [-flare, 0, 0], [-2, 11.8, -3.1])
        a.sides('Leg', -4.9 - out, low, 2.9 + out, 5.0, 11.8 - low, 0.3, 'tatter', [flare, 0, 0], [-2, 11.8, 3.0])
        a.sides('Leg', -5.0 - out, low + 0.6, -3.1, 0.3, 11.2 - low, 6.2, 'tatter', [0, 0, flare], [-4.7, 11.8, 0])
    a.sides('Boot', -4.4, 0.2, -2.5, 4.3, 5.6, 5.0, 'leather')
    a.sides('Boot', -4.7, 4.6, -2.8, 4.6, 1.6, 5.6, 'fur')
    for y in (1.2, 2.6): a.sides('Boot', -4.6, y, -2.7, 4.5, 0.7, 5.4, 'shroud', [0, 0, 4])
    a.sides('Boot', -4.1, 0.0, -4.4, 3.8, 2.4, 2.2, 'leather')
    a.sides('Boot', -4.3, 0.0, -4.7, 4.2, 0.9, 7.2, 'rime')
    for x in (-3.9, -2.6, -1.3): a.sides('Boot', x, 0.2, -6.2, 0.8, 0.9, 1.9, 'ice', [8, 0, 0])
    a.sides('Boot', -5.0, 2.0, -0.6, 0.9, 3.0, 1.1, 'ice', [0, 0, -18])

    a.loop('idle', 4.0, moves)
    a.save()


def frost_witch_back():
    """Four icicles that point forward, beside and above the shoulders. Each floats and turns in the middle of a gilded ring.
    A bonus adds ice around the icicle and a larger ring around the last."""
    m = back('frost_witch')
    moves, fast = {}, {}
    z = 1.6

    def icicle(name, x, y, parts, material='ice'):
        """Pieces from the back to the tip, each with eight sides: where it ends in front, its length and its width."""
        for front, long, wide in parts:
            for turn in (0, 45): m.sides(name, -x - wide / 2, y - wide / 2, front, wide, wide, long - 0.02 * bool(turn), material, [0, 0, turn], [-x, y, z])

    for number, (x, y, size, phase) in enumerate(((15.6, 21.4, 1.0, 0), (11.2, 32.0, 0.86, 0.35))):
        n = number + 1
        s = lambda v: round(v * size, 2)
        float_, turning, frame = f'float_{n}_%', f'turning_{n}_%', f'frame_{n}_%'
        m.bones_on_sides(float_, [-x, y, z], 'root')
        m.bones_on_sides(turning, [-x, y, z], float_)
        m.bones_on_sides(frame, [-x, y, z], float_)
        tiers = {}
        for tier in (1, 2, 3):
            tiers[tier] = f'tier_{tier}_ice_{n}_%', f'tier_{tier}_ring_{n}_%'
            m.bones_on_sides(tiers[tier][0], [-x, y, z], turning)
            m.bones_on_sides(tiers[tier][1], [-x, y, z], frame)
        ring = lambda tier, radius, thick, deep, count, material, part=1.0, start=0.0: [
            m.circle(m.parts[tiers[tier][1].replace('%', side)], (-k * x, y, z), s(radius), s(thick), s(deep), count, material, part=part, start=start) for side, k in (('Right', 1), ('Left', -1))]
        spoke = lambda tier, turn, low, wide, high, deep, material: m.sides(tiers[tier][1], -x - s(wide) / 2, y + s(low), z - s(deep) / 2, s(wide), s(high), s(deep), material, [0, 0, turn], [-x, y, z])

        # Two pieces: a slim icicle in a plain ring.
        icicle(tiers[1][0], x, y, [(z + s(1.4), s(1.0), s(0.7)), (z - s(1.2), s(2.6), s(1.3)), (z - s(3.2), s(2.0), s(0.95)), (z - s(4.8), s(1.6), s(0.6)), (z - s(6.0), s(1.2), s(0.3))])
        ring(1, 2.5, 0.5, 0.8, 14, 'gilt')
        for i in range(4): spoke(1, 90 * i, 1.7, 0.4, 0.9, 0.5, 'gilt')

        # Four: a thicker one with a collar of shards, a second ring with studs.
        icicle(tiers[2][0], x, y, [(z + s(2.2), s(1.4), s(1.0)), (z - s(1.6), s(3.8), s(1.75)), (z - s(4.4), s(2.8), s(1.35)), (z - s(6.8), s(2.4), s(0.95)), (z - s(9.0), s(2.2), s(0.5))])
        for i in range(4): m.sides(tiers[2][0], -x - s(0.3), y + s(0.7), z - s(2.4), s(0.6), s(0.6), s(2.6), 'fur', [-16, 0, 90 * i], [-x, y, z])
        ring(2, 3.7, 0.5, 0.7, 18, 'gilt')
        ring(2, 3.3, 0.25, 0.4, 18, 'ice', part=0.6)
        for i in range(8):
            spoke(2, 45 * i + 22.5, 2.9, 0.45, 1.0, 0.5, 'gilt')
            if i % 2 == 0: spoke(2, 45 * i, 4.0, 1.0, 1.0, 1.1, 'gilt')
            if i % 2 == 0: spoke(2, 45 * i, 4.2, 0.6, 0.6, 1.4, 'ice')

        # Six: a lance of ice with a spiral of thorns, and a ring like a snowflake with a crown of points.
        icicle(tiers[3][0], x, y, [(z + s(3.4), s(1.6), s(1.2)), (z - s(2.0), s(5.6), s(2.3)), (z - s(6.0), s(4.0), s(1.8)), (z - s(9.4), s(3.4), s(1.3)), (z - s(12.0), s(2.6), s(0.8)), (z - s(13.6), s(1.6), s(0.35))])
        for i in range(7): m.sides(tiers[3][0], -x - s(0.3), y + s(0.95 - 0.08 * i), z + s(1.6 - 1.5 * i), s(0.6), s(1.1 - 0.08 * i), s(0.6), 'ice', [0, 0, 100 * i], [-x, y, z])
        ring(3, 5.0, 0.55, 0.8, 22, 'gilt')
        ring(3, 4.7, 0.25, 0.4, 22, 'silver')
        for i in range(12):
            spoke(3, 30 * i, 5.4, 0.7 if i % 3 else 1.0, 0.9 if i % 3 else 1.4, 0.7, 'gilt')
            spoke(3, 30 * i, 6.2 if i % 3 else 6.6, 0.35 if i % 3 else 0.55, 0.7 if i % 3 else 1.5, 0.4, 'ice')
        for i in range(6): spoke(3, 60 * i + 30, 4.1, 0.35, 1.0, 0.4, 'silver')

        for side, k in (('Right', 1), ('Left', -1)):
            p = phase + (0.5 if k < 0 else 0)
            hover, rush = float_.replace('%', side), {'position': wave(0, 0.5, 0.5, phase=phase, start=(0, 0, 1.0)), 'rotation': wave(3, 2 * k, 0, phase=phase)}
            moves[hover] = {'position': wave(0, 0.55, 0.3, phase=p), 'rotation': wave(2, 2 * k, 0, phase=p + 0.2)}
            fast[hover] = rush
            moves[turning.replace('%', side)] = fast[turning.replace('%', side)] = {'rotation': spin(2, 360 * k)}
            moves[frame.replace('%', side)] = fast[frame.replace('%', side)] = {'rotation': spin(2, -90 * k)}
    m.loop('idle', 6.0, moves)
    m.loop('move', 1.6, fast)
    m.unfold()
    m.save()


def frost_witch_head():
    """Large antlers of silver, with charms of ice that hang from them."""
    h = GeoModel('frost_witch_head', 'regalia', {'crown': [0, 33, -1.6]})
    moves = {'crown': {'rotation': wave(0.6, 0, 0)}}
    h.bones_on_sides('antler_%', [-2.9, 33.4, -1.6], 'crown')

    def branch(points, thick, thin, at=-1.6):
        """Boxes from point to point, thinner toward the tip."""
        count = len(points) - 1
        for i, ((x, y), (to_x, to_y)) in enumerate(zip(points, points[1:])):
            wide = round(thick + (thin - thick) * i / max(1, count - 1), 2)
            long, turn = math.hypot(to_x - x, to_y - y), math.degrees(math.atan2(-(to_x - x), to_y - y))
            h.sides('antler_%', -x - wide / 2, y - wide * 0.2, at - wide / 2 + 0.02 * i, wide, round(long + wide * 0.4, 2), wide, 'silver', [0, 0, turn], [-x, y, at])

    beam = ((2.9, 33.6), (4.0, 35.6), (5.6, 37.4), (7.8, 38.9), (9.9, 40.8), (11.4, 43.2), (12.0, 45.9), (11.6, 48.6), (10.4, 51.0))
    branch(beam, 1.7, 0.6)
    branch(((4.0, 35.6), (3.5, 37.4), (3.8, 39.2), (4.7, 40.6)), 1.0, 0.45)
    branch(((7.4, 38.7), (6.7, 40.8), (6.6, 43.0), (7.3, 45.0), (8.5, 46.4)), 1.1, 0.4)
    branch(((6.65, 42.6), (5.4, 44.0), (5.0, 45.8)), 0.8, 0.4)
    branch(((11.4, 43.2), (13.3, 44.6), (14.5, 46.6), (14.7, 48.8)), 1.0, 0.4)
    branch(((11.9, 46.6), (10.5, 47.6), (9.7, 49.2)), 0.8, 0.4)
    for x, y in ((3.2, 34.2), (4.6, 36.3)):
        for side, k in (('Right', 1), ('Left', -1)): h.drum(h.parts['antler_' + side], (-k * x, y, -1.6), 0.6, 2.2, 'gilt', 'y')
    for i, (x, y, long) in enumerate(((8.9, 39.5, 1.6), (13.4, 44.4, 2.4), (5.4, 43.6, 1.4))):
        name = f'charm_{i + 1}_%'
        h.bones_on_sides(name, [-x, y, -1.6], 'antler_%')
        h.sides(name, -x - 0.1, y - long, -1.7, 0.2, long, 0.2, 'gilt')
        h.sides(name, -x - 0.4, y - long - 0.9, -2.0, 0.8, 1.0, 0.8, 'ice')
        h.sides(name, -x - 0.2, y - long - 1.9, -1.8, 0.4, 1.1, 0.4, 'ice')
        for side, k in (('Right', 1), ('Left', -1)): moves[name.replace('%', side)] = {'rotation': wave(9, 0, 8, phase=0.2 * i + (0.3 if k < 0 else 0))}
    h.loop('idle', 4.0, moves)
    h.appear('crown')
    h.save()


# Plague Doctor

def plague_doctor():
    a = GeoModel('plague_doctor', 'armor', PIVOTS)
    head, body = a.parts['armorHead'], a.parts['armorBody']

    # Beaked Mask: a deep hood, and in its shadow the beak and big glowing goggles.
    a.mid(head, 23.8, -4.3, 8.7, 8.5, 8.7, 'dark')
    a.mid(head, 32.0, -5.0, 9.6, 1.2, 10.4, 'waxed')
    a.mid(head, 23.0, 4.3, 9.4, 9.4, 1.0, 'waxed')
    a.mid(head, 22.4, -4.6, 11.0, 1.8, 10.4, 'waxed')                                         # folds on the shoulders
    a.mid(head, 23.8, -5.0, 10.4, 1.2, 1.0, 'leather')
    for side in (1, -1):
        a.cube(head, -5.6 if side > 0 else 4.4, 23.0, -5.4, 1.2, 9.6, 10.6, 'waxed')
        a.cube(head, -5.3 if side > 0 else 4.1, 23.8, -6.3, 1.2, 8.6, 1.1, 'waxed')           # the rim, that stands out
        a.cube(head, -5.5 if side > 0 else 0.1, 32.0, -6.7, 5.4, 1.3, 11.4, 'waxed', [0, 0, -13 * side], [0, 33.6, 0])
        a.cube(head, -5.2 if side > 0 else 0.1, 31.1, -6.9, 5.1, 1.1, 0.9, 'leather', [0, 0, -13 * side], [0, 32.7, 0])
        x = -2.15 * side
        a.drum(head, (x, 28.7, -5.0), 1.8, 3.9, 'brass', 'z')
        a.drum(head, (x, 28.7, -5.7), 0.8, 4.2, 'iron', 'z')
        a.drum(head, (x, 28.7, -5.9), 0.9, 3.1, 'plague', 'z')
        a.cube(head, -4.6 if side > 0 else 4.0, 28.1, -5.0, 0.6, 1.2, 3.0, 'leather')
        a.drum(head, (-3.4 * side, 24.6, -5.6), 1.2, 1.9, 'iron', 'z')                        # filters
        a.drum(head, (-3.4 * side, 24.6, -5.9), 1.0, 1.1, 'plague', 'z')
    for i, (y, z, size, deep) in enumerate(((24.7, -7.0, 3.5, 3.0), (24.4, -9.0, 2.9, 2.6), (23.7, -10.9, 2.2, 2.6), (22.8, -12.5, 1.4, 2.2))):
        a.mid(head, y, z, size, size * 0.92, deep, 'leather' if i < 3 else 'iron', turn=[6 + 7 * i, 0, 0])
        if i < 3: a.mid(head, y - 0.12, z + 0.1, size + 0.3, size * 0.92 + 0.3, 0.45, 'brass', turn=[6 + 7 * i, 0, 0])
    tail = a.bone('hood_tail', [0, 32.2, 4.6], 'armorHead', [15, 0, 0])                      # its point hangs behind the head
    for i, (wide, y) in enumerate(((8.2, 29.4), (6.6, 26.8), (4.8, 24.2), (3.0, 21.6), (1.4, 19.4))): a.mid(tail, y, 4.3 + 0.1 * i, wide, 3.2, 1.5 - 0.15 * i, 'waxed')

    # Apothecary Coat: buttoned to a high collar, with vials across the chest.
    a.mid(body, 11.6, -2.4, 8.8, 12.7, 4.8, 'waxed')
    a.mid(body, 12.4, -2.9, 9.2, 10.8, 5.8, 'waxed')
    a.mid(body, 12.4, -3.4, 1.6, 10.4, 0.7, 'leather')
    for y in (13.2, 15.2, 17.2, 19.2, 21.2): a.mid(body, y, -3.7, 0.8, 0.8, 0.5, 'brass')
    a.mid(body, 22.8, -3.5, 8.4, 2.4, 7.0, 'waxed')                                          # collar
    a.mid(body, 24.4, 2.4, 8.0, 2.6, 0.9, 'waxed', turn=[-12, 0, 0])
    for side in (1, -1): a.cube(body, -4.4 if side > 0 else 3.6, 23.6, -2.8, 0.8, 2.6, 5.8, 'waxed', [0, 0, 10 * side])
    a.mid(body, 17.2, -3.8, 11.0, 1.3, 0.6, 'leather', turn=[0, 0, 38])                       # bandolier
    a.mid(body, 17.2, 3.0, 11.0, 1.3, 0.6, 'leather', turn=[0, 0, -38])
    for i in range(4):
        along = -3.4 + 2.2 * i
        x, y = along * math.cos(math.radians(38)), 17.8 + along * math.sin(math.radians(38))
        vial = a.bone(f'vial_{i + 1}', [x, y + 0.6, -4.2], 'armorBody')
        a.cube(vial, x - 0.55, y - 2.0, -4.9, 1.1, 2.2, 1.1, 'plague')
        a.cube(vial, x - 0.65, y - 1.2, -5.0, 1.3, 0.4, 1.3, 'iron')
        a.cube(vial, x - 0.4, y + 0.2, -4.75, 0.8, 0.8, 0.8, 'brass')
    a.mid(body, 10.6, -3.3, 9.4, 1.8, 6.6, 'leather')
    a.mid(body, 10.4, -3.8, 2.4, 2.2, 0.7, 'brass')

    # Arms: puffed sleeves with a short cape, long gloves with a syringe.
    a.sides('Arm', -8.4, 13.8, -2.4, 4.7, 10.6, 4.8, 'waxed')
    a.sides('Arm', -9.2, 20.8, -3.2, 5.2, 3.6, 6.4, 'waxed', [0, 0, -10])
    a.sides('Arm', -9.8, 19.4, -3.6, 5.8, 2.2, 7.2, 'waxed', [0, 0, -14])
    a.sides('Arm', -9.9, 19.0, -3.7, 6.0, 0.6, 7.4, 'leather', [0, 0, -14])
    a.sides('Arm', -9.0, 24.0, -1.2, 3.4, 1.0, 2.4, 'brass', [0, 0, -12])
    a.sides('Arm', -8.7, 11.6, -2.7, 5.2, 5.0, 5.4, 'leather')
    a.sides('Arm', -8.9, 16.0, -2.9, 5.6, 0.8, 5.8, 'brass')
    a.bones_on_sides('dose_%', [-9.2, 14.0, 0], 'armor%Arm')
    a.sides('Arm', -9.5, 12.0, -0.9, 0.9, 4.0, 1.8, 'iron')
    a.sides('dose_%', -9.9, 12.4, -0.5, 0.6, 3.0, 1.0, 'plague')

    # Legs: coat tails to the ankles, except behind, where the coat of the bonuses hangs. Boots with buckles and a spade's edge.
    a.sides('Leg', -4.3, 2.8, -2.35, 4.25, 9.2, 4.7, 'dark')
    a.sides('Leg', -5.1, 1.6, -3.0, 0.7, 10.2, 6.2, 'waxed', [0, 0, -4], [-4.7, 11.8, 0])
    a.sides('Leg', -4.8, 1.8, -3.4, 3.3, 10.0, 0.6, 'waxed', [-4, 0, 0], [-2, 11.8, -3.1])
    a.sides('Leg', -4.9, 1.4, -3.5, 3.5, 0.7, 0.8, 'leather', [-4, 0, 0], [-2, 11.8, -3.1])
    a.sides('Leg', -5.6, 6.4, -1.5, 0.9, 3.4, 3.0, 'leather', [0, 0, -4], [-4.7, 11.8, 0])
    a.sides('Leg', -5.8, 7.4, -0.5, 0.5, 1.0, 1.0, 'brass', [0, 0, -4], [-4.7, 11.8, 0])
    a.sides('Boot', -4.4, 0.0, -2.5, 4.3, 6.0, 5.0, 'leather')
    for y in (1.6, 3.4, 5.2): a.sides('Boot', -4.6, y, -2.8, 4.5, 0.7, 5.5, 'dark')
    for y in (1.6, 3.4, 5.2): a.sides('Boot', -5.0, y - 0.1, -0.6, 0.6, 0.9, 1.2, 'brass')
    a.sides('Boot', -4.1, 0.0, -4.4, 3.8, 2.5, 2.2, 'leather')
    a.sides('Boot', -4.3, 0.0, -5.3, 4.1, 1.3, 1.4, 'iron')
    a.sides('Boot', -4.45, 0.0, -4.0, 4.4, 0.6, 6.8, 'dark')

    moves = {'hood_tail': {'rotation': wave(5, 0, 4)}}
    for i in range(4): moves[f'vial_{i + 1}'] = {'rotation': wave(0, 0, 7, phase=0.12 * i)}
    for side in ('Right', 'Left'): moves['dose_' + side] = {'scale': wave(0, 0.18, 0, start=(1, 0.85, 1))}
    a.loop('idle', 3.0, moves)
    a.save()


def plague_doctor_back():
    """A coat of metal feathers against the back: to the knees, then to the ankles, then with a train on the ground and crows on the left shoulder."""
    m = back('plague_doctor')
    moves, fast = {}, {}

    def feather(bone, x, y, z, length, wide, turn=None, shaft='iron'):
        """It hangs from (x, y), with its shaft on the outside."""
        pivot = [x, y, z]
        m.cube(bone, x - wide / 2, y - length * 0.78, z, wide, length * 0.78, 0.3, 'raven', turn, pivot)
        m.cube(bone, x - wide * 0.33, y - length, z + 0.04, wide * 0.66, length * 0.3, 0.22, 'raven', turn, pivot)
        m.cube(bone, x - 0.15, y - length * 0.9, z + 0.2, 0.3, length * 0.88, 0.22, shaft, turn, pivot)

    # Between the shoulders: rows of feathers under a yoke. Upper rows lie over lower ones.
    first = m.parts['tier_1']
    for row, (y, count) in enumerate(((16.4, 3), (19.0, 4), (21.8, 3))):
        for i in range(count): feather(first, (i - (count - 1) / 2) * (3.1 if count == 3 else 2.5), y, 2.75 + 0.22 * row, 5.2, 3.2 if count == 3 else 2.6)
    m.mid(first, 21.2, 3.05, 9.6, 2.0, 0.7, 'waxed')
    m.mid(first, 21.0, 3.15, 9.8, 0.5, 0.75, 'brass')
    m.mid(first, 11.2, 2.7, 10.2, 1.5, 0.9, 'leather')
    m.mid(first, 11.0, 2.9, 2.2, 1.9, 0.9, 'brass')
    for x in (-5.7, 4.9): m.cube(first, x, 11.2, -1.8, 0.8, 1.5, 5.2, 'leather')

    # The skirts: five panels around the hips, then seven. Each has joints, and each bonus adds the next part of it.
    panels = [(0, 3.0, 0, 1), (2.9, 2.9, 14, 1), (5.3, 1.6, 42, 1), (6.2, -0.8, 72, 2)]
    for number, (out, z, yaw, tier) in enumerate(panels):
        for side, k in ((('', 0),) if not number else (('_Right', 1), ('_Left', -1))):
            x = -k * out
            late = number + 1
            names = [f'tier_{tier}_skirt_{late}{side}', f'tier_2_hem_{late}{side}', f'tier_3_train_{late}{side}', f'tier_3_fringe_{late}{side}']
            m.bone(names[0], [x, 12.0, z], 'root', [7, -k * yaw, 0])
            m.bone(names[1], [x, 6.8, z + 0.1], names[0], [8, 0, 0])
            m.cube(m.parts[names[0]], x - 1.6, 6.2, z - 0.25, 3.2, 5.8, 0.25, 'waxed')
            for i in (-1, 1): feather(m.parts[names[0]], x + 0.8 * i, 9.2, z + 0.02 + 0.06 * i, 4.6 + 0.4 * i, 1.8)
            feather(m.parts[names[0]], x, 12.0, z + 0.25, 4.6, 2.8, shaft='plague')
            m.cube(m.parts[names[1]], x - 1.8, 2.8, z - 0.2, 3.6, 4.0, 0.25, 'waxed')
            for i in (-1, 1): feather(m.parts[names[1]], x + 0.95 * i, 6.4, z + 0.1 + 0.06 * i, 4.9 + 0.35 * i, 2.1)
            if number < 3 or tier == 2:
                m.bone(names[2], [x, 2.9, z + 0.2], names[1], [36, 0, 0])
                m.bone(names[3], [x, 0.1, z + 0.3], names[2], [38, 0, 0])
                m.cube(m.parts[names[2]], x - 2.3, -0.4, z, 4.6, 3.5, 0.25, 'waxed')
                for i in (-1, 1): feather(m.parts[names[2]], x + 1.2 * i, 3.2, z + 0.26 + 0.05 * i, 4.6, 2.9, [0, 0, 5 * i])
                # A fan, wide enough to close the gaps to the next one.
                long = (9.0, 8.6, 7.4, 5.4)[number]
                for i in (-2, -1, 1, 2): feather(m.parts[names[3]], x + 0.9 * i, 0.8, z + 0.2 + 0.05 * i - 0.12 * abs(i), long - 0.7 * abs(i), 3.0, [0, 0, 11 * i])
                feather(m.parts[names[3]], x, 0.7, z + 0.36, long, 3.0, shaft='plague')
            # A wave runs down the coat. In motion it streams, and the train stays on the ground.
            phase = 0.13 * number * (k or 1)
            for i, (name, size) in enumerate(zip(names, (1.2, 2, 2.5, 3))):
                if name not in m.parts: continue
                moves[name] = {'rotation': wave(size, 0, size * 0.7, phase=phase - 0.12 * i)}
                fast[name] = {'rotation': wave(size * 1.8, 0, size, phase=phase - 0.15 * i, start=(((34, 8, -20, -16) if number < 2 else (14, 8, -10, -8))[i], 0, 0))}

    # Longer feathers behind the shoulders.
    for i, (angle, length) in enumerate(((58, 5.0), (38, 6.0), (18, 6.8))):
        name = f'tier_2_mantle_{i + 1}_%'
        m.bones_on_sides(name, [-4.2, 23.4, 3.0], 'root', [0, 0, angle])
        for side, k in (('Right', 1), ('Left', -1)):
            feather(m.parts[name.replace('%', side)], -4.2 * k, 23.4, 2.9 + 0.2 * i, length, 2.3)
            moves[name.replace('%', side)] = {'rotation': wave(0, 0, 3 * k, phase=-0.1 * i)}
            fast[name.replace('%', side)] = {'rotation': wave(0, 0, 7 * k, phase=-0.1 * i, start=(0, 0, 8 * k))}
    m.pair(m.parts['tier_2'], 3.2, 22.4, 3.3, 2.0, 2.0, 0.7, 'brass')
    m.pair(m.parts['tier_2'], 3.6, 22.8, 3.6, 1.2, 1.2, 0.6, 'plague')

    def crow(number, x, y, z, s, yaw, phase):
        """It looks around and ruffles its wings, and flutters above the shoulder in motion."""
        name = f'tier_3_crow_{number}'
        body = m.bone(name, [x, y, z], 'root', [0, yaw, 0])
        box = lambda bone, bx, by, bz, w, h, d, material, turn=None, pivot=None: m.cube(bone, x + bx * s, y + by * s, z + bz * s, w * s, h * s, d * s, material, turn, pivot and [x + pivot[0] * s, y + pivot[1] * s, z + pivot[2] * s])
        for leg in (-0.8, 0.5):
            box(body, leg, 0, -0.1, 0.3, 1.3, 0.3, 'brass')
            box(body, leg - 0.15, 0, -0.8, 0.6, 0.25, 1.3, 'brass')
        box(body, -1.15, 1.0, -1.7, 2.3, 2.2, 3.8, 'crow', [24, 0, 0], [0, 2, 0])
        box(body, -0.8, 1.7, 1.8, 1.6, 0.35, 3.0, 'raven', [16, 0, 0], [0, 2, 1])
        head = m.bone(name + '_head', [x, y + 3.4 * s, z - 1.4 * s], name)
        box(head, -0.95, 3.0, -2.5, 1.9, 1.9, 2.0, 'crow')
        box(head, -0.35, 3.3, -4.2, 0.7, 0.8, 1.8, 'iron')
        for eye in (-1.05, 0.75): box(head, eye, 3.9, -2.1, 0.3, 0.6, 0.6, 'plague')
        moves[name + '_head'] = {'rotation': lambda t, p=phase: [10 * math.sin(4 * math.pi * (t + p)), 42 * math.sin(2 * math.pi * (t + p)), 8 * math.sin(6 * math.pi * (t + p))]}
        fast[name + '_head'] = {'rotation': wave(6, 12, 0, phase=phase)}
        moves[name] = {'position': lambda t, p=phase: [0, 0.25 * abs(math.sin(4 * math.pi * (t + p))), 0]}
        fast[name] = {'position': wave(0, 0.6, 0, phase=phase, start=(0, 1.6, 0))}
        for wing, k in (('right', 1), ('left', -1)):
            bone = m.bone(f'{name}_{wing}', [x - 1.1 * k * s, y + 3.0 * s, z - 0.6 * s], name, [20, 0, 0])
            box(bone, -1.5 if k > 0 else 1.1, 1.0, -1.4, 0.4, 2.1, 3.4, 'crow')
            box(bone, -1.45 if k > 0 else 1.15, 1.0, 1.6, 0.3, 1.2, 2.2, 'raven')
            moves[f'{name}_{wing}'] = {'rotation': lambda t, k=k, p=phase: [0, 0, 26 * k * max(0, math.sin(4 * math.pi * (t + p))) ** 2]}
            fast[f'{name}_{wing}'] = {'rotation': wave(0, 0, 42 * k, phase=2 * phase, start=(0, 0, 62 * k))}

    crow(1, 7.1, 25.3, -0.6, 1.0, 12, 0)
    crow(2, 10.2, 24.4, 0.9, 0.8, -28, 0.37)
    m.loop('idle', 5.0, moves)
    m.loop('move', 0.9, fast)
    m.unfold()
    m.save()


def plague_doctor_head():
    """A tall hat on the hood, with clockwork on its front and a pipe that smokes."""
    y = 33.3
    h = GeoModel('plague_doctor_head', 'regalia', {'hat': [0, y, 0]})
    crown = h.bone('crown', [0, y, 0], 'hat', [3, 0, -5])
    h.drum(crown, (0, y + 0.3, 0), 0.7, 14.6, 'crow', 'y')
    h.circle(crown, (0, y + 0.55, 0), 7.0, 0.6, 0.7, 8, 'brass', 'y')
    for x in (-7.9, 7.1): h.cube(crown, x, y + 0.5, -3.0, 0.8, 1.2, 6.0, 'crow')
    h.drum(crown, (0, y + 4.4, 0), 8.2, 8.8, 'crow', 'y')
    h.drum(crown, (0, y + 8.6, 0), 1.0, 9.8, 'crow', 'y')
    h.drum(crown, (0, y + 9.15, 0), 0.4, 9.0, 'brass', 'y')
    h.drum(crown, (0, y + 1.7, 0), 1.9, 9.4, 'leather', 'y')
    h.drum(crown, (0, y + 2.8, 0), 0.4, 9.6, 'brass', 'y')
    h.drum(crown, (0, y + 0.8, 0), 0.4, 9.6, 'brass', 'y')
    moves = {'hat': {'position': wave(0, 0.12, 0)}}

    def gear(name, x, up, z, size, teeth, turns):
        bone = h.bone(name, [x, y + up, z], 'crown')
        h.drum(bone, (x, y + up, z), 0.5, size, 'brass', 'z')
        for i in range(teeth // 2): h.cube(bone, x - size * 0.6, y + up - 0.3, z - 0.2, size * 1.2, 0.6, 0.4, 'brass', [0, 0, 360 * i / teeth], [x, y + up, z])
        h.drum(bone, (x, y + up, z - 0.15), 0.5, size * 0.4, 'iron', 'z')
        moves[name] = {'rotation': spin(2, turns)}
    h.drum(crown, (0, y + 1.8, -4.9), 0.6, 2.8, 'brass', 'z')                                  # a dial on the band
    h.drum(crown, (0, y + 1.8, -5.1), 0.6, 2.0, 'plague', 'z')
    hand = h.bone('hand', [0, y + 1.8, -5.5], 'crown')
    h.cube(hand, -0.15, y + 1.7, -5.6, 0.3, 1.0, 0.2, 'iron')
    moves['hand'] = {'rotation': spin(2, 360)}
    gear('gear_1', -1.9, 5.0, -4.7, 2.8, 8, 360)
    gear('gear_2', 0.9, 6.2, -4.8, 2.2, 8, -360)
    gear('gear_3', 2.6, 4.4, -4.6, 1.8, 6, 360)
    # A boiler's pipe on the left, and tubes on the right.
    h.drum(crown, (5.2, y + 5.2, 0), 6.6, 1.6, 'copper', 'y')
    h.drum(crown, (5.2, y + 8.6, 0), 0.8, 2.3, 'brass', 'y')
    h.drum(crown, (5.2, y + 3.4, 0), 0.6, 2.1, 'brass', 'y')
    for i, z in enumerate((-1.7, 0, 1.7)):
        h.cube(crown, -5.6, y + 3.4, z - 0.55, 1.1, 3.0 + 0.8 * (i == 1), 1.1, 'plague')
        h.cube(crown, -5.7, y + 3.0, z - 0.65, 1.3, 0.6, 1.3, 'brass')
        h.cube(crown, -5.7, y + 6.2 + 0.8 * (i == 1), z - 0.65, 1.3, 0.6, 1.3, 'brass')
    for i, (turn, tall) in enumerate(((-16, 7.5), (-30, 6.0))):
        feather = h.bone(f'plume_{i + 1}', [-3.4, y + 1.2, 4.3 + 0.4 * i], 'crown', [-14, 0, turn])
        h.cube(feather, -4.4, y + 1.2, 4.2 + 0.4 * i, 2.0, tall + 2, 0.3, 'raven')
        moves[f'plume_{i + 1}'] = {'rotation': wave(4, 0, 3, phase=0.2 * i)}
    for i in range(3):
        name = f'smoke_{i + 1}'
        puff = h.bone(name, [5.2, y + 9.4, 0], 'crown')
        h.cube(puff, 4.7, y + 8.9, -0.5, 1.0, 1.0, 1.0, 'plague', [45, 45, 0])
        # Rises and shrinks away, over and over.
        moves[name] = {'position': lambda t, p=i / 3: [1.2 * ((t + p) % 1), 4.5 * ((t + p) % 1), 0.8 * math.sin(2 * math.pi * (t + p))],
                       'scale': lambda t, p=i / 3: [max(0.02, math.sin(math.pi * ((t + p) % 1)))] * 3}
    h.loop('idle', 6.0, moves)
    h.appear('hat')
    h.save()


# Hexslinger

def hexslinger():
    a = GeoModel('hexslinger', 'armor', PIVOTS)
    head, body = a.parts['armorHead'], a.parts['armorBody']

    # Seer's Brim: a wide hat, turned up at the sides, with an eye on its band and a veil.
    a.mid(head, 31.2, -8.0, 9.6, 0.8, 16.0, 'mantle')
    for side in (1, -1):
        a.cube(head, -8.6 if side > 0 else 4.4, 31.2, -7.2, 4.2, 0.8, 14.4, 'mantle', [0, 0, -20 * side], [-4.6 * side, 31.6, 0])
        a.cube(head, -9.0 if side > 0 else 8.4, 31.1, -7.0, 0.6, 1.0, 14.0, 'brass', [0, 0, -20 * side], [-4.6 * side, 31.6, 0])
    a.mid(head, 31.1, -8.4, 9.0, 1.0, 0.6, 'brass')
    a.mid(head, 31.1, 7.8, 9.0, 1.0, 0.6, 'brass')
    a.mid(head, 31.8, -4.4, 8.6, 2.6, 8.8, 'mantle')
    a.mid(head, 34.0, -3.8, 7.4, 1.7, 7.6, 'mantle')
    a.pair(head, 0.9, 35.2, -3.2, 2.4, 0.8, 6.4, 'mantle')                                    # creased crown
    a.mid(head, 32.0, -4.7, 9.0, 1.1, 9.4, 'leather')
    eye = a.bone('eye', [0, 33.0, -5.0], 'armorHead')
    a.mid(head, 31.9, -5.2, 3.6, 2.2, 0.7, 'brass')
    a.mid(eye, 32.3, -5.6, 1.4, 1.4, 0.7, 'violet', turn=[0, 0, 45])
    a.mid(head, 23.8, -4.6, 8.8, 4.0, 0.8, 'mantle')                                         # neckerchief over the face
    a.mid(head, 23.0, -4.9, 5.0, 2.2, 0.7, 'mantle', turn=[0, 0, 0])
    a.pair(head, 0.9, 28.3, -4.5, 2.2, 0.9, 0.5, 'violet')
    a.mid(head, 24.0, 3.5, 8.8, 7.4, 1.0, 'mantle')
    for side in (1, -1): a.cube(head, -4.7 if side > 0 else 3.9, 23.8, -4.4, 0.8, 4.2, 8.6, 'mantle')
    for i in range(3): a.cube(head, -4.95, 32.05, -2.8 + 1.7 * i, 0.5, 1.0, 1.1, 'violet')

    # Gunslinger's Mantle: a short cape over a vest, with belts of glowing cartridges.
    a.mid(body, 11.6, -2.3, 8.6, 12.7, 4.6, 'dark')
    a.mid(body, 12.0, -2.8, 8.9, 8.4, 5.6, 'leather')
    a.mid(body, 12.6, -3.1, 1.0, 7.6, 0.6, 'brass')
    a.mid(body, 19.2, -3.4, 9.6, 4.8, 6.8, 'mantle')
    a.mid(body, 17.6, -3.7, 6.0, 3.6, 0.6, 'mantle', turn=[0, 0, 45])                         # points of the cape
    a.mid(body, 17.2, 3.2, 6.6, 4.4, 0.6, 'mantle', turn=[0, 0, 45])
    a.mid(body, 22.8, -3.7, 8.8, 1.9, 7.4, 'mantle')
    a.mid(body, 24.0, 2.0, 7.8, 2.6, 1.0, 'mantle', turn=[-14, 0, 0])
    brooch = a.bone('brooch', [0, 22.2, -4.4], 'armorBody')
    a.circle(body, (0, 22.2, -4.2), 1.2, 0.5, 0.8, 8, 'brass')
    a.mid(brooch, 21.5, -4.8, 1.4, 1.4, 0.8, 'violet', turn=[0, 0, 45])
    for k, (y, tilt) in enumerate(((10.4, 7), (12.2, -7))):                                  # crossed gun belts
        a.mid(body, y, -3.3, 9.4, 1.3, 6.6, 'leather', turn=[0, 0, tilt])
        for i in range(6):
            x = -3.9 + 1.45 * i
            a.cube(body, x, y + 0.1 + x * math.tan(math.radians(tilt)), -3.8, 0.75, 1.5, 0.7, 'violet' if (i + k) % 2 else 'brass', [0, 0, tilt])
    a.mid(body, 10.6, -4.0, 2.2, 2.0, 0.6, 'brass')
    for side in (1, -1):                                                                     # holsters
        a.cube(body, -5.6 if side > 0 else 4.0, 6.6, -1.6, 1.6, 4.6, 2.8, 'leather', [0, 0, 5 * side])
        a.cube(body, -5.8 if side > 0 else 4.2, 10.4, 0.2, 1.6, 1.9, 1.4, 'ivory', [-24, 0, 5 * side])

    # Arms: the cape falls over the shoulders, engraved bracers with a rune that floats.
    a.sides('Arm', -8.3, 14.0, -2.35, 4.5, 10.3, 4.7, 'dark')
    a.sides('Arm', -9.4, 18.2, -3.3, 5.6, 6.4, 6.6, 'mantle', [0, 0, -9])
    a.sides('Arm', -9.6, 17.7, -3.4, 5.8, 0.7, 6.8, 'brass', [0, 0, -9])
    for z in (-2.4, -0.5, 1.4): a.sides('Arm', -9.7, 16.6, z, 0.5, 1.2, 1.0, 'mantle', [0, 0, -9])
    a.sides('Arm', -8.6, 11.7, -2.6, 5.0, 4.4, 5.2, 'leather')
    a.sides('Arm', -8.8, 11.9, -2.8, 5.4, 0.7, 5.6, 'brass')
    a.sides('Arm', -8.8, 15.2, -2.8, 5.4, 0.7, 5.6, 'brass')
    a.bones_on_sides('rune_%', [-9.5, 14.0, 0], 'armor%Arm')
    a.sides('rune_%', -9.7, 13.1, -0.9, 0.4, 1.8, 1.8, 'violet', [45, 0, 0])
    a.sides('rune_%', -9.75, 13.7, -2.0, 0.3, 0.5, 4.0, 'violet')

    # Legs: open chaps with runes. Boots: spurs that turn, and soles of light.
    a.sides('Leg', -4.3, 3.0, -2.35, 4.25, 9.0, 4.7, 'dark')
    a.sides('Leg', -5.0, 2.8, -2.8, 2.6, 9.0, 5.6, 'leather', [0, 0, 2])
    a.sides('Leg', -5.3, 3.0, -3.0, 0.7, 8.4, 6.0, 'mantle', [0, 0, 2])
    for i, y in enumerate((4.4, 6.6, 8.8)): a.sides('Leg', -5.6, y, -0.7, 0.5, 1.3, 1.3, 'violet' if i != 1 else 'brass', [45, 0, 2])
    a.sides('Leg', -4.7, 6.2, -3.3, 2.6, 2.4, 0.7, 'panel')
    a.sides('Boot', -4.35, 0.6, -2.5, 4.25, 5.6, 5.0, 'leather')
    a.sides('Boot', -4.55, 5.4, -2.7, 4.5, 1.2, 5.4, 'mantle')
    a.sides('Boot', -4.0, 0.6, -4.2, 3.6, 2.2, 2.0, 'leather')
    a.sides('Boot', -3.4, 0.6, -5.2, 2.4, 1.5, 1.2, 'brass')
    a.sides('Boot', -4.45, 0.0, -4.4, 4.4, 0.6, 7.0, 'violet')
    a.sides('Boot', -2.8, 2.0, 2.4, 1.2, 0.7, 1.4, 'brass')
    a.bones_on_sides('spur_%', [-2.2, 2.35, 4.2], 'armor%Boot')
    for turn in (0, 45, 90, 135): a.sides('spur_%', -2.4, 1.1, 4.0, 0.4, 2.5, 0.4, 'violet' if turn % 90 else 'brass', [turn, 0, 0], [-2.2, 2.35, 4.2])

    moves = {'eye': {'rotation': spin(2, 360)}, 'brooch': {'rotation': spin(2, -360)}}
    for side in ('Right', 'Left'):
        moves['rune_' + side] = {'position': wave(0, 0.5, 0)}
        moves['spur_' + side] = {'rotation': spin(0, -360)}
    a.loop('idle', 4.0, moves)
    a.save()


def star(m, bone, center, radius, points, thick, depth, material, start=0.0):
    """The lines of a regular star: two polygons for six points."""
    cx, cy, cz = center
    sides = points // 2
    inner, length = radius * math.cos(math.pi / sides), 2 * radius * math.sin(math.pi / sides)
    for i in range(points):
        m.cube(bone, cx - length / 2, cy + inner - thick, cz - depth / 2 + 0.03 * (i % 2), length, thick, depth, material, [0, 0, start + 360 * i / points], [cx, cy, cz])


def glyphs(m, bone, center, radius, count, size, material):
    """Signs of our own along a circle: a stroke with one or two shorter ones across it."""
    cx, cy, cz = center
    for i in range(count):
        turn, at = [0, 0, 360 * i / count], [cx, cy, cz]
        m.cube(bone, cx - size * 0.12, cy + radius, cz - 0.2, size * 0.24, size, 0.4, material, turn, at)
        for j in range(1 + i % 2):
            wide = size * (0.8 if (i + j) % 3 else 0.55)
            m.cube(bone, cx - wide * (0.5 if i % 3 else 0.15), cy + radius + size * (0.2 + 0.42 * j), cz - 0.17, wide, size * 0.2, 0.34, material, turn, at)


def hexslinger_back():
    """Spell circles behind everything else. Each bonus draws a larger one around the last, and they turn against each other."""
    m = back('hexslinger')
    y, z = 20.0, 10.2
    moves, fast = {}, {}

    def ring(name, deep, turns=None):
        """Without turns, the game turns it together with the Stormrider's drums: see Regalia."""
        bone = m.bone(name, [0, y, z + deep], name[:6])
        if not turns: return bone, (0, y, z + deep)
        moves[name] = {'rotation': spin(2, turns)}
        fast[name] = {'rotation': spin(2, turns)}
        return bone, (0, y, z + deep)

    # A small circle: a ring, signs, a triangle's star, and the cylinder of a revolver in the middle.
    a, at = ring('tier_1_circle_1', 0, 360)
    m.circle(a, at, 5.6, 0.5, 0.5, 18, 'violet')
    m.circle(a, at, 3.6, 0.35, 0.4, 14, 'violet')
    glyphs(m, a, at, 4.15, 9, 1.2, 'violet')
    b, at = ring('tier_1_cylinder_2', -0.3, -360)
    m.drum(b, at, 1.4, 3.6, 'iron', 'z')
    m.circle(b, at, 1.0, 0.9, 1.7, 6, 'brass', part=0.75)
    m.circle(b, at, 1.2, 0.5, 1.9, 6, 'violet', part=0.42)

    # A star of six points in a second ring, with a cartridge at each point.
    c, at = ring('tier_2_clock_1', 0.5)
    m.circle(c, at, 10.0, 0.6, 0.5, 26, 'violet')
    m.circle(c, at, 10.9, 0.3, 0.4, 26, 'brass')
    star(m, c, at, 10.0, 6, 0.4, 0.35, 'violet')
    d, at = ring('tier_2_circle_2', 0.9, 360)
    glyphs(m, d, at, 7.6, 14, 1.5, 'violet')
    for i in range(6):
        turn, pivot = [0, 0, 60 * i + 30], [0, y, z + 0.9]
        m.cube(d, -0.6, y + 9.6, z + 0.3, 1.2, 2.2, 1.2, 'brass', turn, pivot)
        m.cube(d, -0.45, y + 11.7, z + 0.45, 0.9, 1.3, 0.9, 'violet', turn, pivot)

    # The great circle, and six small ones that roll along it.
    e, at = ring('tier_3_circle_1', 1.4, 360)
    m.circle(e, at, 15.6, 0.7, 0.6, 32, 'violet')
    m.circle(e, at, 13.4, 0.35, 0.4, 32, 'violet')
    glyphs(m, e, at, 13.9, 22, 1.5, 'violet')
    m.circle(e, at, 16.4, 1.6, 0.5, 12, 'brass', part=0.12)
    f, at = ring('tier_3_clock_2', 1.9)
    m.circle(f, at, 12.4, 0.3, 0.35, 28, 'brass')
    for i in range(6):
        turn = math.radians(60 * i)
        x, up = 15.9 * math.sin(turn), y + 15.9 * math.cos(turn)
        name = f'tier_3_wheel_{i + 1}'
        wheel = m.bone(name, [x, up, z + 2.0], 'tier_3_clock_2')
        m.circle(wheel, (x, up, z + 2.0), 2.3, 0.45, 0.5, 10, 'violet')
        star(m, wheel, (x, up, z + 2.0), 2.3, 6, 0.3, 0.3, 'violet')
        m.drum(wheel, (x, up, z + 1.9), 0.9, 1.1, 'brass', 'z')
        moves[name] = fast[name] = {'rotation': spin(2, 720)}
    m.loop('idle', 14.0, moves)
    m.loop('move', 4.0, fast)
    m.unfold()
    m.save()


def hexslinger_head():
    """A spell circle that lies above the hat, with six cartridges standing on it."""
    h = GeoModel('hexslinger_head', 'regalia', {'crown': [0, HEAD, 0]})
    h.parts['crown']['rotation'] = [-8, 0, 0]
    # Drawn upright, like the ones on the back, and then laid down.
    flat = h.bone('flat', [0, HEAD, 0], 'crown', [-90, 0, 0])
    outer = h.bone('outer', [0, HEAD, 0], 'flat')
    h.circle(outer, (0, HEAD, 0), 6.4, 0.5, 0.45, 20, 'violet')
    h.circle(outer, (0, HEAD, 0), 4.6, 0.3, 0.35, 16, 'violet')
    glyphs(h, outer, (0, HEAD, 0), 5.0, 12, 1.3, 'violet')
    inner = h.bone('inner', [0, HEAD, 0], 'flat')
    star(h, inner, (0, HEAD, 0), 4.6, 6, 0.35, 0.3, 'violet')
    h.circle(inner, (0, HEAD, 0), 1.3, 0.4, 0.4, 8, 'brass')
    moves = {'crown': {'position': wave(0, 0.4, 0)}, 'outer': {'rotation': spin(2, 360)}, 'inner': {'rotation': spin(2, -360)}, 'shots': {'rotation': spin(1, 720)}}
    h.bone('shots', [0, HEAD, 0], 'crown')
    for i in range(6):
        turn = math.radians(60 * i)
        x, z = 6.6 * math.sin(turn), 6.6 * math.cos(turn)
        shot = h.bone(f'shot_{i + 1}', [x, HEAD + 1.5, z], 'shots', [0, 60 * i, 0])
        h.cube(shot, x - 0.5, HEAD + 0.8, z - 0.5, 1.0, 1.7, 1.0, 'brass')
        h.cube(shot, x - 0.35, HEAD + 2.4, z - 0.35, 0.7, 1.1, 0.7, 'violet')
        moves[f'shot_{i + 1}'] = {'position': wave(0, 0.6, 0, phase=i / 6)}
    h.loop('idle', 8.0, moves)
    h.appear('crown')
    h.save()


ICONS = {
    'item/drake_helm': ['................', '..k..........k..', '.kck...kk...kck.', '.kcck.kCrk.kcrk.', '..kcrkkccrkkcrk.', '...kk4443322kk..', '..k443333333221k', '.k44333333332211',
        '.kEWWk3333kWWE2k', '.kfEEk3333kEEfk.', '..kkkk3Cr2kkkk..', '..k33kCccrk221k.', '..k3kwkccrkwk1k.', '...kkmkkkkkmkk..', '....kllmmddk....', '.....kkkkkk.....'],
    'item/furnaceheart_cuirass': ['.k.kk......kk.k.', 'kwk43kkkkkk32kwk', '.k4433kCrk3322k.', 'k44333kcrk33221k', 'k433k333322k321k', 'kCckk43kk32kkrrk', '.kkk4kEEFFk2kkk.', '...k3kEWWFk22k..',
        '...k3kFWEFk22k..', '...kk4kFfk32kk..', '...kCcCccrrrrk..', '...kl1lmmd1dk...', '...kCc2ccr1rk...', '...kl1lmmd1dk...', '....kpPnnppk....', '.....kkkkkk.....'],
    'item/drakescale_greaves': ['................', '...kkkkkkkkkk...', '...kPPPnnpppk...', '..k4433Er3221k..', '..k4343kk3212k..', '..k3434kk2321k..', '..k4343kk3212k..', '..kCccrkkCcrrk..',
        '..kcwrrkkcwrrk..', '..kccrrkkccrrk..', '..k332k..k221k..', '..k323k..k212k..', '..k332k..k221k..', '..kccrk..kcrrk..', '...kkk....kkk...', '................'],
    'item/talon_boots': ['................', '................', '................', '...kkkkk..kkkkk.', '...kCccrkkCccrk.', '...k4332kk3321k.', '...k3432kk2321k.', '.kkk4332kk3321k.',
        'k4kk3432kk2321k.', '.k334332k33321k.', '.k443332443321k.', 'k44333224333221k', 'kwkwkwk2kwkwkwkk', 'wkwkwkFFwkwkwFFk', '.....kkkk...kkkk', '................'],
    'item/cinder_ring': ['.......F........', '......kEkk......', '.....kFWEFk.....', '.....kEWWEk.....', '.....kfEFfk.....', '....kkrcrrkk....', '...kcrkkkkrrk...', '..kCrk....krrk..',
                          '..kck......krk..', '..kck......krk..', '..kck......krk..', '..kcrk....krrk..', '...kcrkkkkrrk...', '....kccrrrrk....', '.....kkkkkk.....', '................'],
    'item/pilot_light': ['.......kk.......', '......kggk......', '.....kgkknk.....', '......kggk......', '....kkcCcrkk....', '...kcccccrrrk...', '...kkkkkkkkkk...', '...kn..F...bk...',
                          '...kn.FEF..bk...', '...kn.EWE..bk...', '...kn.EWEf.bk...', '...kn.fEFf.bk...', '...kkkkkkkkkk...', '..kcCcccrrrrrk..', '..kkkkkkkkkkkk..', '................'],
    'item/storm_kabuto': ['..kk........kk..', '.kUk........kUk.', '.kuuk..kk..kuuk.', '..ksukkggkkusk..', '...kskkgbkkskk..', '....kTSSSSsk....', '...kTSgSSgssk...', '..kTSSgSSgsssk..',
        '..kggggnnnnbbk..', '.kTkkkkkkkkkksk.', 'kTskUVkkkkUVkssk', 'kSskkkkmmkkkkssk', 'kTsskwwjjiikkskk', '.kkkkwVuuViikkk.', '....kkwkkikk....', '.....kkkkkk.....'],
    'item/dynamo_domaru': ['...kkk....kkk...', '..kTSskkkkSssk..', '.kTSSSSkkSSsssk.', 'kgggkTSggnsskbbk', 'kTwskTSgUnsskjsk', 'kSwskTgUVUnskisk', 'kTwskTSnUbsskjsk', 'kkkkkggggnnbkkkk',
        '...kTwSwSwsk....', '...kSwSwSwsk....', '...kTwSwSwsk....', '...kjwjjwijk....', '...kwjjwwjik....', '...kTwSkSwsk....', '...kggnkgnbk....', '...kkkk.kkkk....'],
    'item/live_wire_haidate': ['................', '...kkkkkkkkkk...', '...kjwjwjwjik...', '..kTwSwkSwSwsk..', '..kSwSwkSwSwsk..', '..kTwSwkSwSwsk..', '..kSwSwkSwSwsk..', '..kggggkgnnnbk..',
        '...kTwSkSwsk....', '...kUkkkkkUk....', '...kTSskSSsk....', '...kTSskSSsk....', '...kgnbkgnbk....', '...kUkkkkkUk....', '....k.....k.....', '................'],
    'item/spring_geta': ['................', '................', '...kkkk..kkkk...', '..kgggnkkgggnk..', '..kTgSskkTgSsk..', '..kTgSskkTgSsk..', '..kTgSskkTgSsk..', '..kTgSskkTgSsk..',
        '.kkTgSskkTgSskk.', '.kwjwjikkwjwjik.', '.kmmmmdkkmmmmdk.', 'kPPPPPPkkPPPPPPk', '.kUkkUkkkkUkkUk.', '.kVkkVk..kVkkVk.', '.kPkkPk..kPkkPk.', '................'],
    'item/copper_band': ['................', '......kkkk......', '.....kUVUuk.....', '......kUuk......', '......kkkk......', '....kkcccrkk....', '...kCckkkkrrk...', '..kCUk....kurk..',
                          '..kck......krk..', '..kUk......kuk..', '..kck......krk..', '..kcUk....kurk..', '...kcckkkkrrk...', '....kccrrrrk....', '.....kkkkkk.....', '................'],
    'item/static_cell': ['......kkkk......', '.....kgggnk.....', '....kkkkkkkk....', '...kcCcccrrrk...', '...kkkkkkkkkk...', '...kT..U...sk...', '...kT.UU...sk...', '...kT.VUUU.sk...',
                          '...kT..UVU.sk...', '...kT...UU.sk...', '...kT..UU..sk...', '...kT..U...sk...', '...kkkkkkkkkk...', '...kcCcccrrrk...', '....kkkkkkkk....', '................'],
    'item/rime_skull': ['.kk..........kk.', 'kwk.k......k.kwk', 'kik.kk....kk.kik', 'kjkkkjk..kjkkkjk', '.kijjk....kjjik.', '..kkjkkkkkkjkk..', '...kkIAAAAakk...', '..kIIAAAAAAaak..',
        '..kIAAAAAAAaak..', '..kIkkkAAkkkak..', '..kAkIkAakIkak..', '..kAakkAakkkqk..', '..qkAakkkkaakq..', '.kqQkAakkaakqqk.', '..kqQkAaaakqqk..', '...kkkkkkkkkk...'],
    'item/frostfur_robe': ['....k.kkkk.k....', '..kkIkIAIAkIkk..', '.kIAAIkkkkAAAak.', 'kIAAAAIkkIAAAaak', 'kqAIAAAIAAAaaqqk', 'kQQaAkAAaAkaqqqk', 'kRQkaQaaQakkQqqk', '.kkkRQQPpQqqkkk.',
        '...kRPPQQpqqk...', '...kRQQPPQqqk...', '...kPPwwwpppk...', '...kgPkwknppk...', '...kRQiwiQqqk...', '..kRQkQQQkqqqk..', '..kRk.kQk.kqqk..', '...k...k...kk...'],
    'item/frostbound_wraps': ['................', '...kkkkkkkkkk...', '...kPPgwwnppk...', '..kRQQPwiPqqqk..', '..kRQQQkkQqqqk..', '..kRQQkkkkQqqk..', '..kPPpkkkkPppk..', '..kRQqkkkkRqqk..',
        '..kPPpkkkkPppk..', '..kRQqk..kRqqk..', '..kPPpk..kPppk..', '..kRQqk..kRqqk..', '..kQkqk..kQkqk..', '..kk.kk..kk.kk..', '................', '................'],
    'item/snowstep_boots': ['................', '................', '..kkkkk..kkkkk..', '..kIAIak.kIAIak.', '..kAIAak.kAIAak.', '..kQaqqk.kQaqqk.', '..kPPPpk.kPPPpk.', '..kQQqqk.kQQqqk.',
        '..kPPPpk.kPPPpk.', '.kPPPPpkkPPPPpk.', 'kPPPPPpkPPPPPpk.', 'kQQQQqqkQQQQqqk.', 'kIAAAaakIAAAaak.', 'IkAkAkkIkAkAkk..', '.I.I.I..I.I.I...', '................'],
    'item/antler_band': ['..k..........k..', '.kwk.k....k.kwk.', '.kik.kk..kk.kik.', '..kjkjk..kjkjk..', '...kjik..kijk...', '....kjkkkkjk....', '....kkIAAakk....', '...kwkAAakiik...',
        '..kwjkkkkkkjik..', '..kwk......kik..', '..kwk......kik..', '..kwk......kik..', '..kwjk....kjik..', '...kwjkkkkjik...', '....kwjjjiik....', '.....kkkkkk.....'],
    'item/bone_charm': ['......kggk......', '.....kg..nk.....', '.....kn..nk.....', '......kggk......', '....kkkkkkkk....', '...kwwwwwwjik...', '..kwwwwwwwjjik..', '..kwkkkwwkkkik..',
        '..kwkIkwwkIkik..', '..kwkkkjjkkkik..', '...kwwjkkjjik...', '....kwjjjjik....', '....kwkikikk....', '...kakkkkkkQk...', '...kAk.kwk.kQk..', '....k...k...k...'],
    'item/beaked_mask': ['......kkkk......', '....kkMLLKkk....', '...kMMLLLLKKk...', '..kMLLkkkkLKKk..', '..kMLkkkkkkLKk..', '.kMLkgnkkgnkLKk.', '.kMLkGYggGYkLKk.', '.kMLkGGkkGGkLKk.',
                         '.kMLkkkPPkkkLKk.', '.kMLLkkPPpkkLKk.', '.kMMLkPPPpkLKKk.', '..kMLLkPPpkLKk..', '..kMMLLkPpkKKk..', '.kMMLLLkPpkKKKk.', '.kLLLKKkkkkKKKk.', '..kkkkkk..kkkk..'],
    'item/apothecary_coat': ['...kkk....kkk...', '..kMMLkkkkLLKk..', '.kMLLMLkKLLKKKk.', 'kMLLLLLPLLLLKKKk', 'kLLLGkLPnLLKKKKk', 'kPPkGGkPLLLKKppk', '.kkkkGkGkLLKkkk.', '...kLkGGknLKk...',
                             '...kMLkGkGkKk...', '...kMLLkGGkKk...', '...kPPPgnGkpk...', '...kMLLPLkKKk...', '..kMLLLPnLLKKk..', '..kMLLLPLLLKKk..', '..kPPPppkPpppk..', '...kkkkk.kkkk...'],
    'item/waxed_breeches': ['................', '...kkkkkkkkkk...', '...kLLLngKKKk...', '..kMLLLnGLLLKk..', '..kMLLLLKLLLKk..', '..kGLLLkkLLLGk..', '..kLLLKkkLLKKk..', '..knnbKkknnbKk..',
                            '..kgnbKkkgnbKk..', '..kbbbKkkbbbKk..', '..kLLKKkkLLKKk..', '..kLLKKkkLLKKk..', '..kLLKKkkLLKKk..', '..kKKKkkkkKKKk..', '...kkk....kkk...', '................'],
    'item/gravedigger_boots': ['................', '................', '................', '..kkkkk..kkkkk..', '..kgnnbkknnnbk..', '..kPPPpkkPPPpk..', '..kPnPpkkPPnpk..', '..kPnPpkkPPnpk..',
                               '..kPPPpkkPPPpk..', '.kPPPPpkkPPPPpk.', 'kPPPPPpkkPPPPPpk', 'kPPPPPpkkPPPPPpk', 'klhllldkkdllhhlk', 'kkkkkkkkkkkkkkkk', '................', '................'],
    'item/vector_ring': ['......kkkk......', '.....kGYGtk.....', '....kGYYGGtk....', '.....kGGttk.....', '......kkkk......', '....kkdlddkk....', '...kldkkkkddk...', '..khdk....kddk..',
                         '..klk......kdk..', '..klk......kdk..', '..klk......kdk..', '..kldk....kddk..', '...kldkkkkddk...', '....kllddddk....', '.....kkkkkk.....', '................'],
    'item/leech_jar': ['.....kkkkkk.....', '.....kPPppk.....', '....kggnnbbk....', '.....kkkkkk.....', '....kI....hk....', '...kI......hk...', '...kGtGGtGttk...', '...kGGYGGGttk...',
                       '...kGkkkGGttk...', '...kkpPPkGttk...', '...kGkkPPkttk...', '...kGGGkPpktk...', '...kGYGGkkttk...', '...kGGGGGtttk...', '....kkkkkkkk....', '................'],
    'item/seers_brim': ['................', '.....kkk.kkk....', '....kJJHkHHDk...', '....kJHHHHDDk...', '...kJJHHHHDDk...', '...kJHHHHHDDDk..', '...kPPgggpppk...', '...kPgXZXnppk...',
                        '.kkkPgXXvnpppkk.', 'kJJkkkgnnkkkkHDk', 'kgJJJJHHHHHHDDnk', '.kggJJHHHHDDnnk.', '..kkggggnnnnkk..', '....kkkkkkkk....', '................', '................'],
    'item/gunslingers_mantle': ['....kk....kk....', '..kkJJkkkkHDkk..', '.kJJJJgXvnHHDDk.', 'kJJJHHgvvnHHHDDk', 'kJJHHHHnbHHHHDDk', 'kgJHHHHHHHHHDDnk', '.kgJHHHHHHHDDnk.', '..kkgHHHHHDnkk..',
                                '...kPkgHDnkpk...', '...kPPPkkpppk...', '...kXPgPPPXpk...', '...kPXPgPXPpk...', '...kgPPXXPPnk...', '...kPgXPPXnpk...', '....kkkkkkkk....', '................'],
    'item/warded_chaps': ['................', '...kkkkkkkkkk...', '...JJJJgnHHHH...', '..kXPPPPpppPvk..', '..kXPPPPpppPvk..', '..kgPPPkkPPpnk..', '..kXPPpkkPPpvk..', '..kXgnbkkgnbvk..',
                          '..kggnbkkgnbnk..', '..kXPPpkkPPpvk..', '..kXPPpkkPPpvk..', '..kgPPpkkPPpnk..', '..kXPPpkkPPpvk..', '..kXppkkkkppvk..', '...kkk....kkk...', '................'],
    'item/lightfoot_boots': ['................', '................', '..kkkkk..kkkkk..', '..kJJHDkkJJHDk..', '..kgnnbkkgnnbk..', '..kPPPpkkPPPpk..', '..kPPPpkkPPPpk..', '..kPXPpkkPXPpk..',
                             '..kPPPpkkPPPpk..', '.kPPPPpkkPPPPpk.', 'kggPPPpkkPPPPnnk', 'kgPPPPpkkPPPPpnk', 'kkkkkkkkkkkkkkkk', 'kXZXXXvkkvXXXZXk', '.vXXv......vXXv.', '................'],
    'item/cartridge_ring': ['.....kkkkkk.....', '....kXkXkXkk....', '....kgkgknkk....', '....kgkgknkk....', '.....kkkkkk.....', '....kkngnnkk....', '...kgnkkkknnk...', '..kgnk....knnk..',
                            '..kgk......knk..', '..kgk......knk..', '..kgk......knk..', '..kgnk....knnk..', '...kgnkkkknnk...', '....kggnnnnk....', '.....kkkkkk.....', '................'],
    'item/soul_vial': ['......kkkk......', '......kPpk......', '.....kggnbk.....', '......kIhk......', '......kIhk......', '.....kI..hk.....', '....kI....hk....', '...kI..XX..hk...',
                       '...kXXXZXXXvk...', '..kXXZZZZXXvvk..', '..kXXZkZkZXvvk..', '..kXXZZZZXXvvk..', '...kXXZXZXvvk...', '....kXXXXvvk....', '.....kkkkkk.....', '................'],
}


def write():
    for make in (dragoon, dragoon_back, dragoon_head, stormrider, stormrider_back, stormrider_head,
                 frost_witch, frost_witch_back, frost_witch_head, plague_doctor, plague_doctor_back, plague_doctor_head, hexslinger, hexslinger_back, hexslinger_head): make()
    icons(ICONS)
