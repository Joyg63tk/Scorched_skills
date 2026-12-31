"""The models and icons of the armor sets after the Paladin. Run armor_models.py, which calls this and says where everything goes."""
import math

from armor_models import HEAD, PIVOTS, SWEEP, TIERS, GeoModel, icons, spin, wave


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
    x, y, near, far = 2.75, 20.0, 8.6, 22.6
    moves, fast = {}, {}

    # The harness, and a jet between the struts.
    m.mid(one, 17.6, 7.8, 4.4, 4.8, 1.3, 'lacquer')
    m.drum(one, (0, 20.0, 9.3), 2.0, 3.0, 'iron', 'z')
    m.drum(one, (0, 20.0, 10.3), 0.6, 2.2, 'ember', 'z')

    m.bones_on_sides('strut_%', [-x, y, near], 'root')
    m.sides('strut_%', -x - 0.55, y - 0.55, near, 1.1, 1.1, far - near, 'iron')
    m.sides('strut_%', -x - 0.2, y - 0.7, near + 1, 0.4, 1.4, far - near - 2, 'ember')
    for z in (near - 0.2, near + 4.2, far - 1.6): m.sides('strut_%', -x - 0.75, y - 0.75, z, 1.5, 1.5, 1.0, 'copper')
    m.bones_on_sides('piston_%', [-x + 0.9, y - 0.9, near + 1], 'strut_%')
    m.sides('piston_%', -x + 0.5, y - 1.3, near + 1.4, 0.7, 0.7, 5.0, 'copper')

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
    y, z = 20.0, 16.4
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


# Whaler

