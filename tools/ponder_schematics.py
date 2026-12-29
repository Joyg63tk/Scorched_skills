"""Writes the structures that the ponder scenes in compat/create/ponder start from. Run it from the repository's root after
changing one: python3 tools/ponder_schematics.py"""
import gzip
import struct
from pathlib import Path

OUT = Path("src/main/resources/assets/scorched_skills/ponder")
SIDES = ("north", "east", "south", "west", "up", "down")


class Scene:
    def __init__(self, size):
        self.blocks = {}
        # What block entities start with, by place.
        self.data = {}
        for x in range(size):
            for z in range(size):
                self.put(x, 0, z, "minecraft:snow_block" if (x + z) % 2 else "minecraft:white_concrete")

    def put(self, x, y, z, name, **state):
        """Names without a namespace are the addon's own."""
        self.blocks[x, y, z] = (name if ":" in name else "scorched_skills:" + name,
                                tuple(sorted((k, str(v).lower()) for k, v in state.items())))

    def fill(self, xs, ys, zs, name, **state):
        for x in xs:
            for y in ys:
                for z in zs:
                    self.put(x, y, z, name, **state)

    def pipe(self, x, y, z, *sides):
        self.put(x, y, z, "arcana_pipe", lit=False, **{s: s in sides for s in SIDES})

    def encased(self, x, y, z, *sides):
        """A powered pipe in a casing, which can carry blocks and levers."""
        self.put(x, y, z, "soul_iron_encased_arcana_pipe", lit=True, **{s: s in sides for s in SIDES})

    def tank(self, x, y, z):
        self.put(x, y, z, "create:fluid_tank", top=True, bottom=True, shape="window")

    def lever(self, x, y, z, face="floor", facing="north"):
        self.put(x, y, z, "minecraft:lever", face=face, facing=facing, powered=False)

    def save(self, name):
        palette = sorted(set(self.blocks.values()))
        size = [max(p[i] for p in self.blocks) + 1 for i in range(3)]
        blocks = [{"pos": list(p), "state": palette.index(b), **({"nbt": self.data[p]} if p in self.data else {})} for p, b in sorted(self.blocks.items(), key=lambda e: (e[0][1], e[0]))]
        root = {"DataVersion": 3955, "size": size, "entities": [], "blocks": blocks,
                "palette": [{"Name": n, **({"Properties": dict(s)} if s else {})} for n, s in palette]}
        # No time stamp, so that an unchanged structure gives an unchanged file.
        (OUT / (name + ".nbt")).write_bytes(gzip.compress(b"\x0a\x00\x00" + payload(root), mtime=0))


def text(s):
    data = s.encode()
    return struct.pack(">H", len(data)) + data


def kind(v):
    return {int: 3, str: 8, list: 9, dict: 10}[type(v)]


def payload(v):
    if isinstance(v, int):
        return struct.pack(">i", v)
    if isinstance(v, str):
        return text(v)
    if isinstance(v, list):
        return bytes([kind(v[0]) if v else 0]) + struct.pack(">i", len(v)) + b"".join(map(payload, v))
    return b"".join(bytes([kind(x)]) + text(k) + payload(x) for k, x in v.items()) + b"\x00"


def soul_core():
    s = Scene(5)
    s.put(1, 1, 2, "soul_core", lit=False)
    s.put(1, 2, 2, "minecraft:hopper", facing="down", enabled=True)
    s.pipe(2, 1, 2, "east", "west")
    s.put(3, 1, 2, "arcana_dyno", facing="east", part="single", lit=False)
    s.put(4, 1, 2, "create:shaft", axis="x")
    s.save("soul_core")


def soul_core_vehicle():
    s = Scene(7)
    for x, part in ((2, "front"), (3, "middle"), (4, "back")):
        s.put(x, 1, 3, "lift_keel", facing="west", part=part, lit=True)
    s.fill(range(1, 6), [2], range(2, 5), "warplate")
    s.fill([5], [3], range(2, 5), "arcana_glass")
    s.put(3, 3, 3, "soul_core", lit=True)
    s.save("soul_core_vehicle")


