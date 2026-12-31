"""The models and icons of the armor sets after the Paladin. Run armor_models.py, which calls this and says where everything goes."""
import math

from armor_models import HEAD, PIVOTS, SWEEP, TIERS, GeoModel, icons, spin, wave


def back(name):
    """A back piece with a bone for each bonus."""
    m = GeoModel(name + '_back', 'regalia', {'root': [0, 14, 4]})
    for tier in range(1, TIERS + 1): m.bone(f'tier_{tier}', [0, 12, 5], 'root')
    return m


def flicker(size, phase):
    """Flames that jump up and down, several times per loop."""
    return lambda t: [1 - size * 0.3 * math.sin(2 * math.pi * (2 * t + phase)), 1 + size * math.sin(2 * math.pi * (3 * t + phase)), 1 - size * 0.3 * math.sin(2 * math.pi * (2 * t + phase))]


# Stoker

def stoker():
    a = GeoModel('stoker', 'armor', PIVOTS)
    head, body = a.parts['armorHead'], a.parts['armorBody']

    # Furnace Mask: a riveted kettle with a grate in front of the fire.
    a.mid(head, 24.0, -4.6, 9.2, 8.2, 9.2, 'panel')
    a.drum(head, (0, 32.6, 0), 1.2, 8.6, 'iron', 'y')
    a.drum(head, (0, 33.4, 0), 0.9, 6.0, 'copper', 'y')
    a.drum(head, (0, 34.1, 0), 0.8, 2.4, 'brass', 'y')
    a.mid(head, 31.0, -5.0, 9.9, 1.3, 10.0, 'copper')                      # band
    a.mid(head, 28.2, -5.1, 7.4, 2.2, 0.8, 'dark')                         # eyes
    a.pair(head, 0.9, 28.6, -5.35, 2.3, 1.3, 0.4, 'ember')
    a.mid(head, 28.0, -5.6, 1.1, 2.9, 0.8, 'brass')
    a.mid(head, 23.4, -6.1, 7.0, 4.5, 1.6, 'iron')                         # grate
    a.mid(head, 23.9, -6.25, 5.6, 3.5, 0.3, 'ember')
    for i in range(5): a.cube(head, -2.755 + i * 1.24, 23.7, -6.6, 0.55, 3.9, 0.5, 'dark')
    a.mid(head, 25.4, -6.75, 6.2, 0.5, 0.4, 'copper')
    a.mid(head, 22.9, -6.4, 7.6, 0.8, 2.2, 'copper')
    for side in (1, -1):
        x = -5.0 * side
        a.drum(head, (x, 25.6, -1.6), 1.6, 3.4, 'copper')                  # filters
        a.drum(head, (x - 0.7 * side, 25.6, -1.6), 0.8, 2.0, 'ember')
        a.cube(head, x - 0.5, 25.2, 0.0, 1.0, 1.0, 4.6, 'brass')           # pipes to the back
        a.cube(head, x - 0.5, 25.2, 4.0, 1.0, 5.4, 1.0, 'brass')
    a.mid(head, 23.2, 3.4, 8.6, 2.6, 1.8, 'iron')

    # Boiler Cuirass: a barrel with a furnace door, a gauge and pipes.
    a.mid(body, 11.6, -2.4, 8.8, 12.7, 4.8, 'dark')
    a.mid(body, 13.2, -3.4, 9.2, 9.6, 6.6, 'iron')
    a.mid(body, 14.2, -4.3, 7.4, 7.6, 1.2, 'panel')
    for y in (13.0, 18.0, 22.0): a.mid(body, y, -3.7, 9.6, 1.0, 7.2, 'copper')
    a.drum(body, (0, 16.4, -4.6), 1.0, 5.6, 'copper', 'z')                 # furnace door
    a.drum(body, (0, 16.4, -4.9), 0.9, 4.4, 'dark', 'z')
    fire = a.bone('fire', [0, 16.4, -5.2], 'armorBody')
    a.drum(fire, (0, 16.4, -5.25), 0.7, 3.8, 'ember', 'z')
    for i in range(3): a.mid(body, 15.05 + i * 1.15, -5.95, 4.2, 0.35, 0.5, 'iron')
    a.drum(body, (-2.7, 21.0, -4.6), 1.0, 2.6, 'brass', 'z')               # gauge
    a.drum(body, (-2.7, 21.0, -4.9), 0.7, 2.0, 'ivory', 'z')
    needle = a.bone('needle', [-2.7, 21.0, -5.3], 'armorBody')
    a.cube(needle, -2.85, 20.9, -5.45, 0.3, 1.1, 0.2, 'ember')
    a.cube(body, 1.4, 19.2, -5.0, 1.1, 4.2, 1.1, 'brass')                  # pipes
    a.cube(body, 2.9, 19.2, -4.9, 0.9, 4.2, 0.9, 'copper')
    a.cube(body, 1.2, 19.8, -5.2, 2.9, 0.7, 1.4, 'iron')
    a.mid(body, 23.4, -2.9, 8.0, 1.6, 6.2, 'copper')                       # collar
    a.mid(body, 24.0, 2.0, 7.8, 2.2, 1.2, 'iron')
    a.mid(body, 10.5, -3.2, 9.2, 2.0, 6.4, 'leather')
    a.mid(body, 10.3, -3.8, 3.0, 2.4, 0.8, 'brass')
    a.mid(body, 10.9, -4.0, 1.6, 1.2, 0.4, 'ember')
    for side in (1, -1): a.cube(body, -4.4 if side > 0 else 3.4, 8.3, -3.0, 1.0, 2.4, 2.4, 'leather')

    # Arms: domes on the shoulders, with a valve wheel, over leather sleeves.
    a.sides('Arm', -8.4, 14.0, -2.4, 4.7, 10.4, 4.8, 'leather')
    a.sides('Arm', -8.9, 19.2, -3.1, 5.0, 3.4, 6.2, 'iron', [0, 0, -8])
    a.sides('Arm', -9.6, 21.8, -3.7, 6.0, 3.0, 7.4, 'panel', [0, 0, -12])
    a.sides('Arm', -9.0, 24.4, -2.7, 4.8, 1.2, 5.4, 'copper', [0, 0, -12])
    a.sides('Arm', -9.8, 21.3, -3.9, 6.2, 0.8, 7.8, 'copper', [0, 0, -12])
    a.bones_on_sides('valve_%', [-9.9, 23.0, 0], 'armor%Arm', [0, 0, -12])
    for turn in (0, 45, 90, 135): a.sides('valve_%', -10.6, 21.4, -0.3, 0.5, 3.2, 0.6, 'brass', [turn, 0, 0], [-10.3, 23.0, 0])
    a.sides('valve_%', -10.9, 22.5, -0.5, 1.1, 1.0, 1.0, 'ember')
    a.sides('Arm', -8.7, 11.7, -2.7, 5.2, 4.6, 5.4, 'panel')
    a.sides('Arm', -8.9, 15.9, -2.9, 5.6, 0.9, 5.8, 'copper')
    a.sides('Arm', -9.4, 12.4, -1.6, 0.9, 3.2, 3.2, 'copper')
    for i in range(3): a.sides('Arm', -9.6, 12.8 + i * 0.95, -1.2, 0.4, 0.5, 2.4, 'ember')
    a.sides('Arm', -7.9, 16.6, -3.0, 0.8, 5.0, 0.8, 'copper')

    # Legs: leather chaps with knee plates. Boots: heat comes out of the soles.
    a.sides('Leg', -4.3, 3.0, -2.35, 4.25, 9.0, 4.7, 'dark')
    a.sides('Leg', -4.7, 3.4, -2.8, 2.6, 8.2, 5.6, 'leather')
    a.sides('Leg', -4.4, 7.6, -3.2, 4.2, 3.6, 1.0, 'panel', [4, 0, 0])
    a.sides('Leg', -4.1, 4.3, -3.5, 3.6, 3.0, 1.6, 'copper')
    a.sides('Leg', -3.2, 5.0, -3.8, 1.8, 1.6, 0.5, 'iron')
    a.sides('Leg', -5.2, 7.0, -1.6, 0.8, 4.0, 3.2, 'iron', [0, 0, 6])
    a.sides('Leg', -5.4, 7.8, -0.9, 0.5, 0.5, 1.8, 'ember', [0, 0, 6])
    a.sides('Boot', -4.4, 0.0, -2.6, 4.3, 5.4, 5.2, 'iron')
    a.sides('Boot', -4.6, 4.6, -2.9, 4.5, 1.4, 5.8, 'copper')
    a.sides('Boot', -4.2, 0.0, -4.4, 3.9, 2.8, 2.2, 'panel')
    a.sides('Boot', -4.5, 0.0, -4.6, 4.45, 0.9, 7.4, 'dark')
    a.sides('Boot', -4.65, 0.3, -3.8, 4.6, 0.35, 5.8, 'ember')
    a.sides('Boot', -4.9, 1.6, -1.2, 0.8, 2.4, 2.4, 'copper')
    a.sides('Boot', -3.4, 1.0, 2.4, 2.2, 3.4, 0.9, 'copper')

    moves = {'fire': {'scale': wave(0.12, 0.12, 0, start=(1, 1, 1))}, 'needle': {'rotation': wave(0, 0, 38, start=(0, 0, -20))}}
    for side, k in (('Right', 1), ('Left', -1)): moves['valve_' + side] = {'rotation': wave(70 * k, 0, 0, phase=0.1 * k)}
    a.loop('idle', 3.0, moves)
    a.save()