def whaler():
    a = GeoModel('whaler', 'armor', PIVOTS)
    head, body = a.parts['armorHead'], a.parts['armorBody']

    # Lookout's Hood: a deep hood with a spyglass over one eye.
    a.mid(head, 23.6, 3.4, 9.4, 8.6, 1.4, 'oilskin')
    a.mid(head, 31.6, -5.0, 9.4, 1.3, 9.8, 'oilskin')
    a.mid(head, 32.6, -3.2, 6.4, 0.9, 7.8, 'oilskin')
    a.mid(head, 32.4, 2.6, 4.2, 1.2, 3.8, 'oilskin', turn=[-24, 0, 0])
    a.mid(head, 30.9, 5.2, 2.4, 1.2, 2.4, 'oilskin', turn=[-46, 0, 0])
    a.mid(head, 31.2, -6.2, 9.8, 2.0, 1.6, 'oilskin', turn=[12, 0, 0])                       # brim over the face
    a.mid(head, 30.9, -6.5, 10.0, 0.6, 0.8, 'ivory', turn=[12, 0, 0])
    a.mid(head, 24.0, -4.4, 8.6, 7.4, 0.5, 'dark')
    for side in (1, -1):
        a.cube(head, -5.0 if side > 0 else 4.0, 23.4, -5.2, 1.0, 9.0, 9.6, 'oilskin')
        a.cube(head, -5.1 if side > 0 else 4.2, 23.2, -6.0, 0.9, 8.4, 1.0, 'ivory', [0, 0, 3 * side])
    a.mid(head, 23.4, -5.0, 8.0, 3.2, 1.0, 'leather')                                        # collar over the mouth
    a.cube(head, 1.0, 27.5, -4.7, 1.9, 1.0, 0.4, 'ice')
    a.drum(head, (-2.0, 28.0, -5.4), 2.0, 2.8, 'brass', 'z')
    glass = a.bone('spyglass', [-2.0, 28.0, -6.2], 'armorHead')
    a.drum(glass, (-2.0, 28.0, -6.8), 1.8, 2.3, 'iron', 'z')
    a.drum(glass, (-2.0, 28.0, -7.7), 0.6, 2.7, 'brass', 'z')
    a.drum(glass, (-2.0, 28.0, -7.9), 0.5, 1.8, 'ice', 'z')

    # Blubber Coat: a heavy double-breasted coat, tied with rope, with a lamp of ice.
    a.mid(body, 11.6, -2.5, 9.0, 12.7, 5.0, 'oilskin')
    a.mid(body, 13.0, -3.1, 9.4, 9.8, 6.2, 'oilskin')
    for side in (1, -1):
        a.cube(body, -4.6 if side > 0 else 0.5, 13.0, -3.9, 4.1, 9.4, 1.0, 'oilskin', [0, 5 * side, 0], [0, 18, -3.4])
        a.cube(body, -4.4 if side > 0 else 1.6, 20.6, -4.4, 2.8, 2.8, 1.0, 'ivory', [0, 0, 24 * side])        # lapels
        for y in (14.0, 16.4, 18.8): a.cube(body, -2.2 if side > 0 else 1.2, y, -4.3, 1.0, 1.0, 0.6, 'brass')
        a.cube(body, -4.9 if side > 0 else 3.7, 22.2, -3.4, 1.2, 2.0, 6.8, 'ivory', [0, 0, 10 * side])
    a.mid(body, 22.8, -3.6, 8.6, 2.0, 7.4, 'ivory')                                          # fur
    a.mid(body, 24.0, 2.0, 8.0, 2.4, 1.8, 'ivory')
    a.mid(body, 11.0, -3.5, 9.8, 0.8, 7.0, 'leather')                                        # rope, wound twice
    a.mid(body, 12.0, -3.6, 9.9, 0.8, 7.1, 'leather')
    a.mid(body, 10.6, -4.2, 2.2, 2.6, 0.9, 'brass')
    a.mid(body, 13.6, 2.8, 7.0, 7.6, 0.9, 'panel')
    lamp = a.bone('lamp', [3.4, 11.4, -4.0], 'armorBody')
    a.drum(lamp, (3.4, 10.6, -4.4), 0.5, 1.9, 'brass', 'y')
    a.drum(lamp, (3.4, 9.4, -4.4), 1.9, 1.5, 'ice', 'y')
    a.drum(lamp, (3.4, 8.2, -4.4), 0.5, 1.9, 'brass', 'y')
    for k, x in enumerate((-4.6, -3.2)):                                                     # harpoon hooks
        hook = a.bone(f'hook_{k + 1}', [x, 11.2, -4.0], 'armorBody')
        a.cube(hook, x - 0.25, 7.4, -4.3, 0.5, 4.0, 0.5, 'iron')
        a.cube(hook, x - 0.25, 7.0, -4.3, 0.5, 0.6, 1.6, 'iron')
        a.cube(hook, x - 0.25, 7.2, -3.0, 0.5, 1.6, 0.5, 'ice', [20, 0, 0])

    # Arms: rubbery sleeves, a bone plate on one shoulder's edge and rope around the wrists.
    a.sides('Arm', -8.5, 13.6, -2.5, 4.8, 10.8, 5.0, 'oilskin')
    a.sides('Arm', -9.4, 21.0, -3.3, 5.4, 3.4, 6.6, 'oilskin', [0, 0, -14])
    a.sides('Arm', -9.6, 20.5, -3.5, 5.6, 0.9, 7.0, 'ivory', [0, 0, -14])
    a.sides('Arm', -9.6, 23.0, -2.4, 4.6, 1.6, 4.8, 'panel', [0, 0, -18])
    for i, z in enumerate((-2.0, 0.0, 2.0)): a.sides('Arm', -9.9, 23.6, z - 0.4, 1.0, 2.2 - 0.4 * abs(i - 1), 0.8, 'ivory', [0, 0, 26])
    a.sides('Arm', -8.8, 11.6, -2.8, 5.3, 4.4, 5.6, 'leather')
    for y in (12.4, 13.6, 14.8): a.sides('Arm', -9.0, y, -3.0, 5.6, 0.5, 6.0, 'ivory')
    a.sides('Arm', -9.4, 13.0, -0.7, 0.7, 1.4, 1.4, 'ice')

    # Legs: the coat's long tails over high waders. Boots with spikes of ice.
    a.sides('Leg', -4.35, 2.6, -2.4, 4.3, 9.4, 4.8, 'dark')
    a.sides('Leg', -4.6, 2.8, -2.7, 4.5, 4.6, 5.4, 'leather')
    a.sides('Leg', -5.2, 2.2, -2.9, 0.7, 9.6, 6.0, 'oilskin', [0, 0, -5], [-4.8, 11.8, 0])
    a.sides('Leg', -4.9, 1.8, 2.8, 4.8, 10.0, 0.7, 'oilskin', [6, 0, 0], [-2, 11.8, 2.8])
    a.sides('Leg', -4.9, 3.0, -3.5, 3.0, 8.8, 0.6, 'oilskin', [-5, 0, 0], [-2, 11.8, -3.2])
    a.sides('Leg', -4.95, 2.6, -3.6, 3.1, 0.8, 0.8, 'ivory', [-5, 0, 0], [-2, 11.8, -3.2])
    a.sides('Leg', -4.95, 1.4, 2.7, 4.9, 0.8, 0.9, 'ivory', [6, 0, 0], [-2, 11.8, 2.8])
    a.sides('Boot', -4.4, 0.4, -2.6, 4.35, 5.4, 5.2, 'leather')
    a.sides('Boot', -4.6, 5.0, -2.9, 4.5, 1.3, 5.8, 'ivory')
    a.sides('Boot', -4.2, 0.4, -4.4, 3.9, 2.4, 2.2, 'leather')
    a.sides('Boot', -4.5, 0.4, -4.6, 4.45, 0.7, 7.4, 'iron')
    for z in (-4.2, -2.4, 0.0, 1.8):
        a.sides('Boot', -4.4, -0.1, z, 0.7, 0.7, 0.7, 'ice')
        a.sides('Boot', -0.9, -0.1, z, 0.7, 0.7, 0.7, 'ice')
    a.sides('Boot', -3.0, 2.0, -5.0, 1.5, 1.5, 0.9, 'ice', [0, 0, 45])
    a.sides('Boot', -5.0, 1.6, -1.6, 0.7, 1.0, 3.6, 'brass')

    a.loop('idle', 4.0, {'spyglass': {'position': wave(0, 0, 0.35, start=(0, 0, 0.2))}, 'lamp': {'rotation': wave(6, 0, 5)},
                         'hook_1': {'rotation': wave(5, 0, 4, phase=0.2)}, 'hook_2': {'rotation': wave(5, 0, 4, phase=0.35)}})
    a.save()


