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
}


def write():
    for make in (stoker, stoker_back, stoker_head, stormrider, stormrider_back, stormrider_head): make()
    icons(ICONS)