def arcana_pipe():
    s = Scene(5)
    s.put(3, 1, 3, "soul_core", lit=True)
    s.pipe(2, 1, 3, "east", "west")
    s.pipe(1, 1, 3, "east", "north")
    s.pipe(1, 1, 2, "south", "north")
    s.put(1, 1, 1, "arcana_combuster", blaze="none")
    s.save("arcana_pipe")


def arcana_dyno():
    s = Scene(5)
    s.put(0, 1, 2, "soul_core", lit=True)
    s.put(1, 1, 2, "arcana_dyno", facing="east", part="single", lit=False)
    s.put(2, 1, 2, "create:shaft", axis="x")
    s.put(3, 1, 2, "create:cogwheel", axis="x")
    s.lever(1, 2, 2)
    s.save("arcana_dyno")


def dyno_turbine():
    s = Scene(7)
    s.put(5, 1, 4, "soul_core", lit=True)
    for x in (3, 4, 5):
        s.put(x, 1, 3, "arcana_dyno", facing="west", part="single", lit=False)
    s.put(2, 1, 3, "create:shaft", axis="x")
    s.put(1, 1, 3, "create:cogwheel", axis="x")
    s.lever(4, 2, 3)
    s.save("dyno_turbine")


def arcana_combuster():
    s = Scene(5)
    s.put(3, 1, 2, "soul_core", lit=True)
    s.put(2, 1, 2, "arcana_combuster", blaze="none")
    s.put(2, 2, 2, "create:basin", facing="down")
    s.put(2, 4, 2, "create:mechanical_mixer")
    s.put(2, 4, 3, "create:cogwheel", axis="y")
    s.fill([2], range(1, 4), [3], "create:shaft", axis="y")
    s.lever(1, 1, 2)
    s.save("arcana_combuster")


def combuster_bed():
    s = Scene(5)
    s.put(0, 1, 2, "soul_core", lit=True)
    s.fill(range(1, 4), [1], range(1, 4), "conduit_plate", lit=False)
    s.fill(range(1, 4), [2], range(1, 4), "arcana_combuster", blaze="none")
    s.put(0, 1, 1, "soul_iron_casing")
    s.lever(0, 2, 1)
    for x in range(1, 4):
        for z in range(1, 4):
            for y in (3, 4):
                s.put(x, y, z, "create:fluid_tank", top=y == 4, bottom=y == 3, shape="plain")
                # Tanks only find each other on a server, so the structure says which belong together.
                s.data[x, y, z] = {"Controller": {"X": 1, "Y": 3, "Z": 1}}
    s.data[1, 3, 1] = {"Size": 3, "Height": 2, "Window": 0, "Boiler": {"Engines": 1, "Supply": 1000, "ActiveHeat": 0}}
    s.put(2, 5, 2, "create:steam_engine", face="floor", facing="north", waterlogged=False)
    s.put(2, 7, 2, "create:powered_shaft", axis="x", waterlogged=False)
    s.fill([1, 3], [7], [2], "create:shaft", axis="x")
    s.save("combuster_bed")


def soul_collector():
    s = Scene(5)
    s.put(2, 1, 2, "soul_collector")
    s.tank(3, 1, 2)
    s.save("soul_collector")


def collector_pylons():
    s = Scene(7)
    s.put(3, 1, 3, "soul_collector", formed=False)
    for x in (1, 5):
        for z in (1, 5):
            s.put(x, 1, z, "soul_iron_casing")
            s.put(x, 2, z, "soul_iron_lamp")
    s.save("collector_pylons")


def barrier_projector():
    # High enough for its wall, which reaches 4 blocks down from the projector.
    s = Scene(9)
    s.fill(range(2, 7), range(1, 4), [5], "soul_iron_casing")
    for x in (3, 4, 5):
        s.put(x, 4, 5, "barrier_projector", facing="north", axis="x", part="none", lit=False)
    s.put(6, 4, 5, "soul_core", lit=True)
    s.lever(2, 4, 5)
    s.save("barrier_projector")


def interceptor():
    s = Scene(7)
    s.fill([3, 4], [1], [4], "soul_iron_casing")
    s.put(3, 2, 4, "interceptor", facing="up", lit=False)
    s.put(4, 2, 4, "soul_core", lit=True)
    s.put(2, 1, 4, "soul_iron_casing")
    s.lever(2, 2, 4)
    s.save("interceptor")