def whaler_back():
    """The skeleton of a whale that swims behind the back: a spine with a sail of bones, then flippers, then the tail and its fluke."""
    m = back('whaler')
    moves, fast = {}, {}

    def vertebra(name, parent, y, z, wide, phase, turn):
        """One link of the spine, that hangs from the one before."""
        link = m.bone(name, [0, y, z], parent, [turn, 0, 0])
        m.mid(link, y - 2.3, z - 0.9, wide, 2.0, 1.8, 'ivory')
        m.mid(link, y - 1.8, z - 0.55, wide + 0.9, 1.0, 1.1, 'ivory')
        m.mid(link, y - 2.8, z - 0.5, wide * 0.45, 3.2, 1.0, 'ice')
        for out, size in ((moves, 3), (fast, 6)): out[name] = {'rotation': wave(size, 0, size * 0.7, phase=phase)}
        return link

    def spine(link, y, z, length, lean):
        """A ray of the sail, up and back from its link."""
        m.mid(link, y - 1.6, z + 0.4, 0.8, length, 1.0, 'ivory', turn=[lean, 0, 0], pivot=[0, y - 1.6, z + 0.6])
        m.mid(link, y - 1.6 + length * 0.75, z + 0.55, 0.5, length * 0.4, 0.7, 'ice', turn=[lean, 0, 0], pivot=[0, y - 1.6, z + 0.6])

    parent = 'tier_1'
    for i in range(3):
        y, z = 23.0 - 2.9 * i, 13.6
        link = vertebra(f'tier_1_link_{i + 1}', parent, y, z, 2.6 + 0.3 * i, -0.09 * i, 0)
        spine(link, y, z, 7.0 - 0.9 * i, 14 + 8 * i)
        parent = f'tier_1_link_{i + 1}'
    m.pair(m.parts['tier_1_link_1'], 1.2, 21.0, 13.0, 3.4, 0.8, 0.9, 'ivory')
    m.drum(m.parts['tier_1_link_1'], (0, 23.6, 13.6), 1.4, 3.0, 'brass', 'y')
    m.drum(m.parts['tier_1_link_1'], (0, 24.4, 13.6), 0.6, 2.0, 'ice', 'y')

    for i in range(3):
        y = 14.3 - 2.9 * i
        link = vertebra(f'tier_2_link_{i + 1}', parent, y, 13.6, 3.2 - 0.3 * i, -0.27 - 0.09 * i, 4)
        spine(link, y, 13.6, 4.4 - 0.7 * i, 38 + 6 * i)
        for k in (1, -1):                                                                    # ribs that bend forward
            m.cube(link, 1.4 if k > 0 else -5.0, y - 1.7, 13.2, 3.6, 0.7, 0.8, 'ivory', [0, 0, -14 * k], [1.4 * k, y - 1.4, 13.6])
            m.cube(link, 4.4 if k > 0 else -5.0, y - 3.6, 13.25, 0.6, 2.4, 0.7, 'ivory', [0, 0, -14 * k], [1.4 * k, y - 1.4, 13.6])
        parent = f'tier_2_link_{i + 1}'
    # Flippers: an arm and four fingers with ice between them.
    m.bones_on_sides('tier_2_flipper_%', [-1.8, 20.0, 14.6], 'tier_1', [0, SWEEP / 2, 66])
    m.sides('tier_2_flipper_%', -2.5, 15.2, 14.0, 1.4, 4.8, 1.2, 'ivory')
    m.sides('tier_2_flipper_%', -2.8, 14.6, 13.8, 2.0, 1.4, 1.6, 'brass')
    for i, (turn, length) in enumerate(((-20, 6.0), (-4, 7.6), (12, 7.0), (30, 5.2))):
        name = f'tier_2_finger_{i + 1}_%'
        m.bones_on_sides(name, [-1.8, 15.0, 14.6], 'tier_2_flipper_%', [0, 0, turn])
        m.sides(name, -2.15, 15.0 - length, 14.3 + 0.12 * i, 0.7, length, 0.7, 'ivory')
        m.sides(name, -2.7, 15.4 - length * 0.9, 14.55 + 0.12 * i, 1.8, length * 0.7, 0.25, 'ice')
        for side, k in (('Right', 1), ('Left', -1)):
            moves[name.replace('%', side)] = {'rotation': wave(0, 0, 3 * k, phase=-0.1 * i)}
            fast[name.replace('%', side)] = {'rotation': wave(0, 0, 6 * k, phase=-0.1 * i)}
    for side, k in (('Right', 1), ('Left', -1)):
        moves['tier_2_flipper_' + side] = {'rotation': wave(0, 8 * k, 9 * k)}
        fast['tier_2_flipper_' + side] = {'rotation': wave(0, 14 * k, 18 * k, start=(0, 0, -8 * k))}

    # The tail bends away from the legs. Each link turns a little more.
    for i in range(4):
        y = 5.6 - 2.9 * i
        vertebra(f'tier_3_link_{i + 1}', parent, y, 13.6, 2.3 - 0.35 * i, -0.54 - 0.09 * i, -26)
        parent = f'tier_3_link_{i + 1}'
    m.bones_on_sides('tier_3_fluke_%', [-0.4, -6.0, 13.6], 'tier_3_link_4', [0, 0, 62])
    for i, (turn, length, wide) in enumerate(((0, 11.0, 1.4), (12, 9.0, 2.2), (26, 6.4, 2.4))):
        m.sides('tier_3_fluke_%', -0.4 - wide / 2, -6.0 - length, 13.2 + 0.18 * i, wide, length, 0.8 - 0.15 * i, 'ice' if i else 'ivory', [0, 0, turn], [-0.4, -6.0, 13.6])
    m.sides('tier_3_fluke_%', -1.3, -8.0, 12.9, 1.8, 2.4, 1.4, 'brass')
    # Two more rays make the sail tall.
    for i, (length, lean) in enumerate(((13.0, -4), (10.5, 8))):
        name = f'tier_3_ray_{i + 1}'
        ray = m.bone(name, [0, 21.6 - 2.0 * i, 14.6], 'tier_1', [lean, 0, 0])
        m.mid(ray, 21.6 - 2.0 * i, 14.2, 0.9, length, 1.1, 'ivory')
        m.mid(ray, 22.6 - 2.0 * i, 14.9, 0.4, length * 0.8, 1.7, 'ice')
        m.mid(ray, 21.2 - 2.0 * i + length, 14.4, 0.5, 1.8, 0.7, 'ice')
        moves[name] = {'rotation': wave(4, 0, 3, phase=-0.1 * i)}
        fast[name] = {'rotation': wave(7, 0, 5, phase=-0.1 * i, start=(10, 0, 0))}
    for side, k in (('Right', 1), ('Left', -1)):
        moves['tier_3_fluke_' + side] = {'rotation': wave(14, 0, 5 * k, phase=0.1)}
        fast['tier_3_fluke_' + side] = {'rotation': wave(26, 0, 9 * k, phase=0.1)}
    m.loop('idle', 5.0, moves)
    m.loop('move', 1.4, fast)
    m.unfold()
    m.save()