def stoker_back():
    """A boiler low on the back. Its chimneys rise behind whatever else is there."""
    m = back('stoker')
    one, two = m.parts['tier_1'], m.parts['tier_2']
    moves, fast = {}, {}

    def chimney(name, tier, x, z, low, high, wide, phase):
        """A pipe whose lid jumps with every puff."""
        stack = m.bone(name, [x, low, z], f'tier_{tier}')
        m.drum(stack, (x, (low + high) / 2, z), high - low, wide, 'iron', 'y')
        for y in (low + 0.8, (low + high) / 2, high - 0.5): m.drum(stack, (x, y, z), 0.8, wide + 0.7, 'copper', 'y')
        m.drum(stack, (x, high + 0.1, z), 0.4, wide * 0.7, 'ember', 'y')
        lid = m.bone(name + '_lid', [x, high + 0.4, z + wide / 2], name)
        m.drum(lid, (x, high + 0.7, z), 0.45, wide + 0.4, 'brass', 'y')
        moves[name + '_lid'] = {'rotation': lambda t: [22 * max(0, math.sin(2 * math.pi * (2 * t + phase))), 0, 0]}
        fast[name + '_lid'] = {'rotation': lambda t: [38 * max(0, math.sin(2 * math.pi * (3 * t + phase))), 0, 0]}

    # The boiler, lying across.
    m.drum(one, (0, 12.5, 5.8), 7.2, 4.0, 'iron')
    for x in (-3.4, 0, 3.4): m.drum(one, (x, 12.5, 5.8), 0.9, 4.6, 'copper')
    m.pair(one, 3.7, 11.8, 5.1, 0.6, 1.4, 1.4, 'brass')
    m.pair(one, 0.8, 11.2, 7.5, 2.0, 1.5, 0.6, 'dark')
    m.pair(one, 1.0, 11.4, 7.8, 1.6, 1.1, 0.4, 'ember')
    m.pair(one, 1.1, 14.0, 6.4, 1.2, 1.2, 3.4, 'copper')
    for k in (1, -1): chimney(f'tier_1_stack_{1 if k > 0 else 2}', 1, 1.7 * k, 9.4, 13.8, 21.5, 1.7, 0.5 * (k > 0))

    # Taller chimneys, and a flywheel that two rods drive.
    for k in (1, -1): chimney(f'tier_2_stack_{1 if k > 0 else 2}', 2, 3.9 * k, 9.2, 12.6, 30.0, 2.1, 0.25 + 0.5 * (k > 0))
    m.pair(two, 2.9, 12.0, 7.2, 2.0, 1.4, 2.4, 'copper')
    m.mid(two, 17.0, 10.0, 6.4, 1.0, 0.7, 'iron')
    wheel = m.bone('tier_2_wheel', [0, 17.5, 11.2], 'tier_2')
    m.circle(wheel, (0, 17.5, 11.2), 2.6, 0.7, 0.8, 10, 'brass')
    for turn in (0, 60, 120): m.mid(wheel, 14.9, 11.0, 0.6, 5.2, 0.45, 'copper', turn=[0, 0, turn])
    m.drum(wheel, (0, 17.5, 11.3), 1.2, 1.5, 'ember', 'z')
    for k in (1, -1):
        rod = m.bone(f'tier_2_rod_{1 if k > 0 else 2}', [2.2 * k, 13.0, 10.9], 'tier_2')
        m.cube(rod, 2.2 * k - 0.35, 13.0, 10.6, 0.7, 5.0, 0.6, 'iron')
        m.cube(rod, 2.2 * k - 0.6, 17.4, 10.4, 1.2, 1.2, 1.0, 'brass')
        for out, speed in ((moves, 1), (fast, 1)): out[f'tier_2_rod_{1 if k > 0 else 2}'] = {'position': wave(0, 1.3, 0, phase=0.5 * (k > 0))}

    # Exhausts that spread like wings, with flames for feathers.
    m.bones_on_sides('tier_3_wing_%', [-3.4, 14.5, 9.6], 'root', [0, SWEEP, 0])
    m.sides('tier_3_wing_%', -4.6, 13.2, 8.6, 2.2, 2.6, 2.2, 'copper')
    for i, (angle, length) in enumerate(((84, 11.0), (102, 14.0), (120, 16.5), (138, 17.5))):
        name = f'tier_3_pipe_{i + 1}_%'
        z = 9.4 + 0.5 * i
        m.bones_on_sides(name, [-3.8, 14.5, z], 'tier_3_wing_%', [0, 0, angle])
        m.sides(name, -4.5, 14.5 - length, z - 0.7, 1.4, length, 1.4, 'iron')
        for along in (0.25, 0.6): m.sides(name, -4.8, 14.5 - length * along - 0.4, z - 1.0, 2.0, 0.8, 2.0, 'copper')
        m.sides(name, -5.0, 13.9 - length, z - 1.2, 2.4, 1.5, 2.4, 'brass')
        m.sides(name, -4.3, 13.8 - length, z - 0.5, 1.0, 0.4, 1.0, 'ember')
        flame = f'tier_3_flame_{i + 1}_%'
        m.bones_on_sides(flame, [-3.8, 14.0 - length, z], name)
        m.sides(flame, -4.6, 11.6 - length, z - 0.6, 1.6, 2.4, 1.2, 'ember')
        m.sides(flame, -4.3, 9.4 - length, z - 0.4, 1.0, 2.4, 0.8, 'ember')
        m.sides(flame, -4.0, 8.0 - length, z - 0.2, 0.4, 1.6, 0.4, 'ember')
        for side, k in (('Right', 1), ('Left', -1)):
            moves[flame.replace('%', side)] = {'scale': flicker(0.22, 0.23 * i + 0.1 * k)}
            fast[flame.replace('%', side)] = {'scale': lambda t, f=flicker(0.25, 0.23 * i + 0.1 * k): [f(t)[0], f(t)[1] * 1.6, f(t)[2]]}
            moves[name.replace('%', side)] = {'rotation': wave(0, 0, 2.5 * k, phase=-0.08 * i)}
            fast[name.replace('%', side)] = {'rotation': wave(0, 0, 5 * k, phase=-0.08 * i, start=(0, 0, -6 * k))}
    moves['tier_2_wheel'] = {'rotation': spin(2, 360)}
    fast['tier_2_wheel'] = {'rotation': spin(2, 360)}
    m.loop('idle', 3.0, moves)
    m.loop('move', 1.0, fast)
    m.unfold()
    m.save()