def fire_control():
    s = Scene(7)
    s.put(1, 2, 3, "fire_control", facing="east", lit=False)
    s.put(1, 1, 3, "soul_core", lit=True)
    # Weapons take Arcana from below.
    s.encased(2, 1, 3, "west", "east")
    s.encased(3, 1, 3, "west", "north", "south")
    for z, side in (2, "south"), (4, "north"):
        s.encased(3, 1, z, side, "up")
        s.put(3, 2, z, "soul_repeater", facing="up", front="east", lit=False)
    s.save("fire_control")


def soul_repeater():
    s = Scene(7)
    # Seen from the northwest, so the wall is behind the others.
    s.fill([2, 3], range(1, 4), [4], "soul_iron_casing")
    # From the core down to one, and to the back of the other.
    s.encased(3, 3, 4, "up", "north", "west")
    s.encased(2, 3, 4, "east", "down")
    s.encased(2, 2, 4, "up", "down")
    s.encased(2, 1, 4, "up", "north")
    s.encased(2, 1, 3, "south", "north")
    s.encased(2, 1, 2, "south", "up")
    s.put(2, 2, 2, "soul_repeater", facing="up", front="east", lit=False)
    s.put(3, 3, 3, "soul_repeater", facing="north", front="east", lit=False)
    s.put(3, 4, 4, "soul_core", lit=True)
    s.lever(2, 1, 1, face="wall", facing="north")
    s.save("soul_repeater")


def arcana_lance():
    s = Scene(9)
    s.put(4, 1, 4, "soul_iron_casing")
    for x in range(5):
        s.put(x, 2, 4, "arcana_lance", facing="east", part="none", lit=False)
    s.put(0, 1, 4, "soul_core", lit=True)
    s.put(2, 1, 3, "soul_iron_casing")
    s.lever(2, 2, 3)
    s.save("arcana_lance")


def gravity_mortar():
    s = Scene(9)
    s.fill([0, 1], [1], [4, 5], "soul_iron_casing")
    s.put(1, 1, 6, "soul_iron_casing")
    s.fill([0, 1], [2], [4, 5], "gravity_mortar", facing="east", part="none", lit=False)
    s.put(0, 1, 5, "soul_core", lit=True)
    s.lever(1, 2, 6)
    s.fill([4], [1, 2], range(3, 7), "soul_iron_casing")
    s.save("gravity_mortar")


def veil_projector():
    s = Scene(7)
    for x, part in ((2, "front"), (3, "middle"), (4, "back")):
        s.put(x, 1, 3, "lift_keel", facing="west", part=part, lit=True)
    s.fill(range(1, 6), [2], range(2, 5), "warplate")
    s.fill([5], [3], range(2, 5), "arcana_glass")
    s.put(2, 3, 3, "veil_projector", lit=False)
    s.put(3, 3, 3, "soul_core", lit=True)
    s.lever(1, 3, 3)
    s.save("veil_projector")


def arcana_extractor():
    s = Scene(5)
    s.fill(range(1, 4), [1], range(1, 4), "crystallized_arcana")
    s.fill(range(1, 4), [1], [2], "arcane_leyline", charged=True)
    s.put(2, 3, 2, "arcana_extractor", facing="down", formed=False, lit=False)
    s.put(3, 2, 2, "soul_iron_casing")
    s.put(3, 3, 2, "soul_core", lit=True)
    s.put(2, 2, 3, "soul_iron_casing")
    s.tank(2, 3, 3)
    s.put(2, 4, 2, "create:shaft", axis="y")
    s.put(2, 5, 2, "create:cogwheel", axis="y")
    s.save("arcana_extractor")


def extractor_rig():
    s = Scene(7)
    s.fill(range(1, 6), [1], range(1, 6), "crystallized_arcana")
    s.fill(range(1, 6), [1], [3], "arcane_leyline", charged=True)
    for x in (2, 4):
        for z in (2, 4):
            s.put(x, 2, z, "soul_iron_casing")
    s.fill(range(2, 5), range(3, 6), range(2, 5), "soul_iron_casing")
    for x, z in ((2, 3), (4, 3), (3, 2), (3, 4)):
        s.put(x, 4, z, "soul_iron_grate", waterlogged=False)
    # In front of the claw and behind it.
    s.put(3, 3, 3, "minecraft:air")
    s.put(3, 5, 3, "minecraft:air")
    s.put(3, 4, 3, "arcana_extractor", facing="down", formed=False, lit=False)
    s.put(4, 2, 1, "soul_iron_casing")
    s.put(4, 3, 1, "soul_core", lit=True)
    s.put(1, 2, 3, "soul_iron_casing")
    s.tank(1, 3, 3)
    s.save("extractor_rig")


