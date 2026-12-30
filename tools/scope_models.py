"""Makes the models and textures of the vision scopes: python3 tools/scope_models.py (needs Pillow).

Scorched Guns draws a scope on animated guns from geo/item/attachment/<name>.geo.json and on other guns from the
item model, so both are written from one list of boxes. Coordinates are those of an item model; the scope looks
towards -Z and its tube is centered on (8, CY).
"""
import json
import random
from pathlib import Path

from PIL import Image

ASSETS = Path(__file__).resolve().parent.parent / "src/main/resources/assets/scorched_skills"
CY = 9.416
GEO_Y = 8.14  # what Scorched Guns' own scopes sit lower in their geo model than in their item model
SHEET = 128
PX = 5  # texture pixels per unit
SWATCH = 24
BODY, TRIM, GLOW, DARK = (0, 0), (24, 0), (48, 0), (72, 0)
RETICLE, VIGNETTE = (64, 64), (0, 64)

SCOPES = {
    "seeker_scope": dict(body=(58, 52, 74), trim=(176, 134, 62), glow=(186, 104, 255), dark=(30, 28, 38), camera=20.0, long=True),
    "nightwatch_scope": dict(body=(52, 60, 54), trim=(120, 128, 118), glow=(96, 255, 128), dark=(26, 30, 28), camera=20.0, long=False),
}


def box(x0, y0, z0, x1, y1, z1, tex, turn=0.0):
    return dict(a=(x0, y0, z0), b=(x1, y1, z1), tex=tex, turn=turn, faces="north south east west up down".split())


def ring(inner, outer, z0, z1, tex):
    """An eight-sided tube: four plates, and the same four turned by 45 degrees."""
    half = outer * 0.4142 + 0.005
    out = []
    for turn in (0.0, 45.0):
        out += [box(8 - half, CY + inner, z0, 8 + half, CY + outer, z1, tex, turn), box(8 - half, CY - outer, z0, 8 + half, CY - inner, z1, tex, turn),
                box(8 - outer, CY - half, z0, 8 - inner, CY + half, z1, tex, turn), box(8 + inner, CY - half, z0, 8 + outer, CY + half, z1, tex, turn)]
    return out


def plane(half, z, tex):
    return dict(a=(8 - half, CY - half, z), b=(8 + half, CY + half, z), tex=tex, turn=0.0, faces=["south"])


def boxes(name, long):
    front, back = (4.2, 10.4) if long else (5.4, 9.9)
    out = ring(0.5, 0.6, front + 1.2, back - 0.3, BODY)
    out += ring(0.56, 0.72, front, front + 1.3, BODY)
    out += ring(0.55, 0.74, front - 0.12, front + 0.1, TRIM)
    out += ring(0.52, 0.68, back - 0.45, back, BODY)
    out += ring(0.55, 0.65, 7.2, 7.45, TRIM) + ring(0.55, 0.65, 8.5, 8.75, TRIM)
    # Mount: two posts, a rail and the clamp on the gun.
    out += [box(7.82, 8.45, z, 8.18, CY - 0.55, z + 0.6, DARK) for z in (6.8, 8.1)]
    out += [box(7.64, 8.1, 6.3, 8.36, 8.46, 8.85, DARK), box(7.44, 8.03, 6.7, 8.56, 8.3, 7.65, BODY)]
    out += [box(7.75, CY + 0.6, 7.7, 8.25, CY + 0.82, 8.2, TRIM)]
    if name == "seeker_scope":
        # A crystal in a brass cradle on each side.
        for side in (-1, 1):
            x0, x1 = sorted((8 + side * 0.58, 8 + side * 0.86))
            g0, g1 = sorted((8 + side * 0.62, 8 + side * 1.0))
            out += [box(x0, CY - 0.2, 7.5, x1, CY + 0.2, 7.68, TRIM), box(x0, CY - 0.2, 8.27, x1, CY + 0.2, 8.45, TRIM),
                    box(g0, CY - 0.13, 7.62, g1, CY + 0.13, 8.33, GLOW)]
    else:
        # An illuminator on top, and its battery on the left.
        out += [box(7.76, CY + 0.72, 5.5, 8.24, CY + 1.2, 7.2, BODY), box(7.8, CY + 0.76, 5.42, 8.2, CY + 1.16, 5.52, GLOW),
                box(7.9, CY + 0.6, 6.0, 8.1, CY + 0.74, 6.9, DARK), box(7.16, CY - 0.25, 7.55, 7.42, CY + 0.25, 8.4, DARK), box(7.12, CY - 0.05, 7.7, 7.17, CY + 0.05, 8.25, GLOW)]
    out += [plane(0.5, front + 1.6, RETICLE), plane(0.52, back - 0.2, VIGNETTE)]
    return out


def uv(b, face, index):
    """The part of the sheet a face shows, in pixels: x, y, width, height."""
    if b["tex"] in (RETICLE, VIGNETTE):
        return (*b["tex"], 64, 64)
    dx, dy, dz = (abs(b["b"][i] - b["a"][i]) for i in range(3))
    w, h = {"north": (dx, dy), "south": (dx, dy), "east": (dz, dy), "west": (dz, dy), "up": (dx, dz), "down": (dx, dz)}[face]
    w, h = max(1, min(SWATCH, round(w * PX))), max(1, min(SWATCH, round(h * PX)))
    u = b["tex"][0] + (index * 5) % (SWATCH - w + 1)
    v = b["tex"][1] + (index * 3) % (SWATCH - h + 1)
    return u, v, w, h


def r(v):
    return round(v, 5)