def stoker_head():
    """A burner ring with a crown of flames."""
    h = GeoModel('stoker_head', 'regalia', {'crown': [0, HEAD, 0]})
    h.parts['crown']['rotation'] = [-8, 0, 0]
    ring = h.bone('ring', [0, HEAD, 0], 'crown')
    h.circle(ring, (0, HEAD, 0), 5.0, 1.0, 0.9, 12, 'copper', 'y')
    h.circle(ring, (0, HEAD, 0), 4.7, 1.6, 1.3, 6, 'brass', 'y', part=0.16)
    h.circle(ring, (0, HEAD + 0.45, 0), 5.25, 0.5, 0.3, 12, 'ember', 'y')
    grate = h.bone('grate', [0, HEAD, 0], 'crown')
    h.circle(grate, (0, HEAD, 0), 3.2, 0.5, 0.5, 8, 'iron', 'y')
    h.circle(grate, (0, HEAD, 0), 3.4, 1.0, 0.4, 4, 'ember', 'y', part=0.12)
    moves = {'crown': {'position': wave(0, 0.35, 0)}, 'ring': {'rotation': spin(1, 360)}, 'grate': {'rotation': spin(1, -720)}}
    for i in range(6):
        turn = math.radians(60 * i + 30)
        x, z = 5.5 * math.sin(turn), 5.5 * math.cos(turn)
        flame = h.bone(f'flame_{i + 1}', [x, HEAD + 0.5, z], 'ring', [0, 60 * i + 30, 0])
        h.cube(flame, x - 0.9, HEAD + 0.4, z - 0.5, 1.8, 1.4, 1.0, 'ember')
        h.cube(flame, x - 0.6, HEAD + 1.7, z - 0.35, 1.2, 1.4, 0.7, 'ember')
        h.cube(flame, x - 0.3, HEAD + 3.0, z - 0.2, 0.6, 1.2, 0.4, 'ember')
        moves[f'flame_{i + 1}'] = {'scale': flicker(0.28, 0.37 * i)}
    h.loop('idle', 6.0, moves)
    h.appear('crown')
    h.save()


# Stormrider