def leyline_compass():
    s = Scene(5)
    s.put(2, 1, 2, "leyline_compass", facing="up")
    s.put(2, 1, 1, "minecraft:redstone_wire", north="side", south="side", east="none", west="none", power=0)
    s.put(2, 1, 0, "minecraft:redstone_lamp", lit=False)
    s.put(1, 1, 2, "minecraft:redstone_wire", east="side", west="side", north="none", south="none", power=0)
    s.put(0, 1, 2, "minecraft:redstone_lamp", lit=False)
    s.save("leyline_compass")


def refiner(s, x, y, z):
    s.put(x, y, z, "arcana_refiner", half="lower", lit=False)
    s.put(x, y + 1, z, "arcana_refiner", half="upper", lit=False)


def arcana_refiner():
    s = Scene(5)
    refiner(s, 2, 1, 2)
    s.put(2, 1, 3, "soul_core", lit=True)
    s.tank(1, 1, 2)
    s.lever(3, 1, 2)
    s.save("arcana_refiner")


def arcanojet_refinery():
    s = Scene(7)
    for y in range(4):
        for x in range(3):
            for z in range(3):
                column, corner = x == z == 1, x != 1 and z != 1
                if y == 0:
                    name = "soul_iron_casing"
                elif y == 3:
                    name = "soul_iron_casing" if column or corner else "soul_iron_grate"
                else:
                    name = "conduit_plate" if column else "arcana_glass" if corner else "soul_iron_grate"
                state = {"waterlogged": False} if name == "soul_iron_grate" else {"lit": False} if name == "conduit_plate" else {}
                s.put(x + 2, y + 1, z + 2, name, **state)
    s.put(3, 1, 3, "arcanojet_refinery", formed=False, lit=False)
    s.put(3, 1, 1, "soul_core_mark_2", lit=True)
    refiner(s, 2, 1, 1)
    s.tank(1, 1, 3)
    s.lever(1, 1, 2)
    s.save("arcanojet_refinery")


def lift_keel():
    # On top of the deck, where the hull hides nothing.
    s = Scene(7)
    s.fill(range(1, 6), [2], range(2, 6), "warplate")
    # The last one is added later.
    for x in (2, 3, 4, 5):
        s.put(x, 3, 3, "lift_keel", facing="west", part="none", lit=False)
    s.put(3, 3, 2, "create:analog_lever", face="floor", facing="north")
    s.put(3, 3, 4, "soul_core", lit=True)
    s.fill(range(1, 6), [3], [5], "arcana_glass")
    s.save("lift_keel")


def hover_skid():
    s = Scene(7)
    s.fill([5, 6], [1], range(1, 6), "minecraft:moss_block")
    for x in (1, 4):
        for z in (2, 4):
            s.put(x, 2, z, "hover_skid", lit=False)
    s.fill(range(1, 5), [3], [2, 4], "conduit_plate", lit=False)
    s.fill(range(1, 5), [3], [3], "warplate")
    s.put(3, 3, 3, "conduit_plate", lit=False)
    s.put(3, 4, 3, "soul_core", lit=True)
    s.lever(1, 4, 2)
    s.save("hover_skid")


if __name__ == "__main__":
    OUT.mkdir(parents=True, exist_ok=True)
    for build in (soul_core, soul_core_vehicle, arcana_pipe, arcana_dyno, dyno_turbine, arcana_combuster, combuster_bed, soul_collector, collector_pylons,
                  arcana_extractor, extractor_rig, leyline_compass, arcana_refiner, arcanojet_refinery, lift_keel, hover_skid,
                  barrier_projector, interceptor, veil_projector,
                  fire_control, soul_repeater, arcana_lance, gravity_mortar):
        build()