def item_model(name, parts):
    elements = []
    for i, b in enumerate(parts):
        faces = {}
        for face in b["faces"]:
            u, v, w, h = uv(b, face, i)
            k = 16 / SHEET
            faces[face] = {"uv": [r(u * k), r(v * k), r((u + w) * k), r((v + h) * k)], "texture": "#0"}
        elements.append({"from": [r(c) for c in b["a"]], "to": [r(c) for c in b["b"]],
                         "rotation": {"angle": b["turn"], "axis": "z", "origin": [8, CY, 8]}, "faces": faces})
    hand = {"rotation": [-41, 0, 0], "translation": [-4.25, 4.25, 6.5]}
    third = {"translation": [0, -0.5, 0], "scale": [1.5, 1.5, 1.5]}
    return {"textures": {"0": f"scorched_skills:item/{name}", "particle": f"scorched_skills:item/{name}"}, "elements": elements,
            "display": {"thirdperson_righthand": third, "thirdperson_lefthand": third, "firstperson_righthand": hand, "firstperson_lefthand": hand,
                        "ground": {"translation": [0, -3, 0], "scale": [1.5, 1.5, 1.5]},
                        "gui": {"rotation": [30, 225, 0], "translation": [-0.5, -3.4, 0], "scale": [2.4, 2.4, 2.4]},
                        "fixed": {"rotation": [0, 90, 0], "translation": [-0.5, -3.9, 0], "scale": [2.6, 2.6, 2.6]}}}


def geo_model(name, parts):
    cubes = []
    for i, b in enumerate(parts):
        (x0, y0, z0), (x1, y1, z1) = b["a"], b["b"]
        faces = {}
        for face in b["faces"]:
            u, v, w, h = uv(b, face, i)
            # East and west trade places, since X is mirrored.
            faces[{"east": "west", "west": "east"}.get(face, face)] = {"uv": [u, v], "uv_size": [w, h]}
        cube = {"origin": [r(8 - x1), r(y0 - GEO_Y), r(z0 - 8)], "size": [r(x1 - x0), r(y1 - y0), r(z1 - z0)]}
        if b["turn"]:
            cube |= {"pivot": [0, r(CY - GEO_Y), 0], "rotation": [0, 0, b["turn"]]}
        cubes.append(cube | {"uv": faces})
    return {"format_version": "1.12.0", "minecraft:geometry": [{
        "description": {"identifier": f"geometry.{name}", "texture_width": SHEET, "texture_height": SHEET, "visible_bounds_width": 3,
                        "visible_bounds_height": 2.5, "visible_bounds_offset": [0, 0.75, 0]},
        "bones": [{"name": name, "pivot": [0, r(CY - GEO_Y), 0], "cubes": cubes}]}]}


def texture(name, look):
    rnd = random.Random(name)
    img = Image.new("RGBA", (SHEET, SHEET))
    for (sx, sy), color in ((BODY, look["body"]), (TRIM, look["trim"]), (GLOW, look["glow"]), (DARK, look["dark"])):
        for x in range(SWATCH):
            for y in range(SWATCH):
                shade = 1 + rnd.uniform(-0.07, 0.07) + (0.12 if y % 6 == 0 else 0)
                if (sx, sy) == GLOW:
                    shade = 0.8 + 0.4 * rnd.random() ** 2
                img.putpixel((sx + x, sy + y), tuple(min(255, int(c * shade)) for c in color) + (255,))
    glow = look["glow"]
    for x in range(64):
        for y in range(64):
            dx, dy = x - 31.5, y - 31.5
            d = (dx * dx + dy * dy) ** 0.5 / 32
            # Clear again in the corners, which stick out of the eight-sided tube.
            dark = min(1.0, max(0.0, (d - 0.84) / 0.12)) if d < 1.1 else 0
            img.putpixel((VIGNETTE[0] + x, VIGNETTE[1] + y), (4, 4, 6, int(255 * dark)))
            ax, ay = abs(dx), abs(dy)
            mark = None
            if ax < 1 and ay < 1:
                mark = (*glow, 255)
            elif name == "seeker_scope":
                # Corner brackets around a gap, with thin lines outside of it.
                if (ax < 1 and 14 < ay < 27) or (ay < 1 and 14 < ax < 27):
                    mark = (*(min(255, c + 60) for c in glow), 200)
                elif 10 <= max(ax, ay) < 11 and min(ax, ay) > 6:
                    mark = (*glow, 230)
            else:
                # A cross with range marks below the center.
                if (ax < 1 and ay > 5) or (ay < 1 and ax > 5):
                    mark = (*glow, 200) if max(ax, ay) < 20 else (*glow, 120)
                elif dy > 6 and int(dy) % 6 == 5 and ax < 5 - dy / 8:
                    mark = (*glow, 200)
            if mark and d < 0.95:
                img.putpixel((RETICLE[0] + x, RETICLE[1] + y), mark)
    return img


def write(path, data):
    path = ASSETS / path
    path.parent.mkdir(parents=True, exist_ok=True)
    if isinstance(data, Image.Image):
        data.save(path)
    else:
        path.write_text(json.dumps(data, indent=1) + "\n")


for name, look in SCOPES.items():
    parts = boxes(name, look["long"])
    write(f"models/item/{name}.json", item_model(name, parts))
    write(f"geo/item/attachment/{name}.geo.json", geo_model(name, parts))
    write(f"models/item/{name}.scmeta", {
        "scguns:model": {"origin": [8.0, 8.0, 8.0]},
        "scguns:scope": {"camera": [8.0, 9.4, look["camera"]], "viewportFov": 14.0,
                         "sightAnimation": {"viewportCurve": "ease_out_cubic", "sightCurve": "ease_out_quad", "fovCurve": "ease_out_quad", "aimTransformCurve": "ease_in_quad"}}})
    sheet = texture(name, look)
    write(f"textures/item/{name}.png", sheet)
    write(f"textures/animated/attachment/{name}.png", sheet)