def stormrider():
    a = GeoModel('stormrider', 'armor', PIVOTS)
    head, body = a.parts['armorHead'], a.parts['armorBody']

    # Weathervane Goggles: a flying cap with big lenses and a vane on one side.
    a.mid(head, 26.4, -4.5, 9.0, 5.9, 9.0, 'leather')
    a.mid(head, 32.2, -3.8, 7.4, 0.8, 7.6, 'leather')
    a.mid(head, 26.2, -4.7, 1.2, 6.8, 9.4, 'iron')
    a.mid(head, 30.8, -4.8, 9.4, 1.1, 9.6, 'brass')
    for side in (1, -1):
        x = -2.3 * side
        a.drum(head, (x, 28.6, -5.2), 1.8, 4.2, 'brass', 'z')
        a.drum(head, (x, 28.6, -5.6), 1.4, 3.2, 'blue', 'z')
        a.cube(head, x - 1.4, 30.2, -6.2, 1.0, 0.5, 0.5, 'ivory')
        a.cube(head, -4.8 if side > 0 else 3.8, 23.4, -2.2, 1.0, 4.4, 4.4, 'leather')     # ear flaps
        a.drum(head, (-4.9 * side, 28.4, 0), 0.9, 3.0, 'iron')
        a.drum(head, (-5.2 * side, 28.4, 0), 0.7, 1.6, 'blue')
    a.mid(head, 28.2, -6.0, 1.2, 0.8, 0.8, 'iron')
    a.cube(head, 4.8, 28.0, -0.3, 0.5, 6.4, 0.6, 'brass')
    vane = a.bone('vane', [5.05, 34.0, 0], 'armorHead')
    a.cube(vane, 4.8, 33.9, -2.6, 0.5, 0.5, 5.2, 'brass')
    a.cube(vane, 4.7, 33.2, -3.6, 0.7, 1.9, 1.1, 'blue')
    a.cube(vane, 4.9, 33.2, 1.6, 0.3, 2.1, 1.7, 'iron')
    a.cube(vane, 4.75, 34.3, -0.3, 0.6, 1.0, 0.6, 'blue')

    # Dynamo Vest: slim, with a coil that turns in the chest and a long scarf.
    a.mid(body, 11.6, -2.3, 8.5, 12.7, 4.6, 'dark')
    a.mid(body, 12.4, -2.7, 8.8, 10.4, 5.4, 'leather')
    for side in (1, -1):
        a.cube(body, -4.5 if side > 0 else 1.5, 15.4, -3.3, 3.0, 7.0, 1.0, 'panel', [0, 6 * side, 0], [0, 18, -3])
        a.cube(body, -4.6 if side > 0 else 3.6, 12.6, -3.0, 1.0, 9.6, 6.0, 'iron')
        a.cube(body, -3.6 if side > 0 else 2.4, 12.4, -3.3, 1.2, 2.4, 1.0, 'brass')
    a.drum(body, (0, 18.6, -3.4), 1.2, 4.4, 'brass', 'z')
    coil = a.bone('coil', [0, 18.6, -4.0], 'armorBody')
    a.circle(coil, (0, 18.6, -4.1), 1.3, 0.5, 0.7, 6, 'copper', part=0.7)
    a.drum(coil, (0, 18.6, -4.1), 0.9, 1.6, 'blue', 'z')
    a.mid(body, 12.6, -3.2, 0.6, 3.6, 0.5, 'blue')
    a.mid(body, 10.8, -3.0, 9.0, 1.7, 6.0, 'leather')
    a.mid(body, 10.6, -3.5, 2.4, 2.1, 0.7, 'brass')
    a.mid(body, 13.4, 2.5, 6.6, 8.6, 1.0, 'panel')                          # back, with a conductor down the spine
    a.mid(body, 12.6, 3.3, 0.8, 10.0, 0.5, 'blue')
    for y in (13.2, 15.8, 18.4, 21.0): a.mid(body, y, 3.2, 2.4, 0.8, 0.9, 'copper')
    a.pair(body, 2.0, 13.8, 3.3, 0.9, 7.6, 0.6, 'brass')
    a.mid(body, 22.4, -3.4, 8.6, 2.2, 7.0, 'storm')                         # scarf
    a.mid(body, 23.8, -2.9, 7.4, 1.2, 6.0, 'storm')
    a.cube(body, 1.4, 20.9, -4.0, 2.6, 2.6, 1.4, 'storm', [0, 0, 12])
    for i in range(4):
        part = a.bone(f'scarf_{i + 1}', [2.9, 21.6 - 2.5 * i, -3.6], f'scarf_{i}' if i else 'armorBody')
        a.cube(part, 1.9 - 0.1 * i, 19.0 - 2.5 * i, -3.9 - 0.02 * i, 2.1 + 0.2 * i, 2.7, 0.45, 'storm')
    a.cube(a.parts['scarf_4'], 1.7, 10.9, -4.0, 2.6, 0.7, 0.6, 'blue')

    # Arms: one light plate each, coils around the forearms.
    a.sides('Arm', -8.3, 14.0, -2.35, 4.5, 10.3, 4.7, 'storm')
    a.sides('Arm', -9.0, 21.4, -3.0, 5.0, 2.6, 6.0, 'panel', [0, 0, -14])
    a.sides('Arm', -9.2, 20.8, -3.2, 5.2, 0.8, 6.4, 'brass', [0, 0, -14])
    a.sides('Arm', -8.5, 11.8, -2.5, 4.9, 5.0, 5.0, 'leather')
    a.bones_on_sides('armlet_%', [-6, 14, 0], 'armor%Arm')
    for i, y in enumerate((12.6, 14.0, 15.4)): a.sides('armlet_%', -8.9, y, -2.9, 5.7, 0.6, 5.8, 'copper' if i % 2 else 'blue')
    a.sides('Arm', -9.5, 11.9, -0.6, 1.0, 5.2, 1.2, 'iron')
    a.sides('Arm', -9.7, 16.8, -0.7, 1.4, 1.4, 1.4, 'blue')

    # Legs: chaps with a live wire down the side. Boots: coils on springs.
    a.sides('Leg', -4.3, 3.0, -2.35, 4.25, 9.0, 4.7, 'dark')
    a.sides('Leg', -4.6, 3.2, -2.7, 2.7, 8.4, 5.4, 'leather')
    a.sides('Leg', -4.1, 5.0, -3.2, 3.7, 2.8, 1.2, 'panel')
    a.sides('Leg', -5.0, 3.6, -0.5, 0.5, 7.6, 1.0, 'blue')
    for y in (4.2, 6.6, 9.0): a.sides('Leg', -5.1, y, -1.1, 0.8, 0.8, 2.2, 'brass')
    a.sides('Boot', -4.35, 0.6, -2.5, 4.25, 4.8, 5.0, 'leather')
    a.sides('Boot', -4.1, 0.6, -4.0, 3.8, 2.2, 1.8, 'leather')
    a.sides('Boot', -3.9, 0.6, -4.5, 3.4, 1.4, 0.8, 'brass')
    a.sides('Boot', -4.5, 0.0, -4.3, 4.45, 0.7, 7.0, 'iron')
    a.bones_on_sides('spring_%', [-2.2, 3.4, 0], 'armor%Boot')
    for i, y in enumerate((2.4, 3.6, 4.8)): a.sides('spring_%', -4.75, y, -2.9, 4.7, 0.55, 5.8, 'blue' if i % 2 else 'copper')
    a.sides('Boot', -5.1, 1.2, 0.4, 0.8, 4.6, 0.9, 'iron')
    a.sides('Boot', -5.3, 5.6, 0.3, 1.1, 1.1, 1.1, 'blue')

    moves = {'coil': {'rotation': spin(2, 720)}, 'vane': {'rotation': lambda t: [0, 40 * math.sin(2 * math.pi * t) + 25 * math.sin(4 * math.pi * t), 0]}}
    for i in range(4): moves[f'scarf_{i + 1}'] = {'rotation': wave(5 + 2 * i, 0, 4, phase=-0.14 * i, start=(-4, 0, 0))}
    for side in ('Right', 'Left'):
        moves['armlet_' + side] = {'position': wave(0, 0.35, 0, phase=0.25)}
        moves['spring_' + side] = {'position': wave(0, 0.3, 0)}
    a.loop('idle', 3.0, moves)
    a.save()


