"""Build the GeckoLib Guardian from the 64 px Blockbench hand atlas (Python 3 + Pillow).

Run at the Forge or NeoForge project root. Pixel islands are the actual contour and
painted faces. Their depth profiles control the bevel, swept wings and raised garnet.
"""
import json
import re
from pathlib import Path

from PIL import Image

ASSETS = Path('src/main/resources/assets/purified_undead')
MODEL = ASSETS / 'geo/item/blighted_guardian.geo.json'
ATLAS = Image.open(ASSETS / 'textures/item/blighted_guardian_hand.png').convert('RGBA')
assert ATLAS.size == (64, 64)
PALETTE = [(52 + i % 4 * 3, 36 + i // 4 * 3) for i in range(23)]
PALETTE += [(52, 56), (55, 56), (58, 56)]
bones = [dict(name='sword', pivot=[0, 0, 0])]


def group(name, pivot=0):
    bones.append(dict(name=name, parent='sword', pivot=[0, pivot, 0], cubes=[]))


def face(swatch):
    if isinstance(swatch, tuple):
        x, y, w, h = swatch
        return dict(uv=[x, y], uv_size=[w, h])
    x, y = PALETTE[swatch]
    return dict(uv=[x + .5, y + .5], uv_size=[2, 2])


def box(x, y, width, height, depth, front, side, top, roll=0, z=0, omit=()):
    # Front elevation in render coordinates. Bedrock mirrors its X axis.
    colors = dict(north=front, south=front, up=top, down=side, east=side, west=side)
    if isinstance(front, dict):
        colors.update(front)
    cube = dict(origin=[round(-x - width / 2, 5), round(y - height / 2, 5),
                        round(z - depth / 2, 5)],
                size=[round(size, 5) for size in (width, height, depth)],
                uv={key: face(value) for key, value in colors.items() if key not in omit})
    if roll:
        cube.update(pivot=[x * -1, y, z], rotation=[0, 0, round(roll, 4)])
    bones[-1]['cubes'].append(cube)


def relief(window, anchor, pitch, depth_at, side=1, rim=7):
    """Project opaque paint onto both faces, merge coplanar texels and omit buried ends."""
    u, v, w, h = window
    x0, y0 = anchor
    dx, dy = pitch
    depth = {(x, y): depth_at(x, y) for y in range(h) for x in range(w)
             if ATLAS.getpixel((u + x, v + y))[3] >= 128}
    todo = depth.copy()
    for (x, y), d in depth.items():
        if (x, y) not in todo:
            continue
        # Choose the largest aligned quad beginning here, including long blade facets.
        width = w - x
        best = (0, 0, 0)
        for length in range(1, h - y + 1):
            for i in range(width):
                if todo.get((x + i, y + length - 1)) != d:
                    width = i
                    break
            if width == 0:
                break
            best = max(best, (width * length, width, length))
        _, a, b = best
        for i in range(x, x+a):
            for j in range(y, y+b):
                del todo[i, j]

        omit = []
        for key, yy in [('up', y-1), ('down', y+b)]:
            if all(depth.get((i, yy), 0) >= d for i in range(x, x+a)):
                omit.append(key)
        # UV faces refer to the baked cube after GeckoLib mirrors its origin.
        for key, xx in [('west', x-1), ('east', x+a)]:
            if all(depth.get((xx, j), 0) >= d for j in range(y, y+b)):
                omit.append(key)
        uv = dict(north=(u+x+a, v+y, -a, b), south=(u+x, v+y, a, b))
        box(x0 + (x+a/2)*dx, y0 - (y+b/2)*dy, a*dx, b*dy, d, uv, side, rim, omit=omit)


def blade():
    group('blade')
    # The silver ridge catches the light above the red edge. Taper both at the point.
    def grind(x, y):
        thickness = .22 if x < 4 or x > 8 else .42 if x < 6 else .60
        return min(thickness, .17 + min(y//2, 3)*.15)
    relief((0, 0, 13, 64), (-6.5*.265, 27.90), (.265, .318), grind, 5, 9)


def quillons():
    group('guard')
    def wing(x, y):
        if abs(x - 31) < 4:
            return 1.12 if y >= 10 else .78
        if y < 10:
            return .46
        if x < 10 or x >= 47:
            return .38
        return .62 if x < 20 or x > 42 else .87
    relief((13, 0, 51, 35), (-31.5*.236, 5.51+18.5*.236), (.236, .236), wing, 1, 7)


def eye():
    group('settings')
    def cut(x, y):
        if abs(x-6) <= 2 and 6 <= y <= 12:
            return 1.72 if abs(x-6) <= 1 else 1.58
        return 1.37 if 4 <= y <= 14 else 1.23
    relief((39, 36, 13, 19), (-6.5*.20, 5.51+9.5*.196), (.20, .196), cut, 5, 9)


def hilt():
    group('hilt')
    leather = dict(north=(22, 36, -9, 28), south=(13, 36, 9, 28),
                   east=(14, 36, 7, 28), west=(14, 36, 7, 28))
    box(0, .18, 1.15, 5.83, 1.01, leather, 18, 19, omit=('up', 'down'))
    for y in (-2.53, 2.98):
        box(0, y, 1.36, .46, 1.17, 5, 1, 7)
        box(0, y+.04, 1.43, .14, 1.24, 9, 6, 9, omit=('up', 'down'))
    relief((22, 36, 17, 17), (-8.5*.19, -2.15), (.19, .20),
           lambda x, y: 1.35 if abs(x-8) + abs(y-8) < 4 else .70, 5, 8)


def orbit():
    # Loose flecks follow the same rotating root as the continuous client ribbon.
    group('vortex', 8)
    for x,y,z,s,angle in [(-1.94,9.5,.78,.19,32),(.86,11,-2.01,.15,-23),
                          (1.86,14.56,.42,.18,-50),(-1.63,17.6,-.92,.16,38),
                          (.19,20.4,1.7,.13,-22),(-1.43,24.1,.81,.17,45)]:
        box(x,y,s,s*1.55,s,25,23,24,angle,z)


if __name__ == '__main__':
    blade()
    quillons()
    eye()
    hilt()
    orbit()
    description = dict(identifier='geometry.blighted_guardian', texture_width=64,
                       texture_height=64, visible_bounds_width=2, visible_bounds_height=2.75,
                       visible_bounds_offset=[0, .75, 0])
    data = {'format_version': '1.12.0', 'minecraft:geometry': [dict(description=description, bones=bones)]}
    text = json.dumps(data, indent=2)
    # Keep each UV definition on one line.
    text = re.sub(r'\{\s*"uv": \[[^\]]+\],\s*"uv_size": \[[^\]]+\]\s*\}',
                  lambda m: json.dumps(json.loads(m.group())), text)
    text = re.sub(r'\[\s*[-\d.]+,\s*[-\d.]+,\s*[-\d.]+\s*\]', lambda m: json.dumps(json.loads(m.group())), text)
    MODEL.write_text(text + '\n',encoding='utf-8')
    cubes = [cube for bone in bones for cube in bone.get('cubes', [])]
    print(MODEL,len(cubes),'cubes',sum(len(c['uv']) for c in cubes),'faces')