def whaler_head():
    """A crown of ice around a ring of whalebone, and a harpoon that turns the other way."""
    h = GeoModel('whaler_head', 'regalia', {'crown': [0, HEAD, 0]})
    h.parts['crown']['rotation'] = [-6, 0, 0]
    ring = h.bone('ring', [0, HEAD, 0], 'crown')
    h.circle(ring, (0, HEAD, 0), 5.0, 0.9, 0.9, 14, 'ivory', 'y')
    h.circle(ring, (0, HEAD, 0), 4.8, 1.3, 1.2, 6, 'brass', 'y', part=0.15)
    moves = {'crown': {'position': wave(0, 0.4, 0)}, 'ring': {'rotation': spin(1, 360)}, 'harpoon': {'rotation': spin(1, -360)}}
    for i in range(12):
        turn = math.radians(30 * i)
        x, z, high = 5.5 * math.sin(turn), 5.5 * math.cos(turn), (3.6, 1.6, 2.4, 1.6)[i % 4]
        shard = h.bone(f'shard_{i + 1}', [x, HEAD + 0.4, z], 'ring', [0, 30 * i, 0])
        h.cube(shard, x - 0.45, HEAD + 0.4, z - 0.4, 0.9, high * 0.7, 0.8, 'ice', [12, 0, 0])
        h.cube(shard, x - 0.25, HEAD + 0.4 + high * 0.65, z - 0.2, 0.5, high * 0.5, 0.4, 'ice', [12, 0, 0], [x, HEAD + 0.4, z])
        moves[f'shard_{i + 1}'] = {'position': wave(0, 0.35, 0, phase=i / 6)}
    harpoon = h.bone('harpoon', [0, HEAD + 0.2, 0], 'crown')
    h.mid(harpoon, HEAD, -3.6, 0.4, 0.4, 7.0, 'iron')
    h.mid(harpoon, HEAD - 0.15, -4.4, 0.7, 0.7, 1.4, 'ice')
    for k in (1, -1): h.cube(harpoon, -0.2 + 0.5 * k, HEAD, -3.6, 0.4, 0.4, 1.6, 'ice', [0, 32 * k, 0], [0, HEAD, -3.8])
    h.drum(harpoon, (0, HEAD + 0.2, 0), 1.0, 1.3, 'brass', 'y')
    h.loop('idle', 8.0, moves)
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
    y, z = 20.0, 18.6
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
    'item/lookouts_hood': ['.......kk.......', '.....kkQqkk.....', '....kRQQQqqk....', '...kRQQQQQqqk...', '..kwwwwwwwjjik..', '..kRQkkkkkkqqk..', '..kQkkkkkkkkqk..', '.kRQkgggkAAkqqk.',
                           '.kQkgbAbgkkkkqk.', '.kQkgAIAbkkkkqk.', '.kQkkgbgkkkkqqk.', '..kQkPPPPPpkqk..', '..kQQkPPPpkqqk..', '...kQQkkkkqqk...', '....kkkkkkkk....', '................'],
    'item/blubber_coat': ['...kkk....kkk...', '..kwwjkkkkjjik..', '.kRwwwjjjjjiqqk.', 'kRQQwjQqQqjiqqqk', 'kQQQQwQqQjiqqqqk', 'kwjQQQgqQnqqqjik', '.kkkQQQqQqqqkkk.', '...kRQgqQnqqk...',
                          '...kQQQqQqqqk...', '...kPPPgnpppk...', '...kQAkqQqqqk...', '..kRQIAkQnqqqk..', '..kQQAakQqqqqk..', '..kwwjjjjjjiik..', '...kkkkkkkkkk...', '................'],
    'item/oilskin_waders': ['................', '...kkkkkkkkkk...', '...jjjjjjjjjj...', '..kQPPPPpppPqk..', '..kQPPPPpppPqk..', '..kjPPPkkPPpik..', '..kQPPpkkPPpqk..', '..kQQQqkkQQqqk..',
                            '..kjQQqkkQQqik..', '..kQPPpkkPPpqk..', '..kQPPpkkPPpqk..', '..kjPPpkkPPpik..', '..kQPPpkkPPpqk..', '..kwwjjkkjjiik..', '...kkk....kkk...', '................'],
    'item/ice_creepers': ['................', '................', '................', '..kkkkk..kkkkk..', '..kwjjikkwjjik..', '..kPPPpkkPPPpk..', '..kPPPpkkPPPpk..', '..kPPPpkkPPPpk..',
                          '..kPPPpkkPPPpk..', '.kPPPPpkkPPPPpk.', 'kPPPPPpkkPPPPPpk', 'kPPPPPpkkPPPPPpk', 'klmmlldkkdllmmlk', 'kA.A.A.A..A.A.A.', '................', '................'],
    'item/bowhead_ring': ['......kkkk......', '.....kAIAak.....', '.....kIIAak.....', '.....kAAaak.....', '......kkkk......', '....kkjwjjkk....', '...kwjkkkkjjk...', '..kwjk....kjjk..',
                          '..kwk......kjk..', '..kwk......kjk..', '..kwk......kjk..', '..kwjk....kjjk..', '...kwjkkkkjjk...', '....kwwjjjjk....', '.....kkkkkk.....', '................'],
    'item/scrimshaw_tooth': ['......kk........', '.....kggk.......', '.....knbk.......', '....kkkkkk......', '...kwwwjjik.....', '...kwqwqjik.....', '...kwwqwqjik....', '....kwqwjjik....',
                             '....kwwqqqjik...', '.....kwwqjjik...', '.....kwwjqjik...', '......kwwjjik...', '.......kwjjik...', '........kwjik...', '.........kwik...', '..........kk....'],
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
                 whaler, whaler_back, whaler_head, plague_doctor, plague_doctor_back, plague_doctor_head, hexslinger, hexslinger_back, hexslinger_head): make()
    icons(ICONS)