def stormrider_back():
    """Vanes like a dragonfly's wings, from the waist outward and down, with bolts between them."""
    m = back('stormrider')
    one = m.parts['tier_1']
    moves, fast = {}, {}
    m.drum(one, (0, 8.0, 4.6), 5.0, 3.0, 'iron')
    m.pair(one, 2.0, 6.8, 3.4, 1.0, 2.4, 2.6, 'brass')
    m.mid(one, 9.2, 3.0, 3.0, 1.2, 1.6, 'leather')
    hub = m.bone('tier_1_hub', [0, 8.0, 6.4], 'tier_1')
    m.circle(hub, (0, 8.0, 6.5), 1.2, 0.5, 0.5, 6, 'copper', part=0.7)
    m.drum(hub, (0, 8.0, 6.4), 1.0, 1.3, 'blue', 'z')

    def vane(name, tier, z, length, wide, angle, phase):
        """A thin blade around a glowing rod, that hangs down before it is turned."""
        m.bones_on_sides(name, [-2.4, 8.0, z], 'wing_%', [0, 0, angle])
        m.sides(name, -2.4 - wide * 0.3, 8.0 - length * 0.35, z - 0.2, wide * 0.6, length * 0.35, 0.4, 'iron')
        m.sides(name, -2.4 - wide / 2, 8.0 - length * 0.8, z - 0.17, wide, length * 0.5, 0.34, 'panel')
        m.sides(name, -2.4 - wide * 0.3, 8.0 - length, z - 0.14, wide * 0.6, length * 0.22, 0.28, 'iron')
        m.sides(name, -2.65, 8.0 - length * 1.06, z - 0.35, 0.5, length * 1.06, 0.7, 'blue')
        for along in (0.12, 0.3, 0.8): m.sides(name, -2.4 - 0.75, 8.0 - length * along - 0.3, z - 0.6, 1.5, 0.6, 1.2, 'copper')
        for side, k in (('Right', 1), ('Left', -1)):
            # They hum, faster than feathers would beat.
            moves[name.replace('%', side)] = {'rotation': wave(3, 0, 3 * k, phase=phase)}
            fast[name.replace('%', side)] = {'rotation': wave(6, 0, 9 * k, phase=phase, start=(0, 0, -4 * k))}

    m.bones_on_sides('wing_%', [-2.4, 8.0, 4.8], 'root', [0, SWEEP, 0])
    vane('tier_1_vane_1_%', 1, 4.6, 7.5, 2.0, 30, 0)
    vane('tier_1_vane_2_%', 1, 5.1, 9.0, 2.2, 52, -0.15)
    vane('tier_2_vane_1_%', 2, 5.6, 13.0, 2.6, 72, -0.3)
    # A bead of lightning that circles each long vane.
    m.bones_on_sides('tier_2_orbit_%', [-8.6, 6.0, 6.0], 'wing_%', [0, 0, 72])
    m.circle(m.parts['tier_2_orbit_Right'], (-8.6, 6.0, 6.0), 1.9, 0.4, 0.5, 8, 'copper', 'y', part=0.8)
    m.circle(m.parts['tier_2_orbit_Left'], (8.6, 6.0, 6.0), 1.9, 0.4, 0.5, 8, 'copper', 'y', part=0.8)
    m.circle(m.parts['tier_2_orbit_Right'], (-8.6, 6.0, 6.0), 1.7, 0.9, 0.9, 3, 'blue', 'y', part=0.2)
    m.circle(m.parts['tier_2_orbit_Left'], (8.6, 6.0, 6.0), 1.7, 0.9, 0.9, 3, 'blue', 'y', part=0.2)
    vane('tier_3_vane_1_%', 3, 6.2, 17.0, 3.0, 90, -0.45)
    vane('tier_3_vane_2_%', 3, 6.8, 13.0, 2.2, 14, -0.55)

    # Bolts that leap outward from the hub, in steps.
    m.bones_on_sides('tier_3_bolt_%', [-3.0, 8.4, 7.6], 'wing_%', [0, 0, 104])
    x, y = 3.0, 8.4
    for i, (turn, length) in enumerate(((28, 4.4), (-34, 5.2), (30, 5.4), (-30, 4.8), (26, 3.6))):
        # Each step begins where the one before ended.
        m.sides('tier_3_bolt_%', -x - 0.35, y - length, 7.4 - 0.01 * i, 0.7, length, 0.5, 'blue', [0, 0, turn], [-x, y, 7.6])
        x, y = x + length * math.sin(math.radians(turn)), y - length * math.cos(math.radians(turn))
    for side, k in (('Right', 1), ('Left', -1)):
        moves['wing_' + side] = {'rotation': wave(0, 4 * k, 0, phase=0.2)}
        fast['wing_' + side] = {'rotation': wave(0, 8 * k, 0, phase=0.2, start=(0, 10 * k, 0))}
        moves['tier_2_orbit_' + side] = fast['tier_2_orbit_' + side] = {'rotation': spin(1, 360 * k)}
        jump = lambda t: [1, [1, 0.35, 0.9, 0.2, 1.05, 0.6, 0.15, 0.8, 1][round(8 * t)], 1]
        moves['tier_3_bolt_' + side] = fast['tier_3_bolt_' + side] = {'scale': jump}
    moves['tier_1_hub'] = fast['tier_1_hub'] = {'rotation': spin(2, 360)}
    m.loop('idle', 2.0, moves)
    m.loop('move', 0.6, fast)
    m.unfold()
    m.save()


def stormrider_head():
    """A gyroscope: two tilted rings that turn against each other around a spark, and a wind vane on top."""
    h = GeoModel('stormrider_head', 'regalia', {'crown': [0, HEAD, 0]})
    outer = h.bone('outer', [0, HEAD, 0], 'crown')
    one = h.bone('ring_1', [0, HEAD, 0], 'outer', [14, 0, 0])
    h.circle(one, (0, HEAD, 0), 5.6, 0.6, 0.6, 14, 'copper', 'y')
    h.circle(one, (0, HEAD, 0), 5.3, 1.4, 1.1, 4, 'blue', 'y', part=0.12)
    inner = h.bone('inner', [0, HEAD, 0], 'crown')
    two = h.bone('ring_2', [0, HEAD, 0], 'inner', [0, 0, 16])
    h.circle(two, (0, HEAD, 0), 4.0, 0.45, 0.45, 12, 'blue', 'y', part=0.75)
    vane = h.bone('needle', [0, HEAD + 0.4, 0], 'crown')
    h.mid(vane, HEAD + 0.2, -3.0, 0.5, 0.5, 6.0, 'brass')
    h.mid(vane, HEAD - 0.2, -3.9, 1.2, 1.3, 1.2, 'blue')
    h.mid(vane, HEAD - 0.3, 1.9, 0.35, 1.7, 1.6, 'iron')
    h.mid(vane, HEAD - 0.1, -0.5, 1.0, 1.8, 1.0, 'brass')
    h.loop('idle', 4.0, {'crown': {'position': wave(0, 0.4, 0)}, 'outer': {'rotation': spin(1, 360)}, 'inner': {'rotation': spin(1, -720)},
                         'needle': {'rotation': lambda t: [0, 50 * math.sin(2 * math.pi * t) + 30 * math.sin(6 * math.pi * t), 0]}})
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

    # Beaked Mask: a stitched beak that curves down, glowing lenses and a flat hat.
    a.mid(head, 23.6, -4.5, 9.0, 8.6, 9.0, 'leather')
    a.mid(head, 24.4, -4.9, 7.6, 6.8, 0.8, 'waxed')
    for i, (y, z, size, deep) in enumerate(((25.4, -6.8, 3.9, 2.6), (25.0, -8.8, 3.1, 2.6), (24.3, -10.7, 2.3, 2.6), (23.4, -12.3, 1.4, 2.2))):
        a.mid(head, y, z, size, size * 0.92, deep, 'leather' if i < 3 else 'iron', turn=[6 + 7 * i, 0, 0])
        if i < 3: a.mid(head, y - 0.12, z + 0.1, size + 0.3, size * 0.92 + 0.3, 0.45, 'brass', turn=[6 + 7 * i, 0, 0])
    for side in (1, -1):
        x = -2.7 * side
        a.drum(head, (x, 28.9, -5.2), 1.2, 3.2, 'brass', 'z')
        a.drum(head, (x, 28.9, -5.5), 1.1, 2.2, 'plague', 'z')
        a.drum(head, (-4.7 * side, 25.4, -2.2), 1.6, 2.4, 'iron')
        a.drum(head, (-5.1 * side, 25.4, -2.2), 1.2, 1.4, 'plague')
        a.cube(head, -4.8 if side > 0 else 4.2, 24.6, -1.4, 0.6, 1.0, 6.0, 'waxed')
    a.drum(head, (0, 32.2, 0), 0.7, 13.6, 'waxed', 'y')
    a.drum(head, (0, 33.8, 0), 2.8, 8.4, 'waxed', 'y')
    a.drum(head, (0, 33.0, 0), 0.9, 8.8, 'leather', 'y')
    a.mid(head, 32.6, -4.8, 1.8, 1.5, 0.7, 'brass')
    a.mid(head, 33.0, -4.95, 0.8, 0.8, 0.5, 'plague')
    feather = a.bone('hat_feather', [4.2, 33.2, 0.4], 'armorHead', [-30, 0, -16])
    a.cube(feather, 3.9, 33.0, -0.4, 0.4, 5.0, 1.7, 'quill')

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
    a.mid(body, 13.0, 2.7, 6.6, 8.6, 1.2, 'panel')                                           # a tank on the back
    a.pair(body, 0.7, 13.6, 3.6, 1.6, 6.8, 0.8, 'plague')
    for y in (14.2, 16.8, 19.4): a.mid(body, y, 3.5, 5.8, 0.6, 1.2, 'iron')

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

    # Legs: coat tails to the ankles. Boots with buckles and a spade's edge.
    a.sides('Leg', -4.3, 2.8, -2.35, 4.25, 9.2, 4.7, 'dark')
    a.sides('Leg', -5.1, 1.6, -3.0, 0.7, 10.2, 6.2, 'waxed', [0, 0, -4], [-4.7, 11.8, 0])
    a.sides('Leg', -4.8, 1.2, 2.7, 4.7, 10.6, 0.7, 'waxed', [5, 0, 0], [-2, 11.8, 2.7])
    a.sides('Leg', -4.8, 1.8, -3.4, 3.3, 10.0, 0.6, 'waxed', [-4, 0, 0], [-2, 11.8, -3.1])
    a.sides('Leg', -4.9, 1.4, -3.5, 3.5, 0.7, 0.8, 'leather', [-4, 0, 0], [-2, 11.8, -3.1])
    a.sides('Leg', -4.9, 0.8, 2.6, 4.8, 0.7, 0.9, 'leather', [5, 0, 0], [-2, 11.8, 2.7])
    a.sides('Leg', -5.6, 6.4, -1.5, 0.9, 3.4, 3.0, 'leather', [0, 0, -4], [-4.7, 11.8, 0])
    a.sides('Leg', -5.8, 7.4, -0.5, 0.5, 1.0, 1.0, 'brass', [0, 0, -4], [-4.7, 11.8, 0])
    a.sides('Boot', -4.4, 0.0, -2.5, 4.3, 6.0, 5.0, 'leather')
    for y in (1.6, 3.4, 5.2): a.sides('Boot', -4.6, y, -2.8, 4.5, 0.7, 5.5, 'dark')
    for y in (1.6, 3.4, 5.2): a.sides('Boot', -5.0, y - 0.1, -0.6, 0.6, 0.9, 1.2, 'brass')
    a.sides('Boot', -4.1, 0.0, -4.4, 3.8, 2.5, 2.2, 'leather')
    a.sides('Boot', -4.3, 0.0, -5.3, 4.1, 1.3, 1.4, 'iron')
    a.sides('Boot', -4.45, 0.0, -4.0, 4.4, 0.6, 6.8, 'dark')

    moves = {'hat_feather': {'rotation': wave(6, 0, 4)}}
    for i in range(4): moves[f'vial_{i + 1}'] = {'rotation': wave(0, 0, 7, phase=0.12 * i)}
    for side in ('Right', 'Left'): moves['dose_' + side] = {'scale': wave(0, 0.18, 0, start=(1, 0.85, 1))}
    a.loop('idle', 3.0, moves)
    a.save()


def plague_doctor_back():
    """At the hips, beside the legs: censers on chains, then a crow's folded wings, then spread ones."""
    m = back('plague_doctor')
    moves, fast = {}, {}
    m.mid(m.parts['tier_1'], 10.4, -1.0, 13.6, 0.9, 2.0, 'leather')
    m.bones_on_sides('hip_%', [-6.6, 11.0, 0], 'root', [0, -10, 0])

    def censer(name, x, z, low, size, phase):
        """A lantern that swings below three links of a chain."""
        m.bones_on_sides(name, [-x, 11.0, z], 'hip_%')
        links = 3
        step = (11.0 - low - size) / links
        for i in range(links): m.sides(name, -x - (0.45 if i % 2 else 0.2), 11.0 - step * (i + 1), z - (0.2 if i % 2 else 0.45), 0.9 if i % 2 else 0.4, step * 0.85, 0.4 if i % 2 else 0.9, 'brass')
        m.sides(name, -x - size * 0.55, low + size * 0.85, z - size * 0.55, size * 1.1, 0.6, size * 1.1, 'brass')
        m.sides(name, -x - size * 0.3, low + size * 0.95, z - size * 0.3, size * 0.6, 0.9, size * 0.6, 'iron')
        m.sides(name, -x - size * 0.38, low + 0.4, z - size * 0.38, size * 0.76, size * 0.7, size * 0.76, 'plague')
        m.sides(name, -x - size * 0.55, low, z - size * 0.55, size * 1.1, 0.6, size * 1.1, 'brass')
        for i, j in ((0, 0), (0, 1), (1, 0), (1, 1)): m.sides(name, -x - size * 0.5 + i * (size - 0.4), low + 0.3, z - size * 0.5 + j * (size - 0.4), 0.4, size * 0.7, 0.4, 'iron')
        for side, k in (('Right', 1), ('Left', -1)):
            moves[name.replace('%', side)] = {'rotation': wave(9, 0, 5 * k, phase=phase)}
            fast[name.replace('%', side)] = {'rotation': wave(20, 0, 9 * k, phase=phase, start=(14, 0, -6 * k))}

    m.sides('hip_%', -7.4, 10.2, -1.2, 1.6, 1.5, 2.4, 'brass')
    censer('tier_1_censer_1_%', 7.0, -0.2, 4.0, 2.6, 0)
    censer('tier_2_censer_2_%', 7.2, -3.4, 5.6, 2.0, 0.3)

    def plume(name, z, length, wide, angle, phase):
        """A black feather that hangs from the hip, turned outward by its angle."""
        m.bones_on_sides(name, [-7.4, 10.8, z], 'tier_2_wing_%', [0, 0, angle])
        m.sides(name, -7.4 - wide / 2, 10.8 - length * 0.75, z - 0.2, wide, length * 0.75, 0.4, 'quill')
        m.sides(name, -7.4 - wide * 0.33, 10.8 - length, z - 0.16, wide * 0.66, length * 0.32, 0.32, 'quill')
        m.sides(name, -7.55, 10.8 - length * 0.85, z + 0.1, 0.3, length * 0.85, 0.3, 'plague')
        for side, k in (('Right', 1), ('Left', -1)):
            moves[name.replace('%', side)] = {'rotation': wave(2, 0, 3 * k, phase=phase)}
            fast[name.replace('%', side)] = {'rotation': wave(3, 0, 8 * k, phase=phase, start=(0, 0, 5 * k))}

    # The wing's root is in the second tier, and the long feathers of the third hang on it too.
    m.bones_on_sides('tier_2_wing_%', [-7.4, 10.8, 2.0], 'hip_%', [0, -14, 0])
    m.sides('tier_2_wing_%', -8.4, 9.8, 1.2, 2.0, 2.0, 3.0, 'iron')
    m.sides('tier_2_wing_%', -8.0, 10.2, 0.9, 1.2, 1.2, 3.6, 'plague')
    for i, (angle, length) in enumerate(((4, 8.0), (16, 9.4), (28, 10.2), (40, 10.4))): plume(f'tier_2_feather_{i + 1}_%', 2.0 + 0.28 * i, length, 2.3, angle, -0.07 * i)
    for i, (angle, length) in enumerate(((50, 14.5), (60, 16.0), (69, 16.8), (78, 17.0), (86, 15.6))): plume(f'tier_3_feather_{i + 1}_%', 3.2 + 0.26 * i, length, 2.7, angle, -0.3 - 0.07 * i)
    for i, angle in enumerate((46, 60, 74)): plume(f'tier_3_covert_{i + 1}_%', 1.6 - 0.2 * i, 7.0, 2.4, angle, -0.2 - 0.07 * i)
    # Drops that rise from the censers.
    for i in range(3):
        name = f'tier_3_fume_{i + 1}_%'
        m.bones_on_sides(name, [-7.0, 5.4, -0.2], 'hip_%')
        size = 1.2 - 0.25 * i
        m.sides(name, -7.0 - size / 2, 5.4 - size / 2, -0.2 - size / 2, size, size, size, 'plague', [45, 45, 0])
        for side, k in (('Right', 1), ('Left', -1)):
            rise = lambda t, p=i / 3, k=k: [-2.2 * k * math.sin(2 * math.pi * (t + p)), 1.5 + 2.5 * math.sin(2 * math.pi * (t + p) + 1.6), -4 - 2 * math.cos(2 * math.pi * (t + p))]
            moves[name.replace('%', side)] = fast[name.replace('%', side)] = {'position': rise}
    for side, k in (('Right', 1), ('Left', -1)):
        moves['tier_2_wing_' + side] = {'rotation': wave(0, 5 * k, 5 * k, phase=0.1)}
        fast['tier_2_wing_' + side] = {'rotation': wave(0, 10 * k, 11 * k, phase=0.1, start=(0, 0, 4 * k))}
    m.loop('idle', 4.0, moves)
    m.loop('move', 1.2, fast)
    m.unfold()
    m.save()


def plague_doctor_head():
    """A ring that vials hang from, and feathers that circle against it."""
    h = GeoModel('plague_doctor_head', 'regalia', {'crown': [0, HEAD + 1, 0]})
    y = HEAD + 1
    ring = h.bone('ring', [0, y, 0], 'crown')
    h.circle(ring, (0, y, 0), 5.2, 0.6, 0.7, 14, 'brass', 'y')
    h.circle(ring, (0, y, 0), 3.4, 0.4, 0.4, 10, 'plague', 'y')
    for turn in (0, 60, 120): h.mid(ring, y - 0.15, -5.2, 0.4, 0.3, 10.4, 'iron', turn=[0, turn, 0])
    moves = {'crown': {'position': wave(0, 0.35, 0)}, 'ring': {'rotation': spin(1, 360)}, 'flock': {'rotation': spin(1, -720)}}
    for i in range(6):
        turn = math.radians(60 * i)
        x, z = 5.5 * math.sin(turn), 5.5 * math.cos(turn)
        vial = h.bone(f'vial_{i + 1}', [x, y, z], 'ring', [0, 60 * i, 0])
        h.cube(vial, x - 0.15, y - 0.9, z - 0.15, 0.3, 1.0, 0.3, 'iron')
        h.cube(vial, x - 0.4, y - 1.3, z - 0.4, 0.8, 0.5, 0.8, 'brass')
        h.cube(vial, x - 0.6, y - 2.9 - 0.5 * (i % 2), z - 0.6, 1.2, 1.7 + 0.5 * (i % 2), 1.2, 'plague')
        moves[f'vial_{i + 1}'] = {'rotation': wave(16, 0, 10, phase=i / 6)}
    flock = h.bone('flock', [0, y + 1.2, 0], 'crown')
    for i in range(3): h.mid(flock, y + 0.9, 6.0, 1.7, 0.35, 4.6, 'quill', turn=[-12, 120 * i, 18], pivot=[0, y + 1.2, 0])
    h.loop('idle', 8.0, moves)
    h.appear('crown')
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

    def ring(name, deep, turns):
        bone = m.bone(name, [0, y, z + deep], name[:6])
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
    c, at = ring('tier_2_circle_1', 0.5, -360)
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
    f, at = ring('tier_3_circle_2', 1.9, -360)
    m.circle(f, at, 12.4, 0.3, 0.35, 28, 'brass')
    for i in range(6):
        turn = math.radians(60 * i)
        x, up = 15.9 * math.sin(turn), y + 15.9 * math.cos(turn)
        name = f'tier_3_wheel_{i + 1}'
        wheel = m.bone(name, [x, up, z + 2.0], 'tier_3_circle_2')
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
    'item/furnace_mask': ['................', '.....kkkkkk.....', '....krCccrrk....', '...kklmmmddkk...', '..krCCccccrrrk..', '..klmmmmmmmddk..', '..klkkkkkkkkdk..', '..klkEWkkEWkdk..',
                          '..klkFEnnEFkdk..', '.kckkkknnkkkkrk.', '.kCkrcccccrrkrk.', '.kckkEkWkEkkkrk.', '..kdkFkEkFkkdk..', '...kkfkFkfkkk...', '....krcccrrk....', '.....kkkkkk.....'],
    'item/boiler_cuirass': ['..kkk......kkk..', '.kcCckkkkkkcrrk.', 'klhmmkCccrkmmddk', 'klmwwjmmgmnmmddk', 'kcwkwjmmgcnmmrrk', '.kkjjmmmgcnmdkk.', '...kcCccccrrk...', '...kmkkkkkkdk...',
                            '...kkcCccrkkk...', '...kkcEWEfrkk...', '...kkkkkkkkkk...', '...kkcFEFfrkk...', '...krkcccrkrk...', '...kPppnnpppk...', '....kkkkkkkk....', '................'],
    'item/asbestos_chaps': ['................', '...kkkkkkkkkk...', '...kPPPngpppk...', '..klmmPnEPmmdk..', '..klmmPPpPmmdk..', '..kFmmPkkPmmFk..', '..kPPPpkkPPppk..', '..kccrpkkccrpk..',
                             '..kCcrpkkCcrpk..', '..krrrpkkrrrpk..', '..kPPppkkPPppk..', '..kPPppkkPPppk..', '..kPPppkkPPppk..', '..kpppkkkkpppk..', '...kkk....kkk...', '................'],
    'item/hot_soles': ['................', '................', '................', '..kkkkk..kkkkk..', '..kCccrkkcccrk..', '..klmmdkklmmdk..', '..klcmdkklmcdk..', '..klcmdkklmcdk..',
                        '..klmmdkklmmdk..', '.klmmmdkklmmmdk.', 'klhmmmdkklmmmhdk', 'klmmmmdkklmmmmdk', 'kFEEFFfkkfFFEEFk', 'kkkkkkkkkkkkkkkk', '................', '................'],
    'item/cinder_ring': ['.......F........', '......kEkk......', '.....kFWEFk.....', '.....kEWWEk.....', '.....kfEFfk.....', '....kkrcrrkk....', '...kcrkkkkrrk...', '..kCrk....krrk..',
                          '..kck......krk..', '..kck......krk..', '..kck......krk..', '..kcrk....krrk..', '...kcrkkkkrrk...', '....kccrrrrk....', '.....kkkkkk.....', '................'],
    'item/pilot_light': ['.......kk.......', '......kggk......', '.....kgkknk.....', '......kggk......', '....kkcCcrkk....', '...kcccccrrrk...', '...kkkkkkkkkk...', '...kn..F...bk...',
                          '...kn.FEF..bk...', '...kn.EWE..bk...', '...kn.EWEf.bk...', '...kn.fEFf.bk...', '...kkkkkkkkkk...', '..kcCcccrrrrrk..', '..kkkkkkkkkkkk..', '................'],
    'item/weathervane_goggles': ['............k...', '..........kUkgk.', '..........kknkUk', '....kkkkkk..kgkk', '...kPPPPppk.kn..', '..kPPPPPpppkkn..', '..kggggnnnnbkn..', '.kPkkkkPkkkkpk..',
                                  '.kkgnnbkgnnbkk..', '.kgUVUsggUVUsbk.', '.knVUussnVUusbk.', '.kbUussbbUussbk.', '..kkbbkkkkbbkk..', '..kPPk....kppk..', '..kPPk....kppk..', '...kk......kk...'],
    'item/dynamo_vest': ['...kk......kk...', '..kPpkkkkkkppk..', '.kPPTTSSSSsspPk.', '.kPlmTTSSsddppk.', '.kPlmmkkSSkdppk.', '..klmkggnkSsdk..', '...kkgkUkbkSk...', '...kkgUVukkTk...',
                          '...kkgkukbkSk...', '...klmkgbkdSk...', '...klmmUmddsk...', '...kPPPUpppkk...', '...kPPPUpppk....', '...kpppgnppk....', '....kkkkkkk.....', '................'],
    'item/live_wire_chaps': ['................', '...kkkkkkkkkk...', '...kPPPgnpppk...', '..kUPPPPpppPuk..', '..kUPPPPpppPuk..', '..kgPPPkkPPpnk..', '..kUPPpkkPPpuk..', '..kUlmdkklmduk..',
                              '..kglmdkklmdnk..', '..kUPPpkkPPpuk..', '..kUPPpkkPPpuk..', '..kgPPpkkPPpnk..', '..kUPPpkkPPpuk..', '..kUppkkkkppuk..', '...kkk....kkk...', '................'],
    'item/spring_heels': ['................', '................', '.k............k.', 'kUkkkk....kkkkUk', '.kcCcrk..kcCcrk.', '.kPPppk..kPPppk.', '.kUUuuk..kUUuuk.', '.kPPppk..kPPppk.',
                           '.kcCcrk..kcCcrk.', '.kPPPppkkPPPppk.', 'kgPPPppkkPPPppnk', 'knPPpppkkPPpppnk', 'klmmmddkklmmmddk', '.kkkkkk..kkkkkk.', '................', '................'],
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
    'item/beaked_mask': ['.....kkkkkk.....', '.....kMLLKk.....', '.....kMLLKk.....', '.....kPGPpk.....', '.kkkkkkkkkkkkkk.', '.kMMLLLLLLLKKKk.', '..kkkkkkkkkkkk..', '...kPgggPPppk...',
                         '..kPgYGtgPPppk..', '..kPgGGtnPpppk..', '.kPPPgnnPPppk...', 'kPPPPPPPpppk....', 'kPnPPPppkkk.....', 'kPPnpkkk........', 'kmpkk...........', '.kk.............'],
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
    for make in (stoker, stoker_back, stoker_head, stormrider, stormrider_back, stormrider_head,
                 whaler, whaler_back, whaler_head, plague_doctor, plague_doctor_back, plague_doctor_head, hexslinger, hexslinger_back, hexslinger_head): make()
    icons(ICONS)
